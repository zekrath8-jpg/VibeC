package com.vibecomics.app.data

import android.content.Context
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.snapshots.SnapshotStateList
import com.vibecomics.app.core.ComicEntry
import org.json.JSONArray
import java.io.File

/** Recently read comics and favorites, persisted as a small JSON file. */
class LibraryStore(context: Context) {
    private val file = File(context.filesDir, "library.json")
    val items: SnapshotStateList<ComicEntry> = mutableStateListOf()

    init {
        load()
    }

    private fun load() {
        runCatching {
            if (!file.exists()) return
            val arr = JSONArray(file.readText())
            val list = ArrayList<ComicEntry>()
            for (i in 0 until arr.length()) {
                val entry = runCatching { ComicEntry.fromJson(arr.getJSONObject(i)) }.getOrNull()
                if (entry != null && entry.path.isNotEmpty()) list.add(entry)
            }
            items.clear()
            items.addAll(list.sortedByDescending { it.updatedAt })
        }
    }

    private fun save() {
        runCatching {
            val arr = JSONArray()
            items.forEach { arr.put(it.toJson()) }
            file.writeText(arr.toString())
        }
    }

    fun find(path: String): ComicEntry? = items.firstOrNull { it.path == path }

    /** Adds or updates an entry and bumps it to the top of "Recent". */
    fun touch(
        path: String,
        title: String,
        kind: com.vibecomics.app.core.ComicKind,
        page: Int = 0,
        totalPages: Int = 0,
    ) {
        val now = System.currentTimeMillis()
        val index = items.indexOfFirst { it.path == path }
        val safeTotal = if (totalPages > 0) totalPages else if (index >= 0) items[index].totalPages else 0
        val safePage = if (safeTotal > 0) page.coerceIn(0, safeTotal - 1) else page.coerceAtLeast(0)
        if (index >= 0) {
            val old = items[index]
            items[index] = old.copy(
                title = title.ifEmpty { old.title },
                kind = kind,
                page = safePage,
                totalPages = safeTotal,
                updatedAt = now,
            )
        } else {
            items.add(
                ComicEntry(
                    path = path,
                    title = title,
                    kind = kind,
                    page = safePage,
                    totalPages = safeTotal,
                    updatedAt = now,
                    addedAt = now,
                )
            )
        }
        save()
    }

    /** Saves the current page. Reaching the last page marks the comic as finished automatically. */
    fun updatePage(path: String, page: Int) {
        val index = items.indexOfFirst { it.path == path }
        if (index < 0) return
        val old = items[index]
        val clamped = if (old.totalPages > 0) page.coerceIn(0, old.totalPages - 1) else page.coerceAtLeast(0)
        val reachedEnd = old.totalPages > 0 && clamped >= old.totalPages - 1
        val autoFinish = reachedEnd && !old.completed
        if (old.page == clamped && !autoFinish) return
        val now = System.currentTimeMillis()
        items[index] = old.copy(
            page = clamped,
            updatedAt = now,
            completed = old.completed || reachedEnd,
            completedAt = if (old.completed) old.completedAt else if (reachedEnd) now else old.completedAt,
        )
        save()
    }

    /** Marks a comic as finished without changing the saved page. */
    fun markCompleted(path: String) {
        val index = items.indexOfFirst { it.path == path }
        if (index < 0) return
        val old = items[index]
        if (old.completed) return
        items[index] = old.copy(completed = true, completedAt = System.currentTimeMillis(), updatedAt = System.currentTimeMillis())
        save()
    }

    fun setCompleted(path: String, completed: Boolean) {
        val index = items.indexOfFirst { it.path == path }
        if (index < 0) return
        val old = items[index]
        if (old.completed == completed) return
        items[index] = old.copy(
            completed = completed,
            completedAt = if (completed) System.currentTimeMillis() else 0L,
            updatedAt = System.currentTimeMillis(),
        )
        save()
    }

    fun toggleFavorite(path: String): Boolean {
        val index = items.indexOfFirst { it.path == path }
        if (index < 0) return false
        val old = items[index]
        val next = old.copy(favorite = !old.favorite)
        items[index] = next
        save()
        return next.favorite
    }

    fun setFavorite(path: String, favorite: Boolean) {
        val index = items.indexOfFirst { it.path == path }
        if (index < 0) return
        if (items[index].favorite != favorite) {
            items[index] = items[index].copy(favorite = favorite)
            save()
        }
    }

    fun remove(path: String) {
        val index = items.indexOfFirst { it.path == path }
        if (index >= 0) {
            items.removeAt(index)
            save()
        }
    }
}
