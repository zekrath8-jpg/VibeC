package com.vibecomics.app.ui.online

import android.graphics.Bitmap
import android.view.KeyEvent
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.FormatListBulleted
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.NightlightRound
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.vibecomics.app.LocalApp
import com.vibecomics.app.core.FitMode
import com.vibecomics.app.core.KeyBus
import com.vibecomics.app.core.Str
import com.vibecomics.app.core.t
import com.vibecomics.app.data.CropDetector
import com.vibecomics.app.data.ImageEnhancer
import com.vibecomics.app.core.TranslationEngine
import com.vibecomics.app.data.OnlineApi
import com.vibecomics.app.data.OnlineChapter
import com.vibecomics.app.data.OnlineImageCache
import com.vibecomics.app.data.OnlineManga
import com.vibecomics.app.data.PanelExport
import com.vibecomics.app.data.TranslationPipeline
import com.vibecomics.app.data.Translator
import com.vibecomics.app.data.sliceTallBitmap
import com.vibecomics.app.ui.components.GhostButton
import com.vibecomics.app.ui.components.GradientButton
import com.vibecomics.app.ui.components.IconTile
import com.vibecomics.app.ui.components.SelectChip
import com.vibecomics.app.ui.components.VibeSearchField
import com.vibecomics.app.ui.components.pressable
import com.vibecomics.app.ui.reader.PinchZoomBox
import com.vibecomics.app.ui.reader.TranslationOverlay
import com.vibecomics.app.ui.theme.Accent
import com.vibecomics.app.ui.theme.AccentDeep
import com.vibecomics.app.ui.theme.AccentSoft
import com.vibecomics.app.ui.theme.Amber
import com.vibecomics.app.ui.theme.Ink
import com.vibecomics.app.ui.theme.Line
import com.vibecomics.app.ui.theme.LineStrong
import com.vibecomics.app.ui.theme.Mint
import com.vibecomics.app.ui.theme.Muted
import com.vibecomics.app.ui.theme.Surface1
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private enum class EyeTint(val overlay: Color) {
    NONE(Color.Transparent),
    DIM(Color(0x52000000)),
    WARM(Color(0x2EFFA83A)),
    NIGHT(Color(0x42FF7A28)),
}

private enum class ScrollSpeed(val pxPerSec: Float) {
    SLOW(110f),
    NORMAL(210f),
    FAST(340f),
}

private enum class OnlineReadMode {
    VERTICAL,
    HORIZONTAL_LTR,
    HORIZONTAL_RTL,
}

