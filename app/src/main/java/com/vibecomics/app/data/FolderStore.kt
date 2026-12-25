package com.vibecomics.app.data

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * Folder shortcuts for the file browser:
 * - recent: folders opened before, newest first (one tap to go back)
 * - pinned: folders the user starred
 * - lastPath: last folder visited, restored on next launch
 */
class FolderStore(context: Context) {
    private val file = File(context.filesDir, "folders.json")
    val recent: SnapshotStateList<String> = mutableStateListOf()
    val pinned: SnapshotStateList<String> = mutableStateListOf()
    var lastPath by mutableStateOf("")
        private set

    init {
        load()
    }

    private fun load() {
        runCatching {
            if (!file.exists()) return
            val root = JSONObject(file.readText())
            lastPath = root.optString("last", "")
            val rec = root.optJSONArray("recent")
            if (rec != null) {
                val list = ArrayList<String>()
                for (i in 0 until rec.length()) {
                    val p = rec.optString(i, "")
                    if (p.isNotEmpty() && !list.contains(p)) list.add(p)
                }
                recent.clear()
                recent.addAll(list.take(MAX_RECENT))
            }
            val pin = root.optJSONArray("pinned")
            if (pin != null) {
                val list = ArrayList<String>()
                for (i in 0 until pin.length()) {
                    val p = pin.optString(i, "")
                    if (p.isNotEmpty() && !list.contains(p)) list.add(p)
                }
                pinned.clear()
                pinned.addAll(list)
            }
        }
    }

    private fun save() {
        runCatching {
            val root = JSONObject()
            root.put("last", lastPath)
            root.put("recent", JSONArray(recent.toList()))
            root.put("pinned", JSONArray(pinned.toList()))
            file.writeText(root.toString())
        }
    }

    /** Records that a folder was opened. Newest first, duplicates moved to the top. */
    fun visit(path: String) {
        if (path.isBlank()) return
        lastPath = path
        recent.remove(path)
        recent.add(0, path)
        while (recent.size > MAX_RECENT) recent.removeAt(recent.size - 1)
        save()
    }

    fun isPinned(path: String): Boolean = pinned.contains(path)

    /** Returns the new state: true when the folder is now pinned. */
    fun togglePin(path: String): Boolean {
        if (path.isBlank()) return false
        val added = if (pinned.remove(path)) {
            pinned.remove(path)
            false
        } else {
            pinned.add(0, path)
            true
        }
        save()
        return added
    }

    fun clearRecent() {
        recent.clear()
        save()
    }

    /** Drops a deleted folder (and its children) from all lists. */
    fun remove(path: String) {
        val prefix = path.trimEnd('/') + "/"
        val recChanged = recent.removeAll { it == path || it.startsWith(prefix) }
        val pinChanged = pinned.removeAll { it == path || it.startsWith(prefix) }
        if (lastPath == path || lastPath.startsWith(prefix)) lastPath = ""
        if (recChanged || pinChanged || lastPath.isEmpty()) save()
    }

    companion object {
        const val MAX_RECENT = 20
    }
}
