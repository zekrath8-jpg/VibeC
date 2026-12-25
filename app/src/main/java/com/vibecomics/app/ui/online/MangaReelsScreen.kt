package com.vibecomics.app.ui.online

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vibecomics.app.LocalApp
import com.vibecomics.app.core.Str
import com.vibecomics.app.core.t
import com.vibecomics.app.data.OnlineApi
import com.vibecomics.app.data.OnlineChapter
import com.vibecomics.app.data.OnlineImageCache
import com.vibecomics.app.data.OnlineManga
import com.vibecomics.app.data.Translator
import com.vibecomics.app.ui.components.EmptyState
import com.vibecomics.app.ui.components.GradientButton
import com.vibecomics.app.ui.components.pressable
import com.vibecomics.app.ui.components.sheenSweep
import com.vibecomics.app.ui.theme.Accent
import com.vibecomics.app.ui.theme.AccentDeep
import com.vibecomics.app.ui.theme.AccentSoft
import com.vibecomics.app.ui.theme.Amber
import com.vibecomics.app.ui.theme.Ice
import com.vibecomics.app.ui.theme.Ink
import com.vibecomics.app.ui.theme.Lavender
import com.vibecomics.app.ui.theme.Line
import com.vibecomics.app.ui.theme.LineStrong
import com.vibecomics.app.ui.theme.Mint
import com.vibecomics.app.ui.theme.Muted
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

private const val SLIDE_DURATION_MS = 4200
private const val MAX_PREVIEW_PANELS = 5

/** Picks up to 5 spread-out real panel URLs from a chapter so the reel feels like a real edit. */
internal fun pickReelPanels(urls: List<String>, maxCount: Int = MAX_PREVIEW_PANELS): List<String> {
    if (urls.isEmpty()) return emptyList()
    if (urls.size <= maxCount) return urls
    // Prefer skipping index 0 (often a scanlator credit banner) when plenty of pages exist.
    val start = if (urls.size >= 8) 1 else 0
    val usable = urls.subList(start, minOf(urls.size, start + 14))
    if (usable.size <= maxCount) return usable
    val step = (usable.size - 1).toFloat() / (maxCount - 1).coerceAtLeast(1)
    return (0 until maxCount).map { i ->
        usable[(i * step).toInt().coerceIn(0, usable.lastIndex)]
    }.distinct()
}

private fun sourceColorFor(sourceId: String): Color = when (sourceId) {
    OnlineApi.SRC_MANGADEX_FA -> Mint
    OnlineApi.SRC_MANGADEX_MANHWA -> Lavender
    OnlineApi.SRC_COMICK -> Amber
    OnlineApi.SRC_ASURA -> Ice
    else -> AccentSoft
}

private data class ReelMeta(
    val chapters: List<OnlineChapter> = emptyList(),
    val panelUrls: List<String> = emptyList(),
    val loaded: Boolean = false,
)

/**
 * Full-screen Instagram Reels / TikTok style discovery feed backed by real manga & manhwa
 * covers and live chapter panels with Ken Burns motion-comic panning.
 */
