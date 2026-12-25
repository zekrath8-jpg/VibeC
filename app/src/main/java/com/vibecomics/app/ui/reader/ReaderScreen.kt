package com.vibecomics.app.ui.reader

import android.content.pm.ActivityInfo
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.RectF
import android.widget.Toast
import android.view.KeyEvent
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Bookmarks
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.currentStateAsState
import com.vibecomics.app.LocalApp
import com.vibecomics.app.core.ComicKind
import com.vibecomics.app.core.FitMode
import com.vibecomics.app.core.KeyBus
import com.vibecomics.app.core.ReadLayout
import com.vibecomics.app.core.Str
import com.vibecomics.app.core.pagesLabel
import com.vibecomics.app.core.t
import com.vibecomics.app.core.titleForPath
import com.vibecomics.app.data.ComicSource
import com.vibecomics.app.data.CropDetector
import com.vibecomics.app.data.NotePoint
import com.vibecomics.app.data.NoteStroke
import com.vibecomics.app.data.NoteText
import com.vibecomics.app.data.OcrEngine
import com.vibecomics.app.data.PageCache
import com.vibecomics.app.data.SiblingComic
import com.vibecomics.app.data.Translator
import com.vibecomics.app.data.findSiblings
import com.vibecomics.app.data.openComicSource
import com.vibecomics.app.data.siblingIndex
import com.vibecomics.app.ui.components.BrandMark
import com.vibecomics.app.ui.components.GhostButton
import com.vibecomics.app.ui.components.GradientButton
import com.vibecomics.app.ui.components.SelectChip
import com.vibecomics.app.ui.components.VibeInputDialog
import com.vibecomics.app.ui.components.findActivity
import com.vibecomics.app.ui.theme.Accent
import com.vibecomics.app.ui.theme.AccentDeep
import com.vibecomics.app.ui.theme.AccentSoft
import com.vibecomics.app.ui.theme.Ink
import com.vibecomics.app.ui.theme.Line
import com.vibecomics.app.ui.theme.Muted
import com.vibecomics.app.ui.theme.Surface1
import com.vibecomics.app.ui.theme.Surface2
import com.vibecomics.app.ui.theme.Violet
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.roundToInt

data class ReaderRequest(
    val path: String,
    val kind: ComicKind,
    val startPage: Int? = null,
    val startName: String? = null,
    val title: String? = null,
)

private class LoadedComic(
    val source: ComicSource,
    val startPage: Int,
    val siblings: List<SiblingComic> = emptyList(),
    val siblingIndex: Int = -1,
)

private enum class ReaderSheet { SETTINGS, BOOKMARKS, CHAPTERS, PAGES, NOTES }

