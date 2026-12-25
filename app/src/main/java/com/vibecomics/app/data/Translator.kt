package com.vibecomics.app.data

import com.vibecomics.app.core.TranslationEngine
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONArray
import org.json.JSONObject
import org.json.JSONTokener
import java.io.File
import java.security.MessageDigest

/**
 * Text cleanup + online translation for the OCR overlay.
 *
 * - The source language is passed from OCR auto-detection (or guessed from the script).
 * - The target language is chosen by the user in Reader settings (default: Persian).
 * - Providers are tried in order: Google (three endpoints + relays, raced in parallel),
 *   MyMemory, Lingva. If one is blocked or returns an unusable result the next one is used.
 * - Results are cached in memory and on disk, so a page is translated only once.
 */
object Translator {
    private const val GOOGLE_SINGLE = "https://translate.googleapis.com/translate_a/single"
    private const val GOOGLE_SINGLE_ALT = "https://translate.google.com/translate_a/single"
    private const val GOOGLE_CLIENTS5 = "https://clients5.google.com/translate_a/t"
    private const val MYMEMORY = "https://api.mymemory.translated.net/get"
    private val LINGVA_HOSTS = listOf("https://lingva.ml", "https://lingva.garudalinux.org")
    private const val BROWSER_UA = Net.BROWSER_UA

    /** Active translation backend: Gemini AI (default), Online Google, or Custom OpenAI endpoint. */
    @Volatile
    var engine: TranslationEngine = TranslationEngine.GEMINI_AI
    @Volatile
    var customPrompt: String = ""
    @Volatile
    var lastAiError: String? = null

    /** Optional OpenAI-compatible translator endpoint (context-aware). Empty = free engines. */
    @Volatile
    var aiUrl: String = ""
    @Volatile
    var aiKey: String = ""
    @Volatile
    var aiModel: String = ""
    @Volatile
    var glossary: String = ""

    fun updateConfig(
        url: String,
        key: String,
        model: String,
        glossaryText: String,
        selectedEngine: TranslationEngine = engine,
        promptText: String = customPrompt,
    ) {
        aiUrl = url.trim()
        aiKey = key.trim()
        aiModel = model.trim()
        glossary = glossaryText.trim()
        engine = selectedEngine
        customPrompt = promptText.trim()
        lastAiError = null
    }

    val hasAi: Boolean get() = aiUrl.isNotBlank()

    /** Fixes common Persian/Arabic artifacts so the result reads naturally. */
    fun polish(text: String, target: String): String {
        val t = text.trim()
        if (t.isEmpty()) return t
        if (!target.lowercase().startsWith("fa")) return t
        var out = t
            .replace('\u064A', '\u06CC') // Arabic yeh -> Persian yeh
            .replace('\u0643', '\u06A9') // Arabic kaf -> Persian kaf
            .replace('\u0629', '\u0647')
        out = out.replace(Regex("[ \\t]+([،؛؟!.,:])"), "\$1")
        out = out.replace(Regex("([،؛؟!])[ \\t]+"), "\$1 ")
        out = out.replace(Regex("[ \\t]{2,}"), " ")
        return out.trim()
    }

    private fun cacheKey(raw: String, target: String, source: String): String {
        val tl = normalizeTarget(target)
        val sl = if (source.isBlank()) "auto" else source
        return "${engine.name}|$tl|$sl|$raw|g${glossary.hashCode()}|p${customPrompt.hashCode()}"
    }

    /** Selectable output languages (code to English name). Persian is the default. */
    val TARGETS: List<Pair<String, String>> = listOf(
        "fa" to "Persian",
        "en" to "English",
        "ar" to "Arabic",
        "tr" to "Turkish",
        "ja" to "Japanese",
        "ko" to "Korean",
        "zh-CN" to "Chinese",
        "ru" to "Russian",
        "fr" to "French",
        "de" to "German",
        "es" to "Spanish",
        "id" to "Indonesian",
    )

