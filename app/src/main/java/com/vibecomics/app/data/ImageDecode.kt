package com.vibecomics.app.data

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.RectF
import android.util.LruCache
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.io.File
import java.io.InputStream
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.abs

/** Picks the largest power-of-two sample size that still decodes at least the requested size. */
fun sampleSizeFor(w: Int, h: Int, reqW: Int, reqH: Int): Int {
    if (w <= 0 || h <= 0) return 1
    val rw = reqW.coerceAtLeast(1)
    val rh = reqH.coerceAtLeast(1)
    var sample = 1
    while (w / (sample * 2) >= rw && h / (sample * 2) >= rh) sample *= 2
    return sample
}

fun decodeBytes(bytes: ByteArray, reqW: Int, reqH: Int): Bitmap? {
    if (bytes.isEmpty()) return null
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
    val opts = BitmapFactory.Options().apply {
        inJustDecodeBounds = false
        inSampleSize = sampleSizeFor(bounds.outWidth, bounds.outHeight, reqW, reqH)
        inPreferredConfig = Bitmap.Config.ARGB_8888
    }
    return try {
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
    } catch (e: OutOfMemoryError) {
        null
    } catch (e: Exception) {
        null
    }
}

fun decodeStream(input: InputStream, reqW: Int, reqH: Int): Bitmap? =
    runCatching { decodeBytes(input.readBytes(), reqW, reqH) }.getOrNull()

/**
 * Decodes a webtoon / comic image by width only. Very tall strips keep their full height, but
 * images much wider than the screen are sampled down so memory stays small and the whole
 * image is still shown (never cropped).
 */
fun decodeOnline(bytes: ByteArray, reqW: Int): Bitmap? {
    if (bytes.isEmpty()) return null
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    runCatching { BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds) }
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
    var sample = 1
    val rw = reqW.coerceAtLeast(320)
    while (bounds.outWidth / (sample * 2) >= rw && bounds.outHeight / (sample * 2) >= rw) sample *= 2
    var attempts = 0
    while (attempts < 3) {
        val opts = BitmapFactory.Options().apply {
            inJustDecodeBounds = false
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        try {
            return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
        } catch (e: OutOfMemoryError) {
            sample *= 2
            attempts++
        } catch (e: Exception) {
            return null
        }
    }
    return null
}

/**
 * Splits ultra-tall webtoon bitmaps into vertical tiles so Android hardware Canvas
 * never clips or blanks out the bottom of strips taller than GPU MAX_TEXTURE_SIZE.
 */
fun sliceTallBitmap(src: Bitmap, maxTileHeight: Int = 2048): List<Bitmap> {
    if (src.isRecycled || src.width <= 0 || src.height <= 0) return emptyList()
    if (src.height <= 3600) return listOf(src)
    val tiles = ArrayList<Bitmap>()
    var y = 0
    while (y < src.height) {
        val h = minOf(maxTileHeight, src.height - y)
        val tile = runCatching { Bitmap.createBitmap(src, 0, y, src.width, h) }.getOrNull()
            ?: return listOf(src)
        tiles.add(tile)
        y += h
    }
    return tiles
}

fun decodeFile(file: File, reqW: Int, reqH: Int): Bitmap? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    runCatching { BitmapFactory.decodeFile(file.absolutePath, bounds) }
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
    val opts = BitmapFactory.Options().apply {
        inJustDecodeBounds = false
        inSampleSize = sampleSizeFor(bounds.outWidth, bounds.outHeight, reqW, reqH)
        inPreferredConfig = Bitmap.Config.ARGB_8888
    }
    return try {
        BitmapFactory.decodeFile(file.absolutePath, opts)
    } catch (e: OutOfMemoryError) {
        null
    } catch (e: Exception) {
        null
    }
}

fun boundsBytes(bytes: ByteArray): Pair<Int, Int>? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    runCatching { BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds) }
    return if (bounds.outWidth > 0 && bounds.outHeight > 0) bounds.outWidth to bounds.outHeight else null
}

fun boundsStream(input: InputStream): Pair<Int, Int>? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    runCatching { BitmapFactory.decodeStream(input, null, bounds) }
    return if (bounds.outWidth > 0 && bounds.outHeight > 0) bounds.outWidth to bounds.outHeight else null
}

fun boundsFile(file: File): Pair<Int, Int>? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    runCatching { BitmapFactory.decodeFile(file.absolutePath, bounds) }
    return if (bounds.outWidth > 0 && bounds.outHeight > 0) bounds.outWidth to bounds.outHeight else null
}

/**
 * Detects uniform (usually white) page margins by looking at the borders of a tiny
 * downscaled copy. Returns crop fractions relative to the full page.
 */
object CropDetector {
    val FULL = RectF(0f, 0f, 1f, 1f)
    private val cache = object : LruCache<String, RectF>(128) {}

