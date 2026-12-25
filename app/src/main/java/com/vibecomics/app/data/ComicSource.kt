package com.vibecomics.app.data

import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import com.github.junrar.Archive
import com.vibecomics.app.core.ComicKind
import com.vibecomics.app.core.NaturalOrder
import com.vibecomics.app.core.PageRef
import com.vibecomics.app.core.isImageName
import com.vibecomics.app.core.isJunkEntry
import com.vibecomics.app.core.titleForPath
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.Closeable
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import kotlin.math.roundToInt

data class Chapter(val title: String, val startPage: Int)

/** A readable comic: archive, PDF, folder of images, or a single image. */
interface ComicSource : Closeable {
    val title: String
    val kind: ComicKind
    val pages: List<PageRef>
    val chapters: List<Chapter>
    val initialIndex: Int get() = 0

    suspend fun loadBitmap(index: Int, reqW: Int, reqH: Int): Bitmap?

    suspend fun pageDimensions(index: Int): Pair<Int, Int>?
}

/**
 * Compares archive entry paths segment-by-segment in natural order after normalizing backslashes,
 * so "Ch1/01.jpg" always stays grouped with "Ch1/02.jpg" and never mixes with "Ch1-Extra/01.jpg".
 */
internal fun compareComicPaths(a: String?, b: String?): Int {
    if (a === b) return 0
    if (a == null) return -1
    if (b == null) return 1
    val pa = a.replace('\\', '/').trimStart('/').split('/')
    val pb = b.replace('\\', '/').trimStart('/').split('/')
    val minDir = minOf(pa.lastIndex, pb.lastIndex)
    for (i in 0 until minDir) {
        val cmp = NaturalOrder.compare(pa[i], pb[i])
        if (cmp != 0) return cmp
    }
    if (pa.size != pb.size) {
        val segCmp = NaturalOrder.compare(pa[minDir], pb[minDir])
        if (segCmp != 0) return segCmp
        return pa.size - pb.size
    }
    return NaturalOrder.compare(pa.last(), pb.last())
}

internal fun buildPages(names: List<String>): Pair<List<PageRef>, List<Chapter>> {
    val chapters = ArrayList<Chapter>()
    val pages = ArrayList<PageRef>(names.size)
    var lastDir: String? = null
    var chapterIndex = -1
    names.forEachIndexed { idx, rawName ->
        val name = rawName.replace('\\', '/')
        val dir = name.substringBeforeLast('/', "")
        if (chapters.isEmpty() || dir != lastDir) {
            chapterIndex = chapters.size
            val label = dir.substringAfterLast('/').takeIf { it.isNotEmpty() } ?: ""
            chapters.add(Chapter(label, idx))
            lastDir = dir
        }
        pages.add(PageRef(name.substringAfterLast('/'), chapterIndex))
    }
    return pages to chapters
}

fun openComicSource(
    path: String,
    kind: ComicKind,
    startName: String? = null,
    titleOverride: String? = null,
): ComicSource? {
    val file = File(path)
    return when (kind) {
        ComicKind.ARCHIVE -> {
            val ext = com.vibecomics.app.core.extensionOf(path)
            if (ext == "rar" || ext == "cbr") RarComicSource(file) else ZipComicSource(file)
        }
        ComicKind.PDF -> PdfComicSource(file)
        ComicKind.IMAGE -> FolderComicSource(file.parentFile ?: return null, titleOverride ?: titleForPath(path), startName ?: file.name)
        ComicKind.FOLDER -> FolderComicSource(file, titleOverride ?: file.name, startName)
    }
}

class ZipComicSource(file: File) : ComicSource {
    override val title: String = titleForPath(file.path)
    override val kind: ComicKind = ComicKind.ARCHIVE
    private val zip = ZipFile(file)
    private val entries: List<ZipEntry>
    override val pages: List<PageRef>
    override val chapters: List<Chapter>

    init {
        entries = zip.entries().asSequence()
            .filter { !it.isDirectory && isImageName(it.name) && !isJunkEntry(it.name) }
            .sortedWith { a, b -> compareComicPaths(a.name, b.name) }
            .toList()
        val built = buildPages(entries.map { it.name })
        pages = built.first
        chapters = built.second
    }

    override suspend fun loadBitmap(index: Int, reqW: Int, reqH: Int): Bitmap? = withContext(Dispatchers.IO) {
        val entry = entries.getOrNull(index) ?: return@withContext null
        runCatching {
            val bytes = zip.getInputStream(entry).use { it.readBytes() }
            decodeBytes(bytes, reqW, reqH)
        }.getOrNull()
    }

    override suspend fun pageDimensions(index: Int): Pair<Int, Int>? = withContext(Dispatchers.IO) {
        val entry = entries.getOrNull(index) ?: return@withContext null
        runCatching { zip.getInputStream(entry).use { boundsStream(it) } }.getOrNull()
    }

    override fun close() {
        runCatching { zip.close() }
    }
}