    private val cache = object : LinkedHashMap<String, String>(96, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, String>?): Boolean = size > 800
    }

    @Volatile
    private var diskDir: File? = null

    fun init(filesDir: File) {
        diskDir = File(filesDir, "translate_cache").apply { runCatching { mkdirs() } }
    }

    fun clearCache() {
        synchronized(cache) { cache.clear() }
        runCatching { diskDir?.listFiles()?.forEach { it.delete() } }
    }

    private fun hash(key: String): String = try {
        MessageDigest.getInstance("SHA-256").digest(key.toByteArray())
            .joinToString("") { "%02x".format(it) }
    } catch (e: Exception) {
        key.hashCode().toString()
    }

    private fun diskGet(key: String): String? {
        val dir = diskDir ?: return null
        val file = File(dir, hash(key))
        if (!file.exists() || file.length() <= 0) return null
        return runCatching { file.readText() }.getOrNull()
    }

    private fun diskPut(key: String, value: String) {
        val dir = diskDir ?: return
        runCatching {
            val file = File(dir, hash(key))
            file.writeText(value)
            val files = dir.listFiles() ?: return
            if (files.size > 600) {
                files.sortedBy { it.lastModified() }.take(files.size - 500).forEach { it.delete() }
            }
        }
    }

    // ---------------------------------------------------------------- text cleanup

    private fun isCjk(ch: Char): Boolean =
        ch in '\u3040'..'\u30FF' || ch in '\u4E00'..'\u9FFF' || ch in '\uF900'..'\uFAFF' || ch in '\uAC00'..'\uD7AF'

    fun hasCjk(text: String): Boolean = text.any { isCjk(it) }

    /**
     * Joins wrapped OCR lines back into real sentences and removes common OCR noise.
     * CJK lines are joined without spaces (except Korean), Latin lines keep a space and fix
     * hyphenated line breaks.
     */
    fun cleanText(raw: String, lang: String = "auto"): String {
        if (raw.isBlank()) return ""
        val normalized = raw
            .replace('\u00A0', ' ')
            .replace("\u200B", "")
            .replace("\uFEFF", "")
            .replace("…", "...")
            .replace("\r\n", "\n")
            .replace('\r', '\n')
        val lines = normalized.split('\n').map { it.trim() }.filter { it.isNotEmpty() }
        val uniq = ArrayList<String>(lines.size)
        for (line in lines) {
            if (uniq.lastOrNull() != line) uniq.add(line)
        }
        if (uniq.isEmpty()) return ""
        val cjk = lang.startsWith("ja") || lang.startsWith("zh") || lang == "ko" || hasCjk(normalized)
        val sb = StringBuilder()
        for ((i, line) in uniq.withIndex()) {
            if (i > 0) {
                val prev = uniq[i - 1]
                if (cjk) {
                    // Japanese / Chinese do not use spaces between wrapped lines; Korean does.
                    if (lang == "ko") sb.append(' ')
                } else if (prev.endsWith("-") && prev.length > 1 && prev[prev.length - 2].isLetter()) {
                    sb.setLength(sb.length - 1) // "exam-\nple" -> "example"
                } else {
                    sb.append(' ')
                }
            }
            sb.append(line)
        }
        var out = sb.toString()
            .replace(Regex("[ \\t]{2,}"), " ")
            .replace(Regex("\\n{2,}"), "\n")
            .trim()
            .trim('-', '|', '_', '~', '=', ' ')
            .trim()
            .replace(Regex("([.!?])\\1{2,}"), "$1")
        // Some OCR results repeat the same short fragment twice in a row.
        val half = out.length / 2
        if (out.length >= 8 && out.length % 2 == 0) {
            val a = out.substring(0, half).trim()
            val b = out.substring(half).trim()
            if (a.isNotEmpty() && a == b) out = a
        }
        return out.take(1500)
    }

    private fun isArabicLetter(ch: Char): Boolean =
        ch in '\u0600'..'\u06FF' || ch in '\u0750'..'\u077F' || ch in '\uFB50'..'\uFDFF' || ch in '\uFE70'..'\uFEFF'

    private fun isKana(ch: Char): Boolean = ch in '\u3040'..'\u30FF'
    private fun isHangul(ch: Char): Boolean = ch in '\uAC00'..'\uD7AF' || ch in '\u1100'..'\u11FF'
    private fun isHan(ch: Char): Boolean = ch in '\u4E00'..'\u9FFF' || ch in '\uF900'..'\uFAFF'
    private fun isCyrillic(ch: Char): Boolean = ch in '\u0400'..'\u04FF'

    /** Guesses the main language of a text from its script. Returns "auto" when unsure. */
    fun detectLanguage(text: String): String {
        var latin = 0
        var kana = 0
        var han = 0
        var hangul = 0
        var arabic = 0
        var cyrillic = 0
        for (ch in text) {
            when {
                isKana(ch) -> kana++
                isHangul(ch) -> hangul++
                isHan(ch) -> han++
                isArabicLetter(ch) -> arabic++
                isCyrillic(ch) -> cyrillic++
                ch.isLetter() && ch.code < 0x250 -> latin++
            }
        }
        return when {
            kana > 0 -> "ja"
            hangul > 0 -> "ko"
            han > latin && han > 0 -> "zh-CN"
            arabic > 0 && arabic >= latin -> "ar"
            cyrillic > 0 && cyrillic >= latin -> "ru"
            latin > 0 -> "en"
            else -> "auto"
        }
    }

    /** True when [text] looks like it is written in [target]'s script. */
    fun scriptOk(text: String, target: String): Boolean {
        if (text.isBlank()) return false
        val t = target.lowercase()
        return when {
            t.startsWith("fa") || t.startsWith("ar") || t == "ur" -> text.any { isArabicLetter(it) }
            t.startsWith("ja") -> text.any { isKana(it) || isHan(it) }
            t.startsWith("ko") -> text.any { isHangul(it) }
            t.startsWith("zh") -> text.any { isHan(it) }
            t.startsWith("ru") -> text.any { isCyrillic(it) }
            else -> text.any { it.isLetter() }
        }
    }

    // ---------------------------------------------------------------- parsers (pure)

    /** Parses the `[[[translated, source, ...], ...], ...]` Google response. */
    fun parseResponse(raw: String): String? = runCatching {
        val root = JSONArray(raw)
        val segments = root.optJSONArray(0) ?: return null
        val sb = StringBuilder()
        for (i in 0 until segments.length()) {
            val seg = segments.optJSONArray(i) ?: continue
            val text = seg.optString(0, "")
            if (text.isNotEmpty()) sb.append(text)
        }
        sb.toString().trim().ifEmpty { null }
    }.getOrNull()

    /** Parses the clients5 Google response: `["سلام"]` or `[["سلام", ...]]`. */
    fun parseClients5(raw: String): String? = runCatching {
        val root = JSONTokener(raw).nextValue()
        val sb = StringBuilder()
        when (root) {
            is JSONArray -> for (i in 0 until root.length()) {
                when (val item = root.opt(i)) {
                    is String -> sb.append(item)
                    is JSONArray -> sb.append(item.optString(0, ""))
                    is JSONObject -> sb.append(item.optString("translation", ""))
                    else -> {}
                }
            }
            is JSONObject -> sb.append(root.optString("translation", ""))
            else -> {}
        }
        sb.toString().trim().ifEmpty { null }
    }.getOrNull()

    fun parseMyMemory(raw: String): String? = runCatching {
        val root = JSONObject(raw)
        val text = root.optJSONObject("responseData")?.optString("translatedText", "").orEmpty()
        if (text.isBlank() || text.contains("MYMEMORY WARNING", ignoreCase = true)) return null
        text.trim().ifEmpty { null }
    }.getOrNull()

    fun parseLingva(raw: String): String? = runCatching {
        val text = JSONObject(raw).optString("translation", "")
        text.trim().ifEmpty { null }
    }.getOrNull()

    /** Splits long text into API-sized chunks on line or sentence boundaries. */
    fun chunk(text: String, max: Int = 450): List<String> {
        val clean = text.trim()
        if (clean.isEmpty()) return emptyList()
        if (clean.length <= max) return listOf(clean)
        val out = ArrayList<String>()
        val current = StringBuilder()
        fun flush() {
            if (current.isNotBlank()) out.add(current.toString().trim())
            current.setLength(0)
        }
        for (line in clean.split('\n')) {
            var rest = line
            while (rest.length > max) {
                if (current.isNotEmpty() && current.length + rest.length > max) flush()
                val window = rest.take(max)
                var cut = window.indexOfLast { it == '.' || it == '!' || it == '?' || it == '。' || it == '！' || it == '؟' || it == '…' }
                if (cut < max / 3) cut = max - 1
                current.append(rest, 0, cut + 1)
                flush()
                rest = rest.substring(cut + 1)
            }
            if (current.isNotEmpty() && current.length + rest.length + 1 > max) flush()
            if (current.isNotEmpty()) current.append('\n')
            current.append(rest)
        }
        flush()
        return out
    }

    // ---------------------------------------------------------------- translation

    /**
     * Translates [text] into [target]. [source] is a language code from OCR detection
     * ("ja", "ko", "zh-CN") or "auto". Returns null when every provider fails.
     */
    suspend fun translate(text: String, target: String, source: String = "auto"): String? {
        val clean = cleanText(text)
        if (clean.isEmpty()) return null
        return translatePrepared(clean, target, source)
    }

    private suspend fun translatePrepared(raw: String, target: String, source: String): String? {
        if (raw.isBlank()) return null
        val tl = normalizeTarget(target)
        val sl = if (source.isBlank()) "auto" else source
        if (sl != "auto" && sl.equals(tl, ignoreCase = true)) return raw
        val cacheKey = cacheKey(raw, target, source)
        synchronized(cache) { cache[cacheKey]?.let { return it } }
        val hit = withContext(Dispatchers.IO) { diskGet(cacheKey) }
        if (!hit.isNullOrBlank()) {
            synchronized(cache) { cache[cacheKey] = hit }
            return hit
        }
        val translated = if (engine == TranslationEngine.GEMINI_AI) {
            when (val res = GeminiTranslator.translateBatch(listOf(raw), target, sl, customPrompt = customPrompt, glossary = glossary)) {
                is AiTranslateResult.Success -> {
                    lastAiError = null
                    res.value.firstOrNull()?.trim()?.ifEmpty { null }
                }
                is AiTranslateResult.Error -> {
                    lastAiError = res.message
                    null
                }
            }
        } else {
            withContext(Dispatchers.IO) {
                val chunks = chunk(raw)
                if (chunks.isEmpty()) return@withContext null
                val sb = StringBuilder()
                for ((i, piece) in chunks.withIndex()) {
                    val part = translateChunk(piece, sl, tl) ?: return@withContext null
                    if (i > 0) sb.append('\n')
                    sb.append(part)
                }
                sb.toString().trim().ifEmpty { null }
            }
        } ?: return null
        return finish(polish(translated, target), cacheKey)
    }

    /**
     * Translates all text areas of one page in a single request, so the engine sees the whole
     * conversation and the result reads like a sentence instead of word-by-word fragments.
     * Falls back to parallel one-request-per-area calls when the provider merges or drops lines.
     */
    suspend fun translateBlocks(
        texts: List<String>,
        target: String,
        source: String,
        context: String = "",
        glossaryText: String = glossary,
    ): List<String?> {
        if (texts.isEmpty()) return emptyList()
        val cleaned = texts.map { cleanText(it) }
        if (cleaned.all { it.isEmpty() }) return cleaned.map { null }

        // 1) Default: Built-in Gemini AI via Firebase AI Logic (single batch JSON request).
        if (engine == TranslationEngine.GEMINI_AI) {
            val nonEmptyIdx = cleaned.indices.filter { cleaned[it].isNotEmpty() }
            val payload = nonEmptyIdx.map { cleaned[it] }
            return when (val res = GeminiTranslator.translateBatch(
                texts = payload,
                target = target,
                source = source,
                customPrompt = customPrompt,
                context = context,
                glossary = glossaryText,
            )) {
                is AiTranslateResult.Success -> {
                    lastAiError = null
                    val out = arrayOfNulls<String>(cleaned.size)
                    res.value.forEachIndexed { localIdx, translated ->
                        val origIdx = nonEmptyIdx[localIdx]
                        if (!translated.isNullOrBlank()) {
                            val polished = polish(translated, target)
                            out[origIdx] = polished
                            val key = cacheKey(cleaned[origIdx], target, source)
                            synchronized(cache) { cache[key] = polished }
                            diskPut(key, polished)
                        }
                    }
                    out.toList()
                }
                is AiTranslateResult.Error -> {
                    // Surface authentic Gemini failure instead of hiding it with silent fallbacks.
                    lastAiError = res.message
                    cleaned.map { null }
                }
            }
        }

        // 2) Optional custom OpenAI-compatible AI endpoint.
        if (engine == TranslationEngine.CUSTOM_AI && hasAi) {
            val ai = runCatching { viaAi(cleaned, target, source, context, glossaryText) }.getOrNull()
            if (ai != null && ai.size == cleaned.size) {
                lastAiError = null
                val polished = ai.map { polish(it, target) }
                polished.forEachIndexed { i, value ->
                    if (value.isNotBlank() && cleaned[i].isNotBlank()) {
                        val key = cacheKey(cleaned[i], target, source)
                        synchronized(cache) { cache[key] = value }
                        diskPut(key, value)
                    }
                }
                return polished.mapIndexed { i, p -> if (cleaned[i].isEmpty()) null else p }
            }
        }

        // 3) Online Google Translate (+ MyMemory / Lingva fallbacks).
        lastAiError = null
        val tooLong = cleaned.sumOf { it.length } > 900 || cleaned.any { it.length > 420 }
        if (tooLong) return translateEach(cleaned, target, source)
        val joined = cleaned.joinToString("\n")
        val whole = translatePrepared(joined, target, source) ?: return cleaned.map { null }
        val parts = whole.split('\n').map { it.trim() }
        if (parts.size != cleaned.size || parts.withIndex().any { (i, p) -> p.isEmpty() && cleaned[i].isNotEmpty() }) {
            return translateEach(cleaned, target, source)
        }
        return parts.mapIndexed { i, part -> if (cleaned[i].isEmpty()) null else polish(part, target) }
    }

    private fun aiEndpoint(raw: String): String {
        val u = raw.trim().trimEnd('/')
        return when {
            u.endsWith("/chat/completions") -> u
            u.endsWith("/v1") -> "$u/chat/completions"
            else -> "$u/chat/completions"
        }
    }

    /** Calls an OpenAI-compatible chat endpoint with story context and a glossary. */
    private suspend fun viaAi(
        texts: List<String>,
        target: String,
        source: String,
        context: String,
        glossaryText: String,
    ): List<String>? = withContext(Dispatchers.IO) {
        val targetName = TARGETS.firstOrNull { it.first.equals(target, ignoreCase = true) }?.second ?: target
        val src = if (source == "auto" || source.isBlank()) "the source language" else source
        val sys = buildString {
            append("You are a professional manga, manhwa and comic translator. ")
            append("Translate the lines from $src into natural, fluent $targetName. ")
            append("Use the story context, character voices and previous dialogue to choose the right tone. ")
            append("Keep character names and terms consistent. ")
            append("Output ONLY the translation, one line per input line, with the same line count and no numbering or notes.")
            if (glossaryText.isNotBlank()) {
                append("\n\nGlossary (keep these terms as given):\n")
                append(glossaryText.take(1500))
            }
            if (context.isNotBlank()) {
                append("\n\nPrevious story / dialogue context:\n")
                append(context.take(2500))
            }
        }
        val body = JSONObject()
            .put("model", aiModel.ifBlank { "gpt-4o-mini" })
            .put("temperature", 0.3)
            .put(
                "messages",
                JSONArray()
                    .put(JSONObject().put("role", "system").put("content", sys))
                    .put(JSONObject().put("role", "user").put("content", texts.joinToString("\n")))
            )
            .toString()
        val headers = HashMap<String, String>()
        if (aiKey.isNotBlank()) headers["Authorization"] = "Bearer $aiKey"
        val raw = Net.postJson(aiEndpoint(aiUrl), body, headers, timeoutMs = 35_000) ?: return@withContext null
        val root = runCatching { JSONObject(raw) }.getOrNull() ?: return@withContext null
        val content = root.optJSONArray("choices")?.optJSONObject(0)
            ?.optJSONObject("message")?.optString("content", "")
            ?.trim().orEmpty()
        if (content.isBlank()) return@withContext null
        val lines = content.split('\n').map { it.trim() }.filter { it.isNotEmpty() }
        // Drop a leading "1." style numbering if the model added it.
        val cleaned = lines.map { line ->
            line.replace(Regex("^\\s*\\d+[.)-]\\s*"), "").trim()
        }
        if (cleaned.size == texts.size) cleaned else null
    }

    private suspend fun translateEach(texts: List<String>, target: String, source: String): List<String?> =
        coroutineScope {
            val gate = Semaphore(4)
            texts.map { text ->
                async(Dispatchers.IO) {
                    if (text.isBlank()) null
                    else gate.withPermit { translatePrepared(text, target, source) }
                }
            }.awaitAll()
        }

    private fun finish(text: String, cacheKey: String): String {
        synchronized(cache) { cache[cacheKey] = text }
        diskPut(cacheKey, text)
        return text
    }

    private fun normalizeTarget(target: String): String {
        val t = target.trim()
        if (t.isEmpty()) return "fa"
        return when (t.lowercase()) {
            "zh", "zh-cn", "zh-hans" -> "zh-CN"
            "zh-tw", "zh-hant" -> "zh-TW"
            else -> t
        }
    }

    private suspend fun translateChunk(text: String, source: String, target: String): String? {
        val providers = listOf<suspend () -> String?>(
            { viaGoogle(text, source, target) },
            { viaMyMemory(text, source, target) },
            { viaLingva(text, source, target) },
        )
        for (p in providers) {
            val result = runCatching { p() }.getOrNull()?.trim()
            if (!result.isNullOrEmpty() && (result.equals(text.trim(), ignoreCase = true) || scriptOk(result, target))) {
                return result
            }
        }
        return null
    }

    /** Runs several network candidates in parallel and returns the first valid translation. */
    private suspend fun raceFirst(candidates: List<suspend () -> String?>): String? = coroutineScope {
        val answer = CompletableDeferred<String>()
        val jobs = candidates.map { candidate ->
            launch(Dispatchers.IO) {
                val value = runCatching { candidate() }.getOrNull()
                if (!value.isNullOrBlank()) answer.complete(value)
            }
        }
        val out = withTimeoutOrNull(16_000) { runCatching { answer.await() }.getOrNull() }
        jobs.forEach { it.cancel() }
        out
    }

    private suspend fun viaGoogle(text: String, source: String, target: String): String? {
        val q = Net.encode(text)
        val sl = Net.encode(source)
        val tl = Net.encode(target)
        val single1 = "$GOOGLE_SINGLE?client=gtx&sl=$sl&tl=$tl&dt=t&q=$q"
        val single2 = "$GOOGLE_SINGLE_ALT?client=gtx&sl=$sl&tl=$tl&dt=t&q=$q"
        val clients5 = "$GOOGLE_CLIENTS5?client=dict-chrome-ex&sl=$sl&tl=$tl&q=$q"
        val headers = mapOf("User-Agent" to BROWSER_UA, "Accept" to "application/json")
        // 1) Direct request: fast when the host is reachable (or the user has a VPN).
        val direct = raceFirst(
            listOf(
                { Net.fetchText(single1, headers, timeoutMs = 4_000, allowRelay = false)?.let { parseResponse(it) } },
                { Net.fetchText(single2, headers, timeoutMs = 4_000, allowRelay = false)?.let { parseResponse(it) } },
                { Net.fetchText(clients5, headers, timeoutMs = 4_000, allowRelay = false)?.let { parseClients5(it) } },
            )
        )
        if (!direct.isNullOrBlank()) return direct
        // 2) Blocked: race the public relays in parallel so a blocked host still translates fast.
        return raceFirst(
            listOf(
                { Net.fetchTextViaRelays(single1, headers, timeoutMs = 9_000)?.let { parseResponse(it) } },
                { Net.fetchTextViaRelays(single2, headers, timeoutMs = 9_000)?.let { parseResponse(it) } },
                { Net.fetchTextViaRelays(clients5, headers, timeoutMs = 9_000)?.let { parseClients5(it) } },
            )
        )
    }

    private suspend fun viaMyMemory(text: String, source: String, target: String): String? {
        val sl = if (source == "auto") detectLanguage(text).let { if (it == "auto") "en" else it } else source
        if (sl.equals(target, ignoreCase = true)) return text
        val pair = Net.encode("$sl|$target")
        val url = "$MYMEMORY?q=${Net.encode(text)}&langpair=$pair"
        val headers = mapOf("User-Agent" to BROWSER_UA, "Accept" to "application/json")
        val body = Net.fetchFast(url, headers, timeoutMs = 7_000) { parseMyMemory(it) != null }
        return body?.let { parseMyMemory(it) }
    }

    private suspend fun viaLingva(text: String, source: String, target: String): String? {
        val headers = mapOf("User-Agent" to BROWSER_UA, "Accept" to "application/json")
        val urls = LINGVA_HOSTS.map { host ->
            "$host/api/v1/${Net.encode(source)}/${Net.encode(target)}/${Net.encode(text)}"
        }
        return raceFirst(urls.map { url ->
            { Net.fetchText(url, headers, timeoutMs = 7_000)?.let { parseLingva(it) } }
        })
    }
}
