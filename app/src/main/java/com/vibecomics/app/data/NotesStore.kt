package com.vibecomics.app.data

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/** A personal notebook that groups highlights and page notes. */
data class Notebook(
    val id: String,
    val name: String,
    val color: Long,
    val icon: String,
    val description: String = "",
    val createdAt: Long = System.currentTimeMillis(),
) {
    fun toJson(): JSONObject = JSONObject()
        .put("id", id)
        .put("name", name)
        .put("color", color)
        .put("icon", icon)
        .put("description", description)
        .put("createdAt", createdAt)

    companion object {
        fun fromJson(o: JSONObject): Notebook = Notebook(
            id = o.optString("id"),
            name = o.optString("name"),
            color = o.optLong("color", 0xFF7C86FF),
            icon = o.optString("icon", "book"),
            description = o.optString("description", ""),
            createdAt = o.optLong("createdAt", System.currentTimeMillis()),
        )
    }
}

/** One point of a freehand stroke, normalised to the page viewport (0..1). */
data class NotePoint(val x: Float, val y: Float)

data class NoteStroke(
    val notebookId: String,
    val color: Long,
    val width: Float,
    val points: List<NotePoint>,
) {
    fun toJson(): JSONObject {
        val pts = JSONArray()
        points.forEach { p ->
            pts.put(JSONArray().put(p.x.toDouble()).put(p.y.toDouble()))
        }
        return JSONObject()
            .put("notebookId", notebookId)
            .put("color", color)
            .put("width", width)
            .put("points", pts)
    }

    companion object {
        fun fromJson(o: JSONObject): NoteStroke {
            val pts = ArrayList<NotePoint>()
            o.optJSONArray("points")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val p = arr.optJSONArray(i) ?: continue
                    val x = p.optDouble(0, 0.0).toFloat().coerceIn(0f, 1f)
                    val y = p.optDouble(1, 0.0).toFloat().coerceIn(0f, 1f)
                    pts.add(NotePoint(x, y))
                }
            }
            return NoteStroke(
                notebookId = o.optString("notebookId", "default"),
                color = o.optLong("color", 0xFFFFD54F),
                width = o.optDouble("width", 4.0).toFloat(),
                points = pts,
            )
        }
    }
}

data class NoteText(
    val notebookId: String,
    val x: Float,
    val y: Float,
    val text: String,
    val color: Long,
    val size: Float,
) {
    fun toJson(): JSONObject = JSONObject()
        .put("notebookId", notebookId)
        .put("x", x.toDouble())
        .put("y", y.toDouble())
        .put("text", text)
        .put("color", color)
        .put("size", size.toDouble())

    companion object {
        fun fromJson(o: JSONObject): NoteText = NoteText(
            notebookId = o.optString("notebookId", "default"),
            x = o.optDouble("x", 0.1).toFloat().coerceIn(0f, 1f),
            y = o.optDouble("y", 0.1).toFloat().coerceIn(0f, 1f),
            text = o.optString("text", ""),
            color = o.optLong("color", 0xFFFFD54F),
            size = o.optDouble("size", 14.0).toFloat(),
        )
    }
}

/** All drawing and text notes on one page of one work. */
data class PageNote(
    val workPath: String,
    val pageIndex: Int,
    val strokes: List<NoteStroke>,
    val texts: List<NoteText>,
    val updatedAt: Long = System.currentTimeMillis(),
) {
    val isEmpty: Boolean get() = strokes.isEmpty() && texts.isEmpty()

    fun toJson(): JSONObject = JSONObject()
        .put("workPath", workPath)
        .put("pageIndex", pageIndex)
        .put("updatedAt", updatedAt)
        .put("strokes", JSONArray().also { arr -> strokes.forEach { arr.put(it.toJson()) } })
        .put("texts", JSONArray().also { arr -> texts.forEach { arr.put(it.toJson()) } })

    companion object {
        fun fromJson(o: JSONObject): PageNote {
            val strokes = ArrayList<NoteStroke>()
            o.optJSONArray("strokes")?.let { arr ->
                for (i in 0 until arr.length()) arr.optJSONObject(i)?.let { strokes.add(NoteStroke.fromJson(it)) }
            }
            val texts = ArrayList<NoteText>()
            o.optJSONArray("texts")?.let { arr ->
                for (i in 0 until arr.length()) arr.optJSONObject(i)?.let { texts.add(NoteText.fromJson(it)) }
            }
            return PageNote(
                workPath = o.optString("workPath"),
                pageIndex = o.optInt("pageIndex", 0),
                strokes = strokes,
                texts = texts,
                updatedAt = o.optLong("updatedAt", System.currentTimeMillis()),
            )
        }
    }
}

