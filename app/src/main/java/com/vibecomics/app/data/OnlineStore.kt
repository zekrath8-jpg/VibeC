package com.vibecomics.app.data

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.json.JSONArray
import org.json.JSONObject

/** User-assigned reading shelf status for an online manga. */
enum class ReadingStatus { READING, PLAN, COMPLETED, DROPPED }

/** Sorting options for the favorites / saved library view. */
enum class FavSort { DEFAULT, UPDATES, UNREAD, RECENT }

/** Pure helper that filters favorites by shelf status and sorts by updates, unread count, or last read time. */
fun filterAndSortFavorites(
    favorites: List<OnlineManga>,
    statusFilter: ReadingStatus?,
    favSort: FavSort,
    statusOf: (OnlineManga) -> ReadingStatus?,
    updatesOf: (OnlineManga) -> Int,
    unreadOf: (OnlineManga) -> Int,
    lastReadOf: (OnlineManga) -> Long,
): List<OnlineManga> {
    val filtered = if (statusFilter == null) favorites else favorites.filter { statusOf(it) == statusFilter }
    return when (favSort) {
        FavSort.DEFAULT -> filtered
        FavSort.UPDATES -> filtered.sortedWith(compareByDescending<OnlineManga> { updatesOf(it) }.thenByDescending { lastReadOf(it) })
        FavSort.UNREAD -> filtered.sortedWith(compareByDescending<OnlineManga> { unreadOf(it) }.thenByDescending { updatesOf(it) })
        FavSort.RECENT -> filtered.sortedByDescending { lastReadOf(it) }
    }
}

/** One saved online reading position ("continue reading" row in Explore). */
data class OnlineRecent(
    val sourceId: String,
    val mangaId: String,
    val title: String,
    val coverUrl: String?,
    val chapterId: String,
    val chapterLabel: String,
    val chapterNumber: String = "",
    val chapterPages: Int = 0,
    val pageIndex: Int = 0,
    val updatedAt: Long = 0L,
) {
    fun toManga(): OnlineManga = OnlineManga(
        id = mangaId,
        title = title,
        coverUrl = coverUrl,
        sourceId = sourceId,
        sourceName = OnlineApi.sourceName(sourceId),
    )

    fun toChapter(): OnlineChapter = OnlineChapter(
        id = chapterId,
        number = chapterNumber,
        title = "",
        lang = "en",
        pages = chapterPages,
        sourceId = sourceId,
    )

    fun toJson(): JSONObject = JSONObject()
        .put("sourceId", sourceId)
        .put("mangaId", mangaId)
        .put("title", title)
        .put("coverUrl", coverUrl ?: "")
        .put("chapterId", chapterId)
        .put("chapterLabel", chapterLabel)
        .put("chapterNumber", chapterNumber)
        .put("chapterPages", chapterPages)
        .put("pageIndex", pageIndex)
        .put("updatedAt", updatedAt)

    companion object {
        fun fromJson(o: JSONObject): OnlineRecent = OnlineRecent(
            sourceId = o.optString("sourceId", OnlineApi.SRC_MANGADEX),
            mangaId = o.optString("mangaId"),
            title = o.optString("title"),
            coverUrl = o.optString("coverUrl", "").ifBlank { null },
            chapterId = o.optString("chapterId"),
            chapterLabel = o.optString("chapterLabel"),
            chapterNumber = o.optString("chapterNumber", ""),
            chapterPages = o.optInt("chapterPages", 0),
            pageIndex = o.optInt("pageIndex", 0).coerceAtLeast(0),
            updatedAt = o.optLong("updatedAt", 0L),
        )
    }
}

/** Serialises a full series so favourites and history keep their details for recommendations. */
private fun mangaToJson(m: OnlineManga): JSONObject = JSONObject()
    .put("id", m.id)
    .put("title", m.title)
    .put("coverUrl", m.coverUrl ?: "")
    .put("description", m.description.take(1600))
    .put("status", m.status)
    .put("year", m.year ?: JSONObject.NULL)
    .put("rating", m.rating?.toDouble() ?: JSONObject.NULL)
    .put("follows", m.follows ?: JSONObject.NULL)
    .put("sourceId", m.sourceId)
    .put("authors", JSONArray().also { arr -> m.authors.take(8).forEach { arr.put(it) } })
    .put("tags", JSONArray().also { arr -> m.tags.take(18).forEach { arr.put(it) } })

