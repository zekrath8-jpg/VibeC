package com.vibecomics.app.core

import org.json.JSONObject
import java.text.DateFormat
import java.util.Date
import java.util.Locale

enum class ComicKind { ARCHIVE, PDF, FOLDER, IMAGE }
enum class FilterMode { NONE, SEPIA, GRAY, INVERT, WARM, COOL, CONTRAST }
enum class ReadLayout { SINGLE, DOUBLE, VERTICAL }
enum class FitMode { HEIGHT, WIDTH, SCREEN }
enum class BgMode { BLACK, CHARCOAL, WHITE }
enum class SortMode { NAME_ASC, NAME_DESC, DATE_NEW, DATE_OLD, SIZE_DESC, SIZE_ASC }
enum class Lang { FA, EN }
enum class OcrScript { AUTO, LATIN, JAPANESE, KOREAN, CHINESE }
enum class BgStyle { AURORA, CALM, AMOLED, GRADIENT, NEON, MESH }
enum class ReadStatus { UNREAD, IN_PROGRESS, COMPLETED }
/** Resource profile for the image enhancement pipeline. */
enum class QualityResource { LOW, BALANCED, HIGH }
/** Translation backend engine: built-in Gemini AI (default), Online Google, or custom OpenAI endpoint. */
enum class TranslationEngine { GEMINI_AI, ONLINE_GOOGLE, CUSTOM_AI }

/** Accent themes for the personalization screen. Values are ARGB colors. */
enum class AccentTheme(
    val key: String,
    val primary: Long,
    val soft: Long,
    val deep: Long,
    val secondary: Long,
) {
    INDIGO("indigo", 0xFF7C86FF, 0xFFB9C0FF, 0xFF4F58EA, 0xFF8FB6FF),
    ICE("ice", 0xFF4FC3F7, 0xFFB3E5FC, 0xFF1B84C4, 0xFF9BE4FF),
    EMERALD("emerald", 0xFF3DDC97, 0xFFA8F0D0, 0xFF16875A, 0xFF7BE8C4),
    GOLD("gold", 0xFFE6B25A, 0xFFF4D79E, 0xFFAA701F, 0xFFF0C97A),
    CRIMSON("crimson", 0xFFFF5C6C, 0xFFFFA3AB, 0xFFB92738, 0xFFFF8E76),
    AURORA("aurora", 0xFF9B7BFF, 0xFFCFC0FF, 0xFF5C3ED6, 0xFF7FB8FF),
    ROSE("rose", 0xFFFF7AA2, 0xFFFFC2D6, 0xFFC43E6B, 0xFFFFA3C2),
    TEAL("teal", 0xFF2DD4BF, 0xFFA7F3DF, 0xFF0F8A7A, 0xFF7FE8D8),
    SUNSET("sunset", 0xFFFF9F5A, 0xFFFFD0A8, 0xFFCC5F1F, 0xFFFF8E7A),
    MIDNIGHT("midnight", 0xFF6C8CFF, 0xFFB5C4FF, 0xFF3448C8, 0xFF8899FF),
    LAVENDER("lavender", 0xFFC08BFF, 0xFFE5CCFF, 0xFF8046D6, 0xFFA6A0FF),
    COBALT("cobalt", 0xFF4D8DFF, 0xFFB0D0FF, 0xFF1F5FCC, 0xFF7FC4FF);

    companion object {
        fun fromKey(key: String?): AccentTheme = entries.firstOrNull { it.key == key } ?: INDIGO
    }
}

data class ComicEntry(
    val path: String,
    val title: String,
    val kind: ComicKind,
    val page: Int = 0,
    val totalPages: Int = 0,
    val updatedAt: Long = 0L,
    val addedAt: Long = System.currentTimeMillis(),
    val favorite: Boolean = false,
    val completed: Boolean = false,
    val completedAt: Long = 0L,
) {
    val progress: Float
        get() = if (totalPages > 0) ((page + 1).toFloat() / totalPages).coerceIn(0f, 1f) else 0f

    val status: ReadStatus
        get() = when {
            completed -> ReadStatus.COMPLETED
            page > 0 -> ReadStatus.IN_PROGRESS
            else -> ReadStatus.UNREAD
        }

    val isInProgress: Boolean get() = !completed && page > 0

    fun toJson(): JSONObject = JSONObject()
        .put("path", path)
        .put("title", title)
        .put("kind", kind.name)
        .put("page", page)
        .put("totalPages", totalPages)
        .put("updatedAt", updatedAt)
        .put("addedAt", addedAt)
        .put("favorite", favorite)
        .put("completed", completed)
        .put("completedAt", completedAt)

    companion object {
        fun fromJson(o: JSONObject): ComicEntry = ComicEntry(
            path = o.optString("path"),
            title = o.optString("title"),
            kind = runCatching { ComicKind.valueOf(o.optString("kind", "ARCHIVE")) }.getOrDefault(ComicKind.ARCHIVE),
            page = o.optInt("page", 0),
            totalPages = o.optInt("totalPages", 0),
            updatedAt = o.optLong("updatedAt", 0L),
            addedAt = o.optLong("addedAt", 0L),
            favorite = o.optBoolean("favorite", false),
            completed = o.optBoolean("completed", false),
            completedAt = o.optLong("completedAt", 0L),
        )
    }
}

data class PageRef(val name: String, val chapter: Int)

val IMAGE_EXTENSIONS = setOf("jpg", "jpeg", "png", "webp", "gif", "bmp", "tif", "tiff", "avif", "heic", "heif")
val ARCHIVE_EXTENSIONS = setOf("zip", "cbz", "rar", "cbr")

fun extensionOf(name: String): String = name.substringAfterLast('.', "").lowercase(Locale.US)

fun isImageName(name: String): Boolean = extensionOf(name) in IMAGE_EXTENSIONS

/** Returns the comic kind for a file name, or null when the file cannot be opened by the reader. */
fun comicKindForName(name: String): ComicKind? {
    val ext = extensionOf(name)
    return when {
        ext in ARCHIVE_EXTENSIONS -> ComicKind.ARCHIVE
        ext == "pdf" -> ComicKind.PDF
        ext in IMAGE_EXTENSIONS -> ComicKind.IMAGE
        else -> null
    }
}

fun titleForPath(path: String): String {
    val name = path.trimEnd('/').substringAfterLast('/')
    if (name.isEmpty()) return path
    val ext = extensionOf(name)
    return if (ext in ARCHIVE_EXTENSIONS || ext == "pdf") name.dropLast(ext.length + 1) else name
}

fun formatBytes(bytes: Long): String {
    if (bytes < 1024) return "$bytes B"
    val kb = bytes / 1024.0
    if (kb < 1024) return String.format(Locale.US, "%.0f KB", kb)
    val mb = kb / 1024.0
    if (mb < 1024) return String.format(Locale.US, "%.1f MB", mb)
    return String.format(Locale.US, "%.2f GB", mb / 1024.0)
}

fun formatDate(millis: Long): String =
    if (millis <= 0L) "" else DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date(millis))