/** A highlighted block of text extracted from a page, saved into a notebook. */
data class Highlight(
    val id: String,
    val notebookId: String,
    val workPath: String,
    val workTitle: String,
    val chapter: Int,
    val pageIndex: Int,
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
    val text: String,
    val createdAt: Long = System.currentTimeMillis(),
) {
    fun toJson(): JSONObject = JSONObject()
        .put("id", id)
        .put("notebookId", notebookId)
        .put("workPath", workPath)
        .put("workTitle", workTitle)
        .put("chapter", chapter)
        .put("pageIndex", pageIndex)
        .put("left", left.toDouble())
        .put("top", top.toDouble())
        .put("right", right.toDouble())
        .put("bottom", bottom.toDouble())
        .put("text", text)
        .put("createdAt", createdAt)

    companion object {
        fun fromJson(o: JSONObject): Highlight {
            val l0 = o.optDouble("left", 0.0).toFloat().coerceIn(0f, 1f)
            val t0 = o.optDouble("top", 0.0).toFloat().coerceIn(0f, 1f)
            val r0 = o.optDouble("right", 0.0).toFloat().coerceIn(0f, 1f)
            val b0 = o.optDouble("bottom", 0.0).toFloat().coerceIn(0f, 1f)
            return Highlight(
                id = o.optString("id"),
                notebookId = o.optString("notebookId", "default"),
                workPath = o.optString("workPath"),
                workTitle = o.optString("workTitle"),
                chapter = o.optInt("chapter", 0),
                pageIndex = o.optInt("pageIndex", 0),
                left = minOf(l0, r0),
                top = minOf(t0, b0),
                right = maxOf(l0, r0),
                bottom = maxOf(t0, b0),
                text = o.optString("text", ""),
                createdAt = o.optLong("createdAt", System.currentTimeMillis()),
            )
        }
    }
}

/**
 * Persistent store for notebooks, hidden page notes and highlighted text.
 * Data lives in filesDir/notes.json and survives app restarts.
 */
class NotesStore(context: Context) {
    private val file = File(context.filesDir, "notes.json")

    val notebooks = mutableStateListOf<Notebook>()
    val pageNotes = mutableStateListOf<PageNote>()
    val highlights = mutableStateListOf<Highlight>()
    var defaultNotebookId by mutableStateOf("")
        private set

    init {
        load()
        if (notebooks.isEmpty()) {
            val first = Notebook(
                id = "default",
                name = "یادداشت‌ها",
                color = 0xFF7C86FF,
                icon = "book",
                description = "دفترچه پیش‌فرض",
            )
            notebooks.add(first)
            defaultNotebookId = first.id
            persist()
        }
        if (notebooks.none { it.id == defaultNotebookId }) {
            defaultNotebookId = notebooks.first().id
        }
    }

    private fun persist() {
        runCatching {
            val tmp = File(file.parentFile, "${file.name}.tmp")
            tmp.writeText(exportJson())
            if (!tmp.renameTo(file)) {
                file.writeText(exportJson())
                tmp.delete()
            }
        }
    }

    fun notebook(id: String): Notebook? = notebooks.firstOrNull { it.id == id } ?: notebooks.firstOrNull()

