package com.vibecomics.app.data

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.TextRecognizer
import com.google.mlkit.vision.text.chinese.ChineseTextRecognizerOptions
import com.google.mlkit.vision.text.japanese.JapaneseTextRecognizerOptions
import com.google.mlkit.vision.text.korean.KoreanTextRecognizerOptions
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import com.vibecomics.app.core.OcrScript
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.concurrent.ConcurrentHashMap
import kotlin.coroutines.resume

/** One detected speech bubble / text block on a page, in bitmap pixel coordinates. */
data class OcrBlock(val text: String, val rect: Rect)

/** OCR result: detected blocks + the guessed source language ("ja", "ko", "zh-CN" or "auto"). */
data class OcrResult(val blocks: List<OcrBlock>, val lang: String = "auto")

/**
 * On-device OCR with ML Kit. Models are bundled in the APK, so recognition works offline.
 * AUTO runs every script model in parallel, picks the one that actually read the page and
 * detects the source language from the recognized text, which makes translation far more
 * accurate than forcing a language per page.
 */
object OcrEngine {
    private val clients = ConcurrentHashMap<OcrScript, TextRecognizer>()
    private val locks = ConcurrentHashMap<OcrScript, Mutex>()

    private fun recognizerFor(script: OcrScript): TextRecognizer = clients.getOrPut(script) {
        when (script) {
            OcrScript.JAPANESE -> TextRecognition.getClient(JapaneseTextRecognizerOptions.Builder().build())
            OcrScript.KOREAN -> TextRecognition.getClient(KoreanTextRecognizerOptions.Builder().build())
            OcrScript.CHINESE -> TextRecognition.getClient(ChineseTextRecognizerOptions.Builder().build())
            else -> TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        }
    }

    suspend fun recognize(bitmap: Bitmap, script: OcrScript): List<OcrBlock> =
        recognizeSmart(bitmap, script).blocks

    /**
     * Extracts the text inside a fractional rectangle of the page (used by the highlight engine).
     * The crop is upscaled and contrast-boosted first so small lettering is read correctly.
     */
    suspend fun recognizeRegion(bitmap: Bitmap, rect: RectF, script: OcrScript): String {
        if (bitmap.isRecycled) return ""
        val l = (rect.left.coerceIn(0f, 1f) * bitmap.width).toInt().coerceIn(0, bitmap.width - 1)
        val t = (rect.top.coerceIn(0f, 1f) * bitmap.height).toInt().coerceIn(0, bitmap.height - 1)
        val r = (rect.right.coerceIn(0f, 1f) * bitmap.width).toInt().coerceIn(l + 1, bitmap.width)
        val b = (rect.bottom.coerceIn(0f, 1f) * bitmap.height).toInt().coerceIn(t + 1, bitmap.height)
        val crop = runCatching { Bitmap.createBitmap(bitmap, l, t, r - l, b - t) }.getOrNull() ?: return ""
        val minW = 720
        val scaled = if (crop.width < minW) {
            val f = (minW.toFloat() / crop.width).coerceIn(1f, 3f)
            runCatching { Bitmap.createScaledBitmap(crop, (crop.width * f).toInt(), (crop.height * f).toInt(), true) }.getOrNull() ?: crop
        } else crop
        val result = runCatching { recognizeSmart(scaled, script) }.getOrNull()
        if (scaled !== crop && !scaled.isRecycled) scaled.recycle()
        if (crop !== bitmap && !crop.isRecycled) crop.recycle()
        return result?.let { r0 -> cleanBlocks(r0.blocks).joinToString("\n") { it.text } }.orEmpty()
    }

