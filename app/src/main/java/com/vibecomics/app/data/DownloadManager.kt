package com.vibecomics.app.data

import android.content.Context
import androidx.compose.runtime.mutableStateListOf
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.concurrent.ConcurrentHashMap

enum class DownloadStatus { QUEUED, DOWNLOADING, PAUSED, DONE, FAILED, CANCELED }

/** Grouped completed downloads belonging to one manga series. */
data class DownloadSeriesGroup(
    val sourceId: String,
    val mangaId: String,
    val title: String,
    val coverUrl: String?,
    val chapters: List<DownloadTask>,
) {
    val key: String get() = "$sourceId:$mangaId"
    val totalBytes: Long get() = chapters.sumOf { it.bytes }
}

/** Pure helper that groups download tasks by manga series and orders chapters naturally. */
fun groupDownloadsBySeries(tasks: List<DownloadTask>): List<DownloadSeriesGroup> =
    tasks.groupBy { "${it.sourceId}:${it.mangaId}" }
        .values
        .map { list ->
            val first = list.first()
            val sorted = list.sortedWith(
                compareBy(
                    { OnlineApi.normalizeChapterNumber(it.chapterNumber).toDoubleOrNull() ?: Double.MAX_VALUE },
                    { it.chapterLabel },
                )
            )
            DownloadSeriesGroup(
                sourceId = first.sourceId,
                mangaId = first.mangaId,
                title = first.title,
                coverUrl = first.coverUrl,
                chapters = sorted,
            )
        }
        .sortedByDescending { group -> group.chapters.maxOfOrNull { it.updatedAt } ?: 0L }

/** One chapter download (a list of page images saved in app storage for offline reading). */
data class DownloadTask(
    val id: String,
    val sourceId: String,
    val mangaId: String,
    val title: String,
    val coverUrl: String?,
    val chapterId: String,
    val chapterLabel: String,
    val chapterNumber: String,
    val status: DownloadStatus = DownloadStatus.QUEUED,
    val totalPages: Int = 0,
    val donePages: Int = 0,
    val bytes: Long = 0L,
    val speedBps: Long = 0L,
    val error: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
) {
    val progress: Float
        get() = when {
            totalPages > 0 -> (donePages.toFloat() / totalPages).coerceIn(0f, 1f)
            status == DownloadStatus.DONE -> 1f
            else -> 0f
        }

    fun toJson(): JSONObject = JSONObject()
        .put("id", id)
        .put("sourceId", sourceId)
        .put("mangaId", mangaId)
        .put("title", title)
        .put("coverUrl", coverUrl ?: "")
        .put("chapterId", chapterId)
        .put("chapterLabel", chapterLabel)
        .put("chapterNumber", chapterNumber)
        .put("status", status.name)
        .put("totalPages", totalPages)
        .put("donePages", donePages)
        .put("bytes", bytes)
        .put("error", error ?: "")
        .put("createdAt", createdAt)
        .put("updatedAt", updatedAt)

    companion object {
        fun fromJson(o: JSONObject): DownloadTask = DownloadTask(
            id = o.optString("id"),
            sourceId = o.optString("sourceId", OnlineApi.SRC_MANGADEX),
            mangaId = o.optString("mangaId"),
            title = o.optString("title"),
            coverUrl = o.optString("coverUrl", "").ifBlank { null },
            chapterId = o.optString("chapterId"),
            chapterLabel = o.optString("chapterLabel"),
            chapterNumber = o.optString("chapterNumber", ""),
            status = runCatching { DownloadStatus.valueOf(o.optString("status", "PAUSED")) }.getOrDefault(DownloadStatus.PAUSED),
            totalPages = o.optInt("totalPages", 0),
            donePages = o.optInt("donePages", 0),
            bytes = o.optLong("bytes", 0L),
            error = o.optString("error", "").ifBlank { null },
            createdAt = o.optLong("createdAt", System.currentTimeMillis()),
            updatedAt = o.optLong("updatedAt", System.currentTimeMillis()),
        )
    }
}

/**
 * Offline downloader for online chapters.
 *
 * - Files are saved under filesDir/downloads/<task-id>/page_0001.jpg and read with the local
 *   folder reader, so no internet is needed afterwards.
 * - At most two chapters download at once; pages inside a chapter are fetched in order.
 * - Pause / resume / retry keep already saved pages, so a dropped connection continues where
 *   it stopped instead of starting again.
 */