/**
 * Full-featured online comic reader:
 * - Vertical Webtoon, Horizontal LTR, and Manga RTL reading modes
 * - Exact page-level progress resume, per-page bookmarks & automatic read-chapter marking
 * - Volume key scroll / page turning via KeyBus
 * - Pinch-to-zoom & double-tap zoom (locks scroll/swipe while zoomed)
 * - Page jump slider + quick chapter & bookmark picker bottom sheet
 * - Auto-scroll with speed presets & eye-comfort night/warm/dim overlay
 * - Auto-enhance image restoration toggle (ImageEnhancer) & Save/Share current panel
 * - Seamless vertical tiling for ultra-tall manhwa strips + transient error auto-retry
 * - Unified reading stats tracking (sessions, unique pages, active reading time)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun OnlineReader(
    manga: OnlineManga,
    chapter: OnlineChapter,
    chapters: List<OnlineChapter>,
    onBack: () -> Unit,
    onChapter: (OnlineChapter) -> Unit,
    onChapters: (List<OnlineChapter>) -> Unit,
) {
    val app = LocalApp.current
    val store = app.online
    val prefs = app.prefs
    val stats = app.stats
    val context = LocalContext.current
    val chapterKey = "${chapter.sourceId}:${chapter.id}"

    var pages by remember(chapterKey) { mutableStateOf<List<String>>(emptyList()) }
    var loading by remember(chapterKey) { mutableStateOf(true) }
    var failed by remember(chapterKey) { mutableStateOf(false) }
    var reload by remember(chapterKey) { mutableIntStateOf(0) }
    var chrome by remember { mutableStateOf(true) }
    var currentIndex by remember(chapterKey) { mutableIntStateOf(0) }
    var navigating by remember(chapterKey) { mutableStateOf(false) }
    var zoomed by remember(chapterKey) { mutableStateOf(false) }
    var resetSignal by remember(chapterKey) { mutableIntStateOf(0) }
    var restoredInitialPage by remember(chapterKey) { mutableStateOf(false) }
    var sessionCounted by remember(chapterKey) { mutableStateOf(false) }
    var panelBusy by remember { mutableStateOf(false) }

    // Reader pro controls (kept across chapter transitions within the same reading session)
    var translate by remember { mutableStateOf(prefs.translateEnabled) }
    var autoScroll by remember(chapterKey) { mutableStateOf(false) }
    var scrollSpeed by remember { mutableStateOf(ScrollSpeed.NORMAL) }
    var eyeTint by remember { mutableStateOf(EyeTint.NONE) }
    var readMode by remember { mutableStateOf(if (prefs.rtl) OnlineReadMode.HORIZONTAL_RTL else OnlineReadMode.VERTICAL) }
    var enhanceEnabled by remember { mutableStateOf(false) }
    var showChapterSheet by remember { mutableStateOf(false) }
    var showToolsBar by remember { mutableStateOf(false) }
    var batchTranslating by remember(chapterKey) { mutableStateOf(false) }
    var batchStatus by remember(chapterKey) { mutableStateOf("") }
    var sliderDragging by remember(chapterKey) { mutableStateOf(false) }
    var sliderValue by remember(chapterKey) { mutableFloatStateOf(0f) }

    val listState: LazyListState = remember(chapterKey) { LazyListState() }
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { (pages.size + 1).coerceAtLeast(1) })
    val scope = rememberCoroutineScope()
    val headers = remember(chapter.sourceId) { OnlineApi.imageHeaders(chapter.sourceId) }
    val savedPageForThisChapter = remember(chapterKey) {
        store.recentFor(manga.sourceId, manga.id)
            ?.takeIf { it.chapterId == chapter.id }
            ?.pageIndex ?: 0
    }
    val seenPages = remember(chapterKey) { mutableSetOf<Int>() }

    val panelSavedMsg = t(Str.panelSaved)
    val panelSaveFailedMsg = t(Str.panelSaveFailed)
    val bookmarkedMsg = t(Str.pageBookmarked)
    val bookmarkRemovedMsg = t(Str.pageBookmarkRemoved)
    val chapterTranslatedMsg = t(Str.chapterTranslated)
    val aiErrorMsg = t(Str.aiTranslateError)

    fun translateWholeChapter(force: Boolean = false) {
        if (batchTranslating || pages.isEmpty()) return
        app.syncEngineConfig()
        translate = true
        prefs.setTranslateEnabled(true)
        batchTranslating = true
        batchStatus = "0/${pages.size}"
        scope.launch {
            val res = TranslationPipeline.translateChapterBatch(
                pageUrls = pages,
                script = prefs.translateScript,
                target = prefs.translateTarget,
                force = force,
                loadBitmap = { _, pageUrl -> OnlineImageCache.load(pageUrl, 1080, headers) },
                onProgress = { _, _, phase -> batchStatus = phase },
            )
            batchTranslating = false
            batchStatus = ""
            if (res.error != null) {
                Toast.makeText(context, "$aiErrorMsg: ${res.error}", Toast.LENGTH_LONG).show()
            } else {
                Toast.makeText(context, "$chapterTranslatedMsg (${res.bubblesTranslated})", Toast.LENGTH_SHORT).show()
            }
        }
    }

    BackHandler {
        when {
            showChapterSheet -> showChapterSheet = false
            autoScroll -> autoScroll = false
            else -> onBack()
        }
    }

    // Unified stats: track active reading time while reader is open.
    DisposableEffect(chapterKey) {
        var lastTick = System.currentTimeMillis()
        val job = scope.launch {
            while (true) {
                delay(10_000L)
                val now = System.currentTimeMillis()
                val delta = (now - lastTick).coerceIn(0L, 60_000L)
                lastTick = now
                stats.addTime(delta)
            }
        }
        onDispose {
            job.cancel()
            val delta = (System.currentTimeMillis() - lastTick).coerceIn(0L, 60_000L)
            if (delta >= 1_000L) stats.addTime(delta)
            stats.save()
        }
    }

    // Normalize, deduplicate and strictly order chapters for this manga so prev/next never jumps wrong.
    val orderedChapters = remember(chapters, manga.sourceId, chapter.id) {
        val sameSource = chapters.filter { it.sourceId == manga.sourceId }
        val byKey = LinkedHashMap<String, OnlineChapter>()
        for (c in sameSource) {
            val k = OnlineApi.chapterDedupKey(c)
            val existing = byKey[k]
            if (existing == null || c.id == chapter.id) {
                byKey[k] = c
            }
        }
        byKey.values.sortedWith(compareBy({ it.order }, { OnlineApi.normalizeChapterNumber(it.number) }, { it.id }))
    }

    LaunchedEffect(manga.sourceId, manga.id, orderedChapters.isEmpty()) {
        if (orderedChapters.isEmpty()) {
            runCatching { OnlineApi.listChapters(manga.id, sourceId = manga.sourceId) }
                .getOrNull()?.takeIf { it.isNotEmpty() }?.let(onChapters)
        }
    }

    LaunchedEffect(chapterKey, reload) {
        loading = true
        failed = false
        pages = emptyList()
        currentIndex = 0
        restoredInitialPage = false
        val result = runCatching { OnlineApi.chapterPageUrls(chapterId = chapter.id, sourceId = chapter.sourceId) }
        val fetched = result.getOrNull()
        if (fetched != null) {
            pages = fetched
            if (fetched.isNotEmpty()) {
                val initPage = savedPageForThisChapter.coerceIn(0, fetched.lastIndex)
                store.saveProgress(manga, chapter, initPage)
                if (!sessionCounted) {
                    sessionCounted = true
                    stats.addSession()
                }
            }
        } else {
            failed = true
        }
        loading = false
    }

    // Jump to a page index in whichever layout mode is active.
    fun jumpToPage(target: Int) {
        if (pages.isEmpty()) return
        val clamped = target.coerceIn(0, pages.lastIndex)
        currentIndex = clamped
        sliderValue = clamped.toFloat()
        resetSignal++
        scope.launch {
            if (readMode == OnlineReadMode.VERTICAL) {
                listState.scrollToItem(clamped)
            } else {
                pagerState.scrollToPage(clamped)
            }
        }
    }

    // Restore exact saved page position once pages load or when switching reading modes.
    LaunchedEffect(chapterKey, pages.size, restoredInitialPage) {
        if (pages.isNotEmpty() && !restoredInitialPage) {
            restoredInitialPage = true
            val target = savedPageForThisChapter.coerceIn(0, pages.lastIndex)
            if (target > 0) {
                currentIndex = target
                sliderValue = target.toFloat()
                if (readMode == OnlineReadMode.VERTICAL) {
                    listState.scrollToItem(target)
                } else {
                    pagerState.scrollToPage(target)
                }
            }
        }
    }

    LaunchedEffect(readMode) {
        if (pages.isNotEmpty()) {
            val target = currentIndex.coerceIn(0, pages.lastIndex)
            if (readMode == OnlineReadMode.VERTICAL) {
                listState.scrollToItem(target)
            } else {
                pagerState.scrollToPage(target)
            }
        }
        if (readMode != OnlineReadMode.VERTICAL) autoScroll = false
    }

    // Hardware volume keys routed via KeyBus (scrolls in vertical mode, turns pages in horizontal modes).
    val keyAction = rememberUpdatedState<(Int) -> Boolean> { keyCode ->
        if (!prefs.volumeKeys || pages.isEmpty()) return@rememberUpdatedState false
        when (keyCode) {
            KeyEvent.KEYCODE_VOLUME_DOWN -> {
                if (readMode == OnlineReadMode.VERTICAL) {
                    scope.launch { listState.animateScrollBy(680f) }
                } else {
                    scope.launch {
                        val target = (pagerState.currentPage + 1).coerceAtMost(pages.size)
                        pagerState.animateScrollToPage(target)
                    }
                }
                true
            }
            KeyEvent.KEYCODE_VOLUME_UP -> {
                if (readMode == OnlineReadMode.VERTICAL) {
                    scope.launch { listState.animateScrollBy(-680f) }
                } else {
                    scope.launch {
                        val target = (pagerState.currentPage - 1).coerceAtLeast(0)
                        pagerState.animateScrollToPage(target)
                    }
                }
                true
            }
            else -> false
        }
    }
    DisposableEffect(Unit) {
        KeyBus.handler = { code -> keyAction.value(code) }
        onDispose { KeyBus.handler = null }
    }

    // Auto-hide controls after a calm reading pause.
    LaunchedEffect(chrome, chapterKey, sliderDragging, showToolsBar, showChapterSheet) {
        if (chrome && !sliderDragging && !showToolsBar && !showChapterSheet) {
            delay(4400)
            chrome = false
        }
    }

    // Smooth Auto-Scroll loop (vertical mode only).
    LaunchedEffect(autoScroll, scrollSpeed, zoomed, showChapterSheet, pages.size, readMode) {
        if (!autoScroll || zoomed || showChapterSheet || pages.isEmpty() || readMode != OnlineReadMode.VERTICAL) {
            return@LaunchedEffect
        }
        var lastNs = withFrameNanos { it }
        while (autoScroll && !zoomed && !showChapterSheet && readMode == OnlineReadMode.VERTICAL) {
            val nowNs = withFrameNanos { it }
            val dt = ((nowNs - lastNs) / 1_000_000_000f).coerceIn(0f, 0.05f)
            lastNs = nowNs
            val consumed = listState.scrollBy(scrollSpeed.pxPerSec * dt)
            if (consumed <= 0.1f && !listState.canScrollForward) {
                autoScroll = false
                break
            }
        }
    }

    // Stop auto-scroll if user starts manually scrolling backwards.
    LaunchedEffect(listState) {
        snapshotFlow { listState.isScrollInProgress }.collect { dragging ->
            if (dragging && autoScroll && listState.lastScrolledBackward) {
                autoScroll = false
            }
        }
    }

    // Track visible page, persist exact position, mark chapter read, record unique stats, and preload upcoming pages.
    LaunchedEffect(chapterKey, readMode, listState, pagerState, pages) {
        if (pages.isEmpty()) return@LaunchedEffect
        val preloadJobs = HashMap<Int, Job>()
        snapshotFlow {
            if (readMode == OnlineReadMode.VERTICAL) listState.firstVisibleItemIndex else pagerState.currentPage
        }.collect { rawIdx ->
            val clamped = rawIdx.coerceIn(0, pages.lastIndex)
            currentIndex = clamped
            if (!sliderDragging) sliderValue = clamped.toFloat()
            if (restoredInitialPage) {
                store.updatePage(manga.sourceId, manga.id, chapter.id, clamped)
            }
            if (seenPages.add(clamped)) {
                stats.addPages(1)
            }
            if (clamped >= pages.lastIndex - 1 || pages.size == 1) {
                store.markChapterRead(manga.sourceId, manga.id, chapter.id)
            }
            for (i in clamped..(clamped + 3)) {
                if (i in pages.indices && preloadJobs[i]?.isActive != true) {
                    val pageUrl = pages[i]
                    preloadJobs[i] = launch(Dispatchers.IO) {
                        OnlineImageCache.load(pageUrl, 1080, headers)
                    }
                }
            }
            val stale = preloadJobs.keys.filter { it < clamped - 1 || it > clamped + 6 }
            for (k in stale) preloadJobs.remove(k)?.cancel()
        }
    }

    val index = orderedChapters.indexOfFirst { it.sourceId == chapter.sourceId && it.id == chapter.id }
    val prev = if (index > 0) orderedChapters[index - 1] else null
    val next = if (index >= 0 && index < orderedChapters.lastIndex) orderedChapters[index + 1] else null
    val isCurrentBookmarked = store.isPageBookmarked(manga.sourceId, manga.id, chapter.id, currentIndex)
    val chapterBookmarks = store.bookmarkedPages(manga.sourceId, manga.id, chapter.id)

    fun jumpToChapter(target: OnlineChapter) {
        if (navigating || (target.sourceId == chapter.sourceId && target.id == chapter.id)) return
        navigating = true
        autoScroll = false
        showChapterSheet = false
        onChapter(target)
    }

    fun exportCurrentPanel(share: Boolean) {
        if (panelBusy || pages.isEmpty()) return
        val url = pages.getOrNull(currentIndex) ?: return
        panelBusy = true
        scope.launch {
            val raw = OnlineImageCache.peek(url, 1080) ?: OnlineImageCache.load(url, 1080, headers)
            val finalBmp = if (raw != null && !raw.isRecycled) {
                if (enhanceEnabled) ImageEnhancer.enhance(raw, level = 2) else raw
            } else null
            val ok = if (finalBmp != null) {
                val label = "${manga.title} - ${chapter.label} p${currentIndex + 1}"
                if (share) PanelExport.sharePanel(context, finalBmp, label)
                else PanelExport.saveToGallery(context, finalBmp, label)
            } else false
            panelBusy = false
            if (!share || !ok) {
                Toast.makeText(
                    context,
                    if (ok) panelSavedMsg else panelSaveFailedMsg,
                    Toast.LENGTH_SHORT,
                ).show()
            }
        }
    }

    Box(Modifier.fillMaxSize().background(Color.Black)) {
        when {
            loading -> {
                Column(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    CircularProgressIndicator(color = AccentSoft, strokeWidth = 3.dp)
                    Spacer(Modifier.height(12.dp))
                    Text(t(Str.onlinePages), style = MaterialTheme.typography.bodySmall, color = Muted)
                }
            }
            failed -> {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(24.dp)) {
                        OnlineError(
                            onRetry = { reload++ },
                            adult = chapter.sourceId == OnlineApi.SRC_NHENTAI || chapter.sourceId == OnlineApi.SRC_MANGADEX_18,
                        )
                        GhostButton(text = t(Str.goBack), onClick = onBack)
                    }
                }
            }
            pages.isEmpty() -> {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(24.dp)) {
                        Text(t(Str.onlineNoPages), style = MaterialTheme.typography.titleMedium, color = Ink, textAlign = TextAlign.Center)
                        Spacer(Modifier.height(14.dp))
                        GhostButton(text = t(Str.retry), onClick = { reload++ }, icon = Icons.Rounded.Refresh)
                        Spacer(Modifier.height(8.dp))
                        GhostButton(text = t(Str.goBack), onClick = onBack)
                    }
                }
            }
            readMode == OnlineReadMode.VERTICAL -> {
                PinchZoomBox(
                    resetSignal = resetSignal,
                    enableGestures = true,
                    onZoomChanged = { zoomed = it },
                    modifier = Modifier.fillMaxSize(),
                ) {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        userScrollEnabled = !zoomed,
                        contentPadding = PaddingValues(top = 62.dp, bottom = 128.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        itemsIndexed(pages, key = { i, url -> "$chapterKey:$i:$url" }) { _, url ->
                            RemotePage(
                                url = url,
                                sourceId = chapter.sourceId,
                                translate = translate,
                                enhance = enhanceEnabled,
                                onTap = { chrome = !chrome },
                            )
                        }
                        item(key = "$chapterKey:end_card") {
                            EndOfChapterCard(
                                next = next,
                                onNext = { next?.let { jumpToChapter(it) } },
                                onBack = onBack,
                            )
                        }
                    }
                }
            }
            else -> {
                HorizontalPager(
                    state = pagerState,
                    reverseLayout = readMode == OnlineReadMode.HORIZONTAL_RTL,
                    userScrollEnabled = !zoomed,
                    beyondViewportPageCount = 1,
                    modifier = Modifier.fillMaxSize(),
                ) { pageIdx ->
                    if (pageIdx < pages.size) {
                        PinchZoomBox(
                            resetSignal = resetSignal,
                            enableGestures = true,
                            onZoomChanged = { zoomed = it },
                            onTap = { x ->
                                when {
                                    x < 0.24f -> scope.launch {
                                        val step = if (readMode == OnlineReadMode.HORIZONTAL_RTL) 1 else -1
                                        val target = (pagerState.currentPage + step).coerceIn(0, pages.size)
                                        pagerState.animateScrollToPage(target)
                                    }
                                    x > 0.76f -> scope.launch {
                                        val step = if (readMode == OnlineReadMode.HORIZONTAL_RTL) -1 else 1
                                        val target = (pagerState.currentPage + step).coerceIn(0, pages.size)
                                        pagerState.animateScrollToPage(target)
                                    }
                                    else -> chrome = !chrome
                                }
                            },
                            modifier = Modifier.fillMaxSize(),
                        ) {
                            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                RemotePage(
                                    url = pages[pageIdx],
                                    sourceId = chapter.sourceId,
                                    translate = translate,
                                    enhance = enhanceEnabled,
                                    onTap = { chrome = !chrome },
                                    horizontalFit = true,
                                )
                            }
                        }
                    } else {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            EndOfChapterCard(
                                next = next,
                                onNext = { next?.let { jumpToChapter(it) } },
                                onBack = onBack,
                            )
                        }
                    }
                }
            }
        }

        // Non-blocking eye comfort tint overlay (Dim / Warm / Night)
        if (eyeTint != EyeTint.NONE) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(eyeTint.overlay)
            )
        }

        // Thin top progress strip
        if (!loading && pages.isNotEmpty()) {
            val progress by remember(pages) {
                derivedStateOf {
                    ((currentIndex + 1).toFloat() / pages.size.coerceAtLeast(1)).coerceIn(0f, 1f)
                }
            }
            Box(
                Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .height(3.dp)
                    .background(Color.White.copy(alpha = 0.08f)),
            ) {
                Box(
                    Modifier
                        .fillMaxWidth(progress)
                        .height(3.dp)
                        .background(Brush.horizontalGradient(listOf(AccentDeep, Accent, AccentSoft))),
                )
            }
        }

        // Top reader chrome bar
        AnimatedVisibility(
            visible = chrome,
            enter = fadeIn() + slideInVertically { -it },
            exit = fadeOut() + slideOutVertically { -it },
            modifier = Modifier.align(Alignment.TopCenter),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.94f), Color.Black.copy(alpha = 0.65f), Color.Transparent)))
                    .statusBarsPadding()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    GlassIconButton(onClick = onBack, size = 40.dp) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = t(Str.goBack), tint = Color.White)
                    }
                    Column(Modifier.weight(1f).padding(horizontal = 4.dp)) {
                        Text(
                            text = manga.title,
                            color = Color.White,
                            style = MaterialTheme.typography.titleSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = chapter.label,
                            color = Color.White.copy(alpha = 0.72f),
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (pages.isNotEmpty()) {
                        GlassIconButton(
                            onClick = {
                                val added = store.togglePageBookmark(manga.sourceId, manga.id, chapter.id, currentIndex)
                                Toast.makeText(context, if (added) bookmarkedMsg else bookmarkRemovedMsg, Toast.LENGTH_SHORT).show()
                            },
                            size = 40.dp,
                        ) {
                            Icon(
                                imageVector = if (isCurrentBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                                contentDescription = t(Str.bookmarkPage),
                                tint = if (isCurrentBookmarked) Amber else Color.White,
                                modifier = Modifier.size(19.dp),
                            )
                        }
                    }
                    if (orderedChapters.size > 1) {
                        GlassIconButton(onClick = { showChapterSheet = true }, size = 40.dp) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.FormatListBulleted,
                                contentDescription = t(Str.pickChapter),
                                tint = AccentSoft,
                                modifier = Modifier.size(19.dp),
                            )
                        }
                    }
                    if (readMode == OnlineReadMode.VERTICAL) {
                        GlassIconButton(
                            onClick = {
                                autoScroll = !autoScroll
                                if (autoScroll) chrome = false
                            },
                            size = 40.dp,
                        ) {
                            Icon(
                                imageVector = if (autoScroll) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = t(Str.autoScroll),
                                tint = if (autoScroll) Mint else Color.White,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                    GlassIconButton(
                        onClick = { showToolsBar = !showToolsBar },
                        size = 40.dp,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.NightlightRound,
                            contentDescription = t(Str.eyeComfort),
                            tint = if (eyeTint != EyeTint.NONE || enhanceEnabled || showToolsBar) AccentSoft else Color.White,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    GlassIconButton(
                        onClick = {
                            translate = !translate
                            prefs.setTranslateEnabled(translate)
                        },
                        size = 40.dp,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Translate,
                            contentDescription = t(Str.onlineTranslate),
                            tint = if (translate) AccentSoft else Color.White,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                }

                // Expandable Reader Pro Settings & Panel Tools Strip
                AnimatedVisibility(visible = showToolsBar) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color(0xEE11111E))
                            .border(1.dp, LineStrong, RoundedCornerShape(16.dp))
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(9.dp),
                    ) {
                        // Reading mode switcher (Vertical / Horizontal LTR / Manga RTL)
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(t(Str.readModeLabel), style = MaterialTheme.typography.labelSmall, color = Muted, modifier = Modifier.width(68.dp))
                            SelectChip(t(Str.modeVerticalStrip), readMode == OnlineReadMode.VERTICAL, { readMode = OnlineReadMode.VERTICAL })
                            SelectChip(t(Str.modeHorizontalLtr), readMode == OnlineReadMode.HORIZONTAL_LTR, { readMode = OnlineReadMode.HORIZONTAL_LTR })
                            SelectChip(t(Str.modeHorizontalRtl), readMode == OnlineReadMode.HORIZONTAL_RTL, { readMode = OnlineReadMode.HORIZONTAL_RTL })
                        }
                        // Eye comfort tint selector
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                t(Str.eyeComfort),
                                style = MaterialTheme.typography.labelSmall,
                                color = Muted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.widthIn(min = 54.dp, max = 82.dp),
                            )
                            EyeTint.entries.forEach { mode ->
                                val label = when (mode) {
                                    EyeTint.NONE -> t(Str.tintNone)
                                    EyeTint.DIM -> t(Str.tintDim)
                                    EyeTint.WARM -> t(Str.tintWarm)
                                    EyeTint.NIGHT -> t(Str.tintNight)
                                }
                                SelectChip(text = label, selected = eyeTint == mode, onClick = { eyeTint = mode })
                            }
                        }
                        // Auto-scroll speed (only when vertical)
                        if (readMode == OnlineReadMode.VERTICAL) {
                            Row(
                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    t(Str.autoScroll),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Muted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.widthIn(min = 54.dp, max = 82.dp),
                                )
                                ScrollSpeed.entries.forEach { sp ->
                                    val label = when (sp) {
                                        ScrollSpeed.SLOW -> t(Str.speedSlow)
                                        ScrollSpeed.NORMAL -> t(Str.speedNormal)
                                        ScrollSpeed.FAST -> t(Str.speedFast)
                                    }
                                    SelectChip(
                                        text = label,
                                        selected = scrollSpeed == sp,
                                        onClick = {
                                            scrollSpeed = sp
                                            autoScroll = true
                                        },
                                    )
                                }
                            }
                        }
                        // Image Enhance + Save Panel + Share Panel
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp),
                        ) {
                            SelectChip(
                                text = t(Str.autoEnhance),
                                selected = enhanceEnabled,
                                onClick = { enhanceEnabled = !enhanceEnabled },
                                icon = Icons.Rounded.AutoFixHigh,
                            )
                            SelectChip(
                                text = t(Str.savePanel),
                                selected = false,
                                onClick = { exportCurrentPanel(share = false) },
                                icon = Icons.Rounded.SaveAlt,
                            )
                            SelectChip(
                                text = t(Str.sharePanel),
                                selected = false,
                                onClick = { exportCurrentPanel(share = true) },
                                icon = Icons.Rounded.Share,
                            )
                            if (panelBusy) {
                                CircularProgressIndicator(color = AccentSoft, strokeWidth = 1.8.dp, modifier = Modifier.size(16.dp))
                            }
                        }
                        // Translation engine switcher + whole-chapter one-shot batch translation
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                t(Str.onlineTranslate),
                                style = MaterialTheme.typography.labelSmall,
                                color = Muted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.widthIn(min = 54.dp, max = 82.dp),
                            )
                            SelectChip(
                                text = t(Str.engineGeminiAi),
                                selected = prefs.translateEngine == TranslationEngine.GEMINI_AI,
                                onClick = {
                                    prefs.setTranslateEngine(TranslationEngine.GEMINI_AI)
                                    app.syncEngineConfig()
                                },
                            )
                            SelectChip(
                                text = t(Str.engineGoogleOnline),
                                selected = prefs.translateEngine == TranslationEngine.ONLINE_GOOGLE,
                                onClick = {
                                    prefs.setTranslateEngine(TranslationEngine.ONLINE_GOOGLE)
                                    app.syncEngineConfig()
                                },
                            )
                            SelectChip(
                                text = if (batchTranslating) batchStatus.ifBlank { t(Str.translatingChapter) } else t(Str.translateChapterBtn),
                                selected = batchTranslating,
                                onClick = { translateWholeChapter(force = false) },
                                icon = Icons.Rounded.Translate,
                                modifier = Modifier.testTag("translate_chapter_button"),
                            )
                            if (batchTranslating) {
                                CircularProgressIndicator(color = AccentSoft, strokeWidth = 1.8.dp, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }
        }

        // Bottom floating pill when Auto-Scroll is active while chrome is hidden
        AnimatedVisibility(
            visible = autoScroll && !chrome,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 18.dp),
        ) {
            Row(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(50))
                    .background(Color(0xDD10101D))
                    .border(1.dp, Mint.copy(alpha = 0.55f), RoundedCornerShape(50))
                    .clickable { autoScroll = false }
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(Icons.Rounded.Pause, contentDescription = t(Str.autoScroll), tint = Mint, modifier = Modifier.size(16.dp))
                Text(t(Str.autoScroll), style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold), color = Ink)
            }
        }

        // Bottom chrome: Page jump slider + Prev/Next chapter navigation
        AnimatedVisibility(
            visible = chrome,
            enter = fadeIn() + slideInVertically { it },
            exit = fadeOut() + slideOutVertically { it },
            modifier = Modifier.align(Alignment.BottomCenter),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.90f), Color.Black.copy(alpha = 0.97f))))
                    .navigationBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (pages.size > 1) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color.White.copy(alpha = 0.06f))
                            .border(1.dp, Line, RoundedCornerShape(16.dp))
                            .padding(horizontal = 12.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        val previewNum = (sliderValue.roundToInt() + 1).coerceIn(1, pages.size)
                        Text(
                            text = "$previewNum / ${pages.size}",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = AccentSoft,
                            maxLines = 1,
                        )
                        Slider(
                            value = sliderValue.coerceIn(0f, pages.lastIndex.toFloat()),
                            onValueChange = { v ->
                                sliderDragging = true
                                sliderValue = v
                            },
                            onValueChangeFinished = {
                                val target = sliderValue.roundToInt().coerceIn(0, pages.lastIndex)
                                sliderDragging = false
                                jumpToPage(target)
                            },
                            valueRange = 0f..pages.lastIndex.toFloat(),
                            colors = SliderDefaults.colors(
                                thumbColor = AccentSoft,
                                activeTrackColor = Accent,
                                inactiveTrackColor = Color.White.copy(alpha = 0.22f),
                            ),
                            modifier = Modifier.weight(1f).testTag("online_reader_page_slider"),
                        )
                        if (chapterBookmarks.isNotEmpty()) {
                            Icon(
                                imageVector = Icons.Rounded.Bookmark,
                                contentDescription = t(Str.bookmarkedPagesTitle),
                                tint = Amber,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OnlineNavButton(
                        icon = Icons.Rounded.ChevronLeft,
                        label = t(Str.prevChapter),
                        enabled = prev != null && !navigating,
                        modifier = Modifier.weight(1f),
                        onClick = { prev?.let { jumpToChapter(it) } },
                    )
                    OnlineNavButton(
                        icon = Icons.Rounded.ChevronRight,
                        label = t(Str.nextChapter),
                        enabled = next != null && !navigating,
                        primary = true,
                        modifier = Modifier.weight(1f),
                        onClick = { next?.let { jumpToChapter(it) } },
                    )
                }
            }
        }
    }

    if (showChapterSheet) {
        QuickChapterSheet(
            manga = manga,
            chapters = orderedChapters,
            currentChapter = chapter,
            bookmarkedPages = chapterBookmarks,
            onJumpPage = { p ->
                showChapterSheet = false
                jumpToPage(p)
            },
            onDismiss = { showChapterSheet = false },
            onSelect = { jumpToChapter(it) },
        )
    }
}

@Composable
private fun EndOfChapterCard(
    next: OnlineChapter?,
    onNext: () -> Unit,
    onBack: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 28.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(Brush.verticalGradient(listOf(Color(0xFF17172A), Color(0xFF0C0C16))))
            .border(1.dp, LineStrong, RoundedCornerShape(24.dp))
            .padding(horizontal = 20.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        IconTile(Icons.Rounded.CheckCircle, Mint, 48.dp)
        Text(
            text = t(Str.chapterFinished),
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = Ink,
        )
        Text(
            text = if (next != null) next.label else t(Str.noMoreChapters),
            style = MaterialTheme.typography.bodySmall,
            color = Muted,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(4.dp))
        if (next != null) {
            GradientButton(
                text = t(Str.goToNextChapter),
                onClick = onNext,
                icon = Icons.Rounded.AutoStories,
                modifier = Modifier.fillMaxWidth().testTag("online_reader_end_next_button"),
            )
        } else {
            GhostButton(
                text = t(Str.goBack),
                onClick = onBack,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun QuickChapterSheet(
    manga: OnlineManga,
    chapters: List<OnlineChapter>,
    currentChapter: OnlineChapter,
    bookmarkedPages: List<Int>,
    onJumpPage: (Int) -> Unit,
    onDismiss: () -> Unit,
    onSelect: (OnlineChapter) -> Unit,
) {
    val store = LocalApp.current.online
    var query by remember { mutableStateOf("") }
    var reverse by remember { mutableStateOf(false) }
    val filtered = remember(chapters, query, reverse) {
        val q = query.trim().lowercase()
        val list = if (q.isEmpty()) chapters else chapters.filter {
            it.number.lowercase().contains(q) || it.title.lowercase().contains(q)
        }
        if (reverse) list.asReversed() else list
    }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Surface1,
        dragHandle = { BottomSheetDefaults.DragHandle(color = LineStrong) },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 540.dp)
                .padding(horizontal = 16.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (bookmarkedPages.isNotEmpty()) {
                Text(
                    text = t(Str.bookmarkedPagesTitle),
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = Amber,
                )
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                ) {
                    bookmarkedPages.forEach { pIdx ->
                        SelectChip(
                            text = "${t(Str.pageLabel)} ${pIdx + 1}",
                            selected = true,
                            onClick = { onJumpPage(pIdx) },
                            icon = Icons.Rounded.Bookmark,
                        )
                    }
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = t(Str.pickChapter),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = Ink,
                    modifier = Modifier.weight(1f),
                )
                SelectChip(
                    text = t(if (reverse) Str.newestFirst else Str.oldestFirst),
                    selected = reverse,
                    onClick = { reverse = !reverse },
                    icon = Icons.Rounded.SwapVert,
                )
            }
            VibeSearchField(
                value = query,
                onValueChange = { query = it },
                placeholder = t(Str.searchChapterHint),
                onIme = {},
                modifier = Modifier.fillMaxWidth(),
            )
            LazyColumn(
                modifier = Modifier.fillMaxWidth().weight(1f, fill = false),
                contentPadding = PaddingValues(bottom = 18.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                itemsIndexed(filtered, key = { i, c -> "${c.sourceId}:${c.id}:$i" }) { _, ch ->
                    val isCurrent = ch.sourceId == currentChapter.sourceId && ch.id == currentChapter.id
                    val isRead = store.isChapterRead(manga.sourceId, manga.id, ch.id)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                if (isCurrent) Accent.copy(alpha = 0.24f)
                                else Color.White.copy(alpha = if (isRead) 0.025f else 0.055f)
                            )
                            .border(
                                1.dp,
                                if (isCurrent) AccentSoft.copy(alpha = 0.65f) else Line,
                                RoundedCornerShape(14.dp),
                            )
                            .clickable { onSelect(ch) }
                            .padding(horizontal = 12.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = ch.number.ifBlank { "?" },
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = when {
                                isCurrent -> AccentSoft
                                isRead -> Muted
                                else -> Ink
                            },
                        )
                        Text(
                            text = ch.title.ifBlank { ch.label },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isRead && !isCurrent) Muted else Ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        if (isRead) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = t(Str.chapterRead),
                                tint = Mint.copy(alpha = 0.85f),
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RemotePage(
    url: String,
    sourceId: String,
    translate: Boolean,
    enhance: Boolean,
    onTap: () -> Unit,
    horizontalFit: Boolean = false,
) {
    val headers = remember(sourceId) { OnlineApi.imageHeaders(sourceId) }
    var attempt by remember(url, sourceId) { mutableIntStateOf(0) }
    var autoRetried by remember(url, sourceId) { mutableStateOf(false) }
    var loadingFailed by remember(url, sourceId) { mutableStateOf(false) }
    val rawBitmap by produceState<Bitmap?>(
        initialValue = OnlineImageCache.peek(url, 1080),
        url, sourceId, attempt,
    ) {
        loadingFailed = false
        if (attempt > 0) OnlineImageCache.clearFailed(url)
        var loaded = OnlineImageCache.load(url, 1080, headers)
        if (loaded == null && !autoRetried && attempt == 0) {
            autoRetried = true
            delay(800)
            OnlineImageCache.clearFailed(url)
            loaded = OnlineImageCache.load(url, 1080, headers)
        }
        value = loaded
        if (loaded == null) loadingFailed = true
    }

    // Optional real-time restoration via existing ImageEnhancer engine.
    val enhancedBitmap by produceState<Bitmap?>(initialValue = rawBitmap, rawBitmap, enhance) {
        val src = rawBitmap
        value = if (src == null || src.isRecycled || !enhance) src
        else ImageEnhancer.enhance(src, level = 2)
    }

    val bmp = enhancedBitmap ?: rawBitmap
    val tiles = remember(bmp, horizontalFit) {
        if (bmp != null && !bmp.isRecycled && !horizontalFit) sliceTallBitmap(bmp, maxTileHeight = 2048) else emptyList()
    }
    val interaction = remember { MutableInteractionSource() }
    val failed = bmp == null && (loadingFailed || OnlineImageCache.recentlyFailed(url))
    Box(
        modifier = if (horizontalFit) {
            Modifier.fillMaxSize().background(Color.Black)
        } else {
            Modifier
                .fillMaxWidth()
                .then(
                    if (bmp != null && !bmp.isRecycled && bmp.height > 0) {
                        Modifier.aspectRatio(bmp.width.toFloat() / bmp.height.toFloat())
                    } else {
                        Modifier.aspectRatio(0.7f)
                    }
                )
                .background(Color.Black)
                .clickable(interactionSource = interaction, indication = null, onClick = onTap)
        },
        contentAlignment = Alignment.Center,
    ) {
        if (bmp != null && !bmp.isRecycled) {
            if (horizontalFit) {
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize(),
                )
            } else if (tiles.size <= 1) {
                Image(
                    bitmap = (tiles.firstOrNull() ?: bmp).asImageBitmap(),
                    contentDescription = null,
                    contentScale = ContentScale.FillWidth,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                Column(Modifier.fillMaxSize()) {
                    tiles.forEach { tile ->
                        if (!tile.isRecycled && tile.height > 0) {
                            Image(
                                bitmap = tile.asImageBitmap(),
                                contentDescription = null,
                                contentScale = ContentScale.FillWidth,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(tile.width.toFloat() / tile.height.toFloat()),
                            )
                        }
                    }
                }
            }
            if (translate) {
                // Anchor OCR & overlay to rawBitmap so toggling image enhance never restarts translation.
                RemoteTranslation(
                    url = url,
                    bmp = rawBitmap ?: bmp,
                    fit = if (horizontalFit) FitMode.HEIGHT else FitMode.WIDTH,
                )
            }
        } else if (failed) {
            Column(
                modifier = Modifier.padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                IconTile(Icons.Rounded.Refresh, AccentSoft, 46.dp)
                Spacer(Modifier.height(8.dp))
                Text(t(Str.onlineImageRetry), color = Ink, style = MaterialTheme.typography.labelMedium)
                Spacer(Modifier.height(8.dp))
                GhostButton(text = t(Str.retry), onClick = { attempt++ })
            }
        } else {
            CircularProgressIndicator(color = AccentSoft, strokeWidth = 2.dp, modifier = Modifier.size(22.dp))
        }
    }
}

/**
 * OCR + in-place persistent translation for one online page.
 * Keyed stably by URL + script + target + engine (independent of bitmap resolution or enhance),
 * so scrolling back and forth draws saved overlays instantaneously with zero re-translation.
 */
