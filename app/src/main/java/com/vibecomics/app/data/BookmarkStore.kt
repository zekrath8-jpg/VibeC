package com.vibecomics.app.data

import android.content.Context
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.snapshots.SnapshotStateMap
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/** Per-comic bookmarked page indices. */
class BookmarkStore(context: Context) {
    private val file = File(context.filesDir, "bookmarks.json")
    val map: SnapshotStateMap<String, List<Int>> = mutableStateMapOf()

    init {
        load()
    }

    private fun load() {
        runCatching {
            if (!file.exists()) return
            val root = JSONObject(file.readText())
            val keys = root.keys()
            val copy = HashMap<String, List<Int>>()
            while (keys.hasNext()) {
                val key = keys.next()
                val arr = root.optJSONArray(key) ?: continue
                val pages = ArrayList<Int>()
                for (i in 0 until arr.length()) pages.add(arr.optInt(i, -1))
                val clean = pages.filter { it >= 0 }.distinct().sorted()
                if (clean.isNotEmpty()) copy[key] = clean
            }
            map.clear()
            map.putAll(copy)
        }
    }

    private fun save() {
        runCatching {
            val root = JSONObject()
            map.forEach { (key, pages) ->
                val arr = JSONArray()
                pages.forEach { arr.put(it) }
                root.put(key, arr)
            }
            file.writeText(root.toString())
        }
    }

    fun pages(path: String): List<Int> = map[path] ?: emptyList()

    fun has(path: String, page: Int): Boolean = pages(path).contains(page)

    /** Returns the new state: true when the page is now bookmarked. */
    fun toggle(path: String, page: Int): Boolean {
        val current = pages(path).toMutableList()
        val added = if (current.contains(page)) {
            current.remove(page)
            false
        } else {
            current.add(page)
            current.sort()
            true
        }
        if (current.isEmpty()) map.remove(path) else map[path] = current.toList()
        save()
        return added
    }

    fun remove(path: String, page: Int) {
        val current = pages(path).toMutableList()
        if (current.remove(page)) {
            if (current.isEmpty()) map.remove(path) else map[path] = current.toList()
            save()
        }
    }

    fun clearComic(path: String) {
        if (map.remove(path) != null) save()
    }
}