private fun mangaFromJson(o: JSONObject): OnlineManga? {
    val id = o.optString("id")
    if (id.isBlank()) return null
    val tags = ArrayList<String>()
    o.optJSONArray("tags")?.let { arr ->
        for (i in 0 until arr.length()) arr.optString(i).takeIf { it.isNotBlank() }?.let { tags.add(it) }
    }
    val authors = ArrayList<String>()
    o.optJSONArray("authors")?.let { arr ->
        for (i in 0 until arr.length()) arr.optString(i).takeIf { it.isNotBlank() }?.let { authors.add(it) }
    }
    val sourceId = o.optString("sourceId", OnlineApi.SRC_MANGADEX)
    return OnlineManga(
        id = id,
        title = o.optString("title"),
        coverUrl = o.optString("coverUrl", "").ifBlank { null },
        description = o.optString("description", ""),
        status = o.optString("status", ""),
        year = if (o.isNull("year")) null else o.optInt("year"),
        authors = authors,
        tags = tags,
        rating = if (o.isNull("rating")) null else o.optDouble("rating").toFloat(),
        follows = if (o.isNull("follows")) null else o.optInt("follows"),
        sourceId = sourceId,
        sourceName = OnlineApi.sourceName(sourceId),
    )
}

/**
 * Persisted online state: reading history ("continue reading" with exact page index),
 * read chapter sets, favorite series chapter update counts, saved series, search history
 * and recently viewed series. Everything survives app restarts.
 */
class OnlineStore(context: Context) {
    private val sp = context.applicationContext.getSharedPreferences("vibe_online", Context.MODE_PRIVATE)

    var recents by mutableStateOf(loadRecents())
        private set
    var favorites by mutableStateOf(loadFavorites())
        private set
    var searchHistory by mutableStateOf(loadSearches())
        private set
    var viewed by mutableStateOf(loadViewed())
        private set
    var readChapters by mutableStateOf(loadReadChapters())
        private set
    var chapterCounts by mutableStateOf(loadIntMap("chapter_counts"))
        private set
    var newUpdates by mutableStateOf(loadIntMap("new_updates"))
        private set
    var readingStatuses by mutableStateOf(loadReadingStatuses())
        private set
    var pageBookmarks by mutableStateOf(loadPageBookmarks())
        private set

    val totalNewUpdates: Int
        get() = newUpdates.values.sum()

    private fun seriesKey(sourceId: String, mangaId: String): String = "$sourceId:$mangaId"
    private fun chapterKey(sourceId: String, mangaId: String, chapterId: String): String = "$sourceId:$mangaId:$chapterId"