@Composable
private fun RemoteTranslation(url: String, bmp: Bitmap, fit: FitMode = FitMode.WIDTH) {
    val app = LocalApp.current
    val prefs = app.prefs
    val script = prefs.translateScript
    val target = prefs.translateTarget
    val engine = prefs.translateEngine
    val pipelineVersion = TranslationPipeline.version.intValue
    val key = remember(url, script, target, engine, prefs.aiTranslatePrompt, prefs.translatorGlossary) {
        TranslationPipeline.stableKey(url, 0, script, target, engine)
    }
    var bubbles by remember(key) { mutableStateOf(TranslationPipeline.cached(key).orEmpty()) }
    var busy by remember(key) { mutableStateOf(TranslationPipeline.cached(key) == null) }
    var errorMsg by remember(key) { mutableStateOf<String?>(null) }
    var retryTick by remember(key) { mutableIntStateOf(0) }

    LaunchedEffect(key, pipelineVersion, retryTick) {
        if (retryTick == 0) {
            val cached = TranslationPipeline.cached(key)
            if (cached != null) {
                bubbles = cached
                busy = false
                errorMsg = null
                return@LaunchedEffect
            }
        }
        busy = true
        errorMsg = null
        app.syncEngineConfig()
        val result = runCatching {
            TranslationPipeline.translatePage(bmp, key, script, target, force = retryTick > 0)
        }.getOrElse { emptyList() }
        bubbles = result
        errorMsg = if (result.isEmpty()) Translator.lastAiError else null
        busy = false
    }
    Box(Modifier.fillMaxSize()) {
        TranslationOverlay(
            bubbles = bubbles,
            bmpW = bmp.width,
            bmpH = bmp.height,
            crop = CropDetector.FULL,
            fit = fit,
            modifier = Modifier.matchParentSize(),
        )
        if (busy) {
            Row(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(8.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Color.Black.copy(alpha = 0.78f))
                    .border(1.dp, LineStrong, RoundedCornerShape(50))
                    .padding(horizontal = 9.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CircularProgressIndicator(color = Color.White, strokeWidth = 1.5.dp, modifier = Modifier.size(11.dp))
                Spacer(Modifier.width(6.dp))
                Text(t(Str.translating), color = Color.White, style = MaterialTheme.typography.labelSmall)
            }
        } else if (errorMsg != null) {
            Row(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(8.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Color(0xD93A1216))
                    .border(1.dp, Color(0xFFFF6B7A).copy(alpha = 0.55f), RoundedCornerShape(50))
                    .clickable { retryTick++ }
                    .padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Rounded.Refresh, contentDescription = t(Str.retry), tint = Color(0xFFFF9CA6), modifier = Modifier.size(13.dp))
                Spacer(Modifier.width(5.dp))
                Text(t(Str.retry), color = Color.White, style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

@Composable
private fun OnlineNavButton(
    icon: ImageVector,
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    primary: Boolean = false,
) {
    val shape = RoundedCornerShape(20.dp)
    Row(
        modifier = modifier
            .clip(shape)
            .then(
                if (primary && enabled) Modifier.background(Brush.linearGradient(listOf(AccentDeep, Accent, AccentSoft)))
                else Modifier.background(Color.White.copy(alpha = 0.08f))
            )
            .border(1.dp, if (enabled) Color.White.copy(alpha = 0.18f) else Line, shape)
            .pressable(onClick = onClick, enabled = enabled, scaleDown = 0.96f)
            .padding(horizontal = 12.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Icon(icon, contentDescription = label, tint = if (enabled) Color.White else Color.White.copy(alpha = 0.3f), modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(4.dp))
        Text(
            text = label,
            color = if (enabled) Color.White else Color.White.copy(alpha = 0.3f),
            style = MaterialTheme.typography.labelMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