@Composable
fun MangaReelsScreen(
    initialSource: String = OnlineApi.SRC_ALL,
    seedItems: List<OnlineManga> = emptyList(),
    initialIndex: Int = 0,
    onBack: () -> Unit,
    onOpenManga: (OnlineManga, Int) -> Unit,
    onReadChapter: (OnlineManga, OnlineChapter, List<OnlineChapter>, Int) -> Unit,
) {
    BackHandler(onBack = onBack)

    val safeInitialSource = if (initialSource in OnlineApi.adultSourceIds || initialSource == OnlineApi.SRC_ADULT_ALL) {
        OnlineApi.SRC_ALL
    } else initialSource

    var source by remember { mutableStateOf(safeInitialSource) }
    var sort by remember { mutableStateOf("popular") }
    var selectedGenre by remember { mutableStateOf<String?>(null) }
    var items by remember { mutableStateOf(seedItems) }
    var offset by remember { mutableIntStateOf(seedItems.size) }
    var loading by remember { mutableStateOf(seedItems.isEmpty()) }
    var loadingMore by remember { mutableStateOf(false) }
    var autoFetchAttempts by remember { mutableIntStateOf(0) }
    var failed by remember { mutableStateOf(false) }
    var reload by remember { mutableIntStateOf(0) }
    val scope = rememberCoroutineScope()

    val genres = remember {
        listOf(
            "Action", "Fantasy", "Romance", "Adventure",
            "Comedy", "Drama", "Horror", "Sci-Fi",
            "Mystery", "Sports", "Slice of Life", "Supernatural",
        )
    }

    val displayedItems = remember(items, selectedGenre) {
        val g = selectedGenre ?: return@remember items
        items.filter { m -> m.tags.any { it.equals(g, ignoreCase = true) || it.contains(g, ignoreCase = true) } }
    }

    // Reload only when the user switches filter/sort or has no seeded list.
    var initializedWithSeed by remember { mutableStateOf(seedItems.isNotEmpty()) }
    LaunchedEffect(source, sort, reload) {
        if (initializedWithSeed && reload == 0 && items.isNotEmpty()) {
            initializedWithSeed = false
            loading = false
            return@LaunchedEffect
        }
        initializedWithSeed = false
        loading = true
        failed = false
        items = emptyList()
        offset = 0
        autoFetchAttempts = 0
        val res = runCatching {
            OnlineApi.listManga(query = "", sort = sort, offset = 0, limit = 24, sourceId = source, adult = false)
        }
        if (res.isSuccess) {
            val list = res.getOrDefault(emptyList())
            items = list
            offset = list.size
            if (list.isEmpty()) failed = false
        } else {
            failed = true
        }
        loading = false
    }

    fun loadMore() {
        if (loadingMore || loading) return
        loadingMore = true
        scope.launch {
            val res = runCatching {
                OnlineApi.listManga(query = "", sort = sort, offset = offset, limit = 24, sourceId = source, adult = false)
            }
            res.getOrNull()?.let { more ->
                val known = items.map { "${it.sourceId}:${it.id}" }.toSet()
                val fresh = more.filter { "${it.sourceId}:${it.id}" !in known }
                items = items + fresh
                offset += 24
            }
            loadingMore = false
        }
    }

    // Reset auto-fetch attempts when the user picks a different genre filter.
    LaunchedEffect(selectedGenre, source, sort) {
        autoFetchAttempts = 0
    }

    // When a genre filter narrows the visible list too much, pull more live catalog pages automatically.
    LaunchedEffect(selectedGenre, displayedItems.size, loading, loadingMore, autoFetchAttempts) {
        if (selectedGenre != null && !loading && !loadingMore && displayedItems.size < 6 && autoFetchAttempts < 3) {
            autoFetchAttempts++
            loadMore()
        }
    }

    val safeInitIndex = initialIndex.coerceIn(0, (displayedItems.size - 1).coerceAtLeast(0))
    val pagerState = rememberPagerState(initialPage = safeInitIndex, pageCount = { displayedItems.size })

    LaunchedEffect(pagerState.currentPage, displayedItems.size) {
        if (displayedItems.isNotEmpty() && pagerState.currentPage >= displayedItems.size - 4) {
            loadMore()
        }
    }

    LaunchedEffect(selectedGenre) {
        if (displayedItems.isNotEmpty()) {
            runCatching { pagerState.scrollToPage(0) }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF04040A)),
    ) {
        when {
            loading || (selectedGenre != null && displayedItems.isEmpty() && loadingMore) -> {
                Column(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    CircularProgressIndicator(color = AccentSoft, strokeWidth = 2.5.dp, modifier = Modifier.size(34.dp))
                    Text(
                        text = t(Str.reelsLoadingPanels),
                        style = MaterialTheme.typography.bodyMedium,
                        color = Muted,
                    )
                }
            }
            failed || displayedItems.isEmpty() -> {
                Box(Modifier.align(Alignment.Center).padding(horizontal = 24.dp)) {
                    EmptyState(
                        icon = Icons.Rounded.AutoStories,
                        title = t(if (failed) Str.onlineOffline else Str.reelsEmpty),
                        body = t(Str.reelsSubtitle),
                        actions = {
                            if (selectedGenre != null) {
                                GradientButton(t(Str.clearFilters), onClick = { selectedGenre = null }, icon = Icons.Rounded.Refresh)
                            } else {
                                GradientButton(t(Str.retry), onClick = { reload++ }, icon = Icons.Rounded.Refresh)
                            }
                        },
                    )
                }
            }
            else -> {
                VerticalPager(
                    state = pagerState,
                    modifier = Modifier.fillMaxSize().testTag("reels_vertical_pager"),
                    beyondViewportPageCount = 1,
                    key = { idx -> "${displayedItems[idx].sourceId}:${displayedItems[idx].id}" },
                ) { pageIdx ->
                    val manga = displayedItems[pageIdx]
                    val isActive = pagerState.currentPage == pageIdx
                    ReelCard(
                        manga = manga,
                        isActive = isActive,
                        onOpenManga = { onOpenManga(manga, pageIdx) },
                        onReadChapter = { ch, all -> onReadChapter(manga, ch, all, pageIdx) },
                    )
                }
            }
        }

        // Floating top bar: Back button + Title + Source filter strip + Sort pill
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xCC04040A), Color(0x6604040A), Color.Transparent)
                    )
                )
                .statusBarsPadding()
                .padding(top = 8.dp, bottom = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(48.dp)
                        .testTag("reels_back_button")
                        .clip(CircleShape)
                        .pressable(onClick = onBack, scaleDown = 0.90f),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.48f))
                            .border(1.dp, Color.White.copy(alpha = 0.20f), CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = t(Str.goBack),
                            tint = Color.White,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                }
                Text(
                    text = t(Str.reelsTitle),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                )
                // Quick Trending / Latest toggle pill
                val isLatest = sort == "latest"
                Row(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("reels_sort_toggle")
                        .clip(RoundedCornerShape(50))
                        .background(Color.Black.copy(alpha = 0.48f))
                        .border(1.dp, AccentSoft.copy(alpha = 0.45f), RoundedCornerShape(50))
                        .clickable { sort = if (isLatest) "popular" else "latest" }
                        .padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = t(if (isLatest) Str.reelsLatest else Str.reelsTrending),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = AccentSoft,
                        maxLines = 1,
                    )
                }
            }

            // Source selector chips (non-adult live sources)
            val chips = listOf(
                OnlineApi.SRC_ALL to t(Str.allSources),
                OnlineApi.SRC_MANGADEX_FA to OnlineApi.sourceName(OnlineApi.SRC_MANGADEX_FA),
                OnlineApi.SRC_MANGADEX_MANHWA to OnlineApi.sourceName(OnlineApi.SRC_MANGADEX_MANHWA),
                OnlineApi.SRC_COMICK to OnlineApi.sourceName(OnlineApi.SRC_COMICK),
                OnlineApi.SRC_ASURA to OnlineApi.sourceName(OnlineApi.SRC_ASURA),
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                chips.forEach { (id, label) ->
                    val selected = source == id
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(
                                if (selected) Accent.copy(alpha = 0.85f)
                                else Color.Black.copy(alpha = 0.42f)
                            )
                            .border(
                                1.dp,
                                if (selected) Color.White.copy(alpha = 0.45f) else Color.White.copy(alpha = 0.16f),
                                RoundedCornerShape(50),
                            )
                            .clickable {
                                if (source != id) source = id
                            }
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            ),
                            color = Color.White,
                            maxLines = 1,
                        )
                    }
                }
            }

            // Genre filter chips (non-adult live feed filter)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(7.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val allSelected = selectedGenre == null
                Box(
                    modifier = Modifier
                        .testTag("reels_genre_all")
                        .clip(RoundedCornerShape(50))
                        .background(if (allSelected) Mint.copy(alpha = 0.28f) else Color.Black.copy(alpha = 0.36f))
                        .border(1.dp, if (allSelected) Mint.copy(alpha = 0.72f) else Color.White.copy(alpha = 0.14f), RoundedCornerShape(50))
                        .clickable { selectedGenre = null }
                        .padding(horizontal = 11.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = t(Str.allGenres),
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = if (allSelected) FontWeight.Bold else FontWeight.Medium),
                        color = if (allSelected) Mint else Color.White.copy(alpha = 0.88f),
                        maxLines = 1,
                    )
                }
                genres.forEach { genre ->
                    val selected = selectedGenre == genre
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(if (selected) Mint.copy(alpha = 0.28f) else Color.Black.copy(alpha = 0.36f))
                            .border(1.dp, if (selected) Mint.copy(alpha = 0.72f) else Color.White.copy(alpha = 0.14f), RoundedCornerShape(50))
                            .clickable { selectedGenre = if (selected) null else genre }
                            .padding(horizontal = 11.dp, vertical = 4.dp),
                    ) {
                        Text(
                            text = genre,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium),
                            color = if (selected) Mint else Color.White.copy(alpha = 0.88f),
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ReelCard(
    manga: OnlineManga,
    isActive: Boolean,
    onOpenManga: () -> Unit,
    onReadChapter: (OnlineChapter, List<OnlineChapter>) -> Unit,
) {
    val store = LocalApp.current.online
    val saved = store.isFavorite(manga)
    val recent = store.recentFor(manga.sourceId, manga.id)
    val srcColor = sourceColorFor(manga.sourceId)
    val headers = remember(manga.sourceId) { OnlineApi.imageHeaders(manga.sourceId) }

    // Fetch real chapters & sample preview panels only when this card becomes active.
    var meta by remember(manga.sourceId, manga.id) { mutableStateOf(ReelMeta()) }
    LaunchedEffect(isActive, manga.sourceId, manga.id) {
        if (!isActive || meta.loaded) return@LaunchedEffect
        val fetched = withContext(Dispatchers.IO) {
            val chs = runCatching {
                OnlineApi.listChapters(mangaId = manga.id, offset = 0, limit = 20, sourceId = manga.sourceId)
            }.getOrDefault(emptyList())
            val first = chs.firstOrNull { it.lang.equals("fa", ignoreCase = true) }
                ?: chs.firstOrNull { it.pages > 0 }
                ?: chs.firstOrNull()
            val urls = if (first != null) {
                runCatching {
                    OnlineApi.chapterPageUrls(chapterId = first.id, sourceId = manga.sourceId)
                }.getOrDefault(emptyList())
            } else emptyList()
            ReelMeta(chapters = chs, panelUrls = pickReelPanels(urls), loaded = true)
        }
        meta = fetched
    }

    // Build slide list: real cover first, followed by real chapter panels.
    val slides = remember(manga.coverUrl, meta.panelUrls) {
        buildList {
            manga.coverUrl?.takeIf { it.isNotBlank() }?.let { add(it) }
            meta.panelUrls.forEach { if (it.isNotBlank() && it !in this) add(it) }
        }
    }
    var slideIndex by remember(manga.sourceId, manga.id) { mutableIntStateOf(0) }
    var paused by remember(manga.sourceId, manga.id) { mutableStateOf(false) }
    var showPausePulse by remember { mutableStateOf(false) }
    var showHeartBurst by remember { mutableStateOf(false) }
    val slideProgress = remember { Animatable(0f) }

    // Clamp slideIndex safely if slides list changes.
    val safeSlide = if (slides.isNotEmpty()) slideIndex.coerceIn(0, slides.lastIndex) else 0
    val currentUrl = slides.getOrNull(safeSlide)

    // Preload next slide bitmap in cache for instant transitions.
    LaunchedEffect(isActive, safeSlide, slides) {
        if (!isActive) return@LaunchedEffect
        val nextUrl = slides.getOrNull(safeSlide + 1) ?: return@LaunchedEffect
        withContext(Dispatchers.IO) {
            runCatching { OnlineImageCache.load(nextUrl, 1080, headers) }
        }
    }

    // Auto-advance timer like Instagram Stories/Reels.
    LaunchedEffect(isActive, paused, safeSlide, slides.size) {
        if (!isActive || paused || slides.size <= 1) {
            slideProgress.snapTo(if (slides.size <= 1) 1f else slideProgress.value)
            return@LaunchedEffect
        }
        slideProgress.snapTo(0f)
        slideProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = SLIDE_DURATION_MS, easing = LinearEasing),
        )
        slideIndex = if (safeSlide + 1 < slides.size) safeSlide + 1 else 0
    }

    // Brief visual pulse on tap pause/play or double-tap favorite burst.
    LaunchedEffect(showPausePulse) {
        if (showPausePulse) {
            delay(650)
            showPausePulse = false
        }
    }
    LaunchedEffect(showHeartBurst) {
        if (showHeartBurst) {
            delay(750)
            showHeartBurst = false
        }
    }

    // Load current image bitmap from OnlineImageCache.
    var currentBitmap by remember(currentUrl) { mutableStateOf(currentUrl?.let { OnlineImageCache.peek(it) }) }
    LaunchedEffect(currentUrl) {
        val url = currentUrl ?: run {
            currentBitmap = null
            return@LaunchedEffect
        }
        currentBitmap = OnlineImageCache.peek(url)
            ?: withContext(Dispatchers.IO) {
                runCatching { OnlineImageCache.load(url, 1080, headers) }.getOrNull()
            }
    }

    // Ken Burns cinematic motion (alternates zoom/pan direction per slide for an edit feel).
    val kenBurns = remember(safeSlide, manga.id) { Animatable(0f) }
    LaunchedEffect(isActive, paused, safeSlide) {
        if (!isActive || paused) return@LaunchedEffect
        kenBurns.snapTo(0f)
        kenBurns.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = SLIDE_DURATION_MS + 600, easing = FastOutSlowInEasing),
        )
    }
    val zoomIn = safeSlide % 2 == 0
    val kb = kenBurns.value
    val scale = if (zoomIn) 1.03f + 0.11f * kb else 1.14f - 0.10f * kb
    val panX = if (safeSlide % 3 == 0) (kb - 0.5f) * 24f else (0.5f - kb) * 20f
    val panY = if (zoomIn) -kb * 26f else (kb - 1f) * 22f

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF05050B))
            .pointerInput(manga.sourceId, manga.id, slides.size) {
                detectTapGestures(
                    onDoubleTap = {
                        store.toggleFavorite(manga)
                        showHeartBurst = true
                    },
                    onTap = { pos ->
                        val w = size.width.toFloat().coerceAtLeast(1f)
                        when {
                            slides.size > 1 && pos.x < w * 0.22f -> {
                                slideIndex = if (safeSlide > 0) safeSlide - 1 else slides.lastIndex
                            }
                            slides.size > 1 && pos.x > w * 0.78f -> {
                                slideIndex = if (safeSlide + 1 < slides.size) safeSlide + 1 else 0
                            }
                            else -> {
                                paused = !paused
                                showPausePulse = true
                            }
                        }
                    },
                )
            },
    ) {
        // Full-bleed artwork with Crossfade + Ken Burns pan/zoom
        Crossfade(
            targetState = currentBitmap,
            animationSpec = tween(420),
            label = "reelArtwork",
            modifier = Modifier.fillMaxSize(),
        ) { bmp ->
            if (bmp != null && !bmp.isRecycled) {
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = manga.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                            translationX = panX
                            translationY = panY
                        },
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color(0xFF141528), Color(0xFF07070F))
                            )
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator(
                        color = AccentSoft.copy(alpha = 0.7f),
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(30.dp),
                    )
                }
            }
        }

        // Cinematic bottom vignette scrim for razor-sharp text contrast
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colorStops = arrayOf(
                            0.00f to Color(0x6604040A),
                            0.22f to Color.Transparent,
                            0.52f to Color(0x2804040A),
                            0.74f to Color(0xBF05050C),
                            1.00f to Color(0xFA040409),
                        )
                    )
                )
        )

        // Top Story/Reel segmented progress bars (sits just below the floating source bar)
        if (slides.size > 1) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(top = 138.dp, start = 14.dp, end = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                slides.indices.forEach { i ->
                    val fill = when {
                        i < safeSlide -> 1f
                        i == safeSlide -> slideProgress.value
                        else -> 0f
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(2.5.dp)
                            .clip(RoundedCornerShape(50))
                            .background(Color.White.copy(alpha = 0.25f)),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(fill.coerceIn(0f, 1f))
                                .height(2.5.dp)
                                .clip(RoundedCornerShape(50))
                                .background(Color.White),
                        )
                    }
                }
            }
        }

        // Center pause/play feedback pulse
        AnimatedVisibility(
            visible = showPausePulse,
            enter = fadeIn(tween(120)) + scaleIn(initialScale = 0.7f),
            exit = fadeOut(tween(260)) + scaleOut(targetScale = 1.15f),
            modifier = Modifier.align(Alignment.Center),
        ) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.56f))
                    .border(1.dp, Color.White.copy(alpha = 0.28f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (paused) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = if (paused) t(Str.reelsPaused) else null,
                    tint = Color.White,
                    modifier = Modifier.size(34.dp),
                )
            }
        }

        // Center double-tap favorite burst
        AnimatedVisibility(
            visible = showHeartBurst,
            enter = fadeIn(tween(100)) + scaleIn(initialScale = 0.4f, animationSpec = spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMedium)),
            exit = fadeOut(tween(300)) + scaleOut(targetScale = 1.35f),
            modifier = Modifier.align(Alignment.Center),
        ) {
            Icon(
                imageVector = Icons.Rounded.Favorite,
                contentDescription = null,
                tint = AccentSoft,
                modifier = Modifier.size(92.dp),
            )
        }

        // Floating vertical action rail (end side)
        Column(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(end = 12.dp, bottom = 104.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            val favScale by animateFloatAsState(
                targetValue = if (saved) 1.18f else 1f,
                animationSpec = spring(dampingRatio = 0.48f, stiffness = Spring.StiffnessMedium),
                label = "favPop",
            )
            ReelRailAction(
                icon = if (saved) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                label = t(Str.onlineSaved),
                tint = if (saved) AccentSoft else Color.White,
                active = saved,
                iconScale = favScale,
                testTag = "reels_save_button",
                onClick = { store.toggleFavorite(manga) },
            )
            if (slides.size > 1) {
                ReelRailAction(
                    icon = Icons.Rounded.Layers,
                    label = "${safeSlide + 1}/${slides.size}",
                    tint = Color.White,
                    onClick = {
                        slideIndex = if (safeSlide + 1 < slides.size) safeSlide + 1 else 0
                    },
                )
            }
            ReelRailAction(
                icon = if (paused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                label = if (paused) "Play" else "Pause",
                tint = Color.White,
                active = paused,
                onClick = { paused = !paused },
            )
            val firstChapter = meta.chapters.firstOrNull { it.lang.equals("fa", ignoreCase = true) }
                ?: meta.chapters.firstOrNull()
            val quickTarget = remember(recent, meta.chapters, firstChapter) {
                recent?.let { r -> meta.chapters.firstOrNull { it.id == r.chapterId } ?: r.toChapter() }
                    ?: firstChapter
            }
            if (quickTarget != null) {
                ReelRailAction(
                    icon = Icons.Rounded.AutoStories,
                    label = t(if (recent != null) Str.reelsResume else Str.reelsReadCh1),
                    tint = Mint,
                    active = true,
                    testTag = "reels_quick_read_button",
                    onClick = { onReadChapter(quickTarget, meta.chapters) },
                )
            }
        }

        // Bottom info + primary direct "Open & Read Manga" CTA button
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomStart)
                .navigationBarsPadding()
                .padding(start = 16.dp, end = 78.dp, bottom = 18.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            // Badges row: Source + Rating + Year + Status
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(srcColor.copy(alpha = 0.22f))
                        .border(1.dp, srcColor.copy(alpha = 0.55f), RoundedCornerShape(50))
                        .padding(horizontal = 9.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Box(Modifier.size(6.dp).clip(CircleShape).background(srcColor))
                    Text(
                        text = manga.sourceName,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = Color.White,
                        maxLines = 1,
                    )
                }
                manga.rating?.let { r ->
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(Color.Black.copy(alpha = 0.52f))
                            .border(1.dp, Amber.copy(alpha = 0.45f), RoundedCornerShape(50))
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Icon(Icons.Rounded.Star, null, tint = Amber, modifier = Modifier.size(12.dp))
                        Text(
                            text = String.format(Locale.US, "%.1f", r),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = Amber,
                            maxLines = 1,
                        )
                    }
                }
                manga.year?.let { y ->
                    Text(
                        text = "$y",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.85f),
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(Color.Black.copy(alpha = 0.45f))
                            .border(1.dp, Line, RoundedCornerShape(50))
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }

            // Title
            Text(
                text = manga.title,
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 22.sp,
                ),
                color = Color.White,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )

            // Concise synopsis + compact translate-to-Persian pill
            if (manga.description.isNotBlank()) {
                var translatedDesc by remember(manga.sourceId, manga.id) { mutableStateOf<String?>(null) }
                var translatingDesc by remember(manga.sourceId, manga.id) { mutableStateOf(false) }
                var showTranslated by remember(manga.sourceId, manga.id) { mutableStateOf(false) }
                val cardScope = rememberCoroutineScope()
                val shownDesc = if (showTranslated && !translatedDesc.isNullOrBlank()) translatedDesc!! else manga.description

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = shownDesc,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.84f),
                        maxLines = if (showTranslated) 5 else 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f)
                            .clickable {
                                if (!translatedDesc.isNullOrBlank()) showTranslated = !showTranslated
                            },
                    )
                    Row(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .height(30.dp)
                            .testTag("reels_translate_desc_button")
                            .clip(RoundedCornerShape(50))
                            .background(
                                if (showTranslated) Accent.copy(alpha = 0.36f)
                                else Color.Black.copy(alpha = 0.56f)
                            )
                            .border(
                                1.dp,
                                if (showTranslated) AccentSoft.copy(alpha = 0.72f) else Color.White.copy(alpha = 0.24f),
                                RoundedCornerShape(50),
                            )
                            .pressable(
                                enabled = !translatingDesc,
                                scaleDown = 0.92f,
                                onClick = {
                                    if (!translatedDesc.isNullOrBlank()) {
                                        showTranslated = !showTranslated
                                    } else {
                                        translatingDesc = true
                                        cardScope.launch {
                                            val tr = runCatching {
                                                Translator.translate(manga.description, "fa", "auto")
                                            }.getOrNull()?.takeIf { it.isNotBlank() }
                                            if (tr != null) {
                                                translatedDesc = tr
                                                showTranslated = true
                                            }
                                            translatingDesc = false
                                        }
                                    }
                                },
                            )
                            .padding(horizontal = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        if (translatingDesc) {
                            CircularProgressIndicator(
                                color = AccentSoft,
                                strokeWidth = 1.6.dp,
                                modifier = Modifier.size(11.dp),
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Translate,
                                contentDescription = t(if (showTranslated) Str.showOriginal else Str.translateDesc),
                                tint = if (showTranslated) Color.White else AccentSoft,
                                modifier = Modifier.size(13.dp),
                            )
                        }
                        Text(
                            text = when {
                                translatingDesc -> "…"
                                showTranslated -> t(Str.showOriginal)
                                else -> t(Str.showPersian)
                            },
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.SemiBold),
                            color = Color.White,
                            maxLines = 1,
                        )
                    }
                }
            }

            // Top genre tags
            if (manga.tags.isNotEmpty()) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    manga.tags.take(3).forEach { tag ->
                        Text(
                            text = tag,
                            style = MaterialTheme.typography.labelSmall,
                            color = AccentSoft.copy(alpha = 0.92f),
                            maxLines = 1,
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(Color.White.copy(alpha = 0.10f))
                                .border(1.dp, LineStrong, RoundedCornerShape(50))
                                .padding(horizontal = 9.dp, vertical = 3.dp),
                        )
                    }
                }
            }

            Spacer(Modifier.height(2.dp))

            // Primary direct CTA button + smart Resume pill when user already has progress on this manga
            val resumeChapter = remember(recent, meta.chapters) {
                recent?.let { r -> meta.chapters.firstOrNull { it.id == r.chapterId } ?: r.toChapter() }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (resumeChapter != null && recent != null) {
                    val resumeLabel = buildString {
                        append(t(Str.reelsResume))
                        append(" ")
                        append(recent.chapterLabel.take(10))
                        if (recent.pageIndex > 0) {
                            append(" · ")
                            append(t(Str.pageLabel))
                            append(recent.pageIndex + 1)
                        }
                    }
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("reels_resume_button")
                            .pressable(onClick = { onReadChapter(resumeChapter, meta.chapters) }, scaleDown = 0.96f)
                            .clip(RoundedCornerShape(18.dp))
                            .background(Color(0xE60B2920))
                            .border(1.dp, Mint.copy(alpha = 0.72f), RoundedCornerShape(18.dp))
                            .padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            tint = Mint,
                            modifier = Modifier.size(19.dp),
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = resumeLabel,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = Mint,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Row(
                    modifier = Modifier
                        .weight(if (resumeChapter != null) 0.95f else 1f)
                        .height(50.dp)
                        .testTag("reels_open_manga_button")
                        .shadow(14.dp, RoundedCornerShape(18.dp), ambientColor = Accent.copy(alpha = 0.55f), spotColor = AccentDeep.copy(alpha = 0.65f))
                        .pressable(onClick = onOpenManga, scaleDown = 0.96f)
                        .clip(RoundedCornerShape(18.dp))
                        .background(Brush.linearGradient(listOf(AccentDeep, Accent, AccentSoft)))
                        .sheenSweep(alpha = 0.22f, durationMs = 2800, delayMs = 1000)
                        .border(1.dp, Color.White.copy(alpha = 0.30f), RoundedCornerShape(18.dp))
                        .padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoStories,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(19.dp),
                    )
                    Spacer(Modifier.width(7.dp))
                    Text(
                        text = t(Str.reelsOpenManga),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun ReelRailAction(
    icon: ImageVector,
    label: String,
    tint: Color,
    active: Boolean = false,
    iconScale: Float = 1f,
    testTag: String? = null,
    onClick: () -> Unit,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Box(
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .size(48.dp)
                .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
                .clip(CircleShape)
                .pressable(onClick = onClick, scaleDown = 0.88f),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(
                        if (active) Color(0xCC18182A) else Color.Black.copy(alpha = 0.48f)
                    )
                    .border(
                        1.dp,
                        if (active) tint.copy(alpha = 0.65f) else Color.White.copy(alpha = 0.22f),
                        CircleShape,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = tint,
                    modifier = Modifier
                        .size(21.dp)
                        .graphicsLayer {
                            scaleX = iconScale
                            scaleY = iconScale
                        },
                )
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Medium),
            color = Color.White.copy(alpha = 0.90f),
            maxLines = 1,
        )
    }
}