class RarComicSource(file: File) : ComicSource {
    override val title: String = titleForPath(file.path)
    override val kind: ComicKind = ComicKind.ARCHIVE
    private val archive = Archive(file)
    private val headers: List<com.github.junrar.rarfile.FileHeader>
    override val pages: List<PageRef>
    override val chapters: List<Chapter>
    private val mutex = Mutex()

    init {
        headers = archive.fileHeaders
            .filter {
                val name = it.fileName ?: ""
                !it.isDirectory && isImageName(name) && !isJunkEntry(name)
            }
            .sortedWith { a, b -> compareComicPaths(a.fileName, b.fileName) }
        val built = buildPages(headers.map { it.fileName })
        pages = built.first
        chapters = built.second
    }

    private suspend fun extract(index: Int): ByteArray? = mutex.withLock {
        withContext(Dispatchers.IO) {
            val header = headers.getOrNull(index) ?: return@withContext null
            runCatching {
                val out = ByteArrayOutputStream((header.fullUnpackSize.coerceAtMost(64L * 1024 * 1024)).toInt().coerceAtLeast(64))
                archive.extractFile(header, out)
                out.toByteArray()
            }.getOrNull()
        }
    }

    override suspend fun loadBitmap(index: Int, reqW: Int, reqH: Int): Bitmap? {
        val bytes = extract(index) ?: return null
        return withContext(Dispatchers.IO) { decodeBytes(bytes, reqW, reqH) }
    }

    override suspend fun pageDimensions(index: Int): Pair<Int, Int>? {
        val bytes = extract(index) ?: return null
        return withContext(Dispatchers.IO) { boundsBytes(bytes) }
    }

    override fun close() {
        runCatching { archive.close() }
    }
}

class PdfComicSource(file: File) : ComicSource {
    override val title: String = titleForPath(file.path)
    override val kind: ComicKind = ComicKind.PDF
    private val lock = Any()
    private val pfd = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
    private val renderer = PdfRenderer(pfd)
    @Volatile
    private var closed = false
    override val pages: List<PageRef> = List(renderer.pageCount) { PageRef("${it + 1}", 0) }
    override val chapters: List<Chapter> = emptyList()

    override suspend fun loadBitmap(index: Int, reqW: Int, reqH: Int): Bitmap? = withContext(Dispatchers.IO) {
        synchronized(lock) {
            if (closed) return@withContext null
            runCatching {
                val page = renderer.openPage(index)
                try {
                    val pw = page.width
                    val ph = page.height
                    if (pw <= 0 || ph <= 0) return@runCatching null
                    val targetW = reqW.coerceAtLeast(1)
                    val targetH = reqH.coerceAtLeast(1)
                    val rawScale = maxOf(targetW.toFloat() / pw, targetH.toFloat() / ph)
                    val maxScale = minOf(4096f / pw, 4096f / ph)
                    val scale = minOf(rawScale, maxScale)
                    val w = (pw * scale).roundToInt().coerceIn(1, 4096)
                    val h = (ph * scale).roundToInt().coerceIn(1, 4096)
                    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                    bmp.eraseColor(Color.WHITE)
                    val matrix = Matrix().apply { setScale(w / pw.toFloat(), h / ph.toFloat()) }
                    page.render(bmp, null, matrix, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    bmp
                } finally {
                    runCatching { page.close() }
                }
            }.getOrNull()
        }
    }

    override suspend fun pageDimensions(index: Int): Pair<Int, Int>? = withContext(Dispatchers.IO) {
        synchronized(lock) {
            if (closed) return@withContext null
            runCatching {
                val page = renderer.openPage(index)
                try {
                    page.width to page.height
                } finally {
                    runCatching { page.close() }
                }
            }.getOrNull()
        }
    }

    override fun close() {
        synchronized(lock) {
            if (closed) return
            closed = true
            runCatching { renderer.close() }
            runCatching { pfd.close() }
        }
    }
}

class FolderComicSource(
    dir: File,
    override val title: String,
    startName: String? = null,
) : ComicSource {
    override val kind: ComicKind = ComicKind.FOLDER
    private val files: List<File> = (dir.listFiles { f ->
        f.isFile && isImageName(f.name) && !isJunkEntry(f.name)
    } ?: emptyArray())
        .sortedWith { a, b -> NaturalOrder.compare(a.name, b.name) }
    override val pages: List<PageRef> = files.mapIndexed { i, f -> PageRef(f.name, 0) }
    override val chapters: List<Chapter> = emptyList()
    override val initialIndex: Int =
        if (startName != null) files.indexOfFirst { it.name == startName }.coerceAtLeast(0) else 0

    override suspend fun loadBitmap(index: Int, reqW: Int, reqH: Int): Bitmap? = withContext(Dispatchers.IO) {
        val file = files.getOrNull(index) ?: return@withContext null
        decodeFile(file, reqW, reqH)
    }

    override suspend fun pageDimensions(index: Int): Pair<Int, Int>? = withContext(Dispatchers.IO) {
        val file = files.getOrNull(index) ?: return@withContext null
        boundsFile(file)
    }

    override fun close() = Unit
}
