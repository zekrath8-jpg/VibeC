package com.vibecomics.app.data

import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.Rect
import androidx.compose.runtime.mutableIntStateOf
import com.vibecomics.app.core.OcrScript
import com.vibecomics.app.core.TranslationEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.security.MessageDigest
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * One translated text area, ready to be drawn in place of the original text.
 * Normalized coordinates (0f..1f) lock bubbles strictly to the artwork regardless of decode scale.
 */
data class BilingualBlock(
    val rect: Rect,
    val original: String,
    val translated: String,
    val background: Int,
    val foreground: Int,
    val normLeft: Float = -1f,
    val normTop: Float = -1f,
    val normRight: Float = -1f,
    val normBottom: Float = -1f,
) {
    /** Returns pixel rect mapped precisely onto a bitmap of size [bmpW] x [bmpH]. */
    fun rectFor(bmpW: Int, bmpH: Int): Rect {
        if (normLeft >= 0f && normTop >= 0f && normRight > normLeft && normBottom > normTop && bmpW > 0 && bmpH > 0) {
            return Rect(
                (normLeft * bmpW).roundToInt().coerceIn(0, bmpW),
                (normTop * bmpH).roundToInt().coerceIn(0, bmpH),
                (normRight * bmpW).roundToInt().coerceIn(0, bmpW),
                (normBottom * bmpH).roundToInt().coerceIn(0, bmpH),
            )
        }
        return rect
    }
}

/** Result of a single-page or batch translation run. */
data class ChapterBatchResult(
    val pagesTranslated: Int,
    val bubblesTranslated: Int,
    val error: String? = null,
)

/**
 * OCR + translate pipeline with persistent normalized overlay caching.
 *
 * - Keys are stable per page URL/path + script + target + engine (independent of bitmap scale/enhance),
 *   so scrolling back and forth or toggling image enhance NEVER triggers re-translation.
 * - Empty OCR pages are cached as `[]` so silent panels never flash a spinner again.
 * - Supports whole-chapter batch translation: OCRs every page, sends all dialogue in ONE structured
 *   Gemini AI request, and saves every page persistently on disk.
 */
object TranslationPipeline {
    private const val MAX_RAM_ENTRIES = 160
    private const val MAX_DISK_ENTRIES = 1200
    private const val MAX_BUBBLES_PER_BATCH = 110