    fun detect(bitmap: Bitmap, key: String): RectF {
        cache.get(key)?.let { return it }
        val rect = runCatching { analyze(bitmap) }.getOrDefault(FULL)
        cache.put(key, rect)
        return rect
    }

    fun clear() = cache.evictAll()

    private fun analyze(src: Bitmap): RectF {
        if (src.width < 16 || src.height < 16) return FULL
        val maxSide = 140
        val scale = maxSide.toFloat() / maxOf(src.width, src.height)
        val w = (src.width * scale).toInt().coerceIn(16, src.width)
        val h = (src.height * scale).toInt().coerceIn(16, src.height)
        val small = Bitmap.createScaledBitmap(src, w, h, true)
        val px = IntArray(w * h)
        small.getPixels(px, 0, w, 0, 0, w, h)
        if (small !== src) small.recycle()

        var sr = 0
        var sg = 0
        var sb = 0
        var n = 0
        fun sample(color: Int) {
            sr += (color shr 16) and 0xFF
            sg += (color shr 8) and 0xFF
            sb += color and 0xFF
            n++
        }
        for (x in 0 until w) {
            sample(px[x])
            sample(px[(h - 1) * w + x])
        }
        for (y in 0 until h) {
            sample(px[y * w])
            sample(px[y * w + w - 1])
        }
        val bgR = sr / n
        val bgG = sg / n
        val bgB = sb / n

        fun diff(c: Int): Int {
            val r = (c shr 16) and 0xFF
            val g = (c shr 8) and 0xFF
            val b = c and 0xFF
            return abs(r - bgR) + abs(g - bgG) + abs(b - bgB)
        }

        val threshold = 72
        val minRow = (w * 0.035f).toInt().coerceAtLeast(1)
        val minCol = (h * 0.035f).toInt().coerceAtLeast(1)

        fun rowHasContent(y: Int): Boolean {
            var count = 0
            val base = y * w
            for (x in 0 until w) if (diff(px[base + x]) > threshold) count++
            return count >= minRow
        }

        fun colHasContent(x: Int): Boolean {
            var count = 0
            for (y in 0 until h) if (diff(px[y * w + x]) > threshold) count++
            return count >= minCol
        }

        var top = 0
        while (top < h && !rowHasContent(top)) top++
        var bottom = h - 1
        while (bottom > top && !rowHasContent(bottom)) bottom--
        var left = 0
        while (left < w && !colHasContent(left)) left++
        var right = w - 1
        while (right > left && !colHasContent(right)) right--
        if (top >= bottom || left >= right) return FULL

        // Keep a tiny breathing margin so art is never clipped at the edge.
        val padX = 0.008f
        val padY = 0.008f
        val l = (left.toFloat() / w - padX).coerceIn(0f, 1f)
        val t = (top.toFloat() / h - padY).coerceIn(0f, 1f)
        val r = ((right + 1f) / w + padX).coerceIn(0f, 1f)
        val b = ((bottom + 1f) / h + padY).coerceIn(0f, 1f)
        val rect = RectF(l, t, r, b)
        // Never crop away more than 80% of the page: full-bleed art must stay intact.
        if (rect.width() * rect.height() < 0.2f) return FULL
        // If we barely crop anything, skip it to keep the layout calm.
        if (rect.left < 0.01f && rect.top < 0.01f && rect.right > 0.99f && rect.bottom > 0.99f) return FULL
        return rect
    }
}

/** Memory cache for decoded pages, thumbnails and covers. */
object PageCache {
    private val mem = object : LruCache<String, Bitmap>(memBudgetKb()) {
        override fun sizeOf(key: String, value: Bitmap): Int = (value.byteCount / 1024).coerceAtLeast(1)
    }

    private val thumbs = object : LruCache<String, Bitmap>(14 * 1024) {
        override fun sizeOf(key: String, value: Bitmap): Int = (value.byteCount / 1024).coerceAtLeast(1)
    }

    private fun memBudgetKb(): Int =
        ((Runtime.getRuntime().maxMemory() / 1024L) / 4L).toInt().coerceIn(32 * 1024, 220 * 1024)

    private fun key(path: String, index: Int, w: Int, h: Int, enhance: Int = 0) =
        "$path#$index#${w}x$h#q$enhance"

    private val inflight = ConcurrentHashMap<String, CompletableDeferred<Bitmap?>>()
    private val dimsCache = object : LruCache<String, Pair<Int, Int>>(512) {}
    private val decodeGate = Semaphore(3)
    private val coverGate = Semaphore(2)
    private val missingCovers = java.util.Collections.synchronizedMap(HashMap<String, Long>())
    private val missingPages = java.util.Collections.synchronizedMap(HashMap<String, Long>())

    fun peek(path: String, index: Int, w: Int, h: Int, enhance: Int = 0): Bitmap? =
        mem.get(key(path, index, w, h, enhance))?.takeIf { !it.isRecycled }

