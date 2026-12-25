package com.vibecomics.app.data

import android.content.Context
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.snapshots.SnapshotStateList
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

data class ComicCollection(
    val id: String,
    val name: String,
    val items: List<String>,
    val createdAt: Long = System.currentTimeMillis(),
) {
    fun toJson(): JSONObject = JSONObject()
        .put("id", id)
        .put("name", name)
        .put("items", JSONArray(items))
        .put("createdAt", createdAt)

    companion object {
        fun fromJson(o: JSONObject): ComicCollection? {
            val id = o.optString("id", "")
            val name = o.optString("name", "")
            if (id.isEmpty() || name.isEmpty()) return null
            val arr = o.optJSONArray("items")
            val items = ArrayList<String>()
            if (arr != null) {
                for (i in 0 until arr.length()) {
                    val p = arr.optString(i, "")
                    if (p.isNotEmpty() && !items.contains(p)) items.add(p)
                }
            }
            return ComicCollection(id, name, items, o.optLong("createdAt", 0L))
        }
    }
}

/**
 * User collections (categories). A collection holds folders and/or comic files
 * so a whole folder can be filed under one label and opened from there.
 */
class CollectionStore(context: Context) {
    private val file = File(context.filesDir, "collections.json")
    val collections: SnapshotStateList<ComicCollection> = mutableStateListOf()

    init {
        load()
    }

    private fun load() {
        runCatching {
            if (!file.exists()) return
            val arr = JSONArray(file.readText())
            val list = ArrayList<ComicCollection>()
            for (i in 0 until arr.length()) {
                val c = runCatching { ComicCollection.fromJson(arr.getJSONObject(i)) }.getOrNull()
                if (c != null) list.add(c)
            }
            collections.clear()
            collections.addAll(list.sortedBy { it.createdAt })
        }
    }

    private fun save() {
        runCatching {
            val arr = JSONArray()
            collections.forEach { arr.put(it.toJson()) }
            file.writeText(arr.toString())
        }
    }

    fun find(id: String): ComicCollection? = collections.firstOrNull { it.id == id }

    fun create(name: String): ComicCollection {
        val clean = name.trim().ifEmpty { "Collection" }
        val c = ComicCollection(
            id = "c_" + UUID.randomUUID().toString().take(8),
            name = clean,
            items = emptyList(),
            createdAt = System.currentTimeMillis(),
        )
        collections.add(c)
        save()
        return c
    }

    fun rename(id: String, name: String) {
        val clean = name.trim()
        if (clean.isEmpty()) return
        val index = collections.indexOfFirst { it.id == id }
        if (index < 0) return
        collections[index] = collections[index].copy(name = clean)
        save()
    }

    fun delete(id: String) {
        val index = collections.indexOfFirst { it.id == id }
        if (index >= 0) {
            collections.removeAt(index)
            save()
        }
    }

    /** Adds paths to a collection. Returns how many new items were added. */
    fun addItems(id: String, paths: Collection<String>): Int {
        val index = collections.indexOfFirst { it.id == id }
        if (index < 0) return 0
        val old = collections[index]
        val merged = old.items.toMutableList()
        var added = 0
        paths.forEach { path ->
            if (path.isNotEmpty() && !merged.contains(path)) {
                merged.add(path)
                added++
            }
        }
        if (added > 0) {
            collections[index] = old.copy(items = merged)
            save()
        }
        return added
    }

    fun removeItem(id: String, path: String) {
        val index = collections.indexOfFirst { it.id == id }
        if (index < 0) return
        val old = collections[index]
        if (!old.items.contains(path)) return
        collections[index] = old.copy(items = old.items.filterNot { it == path })
        save()
    }

    /** Removes a deleted file/folder (and children) from every collection. */
    fun removePath(path: String) {
        val prefix = path.trimEnd('/') + "/"
        var changed = false
        for (i in collections.indices) {
            val c = collections[i]
            val kept = c.items.filterNot { it == path || it.startsWith(prefix) }
            if (kept.size != c.items.size) {
                collections[i] = c.copy(items = kept)
                changed = true
            }
        }
        if (changed) save()
    }
}
