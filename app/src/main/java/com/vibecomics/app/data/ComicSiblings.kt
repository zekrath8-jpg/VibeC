package com.vibecomics.app.data

import com.vibecomics.app.core.ComicKind
import com.vibecomics.app.core.NaturalOrder
import com.vibecomics.app.core.comicKindForName
import com.vibecomics.app.core.isImageName
import com.vibecomics.app.core.isJunkEntry
import com.vibecomics.app.core.titleForPath
import java.io.File

/** Another readable comic file in the same folder as the one currently open. */
data class SiblingComic(
    val path: String,
    val kind: ComicKind,
    val title: String,
)

/**
 * Lists the comics next to [path], in natural order, so the reader can jump to the
 * previous / next chapter file inside the same folder.
 */
fun findSiblings(path: String, kind: ComicKind): List<SiblingComic> {
    val file = File(path)
    val parent = file.parentFile ?: return emptyList()
    if (!parent.isDirectory) return emptyList()
    val entries = parent.listFiles()?.filter { !it.name.startsWith(".") && !isJunkEntry(it.name) } ?: return emptyList()
    val pairs: List<Pair<File, ComicKind>> = when (kind) {
        ComicKind.FOLDER -> entries.filter { it.isDirectory }.map { it to ComicKind.FOLDER }
        ComicKind.IMAGE -> entries.filter { it.isFile && isImageName(it.name) }.map { it to ComicKind.IMAGE }
        else -> entries.filter { it.isFile }.mapNotNull { f -> comicKindForName(f.name)?.let { f to it } }
    }
    return pairs
        .sortedWith { a, b -> NaturalOrder.compare(a.first.name, b.first.name) }
        .map { (f, k) ->
            val title = if (k == ComicKind.ARCHIVE || k == ComicKind.PDF) titleForPath(f.name) else f.name
            SiblingComic(f.absolutePath, k, title)
        }
}

/** Index of [path] inside [siblings], or -1 when it is not listed. */
fun siblingIndex(siblings: List<SiblingComic>, path: String): Int {
    if (siblings.isEmpty()) return -1
    fun norm(p: String): String = runCatching { File(p).canonicalPath }.getOrElse {
        runCatching { File(p).absolutePath }.getOrElse { p }
    }
    val target = norm(path)
    return siblings.indexOfFirst { norm(it.path) == target }
}