@Composable
fun ReaderScreen(
    request: ReaderRequest,
    onBack: () -> Unit,
    onOpenReader: (ReaderRequest) -> Unit,
) {
    val app = LocalApp.current
    val prefs = app.prefs
    val library = app.library
    val context = LocalContext.current
    val activity = context.findActivity()
    val window = activity?.window
    val view = LocalView.current

    var attempt by remember { mutableIntStateOf(0) }
    var loaded by remember { mutableStateOf<LoadedComic?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    val turnRef = remember { mutableStateOf<(Int) -> Unit>({}) }

    LaunchedEffect(request.path, request.kind, request.startName, attempt) {
        loaded = null
        error = null
        val result = withContext(Dispatchers.IO) {
            runCatching { openComicSource(request.path, request.kind, request.startName, request.title) }.getOrNull()
        }
        if (result == null) {
            error = "open"
            return@LaunchedEffect
        }
        if (result.pages.isEmpty()) {
            runCatching { result.close() }
            error = "empty"
            return@LaunchedEffect
        }
        val total = result.pages.size
        val saved = library.find(request.path)?.page
        val start = (when {
            request.startPage != null -> request.startPage
            request.startName != null -> result.initialIndex
            saved != null -> saved
            else -> result.initialIndex
        }).coerceIn(0, total - 1)
        library.touch(request.path, result.title, request.kind, start, total)
        val siblings = withContext(Dispatchers.IO) {
            app.downloads.siblingsForPath(request.path)
                ?: runCatching { findSiblings(request.path, request.kind) }.getOrDefault(emptyList())
        }
        loaded = LoadedComic(result, start, siblings, siblingIndex(siblings, request.path))
    }

    val openComic = loaded
    DisposableEffect(openComic) {
        onDispose { openComic?.let { runCatching { it.source.close() } } }
    }

    // Keep the screen awake while reading.
    DisposableEffect(prefs.keepOn) {
        if (window != null) {
            if (prefs.keepOn) window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            else window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose { window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) }
    }

    // Restore system bars and orientation when leaving the reader.
    DisposableEffect(Unit) {
        onDispose {
            window?.let { WindowCompat.getInsetsController(it, view).show(WindowInsetsCompat.Type.systemBars()) }
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
    }

    // Hardware keys (volume buttons and dpad) routed from the Activity.
    DisposableEffect(Unit) {
        KeyBus.handler = { keyCode ->
            when (keyCode) {
                KeyEvent.KEYCODE_VOLUME_DOWN -> if (prefs.volumeKeys) {
                    turnRef.value(1)
                    true
                } else false
                KeyEvent.KEYCODE_VOLUME_UP -> if (prefs.volumeKeys) {
                    turnRef.value(-1)
                    true
                } else false
                KeyEvent.KEYCODE_DPAD_RIGHT -> {
                    turnRef.value(if (prefs.rtl) -1 else 1)
                    true
                }
                KeyEvent.KEYCODE_DPAD_LEFT -> {
                    turnRef.value(if (prefs.rtl) 1 else -1)
                    true
                }
                KeyEvent.KEYCODE_DPAD_DOWN, KeyEvent.KEYCODE_PAGE_DOWN, KeyEvent.KEYCODE_SPACE -> {
                    turnRef.value(1)
                    true
                }
                KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_PAGE_UP -> {
                    turnRef.value(-1)
                    true
                }
                else -> false
            }
        }
        onDispose { KeyBus.handler = null }
    }

    BackHandler(onBack = onBack)

    Box(Modifier.fillMaxSize().background(Color.Black)) {
        if (openComic != null) {
            // A new key per comic file resets page / zoom state when jumping to the next file.
            key(openComic, request.path) {
                ReaderStage(
                    loaded = openComic,
                    path = request.path,
                    turnRef = turnRef,
                    onBack = onBack,
                    onOpenReader = onOpenReader,
                )
            }
        } else {
            Box(
                modifier = Modifier.fillMaxSize().background(readerBackgroundColor(prefs.bg)),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(28.dp),
                ) {
                    if (error != null) {
                        BrandMark(size = 58.dp)
                        Spacer(Modifier.height(18.dp))
                        Text(t(Str.failedToOpen), style = MaterialTheme.typography.titleLarge, color = Ink)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = if (error == "empty") t(Str.noPages) else titleForPath(request.path),
                            style = MaterialTheme.typography.bodyMedium,
                            color = Muted,
                            textAlign = TextAlign.Center,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(Modifier.height(22.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            GradientButton(t(Str.retry), { attempt++ })
                            GhostButton(t(Str.goBack), onBack)
                        }
                    } else {
                        CircularProgressIndicator(color = Violet, strokeWidth = 3.dp)
                        Spacer(Modifier.height(18.dp))
                        Text(
                            text = titleForPath(request.path),
                            style = MaterialTheme.typography.titleMedium,
                            color = Ink,
                            maxLines = 2,
                            textAlign = TextAlign.Center,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(t(Str.loading), style = MaterialTheme.typography.bodySmall, color = Muted)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReaderStage(
    loaded: LoadedComic,
    path: String,
    turnRef: androidx.compose.runtime.MutableState<(Int) -> Unit>,
    onBack: () -> Unit,
    onOpenReader: (ReaderRequest) -> Unit,
) {
    val app = LocalApp.current
    val prefs = app.prefs
    val library = app.library
    val bookmarks = app.bookmarks
    val source = loaded.source
    val pageCount = source.pages.size
    val context = LocalContext.current
    val activity = context.findActivity()
    val configuration = LocalConfiguration.current
    val density = LocalDensity.current
    val view = LocalView.current
    val reqW = with(density) { configuration.screenWidthDp.dp.roundToPx() }.coerceAtLeast(720)
    val reqH = with(density) { configuration.screenHeightDp.dp.roundToPx() }.coerceAtLeast(1280)

    val layout = prefs.layout
    val rtl = prefs.rtl
    val fit = prefs.fit
    val crop = prefs.crop
    val filter = prefs.filter
    val coverAlone = prefs.coverAlone
    val gaps = prefs.gaps
    val bg = prefs.bg
    val fullscreen = prefs.fullscreen
    val enhanceLevel = if (prefs.qualityEnhance) prefs.qualityLevel else 0
    val contrast = prefs.contrast
    val gapSize = prefs.gapSize
    val prevSibling = if (loaded.siblingIndex > 0) loaded.siblings.getOrNull(loaded.siblingIndex - 1) else null
    val nextSibling = if (loaded.siblingIndex >= 0) loaded.siblings.getOrNull(loaded.siblingIndex + 1) else null
    val entryCompleted = library.items.firstOrNull { it.path == path }?.completed == true

    fun openSibling(target: SiblingComic?) {
        if (target == null) return
        val startAt = if (library.find(target.path)?.completed == true) 0 else null
        onOpenReader(ReaderRequest(target.path, target.kind, startAt, null))
    }

    var chrome by remember { mutableStateOf(true) }
    var sheet by remember { mutableStateOf<ReaderSheet?>(null) }
    var zoomed by remember { mutableStateOf(false) }
    var resetSignal by remember { mutableIntStateOf(0) }
    var currentPage by remember {
        mutableIntStateOf(loaded.startPage.coerceIn(0, (pageCount - 1).coerceAtLeast(0)))
    }
    var atComicEnd by remember { mutableStateOf(false) }
    var sliderDrag by remember { mutableStateOf(false) }
    var sliderValue by remember { mutableFloatStateOf(currentPage.toFloat()) }
    var previewPage by remember { mutableIntStateOf(currentPage) }
    var showHint by remember { mutableStateOf(!prefs.hintShown) }
    var jumpDialog by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    // ---- Hidden page notes, highlight engine, floating notebook ----
    val notesStore = app.notes
    var notesMode by remember { mutableStateOf(false) }
    var showNotes by remember { mutableStateOf(false) }
    var highlightMode by remember { mutableStateOf(false) }
    var penColor by remember { mutableStateOf(0xFFFFD54F) }
    var penWidth by remember { mutableStateOf(5f) }
    var eraser by remember { mutableStateOf(false) }
    var noteNotebookId by remember { mutableStateOf(notesStore.defaultNotebookId) }
    var lastNoteTap by remember { mutableStateOf(NotePoint(0.35f, 0.45f)) }
    var lastNotePage by remember { mutableIntStateOf(currentPage) }
    LaunchedEffect(currentPage) { lastNotePage = currentPage }
    var addTextDialog by remember { mutableStateOf(false) }
    var floatingNotebook by remember { mutableStateOf(false) }
    var highlightBusy by remember { mutableStateOf(false) }
    var highlightToast by remember { mutableStateOf<String?>(null) }
    val highlightFailedMsg = t(Str.highlightFailed)
    val notesBlock = notesMode || highlightMode
    val pageHasNote = notesStore.hasPageNote(path, currentPage) || notesStore.highlightsForPage(path, currentPage).isNotEmpty()
    if (notesStore.notebook(noteNotebookId)?.id == null) noteNotebookId = notesStore.defaultNotebookId

    fun noteConfigFor(pageIdx: Int): PageNoteConfig = PageNoteConfig(
        note = notesStore.pageNote(path, pageIdx),
        highlights = notesStore.highlightsForPage(path, pageIdx),
        visible = notesMode || showNotes,
        interactive = notesMode,
        highlightMode = highlightMode,
        eraser = eraser,
        penColor = penColor,
        penWidth = penWidth,
        onStrokeEnd = { pts ->
            if (pts.isNotEmpty()) {
                val existing = notesStore.pageNote(path, pageIdx)
                val strokes = (existing?.strokes ?: emptyList()) + NoteStroke(noteNotebookId, penColor, penWidth, pts)
                notesStore.savePageNote(path, pageIdx, strokes, existing?.texts ?: emptyList())
                showNotes = true
            }
        },
        onEraseAt = { p ->
            val existing = notesStore.pageNote(path, pageIdx)
            if (existing != null) {
                val remaining = existing.strokes.filterNot { s ->
                    s.points.any { q ->
                        val dx = q.x - p.x
                        val dy = q.y - p.y
                        dx * dx + dy * dy < 0.035f * 0.035f
                    }
                }
                if (remaining.size != existing.strokes.size) {
                    notesStore.savePageNote(path, pageIdx, remaining, existing.texts)
                }
            }
        },
        onTap = { p ->
            lastNotePage = pageIdx
            lastNoteTap = p
        },
        onHighlightSelect = { l, t, r, b, bmp, cropRect ->
            if (!highlightBusy && !bmp.isRecycled) {
                highlightBusy = true
                scope.launch {
                    val resultText = withContext(Dispatchers.Default) {
                        try {
                            val sx = (cropRect.left * bmp.width).coerceIn(0f, bmp.width.toFloat())
                            val sy = (cropRect.top * bmp.height).coerceIn(0f, bmp.height.toFloat())
                            val sw = ((cropRect.right - cropRect.left) * bmp.width).coerceAtLeast(1f)
                            val sh = ((cropRect.bottom - cropRect.top) * bmp.height).coerceAtLeast(1f)
                            val sl = (sx + minOf(l, r) * sw).coerceIn(0f, bmp.width.toFloat())
                            val sr = (sx + maxOf(l, r) * sw).coerceIn(0f, bmp.width.toFloat())
                            val st = (sy + minOf(t, b) * sh).coerceIn(0f, bmp.height.toFloat())
                            val sb = (sy + maxOf(t, b) * sh).coerceIn(0f, bmp.height.toFloat())
                            val sel = RectF(sl, st, sr, sb)
                            val ocr = OcrEngine.recognizeSmart(bmp, prefs.translateScript)
                            val picked = ocr.blocks.filter { block ->
                                val interW = minOf(sel.right, block.rect.right.toFloat()) - maxOf(sel.left, block.rect.left.toFloat())
                                val interH = minOf(sel.bottom, block.rect.bottom.toFloat()) - maxOf(sel.top, block.rect.top.toFloat())
                                if (interW > 0f && interH > 0f) {
                                    val inter = interW * interH
                                    val area = (block.rect.width() * block.rect.height()).toFloat().coerceAtLeast(1f)
                                    inter / area > 0.25f
                                } else {
                                    val cx = (block.rect.left + block.rect.right) / 2f
                                    val cy = (block.rect.top + block.rect.bottom) / 2f
                                    sel.contains(cx, cy)
                                }
                            }
                            val joined = picked.joinToString("\n") { it.text }.trim()
                            if (joined.isNotEmpty()) {
                                joined
                            } else {
                                val region = RectF(
                                    (sl / bmp.width).coerceIn(0f, 1f),
                                    (st / bmp.height).coerceIn(0f, 1f),
                                    (sr / bmp.width).coerceIn(0f, 1f),
                                    (sb / bmp.height).coerceIn(0f, 1f),
                                )
                                OcrEngine.recognizeRegion(bmp, region, prefs.translateScript)
                            }
                        } catch (e: Exception) {
                            ""
                        }
                    }
                    highlightBusy = false
                    val text = Translator.cleanText(resultText)
                    if (text.isNotBlank()) {
                        val chapterIdx = source.pages.getOrNull(pageIdx)?.chapter ?: 0
                        notesStore.addHighlight(noteNotebookId, path, source.title, chapterIdx, pageIdx, l, t, r, b, text)
                        showNotes = true
                        highlightToast = text.take(180)
                    } else {
                        highlightToast = highlightFailedMsg
                    }
                }
            }
        },
    )

    LaunchedEffect(highlightToast) {
        if (highlightToast != null) {
            delay(2600)
            highlightToast = null
        }
    }

    // Count real reading time while the reader is visible and the app is in front.
    val stats = app.stats
    val lifecycleState by LocalLifecycleOwner.current.lifecycle.currentStateAsState()
    val isResumed = lifecycleState == Lifecycle.State.RESUMED
    LaunchedEffect(isResumed, source) {
        if (!isResumed) return@LaunchedEffect
        while (true) {
            delay(1000)
            stats.addTime(1000)
        }
    }
    DisposableEffect(Unit) {
        onDispose { stats.save() }
    }
    LaunchedEffect(source) { stats.addSession() }

    // Immersive mode: hide system bars while controls are hidden.
    val hideBars = fullscreen && !chrome
    DisposableEffect(hideBars) {
        val window = activity?.window
        if (window != null) {
            val controller = WindowCompat.getInsetsController(window, view)
            if (hideBars) {
                controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                controller.hide(WindowInsetsCompat.Type.systemBars())
            } else {
                controller.show(WindowInsetsCompat.Type.systemBars())
            }
        }
        onDispose { }
    }

    LaunchedEffect(showHint) {
        if (showHint) {
            delay(3200)
            showHint = false
            prefs.markHintShown()
        }
    }

    LaunchedEffect(currentPage, sliderDrag) {
        if (!sliderDrag) {
            sliderValue = currentPage.toFloat()
            previewPage = currentPage
        }
    }

    LaunchedEffect(layout) {
        zoomed = false
        resetSignal++
    }

    val spreads = remember(pageCount, layout, coverAlone) {
        if (layout == ReadLayout.DOUBLE) buildSpreads(pageCount, coverAlone) else emptyList()
    }
    val layoutKey = Triple(layout, coverAlone, pageCount)

    val pagerState: PagerState? = if (layout != ReadLayout.VERTICAL) {
        key(layoutKey) {
            rememberPagerState(
                initialPage = if (layout == ReadLayout.DOUBLE) {
                    spreadIndexOfPage(spreads, currentPage)
                } else {
                    currentPage.coerceIn(0, pageCount - 1)
                },
                pageCount = { if (layout == ReadLayout.DOUBLE) spreads.size else pageCount },
            )
        }
    } else null

    val listState: LazyListState? = if (layout == ReadLayout.VERTICAL) {
        key(layoutKey) { rememberLazyListState(initialFirstVisibleItemIndex = currentPage.coerceIn(0, pageCount - 1)) }
    } else null

    // Frame-synced auto scroll for webtoon mode.
    LaunchedEffect(prefs.autoScroll, layout, listState) {
        val ls = listState ?: return@LaunchedEffect
        if (!prefs.autoScroll) return@LaunchedEffect
        var last = 0L
        while (true) {
            val now = withFrameNanos { it }
            if (last != 0L) {
                val dt = ((now - last) / 1_000_000_000f).coerceAtMost(0.05f)
                val pxPerSec = with(density) { (prefs.autoScrollSpeed * 12f).dp.toPx() }
                ls.scrollBy(pxPerSec * dt)
            }
            last = now
        }
    }

    fun prefetch(page: Int) {
        if (!prefs.prefetch) return
        val ps = pagerState
        // Enhancement is CPU heavy: only warm the very next page so the visible page loads fast.
        val forward = if (enhanceLevel > 0) listOf(page + 1) else listOf(page + 1, page + 2, page + 3)
        val indices = if (ps != null) {
            if (layout == ReadLayout.DOUBLE) {
                spreads.getOrNull(ps.currentPage + 1).orEmpty()
            } else {
                forward + listOf(page - 1)
            }
        } else {
            forward + listOf(page - 1)
        }
        indices.forEach { idx ->
            if (idx in 0 until pageCount) scope.launch { PageCache.load(source, path, idx, reqW, reqH, enhanceLevel) }
        }
    }

    fun onPageSelected(page: Int, atEnd: Boolean = false) {
        val p = page.coerceIn(0, pageCount - 1)
        if (p != currentPage) {
            val diff = abs(p - currentPage)
            if (diff in 1..2) stats.addPages(diff)
            currentPage = p
            resetSignal++
            zoomed = false
        }
        library.updatePage(path, p)
        if (atEnd) library.markCompleted(path)
        if (atComicEnd != atEnd) atComicEnd = atEnd
        prefetch(p)
    }

    LaunchedEffect(pagerState, layout, spreads) {
        val ps = pagerState ?: return@LaunchedEffect
        snapshotFlow { ps.currentPage }.distinctUntilChanged().collect { sp ->
            if (layout == ReadLayout.DOUBLE) {
                val page = spreads.getOrNull(sp)?.firstOrNull() ?: return@collect
                onPageSelected(page, atEnd = sp >= spreads.size - 1)
            } else {
                onPageSelected(sp, atEnd = sp >= pageCount - 1)
            }
        }
    }

    LaunchedEffect(listState, layout) {
        val ls = listState ?: return@LaunchedEffect
        snapshotFlow { ls.firstVisibleItemIndex }.distinctUntilChanged().collect { page ->
            if (page in 0 until pageCount) onPageSelected(page, atEnd = page >= pageCount - 1)
        }
    }

    fun goToPage(page: Int) {
        val target = page.coerceIn(0, pageCount - 1)
        when {
            layout == ReadLayout.VERTICAL -> {
                val ls = listState ?: return
                scope.launch { ls.animateScrollToItem(target) }
            }
            layout == ReadLayout.DOUBLE -> {
                val ps = pagerState ?: return
                scope.launch { ps.animateScrollToPage(spreadIndexOfPage(spreads, target)) }
            }
            else -> {
                val ps = pagerState ?: return
                scope.launch { ps.animateScrollToPage(target) }
            }
        }
        currentPage = target
        resetSignal++
        zoomed = false
        library.updatePage(path, target)
        val atEnd = target >= pageCount - 1
        if (atEnd) library.markCompleted(path)
        atComicEnd = atEnd
        prefetch(target)
    }

    fun scrollByView(delta: Int) {
        val ls = listState ?: return
        if (delta > 0) {
            val lastVisible = ls.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1
            if (lastVisible >= pageCount - 1 && !ls.canScrollForward) {
                openSibling(nextSibling)
                return
            }
        }
        val viewport = ls.layoutInfo.viewportSize.height.coerceAtLeast(1)
        scope.launch { ls.animateScrollBy(delta * viewport * 0.82f) }
    }

    fun step(delta: Int) {
        if (layout == ReadLayout.VERTICAL) {
            scrollByView(delta)
            return
        }
        if (zoomed) return
        val ps = pagerState ?: return
        if (delta > 0 && ps.currentPage >= ps.pageCount - 1) {
            // Reached the last page: the next tap jumps to the next file in the same folder.
            openSibling(nextSibling)
            return
        }
        val target = (ps.currentPage + delta).coerceIn(0, ps.pageCount - 1)
        if (target == ps.currentPage) return
        scope.launch {
            runCatching { ps.animateScrollToPage(target) }
        }
    }

    SideEffect {
        turnRef.value = { delta -> step(delta) }
    }

    // Slideshow for paged modes: advance every 5 seconds while enabled.
    LaunchedEffect(prefs.autoNext, layout, currentPage, zoomed) {
        if (!prefs.autoNext || layout == ReadLayout.VERTICAL || zoomed) return@LaunchedEffect
        delay(5000)
        step(1)
    }

    val handleTap: (Float) -> Unit = { x ->
        if (!notesBlock) {
            val delta = pageDeltaForZone(tapZoneFor(x), rtl)
            if (delta == 0) {
                chrome = !chrome
            } else if (chrome) {
                chrome = false
            } else {
                step(delta)
            }
        }
    }

    // Webtoon mode is pure scrolling: a tap anywhere only shows or hides the controls.
    val handleVerticalTap: (Float) -> Unit = { _ ->
        if (!notesBlock) chrome = !chrome
    }

    // Auto-hide controls after a few seconds of reading.
    LaunchedEffect(chrome, sheet, sliderDrag, prefs.autoHide, currentPage) {
        if (chrome && prefs.autoHide && sheet == null && !sliderDrag) {
            delay(4500)
            chrome = false
        }
    }

    val rotate: () -> Unit = {
        val landscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
        activity?.requestedOrientation = if (landscape) {
            ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        } else {
            ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
        }
    }

    val chapterTitle = source.chapters.getOrNull(source.pages.getOrNull(currentPage)?.chapter ?: -1)?.title.orEmpty()
    val subtitle = listOf(chapterTitle, pagesLabel(currentPage, pageCount)).filter { it.isNotEmpty() }.joinToString(" · ")

    Box(Modifier.fillMaxSize().background(readerBackgroundColor(bg))) {
        // ---------------- Pages ----------------
        when {
            pagerState != null -> {
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.fillMaxSize(),
                    reverseLayout = rtl,
                    userScrollEnabled = !zoomed && !notesBlock,
                    beyondViewportPageCount = 1,
                ) { pageIndex ->
                    if (layout == ReadLayout.DOUBLE) {
                        val spread = spreads.getOrNull(pageIndex).orEmpty()
                        val ordered = if (rtl) spread.reversed() else spread
                        ZoomablePage(
                            resetKey = pageIndex,
                            resetSignal = resetSignal,
                            enableZoom = true,
                            enableGestures = !notesBlock,
                            onTap = { x, _ -> handleTap(x) },
                            onZoomChanged = { z -> if (pagerState.currentPage == pageIndex) zoomed = z },
                            modifier = Modifier.fillMaxSize(),
                        ) {
                            if (spread.size <= 1) {
                                val singleIdx = spread.firstOrNull() ?: 0
                                PageImage(
                                    source = source,
                                    path = path,
                                    index = singleIdx,
                                    fit = fit,
                                    crop = crop,
                                    filter = filter,
                                    reqW = reqW,
                                    reqH = reqH,
                                    enhanceLevel = enhanceLevel,
                                    contrast = contrast,
                                    noteConfig = noteConfigFor(singleIdx),
                                    modifier = Modifier.fillMaxSize(),
                                )
                            } else {
                                Row(Modifier.fillMaxSize()) {
                                    ordered.forEach { idx ->
                                        Box(Modifier.weight(1f).fillMaxHeight()) {
                                            PageImage(
                                                source = source,
                                                path = path,
                                                index = idx,
                                                fit = fit,
                                                crop = crop,
                                                filter = filter,
                                                reqW = reqW,
                                                reqH = reqH,
                                                enhanceLevel = enhanceLevel,
                                                contrast = contrast,
                                                noteConfig = noteConfigFor(idx),
                                                modifier = Modifier.fillMaxSize(),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        ZoomablePage(
                            resetKey = pageIndex,
                            resetSignal = resetSignal,
                            enableZoom = true,
                            enableGestures = !notesBlock,
                            onTap = { x, _ -> handleTap(x) },
                            onZoomChanged = { z -> if (pagerState.currentPage == pageIndex) zoomed = z },
                            modifier = Modifier.fillMaxSize(),
                        ) {
                            PageImage(
                                source = source,
                                path = path,
                                index = pageIndex,
                                fit = fit,
                                crop = crop,
                                filter = filter,
                                reqW = reqW,
                                reqH = reqH,
                                enhanceLevel = enhanceLevel,
                                contrast = contrast,
                                noteConfig = noteConfigFor(pageIndex),
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                    }
                }
            }
            listState != null -> {
                // Pinch zoom for webtoon pages. At 1x the list scrolls normally; while zoomed the
                // list is locked and one finger pans the enlarged page.
                PinchZoomBox(
                    resetSignal = resetSignal,
                    enableGestures = !notesBlock,
                    onZoomChanged = { zoomed = it },
                    // Taps are handled by each page item, so they are not doubled here.
                    modifier = Modifier.fillMaxSize(),
                ) {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        userScrollEnabled = !zoomed && !notesBlock,
                        contentPadding = PaddingValues(vertical = if (gaps) 6.dp else 0.dp),
                        verticalArrangement = Arrangement.spacedBy(if (gaps) (4 + gapSize * 6).dp else 0.dp),
                    ) {
                        items(pageCount, key = { "$path#$it" }) { idx ->
                            VerticalPageItem(
                                source = source,
                                path = path,
                                index = idx,
                                crop = crop,
                                filter = filter,
                                reqW = reqW,
                                reqH = reqH,
                                enhanceLevel = enhanceLevel,
                                contrast = contrast,
                                tapEnabled = !notesBlock,
                                noteConfig = noteConfigFor(idx),
                                onTap = handleVerticalTap,
                            )
                        }
                    }
                }
            }
        }

        // ---------------- Floating notebook & note indicator ----------------
        if (floatingNotebook) {
            FloatingNotebookPanel(
                store = notesStore,
                workPath = path,
                workTitle = source.title,
                chapter = source.pages.getOrNull(currentPage)?.chapter ?: 0,
                onClose = { floatingNotebook = false },
                modifier = Modifier.align(Alignment.TopEnd).statusBarsPadding().padding(top = 54.dp),
            )
        }
        if (pageHasNote && !notesMode && !highlightMode && !showNotes) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .statusBarsPadding()
                    .padding(top = 54.dp, end = 6.dp)
                    .minimumInteractiveComponentSize()
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable { showNotes = true },
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(com.vibecomics.app.ui.theme.AccentSoft.copy(alpha = 0.9f))
                        .border(1.dp, Color.White.copy(alpha = 0.4f), CircleShape)
                )
            }
        }

        // ---------------- Brightness overlay ----------------
        if (prefs.brightness != 50) {
            val delta = (prefs.brightness - 50) / 50f
            Box(
                Modifier
                    .matchParentSize()
                    .background(
                        if (delta < 0) Color.Black.copy(alpha = -delta * 0.72f)
                        else Color.White.copy(alpha = delta * 0.5f)
                    )
            )
        }

        // ---------------- End of comic: previous / next file ----------------
        AnimatedVisibility(
            visible = atComicEnd && entryCompleted && sheet == null,
            enter = fadeIn() + slideInVertically { it },
            exit = fadeOut() + slideOutVertically { it },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(start = 16.dp, end = 16.dp, bottom = if (chrome) 176.dp else 26.dp),
        ) {
            EndOfComicCard(
                prev = prevSibling,
                next = nextSibling,
                onPrev = { openSibling(prevSibling) },
                onNext = { openSibling(nextSibling) },
            )
        }

        // ---------------- Note / highlight toolbar ----------------
        AnimatedVisibility(
            visible = notesMode || highlightMode,
            enter = fadeIn() + slideInVertically { it },
            exit = fadeOut() + slideOutVertically { it },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 10.dp, vertical = 10.dp),
        ) {
            NoteToolbar(
                highlightMode = highlightMode,
                eraser = eraser,
                penColor = penColor,
                penWidth = penWidth,
                notebooks = notesStore.notebooks,
                selectedNotebookId = noteNotebookId,
                onPickColor = { penColor = it; eraser = false },
                onPickWidth = { penWidth = it },
                onToggleEraser = { eraser = !eraser },
                onPickNotebook = { noteNotebookId = it },
                onAddText = if (!highlightMode) ({ addTextDialog = true }) else null,
                onClose = {
                    notesMode = false
                    highlightMode = false
                    eraser = false
                    chrome = true
                },
            )
        }
        if (highlightBusy) {
            Row(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(top = 54.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Color.Black.copy(alpha = 0.82f))
                    .border(1.dp, Color.White.copy(alpha = 0.2f), RoundedCornerShape(50))
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CircularProgressIndicator(color = Color.White, strokeWidth = 1.5.dp, modifier = Modifier.size(13.dp))
                Spacer(Modifier.width(7.dp))
                Text(t(Str.highlightMode), color = Color.White, style = MaterialTheme.typography.labelSmall)
            }
        }
        highlightToast?.let { msg ->
            Text(
                text = msg,
                color = Color.White,
                style = MaterialTheme.typography.labelSmall,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(top = 54.dp, start = 18.dp, end = 18.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xE60B0B14))
                    .border(1.dp, com.vibecomics.app.ui.theme.AccentSoft.copy(alpha = 0.55f), RoundedCornerShape(16.dp))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
            )
        }

        // ---------------- Top chrome ----------------
        AnimatedVisibility(
            visible = chrome,
            enter = fadeIn(tween(220)) + slideInVertically(tween(260)) { -it },
            exit = fadeOut(tween(160)) + slideOutVertically(tween(200)) { -it },
            modifier = Modifier.align(Alignment.TopCenter),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color(0xE806060E), Color(0x9906060E), Color.Transparent)
                        )
                    )
                    .displayCutoutPadding()
                    .statusBarsPadding()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(Brush.verticalGradient(listOf(Color(0xE6141422), Color(0xEB0A0A14))))
                        .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(22.dp))
                        .padding(horizontal = 4.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TopHudIcon(Icons.AutoMirrored.Rounded.ArrowBack, t(Str.goBack), onClick = onBack)
                    Spacer(Modifier.width(4.dp))
                    Column(Modifier.weight(1f).padding(horizontal = 4.dp)) {
                        Text(
                            text = source.title,
                            color = Color.White,
                            style = MaterialTheme.typography.titleSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = subtitle,
                            color = AccentSoft.copy(alpha = 0.85f),
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    TopHudIcon(Icons.Rounded.Translate, t(Str.translateOcr), active = prefs.translateEnabled) {
                        prefs.setTranslateEnabled(!prefs.translateEnabled)
                    }
                    TopHudIcon(Icons.Rounded.AutoFixHigh, t(Str.imageQuality), active = prefs.qualityEnhance) {
                        prefs.setQualityEnhance(!prefs.qualityEnhance)
                    }
                    val isBookmarked = bookmarks.has(path, currentPage)
                    TopHudIcon(
                        icon = if (isBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                        description = t(if (isBookmarked) Str.removeBookmark else Str.addBookmark),
                        active = isBookmarked,
                    ) { bookmarks.toggle(path, currentPage) }
                    TopHudIcon(Icons.Rounded.ScreenRotation, t(Str.rotateDevice), onClick = rotate)
                }
            }
        }

        // ---------------- Hint ----------------
        AnimatedVisibility(
            visible = chrome && showHint,
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 190.dp),
        ) {
            Text(
                text = t(Str.tapHint),
                color = Color.White,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(Color.Black.copy(alpha = 0.78f))
                    .border(1.dp, Line, RoundedCornerShape(50))
                    .padding(horizontal = 16.dp, vertical = 9.dp),
            )
        }

        // ---------------- Bottom chrome ----------------
        AnimatedVisibility(
            visible = chrome,
            enter = fadeIn(tween(220)) + slideInVertically(tween(260)) { it },
            exit = fadeOut(tween(160)) + slideOutVertically(tween(200)) { it },
            modifier = Modifier.align(Alignment.BottomCenter),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Transparent, Color(0x9906060C), Color(0xE805050A))
                        )
                    )
                    .navigationBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                AnimatedVisibility(
                    visible = sliderDrag,
                    enter = fadeIn(tween(140)),
                    exit = fadeOut(tween(140)),
                ) {
                    ThumbPreview(
                        source = source,
                        path = path,
                        page = previewPage,
                        modifier = Modifier.padding(bottom = 12.dp),
                    )
                }
                // Sleek floating two-tier glass reader dock
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(26.dp))
                        .background(Brush.verticalGradient(listOf(Color(0xEB151524), Color(0xF50A0A14))))
                        .border(
                            1.dp,
                            Brush.linearGradient(listOf(AccentSoft.copy(alpha = 0.28f), Color.White.copy(alpha = 0.14f), Line)),
                            RoundedCornerShape(26.dp),
                        )
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    // Tier 1: Clean page navigation arrows + scrubber slider + tappable page pill
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        HudIcon(Icons.Rounded.ChevronLeft, t(Str.previousPage)) { step(-1) }
                        Slider(
                            value = sliderValue.coerceIn(0f, (pageCount - 1).coerceAtLeast(1).toFloat()),
                            onValueChange = { value ->
                                sliderDrag = true
                                sliderValue = value
                                previewPage = value.roundToInt().coerceIn(0, pageCount - 1)
                            },
                            onValueChangeFinished = {
                                val target = previewPage
                                sliderDrag = false
                                goToPage(target)
                            },
                            valueRange = 0f..(pageCount - 1).coerceAtLeast(1).toFloat(),
                            modifier = Modifier.weight(1f),
                            colors = SliderDefaults.colors(
                                thumbColor = AccentSoft,
                                activeTrackColor = Accent,
                                inactiveTrackColor = Color.White.copy(alpha = 0.18f),
                            ),
                        )
                        HudIcon(Icons.Rounded.ChevronRight, t(Str.nextPage)) { step(1) }
                        Spacer(Modifier.width(2.dp))
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .widthIn(min = 54.dp)
                                .heightIn(min = 40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color.White.copy(alpha = 0.06f))
                                .border(1.dp, Line, RoundedCornerShape(12.dp))
                                .clickable { jumpDialog = true }
                                .padding(horizontal = 8.dp, vertical = 5.dp),
                        ) {
                            Text(
                                text = pagesLabel(currentPage, pageCount),
                                color = Color.White,
                                style = MaterialTheme.typography.labelSmall,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                            )
                            Text(
                                text = "${((currentPage + 1) * 100 / pageCount.coerceAtLeast(1))}%",
                                color = AccentSoft,
                                style = MaterialTheme.typography.labelSmall,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                            )
                        }
                    }

                    // Hairline divider separating scrubber from tool icons
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                            .height(1.dp)
                            .background(Line.copy(alpha = 0.6f))
                    )

                    // Tier 2: Calm, evenly spaced reader action icons
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val playActive = if (layout == ReadLayout.VERTICAL) prefs.autoScroll else prefs.autoNext
                        HudIcon(
                            icon = if (playActive) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            description = t(if (layout == ReadLayout.VERTICAL) Str.autoScroll else Str.slideshow),
                            tint = if (playActive) AccentSoft else Color.White,
                            active = playActive,
                            onClick = {
                                if (layout == ReadLayout.VERTICAL) prefs.setAutoScroll(!prefs.autoScroll)
                                else prefs.setAutoNext(!prefs.autoNext)
                            },
                        )
                        HudIcon(Icons.Rounded.GridView, t(Str.pagesGrid)) { sheet = ReaderSheet.PAGES }
                        HudIcon(Icons.Rounded.Bookmarks, t(Str.bookmarks)) { sheet = ReaderSheet.BOOKMARKS }
                        HudIcon(
                            icon = Icons.Rounded.Edit,
                            description = t(Str.notesTitle),
                            active = notesMode || showNotes || highlightMode,
                        ) { sheet = ReaderSheet.NOTES }
                        if (source.chapters.size > 1) {
                            HudIcon(Icons.Rounded.AutoStories, t(Str.chapters)) { sheet = ReaderSheet.CHAPTERS }
                        }
                        HudIcon(Icons.Rounded.Tune, t(Str.quickSettings)) { sheet = ReaderSheet.SETTINGS }
                    }
                }
            }
        }

        // ---------------- Jump to page ----------------
        if (jumpDialog) {
            VibeInputDialog(
                title = t(Str.jumpToPageTitle),
                confirmLabel = t(Str.go),
                hint = t(Str.jumpToPageHint),
                onConfirm = { raw ->
                    val number = raw.filter { it.isDigit() }.toIntOrNull()
                    jumpDialog = false
                    if (number != null) goToPage((number - 1).coerceIn(0, pageCount - 1))
                },
                onDismiss = { jumpDialog = false },
            )
        }

        // ---------------- Add text note ----------------
        if (addTextDialog) {
            VibeInputDialog(
                title = t(Str.textNote),
                confirmLabel = t(Str.save),
                hint = t(Str.textNoteHint),
                onConfirm = { raw ->
                    val value = raw.trim()
                    addTextDialog = false
                    if (value.isNotEmpty()) {
                        val targetPage = lastNotePage.coerceIn(0, (pageCount - 1).coerceAtLeast(0))
                        val existing = notesStore.pageNote(path, targetPage)
                        val texts = (existing?.texts ?: emptyList()) + NoteText(
                            notebookId = noteNotebookId,
                            x = lastNoteTap.x.coerceIn(0f, 1f),
                            y = lastNoteTap.y.coerceIn(0f, 1f),
                            text = value,
                            color = penColor,
                            size = 14f,
                        )
                        notesStore.savePageNote(path, targetPage, existing?.strokes ?: emptyList(), texts)
                        showNotes = true
                    }
                },
                onDismiss = { addTextDialog = false },
            )
        }

        // ---------------- Sheets ----------------
        val activeSheet = sheet
        if (activeSheet != null) {
            val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
            ModalBottomSheet(
                onDismissRequest = { sheet = null },
                sheetState = sheetState,
                containerColor = Surface1,
                contentColor = Ink,
                shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp),
                dragHandle = { BottomSheetDefaults.DragHandle(color = Color.White.copy(alpha = 0.35f)) },
            ) {
                when (activeSheet) {
                    ReaderSheet.SETTINGS -> Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 20.dp)
                            .padding(bottom = 28.dp),
                    ) {
                        SheetHeader(t(Str.quickSettings)) { sheet = null }
                        ReaderSettingsPanel(prefs)
                    }
                    ReaderSheet.BOOKMARKS -> Column(Modifier.fillMaxWidth().padding(bottom = 22.dp)) {
                        SheetHeader(t(Str.bookmarks)) { sheet = null }
                        BookmarksSheet(
                            path = path,
                            source = source,
                            currentPage = currentPage,
                            pages = bookmarks.pages(path),
                            currentBookmarked = bookmarks.has(path, currentPage),
                            onToggleCurrent = { bookmarks.toggle(path, currentPage) },
                            onRemove = { bookmarks.remove(path, it) },
                            onSelect = {
                                sheet = null
                                goToPage(it)
                            },
                        )
                    }
                    ReaderSheet.CHAPTERS -> Column(Modifier.fillMaxWidth().padding(bottom = 22.dp)) {
                        SheetHeader(t(Str.chapters)) { sheet = null }
                        ChaptersSheet(
                            source = source,
                            currentPage = currentPage,
                            onSelect = {
                                sheet = null
                                goToPage(it)
                            },
                        )
                    }
                    ReaderSheet.PAGES -> Column(Modifier.fillMaxWidth().padding(bottom = 22.dp)) {
                        SheetHeader(t(Str.pagesGrid)) { sheet = null }
                        PagesGridSheet(
                            source = source,
                            path = path,
                            currentPage = currentPage,
                            onSelect = {
                                sheet = null
                                goToPage(it)
                            },
                        )
                    }
                    ReaderSheet.NOTES -> Column(Modifier.fillMaxWidth().padding(bottom = 24.dp)) {
                        SheetHeader(t(Str.notesTitle)) { sheet = null }
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(t(Str.highlightHint), style = MaterialTheme.typography.bodySmall, color = Muted)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                SelectChip(t(Str.notesMode), notesMode, {
                                    notesMode = !notesMode
                                    if (notesMode) {
                                        highlightMode = false
                                        eraser = false
                                        chrome = false
                                        sheet = null
                                    }
                                })
                                SelectChip(t(Str.highlightMode), highlightMode, {
                                    highlightMode = !highlightMode
                                    if (highlightMode) {
                                        notesMode = false
                                        eraser = false
                                        chrome = false
                                        sheet = null
                                    }
                                })
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                SelectChip(t(if (showNotes) Str.hideNotes else Str.showNotes), showNotes, {
                                    showNotes = !showNotes
                                    sheet = null
                                })
                                SelectChip(t(Str.floatingNotebook), floatingNotebook, {
                                    floatingNotebook = !floatingNotebook
                                    sheet = null
                                })
                                SelectChip(t(Str.textNote), false, {
                                    addTextDialog = true
                                    sheet = null
                                })
                            }
                            Text(t(Str.notebook), style = MaterialTheme.typography.labelMedium, color = Ink)
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                notesStore.notebooks.forEach { nb ->
                                    SelectChip(nb.name, nb.id == noteNotebookId, { noteNotebookId = nb.id })
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VerticalPageItem(
    source: ComicSource,
    path: String,
    index: Int,
    crop: Boolean,
    filter: com.vibecomics.app.core.FilterMode,
    reqW: Int,
    reqH: Int,
    enhanceLevel: Int,
    contrast: Int,
    tapEnabled: Boolean = true,
    noteConfig: PageNoteConfig? = null,
    onTap: (Float) -> Unit,
) {
    val dims = rememberPageDims(source, path, index)
    // If reading the file size failed, use the decoded bitmap's own size so a tall webtoon
    // strip is never cut off at the bottom.
    var actual by remember(source, path, index) { mutableStateOf<Pair<Int, Int>?>(null) }
    val real = actual ?: dims
    val ratio = if (real != null && real.second > 0) {
        (real.first.toFloat() / real.second).coerceIn(0.05f, 4f)
    } else {
        0.72f
    }
    val tap by rememberUpdatedState(onTap)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(ratio)
            .then(
                if (tapEnabled) {
                    Modifier.pointerInput(index, path, tapEnabled) {
                        detectTapGestures(onTap = { pos -> if (size.width > 0) tap(pos.x / size.width) })
                    }
                } else Modifier
            ),
    ) {
        PageImage(
            source = source,
            path = path,
            index = index,
            fit = FitMode.WIDTH,
            crop = crop,
            filter = filter,
            reqW = reqW,
            reqH = reqH,
            enhanceLevel = enhanceLevel,
            contrast = contrast,
            noteConfig = noteConfig,
            modifier = Modifier.fillMaxSize(),
            onBitmapLoaded = { w, h -> if (w > 0 && h > 0) actual = w to h },
        )
    }
}