    fun addNotebook(name: String, color: Long, icon: String, description: String): Notebook {
        val nb = Notebook(
            id = "nb_" + System.currentTimeMillis() + "_" + (1000..9999).random(),
            name = name.trim().ifBlank { "دفترچه" },
            color = color,
            icon = icon,
            description = description.trim(),
        )
        notebooks.add(nb)
        persist()
        return nb
    }

    fun updateNotebook(nb: Notebook) {
        val idx = notebooks.indexOfFirst { it.id == nb.id }
        if (idx >= 0) {
            notebooks[idx] = nb
            persist()
        }
    }

    fun deleteNotebook(id: String): Boolean {
        if (notebooks.size <= 1) return false
        if (notebooks.removeAll { it.id == id }) {
            highlights.removeAll { it.notebookId == id }
            val rebuilt = ArrayList<PageNote>()
            pageNotes.forEach { note ->
                val strokes = note.strokes.filterNot { it.notebookId == id }
                val texts = note.texts.filterNot { it.notebookId == id }
                if (strokes.isNotEmpty() || texts.isNotEmpty()) {
                    rebuilt.add(note.copy(strokes = strokes, texts = texts))
                }
            }
            pageNotes.clear()
            pageNotes.addAll(rebuilt)
            persist()
            if (defaultNotebookId == id) defaultNotebookId = notebooks.first().id
            return true
        }
        return false
    }

    fun setDefaultNotebook(id: String) {
        if (notebooks.any { it.id == id }) {
            defaultNotebookId = id
            persist()
        }
    }

    fun pageNote(workPath: String, pageIndex: Int): PageNote? =
        pageNotes.firstOrNull { it.workPath == workPath && it.pageIndex == pageIndex }

    fun hasPageNote(workPath: String, pageIndex: Int): Boolean {
        val note = pageNote(workPath, pageIndex) ?: return false
        return !note.isEmpty
    }

    fun savePageNote(workPath: String, pageIndex: Int, strokes: List<NoteStroke>, texts: List<NoteText>) {
        val cleanStrokes = strokes.filter { it.points.isNotEmpty() }
        val cleanTexts = texts.filter { it.text.isNotBlank() }
        val idx = pageNotes.indexOfFirst { it.workPath == workPath && it.pageIndex == pageIndex }
        if (cleanStrokes.isEmpty() && cleanTexts.isEmpty()) {
            if (idx >= 0) {
                pageNotes.removeAt(idx)
                persist()
            }
            return
        }
        val note = PageNote(workPath, pageIndex, cleanStrokes, cleanTexts, System.currentTimeMillis())
        if (idx >= 0) pageNotes[idx] = note else pageNotes.add(note)
        persist()
    }

    fun deletePageNote(workPath: String, pageIndex: Int) {
        if (pageNotes.removeAll { it.workPath == workPath && it.pageIndex == pageIndex }) persist()
    }

    fun addHighlight(
        notebookId: String,
        workPath: String,
        workTitle: String,
        chapter: Int,
        pageIndex: Int,
        left: Float,
        top: Float,
        right: Float,
        bottom: Float,
        text: String,
    ): Highlight {
        val target = if (notebooks.any { it.id == notebookId }) notebookId else defaultNotebookId
        val l0 = left.coerceIn(0f, 1f)
        val t0 = top.coerceIn(0f, 1f)
        val r0 = right.coerceIn(0f, 1f)
        val b0 = bottom.coerceIn(0f, 1f)
        val h = Highlight(
            id = "hl_" + System.currentTimeMillis() + "_" + (1000..9999).random(),
            notebookId = target,
            workPath = workPath,
            workTitle = workTitle,
            chapter = chapter,
            pageIndex = pageIndex,
            left = minOf(l0, r0),
            top = minOf(t0, b0),
            right = maxOf(l0, r0),
            bottom = maxOf(t0, b0),
            text = text.trim(),
            createdAt = System.currentTimeMillis(),
        )
        highlights.add(0, h)
        persist()
        return h
    }