    /** High-contrast grayscale-leaning pass for standard black/colored lettering on light bubbles. */
    private fun prepareForOcr(bitmap: Bitmap): Bitmap {
        return runCatching {
            val out = Bitmap.createBitmap(bitmap.width, bitmap.height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(out)
            val paint = Paint(Paint.FILTER_BITMAP_FLAG)
            val contrast = 1.42f
            val offset = 128f * (1f - contrast)
            val cm = ColorMatrix().apply {
                setSaturation(0.18f)
                postConcat(
                    ColorMatrix(
                        floatArrayOf(
                            contrast, 0f, 0f, 0f, offset,
                            0f, contrast, 0f, 0f, offset,
                            0f, 0f, contrast, 0f, offset,
                            0f, 0f, 0f, 1f, 0f,
                        )
                    )
                )
            }
            paint.colorFilter = ColorMatrixColorFilter(cm)
            canvas.drawBitmap(bitmap, 0f, 0f, paint)
            out
        }.getOrElse { bitmap }
    }

    /** Inverted high-contrast pass that picks up white/glowing/stylized text on dark or colored panels. */
    private fun prepareInvertedForOcr(bitmap: Bitmap): Bitmap {
        return runCatching {
            val out = Bitmap.createBitmap(bitmap.width, bitmap.height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(out)
            val paint = Paint(Paint.FILTER_BITMAP_FLAG)
            val contrast = -1.35f
            val offset = 255f + 128f * (1f + contrast)
            val cm = ColorMatrix().apply {
                setSaturation(0.12f)
                postConcat(
                    ColorMatrix(
                        floatArrayOf(
                            contrast, 0f, 0f, 0f, offset,
                            0f, contrast, 0f, 0f, offset,
                            0f, 0f, contrast, 0f, offset,
                            0f, 0f, 0f, 1f, 0f,
                        )
                    )
                )
            }
            paint.colorFilter = ColorMatrixColorFilter(cm)
            canvas.drawBitmap(bitmap, 0f, 0f, paint)
            out
        }.getOrElse { bitmap }
    }

    /** Merges blocks found in a secondary pass (e.g. inverted dark-bubble scan) if they don't heavily overlap pass 1. */
    fun mergeSecondaryPass(primary: List<OcrBlock>, secondary: List<OcrBlock>): List<OcrBlock> {
        if (secondary.isEmpty()) return primary
        if (primary.isEmpty()) return secondary
        val out = ArrayList<OcrBlock>(primary.size + secondary.size)
        out.addAll(primary)
        for (cand in secondary) {
            val overlapped = primary.any { existing ->
                val ix = minOf(existing.rect.right, cand.rect.right) - maxOf(existing.rect.left, cand.rect.left)
                val iy = minOf(existing.rect.bottom, cand.rect.bottom) - maxOf(existing.rect.top, cand.rect.top)
                if (ix <= 0 || iy <= 0) return@any false
                val inter = ix.toFloat() * iy.toFloat()
                val minArea = minOf(
                    existing.rect.width().toFloat() * existing.rect.height().toFloat(),
                    cand.rect.width().toFloat() * cand.rect.height().toFloat(),
                ).coerceAtLeast(1f)
                inter >= minArea * 0.35f
            }
            if (!overlapped) out.add(cand)
        }
        return out
    }

    private suspend fun runPrepared(bitmap: Bitmap, script: OcrScript): List<OcrBlock> {
        val prepared = prepareForOcr(bitmap)
        val mainBlocks = runRaw(prepared, script)
        if (prepared !== bitmap && !prepared.isRecycled) prepared.recycle()
        // Secondary inverted pass catches white-on-dark and stylized neon/gradient captions.
        val inverted = prepareInvertedForOcr(bitmap)
        val darkBlocks = runRaw(inverted, script)
        if (inverted !== bitmap && !inverted.isRecycled) inverted.recycle()
        return mergeSecondaryPass(mainBlocks, darkBlocks)
    }

    suspend fun recognizeSmart(bitmap: Bitmap, script: OcrScript): OcrResult {
        if (bitmap.isRecycled) return OcrResult(emptyList(), "auto")
        if (script != OcrScript.AUTO) {
            val blocks = runCatching { runUpscaled(bitmap, script) }.getOrDefault(emptyList())
            val lang = when (script) {
                OcrScript.JAPANESE -> "ja"
                OcrScript.KOREAN -> "ko"
                OcrScript.CHINESE -> "zh-CN"
                else -> "auto"
            }
            return OcrResult(cleanBlocks(blocks, lang), lang)
        }
        val scripts = listOf(OcrScript.JAPANESE, OcrScript.KOREAN, OcrScript.CHINESE, OcrScript.LATIN)
        // Long webtoon strips: detect the script once on a small band, then read all tiles with
        // that single model. Running every model on every tile was slow and could fail on very
        // tall images, which is why translation often showed nothing on webtoon pages.
        if (bitmap.height > 2400) {
            val bandH = minOf(bitmap.height, 1800)
            val band = runCatching { Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bandH) }.getOrNull()
            if (band != null) {
                val candidates: Map<OcrScript, List<OcrBlock>> = coroutineScope {
                    scripts.map { s ->
                        async { s to runCatching { runUpscaled(band, s) }.getOrDefault(emptyList()) }
                    }.awaitAll().toMap()
                }
                val sample = pickBest(candidates)
                if (band !== bitmap && !band.isRecycled) band.recycle()
                if (sample.blocks.isNotEmpty()) {
                    val chosen = when {
                        sample.lang == "ja" -> OcrScript.JAPANESE
                        sample.lang == "ko" -> OcrScript.KOREAN
                        sample.lang == "zh-CN" -> OcrScript.CHINESE
                        else -> OcrScript.LATIN
                    }
                    val rest = runCatching { runUpscaled(bitmap, chosen) }.getOrDefault(emptyList())
                    // The band was read by every model; use the chosen model's own pass over
                    // the whole page so boxes and text stay consistent.
                    if (rest.isNotEmpty()) return OcrResult(cleanBlocks(rest, sample.lang), sample.lang)
                    return sample
                }
            }
        }
        val fullCandidates: Map<OcrScript, List<OcrBlock>> = coroutineScope {
            scripts.map { s ->
                async { s to runCatching { runUpscaled(bitmap, s) }.getOrDefault(emptyList()) }
            }.awaitAll().toMap()
        }
        return pickBest(fullCandidates)
    }

    /** Pure decision logic so it can be unit-tested on the JVM. */
    fun pickBest(candidates: Map<OcrScript, List<OcrBlock>>): OcrResult {
        fun stats(script: OcrScript): Triple<Int, Int, Double> {
            var letters = 0
            var match = 0
            var weight = 0.0
            for (b in candidates[script].orEmpty()) {
                for (ch in b.text) {
                    if (!ch.isLetter()) continue
                    letters++
                    val ok = when (script) {
                        OcrScript.JAPANESE -> isKana(ch) || isHan(ch)
                        OcrScript.CHINESE -> isHan(ch)
                        OcrScript.KOREAN -> isHangul(ch)
                        OcrScript.LATIN -> ch.code < 0x250
                        else -> false
                    }
                    if (ok) {
                        match++
                        weight += 1.0
                    }
                }
            }
            return Triple(letters, match, weight)
        }
        fun good(script: OcrScript, minLetters: Int = 2, ratio: Double = 0.55): Boolean {
            val (letters, match, _) = stats(script)
            return letters >= minLetters && match >= letters * ratio
        }
        val chosen = when {
            good(OcrScript.JAPANESE, 4) -> OcrScript.JAPANESE
            good(OcrScript.KOREAN, 4) -> OcrScript.KOREAN
            good(OcrScript.CHINESE, 4) -> OcrScript.CHINESE
            good(OcrScript.LATIN, 2, 0.5) -> OcrScript.LATIN
            else -> {
                // Nothing looks clean: take the candidate with the most matched letters.
                listOf(OcrScript.JAPANESE, OcrScript.LATIN, OcrScript.KOREAN, OcrScript.CHINESE)
                    .maxByOrNull { stats(it).second }
                    ?: OcrScript.LATIN
            }
        }
        val rawBlocks = candidates[chosen].orEmpty()
        val joinedRaw = rawBlocks.joinToString(" ") { it.text }
        val detected = Translator.detectLanguage(joinedRaw)
        val lang = when {
            detected == "ja" || detected == "ko" || detected == "zh-CN" -> detected
            chosen == OcrScript.JAPANESE && detected != "auto" -> detected
            chosen == OcrScript.KOREAN -> "ko"
            chosen == OcrScript.CHINESE -> "zh-CN"
            else -> "auto"
        }
        return OcrResult(cleanBlocks(rawBlocks, lang), lang)
    }

    private fun isKana(ch: Char): Boolean = ch in '\u3040'..'\u30FF'
    private fun isHan(ch: Char): Boolean = ch in '\u4E00'..'\u9FFF' || ch in '\uF900'..'\uFAFF'
    private fun isHangul(ch: Char): Boolean = ch in '\uAC00'..'\uD7AF' || ch in '\u1100'..'\u11FF'

    /** Drops tiny boxes / decorative noise, joins bubble fragments and sorts in natural reading order. */
    private fun cleanBlocks(blocks: List<OcrBlock>, lang: String = "auto"): List<OcrBlock> {
        val useful = blocks.filter { b ->
            val letters = b.text.count { it.isLetter() }
            val hasCjk = b.text.any { isKana(it) || isHan(it) || isHangul(it) }
            val hasContent = letters >= 2 || (hasCjk && letters >= 1) || (letters >= 1 && b.text.any { it == '!' || it == '?' })
            hasContent && b.rect.width() >= 8 && b.rect.height() >= 8
        }
        val merged = mergeNearby(useful)
        // Japanese manga reads right-to-left within each vertical band; manhwa/comics read left-to-right.
        return if (lang == "ja") {
            merged.sortedWith(compareBy({ it.rect.top / 90 }, { -it.rect.left }))
        } else {
            merged.sortedWith(compareBy({ it.rect.top / 36 }, { it.rect.left }))
        }
    }

    /**
     * Joins blocks that sit in the same speech bubble. ML Kit often splits one sentence into
     * several blocks (one per line or per column); translating the pieces separately is what
     * made the translation look cut and unnatural, so they are merged before translating.
     * Pure function, unit tested on the JVM.
     */
    fun mergeNearby(blocks: List<OcrBlock>): List<OcrBlock> {
        if (blocks.size <= 1) return blocks
        val groups = ArrayList(blocks)
        var changed = true
        while (changed) {
            changed = false
            loop@ for (i in groups.indices) {
                for (j in i + 1 until groups.size) {
                    val a = groups[i]
                    val b = groups[j]
                    if (!sameBubble(a.rect, b.rect)) continue
                    val text = if (a.rect.top <= b.rect.top) "${a.text}\n${b.text}" else "${b.text}\n${a.text}"
                    val rect = Rect(a.rect)
                    rect.union(b.rect)
                    groups[i] = OcrBlock(text, rect)
                    groups.removeAt(j)
                    changed = true
                    break@loop
                }
            }
        }
        return groups
    }

    /** True when two boxes very likely belong to the same speech bubble. */
    fun sameBubble(a: Rect, b: Rect): Boolean {
        if (a.isEmpty || b.isEmpty) return false
        val minW = minOf(a.width(), b.width()).coerceAtLeast(1)
        val minH = minOf(a.height(), b.height()).coerceAtLeast(1)
        val gapY = maxOf(0, maxOf(a.top, b.top) - minOf(a.bottom, b.bottom))
        val gapX = maxOf(0, maxOf(a.left, b.left) - minOf(a.right, b.right))
        if (gapY > minH * 0.32f) return false
        if (gapX > minW * 0.25f) return false
        val overlapX = minOf(a.right, b.right) - maxOf(a.left, b.left)
        val overlapY = minOf(a.bottom, b.bottom) - maxOf(a.top, b.top)
        // Side by side (same row) or stacked (same column) inside one bubble.
        return overlapX >= minW * 0.4f || overlapY >= minH * 0.4f
    }

    /**
     * OCR works much better on bigger pixels: small pages are scaled up before recognition and
     * the boxes are mapped back to the original page size afterwards.
     */
    private suspend fun runUpscaled(bitmap: Bitmap, script: OcrScript): List<OcrBlock> {
        val w = bitmap.width
        val h = bitmap.height
        if (w <= 0 || h <= 0) return emptyList()
        // Tall webtoon strips are split into overlapping tiles: ML Kit reads them much better
        // and memory stays small instead of scaling the whole tall page up.
        if (h > 2200) {
            val tileH = 1600
            val overlap = 200
            val out = ArrayList<OcrBlock>()
            var y = 0
            while (y < h) {
                val th = minOf(tileH, h - y)
                val tile = runCatching { Bitmap.createBitmap(bitmap, 0, y, w, th) }.getOrNull()
                    ?: return runPrepared(bitmap, script)
                val blocks = runCatching { runPrepared(tile, script) }.getOrDefault(emptyList())
                if (tile !== bitmap && !tile.isRecycled) tile.recycle()
                for (b in blocks) {
                    val r = Rect(b.rect)
                    r.offset(0, y)
                    out.add(OcrBlock(b.text, r))
                }
                if (y + th >= h) break
                y += tileH - overlap
            }
            return dedupeOverlap(out)
        }
        val factor = if (w < 1200 && h < 2200) (1200f / w).coerceIn(1f, 2.5f) else 1f
        if (factor <= 1.05f) return runPrepared(bitmap, script)
        val scaled = runCatching {
            Bitmap.createScaledBitmap(bitmap, (w * factor).toInt(), (h * factor).toInt(), true)
        }.getOrNull() ?: return runPrepared(bitmap, script)
        val blocks = runCatching { runPrepared(scaled, script) }.getOrDefault(emptyList())
        if (scaled !== bitmap && !scaled.isRecycled) scaled.recycle()
        return blocks.map { b ->
            OcrBlock(
                b.text,
                Rect(
                    (b.rect.left / factor).toInt(),
                    (b.rect.top / factor).toInt(),
                    (b.rect.right / factor).toInt(),
                    (b.rect.bottom / factor).toInt(),
                ),
            )
        }
    }

    /** Removes the same bubble read twice inside the tile overlap band. */
    private fun dedupeOverlap(blocks: List<OcrBlock>): List<OcrBlock> {
        if (blocks.size <= 1) return blocks
        val out = ArrayList<OcrBlock>(blocks.size)
        for (b in blocks) {
            var duplicate = false
            for (i in out.indices) {
                val a = out[i]
                if (a.text != b.text) continue
                val ix = minOf(a.rect.right, b.rect.right) - maxOf(a.rect.left, b.rect.left)
                val iy = minOf(a.rect.bottom, b.rect.bottom) - maxOf(a.rect.top, b.rect.top)
                if (ix <= 0 || iy <= 0) continue
                val inter = ix * iy
                val minArea = minOf(a.rect.width() * a.rect.height(), b.rect.width() * b.rect.height())
                    .coerceAtLeast(1)
                if (inter >= minArea * 0.45f) {
                    // Keep the taller box (the one not cut by the tile edge).
                    if (b.rect.height() > a.rect.height()) out[i] = b
                    duplicate = true
                    break
                }
            }
            if (!duplicate) out.add(b)
        }
        return out
    }

    private suspend fun runRaw(bitmap: Bitmap, script: OcrScript): List<OcrBlock> {
        val lock = locks.getOrPut(script) { Mutex() }
        return lock.withLock {
            suspendCancellableCoroutine { cont ->
                val recognizer = recognizerFor(script)
                val image = InputImage.fromBitmap(bitmap, 0)
                recognizer.process(image)
                    .addOnSuccessListener { result ->
                        val blocks = result.textBlocks.mapNotNull { block ->
                            val box = block.boundingBox ?: return@mapNotNull null
                            val text = block.lines.joinToString("\n") { it.text }.trim()
                            val letters = text.count { it.isLetter() }
                            val hasCjk = text.any { isKana(it) || isHan(it) || isHangul(it) }
                            val ok = letters >= 2 || (hasCjk && letters >= 1) || (letters >= 1 && text.any { it == '!' || it == '?' })
                            if (!ok || box.width() < 8 || box.height() < 8) null
                            else OcrBlock(text, Rect(box))
                        }
                        if (cont.isActive) cont.resume(blocks)
                    }
                    .addOnFailureListener {
                        if (cont.isActive) cont.resume(emptyList())
                    }
            }
        }
    }
}