    private fun loadRecents(): List<OnlineRecent> {
        val raw = sp.getString("recents", null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            val out = ArrayList<OnlineRecent>()
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val r = OnlineRecent.fromJson(o)
                if (r.mangaId.isNotBlank() && r.chapterId.isNotBlank()) out.add(r)
            }
            out
        }.getOrDefault(emptyList())
    }

    private fun loadFavorites(): List<OnlineManga> = loadMangaList("favorites")

    private fun loadViewed(): List<OnlineManga> = loadMangaList("viewed")

    private fun loadMangaList(key: String): List<OnlineManga> {
        val raw = sp.getString(key, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            val out = ArrayList<OnlineManga>()
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                mangaFromJson(o)?.let { out.add(it) }
            }
            out
        }.getOrDefault(emptyList())
    }

    private fun loadSearches(): List<String> {
        val raw = sp.getString("searches", null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            val out = ArrayList<String>()
            for (i in 0 until arr.length()) {
                val q = arr.optString(i).trim()
                if (q.isNotEmpty()) out.add(q)
            }
            out
        }.getOrDefault(emptyList())
    }

    private fun loadReadChapters(): Map<String, Set<String>> {
        val raw = sp.getString("read_chapters", null) ?: return emptyMap()
        return runCatching {
            val obj = JSONObject(raw)
            val out = LinkedHashMap<String, Set<String>>()
            for (k in obj.keys()) {
                val arr = obj.optJSONArray(k) ?: continue
                val set = LinkedHashSet<String>()
                for (i in 0 until arr.length()) {
                    val id = arr.optString(i)
                    if (id.isNotBlank()) set.add(id)
                }
                if (set.isNotEmpty()) out[k] = set
            }
            out
        }.getOrDefault(emptyMap())
    }

    private fun loadIntMap(key: String): Map<String, Int> {
        val raw = sp.getString(key, null) ?: return emptyMap()
        return runCatching {
            val obj = JSONObject(raw)
            val out = LinkedHashMap<String, Int>()
            for (k in obj.keys()) {
                val v = obj.optInt(k, 0)
                if (v >= 0) out[k] = v
            }
            out
        }.getOrDefault(emptyMap())
    }

    private fun putMangaList(obj: JSONObject, key: String, list: List<OnlineManga>) {
        obj.put(
            key,
            JSONArray().also { arr ->
                list.forEach { arr.put(mangaToJson(it)) }
            }
        )
    }

    private fun encodeReadChapters(): String {
        val obj = JSONObject()
        readChapters.forEach { (series, ids) ->
            val arr = JSONArray()
            ids.forEach { arr.put(it) }
            obj.put(series, arr)
        }
        return obj.toString()
    }

    private fun encodeIntMap(map: Map<String, Int>): String {
        val obj = JSONObject()
        map.forEach { (k, v) -> obj.put(k, v) }
        return obj.toString()
    }

    private fun loadReadingStatuses(): Map<String, ReadingStatus> {
        val raw = sp.getString("reading_statuses", null) ?: return emptyMap()
        return runCatching {
            val obj = JSONObject(raw)
            val out = LinkedHashMap<String, ReadingStatus>()
            for (k in obj.keys()) {
                val st = runCatching { ReadingStatus.valueOf(obj.optString(k)) }.getOrNull()
                if (st != null) out[k] = st
            }
            out
        }.getOrDefault(emptyMap())
    }

    private fun loadPageBookmarks(): Map<String, Set<Int>> {
        val raw = sp.getString("page_bookmarks", null) ?: return emptyMap()
        return runCatching {
            val obj = JSONObject(raw)
            val out = LinkedHashMap<String, Set<Int>>()
            for (k in obj.keys()) {
                val arr = obj.optJSONArray(k) ?: continue
                val set = sortedSetOf<Int>()
                for (i in 0 until arr.length()) {
                    val idx = arr.optInt(i, -1)
                    if (idx >= 0) set.add(idx)
                }
                if (set.isNotEmpty()) out[k] = set
            }
            out
        }.getOrDefault(emptyMap())
    }

    private fun encodeReadingStatuses(): String {
        val obj = JSONObject()
        readingStatuses.forEach { (k, v) -> obj.put(k, v.name) }
        return obj.toString()
    }

    private fun encodePageBookmarks(): String {
        val obj = JSONObject()
        pageBookmarks.forEach { (k, set) ->
            val arr = JSONArray()
            set.sorted().forEach { arr.put(it) }
            obj.put(k, arr)
        }
        return obj.toString()
    }

    private fun persist() {
        val r = JSONArray()
        recents.take(24).forEach { r.put(it.toJson()) }
        val s = JSONArray()
        searchHistory.take(20).forEach { s.put(it) }
        val root = JSONObject()
            .put("recents", r)
            .put("searches", s)
        putMangaList(root, "favorites", favorites.take(120))
        putMangaList(root, "viewed", viewed.take(60))
        sp.edit()
            .putString("favorites", root.getJSONArray("favorites").toString())
            .putString("viewed", root.getJSONArray("viewed").toString())
            .putString("recents", r.toString())
            .putString("searches", s.toString())
            .putString("read_chapters", encodeReadChapters())
            .putString("chapter_counts", encodeIntMap(chapterCounts))
            .putString("new_updates", encodeIntMap(newUpdates))
            .putString("reading_statuses", encodeReadingStatuses())
            .putString("page_bookmarks", encodePageBookmarks())
            .apply()
    }

    /** Saves the current chapter and page index as "last read" for a series. */
    fun saveProgress(manga: OnlineManga, chapter: OnlineChapter, pageIndex: Int = 0) {
        val existing = recentFor(manga.sourceId, manga.id)
        val preservedPage = if (pageIndex > 0) pageIndex
        else if (existing != null && existing.chapterId == chapter.id) existing.pageIndex
        else 0
        val entry = OnlineRecent(
            sourceId = manga.sourceId,
            mangaId = manga.id,
            title = manga.title,
            coverUrl = manga.coverUrl,
            chapterId = chapter.id,
            chapterLabel = chapter.label,
            chapterNumber = chapter.number,
            chapterPages = chapter.pages,
            pageIndex = preservedPage.coerceAtLeast(0),
            updatedAt = System.currentTimeMillis(),
        )
        recents = listOf(entry) + recents.filterNot { it.sourceId == manga.sourceId && it.mangaId == manga.id }
        persist()
    }

    /** Updates the saved page index for the currently open chapter without reordering history needlessly. */
    fun updatePage(sourceId: String, mangaId: String, chapterId: String, pageIndex: Int) {
        val idx = recents.indexOfFirst { it.sourceId == sourceId && it.mangaId == mangaId && it.chapterId == chapterId }
        if (idx < 0) return
        val safePage = pageIndex.coerceAtLeast(0)
        val current = recents[idx]
        if (current.pageIndex == safePage) return
        val updated = current.copy(pageIndex = safePage, updatedAt = System.currentTimeMillis())
        recents = recents.toMutableList().also { it[idx] = updated }
        persist()
    }

    fun recentFor(sourceId: String, mangaId: String): OnlineRecent? =
        recents.firstOrNull { it.sourceId == sourceId && it.mangaId == mangaId }

    // ---- Read chapter markers ----

    fun isChapterRead(sourceId: String, mangaId: String, chapterId: String): Boolean =
        readChapters[seriesKey(sourceId, mangaId)]?.contains(chapterId) == true

    fun readCount(sourceId: String, mangaId: String): Int =
        readChapters[seriesKey(sourceId, mangaId)]?.size ?: 0

    fun markChapterRead(sourceId: String, mangaId: String, chapterId: String) {
        val key = seriesKey(sourceId, mangaId)
        val prev = readChapters[key].orEmpty()
        if (chapterId in prev) return
        readChapters = readChapters + (key to (prev + chapterId))
        persist()
    }

    fun toggleChapterRead(sourceId: String, mangaId: String, chapterId: String): Boolean {
        val key = seriesKey(sourceId, mangaId)
        val prev = readChapters[key].orEmpty()
        val nowRead = chapterId !in prev
        val nextSet = if (nowRead) prev + chapterId else prev - chapterId
        readChapters = if (nextSet.isEmpty()) readChapters - key else readChapters + (key to nextSet)
        persist()
        return nowRead
    }

    // ---- Favorite chapter update tracking ----

    fun updateCountFor(sourceId: String, mangaId: String): Int =
        newUpdates[seriesKey(sourceId, mangaId)] ?: 0

    /** Records latest known chapter count and returns how many new chapters appeared since last check. */
    fun recordChapterCount(sourceId: String, mangaId: String, count: Int): Int {
        if (count < 0) return 0
        val key = seriesKey(sourceId, mangaId)
        val prev = chapterCounts[key]
        val delta = if (prev != null && count > prev) count - prev else 0
        chapterCounts = chapterCounts + (key to count)
        if (delta > 0) {
            val totalPending = (newUpdates[key] ?: 0) + delta
            newUpdates = newUpdates + (key to totalPending)
        }
        persist()
        return delta
    }

    /** Clears pending "new chapters" badge once the user opens that series. */
    fun clearUpdateBadge(sourceId: String, mangaId: String) {
        val key = seriesKey(sourceId, mangaId)
        if (key !in newUpdates) return
        newUpdates = newUpdates - key
        persist()
    }

    // ---- Reading status shelves (Reading / Plan / Completed / Dropped) ----

    fun statusFor(sourceId: String, mangaId: String): ReadingStatus? =
        readingStatuses[seriesKey(sourceId, mangaId)]

    fun setStatus(manga: OnlineManga, status: ReadingStatus?) {
        val key = seriesKey(manga.sourceId, manga.id)
        readingStatuses = if (status == null) {
            readingStatuses - key
        } else {
            // Assigning a shelf status automatically saves the manga to favorites so it appears in Shelves.
            if (!isFavorite(manga)) {
                favorites = listOf(manga.copy(description = manga.description.take(1600), tags = manga.tags.take(18))) + favorites
            }
            readingStatuses + (key to status)
        }
        persist()
    }

    fun knownUnreadCount(sourceId: String, mangaId: String): Int {
        val key = seriesKey(sourceId, mangaId)
        val total = chapterCounts[key] ?: 0
        val read = readChapters[key]?.size ?: 0
        return (total - read).coerceAtLeast(0)
    }

    // ---- Online page bookmarks ----

    fun bookmarkedPages(sourceId: String, mangaId: String, chapterId: String): List<Int> =
        pageBookmarks[chapterKey(sourceId, mangaId, chapterId)]?.sorted() ?: emptyList()

    fun isPageBookmarked(sourceId: String, mangaId: String, chapterId: String, pageIndex: Int): Boolean =
        pageBookmarks[chapterKey(sourceId, mangaId, chapterId)]?.contains(pageIndex) == true

    fun togglePageBookmark(sourceId: String, mangaId: String, chapterId: String, pageIndex: Int): Boolean {
        val key = chapterKey(sourceId, mangaId, chapterId)
        val prev = pageBookmarks[key].orEmpty()
        val added = pageIndex !in prev
        val nextSet = if (added) (prev + pageIndex).toSortedSet() else (prev - pageIndex).toSortedSet()
        pageBookmarks = if (nextSet.isEmpty()) pageBookmarks - key else pageBookmarks + (key to nextSet)
        persist()
        return added
    }

    fun isFavorite(manga: OnlineManga): Boolean =
        favorites.any { it.sourceId == manga.sourceId && it.id == manga.id }

    /** Adds or removes a series from saved. Returns true when it is saved now. */
    fun toggleFavorite(manga: OnlineManga): Boolean {
        val exists = isFavorite(manga)
        favorites = if (exists) {
            favorites.filterNot { it.sourceId == manga.sourceId && it.id == manga.id }
        } else {
            listOf(manga.copy(description = manga.description.take(1600), tags = manga.tags.take(18))) + favorites
        }
        persist()
        return !exists
    }

    fun removeFavorite(sourceId: String, mangaId: String) {
        val before = favorites.size
        favorites = favorites.filterNot { it.sourceId == sourceId && it.id == mangaId }
        if (favorites.size != before) persist()
    }

    fun removeRecent(sourceId: String, mangaId: String) {
        val before = recents.size
        recents = recents.filterNot { it.sourceId == sourceId && it.mangaId == mangaId }
        if (recents.size != before) persist()
    }

    fun clearRecents() {
        recents = emptyList()
        persist()
    }

    // ---- Search history / recently viewed ----

    fun addSearch(query: String) {
        val q = query.trim()
        if (q.length < 2) return
        searchHistory = listOf(q) + searchHistory.filterNot { it.equals(q, ignoreCase = true) }
        if (searchHistory.size > 20) searchHistory = searchHistory.take(20)
        persist()
    }

    fun removeSearch(query: String) {
        val before = searchHistory.size
        searchHistory = searchHistory.filterNot { it == query }
        if (searchHistory.size != before) persist()
    }

    fun clearSearchHistory() {
        searchHistory = emptyList()
        persist()
    }

    fun recordViewed(manga: OnlineManga) {
        viewed = listOf(manga) + viewed.filterNot { it.sourceId == manga.sourceId && it.id == manga.id }
        if (viewed.size > 60) viewed = viewed.take(60)
        persist()
    }

    fun removeViewed(sourceId: String, mangaId: String) {
        val before = viewed.size
        viewed = viewed.filterNot { it.sourceId == sourceId && it.id == mangaId }
        if (viewed.size != before) persist()
    }

    fun clearViewed() {
        viewed = emptyList()
        persist()
    }

    fun clearAll() {
        recents = emptyList()
        favorites = emptyList()
        viewed = emptyList()
        searchHistory = emptyList()
        readChapters = emptyMap()
        chapterCounts = emptyMap()
        newUpdates = emptyMap()
        readingStatuses = emptyMap()
        pageBookmarks = emptyMap()
        persist()
    }

    /** Most frequent genres across saved series, used for smart recommendations. */
    fun favoriteGenres(): List<String> =
        favorites.flatMap { it.tags }
            .filter { it.isNotBlank() }
            .groupingBy { it.lowercase() }
            .eachCount()
            .entries
            .sortedByDescending { it.value }
            .map { it.key }
            .take(6)
}