@Composable
private fun ThumbPreview(
    source: ComicSource,
    path: String,
    page: Int,
    modifier: Modifier = Modifier,
) {
    val bitmap by produceState<Bitmap?>(initialValue = null, path, page) {
        value = PageCache.loadThumb(source, path, page)
    }
    Column(modifier.width(92.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .width(84.dp)
                .height(114.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(Brush.linearGradient(listOf(Color(0xFF1A1D33), Color(0xFF090911))))
                .border(2.dp, AccentSoft.copy(alpha = 0.75f), RoundedCornerShape(14.dp)),
            contentAlignment = Alignment.Center,
        ) {
            val bmp = bitmap
            if (bmp != null && !bmp.isRecycled) {
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                CircularProgressIndicator(color = Violet, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = "${t(Str.page)} ${page + 1}",
            color = Color.White,
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(Color.Black.copy(alpha = 0.7f))
                .padding(horizontal = 10.dp, vertical = 3.dp),
        )
    }
}

/** "Finished" card with two arrows: previous file on the left, next file on the right. */
@Composable
private fun EndOfComicCard(
    prev: SiblingComic?,
    next: SiblingComic?,
    onPrev: () -> Unit,
    onNext: () -> Unit,
) {
    val endTitle = t(Str.endTitle)
    val endSub = t(Str.endSub)
    val prevLabel = t(if (prev != null) Str.prevFile else Str.noPrevFile)
    val nextLabel = t(if (next != null) Str.nextFile else Str.noNextFile)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(Brush.linearGradient(listOf(Color(0xF5131526), Color(0xFA08080F))))
            .border(1.dp, Brush.linearGradient(listOf(AccentSoft.copy(alpha = 0.55f), Accent.copy(alpha = 0.25f), Line)), RoundedCornerShape(24.dp))
            .padding(horizontal = 12.dp, vertical = 11.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.CheckCircle, null, tint = AccentSoft, modifier = Modifier.size(19.dp))
            Spacer(Modifier.width(7.dp))
            Column {
                Text(endTitle, color = Color.White, style = MaterialTheme.typography.titleSmall)
                Text(endSub, color = Color.White.copy(alpha = 0.65f), style = MaterialTheme.typography.labelSmall)
            }
        }
        Spacer(Modifier.height(10.dp))
        // Fixed left/right order regardless of app direction: left = previous file, right = next file.
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                FileNavButton(
                    icon = Icons.Rounded.ChevronLeft,
                    label = prevLabel,
                    name = prev?.title,
                    enabled = prev != null,
                    primary = false,
                    modifier = Modifier.weight(1f),
                    onClick = onPrev,
                )
                FileNavButton(
                    icon = Icons.Rounded.ChevronRight,
                    label = nextLabel,
                    name = next?.title,
                    enabled = next != null,
                    primary = true,
                    modifier = Modifier.weight(1f),
                    onClick = onNext,
                )
            }
        }
    }
}