    fun updateHighlight(h: Highlight) {
        val idx = highlights.indexOfFirst { it.id == h.id }
        if (idx >= 0) {
            highlights[idx] = h
            persist()
        }
    }

    fun deleteHighlight(id: String) {
        if (highlights.removeAll { it.id == id }) persist()
    }

    fun highlightsForNotebook(id: String): List<Highlight> = highlights.filter { it.notebookId == id }

    fun highlightsForPage(workPath: String, pageIndex: Int): List<Highlight> =
        highlights.filter { it.workPath == workPath && it.pageIndex == pageIndex }

    fun deleteAll() {
        pageNotes.clear()
        highlights.clear()
        persist()
    }

    fun exportJson(): String {
        val root = JSONObject()
        root.put("version", 1)
        root.put("defaultNotebookId", defaultNotebookId)
        root.put("notebooks", JSONArray().also { arr -> notebooks.forEach { arr.put(it.toJson()) } })
        root.put("pageNotes", JSONArray().also { arr -> pageNotes.forEach { arr.put(it.toJson()) } })
        root.put("highlights", JSONArray().also { arr -> highlights.forEach { arr.put(it.toJson()) } })
        return root.toString()
    }

    fun importJson(json: String): Boolean = runCatching {
        val root = JSONObject(json)
        val nbArr = root.optJSONArray("notebooks") ?: return false
        val newNotebooks = ArrayList<Notebook>()
        for (i in 0 until nbArr.length()) {
            nbArr.optJSONObject(i)?.let { newNotebooks.add(Notebook.fromJson(it)) }
        }
        if (newNotebooks.isEmpty()) return false
        val newNotes = ArrayList<PageNote>()
        root.optJSONArray("pageNotes")?.let { arr ->
            for (i in 0 until arr.length()) {
                arr.optJSONObject(i)?.let { newNotes.add(PageNote.fromJson(it)) }
            }
        }
        val newHighlights = ArrayList<Highlight>()
        root.optJSONArray("highlights")?.let { arr ->
            for (i in 0 until arr.length()) {
                arr.optJSONObject(i)?.let { newHighlights.add(Highlight.fromJson(it)) }
            }
        }
        notebooks.clear()
        notebooks.addAll(newNotebooks)
        pageNotes.clear()
        pageNotes.addAll(newNotes)
        highlights.clear()
        highlights.addAll(newHighlights)
        defaultNotebookId = root.optString("defaultNotebookId", newNotebooks.first().id)
            .takeIf { id -> newNotebooks.any { it.id == id } } ?: newNotebooks.first().id
        persist()
        true
    }.getOrDefault(false)

    private fun load() {
        runCatching {
            if (!file.exists()) return
            val root = JSONObject(file.readText())
            val nbArr = root.optJSONArray("notebooks") ?: return
            val nbs = ArrayList<Notebook>()
            for (i in 0 until nbArr.length()) {
                nbArr.optJSONObject(i)?.let { nbs.add(Notebook.fromJson(it)) }
            }
            val notes = ArrayList<PageNote>()
            root.optJSONArray("pageNotes")?.let { arr ->
                for (i in 0 until arr.length()) {
                    arr.optJSONObject(i)?.let { notes.add(PageNote.fromJson(it)) }
                }
            }
            val hls = ArrayList<Highlight>()
            root.optJSONArray("highlights")?.let { arr ->
                for (i in 0 until arr.length()) {
                    arr.optJSONObject(i)?.let { hls.add(Highlight.fromJson(it)) }
                }
            }
            notebooks.clear()
            notebooks.addAll(nbs)
            pageNotes.clear()
            pageNotes.addAll(notes)
            highlights.clear()
            highlights.addAll(hls)
            defaultNotebookId = root.optString("defaultNotebookId", nbs.firstOrNull()?.id.orEmpty())
        }
    }
}
