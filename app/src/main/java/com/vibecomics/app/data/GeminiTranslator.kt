package com.vibecomics.app.data

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject

private const val TAG = "GeminiTranslator"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

/** Sealed result so callers can surface authentic Gemini AI errors instead of swallowing them. */
sealed interface AiTranslateResult<out T> {
    data class Success<T>(val value: T) : AiTranslateResult<T>
    data class Error(val message: String) : AiTranslateResult<Nothing>
}

/**
 * Firebase AI Logic batch translator for manga, manhwa and comics.
 *
 * - Sends all bubbles of a page (or a whole chapter batch) in ONE single structured JSON request
 *   so dialogue keeps full context, character tone stays accurate, and API usage stays minimal.
 * - Uses gemini-4-hydrogen (ThinkingLevel.LOW) with automatic failover to gemini-3.5-flash-lite
 *   (ThinkingLevel.MINIMAL) on transient timeouts / 429 / 503 errors.
 */
object GeminiTranslator {

    /** Default high-fidelity localization prompt (user can customize or reset it in Settings). */
    const val DEFAULT_PROMPT: String =
        "You are an expert manga, manhwa, manhua, and comic localizer.\n" +
            "Translate ALL dialogue items faithfully, naturally, and directly into the target language.\n" +
            "Rules:\n" +
            "1. Match each speaker's exact tone, emotion, slang, shouting, stuttering, or formality from the surrounding conversation.\n" +
            "2. Keep translations direct, raw, faithful, and unvarnished — do NOT soften, sanitize, censor, or add polite euphemisms to intense or colloquial dialogue.\n" +
            "3. For Persian (fa), write smooth, natural spoken/narrative Persian dialogue (محاوره‌ی طبیعی برای دیالوگ و لحن مناسب برای راوی), using Persian Yeh (ی) and Kaf (ک) properly.\n" +
            "4. Keep sound effects short and vivid when appropriate, keep character names consistent with the glossary.\n" +
            "5. Return EVERY item id exactly once with its translation — never merge, drop, reorder, or add commentary."

    private val batchSchema: Schema = Schema.obj(
        properties = mapOf(
            "translations" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "id" to Schema.integer(description = "Exact numeric id from input item"),
                        "translated" to Schema.string(description = "Translated text for that item"),
                    )
                ),
                description = "One translated entry per input dialogue item, preserving exact ids",
            )
        )
    )

    private fun buildConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = batchSchema
        // Shared with thinking tokens; 8192 comfortably fits full-chapter manga batches.
        maxOutputTokens = 8192
        temperature = 0.25f
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryBatchModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = buildConfig(ThinkingLevel.LOW),
        )
    }

    private val fallbackBatchModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = buildConfig(ThinkingLevel.MINIMAL),
        )
    }

    private fun isTransientFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_REGEX.containsMatchIn(msg)) return false
            return TRANSIENT_HTTP_REGEX.containsMatchIn(msg) || TRANSIENT_PHRASES.any { it in msg }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel = primaryBatchModel,
        fallback: GenerativeModel = fallbackBatchModel,
        block: suspend (GenerativeModel) -> T,
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model ($PRIMARY_MODEL) timed out; falling back to $FALLBACK_MODEL", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientFailure(e)) throw e
            Log.w(TAG, "Primary model ($PRIMARY_MODEL) hit transient error; falling back to $FALLBACK_MODEL", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    /** Pure helper to build a structured batch prompt payload (unit-tested on JVM). */
    fun buildBatchPayload(
        texts: List<String>,
        targetName: String,
        sourceLang: String,
        customPrompt: String,
        context: String,
        glossary: String,
    ): String {
        val basePrompt = customPrompt.trim().ifEmpty { DEFAULT_PROMPT }
        val items = JSONArray()
        texts.forEachIndexed { idx, txt ->
            items.put(JSONObject().put("id", idx).put("text", txt))
        }
        return buildString {
            append(basePrompt)
            append("\n\nSource language hint: ")
            append(sourceLang.ifBlank { "auto" })
            append("\nTarget language: ")
            append(targetName)
            if (glossary.isNotBlank()) {
                append("\n\nGlossary (enforce these terms consistently):\n")
                append(glossary.trim().take(2000))
            }
            if (context.isNotBlank()) {
                append("\n\nPrevious story/dialogue context (for tone & pronouns only, do NOT translate this):\n")
                append(context.trim().take(3000))
            }
            append("\n\nInput dialogue items (translate EVERY item and return matching id -> translated):\n")
            append(items.toString())
        }
    }

    /** Pure helper to parse structured JSON output into an index-aligned list (unit-tested on JVM). */
    fun parseBatchResponse(jsonString: String, expectedSize: Int): List<String?>? {
        if (jsonString.isBlank() || expectedSize <= 0) return null
        return runCatching {
            val root = JSONObject(jsonString)
            val arr = root.getJSONArray("translations")
            val out = arrayOfNulls<String>(expectedSize)
            var filled = 0
            for (i in 0 until arr.length()) {
                val entry = arr.optJSONObject(i) ?: continue
                val id = entry.optInt("id", -1)
                val tr = entry.optString("translated", "").trim()
                if (id in 0 until expectedSize && tr.isNotEmpty()) {
                    out[id] = tr
                    filled++
                }
            }
            if (filled == 0) null else out.toList()
        }.getOrNull()
    }

    /**
     * Translates an entire list of text blocks (one page or one full chapter batch) in a single
     * streaming Gemini request with split-timeout failover and strict JSON alignment.
     */
    suspend fun translateBatch(
        texts: List<String>,
        target: String,
        source: String,
        customPrompt: String = "",
        context: String = "",
        glossary: String = "",
    ): AiTranslateResult<List<String?>> {
        if (texts.isEmpty()) return AiTranslateResult.Success(emptyList())
        val targetName = Translator.TARGETS.firstOrNull { it.first.equals(target, ignoreCase = true) }?.second ?: target
        val prompt = buildBatchPayload(texts, targetName, source, customPrompt, context, glossary)
        return try {
            val jsonString = runWithFallback { model ->
                val sb = StringBuilder()
                model.generateContentStream(content { text(prompt) }).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) sb.append(delta)
                }
                sb.toString()
            }
            val parsed = parseBatchResponse(jsonString, texts.size)
            if (parsed == null) {
                Log.e(TAG, "Gemini returned empty or unparseable JSON for batch of ${texts.size} items.")
                AiTranslateResult.Error("پاسخ هوش مصنوعی خالی یا نامعتبر بود.")
            } else {
                AiTranslateResult.Success(parsed)
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Gemini batch translation timed out after fallback.", e)
            AiTranslateResult.Error("زمان پاسخ هوش مصنوعی تمام شد. دوباره تلاش کنید.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Gemini batch translation failed", e)
            AiTranslateResult.Error(e.localizedMessage ?: "خطا در ارتباط با هوش مصنوعی Gemini.")
        }
    }
}