@Composable
private fun FileNavButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    name: String?,
    enabled: Boolean,
    primary: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(16.dp)
    Row(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(shape)
            .then(
                if (primary && enabled) {
                    Modifier.background(Brush.linearGradient(listOf(AccentDeep, Accent)), shape)
                } else {
                    Modifier.background(Color.White.copy(alpha = 0.06f), shape)
                }
            )
            .border(1.dp, if (enabled) Accent.copy(alpha = 0.45f) else Line, shape)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (enabled) Color.White else Color.White.copy(alpha = 0.3f),
            modifier = Modifier.size(24.dp),
        )
        Spacer(Modifier.width(3.dp))
        Column(Modifier.weight(1f, fill = false)) {
            Text(
                text = label,
                color = if (enabled) Color.White else Color.White.copy(alpha = 0.4f),
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1,
            )
            if (name != null) {
                Text(
                    text = name,
                    color = if (enabled) Color.White.copy(alpha = 0.7f) else Color.White.copy(alpha = 0.3f),
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/** Frosted glass icon button for the top reader bar with 48dp accessible touch target. */
@Composable
private fun TopHudIcon(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    description: String,
    active: Boolean = false,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(13.dp))
                .background(
                    if (active) Brush.verticalGradient(listOf(Accent.copy(alpha = 0.45f), AccentDeep.copy(alpha = 0.42f)))
                    else Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.11f), Color.White.copy(alpha = 0.04f)))
                )
                .border(
                    1.dp,
                    if (active) AccentSoft.copy(alpha = 0.70f) else Color.White.copy(alpha = 0.14f),
                    RoundedCornerShape(13.dp),
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = description,
                tint = if (active) AccentSoft else Color.White,
                modifier = Modifier.size(19.dp),
            )
        }
    }
}

/** Accessible 48dp touch-target icon button with sleek 38dp visual pill for the reader dock. */
@Composable
private fun HudIcon(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    description: String,
    tint: Color = Color.White,
    active: Boolean = false,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(
                    if (active) Brush.linearGradient(listOf(Accent.copy(alpha = 0.42f), AccentDeep.copy(alpha = 0.30f)))
                    else Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.09f), Color.White.copy(alpha = 0.03f)))
                )
                .border(
                    1.dp,
                    if (active) AccentSoft.copy(alpha = 0.60f) else Color.White.copy(alpha = 0.11f),
                    CircleShape,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = description, tint = tint, modifier = Modifier.size(20.dp))
        }
    }
}
