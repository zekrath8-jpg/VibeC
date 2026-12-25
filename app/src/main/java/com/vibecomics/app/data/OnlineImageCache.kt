package com.vibecomics.app.data

import android.content.Context
import android.graphics.Bitmap
import android.util.LruCache
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.io.File
import java.security.MessageDigest
import java.util.concurrent.ConcurrentHashMap

/**
 * Two-level cache for online images (covers and chapter pages):
 * a memory LRU for instant scroll-back and a disk cache so images survive app restarts.
 * Downloads go through [Net], so blocked hosts can use the relay chain and mirror hosts.
 */
object OnlineImageCache {
    @Volatile
    private var dir: File? = null

    private val mem = object : LruCache<String, Bitmap>(memBudgetKb()) {
        override fun sizeOf(key: String, value: Bitmap): Int = (value.byteCount / 1024).coerceAtLeast(1)
    }

    private val inflight = ConcurrentHashMap<String, CompletableDeferred<Bitmap?>>()
    private val gate = Semaphore(4)
    private val failedAt = ConcurrentHashMap<String, Long>()

    private fun memBudgetKb(): Int =
        ((Runtime.getRuntime().maxMemory() / 1024L) / 4L).toInt().coerceIn(48 * 1024, 160 * 1024)

    fun init(context: Context) {
        dir = File(context.cacheDir, "online_img").apply { runCatching { mkdirs() } }
    }

    private fun key(url: String): String = try {
        MessageDigest.getInstance("SHA-256").digest(url.toByteArray()).joinToString("") { "%02x".format(it) }
    } catch (e: Exception) {
        url.hashCode().toString()
    }

    fun peek(url: String, reqW: Int = 1080): Bitmap? =
        mem.get("$url|$reqW")?.takeIf { !it.isRecycled }

    fun clearFailed(url: String) {
        failedAt.remove(url)
    }

    /** True when this URL failed very recently, so callers can show a retry instead of spinning. */
    fun recentlyFailed(url: String): Boolean {
        val t = failedAt[url] ?: return false
        return System.currentTimeMillis() - t < 15_000L
    }

    /** Loads an image from memory, disk or the network. [reqW] limits the decoded size. */
    suspend fun load(
        url: String,
        reqW: Int = 1080,
        headers: Map<String, String> = emptyMap(),
    ): Bitmap? {
        val k = "$url|$reqW"
        peek(url, reqW)?.let { return it }
        val mine = CompletableDeferred<Bitmap?>()
        val existing = inflight.putIfAbsent(k, mine)
        if (existing != null) return existing.await()
        var result: Bitmap? = null
        var cancelled = false
        try {
            result = gate.withPermit {
                withContext(Dispatchers.IO) { loadInner(url, reqW, headers) }
            }
            if (result != null && !result.isRecycled) {
                mem.put(k, result)
                failedAt.remove(url)
            } else {
                failedAt[url] = System.currentTimeMillis()
            }
        } catch (e: kotlinx.coroutines.CancellationException) {
            cancelled = true
            throw e
        } catch (e: Exception) {
            failedAt[url] = System.currentTimeMillis()
        } finally {
            inflight.remove(k, mine)
            if (cancelled) mine.cancel() else mine.complete(result)
        }
        return result
    }

    private fun loadInner(url: String, reqW: Int, headers: Map<String, String>): Bitmap? = runCatching {
        val cacheDir = dir
        val file = cacheDir?.let { File(it, key(url)) }
        if (file != null && file.exists() && file.length() > 0) {
            val cached = runCatching { file.readBytes() }.getOrNull()
            val decoded = cached?.let { decodeOnline(it, reqW) }
            if (decoded != null) return@runCatching decoded
            // Corrupted or truncated file on disk — remove it so we fetch a fresh complete copy.
            runCatching { file.delete() }
        }
        var bytes = Net.fetchImageBytes(url, headers, timeoutMs = 25_000)
        if (bytes == null) {
            // One quick retry: VPN / mobile networks drop a connection now and then.
            bytes = Net.fetchImageBytes(url, headers, timeoutMs = 20_000)
        }
        val data = bytes ?: return@runCatching null
        var decoded = decodeOnline(data, reqW)
        if (decoded == null) {
            // Retry once if the downloaded bytes were truncated or unreadable.
            val retry = Net.fetchImageBytes(url, headers, timeoutMs = 25_000) ?: return@runCatching null
            decoded = decodeOnline(retry, reqW) ?: return@runCatching null
            writeAtomically(file, retry)
            return@runCatching decoded
        }
        writeAtomically(file, data)
        decoded
    }.getOrNull()

    private fun writeAtomically(file: File?, data: ByteArray) {
        if (file == null || data.isEmpty()) return
        runCatching {
            val tmp = File(file.parentFile, "${file.name}.${Thread.currentThread().id}.tmp")
            tmp.writeBytes(data)
            if (!tmp.renameTo(file)) {
                tmp.copyTo(file, overwrite = true)
                tmp.delete()
            }
        }
    }

    fun clear() {
        mem.evictAll()
        failedAt.clear()
        runCatching {
            dir?.listFiles()?.forEach { it.delete() }
        }
    }

    fun sizeBytes(): Long = runCatching {
        dir?.listFiles()?.sumOf { it.length() } ?: 0L
    }.getOrDefault(0L)
}