    private val cache = object : LinkedHashMap<String, List<BilingualBlock>>(48, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, List<BilingualBlock>>?): Boolean =
            size > MAX_RAM_ENTRIES
    }

    /** Bumped whenever a batch translation writes pages so visible overlays refresh immediately. */
    val version = mutableIntStateOf(0)

    /** Stable key independent of decoded bitmap dimensions or image enhancement state. */
    fun stableKey(
        path: String,
        index: Int,
        script: OcrScript,
        target: String,
        engine: TranslationEngine = Translator.engine,
    ): String {
        val promptHash = if (engine == TranslationEngine.GEMINI_AI) Translator.customPrompt.hashCode() else 0
        val glossHash = Translator.glossary.hashCode()
        return "$path#$index#${script.name}#$target#${engine.name}#p$promptHash#g$glossHash#v5"
    }

    /** Backwards-compatible overload that forwards to [stableKey]. */
    fun cacheKey(path: String, index: Int, @Suppress("UNUSED_PARAMETER") w: Int, @Suppress("UNUSED_PARAMETER") h: Int, script: OcrScript, target: String): String =
        stableKey(path, index, script, target, Translator.engine)

    /** Rolling dialogue context per comic (last few lines) so the AI translator keeps continuity. */
    private val contexts = object : LinkedHashMap<String, ArrayDeque<String>>(16, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, ArrayDeque<String>>?): Boolean = size > 32
    }

    private fun contextFor(seriesKey: String): String = synchronized(contexts) {
        contexts[seriesKey]?.joinToString("\n").orEmpty()
    }

    private fun rememberContext(seriesKey: String, lines: List<String>) {
        if (lines.isEmpty()) return
        synchronized(contexts) {
            val deque = contexts.getOrPut(seriesKey) { ArrayDeque() }
            lines.forEach { line ->
                if (line.isNotBlank()) {
                    deque.addLast(line.take(240))
                    while (deque.size > 12) deque.removeFirst()
                }
            }
        }
    }

    /** Applies the user glossary ("term=translation" per line) to any translation result. */
    fun applyGlossary(text: String): String {
        val raw = Translator.glossary
        if (raw.isBlank() || text.isBlank()) return text
        var out = text
        raw.split('\n').forEach { line ->
            val idx = line.indexOf('=')
            if (idx <= 0) return@forEach
            val term = line.substring(0, idx).trim()
            val value = line.substring(idx + 1).trim()
            if (term.isNotEmpty() && value.isNotEmpty() && term != value) {
                out = out.replace(term, value, ignoreCase = true)
            }
        }
        return out
    }

    @Volatile
    private var diskDir: File? = null

    fun init(filesDir: File) {
        diskDir = File(filesDir, "translation_pages_v5").apply { runCatching { mkdirs() } }
    }

    private fun hash(key: String): String = try {
        MessageDigest.getInstance("SHA-256").digest(key.toByteArray())
            .joinToString("") { "%02x".format(it) }
    } catch (e: Exception) {
        key.hashCode().toString()
    }

    /** Returns null when not cached; returns emptyList() when cached as a silent page with no text. */
    private fun diskRead(key: String): List<BilingualBlock>? {
        val dir = diskDir ?: return null
        val file = File(dir, hash(key))
        if (!file.exists()) return null
        return runCatching {
            val raw = file.readText()
            if (raw.isBlank()) return null
            val arr = JSONArray(raw)
            val out = ArrayList<BilingualBlock>(arr.length())
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val r = o.optJSONArray("r") ?: continue
                val n = o.optJSONArray("n")
                out.add(
                    BilingualBlock(
                        rect = Rect(r.optInt(0), r.optInt(1), r.optInt(2), r.optInt(3)),
                        original = o.optString("o", ""),
                        translated = o.optString("t", ""),
                        background = o.optInt("bg", Color.WHITE),
                        foreground = o.optInt("fg", Color.BLACK),
                        normLeft = n?.optDouble(0, -1.0)?.toFloat() ?: -1f,
                        normTop = n?.optDouble(1, -1.0)?.toFloat() ?: -1f,
                        normRight = n?.optDouble(2, -1.0)?.toFloat() ?: -1f,
                        normBottom = n?.optDouble(3, -1.0)?.toFloat() ?: -1f,
                    )
                )
            }
            out
        }.getOrNull()
    }

    private fun diskWrite(key: String, blocks: List<BilingualBlock>) {
        val dir = diskDir ?: return
        runCatching {
            val arr = JSONArray()
            for (b in blocks) {
                arr.put(
                    JSONObject()
                        .put("r", JSONArray(listOf(b.rect.left, b.rect.top, b.rect.right, b.rect.bottom)))
                        .put("n", JSONArray(listOf(b.normLeft.toDouble(), b.normTop.toDouble(), b.normRight.toDouble(), b.normBottom.toDouble())))
                        .put("o", b.original)
                        .put("t", b.translated)
                        .put("bg", b.background)
                        .put("fg", b.foreground)
                )
            }
            val file = File(dir, hash(key))
            file.writeText(arr.toString())
            val files = dir.listFiles() ?: return
            if (files.size > MAX_DISK_ENTRIES) {
                files.sortedBy { it.lastModified() }.take(files.size - (MAX_DISK_ENTRIES - 150)).forEach { it.delete() }
            }
        }
    }

    /** Fast RAM-only check. Returns null when not in RAM yet; emptyList() when known silent page. */
    fun cached(key: String): List<BilingualBlock>? = synchronized(cache) { cache[key] }

    /** Removes one page from RAM and disk so an explicit "Re-translate" refreshes it cleanly. */
    fun invalidate(key: String) {
        synchronized(cache) { cache.remove(key) }
        runCatching { diskDir?.let { File(it, hash(key)).delete() } }
        version.intValue++
    }

    fun clearCache() {
        synchronized(cache) { cache.clear() }
        runCatching { diskDir?.listFiles()?.forEach { it.delete() } }
        version.intValue++
    }

    private fun storePage(key: String, blocks: List<BilingualBlock>) {
        synchronized(cache) {
            cache[key] = blocks
        }
        diskWrite(key, blocks)
    }

    private fun makeBlock(bitmap: Bitmap, rawRect: Rect, original: String, translated: String): BilingualBlock {
        val w = bitmap.width.coerceAtLeast(1)
        val h = bitmap.height.coerceAtLeast(1)
        val pad = max(4, (minOf(rawRect.width(), rawRect.height()) * 0.08f).toInt())
        val r = Rect(
            (rawRect.left - pad).coerceAtLeast(0),
            (rawRect.top - pad).coerceAtLeast(0),
            (rawRect.right + pad).coerceAtMost(w),
            (rawRect.bottom + pad).coerceAtMost(h),
        )
        val bg = sampleBackground(bitmap, rawRect)
        val fg = if (luminance(bg) < 120) Color.rgb(246, 246, 250) else Color.rgb(16, 16, 22)
        val fill = Color.argb(248, Color.red(bg), Color.green(bg), Color.blue(bg))
        return BilingualBlock(
            rect = r,
            original = original,
            translated = translated,
            background = fill,
            foreground = fg,
            normLeft = r.left.toFloat() / w.toFloat(),
            normTop = r.top.toFloat() / h.toFloat(),
            normRight = r.right.toFloat() / w.toFloat(),
            normBottom = r.bottom.toFloat() / h.toFloat(),
        )
    }

    /** Translates a single page (using one batch request for all bubbles on the page) and caches permanently. */
    suspend fun translatePage(
        bitmap: Bitmap,
        key: String,
        script: OcrScript,
        target: String,
        force: Boolean = false,
    ): List<BilingualBlock> {
        if (!force) {
            synchronized(cache) { cache[key] }?.let { return it }
            val fromDisk = withContext(Dispatchers.IO) { diskRead(key) }
            if (fromDisk != null) {
                synchronized(cache) { cache[key] = fromDisk }
                return fromDisk
            }
        }
        if (bitmap.isRecycled) return emptyList()
        val ocr = withContext(Dispatchers.Default) { OcrEngine.recognizeSmart(bitmap, script) }
        val blocks = ocr.blocks
        if (blocks.isEmpty()) {
            // Cache silent pages as empty list so scrolling back never flashes a spinner again.
            withContext(Dispatchers.IO) { storePage(key, emptyList()) }
            return emptyList()
        }
        val pageLang = ocr.lang
        val seriesKey = key.substringBefore('#')
        val context = contextFor(seriesKey)
        val prepared = blocks.mapNotNull { block ->
            val blockLang = Translator.detectLanguage(block.text).let { if (it == "auto") pageLang else it }
            val cleaned = Translator.cleanText(block.text, blockLang)
            if (cleaned.isEmpty()) null else Triple(block, blockLang, cleaned)
        }
        if (prepared.isEmpty()) {
            withContext(Dispatchers.IO) { storePage(key, emptyList()) }
            return emptyList()
        }
        val results = arrayOfNulls<String>(prepared.size)
        if (Translator.engine == TranslationEngine.GEMINI_AI) {
            // Send EVERY bubble on the page in ONE single structured request regardless of mixed script.
            val texts = Translator.translateBlocks(
                texts = prepared.map { it.third },
                target = target,
                source = pageLang,
                context = context,
                glossaryText = Translator.glossary,
            )
            prepared.indices.forEach { i ->
                val text = texts.getOrNull(i)
                if (!text.isNullOrBlank()) results[i] = applyGlossary(text)
            }
        } else {
            coroutineScope {
                prepared.withIndex().groupBy { (_, item) ->
                    when (item.second) {
                        "ja", "ko", "zh-CN" -> item.second
                        else -> "auto"
                    }
                }.forEach { (lang, group) ->
                    launch(Dispatchers.IO) {
                        val texts = Translator.translateBlocks(
                            group.map { it.value.third },
                            target,
                            lang,
                            context = context,
                            glossaryText = Translator.glossary,
                        )
                        group.forEachIndexed { i, (index, _) ->
                            val text = texts.getOrNull(i)
                            if (!text.isNullOrBlank()) results[index] = applyGlossary(text)
                        }
                    }
                }
            }
        }
        val translated = prepared.mapIndexedNotNull { index, item ->
            val text = results[index] ?: return@mapIndexedNotNull null
            makeBlock(bitmap, item.first.rect, item.third, text)
        }
        // Only cache when we actually got translations (or no AI error happened), so transient errors can retry cleanly.
        if (translated.isNotEmpty() || Translator.lastAiError == null) {
            rememberContext(seriesKey, prepared.map { it.third })
            withContext(Dispatchers.IO) { storePage(key, translated) }
        }
        return translated
    }

    private data class PendingBubble(
        val pageIndex: Int,
        val rect: Rect,
        val original: String,
        val bg: Int,
        val fg: Int,
        val normLeft: Float,
        val normTop: Float,
        val normRight: Float,
        val normBottom: Float,
    )

    /**
     * Whole-chapter batch translator:
     * 1) Runs OCR on all uncached pages.
     * 2) Packs ALL speech bubbles from the entire chapter into ONE Gemini AI request
     *    (chunked only if >110 bubbles to stay safely inside maxOutputTokens).
     * 3) Saves every page persistently with normalized anchors so scrolling is 100% instant.
     */
    suspend fun translateChapterBatch(
        pageUrls: List<String>,
        script: OcrScript,
        target: String,
        force: Boolean = false,
        loadBitmap: suspend (Int, String) -> Bitmap?,
        onProgress: (done: Int, total: Int, phaseLabel: String) -> Unit,
    ): ChapterBatchResult {
        if (pageUrls.isEmpty()) return ChapterBatchResult(0, 0)
        val total = pageUrls.size
        val keys = pageUrls.map { stableKey(it, 0, script, target, Translator.engine) }
        val pendingByPage = LinkedHashMap<Int, List<PendingBubble>>()
        val langVotes = HashMap<String, Int>()
        val emptyPages = ArrayList<Int>()

        for (i in pageUrls.indices) {
            onProgress(i + 1, total, "${i + 1}/$total")
            val key = keys[i]
            if (!force) {
                val ramHit = synchronized(cache) { cache[key] }
                val diskHit = if (ramHit == null) withContext(Dispatchers.IO) { diskRead(key) } else ramHit
                if (diskHit != null) {
                    if (ramHit == null) synchronized(cache) { cache[key] = diskHit }
                    continue
                }
            }
            val bmp = loadBitmap(i, pageUrls[i]) ?: continue
            if (bmp.isRecycled) continue
            val ocr = withContext(Dispatchers.Default) { OcrEngine.recognizeSmart(bmp, script) }
            if (ocr.lang != "auto") langVotes[ocr.lang] = (langVotes[ocr.lang] ?: 0) + 1
            val w = bmp.width.coerceAtLeast(1)
            val h = bmp.height.coerceAtLeast(1)
            val items = ocr.blocks.mapNotNull { block ->
                val blockLang = Translator.detectLanguage(block.text).let { if (it == "auto") ocr.lang else it }
                val cleaned = Translator.cleanText(block.text, blockLang)
                if (cleaned.isEmpty()) return@mapNotNull null
                val pad = max(4, (minOf(block.rect.width(), block.rect.height()) * 0.08f).toInt())
                val r = Rect(
                    (block.rect.left - pad).coerceAtLeast(0),
                    (block.rect.top - pad).coerceAtLeast(0),
                    (block.rect.right + pad).coerceAtMost(w),
                    (block.rect.bottom + pad).coerceAtMost(h),
                )
                val bg = sampleBackground(bmp, block.rect)
                val fg = if (luminance(bg) < 120) Color.rgb(246, 246, 250) else Color.rgb(16, 16, 22)
                val fill = Color.argb(248, Color.red(bg), Color.green(bg), Color.blue(bg))
                PendingBubble(
                    pageIndex = i,
                    rect = r,
                    original = cleaned,
                    bg = fill,
                    fg = fg,
                    normLeft = r.left.toFloat() / w.toFloat(),
                    normTop = r.top.toFloat() / h.toFloat(),
                    normRight = r.right.toFloat() / w.toFloat(),
                    normBottom = r.bottom.toFloat() / h.toFloat(),
                )
            }
            if (items.isEmpty()) emptyPages.add(i)
            else pendingByPage[i] = items
        }

        // Persist silent pages immediately.
        withContext(Dispatchers.IO) {
            emptyPages.forEach { idx -> storePage(keys[idx], emptyList()) }
        }

        val allBubbles = pendingByPage.values.flatten()
        if (allBubbles.isEmpty()) {
            version.intValue++
            return ChapterBatchResult(emptyPages.size, 0, null)
        }

        val dominantLang = langVotes.maxByOrNull { it.value }?.key ?: "auto"
        val translations = arrayOfNulls<String>(allBubbles.size)
        var lastErr: String? = null
        val chunks = allBubbles.indices.chunked(MAX_BUBBLES_PER_BATCH)
        for ((ci, chunkIdx) in chunks.withIndex()) {
            onProgress(ci + 1, chunks.size, "AI ${ci + 1}/${chunks.size}")
            val slice = chunkIdx.map { allBubbles[it].original }
            val result = Translator.translateBlocks(
                texts = slice,
                target = target,
                source = dominantLang,
                context = "",
                glossaryText = Translator.glossary,
            )
            if (Translator.lastAiError != null) {
                lastErr = Translator.lastAiError
                break
            }
            chunkIdx.forEachIndexed { local, globalIdx ->
                val text = result.getOrNull(local)
                if (!text.isNullOrBlank()) translations[globalIdx] = applyGlossary(text)
            }
        }

        if (lastErr != null) {
            version.intValue++
            return ChapterBatchResult(0, 0, lastErr)
        }

        var cursor = 0
        var savedPages = emptyPages.size
        var savedBubbles = 0
        withContext(Dispatchers.IO) {
            pendingByPage.forEach { (pageIdx, items) ->
                val pageBlocks = items.mapNotNull { item ->
                    val tr = translations[cursor++]
                    if (tr.isNullOrBlank()) return@mapNotNull null
                    savedBubbles++
                    BilingualBlock(
                        rect = item.rect,
                        original = item.original,
                        translated = tr,
                        background = item.bg,
                        foreground = item.fg,
                        normLeft = item.normLeft,
                        normTop = item.normTop,
                        normRight = item.normRight,
                        normBottom = item.normBottom,
                    )
                }
                storePage(keys[pageIdx], pageBlocks)
                savedPages++
            }
        }
        version.intValue++
        return ChapterBatchResult(savedPages, savedBubbles, null)
    }

    /** Average color of the block border = the bubble / panel color behind the text. */
    fun sampleBackground(bitmap: Bitmap, box: Rect): Int {
        val bw = bitmap.width
        val bh = bitmap.height
        if (bw <= 0 || bh <= 0) return Color.WHITE
        val l = box.left.coerceIn(0, bw - 1)
        val t = box.top.coerceIn(0, bh - 1)
        val r = box.right.coerceIn(l + 1, bw)
        val b = box.bottom.coerceIn(t + 1, bh)
        val band = max(1, minOf(r - l, b - t) / 8)
        var sr = 0
        var sg = 0
        var sb = 0
        var n = 0
        fun add(x: Int, y: Int) {
            val c = bitmap.getPixel(x.coerceIn(0, bw - 1), y.coerceIn(0, bh - 1))
            sr += Color.red(c)
            sg += Color.green(c)
            sb += Color.blue(c)
            n++
        }
        val stepX = max(1, (r - l) / 24)
        var x = l
        while (x < r) {
            for (d in 0 until band) {
                add(x, t + d)
                add(x, b - 1 - d)
            }
            x += stepX
        }
        val stepY = max(1, (b - t) / 24)
        var y = t
        while (y < b) {
            for (d in 0 until band) {
                add(l + d, y)
                add(r - 1 - d, y)
            }
            y += stepY
        }
        if (n == 0) return Color.WHITE
        return Color.rgb(sr / n, sg / n, sb / n)
    }

    fun luminance(color: Int): Int =
        (Color.red(color) * 299 + Color.green(color) * 587 + Color.blue(color) * 114) / 1000
}