class DownloadManager(context: Context) {
    private val root = File(context.filesDir, "downloads").apply { runCatching { mkdirs() } }
    private val metaFile = File(context.filesDir, "downloads.json")
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val mainScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val jobs = ConcurrentHashMap<String, Job>()
    private val statuses = ConcurrentHashMap<String, DownloadStatus>()
    private val lock = Any()

    val tasks = mutableStateListOf<DownloadTask>()

    init {
        load()
    }

    private fun persist() {
        val snapshot = tasks.toList()
        runCatching {
            val arr = JSONArray()
            snapshot.forEach { arr.put(it.toJson()) }
            metaFile.writeText(arr.toString())
        }
    }

    private fun load() {
        runCatching {
            if (!metaFile.exists()) return@runCatching
            val arr = JSONArray(metaFile.readText())
            val list = ArrayList<DownloadTask>()
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val t = DownloadTask.fromJson(o)
                if (t.id.isBlank()) continue
                // A download that was running when the app closed is paused so it can resume.
                val status = if (t.status == DownloadStatus.DOWNLOADING || t.status == DownloadStatus.QUEUED) {
                    DownloadStatus.PAUSED
                } else t.status
                list.add(t.copy(status = status, speedBps = 0L))
            }
            tasks.clear()
            tasks.addAll(list)
            tasks.forEach { statuses[it.id] = it.status }
        }
    }

    fun idFor(sourceId: String, mangaId: String, chapterId: String): String = "$sourceId|$mangaId|$chapterId"

    fun task(id: String): DownloadTask? = tasks.firstOrNull { it.id == id }

    fun exists(sourceId: String, mangaId: String, chapterId: String): Boolean =
        tasks.any { it.id == idFor(sourceId, mangaId, chapterId) }

    private fun safeName(raw: String): String {
        val cleaned = raw.replace(Regex("[^A-Za-z0-9._-]"), "_")
        val base = cleaned.take(40).ifBlank { "x" }
        return if (raw.length > 40) "${base}_${raw.hashCode().toUInt().toString(16)}" else base
    }

    private fun dirFor(task: DownloadTask): File =
        File(root, safeName(task.sourceId) + "_" + safeName(task.mangaId) + "_" + safeName(task.chapterId))

    /** Folder that holds the downloaded page images (open it with the local reader). */
    fun readableDir(task: DownloadTask): String = dirFor(task).absolutePath

    /**
     * When [path] points to a downloaded chapter folder, returns ONLY the other downloaded chapters
     * belonging to the same series in natural chapter order so prev/next never jumps to a different manga.
     */
    fun siblingsForPath(path: String): List<SiblingComic>? {
        fun norm(p: String): String = runCatching { File(p).canonicalPath }.getOrElse {
            runCatching { File(p).absolutePath }.getOrElse { p }
        }
        val target = norm(path)
        val rootPath = norm(root.absolutePath).trimEnd('/') + "/"
        if (!target.startsWith(rootPath)) return null
        val done = tasks.filter { it.status == DownloadStatus.DONE }
        val current = done.firstOrNull { norm(dirFor(it).absolutePath) == target } ?: return emptyList()
        val seriesGroup = groupDownloadsBySeries(done)
            .firstOrNull { it.sourceId == current.sourceId && it.mangaId == current.mangaId }
            ?: return emptyList()
        return seriesGroup.chapters.map { t ->
            SiblingComic(
                path = dirFor(t).absolutePath,
                kind = com.vibecomics.app.core.ComicKind.FOLDER,
                title = t.chapterLabel,
            )
        }
    }

    private fun update(id: String, transform: (DownloadTask) -> DownloadTask) {
        mainScope.launch {
            val idx = tasks.indexOfFirst { it.id == id }
            if (idx >= 0) {
                val updated = transform(tasks[idx])
                tasks[idx] = updated
                statuses[id] = updated.status
                persist()
            }
        }
    }

    private fun updateNow(id: String, transform: (DownloadTask) -> DownloadTask) {
        val idx = tasks.indexOfFirst { it.id == id }
        if (idx >= 0) {
            val updated = transform(tasks[idx])
            tasks[idx] = updated
            statuses[id] = updated.status
            persist()
        }
    }

    fun enqueue(manga: OnlineManga, chapter: OnlineChapter): DownloadTask {
        val id = idFor(manga.sourceId, manga.id, chapter.id)
        task(id)?.let { return it }
        val newTask = DownloadTask(
            id = id,
            sourceId = manga.sourceId,
            mangaId = manga.id,
            title = manga.title,
            coverUrl = manga.coverUrl,
            chapterId = chapter.id,
            chapterLabel = chapter.label,
            chapterNumber = chapter.number,
            totalPages = chapter.pages,
        )
        tasks.add(0, newTask)
        statuses[id] = DownloadStatus.QUEUED
        persist()
        pump()
        return newTask
    }

    fun enqueueAll(manga: OnlineManga, chapters: List<OnlineChapter>) {
        chapters.forEach { enqueue(manga, it) }
    }

    private fun pump() {
        synchronized(lock) {
            val active = jobs.count { it.value.isActive }
            if (active >= 2) return
            val next = tasks.firstOrNull {
                it.status == DownloadStatus.QUEUED && jobs[it.id]?.isActive != true
            } ?: return
            start(next.id)
        }
    }

    private fun start(id: String) {
        val current = task(id) ?: return
        if (current.status == DownloadStatus.DONE) return
        if (jobs[id]?.isActive == true) return
        statuses[id] = DownloadStatus.DOWNLOADING
        update(id) { it.copy(status = DownloadStatus.DOWNLOADING, error = null, speedBps = 0L, updatedAt = System.currentTimeMillis()) }
        val job = scope.launch {
            try {
                runDownload(id)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (statuses[id] == DownloadStatus.DOWNLOADING) {
                    update(id) {
                        it.copy(
                            status = DownloadStatus.FAILED,
                            error = e.message ?: "failed",
                            speedBps = 0L,
                            updatedAt = System.currentTimeMillis(),
                        )
                    }
                }
            } finally {
                jobs.remove(id)
                mainScope.launch { delay(60); pump() }
            }
        }
        jobs[id] = job
    }

    private suspend fun runDownload(id: String) {
        val initial = task(id) ?: return
        val dir = dirFor(initial).apply { runCatching { mkdirs() } }
        val urls = OnlineApi.chapterPageUrls(initial.chapterId, initial.sourceId)
        if (urls.isEmpty()) throw IllegalStateException("no pages")
        val headers = OnlineApi.imageHeaders(initial.sourceId)
        val total = urls.size
        update(id) { it.copy(totalPages = total, updatedAt = System.currentTimeMillis()) }

        var done = 0
        var bytesTotal = 0L
        // Count existing files first so resume shows the right progress.
        for (i in urls.indices) {
            val f = File(dir, pageName(i))
            if (f.exists() && f.length() > 0) {
                done++
                bytesTotal += f.length()
            }
        }
        update(id) { it.copy(donePages = done, bytes = bytesTotal) }

        val runBytes = java.util.concurrent.atomic.AtomicLong(0L)
        var lastTick = System.currentTimeMillis()
        for (i in urls.indices) {
            if (statuses[id] != DownloadStatus.DOWNLOADING) return
            val f = File(dir, pageName(i))
            if (f.exists() && f.length() > 0) continue
            var data = Net.fetchImageBytes(urls[i], headers, timeoutMs = 25_000)
            if (data == null) {
                delay(400)
                data = Net.fetchImageBytes(urls[i], headers, timeoutMs = 20_000)
            }
            if (data == null) throw IllegalStateException("page ${i + 1} failed")
            f.writeBytes(data)
            done++
            val size = data.size.toLong()
            bytesTotal += size
            runBytes.addAndGet(size)
            val now = System.currentTimeMillis()
            val elapsed = (now - lastTick).coerceAtLeast(1L)
            val speed = if (now - lastTick >= 350L) {
                val s = runBytes.get() * 1000L / elapsed
                runBytes.set(0L)
                lastTick = now
                s
            } else 0L
            update(id) {
                it.copy(
                    donePages = done,
                    bytes = bytesTotal,
                    speedBps = if (speed > 0L) speed else it.speedBps,
                    updatedAt = now,
                )
            }
        }
        update(id) {
            it.copy(
                status = DownloadStatus.DONE,
                donePages = total,
                bytes = bytesTotal,
                speedBps = 0L,
                error = null,
                updatedAt = System.currentTimeMillis(),
            )
        }
        // Remove the job entry and let the next queued task start.
        jobs.remove(id)
        pump()
    }

    private fun pageName(index: Int): String = "page_%04d.jpg".format(index + 1)

    fun pause(id: String) {
        val current = task(id) ?: return
        if (current.status == DownloadStatus.DONE) return
        statuses[id] = DownloadStatus.PAUSED
        jobs[id]?.cancel()
        jobs.remove(id)
        update(id) { it.copy(status = DownloadStatus.PAUSED, speedBps = 0L, updatedAt = System.currentTimeMillis()) }
        mainScope.launch { delay(60); pump() }
    }

    fun resume(id: String) {
        val current = task(id) ?: return
        if (current.status == DownloadStatus.DONE) return
        update(id) { it.copy(status = DownloadStatus.QUEUED, error = null, updatedAt = System.currentTimeMillis()) }
        pump()
    }

    fun retry(id: String) = resume(id)

    /** Cancels a download, removes its partial files and the queue entry. */
    fun cancel(id: String) {
        statuses[id] = DownloadStatus.CANCELED
        jobs[id]?.cancel()
        jobs.remove(id)
        task(id)?.let { runCatching { dirFor(it).deleteRecursively() } }
        tasks.removeAll { it.id == id }
        statuses.remove(id)
        persist()
        mainScope.launch { delay(60); pump() }
    }

    /** Removes a finished/failed download and its files. */
    fun delete(id: String) {
        statuses[id] = DownloadStatus.CANCELED
        jobs[id]?.cancel()
        jobs.remove(id)
        task(id)?.let { runCatching { dirFor(it).deleteRecursively() } }
        tasks.removeAll { it.id == id }
        statuses.remove(id)
        persist()
        mainScope.launch { delay(60); pump() }
    }

    fun deleteAll() {
        statuses.keys.forEach { id ->
            statuses[id] = DownloadStatus.CANCELED
            jobs[id]?.cancel()
        }
        jobs.clear()
        tasks.clear()
        statuses.clear()
        runCatching { root.listFiles()?.forEach { it.deleteRecursively() } }
        persist()
    }

    fun pauseAll() {
        var changed = false
        for (i in tasks.indices) {
            val t = tasks[i]
            if (t.status == DownloadStatus.DOWNLOADING || t.status == DownloadStatus.QUEUED) {
                statuses[t.id] = DownloadStatus.PAUSED
                jobs[t.id]?.cancel()
                jobs.remove(t.id)
                tasks[i] = t.copy(status = DownloadStatus.PAUSED, speedBps = 0L, updatedAt = System.currentTimeMillis())
                changed = true
            }
        }
        if (changed) persist()
    }

    fun resumeAll() {
        var changed = false
        for (i in tasks.indices) {
            val t = tasks[i]
            if (t.status == DownloadStatus.PAUSED || t.status == DownloadStatus.FAILED) {
                statuses[t.id] = DownloadStatus.QUEUED
                tasks[i] = t.copy(status = DownloadStatus.QUEUED, error = null, updatedAt = System.currentTimeMillis())
                changed = true
            }
        }
        if (changed) {
            persist()
            pump()
        }
    }

    fun deleteSeries(sourceId: String, mangaId: String): Int {
        val victims = tasks.filter { it.sourceId == sourceId && it.mangaId == mangaId }
        if (victims.isEmpty()) return 0
        victims.forEach { t ->
            statuses[t.id] = DownloadStatus.CANCELED
            jobs[t.id]?.cancel()
            jobs.remove(t.id)
            runCatching { dirFor(t).deleteRecursively() }
            statuses.remove(t.id)
        }
        tasks.removeAll { it.sourceId == sourceId && it.mangaId == mangaId }
        persist()
        mainScope.launch { delay(60); pump() }
        return victims.size
    }

    /** Deletes completed downloads already marked as read. Returns count removed. */
    fun deleteRead(isRead: (sourceId: String, mangaId: String, chapterId: String) -> Boolean): Int {
        val victims = tasks.filter {
            it.status == DownloadStatus.DONE && isRead(it.sourceId, it.mangaId, it.chapterId)
        }
        if (victims.isEmpty()) return 0
        val ids = victims.map { it.id }.toSet()
        victims.forEach { t ->
            runCatching { dirFor(t).deleteRecursively() }
            statuses.remove(t.id)
        }
        tasks.removeAll { it.id in ids }
        persist()
        return victims.size
    }

    fun clearCompleted() {
        val done = tasks.filter { it.status == DownloadStatus.DONE }
        done.forEach { t ->
            runCatching { dirFor(t).deleteRecursively() }
            tasks.removeAll { it.id == t.id }
            statuses.remove(t.id)
        }
        persist()
    }

    fun sizeBytes(): Long = runCatching {
        root.walkTopDown().filter { it.isFile }.sumOf { it.length() }
    }.getOrDefault(0L)

    fun taskSizeBytes(id: String): Long {
        val t = task(id) ?: return 0L
        return runCatching { dirFor(t).walkTopDown().filter { it.isFile }.sumOf { it.length() } }.getOrDefault(0L)
    }

    /** Total pages in a downloaded directory (for the read button). */
    fun pageCount(task: DownloadTask): Int = runCatching {
        dirFor(task).listFiles { f -> f.isFile }?.size ?: 0
    }.getOrDefault(0)
}