    suspend fun load(source: ComicSource, path: String, index: Int, w: Int, h: Int, enhance: Int = 0): Bitmap? {
        val k = key(path, index, w, h, enhance)
        mem.get(k)?.let { if (!it.isRecycled) return it }
        // Prefetch and the visible page often ask for the same page at the same time.
        // Share one decode / enhancement job instead of doing the work twice.
        val mine = CompletableDeferred<Bitmap?>()
        val existing = inflight.putIfAbsent(k, mine)
        if (existing != null) return existing.await()
        val reqW = w.coerceIn(320, 4096)
        val reqH = h.coerceIn(320, 4096)
        var bmp: Bitmap? = null
        var cancelled = false
        try {
            bmp = decodeGate.withPermit {
                runCatching {
                    val raw = withContext(Dispatchers.IO) { source.loadBitmap(index, reqW, reqH) }
                    if (raw != null && enhance > 0 && !raw.isRecycled) ImageEnhancer.enhance(raw, enhance) else raw
                }.getOrNull()
            }
            if (bmp != null && !bmp.isRecycled) {
                mem.put(k, bmp)
                missingPages.remove(k)
                if (bmp.width > 0 && bmp.height > 0) dimsCache.put("$path#$index", bmp.width to bmp.height)
            } else {
                missingPages[k] = System.currentTimeMillis()
            }
        } catch (e: kotlinx.coroutines.CancellationException) {
            cancelled = true
            throw e
        } catch (e: Exception) {
            missingPages[k] = System.currentTimeMillis()
        } finally {
            inflight.remove(k, mine)
            if (cancelled) mine.cancel() else mine.complete(bmp)
        }
        return bmp
    }

    /** Page width/height (kept in a small cache so webtoon rows do not re-read the file). */
    suspend fun pageDims(source: ComicSource, path: String, index: Int): Pair<Int, Int>? {
        val k = "$path#$index"
        dimsCache.get(k)?.let { return it }
        val dims = withContext(Dispatchers.IO) {
            runCatching { source.pageDimensions(index) }.getOrNull()
        }
        if (dims != null && dims.first > 0 && dims.second > 0) dimsCache.put(k, dims)
        return dims
    }

    suspend fun loadThumb(source: ComicSource, path: String, index: Int): Bitmap? {
        val k = "thumb:$path#$index"
        thumbs.get(k)?.let { if (!it.isRecycled) return it }
        val bmp = decodeGate.withPermit {
            withContext(Dispatchers.IO) {
                runCatching { source.loadBitmap(index, 260, 360) }.getOrNull()
            }
        } ?: return null
        if (!bmp.isRecycled) thumbs.put(k, bmp)
        return bmp
    }

    /** Cover thumbnail for library / browser cards. Opens the file briefly if needed. */
    suspend fun coverFor(path: String, kind: com.vibecomics.app.core.ComicKind): Bitmap? {
        val k = "cover:$path"
        thumbs.get(k)?.let { if (!it.isRecycled) return it }
        // Do not hammer a broken file again on every scroll.
        missingCovers[k]?.let { if (System.currentTimeMillis() - it < 60_000L) return null }
        val bmp = coverGate.withPermit {
            withContext(Dispatchers.IO) {
                runCatching {
                    openComicSource(path, kind)?.use { src ->
                        val count = src.pages.size
                        if (count == 0) return@use null
                        val index = src.initialIndex.coerceIn(0, count - 1)
                        src.loadBitmap(index, 300, 420)
                    }
                }.getOrNull()
            }
        }
        if (bmp == null) {
            missingCovers[k] = System.currentTimeMillis()
            return null
        }
        if (!bmp.isRecycled) thumbs.put(k, bmp)
        return bmp
    }

    suspend fun coverFile(file: File): Bitmap? {
        val k = "file:${file.absolutePath}:${file.lastModified()}"
        thumbs.get(k)?.let { if (!it.isRecycled) return it }
        val bmp = withContext(Dispatchers.IO) { decodeFile(file, 260, 360) } ?: return null
        if (!bmp.isRecycled) thumbs.put(k, bmp)
        return bmp
    }

    fun clear() {
        mem.evictAll()
        thumbs.evictAll()
        dimsCache.evictAll()
        missingCovers.clear()
        missingPages.clear()
        CropDetector.clear()
        TranslationPipeline.clearCache()
        Translator.clearCache()
        OnlineApi.clearCache()
    }

    /** True when a page decode failed very recently (used to avoid spinning forever). */
    fun recentlyMissing(path: String, index: Int, w: Int, h: Int, enhance: Int = 0): Boolean {
        val t = missingPages[key(path, index, w, h, enhance)] ?: return false
        return System.currentTimeMillis() - t < 20_000L
    }

    /** Clears both the page cache and the online image/response cache. */
    fun clearAll() {
        clear()
        OnlineImageCache.clear()
    }
}
