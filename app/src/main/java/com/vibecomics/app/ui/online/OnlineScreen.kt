package com.vibecomics.app.ui.online

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vibecomics.app.LocalApp
import com.vibecomics.app.core.FitMode
import com.vibecomics.app.core.Lang
import com.vibecomics.app.core.LocalLang
import com.vibecomics.app.core.Str
import com.vibecomics.app.core.t
import com.vibecomics.app.data.CropDetector
import com.vibecomics.app.data.DownloadStatus
import com.vibecomics.app.data.FavSort
import com.vibecomics.app.data.OnlineApi
import com.vibecomics.app.data.OnlineChapter
import com.vibecomics.app.data.OnlineImageCache
import com.vibecomics.app.data.OnlineManga
import com.vibecomics.app.data.OnlineRecent
import com.vibecomics.app.data.ReadingStatus
import com.vibecomics.app.data.Translator
import com.vibecomics.app.data.TranslationPipeline
import com.vibecomics.app.data.filterAndSortFavorites
import com.vibecomics.app.data.sliceTallBitmap
import com.vibecomics.app.ui.reader.ReaderRequest
import com.vibecomics.app.ui.components.GhostButton
import com.vibecomics.app.ui.components.GlassPanel
import com.vibecomics.app.ui.components.GradientButton
import com.vibecomics.app.ui.components.GradientText
import com.vibecomics.app.ui.components.IconTile
import com.vibecomics.app.ui.components.ScreenHeader
import com.vibecomics.app.ui.components.SelectChip
import com.vibecomics.app.ui.components.VibeSearchField
import com.vibecomics.app.ui.components.ambientBreath
import com.vibecomics.app.ui.components.pressable
import com.vibecomics.app.ui.components.sheenSweep
import com.vibecomics.app.ui.components.shimmer
import com.vibecomics.app.ui.components.staggeredReveal
import com.vibecomics.app.ui.reader.TranslationOverlay
import com.vibecomics.app.ui.theme.Accent
import com.vibecomics.app.ui.theme.AccentDeep
import com.vibecomics.app.ui.theme.AccentSoft
import com.vibecomics.app.ui.theme.Amber
import com.vibecomics.app.ui.theme.Ice
import com.vibecomics.app.ui.theme.Lavender
import com.vibecomics.app.ui.theme.Mint
import com.vibecomics.app.ui.theme.ThemeGlow
import com.vibecomics.app.ui.theme.Ink
import com.vibecomics.app.ui.theme.Line
import com.vibecomics.app.ui.theme.LineStrong
import com.vibecomics.app.ui.theme.Muted
import com.vibecomics.app.ui.theme.Surface1
import com.vibecomics.app.ui.theme.Surface2
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import kotlin.random.Random

/** Pure helper for batch range & unread-only chapter filtering (used by OnlineDetail & unit tests). */
internal fun filterChapterBatch(
    chapters: List<OnlineChapter>,
    fromNum: Double?,
    toNum: Double?,
    unreadOnly: Boolean,
    isRead: (OnlineChapter) -> Boolean,
): List<OnlineChapter> {
    val lo = if (fromNum != null && toNum != null) minOf(fromNum, toNum) else fromNum
    val hi = if (fromNum != null && toNum != null) maxOf(fromNum, toNum) else toNum
    return chapters.filter { ch ->
        if (unreadOnly && isRead(ch)) return@filter false
        if (lo == null && hi == null) return@filter true
        val num = OnlineApi.normalizeChapterNumber(ch.number).toDoubleOrNull() ?: return@filter false
        val afterLo = lo == null || num >= lo
        val beforeHi = hi == null || num <= hi
        afterLo && beforeHi
    }
}

/** Remote image with memory + disk cache and a soft loading placeholder. */
@Composable
fun RemoteImage(
    url: String?,
    sourceId: String = OnlineApi.SRC_MANGADEX,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    reqW: Int = 720,
) {
    val headers = remember(sourceId) { OnlineApi.imageHeaders(sourceId) }
    val bitmap by produceState<Bitmap?>(initialValue = url?.let { OnlineImageCache.peek(it, reqW) }, url, reqW, sourceId) {
        value = if (url == null) null else OnlineImageCache.load(url, reqW, headers)
    }
    Box(
        modifier = modifier.background(
            Brush.verticalGradient(listOf(Color(0xFF1A1D33), Color(0xFF090911)))
        ),
        contentAlignment = Alignment.Center,
    ) {
        val bmp = bitmap
        if (bmp != null && !bmp.isRecycled) {
            Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = null,
                contentScale = contentScale,
                modifier = Modifier.fillMaxSize(),
            )
        } else if (url != null) {
            CircularProgressIndicator(color = AccentSoft, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
        }
    }
}

private class DiscoverState(initialAdult: Boolean) {
    val input = mutableStateOf("")
    val submitted = mutableStateOf("")
    val sort = mutableStateOf("popular")
    val source = mutableStateOf(OnlineApi.SRC_ALL)
    val adult = mutableStateOf(initialAdult)
    val adultSource = mutableStateOf(OnlineApi.SRC_ADULT_ALL)
    val items = mutableStateOf<List<OnlineManga>>(emptyList())
    val loading = mutableStateOf(true)
    val failed = mutableStateOf(false)
    val offset = mutableIntStateOf(0)
    val reload = mutableIntStateOf(0)
    val searchInSynopsis = mutableStateOf(false)
    val savedOnly = mutableStateOf(false)
    val genreFilter = mutableStateOf<String?>(null)
    val statusFilter = mutableStateOf<String?>(null)
    val minRating = mutableStateOf<Float?>(null)
    val yearFilter = mutableStateOf<Int?>(null)
    val shelfFilter = mutableStateOf<ReadingStatus?>(null)
    val favSort = mutableStateOf(FavSort.DEFAULT)
    val lastFetchKey = mutableStateOf<String?>(null)
    val gridState = LazyGridState()
}

@Composable
fun OnlineScreen(
    onOpenReader: (ReaderRequest) -> Unit = {},
    onImmersiveChanged: (Boolean) -> Unit = {},
) {
    val app = LocalApp.current
    val store = app.online
    val discoverState = remember { DiscoverState(app.prefs.adultMode) }
    var manga by remember { mutableStateOf<OnlineManga?>(null) }
    var chapter by remember { mutableStateOf<OnlineChapter?>(null) }
    var chapters by remember { mutableStateOf<List<OnlineChapter>>(emptyList()) }
    var showReels by remember { mutableStateOf(false) }
    var returnToReels by remember { mutableStateOf(false) }
    var reelsSeed by remember { mutableStateOf<List<OnlineManga>>(emptyList()) }
    var reelsSource by remember { mutableStateOf(OnlineApi.SRC_ALL) }
    var reelsIndex by remember { mutableIntStateOf(0) }

    val m = manga
    val ch = chapter
    val immersive = showReels && m == null && ch == null
    androidx.compose.runtime.DisposableEffect(immersive) {
        onImmersiveChanged(immersive)
        onDispose { if (immersive) onImmersiveChanged(false) }
    }

    when {
        m != null && ch != null -> key(m.sourceId, m.id, ch.sourceId, ch.id) {
            OnlineReader(
                manga = m,
                chapter = ch,
                chapters = chapters,
                onBack = {
                    chapter = null
                    if (returnToReels) {
                        manga = null
                        showReels = true
                        returnToReels = false
                    }
                },
                onChapter = { next -> chapter = next },
                onChapters = { chapters = it },
            )
        }
        m != null -> key(m.sourceId, m.id) {
            OnlineDetail(
                initial = m,
                onBack = {
                    manga = null
                    if (returnToReels) {
                        showReels = true
                        returnToReels = false
                    }
                },
                onRead = { first, list ->
                    chapters = list
                    chapter = first
                },
                onOpenManga = { picked ->
                    store.clearUpdateBadge(picked.sourceId, picked.id)
                    store.recordViewed(picked)
                    chapters = emptyList()
                    chapter = null
                    manga = picked
                },
            )
        }
        showReels -> MangaReelsScreen(
            initialSource = reelsSource,
            seedItems = reelsSeed,
            initialIndex = reelsIndex,
            onBack = {
                showReels = false
                returnToReels = false
            },
            onOpenManga = { picked, idx ->
                reelsIndex = idx
                returnToReels = true
                showReels = false
                store.clearUpdateBadge(picked.sourceId, picked.id)
                store.recordViewed(picked)
                chapters = emptyList()
                chapter = null
                manga = picked
            },
            onReadChapter = { picked, firstCh, allChs, idx ->
                reelsIndex = idx
                returnToReels = true
                showReels = false
                store.clearUpdateBadge(picked.sourceId, picked.id)
                store.recordViewed(picked)
                val existing = store.recentFor(picked.sourceId, picked.id)
                val initPage = if (existing?.chapterId == firstCh.id) existing.pageIndex else 0
                store.saveProgress(picked, firstCh, initPage)
                chapters = allChs
                manga = picked
                chapter = firstCh
            },
        )
        else -> OnlineHome(
            discoverState = discoverState,
            onOpen = {
                returnToReels = false
                store.clearUpdateBadge(it.sourceId, it.id)
                store.recordViewed(it)
                chapters = emptyList()
                chapter = null
                manga = it
            },
            onContinue = { mangaItem, chItem ->
                returnToReels = false
                store.clearUpdateBadge(mangaItem.sourceId, mangaItem.id)
                chapters = emptyList()
                manga = mangaItem
                chapter = chItem
                val existing = store.recentFor(mangaItem.sourceId, mangaItem.id)
                val initPage = if (existing?.chapterId == chItem.id) existing.pageIndex else 0
                store.saveProgress(mangaItem, chItem, initPage)
            },
            onOpenReels = { seed, src ->
                reelsSeed = seed
                reelsSource = src
                reelsIndex = 0
                returnToReels = false
                showReels = true
            },
            onOpenReader = onOpenReader,
        )
    }
}

// ---------------- Home / search / discovery ----------------

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OnlineHome(
    discoverState: DiscoverState,
    onOpen: (OnlineManga) -> Unit,
    onContinue: (OnlineManga, OnlineChapter) -> Unit,
    onOpenReels: (List<OnlineManga>, String) -> Unit = { _, _ -> },
    onOpenReader: (ReaderRequest) -> Unit = {},
) {
    val app = LocalApp.current
    val store = app.online
    val prefs = app.prefs
    var input by discoverState.input
    var submitted by discoverState.submitted
    var sort by discoverState.sort
    var source by discoverState.source
    // 18+ section: gated by an age check on the first visit, then remembered.
    var adult by discoverState.adult
    var adultSource by discoverState.adultSource
    var askAge by remember { mutableStateOf(false) }
    var items by discoverState.items
    var loading by discoverState.loading
    var loadingMore by remember { mutableStateOf(false) }
    var failed by discoverState.failed
    var offset by discoverState.offset
    var reload by discoverState.reload
    var randomBusy by remember { mutableStateOf(false) }
    // v2.1 discovery extras
    var searchInSynopsis by discoverState.searchInSynopsis
    var savedOnly by discoverState.savedOnly
    var genreFilter by discoverState.genreFilter
    var statusFilter by discoverState.statusFilter
    var minRating by discoverState.minRating
    var yearFilter by discoverState.yearFilter
    var shelfFilter by discoverState.shelfFilter
    var favSort by discoverState.favSort
    var showFilters by remember { mutableStateOf(false) }
    var showHistory by remember { mutableStateOf(false) }
    var showSources by remember { mutableStateOf(false) }
    var checkingUpdates by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val updatesFoundLabel = t(Str.updatesFound)
    val upToDateLabel = t(Str.upToDate)
    val scope = rememberCoroutineScope()
    val recents = store.recents
    val favorites = store.favorites

    fun checkFavoritesUpdates() {
        if (checkingUpdates || favorites.isEmpty()) return
        checkingUpdates = true
        val targets = favorites.take(30)
        scope.launch {
            val semaphore = Semaphore(4)
            val counts = withContext(Dispatchers.IO) {
                coroutineScope {
                    targets.map { fav ->
                        async {
                            semaphore.withPermit {
                                val count = runCatching {
                                    OnlineApi.listChapters(fav.id, sourceId = fav.sourceId).size
                                }.getOrNull()
                                fav to count
                            }
                        }
                    }.awaitAll()
                }
            }
            var totalNew = 0
            counts.forEach { (fav, count) ->
                if (count != null && count > 0) {
                    val delta = store.recordChapterCount(fav.sourceId, fav.id, count)
                    if (delta > 0) totalNew += delta
                }
            }
            checkingUpdates = false
            val msg = if (totalNew > 0) "+$totalNew $updatesFoundLabel" else upToDateLabel
            android.widget.Toast.makeText(context, msg, android.widget.Toast.LENGTH_SHORT).show()
        }
    }
    val adultAllLabel = t(Str.adultAllSources)
    val allSourcesLabel = t(Str.allSources)
    val fetchKey = "$submitted|$sort|$source|$reload|$adult|$adultSource|$searchInSynopsis"

    LaunchedEffect(fetchKey) {
        // Preserve loaded results and exact scroll position when returning from Detail / Reader / Reels.
        if (discoverState.lastFetchKey.value == fetchKey && (items.isNotEmpty() || failed)) {
            loading = false
            return@LaunchedEffect
        }
        val queryChanged = discoverState.lastFetchKey.value != null && discoverState.lastFetchKey.value != fetchKey
        loading = true
        failed = false
        items = emptyList()
        offset = 0
        if (queryChanged) {
            runCatching { discoverState.gridState.scrollToItem(0) }
        }
        val mode = when {
            submitted.isNotBlank() && !searchInSynopsis -> "search"
            submitted.isBlank() && sort == "latest" -> "latest"
            else -> "popular"
        }
        val query = if (searchInSynopsis) "" else submitted
        val target = if (adult) adultSource else source
        val result = runCatching { OnlineApi.listManga(query, mode, 0, 24, target, adult) }
        if (result.isSuccess) {
            items = result.getOrDefault(emptyList())
            offset = items.size
            if (submitted.isNotBlank() && !searchInSynopsis) store.addSearch(submitted)
        } else {
            failed = true
        }
        discoverState.lastFetchKey.value = fetchKey
        loading = false
    }

    val favGenres = remember(favorites) {
        favorites.flatMap { it.tags }.filter { it.isNotBlank() }
            .groupingBy { it.lowercase() }.eachCount().entries
            .sortedByDescending { it.value }.map { it.key }.take(6)
    }
    val allGenres = remember(items, favorites) {
        (items.flatMap { it.tags } + favorites.flatMap { it.tags })
            .filter { it.isNotBlank() }
            .distinctBy { it.lowercase() }
            .sorted()
            .take(36)
    }
    val allYears = remember(items) {
        items.mapNotNull { it.year }.distinct().sortedDescending()
    }
    val activeFilterCount = listOfNotNull(genreFilter, statusFilter, minRating, yearFilter).size +
        if (searchInSynopsis) 1 else 0
    val displayed = remember(
        items, favorites, savedOnly, sort, submitted, searchInSynopsis,
        genreFilter, statusFilter, minRating, yearFilter, favGenres,
        shelfFilter, favSort, store.readingStatuses, store.newUpdates, store.readChapters, store.chapterCounts, recents,
    ) {
        var list = if (savedOnly) {
            filterAndSortFavorites(
                favorites = favorites,
                statusFilter = shelfFilter,
                favSort = favSort,
                statusOf = { store.statusFor(it.sourceId, it.id) },
                updatesOf = { store.updateCountFor(it.sourceId, it.id) },
                unreadOf = { store.knownUnreadCount(it.sourceId, it.id) },
                lastReadOf = { m -> recents.firstOrNull { it.sourceId == m.sourceId && it.mangaId == m.id }?.updatedAt ?: 0L },
            )
        } else items
        if (searchInSynopsis && submitted.isNotBlank()) {
            val q = submitted.trim().lowercase()
            list = list.filter {
                it.title.lowercase().contains(q) ||
                    it.description.lowercase().contains(q) ||
                    it.tags.any { tag -> tag.lowercase().contains(q) }
            }
        }
        if (sort == "ongoing") list = list.filter { it.status.lowercase() == "ongoing" }
        if (sort == "completed") list = list.filter { it.status.lowercase() == "completed" }
        genreFilter?.let { g -> list = list.filter { m -> m.tags.any { it.equals(g, ignoreCase = true) } } }
        statusFilter?.let { s -> list = list.filter { it.status.equals(s, ignoreCase = true) } }
        minRating?.let { r -> list = list.filter { (it.rating ?: 0f) >= r } }
        yearFilter?.let { y -> list = list.filter { it.year == y } }
        when (sort) {
            "toprated" -> list.sortedByDescending { it.rating ?: 0f }
            "recommended" -> if (favGenres.isNotEmpty()) list.sortedByDescending { m -> m.tags.count { t -> favGenres.contains(t.lowercase()) } } else list
            else -> list
        }
    }
    val smartRecs = remember(items, favGenres) {
        if (favGenres.isEmpty()) emptyList()
        else items.filter { m -> m.tags.any { t -> favGenres.contains(t.lowercase()) } }.take(12)
    }

    fun loadMore() {
        if (loadingMore || loading) return
        loadingMore = true
        scope.launch {
            val mode = when {
                submitted.isNotBlank() && !searchInSynopsis -> "search"
                submitted.isBlank() && sort == "latest" -> "latest"
                else -> "popular"
            }
            val query = if (searchInSynopsis) "" else submitted
            val target = if (adult) adultSource else source
            val result = runCatching { OnlineApi.listManga(query, mode, offset, 24, target, adult) }
            result.getOrNull()?.let { more ->
                val known = items.map { "${it.sourceId}:${it.id}" }.toSet()
                val fresh = more.filter { "${it.sourceId}:${it.id}" !in known }
                items = items + fresh
                offset += 24
            }
            loadingMore = false
        }
    }

    fun surprise() {
        if (randomBusy) return
        randomBusy = true
        scope.launch {
            val pick = runCatching {
                val sourceId = if (adult) OnlineApi.adultSourceIds.random() else OnlineApi.sourceIds.random()
                val page = if (adult) 0 else Random.nextInt(0, 3) * 24
                val list = OnlineApi.listManga("", "popular", page, 24, sourceId, adult)
                list.randomOrNull()
            }.getOrNull()
            randomBusy = false
            if (pick != null) onOpen(pick)
        }
    }

    val currentSourceLabel = if (adult) {
        if (adultSource == OnlineApi.SRC_ADULT_ALL) adultAllLabel else OnlineApi.sourceName(adultSource)
    } else {
        if (source == OnlineApi.SRC_ALL) allSourcesLabel else OnlineApi.sourceName(source)
    }
    val currentSourceColor = when (if (adult) adultSource else source) {
        OnlineApi.SRC_MANGADEX, OnlineApi.SRC_MANGADEX_18 -> AccentSoft
        OnlineApi.SRC_MANGADEX_FA -> Mint
        OnlineApi.SRC_MANGADEX_MANHWA -> Lavender
        OnlineApi.SRC_COMICK -> Amber
        OnlineApi.SRC_ASURA -> Ice
        OnlineApi.SRC_NHENTAI -> Color(0xFFFF7E92)
        else -> AccentSoft
    }
    val showSpotlight = submitted.isBlank() && !savedOnly && !loading && !failed && displayed.size >= 4
    val spotlight = if (showSpotlight) displayed.first() else null
    val gridList = if (spotlight != null) displayed.drop(1) else displayed
    val catalogTitle = when {
        submitted.isNotBlank() -> t(Str.onlineResults)
        savedOnly -> t(Str.savedOnly)
        sort == "latest" -> t(Str.onlineLatest)
        sort == "toprated" -> t(Str.topRated)
        sort == "ongoing" -> t(Str.ongoing)
        sort == "completed" -> t(Str.completedTitle)
        sort == "recommended" -> t(Str.recommended)
        else -> t(Str.onlinePopular)
    }

    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 114.dp),
        state = discoverState.gridState,
        modifier = Modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 118.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // 1. Editorial header with History icon + 18+ toggle
        item(span = { GridItemSpan(maxLineSpan) }) {
            ScreenHeader(
                eyebrow = t(Str.appName),
                title = t(Str.explore),
                subtitle = t(Str.onlineSourcesHint),
                modifier = Modifier.padding(vertical = 2.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(48.dp)
                            .testTag("discover_history_button")
                            .clip(CircleShape)
                            .pressable(onClick = { showHistory = true }, scaleDown = 0.90f),
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color.White.copy(alpha = 0.06f))
                                .border(1.dp, LineStrong, RoundedCornerShape(14.dp)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.History,
                                contentDescription = t(Str.historyTitle),
                                tint = Ink.copy(alpha = 0.88f),
                                modifier = Modifier.size(19.dp),
                            )
                        }
                    }
                    AdultChip(
                        active = adult,
                        onClick = {
                            when {
                                adult -> {
                                    prefs.setAdultMode(false)
                                    adult = false
                                }
                                prefs.adultConfirmed -> {
                                    prefs.setAdultMode(true)
                                    adult = true
                                }
                                else -> askAge = true
                            }
                        },
                    )
                }
            }
        }

        // 2. Clean standalone search bar + filter & search action buttons
        item(span = { GridItemSpan(maxLineSpan) }) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    VibeSearchField(
                        value = input,
                        onValueChange = { input = it },
                        placeholder = t(Str.searchOnline),
                        onIme = {
                            val q = input.trim()
                            submitted = q
                            if (q.length >= 2) store.addSearch(q)
                        },
                        modifier = Modifier.weight(1f),
                    )
                    // Filter trigger button with live dot indicator
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(48.dp)
                            .testTag("discover_filter_button")
                            .clip(RoundedCornerShape(16.dp))
                            .background(
                                if (activeFilterCount > 0) Accent.copy(alpha = 0.22f)
                                else Color.White.copy(alpha = 0.06f)
                            )
                            .border(
                                1.dp,
                                if (activeFilterCount > 0) AccentSoft.copy(alpha = 0.65f) else LineStrong,
                                RoundedCornerShape(16.dp),
                            )
                            .pressable(onClick = { showFilters = true }, scaleDown = 0.92f),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FilterList,
                            contentDescription = t(Str.filters),
                            tint = if (activeFilterCount > 0) AccentSoft else Ink.copy(alpha = 0.88f),
                            modifier = Modifier.size(20.dp),
                        )
                        if (activeFilterCount > 0) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(top = 6.dp, end = 6.dp)
                                    .size(16.dp)
                                    .clip(CircleShape)
                                    .background(AccentSoft),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = activeFilterCount.toString(),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                    ),
                                    color = Color(0xFF0A0A14),
                                )
                            }
                        }
                    }
                    // Primary Search trigger
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(48.dp)
                            .testTag("discover_search_button")
                            .clip(RoundedCornerShape(16.dp))
                            .background(Brush.linearGradient(listOf(AccentDeep, Accent, AccentSoft)))
                            .border(1.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(16.dp))
                            .pressable(onClick = {
                                val q = input.trim()
                                submitted = q
                                if (q.length >= 2) store.addSearch(q)
                            }, scaleDown = 0.92f),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Explore,
                            contentDescription = t(Str.searchOnline),
                            tint = Color.White,
                            modifier = Modifier.size(21.dp),
                        )
                    }
                }

                // Quiet recent searches strip (only when idle)
                if (submitted.isBlank() && store.searchHistory.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        store.searchHistory.take(6).forEach { q ->
                            Box(
                                modifier = Modifier.heightIn(min = 48.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Row(
                                    modifier = Modifier
                                        .heightIn(min = 34.dp)
                                        .clip(RoundedCornerShape(50))
                                        .background(Color.White.copy(alpha = 0.04f))
                                        .border(1.dp, Line, RoundedCornerShape(50))
                                        .clickable {
                                            input = q
                                            submitted = q
                                        }
                                        .padding(start = 12.dp, end = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = q,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Ink.copy(alpha = 0.82f),
                                        maxLines = 1,
                                    )
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .clickable { store.removeSearch(q) },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = t(Str.delete),
                                            tint = Muted,
                                            modifier = Modifier.size(14.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 3. Airy editorial sort tabs (minimal underline style) + calm 1-line utility bar
        item(span = { GridItemSpan(maxLineSpan) }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val tabs = listOf(
                        "popular" to Str.onlinePopular,
                        "latest" to Str.onlineLatest,
                        "toprated" to Str.topRated,
                        "ongoing" to Str.ongoing,
                        "completed" to Str.completedTitle,
                        "recommended" to Str.recommended,
                    )
                    tabs.forEach { (key, label) ->
                        DiscoverSortTab(
                            text = t(label),
                            selected = submitted.isBlank() && !savedOnly && sort == key,
                            onClick = {
                                submitted = ""
                                input = ""
                                sort = key
                                savedOnly = false
                            },
                        )
                    }
                    if (submitted.isNotBlank()) {
                        DiscoverSortTab(
                            text = t(Str.onlineResults),
                            selected = true,
                            onClick = {},
                        )
                    }
                }

                // Hairline divider separating tabs from quiet utility controls
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(Line.copy(alpha = 0.55f))
                )

                // Single serene utility row: Source picker dropdown + Saved toggle + Reels + Surprise me
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    // Source picker pill
                    Row(
                        modifier = Modifier
                            .height(40.dp)
                            .testTag("discover_source_picker")
                            .clip(RoundedCornerShape(50))
                            .background(Color.White.copy(alpha = 0.055f))
                            .border(1.dp, if (adult) Color(0x55FF6B85) else LineStrong, RoundedCornerShape(50))
                            .pressable(onClick = { showSources = true }, scaleDown = 0.95f)
                            .padding(horizontal = 13.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                    ) {
                        Box(
                            Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(if (adult) Color(0xFFFF6B85) else currentSourceColor)
                        )
                        Text(
                            text = currentSourceLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = Ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowDown,
                            contentDescription = null,
                            tint = Muted,
                            modifier = Modifier.size(16.dp),
                        )
                    }

                    // Saved toggle icon-pill
                    Row(
                        modifier = Modifier
                            .height(40.dp)
                            .testTag("discover_saved_toggle")
                            .clip(RoundedCornerShape(50))
                            .background(
                                if (savedOnly) Accent.copy(alpha = 0.22f)
                                else Color.White.copy(alpha = 0.045f)
                            )
                            .border(
                                1.dp,
                                if (savedOnly) AccentSoft.copy(alpha = 0.55f) else Line,
                                RoundedCornerShape(50),
                            )
                            .pressable(onClick = { savedOnly = !savedOnly }, scaleDown = 0.94f)
                            .padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Icon(
                            imageVector = if (savedOnly) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                            contentDescription = t(Str.savedOnly),
                            tint = if (savedOnly) AccentSoft else Ink.copy(alpha = 0.80f),
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = t(Str.onlineSaved),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                            color = if (savedOnly) AccentSoft else Ink.copy(alpha = 0.82f),
                            maxLines = 1,
                        )
                    }

                    // Reels / full-screen panel discovery pill
                    Row(
                        modifier = Modifier
                            .height(40.dp)
                            .testTag("discover_reels_button")
                            .clip(RoundedCornerShape(50))
                            .background(Brush.linearGradient(listOf(AccentDeep, Accent, AccentSoft)))
                            .sheenSweep(alpha = 0.22f, durationMs = 3000, delayMs = 1500)
                            .border(1.dp, Color.White.copy(alpha = 0.28f), RoundedCornerShape(50))
                            .pressable(
                                onClick = {
                                    val safeSeed = if (!adult && submitted.isBlank() && !savedOnly) displayed else emptyList()
                                    val safeSrc = if (adult) OnlineApi.SRC_ALL else source
                                    onOpenReels(safeSeed, safeSrc)
                                },
                                scaleDown = 0.93f,
                            )
                            .padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = t(Str.reelsTitle),
                            tint = Color.White,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = t(Str.reelsTitle),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color.White,
                            maxLines = 1,
                        )
                    }

                    // Surprise me subtle circle button
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(40.dp)
                            .testTag("discover_surprise_button")
                            .clip(CircleShape)
                            .background(Brush.linearGradient(listOf(Accent.copy(alpha = 0.22f), AccentDeep.copy(alpha = 0.12f))))
                            .border(1.dp, AccentSoft.copy(alpha = 0.35f), CircleShape)
                            .pressable(onClick = { surprise() }, scaleDown = 0.90f),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (randomBusy) {
                            CircularProgressIndicator(
                                color = AccentSoft,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(16.dp),
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Shuffle,
                                contentDescription = t(Str.surpriseMe),
                                tint = AccentSoft,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }

                // Active filter summary tags (only rendered when at least one filter is active)
                if (activeFilterCount > 0) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        genreFilter?.let { g ->
                            RemovableFilterPill(g) { genreFilter = null }
                        }
                        statusFilter?.let { s ->
                            RemovableFilterPill(s.replaceFirstChar { it.uppercase() }) { statusFilter = null }
                        }
                        minRating?.let { r ->
                            RemovableFilterPill("★ ${r.toInt()}+") { minRating = null }
                        }
                        yearFilter?.let { y ->
                            RemovableFilterPill("$y") { yearFilter = null }
                        }
                        if (searchInSynopsis) {
                            RemovableFilterPill(t(Str.searchInSynopsis)) { searchInSynopsis = false }
                        }
                    }
                }
            }
        }

        if (adult) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(Brush.linearGradient(listOf(Color(0x2EFF4D6D), Color(0x0CFF4D6D))))
                        .border(1.dp, Color(0x50FF4D6D), RoundedCornerShape(20.dp))
                        .padding(horizontal = 14.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "18+",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color(0xFFFF8FA3),
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(Color(0x33FF4D6D))
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text = t(Str.adultModeHint),
                        style = MaterialTheme.typography.bodySmall,
                        color = Ink.copy(alpha = 0.90f),
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        // 4. Featured Spotlight editorial hero card
        if (spotlight != null) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                SpotlightHeroCard(
                    manga = spotlight,
                    onClick = { onOpen(spotlight) },
                    modifier = Modifier
                        .padding(top = 4.dp)
                        .staggeredReveal(index = 1, offsetDp = 18f),
                )
            }
        }

        // 5. Continue reading carousel with generous breathing room
        if (recents.isNotEmpty() && submitted.isBlank()) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Column(
                    modifier = Modifier.padding(top = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    SectionTitle(t(Str.onlineContinue))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        recents.take(10).forEach { recent ->
                            ContinueCard(recent = recent, onClick = { onContinue(recent.toManga(), recent.toChapter()) })
                        }
                    }
                }
            }
        }

        // 6. Saved carousel + favorite updates checker
        if (favorites.isNotEmpty() && submitted.isBlank() && !savedOnly) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Column(
                    modifier = Modifier.padding(top = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        SectionTitle(t(Str.onlineSaved), modifier = Modifier.weight(1f))
                        Row(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("check_updates_button")
                                .clip(RoundedCornerShape(50))
                                .background(if (store.totalNewUpdates > 0) Mint.copy(alpha = 0.18f) else Color.White.copy(alpha = 0.06f))
                                .border(1.dp, if (store.totalNewUpdates > 0) Mint.copy(alpha = 0.55f) else LineStrong, RoundedCornerShape(50))
                                .pressable(onClick = { checkFavoritesUpdates() }, enabled = !checkingUpdates, scaleDown = 0.94f)
                                .padding(horizontal = 11.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            if (checkingUpdates) {
                                CircularProgressIndicator(color = Mint, strokeWidth = 1.8.dp, modifier = Modifier.size(13.dp))
                            } else {
                                Icon(Icons.Rounded.Sync, contentDescription = t(Str.checkUpdates), tint = Mint, modifier = Modifier.size(14.dp))
                            }
                            Text(
                                text = t(if (checkingUpdates) Str.checkingUpdates else Str.checkUpdates),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = if (store.totalNewUpdates > 0) Mint else Ink,
                                maxLines = 1,
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        favorites.take(10).forEach { fav ->
                            SavedCard(
                                manga = fav,
                                updates = store.updateCountFor(fav.sourceId, fav.id),
                                onClick = { onOpen(fav) },
                                onRemove = { store.removeFavorite(fav.sourceId, fav.id) },
                            )
                        }
                    }
                }
            }
        }

        // 7. Smart recommendations carousel
        if (smartRecs.isNotEmpty() && submitted.isBlank() && !savedOnly && sort != "recommended") {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Column(
                    modifier = Modifier.padding(top = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    SectionTitle(t(Str.smartRecs))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        smartRecs.forEach { rec ->
                            SavedCard(manga = rec, onClick = { onOpen(rec) })
                        }
                    }
                }
            }
        }

        // Favorites shelf status filters & sort strip when viewing Saved library
        if (savedOnly && favorites.isNotEmpty()) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        SelectChip(
                            text = "${t(Str.all)} (${favorites.size})",
                            selected = shelfFilter == null,
                            onClick = { shelfFilter = null },
                        )
                        ReadingStatus.entries.forEach { st ->
                            val count = favorites.count { store.statusFor(it.sourceId, it.id) == st }
                            SelectChip(
                                text = "${readingStatusLabel(st)} ($count)",
                                selected = shelfFilter == st,
                                onClick = { shelfFilter = if (shelfFilter == st) null else st },
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        FavSort.entries.forEach { fs ->
                            val label = when (fs) {
                                FavSort.DEFAULT -> t(Str.sortDefault)
                                FavSort.UPDATES -> t(Str.sortUpdates)
                                FavSort.UNREAD -> t(Str.sortUnread)
                                FavSort.RECENT -> t(Str.sortRecent)
                            }
                            SelectChip(
                                text = label,
                                selected = favSort == fs,
                                onClick = { favSort = fs },
                            )
                        }
                    }
                }
            }
        }
        if (loading && !savedOnly) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Column(modifier = Modifier.padding(top = 8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        CircularProgressIndicator(color = AccentSoft, strokeWidth = 2.5.dp, modifier = Modifier.size(20.dp))
                        Text(t(Str.loading), style = MaterialTheme.typography.bodySmall, color = Muted)
                    }
                    Spacer(Modifier.height(16.dp))
                    // Breathing glass skeleton cards keep the layout calm and alive while loading.
                    repeat(2) {
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            repeat(3) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Box(
                                        Modifier
                                            .fillMaxWidth()
                                            .aspectRatio(0.70f)
                                            .shimmer(RoundedCornerShape(18.dp))
                                    )
                                    Spacer(Modifier.height(8.dp))
                                    Box(
                                        Modifier
                                            .fillMaxWidth(0.78f)
                                            .height(10.dp)
                                            .shimmer(RoundedCornerShape(50))
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(16.dp))
                    }
                }
            }
        } else if (failed && !savedOnly) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                GlassPanel(padding = PaddingValues(6.dp)) {
                    OnlineError(onRetry = { reload++ }, adult = adult)
                }
            }
        } else if (displayed.isEmpty()) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                GlassPanel(padding = PaddingValues(4.dp)) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 38.dp, horizontal = 16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        IconTile(Icons.Rounded.Explore, AccentSoft, 54.dp)
                        Spacer(Modifier.height(14.dp))
                        val emptyTitle = if (activeFilterCount > 0 || shelfFilter != null) t(Str.noMatchingFilters) else t(Str.onlineEmpty)
                        val emptyBody = if (savedOnly) t(Str.favoritesEmpty) else t(Str.onlineEmptyBody)
                        Text(emptyTitle, style = MaterialTheme.typography.titleMedium, color = Ink, textAlign = TextAlign.Center)
                        Spacer(Modifier.height(5.dp))
                        Text(emptyBody, style = MaterialTheme.typography.bodySmall, color = Muted, textAlign = TextAlign.Center)
                    }
                }
            }
        } else {
            // Clear section header separating carousels from main catalog grid
            item(span = { GridItemSpan(maxLineSpan) }) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SectionTitle(catalogTitle, modifier = Modifier.weight(1f))
                    if (savedOnly && favorites.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .padding(end = 6.dp)
                                .testTag("check_updates_saved_button")
                                .clip(RoundedCornerShape(50))
                                .background(Mint.copy(alpha = 0.14f))
                                .border(1.dp, Mint.copy(alpha = 0.42f), RoundedCornerShape(50))
                                .pressable(onClick = { checkFavoritesUpdates() }, enabled = !checkingUpdates, scaleDown = 0.94f)
                                .padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            if (checkingUpdates) {
                                CircularProgressIndicator(color = Mint, strokeWidth = 1.6.dp, modifier = Modifier.size(12.dp))
                            } else {
                                Icon(Icons.Rounded.Sync, contentDescription = t(Str.checkUpdates), tint = Mint, modifier = Modifier.size(13.dp))
                            }
                            Text(
                                text = t(if (checkingUpdates) Str.checkingUpdates else Str.checkUpdates),
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.SemiBold),
                                color = Mint,
                                maxLines = 1,
                            )
                        }
                    }
                    Text(
                        text = "${displayed.size}",
                        style = MaterialTheme.typography.labelSmall,
                        color = Muted,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(Color.White.copy(alpha = 0.05f))
                            .border(1.dp, Line, RoundedCornerShape(50))
                            .padding(horizontal = 9.dp, vertical = 3.dp),
                    )
                }
            }
            gridItems(gridList, key = { "${it.sourceId}:${it.id}" }) { manga ->
                Box(
                    Modifier.staggeredReveal(
                        index = (gridList.indexOf(manga)).coerceAtMost(6),
                        offsetDp = 14f,
                        stepMs = 36,
                    )
                ) {
                    OnlineCard(
                        manga = manga,
                        updates = store.updateCountFor(manga.sourceId, manga.id),
                        shelfStatus = store.statusFor(manga.sourceId, manga.id),
                        onClick = { onOpen(manga) },
                        recent = store.recents.firstOrNull { it.sourceId == manga.sourceId && it.mangaId == manga.id },
                    )
                }
            }
            if (!savedOnly) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Box(Modifier.fillMaxWidth().padding(top = 8.dp), contentAlignment = Alignment.Center) {
                        if (loadingMore) {
                            CircularProgressIndicator(color = AccentSoft, strokeWidth = 2.dp, modifier = Modifier.size(22.dp))
                        } else {
                            GhostButton(text = t(Str.onlineLoadingMore), onClick = { loadMore() }, icon = Icons.Rounded.Refresh)
                        }
                    }
                }
            }
        }
    }

    if (askAge) {
        AlertDialog(
            onDismissRequest = { askAge = false },
            containerColor = Surface1,
            title = { Text(t(Str.adultGateTitle), color = Ink) },
            text = { Text(t(Str.adultGateBody), color = Ink.copy(alpha = 0.85f)) },
            confirmButton = {
                TextButton(onClick = {
                    prefs.setAdultConfirmed(true)
                    prefs.setAdultMode(true)
                    adult = true
                    askAge = false
                }) {
                    Text(t(Str.adultYes), color = AccentSoft)
                }
            },
            dismissButton = {
                TextButton(onClick = { askAge = false }) {
                    Text(t(Str.adultNo), color = Muted)
                }
            },
        )
    }

    if (showFilters) {
        AlertDialog(
            onDismissRequest = { showFilters = false },
            containerColor = Surface1,
            title = { Text(t(Str.filters), color = Ink) },
            text = {
                Column(
                    modifier = Modifier.heightIn(max = 460.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(t(Str.filterGenre), style = MaterialTheme.typography.labelMedium, color = AccentSoft)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        SelectChip(t(Str.allGenres), genreFilter == null, { genreFilter = null })
                        allGenres.forEach { g ->
                            SelectChip(g, genreFilter.equals(g, true), { genreFilter = g })
                        }
                    }
                    Text(t(Str.filterStatus), style = MaterialTheme.typography.labelMedium, color = AccentSoft)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        SelectChip(t(Str.anyStatus), statusFilter == null, { statusFilter = null })
                        SelectChip(t(Str.statusOngoing), statusFilter == "ongoing", { statusFilter = "ongoing" })
                        SelectChip(t(Str.statusCompleted), statusFilter == "completed", { statusFilter = "completed" })
                        SelectChip(t(Str.statusHiatus), statusFilter == "hiatus", { statusFilter = "hiatus" })
                        SelectChip(t(Str.statusCancelled), statusFilter == "cancelled", { statusFilter = "cancelled" })
                    }
                    Text(t(Str.filterMinRating), style = MaterialTheme.typography.labelMedium, color = AccentSoft)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        SelectChip(t(Str.minRatingAny), minRating == null, { minRating = null })
                        listOf(7f, 8f, 9f).forEach { r ->
                            SelectChip("${r.toInt()}+", minRating == r, { minRating = r })
                        }
                    }
                    if (allYears.isNotEmpty()) {
                        Text(t(Str.filterYear), style = MaterialTheme.typography.labelMedium, color = AccentSoft)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            SelectChip(t(Str.allYears), yearFilter == null, { yearFilter = null })
                            allYears.take(14).forEach { y ->
                                SelectChip("$y", yearFilter == y, { yearFilter = y })
                            }
                        }
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color.White.copy(alpha = 0.04f))
                            .border(1.dp, Line, RoundedCornerShape(14.dp))
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = t(Str.searchInSynopsis),
                            style = MaterialTheme.typography.bodyMedium,
                            color = Ink,
                            modifier = Modifier.weight(1f),
                        )
                        Switch(
                            checked = searchInSynopsis,
                            onCheckedChange = { searchInSynopsis = it },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = Accent,
                            ),
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showFilters = false }) { Text(t(Str.applyFilters), color = AccentSoft) }
            },
            dismissButton = {
                TextButton(onClick = {
                    genreFilter = null
                    statusFilter = null
                    minRating = null
                    yearFilter = null
                    searchInSynopsis = false
                }) { Text(t(Str.clearFilters), color = Muted) }
            },
        )
    }

    if (showSources) {
        val options = if (adult) {
            listOf(OnlineApi.SRC_ADULT_ALL to adultAllLabel) + OnlineApi.adultSourceIds.map { it to OnlineApi.sourceName(it) }
        } else {
            listOf(OnlineApi.SRC_ALL to allSourcesLabel) + OnlineApi.sourceIds.map { it to OnlineApi.sourceName(it) }
        }
        val activeSrc = if (adult) adultSource else source
        AlertDialog(
            onDismissRequest = { showSources = false },
            containerColor = Surface1,
            icon = { Icon(Icons.Rounded.Public, contentDescription = null, tint = AccentSoft) },
            title = { Text(t(Str.onlineSources), color = Ink) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    options.forEach { (id, label) ->
                        val isChosen = activeSrc == id
                        val dotColor = when (id) {
                            OnlineApi.SRC_MANGADEX, OnlineApi.SRC_MANGADEX_18 -> AccentSoft
                            OnlineApi.SRC_MANGADEX_FA -> Mint
                            OnlineApi.SRC_MANGADEX_MANHWA -> Lavender
                            OnlineApi.SRC_COMICK -> Amber
                            OnlineApi.SRC_ASURA -> Ice
                            OnlineApi.SRC_NHENTAI -> Color(0xFFFF7E92)
                            else -> AccentSoft
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(
                                    if (isChosen) Accent.copy(alpha = 0.20f)
                                    else Color.White.copy(alpha = 0.04f)
                                )
                                .border(
                                    1.dp,
                                    if (isChosen) AccentSoft.copy(alpha = 0.55f) else Line,
                                    RoundedCornerShape(16.dp),
                                )
                                .clickable {
                                    if (adult) adultSource = id else source = id
                                    showSources = false
                                }
                                .padding(horizontal = 14.dp, vertical = 13.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                Modifier
                                    .size(9.dp)
                                    .clip(CircleShape)
                                    .background(dotColor)
                            )
                            Spacer(Modifier.width(12.dp))
                            Text(
                                text = label,
                                style = MaterialTheme.typography.titleSmall,
                                color = if (isChosen) Ink else Ink.copy(alpha = 0.85f),
                                modifier = Modifier.weight(1f),
                            )
                            if (isChosen) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = AccentSoft,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showSources = false }) { Text(t(Str.ok), color = AccentSoft) }
            },
        )
    }

    if (showHistory) {
        AlertDialog(
            onDismissRequest = { showHistory = false },
            containerColor = Surface1,
            title = { Text(t(Str.historyTitle), color = Ink) },
            text = {
                Column(
                    modifier = Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(t(Str.searchHistory), style = MaterialTheme.typography.labelMedium, color = AccentSoft, modifier = Modifier.weight(1f))
                        if (store.searchHistory.isNotEmpty()) {
                            TextButton(onClick = { store.clearSearchHistory() }) { Text(t(Str.clearSearchHistory), color = Muted) }
                        }
                    }
                    store.searchHistory.forEach { q ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(q, color = Ink, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                            IconButton(onClick = { store.removeSearch(q) }) {
                                Icon(Icons.Rounded.Close, contentDescription = t(Str.delete), tint = Muted)
                            }
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(t(Str.viewHistory), style = MaterialTheme.typography.labelMedium, color = AccentSoft, modifier = Modifier.weight(1f))
                        if (store.viewed.isNotEmpty()) {
                            TextButton(onClick = { store.clearViewed() }) { Text(t(Str.clearViewHistory), color = Muted) }
                        }
                    }
                    store.viewed.take(30).forEach { item ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(item.title, color = Ink, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                            IconButton(onClick = { store.removeViewed(item.sourceId, item.id) }) {
                                Icon(Icons.Rounded.Close, contentDescription = t(Str.removeFromHistory), tint = Muted)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showHistory = false }) { Text(t(Str.ok), color = AccentSoft) }
            },
        )
    }
}

@Composable
private fun DiscoverSortTab(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val labelColor by animateColorAsState(
        targetValue = if (selected) Ink else Muted,
        animationSpec = tween(200),
        label = "sortTabColor",
    )
    val indicatorAlpha by animateFloatAsState(
        targetValue = if (selected) 1f else 0f,
        animationSpec = tween(220),
        label = "sortTabIndicator",
    )
    val indicatorWidth by animateDpAsState(
        targetValue = if (selected) 24.dp else 0.dp,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMediumLow),
        label = "sortTabWidth",
    )
    Column(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(10.dp))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
            )
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.titleSmall.copy(
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            ),
            color = labelColor,
            maxLines = 1,
        )
        Spacer(Modifier.height(6.dp))
        Box(
            modifier = Modifier
                .size(width = indicatorWidth, height = 2.5.dp)
                .alpha(indicatorAlpha)
                .clip(CircleShape)
                .background(Brush.horizontalGradient(listOf(Accent, AccentSoft))),
        )
    }
}

@Composable
private fun RemovableFilterPill(text: String, onRemove: () -> Unit) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(Accent.copy(alpha = 0.16f))
            .border(1.dp, AccentSoft.copy(alpha = 0.40f), RoundedCornerShape(50))
            .clickable(onClick = onRemove)
            .padding(start = 10.dp, end = 7.dp, top = 5.dp, bottom = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
            color = AccentSoft,
            maxLines = 1,
        )
        Icon(
            imageVector = Icons.Rounded.Close,
            contentDescription = t(Str.delete),
            tint = AccentSoft,
            modifier = Modifier.size(13.dp),
        )
    }
}

@Composable
private fun SpotlightHeroCard(
    manga: OnlineManga,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(198.dp)
            .clip(RoundedCornerShape(24.dp))
            .border(
                1.dp,
                Brush.linearGradient(listOf(AccentSoft.copy(alpha = 0.42f), LineStrong, Line)),
                RoundedCornerShape(24.dp),
            )
            .pressable(onClick = onClick, scaleDown = 0.98f),
    ) {
        // Atmospheric full-bleed backdrop
        RemoteImage(
            url = manga.coverUrl,
            sourceId = manga.sourceId,
            modifier = Modifier.fillMaxSize().alpha(0.38f),
            reqW = 900,
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            Color(0xF00B0B15),
                            Color(0xD60E0E1C),
                            Color(0xA607070E),
                        )
                    )
                )
                .sheenSweep(alpha = 0.09f, durationMs = 4200, delayMs = 1800),
        )
        Box(
            modifier = Modifier
                .size(160.dp)
                .align(Alignment.TopEnd)
                .ambientBreath(minAlpha = 0.35f, maxAlpha = 0.85f, durationMs = 3000)
                .clip(CircleShape)
                .background(Brush.radialGradient(listOf(Accent.copy(alpha = 0.28f), Color.Transparent))),
        )
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(
                modifier = Modifier
                    .height(166.dp)
                    .aspectRatio(0.68f)
                    .clip(RoundedCornerShape(16.dp))
                    .border(1.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(16.dp)),
            ) {
                RemoteImage(url = manga.coverUrl, sourceId = manga.sourceId, modifier = Modifier.fillMaxSize())
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(7.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    SourceBadge(manga)
                    manga.rating?.let { rating ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(Color.Black.copy(alpha = 0.52f))
                                .border(1.dp, Amber.copy(alpha = 0.38f), RoundedCornerShape(50))
                                .padding(horizontal = 7.dp, vertical = 2.dp),
                        ) {
                            Text(
                                text = String.format(java.util.Locale.US, "★ %.1f", rating),
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.SemiBold),
                                color = Amber,
                                maxLines = 1,
                            )
                        }
                    }
                }
                Text(
                    text = manga.title,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = Ink,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (manga.description.isNotBlank()) {
                    Text(
                        text = manga.description.replace('\n', ' ').trim(),
                        style = MaterialTheme.typography.bodySmall,
                        color = Ink.copy(alpha = 0.72f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                } else if (manga.tags.isNotEmpty()) {
                    Text(
                        text = manga.tags.take(3).joinToString(" · "),
                        style = MaterialTheme.typography.labelSmall,
                        color = Ink.copy(alpha = 0.70f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.height(2.dp))
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(Brush.linearGradient(listOf(AccentDeep, Accent, AccentSoft)))
                        .sheenSweep(alpha = 0.22f, durationMs = 2800, delayMs = 1000)
                        .border(1.dp, Color.White.copy(alpha = 0.24f), RoundedCornerShape(50))
                        .padding(horizontal = 14.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = t(Str.readNow),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

/** Small red "+18" chip that opens the age check and toggles the adult section. */
@Composable
private fun AdultChip(active: Boolean, onClick: () -> Unit) {
    val tint = Color(0xFFFF6B85)
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .height(40.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(if (active) tint.copy(alpha = 0.24f) else Color.White.copy(alpha = 0.06f))
            .border(1.dp, if (active) tint.copy(alpha = 0.80f) else LineStrong, RoundedCornerShape(14.dp))
            .pressable(onClick = onClick, scaleDown = 0.94f)
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = t(Str.adultLabel),
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = if (active) tint else Ink.copy(alpha = 0.86f),
        )
    }
}

@Composable
private fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .size(width = 3.dp, height = 17.dp)
                .clip(RoundedCornerShape(50))
                .background(Brush.verticalGradient(listOf(AccentSoft, AccentDeep)))
        )
        Spacer(Modifier.width(8.dp))
        Text(text, style = MaterialTheme.typography.titleMedium, color = Ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun SourceBadge(manga: OnlineManga) {
    val color = when (manga.sourceId) {
        OnlineApi.SRC_MANGADEX, OnlineApi.SRC_MANGADEX_18 -> AccentSoft
        OnlineApi.SRC_MANGADEX_FA -> Mint
        OnlineApi.SRC_MANGADEX_MANHWA -> Lavender
        OnlineApi.SRC_COMICK -> Amber
        OnlineApi.SRC_ASURA -> Ice
        OnlineApi.SRC_NHENTAI -> Color(0xFFFF7E92)
        else -> Ink
    }
    Text(
        text = manga.sourceName,
        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.SemiBold),
        color = color,
        maxLines = 1,
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(Color.Black.copy(alpha = 0.74f))
            .border(1.dp, color.copy(alpha = 0.48f), RoundedCornerShape(50))
            .padding(horizontal = 7.dp, vertical = 3.dp),
    )
}

@Composable
private fun ContinueCard(recent: OnlineRecent, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .width(122.dp)
            .pressable(onClick = onClick, scaleDown = 0.96f),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(0.68f)
                .clip(RoundedCornerShape(18.dp))
                .border(1.dp, Accent.copy(alpha = 0.38f), RoundedCornerShape(18.dp)),
        ) {
            RemoteImage(url = recent.coverUrl, sourceId = recent.sourceId, modifier = Modifier.fillMaxSize())
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.92f))))
                    .padding(horizontal = 8.dp, vertical = 8.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.PlayArrow, null, tint = Color.White, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(3.dp))
                    Text(
                        text = recent.chapterLabel,
                        color = Color.White,
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = recent.title,
            style = MaterialTheme.typography.labelMedium,
            color = Ink,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun SavedCard(
    manga: OnlineManga,
    updates: Int = 0,
    onClick: () -> Unit,
    onRemove: (() -> Unit)? = null,
) {
    Column(
        modifier = Modifier
            .width(108.dp)
            .pressable(onClick = onClick, scaleDown = 0.96f),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(0.68f)
                .clip(RoundedCornerShape(18.dp))
                .border(1.dp, if (updates > 0) Mint.copy(alpha = 0.7f) else Line, RoundedCornerShape(18.dp)),
        ) {
            RemoteImage(url = manga.coverUrl, sourceId = manga.sourceId, modifier = Modifier.fillMaxSize())
            if (updates > 0) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(5.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color(0xE60B2920))
                        .border(1.dp, Mint.copy(alpha = 0.85f), RoundedCornerShape(50))
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                ) {
                    Text(
                        text = "+$updates ${t(Str.newBadge)}",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                        color = Mint,
                        maxLines = 1,
                    )
                }
            }
            if (onRemove != null) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .minimumInteractiveComponentSize()
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable { onRemove() },
                    contentAlignment = Alignment.TopEnd,
                ) {
                    Box(
                        modifier = Modifier
                            .padding(5.dp)
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.72f))
                            .border(1.dp, LineStrong, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = t(Str.removeFavoriteShort), tint = Ink, modifier = Modifier.size(14.dp))
                    }
                }
            }
        }
        Spacer(Modifier.height(5.dp))
        Text(
            text = manga.title,
            style = MaterialTheme.typography.labelSmall,
            color = Ink,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
internal fun OnlineError(onRetry: () -> Unit, adult: Boolean = false) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 26.dp, horizontal = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        IconTile(Icons.Rounded.CloudOff, AccentSoft, 54.dp)
        Spacer(Modifier.height(12.dp))
        Text(t(Str.onlineOffline), style = MaterialTheme.typography.titleMedium, color = Ink, textAlign = TextAlign.Center)
        Spacer(Modifier.height(4.dp))
        Text(
            text = t(Str.onlineOfflineBody),
            style = MaterialTheme.typography.bodySmall,
            color = Muted,
            textAlign = TextAlign.Center,
        )
        if (adult) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = t(Str.adultOfflineHint),
                style = MaterialTheme.typography.labelSmall,
                color = Muted,
                textAlign = TextAlign.Center,
            )
        }
        Spacer(Modifier.height(16.dp))
        GradientButton(text = t(Str.retry), onClick = onRetry, icon = Icons.Rounded.Refresh)
    }
}

@Composable
private fun readingStatusLabel(status: ReadingStatus): String = when (status) {
    ReadingStatus.READING -> t(Str.statusReading)
    ReadingStatus.PLAN -> t(Str.statusPlan)
    ReadingStatus.COMPLETED -> t(Str.statusCompletedShelf)
    ReadingStatus.DROPPED -> t(Str.statusDropped)
}

private fun readingStatusColor(status: ReadingStatus): Color = when (status) {
    ReadingStatus.READING -> Mint
    ReadingStatus.PLAN -> Ice
    ReadingStatus.COMPLETED -> AccentSoft
    ReadingStatus.DROPPED -> Color(0xFFFF8FA3)
}

@Composable
private fun OnlineCard(
    manga: OnlineManga,
    updates: Int = 0,
    shelfStatus: ReadingStatus? = null,
    onClick: () -> Unit,
    recent: OnlineRecent? = null,
) {
    Column(modifier = Modifier.pressable(onClick = onClick, scaleDown = 0.96f)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(0.70f)
                .clip(RoundedCornerShape(18.dp))
                .border(1.dp, if (updates > 0) Mint.copy(alpha = 0.7f) else LineStrong, RoundedCornerShape(18.dp)),
        ) {
            RemoteImage(url = manga.coverUrl, sourceId = manga.sourceId, modifier = Modifier.fillMaxSize())
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(44.dp)
                    .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.72f))))
            )
            Box(Modifier.align(Alignment.TopStart).padding(6.dp)) {
                SourceBadge(manga)
            }
            manga.rating?.let { rating ->
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color.Black.copy(alpha = 0.70f))
                        .border(1.dp, Amber.copy(alpha = 0.35f), RoundedCornerShape(50))
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                ) {
                    Text(
                        text = String.format(java.util.Locale.US, "★ %.1f", rating),
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                        color = Amber,
                        maxLines = 1,
                    )
                }
            }
            if (updates > 0) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(6.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color(0xE60B2920))
                        .border(1.dp, Mint.copy(alpha = 0.85f), RoundedCornerShape(50))
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                ) {
                    Text(
                        text = "+$updates ${t(Str.newBadge)}",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                        color = Mint,
                        maxLines = 1,
                    )
                }
            }
            if (recent != null) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(6.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color.Black.copy(alpha = 0.78f))
                        .border(1.dp, AccentSoft.copy(alpha = 0.55f), RoundedCornerShape(50))
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                ) {
                    Text(
                        text = recent.chapterLabel.take(18),
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                        color = AccentSoft,
                        maxLines = 1,
                    )
                }
            }
        }
        Spacer(Modifier.height(7.dp))
        Text(
            text = manga.title,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            color = Ink,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        val statusMeta = shelfStatus?.let { readingStatusLabel(it) }
        val meta = listOfNotNull(statusMeta, manga.year?.toString(), manga.status.takeIf { it.isNotBlank() }?.let { statusText(it) })
            .joinToString(" · ")
        if (meta.isNotEmpty()) {
            Spacer(Modifier.height(1.dp))
            Text(text = meta, style = MaterialTheme.typography.labelSmall, color = Muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

// ---------------- Detail ----------------

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun OnlineDetail(
    initial: OnlineManga,
    onBack: () -> Unit,
    onRead: (OnlineChapter, List<OnlineChapter>) -> Unit,
    onOpenManga: (OnlineManga) -> Unit = {},
) {
    val app = LocalApp.current
    val store = app.online
    val downloads = app.downloads
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val addedMsg = t(Str.favoriteAdded)
    val removedMsg = t(Str.favoriteRemoved)
    val queuedMsg = t(Str.downloadQueued)
    val queuedCountMsg = t(Str.queuedCount)
    val downloadExistsMsg = t(Str.downloadExists)
    val isAdultSource = initial.sourceId in OnlineApi.adultSourceIds

    var manga by remember { mutableStateOf(initial) }
    var chapters by remember { mutableStateOf<List<OnlineChapter>>(emptyList()) }
    var descTranslated by remember { mutableStateOf<String?>(null) }
    var descBusy by remember { mutableStateOf(false) }
    var showTranslatedDesc by remember { mutableStateOf(true) }
    var loading by remember { mutableStateOf(true) }
    var failed by remember { mutableStateOf(false) }
    var reload by remember { mutableIntStateOf(0) }

    // v2.2 chapter management
    var reverseOrder by remember { mutableStateOf(false) }
    var chapterQuery by remember { mutableStateOf("") }
    var showBatchDialog by remember { mutableStateOf(false) }
    var batchFrom by remember { mutableStateOf("") }
    var batchTo by remember { mutableStateOf("") }
    var batchUnreadOnly by remember { mutableStateOf(false) }

    // v2.2 cross-source mirror search
    var showMirrors by remember { mutableStateOf(false) }
    var mirrorsLoading by remember { mutableStateOf(false) }
    var mirrorResults by remember { mutableStateOf<List<OnlineManga>>(emptyList()) }
    var mirrorsSearched by remember { mutableStateOf(false) }

    // v2.2 similar series carousel
    var similar by remember { mutableStateOf<List<OnlineManga>>(emptyList()) }

    val favorites = store.favorites
    val recents = store.recents
    val isFav = favorites.any { it.sourceId == manga.sourceId && it.id == manga.id }
    val recent = recents.firstOrNull { it.sourceId == initial.sourceId && it.mangaId == initial.id }
    BackHandler {
        when {
            showMirrors -> showMirrors = false
            showBatchDialog -> showBatchDialog = false
            else -> onBack()
        }
    }

    LaunchedEffect(initial.sourceId, initial.id, reload) {
        loading = true
        failed = false
        val result = runCatching {
            val detail = OnlineApi.mangaDetail(initial)
            val list = OnlineApi.listChapters(initial.id, sourceId = initial.sourceId)
            detail to list
        }
        result.onSuccess { (detail, list) ->
            manga = detail
            chapters = list
            store.clearUpdateBadge(detail.sourceId, detail.id)
            if (list.isNotEmpty()) {
                store.recordChapterCount(detail.sourceId, detail.id, list.size)
            }
        }.onFailure { failed = true }
        loading = false
    }

    // Fetch similar series based on the manga's top genre tag
    LaunchedEffect(manga.sourceId, manga.id, manga.tags) {
        val generic = setOf("manga", "manhwa", "manhua", "webtoon", "long strip", "full color", "adaptation", "ongoing", "completed")
        val primaryTag = manga.tags.firstOrNull { it.isNotBlank() && it.lowercase() !in generic }
            ?: manga.tags.firstOrNull { it.isNotBlank() }
            ?: return@LaunchedEffect
        val recs = withContext(Dispatchers.IO) {
            runCatching {
                OnlineApi.listManga(
                    query = primaryTag,
                    sort = "search",
                    offset = 0,
                    limit = 12,
                    sourceId = manga.sourceId,
                    adult = isAdultSource,
                )
            }.getOrDefault(emptyList())
        }.filter { !(it.sourceId == manga.sourceId && it.id == manga.id) }.take(10)
        similar = recs
    }

    fun searchMirrors() {
        showMirrors = true
        if (mirrorsSearched || mirrorsLoading) return
        mirrorsLoading = true
        scope.launch {
            val pool = if (isAdultSource) {
                OnlineApi.adultSourceIds.filter { it != manga.sourceId }
            } else {
                OnlineApi.sourceIds.filter { it != manga.sourceId }
            }
            val matches = withContext(Dispatchers.IO) {
                coroutineScope {
                    pool.map { src ->
                        async {
                            runCatching {
                                OnlineApi.listManga(
                                    query = manga.title,
                                    sort = "search",
                                    offset = 0,
                                    limit = 6,
                                    sourceId = src,
                                    adult = isAdultSource,
                                )
                            }.getOrDefault(emptyList())
                        }
                    }.awaitAll().flatten()
                }
            }
            mirrorResults = matches
            mirrorsSearched = true
            mirrorsLoading = false
        }
    }

    val filteredChapters = remember(chapters, chapterQuery, reverseOrder) {
        val q = chapterQuery.trim().lowercase()
        val matched = if (q.isBlank()) chapters else chapters.filter { c ->
            c.number.lowercase().contains(q) ||
                c.title.lowercase().contains(q) ||
                c.group.lowercase().contains(q)
        }
        if (reverseOrder) matched.asReversed() else matched
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(bottom = 110.dp),
    ) {
        item {
            Box(Modifier.fillMaxWidth().height(270.dp)) {
                RemoteImage(
                    url = manga.coverUrl,
                    sourceId = manga.sourceId,
                    modifier = Modifier.fillMaxSize().alpha(0.90f),
                    contentScale = ContentScale.Crop,
                    reqW = 512,
                )
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Black.copy(alpha = 0.55f), Color(0x66030309), Color(0xFF030309)),
                            )
                        ),
                )
                Row(
                    modifier = Modifier.align(Alignment.TopStart).fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    GlassIconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = t(Str.goBack), tint = Ink)
                    }
                    Spacer(Modifier.weight(1f))
                    GlassIconButton(onClick = {
                        val added = store.toggleFavorite(manga)
                        android.widget.Toast.makeText(
                            context,
                            if (added) addedMsg else removedMsg,
                            android.widget.Toast.LENGTH_SHORT,
                        ).show()
                    }) {
                        Icon(
                            imageVector = if (isFav) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                            contentDescription = t(if (isFav) Str.removeFavorite else Str.addFavorite),
                            tint = if (isFav) AccentSoft else Ink,
                        )
                    }
                }
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.Bottom,
                ) {
                    Box(
                        modifier = Modifier
                            .width(112.dp)
                            .height(160.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .border(1.dp, LineStrong, RoundedCornerShape(20.dp)),
                    ) {
                        RemoteImage(url = manga.coverUrl, sourceId = manga.sourceId, modifier = Modifier.fillMaxSize(), reqW = 512)
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f).padding(bottom = 4.dp)) {
                        SourceBadge(manga)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = manga.title,
                            style = MaterialTheme.typography.titleLarge,
                            color = Ink,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (manga.authors.isNotEmpty()) {
                            Spacer(Modifier.height(3.dp))
                            Text(
                                text = manga.authors.joinToString(", "),
                                style = MaterialTheme.typography.bodySmall,
                                color = Muted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
        item {
            Column(Modifier.padding(horizontal = 16.dp)) {
                Spacer(Modifier.height(12.dp))
                FlowChips(
                    listOfNotNull(
                        manga.status.takeIf { it.isNotBlank() }?.let { statusText(it) },
                        manga.year?.let { "${t(Str.yearLabel)} $it" },
                        manga.rating?.let { String.format(java.util.Locale.US, "★ %.1f", it) },
                        manga.follows?.let { "${it} ${t(Str.followsLabel)}" },
                    )
                )
                Spacer(Modifier.height(14.dp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    val startLabel = if (recent != null) {
                        val pHint = if (recent.pageIndex > 0) " · ${t(Str.pageLabel)} ${recent.pageIndex + 1}" else ""
                        "${t(Str.continueFrom)} ${recent.chapterLabel}$pHint"
                    } else t(Str.readNow)
                    GradientButton(
                        text = startLabel,
                        onClick = {
                            val target = recent?.let { r -> chapters.firstOrNull { it.id == r.chapterId } ?: r.toChapter() }
                                ?: chapters.firstOrNull() ?: return@GradientButton
                            val initPage = if (recent?.chapterId == target.id) recent.pageIndex else 0
                            store.saveProgress(manga, target, initPage)
                            onRead(target, chapters)
                        },
                        modifier = Modifier.weight(1f),
                        icon = Icons.Rounded.PlayArrow,
                        enabled = !loading && chapters.isNotEmpty(),
                    )
                    GlassIconButton(
                        onClick = {
                            val added = store.toggleFavorite(manga)
                            android.widget.Toast.makeText(
                                context,
                                if (added) addedMsg else removedMsg,
                                android.widget.Toast.LENGTH_SHORT,
                            ).show()
                        },
                        size = 50.dp,
                    ) {
                        Icon(
                            imageVector = if (isFav) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                            contentDescription = t(if (isFav) Str.removeFavorite else Str.addFavorite),
                            tint = if (isFav) AccentSoft else Ink,
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                GhostButton(
                    text = t(Str.searchOtherSources),
                    onClick = { searchMirrors() },
                    icon = Icons.Rounded.Public,
                    modifier = Modifier.fillMaxWidth().testTag("search_mirrors_button"),
                )
                Spacer(Modifier.height(12.dp))
                val currentShelf = store.statusFor(manga.sourceId, manga.id)
                Text(
                    text = t(Str.readingStatusLabel),
                    style = MaterialTheme.typography.labelSmall,
                    color = Muted,
                )
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ReadingStatus.entries.forEach { st ->
                        val active = currentShelf == st
                        SelectChip(
                            text = readingStatusLabel(st),
                            selected = active,
                            onClick = {
                                store.setStatus(manga, if (active) null else st)
                            },
                        )
                    }
                }
            }
        }
        if (manga.tags.isNotEmpty()) {
            item {
                Column(Modifier.padding(horizontal = 16.dp).padding(top = 16.dp)) {
                    SectionTitle(t(Str.tagsLabel))
                    Spacer(Modifier.height(8.dp))
                    FlowChips(manga.tags.take(12))
                }
            }
        }
        if (manga.description.isNotBlank()) {
            item {
                Column(Modifier.padding(horizontal = 16.dp).padding(top = 16.dp)) {
                    GlassPanel(padding = PaddingValues(14.dp)) {
                        Column(Modifier.fillMaxWidth()) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = t(Str.descriptionLabel),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = AccentSoft,
                                    modifier = Modifier.weight(1f),
                                )
                                if (descTranslated != null) {
                                    SelectChip(
                                        text = t(if (showTranslatedDesc) Str.showOriginal else Str.showPersian),
                                        selected = showTranslatedDesc,
                                        onClick = { showTranslatedDesc = !showTranslatedDesc },
                                    )
                                } else {
                                    SelectChip(
                                        text = if (descBusy) t(Str.translatingDesc) else t(Str.translateDesc),
                                        selected = false,
                                        onClick = {
                                            if (!descBusy) {
                                                descBusy = true
                                                scope.launch {
                                                    val tr = runCatching { Translator.translate(manga.description, "fa", "auto") }.getOrNull()
                                                    descTranslated = tr
                                                    descBusy = false
                                                    showTranslatedDesc = true
                                                }
                                            }
                                        },
                                        icon = Icons.Rounded.Translate,
                                    )
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            val trDesc = descTranslated
                            val shown = if (trDesc != null && showTranslatedDesc) trDesc else manga.description
                            Text(shown.take(1600), style = MaterialTheme.typography.bodyMedium, color = Ink.copy(alpha = 0.88f))
                        }
                    }
                }
            }
        }
        item {
            Column(Modifier.padding(horizontal = 16.dp).padding(top = 18.dp)) {
                if (loading) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CircularProgressIndicator(color = AccentSoft, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                        Text(t(Str.loading), style = MaterialTheme.typography.bodySmall, color = Muted)
                    }
                } else if (failed) {
                    OnlineError(onRetry = { reload++ }, adult = initial.sourceId == OnlineApi.SRC_NHENTAI || initial.sourceId == OnlineApi.SRC_MANGADEX_18)
                } else if (chapters.isEmpty()) {
                    Text(t(Str.noTranslations), style = MaterialTheme.typography.bodySmall, color = Muted)
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            SectionTitle(t(Str.chapterList), modifier = Modifier.weight(1f))
                            val readTotal = store.readCount(manga.sourceId, manga.id)
                            Box(
                                Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(Accent.copy(alpha = 0.14f))
                                    .border(1.dp, Accent.copy(alpha = 0.28f), RoundedCornerShape(50))
                                    .padding(horizontal = 9.dp, vertical = 3.dp)
                            ) {
                                Text(
                                    text = if (readTotal > 0) "$readTotal / ${chapters.size}" else "${chapters.size}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = AccentSoft,
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            SelectChip(
                                text = t(if (reverseOrder) Str.newestFirst else Str.oldestFirst),
                                selected = reverseOrder,
                                onClick = { reverseOrder = !reverseOrder },
                                icon = Icons.Rounded.SwapVert,
                            )
                            SelectChip(
                                text = t(Str.batchDownload),
                                selected = false,
                                onClick = {
                                    if (batchFrom.isBlank()) batchFrom = chapters.firstOrNull()?.number ?: ""
                                    if (batchTo.isBlank()) batchTo = chapters.lastOrNull()?.number ?: ""
                                    showBatchDialog = true
                                },
                                icon = Icons.Rounded.CloudDownload,
                            )
                        }
                        if (chapters.size >= 8) {
                            VibeSearchField(
                                value = chapterQuery,
                                onValueChange = { chapterQuery = it },
                                placeholder = t(Str.searchChapterHint),
                            )
                        }
                    }
                }
            }
        }
        if (!loading && filteredChapters.isNotEmpty()) {
            itemsIndexed(filteredChapters, key = { index, c -> "${c.id}:$index" }) { _, chapter ->
                Box(Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
                    val did = downloads.idFor(manga.sourceId, manga.id, chapter.id)
                    val dTask = downloads.task(did)
                    val isRead = store.isChapterRead(manga.sourceId, manga.id, chapter.id)
                    ChapterRow(
                        chapter = chapter,
                        reading = recent?.chapterId == chapter.id,
                        read = isRead,
                        onToggleRead = { store.toggleChapterRead(manga.sourceId, manga.id, chapter.id) },
                        downloaded = dTask?.status == DownloadStatus.DONE,
                        onDownload = {
                            if (dTask == null) {
                                downloads.enqueue(manga, chapter)
                                android.widget.Toast.makeText(context, queuedMsg, android.widget.Toast.LENGTH_SHORT).show()
                            } else if (dTask.status == DownloadStatus.FAILED) {
                                downloads.retry(did)
                            } else {
                                android.widget.Toast.makeText(context, downloadExistsMsg, android.widget.Toast.LENGTH_SHORT).show()
                            }
                        },
                        onClick = {
                            val initPage = if (recent?.chapterId == chapter.id) recent.pageIndex else 0
                            store.saveProgress(manga, chapter, initPage)
                            onRead(chapter, chapters)
                        },
                    )
                }
            }
        }
        if (similar.isNotEmpty()) {
            item {
                Column(
                    modifier = Modifier.padding(top = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(Modifier.padding(horizontal = 16.dp)) {
                        SectionTitle(t(Str.similarSeries))
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        similar.forEach { rec ->
                            SavedCard(
                                manga = rec,
                                onClick = { onOpenManga(rec) },
                            )
                        }
                    }
                }
            }
        }
    }

    if (showBatchDialog) {
        val fromNum = batchFrom.trim().toDoubleOrNull()
        val toNum = batchTo.trim().toDoubleOrNull()
        val preview = remember(chapters, fromNum, toNum, batchUnreadOnly, store.readChapters) {
            filterChapterBatch(
                chapters = chapters,
                fromNum = fromNum,
                toNum = toNum,
                unreadOnly = batchUnreadOnly,
                isRead = { store.isChapterRead(manga.sourceId, manga.id, it.id) },
            )
        }
        AlertDialog(
            onDismissRequest = { showBatchDialog = false },
            containerColor = Surface1,
            title = { Text(t(Str.batchDownload), color = Ink) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = batchFrom,
                            onValueChange = { batchFrom = it },
                            label = { Text(t(Str.batchFrom)) },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = AccentSoft,
                                unfocusedBorderColor = LineStrong,
                                focusedTextColor = Ink,
                                unfocusedTextColor = Ink,
                                focusedLabelColor = AccentSoft,
                                unfocusedLabelColor = Muted,
                            ),
                        )
                        OutlinedTextField(
                            value = batchTo,
                            onValueChange = { batchTo = it },
                            label = { Text(t(Str.batchTo)) },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = AccentSoft,
                                unfocusedBorderColor = LineStrong,
                                focusedTextColor = Ink,
                                unfocusedTextColor = Ink,
                                focusedLabelColor = AccentSoft,
                                unfocusedLabelColor = Muted,
                            ),
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(t(Str.downloadUnread), style = MaterialTheme.typography.bodyMedium, color = Ink)
                        Switch(
                            checked = batchUnreadOnly,
                            onCheckedChange = { batchUnreadOnly = it },
                            colors = SwitchDefaults.colors(checkedTrackColor = Accent, checkedThumbColor = Color.White),
                        )
                    }
                    Text(
                        text = "${preview.size} ${t(Str.chapterList)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = Mint,
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = preview.isNotEmpty(),
                    onClick = {
                        downloads.enqueueAll(manga, preview)
                        showBatchDialog = false
                        android.widget.Toast.makeText(
                            context,
                            "${preview.size} $queuedCountMsg",
                            android.widget.Toast.LENGTH_SHORT,
                        ).show()
                    },
                ) { Text(t(Str.downloadAll), color = if (preview.isNotEmpty()) AccentSoft else Muted) }
            },
            dismissButton = {
                TextButton(onClick = { showBatchDialog = false }) { Text(t(Str.cancel), color = Muted) }
            },
        )
    }

    if (showMirrors) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showMirrors = false },
            sheetState = sheetState,
            containerColor = Surface1,
            contentColor = Ink,
            dragHandle = { BottomSheetDefaults.DragHandle(color = LineStrong) },
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(t(Str.searchOtherSources), style = MaterialTheme.typography.titleMedium, color = Ink)
                when {
                    mirrorsLoading -> {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 28.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            CircularProgressIndicator(color = AccentSoft, strokeWidth = 2.dp, modifier = Modifier.size(22.dp))
                            Spacer(Modifier.width(10.dp))
                            Text(t(Str.loading), color = Muted, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    mirrorResults.isEmpty() -> {
                        Text(
                            text = t(Str.noAltSources),
                            color = Muted,
                            style = MaterialTheme.typography.bodyMedium,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth().padding(vertical = 26.dp),
                        )
                    }
                    else -> {
                        LazyColumn(
                            modifier = Modifier.fillMaxWidth().heightIn(max = 420.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            items(mirrorResults, key = { "${it.sourceId}:${it.id}" }) { match ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(Color.White.copy(alpha = 0.05f))
                                        .border(1.dp, Line, RoundedCornerShape(16.dp))
                                        .pressable(
                                            onClick = {
                                                showMirrors = false
                                                onOpenManga(match)
                                            },
                                            scaleDown = 0.98f,
                                        )
                                        .padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    RemoteImage(
                                        url = match.coverUrl,
                                        sourceId = match.sourceId,
                                        modifier = Modifier.size(width = 48.dp, height = 66.dp).clip(RoundedCornerShape(10.dp)),
                                        reqW = 240,
                                    )
                                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        SourceBadge(match)
                                        Text(
                                            text = match.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = Ink,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    Icon(Icons.Rounded.ChevronLeft, contentDescription = null, tint = AccentSoft)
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
internal fun GlassIconButton(
    onClick: () -> Unit,
    size: androidx.compose.ui.unit.Dp = 42.dp,
    content: @Composable () -> Unit,
) {
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .size(size)
            .pressable(onClick = onClick, scaleDown = 0.92f)
            .clip(RoundedCornerShape(15.dp))
            .background(Color.Black.copy(alpha = 0.45f))
            .border(1.dp, LineStrong, RoundedCornerShape(15.dp)),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FlowChips(items: List<String>) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        items.forEach { label ->
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = Ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(Color.White.copy(alpha = 0.06f))
                    .border(1.dp, Line, RoundedCornerShape(50))
                    .padding(horizontal = 10.dp, vertical = 5.dp),
            )
        }
    }
}

@Composable
private fun statusText(status: String): String = when (status.lowercase()) {
    "ongoing" -> "● ${t(Str.statusOngoing)}"
    "completed" -> "✓ ${t(Str.statusCompleted)}"
    "hiatus" -> "❚❚ ${t(Str.statusHiatus)}"
    "cancelled" -> "✕ ${t(Str.statusCancelled)}"
    else -> status
}

@Composable
private fun ChapterRow(
    chapter: OnlineChapter,
    reading: Boolean,
    read: Boolean = false,
    onToggleRead: (() -> Unit)? = null,
    onClick: () -> Unit,
    downloaded: Boolean = false,
    onDownload: (() -> Unit)? = null,
) {
    val isNhentai = chapter.sourceId == OnlineApi.SRC_NHENTAI
    val title = if (isNhentai) chapter.title else if (chapter.title.isNotBlank()) "Ch. ${chapter.number} · ${chapter.title}" else "Ch. ${chapter.number}"
    val sub = if (isNhentai) {
        listOfNotNull(
            if (chapter.pages > 0) "${chapter.pages} ${t(Str.weeklyPages)}" else null,
            chapter.group.takeIf { it.isNotBlank() },
            if (read) t(Str.chapterRead) else null,
        ).joinToString(" · ")
    } else {
        listOf(
            chapter.lang.uppercase(),
            if (chapter.pages > 0) "${chapter.pages} ${t(Str.weeklyPages)}" else "",
            chapter.group,
            if (read) t(Str.chapterRead) else "",
        ).filter { it.isNotBlank() }.joinToString(" · ")
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (read && !reading) 0.68f else 1f)
            .pressable(onClick = onClick, scaleDown = 0.98f)
            .clip(RoundedCornerShape(18.dp))
            .background(
                if (reading) Brush.linearGradient(listOf(Accent.copy(alpha = 0.22f), Accent.copy(alpha = 0.08f)))
                else Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.06f), Color.White.copy(alpha = 0.025f)))
            )
            .border(
                1.dp,
                when {
                    reading -> Accent.copy(alpha = 0.45f)
                    read -> Mint.copy(alpha = 0.28f)
                    else -> Line
                },
                RoundedCornerShape(18.dp),
            )
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(13.dp))
                .background(
                    when {
                        reading -> Brush.linearGradient(listOf(AccentDeep, Accent))
                        read -> Brush.linearGradient(listOf(Mint.copy(alpha = 0.25f), Mint.copy(alpha = 0.12f)))
                        else -> Brush.linearGradient(listOf(Color.White.copy(alpha = 0.09f), Color.White.copy(alpha = 0.04f)))
                    }
                ),
            contentAlignment = Alignment.Center,
        ) {
            when {
                isNhentai -> Icon(Icons.Rounded.Star, null, tint = if (reading) Color.White else AccentSoft, modifier = Modifier.size(18.dp))
                read && !reading -> Icon(Icons.Rounded.Check, null, tint = Mint, modifier = Modifier.size(18.dp))
                else -> Text(
                    text = chapter.number.ifBlank { "?" },
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = if (reading) Color.White else Ink,
                    maxLines = 1,
                )
            }
        }
        Spacer(Modifier.width(11.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = Ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (sub.isNotBlank()) {
                Spacer(Modifier.height(1.dp))
                Text(
                    sub,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (read && !reading) Mint.copy(alpha = 0.85f) else Muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (onToggleRead != null) {
            IconButton(onClick = onToggleRead) {
                Icon(
                    imageVector = if (read) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                    contentDescription = t(if (read) Str.markUnread else Str.markRead),
                    tint = if (read) Mint else Muted,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
        if (onDownload != null) {
            IconButton(onClick = onDownload) {
                Icon(
                    imageVector = if (downloaded) Icons.Rounded.CheckCircle else Icons.Rounded.Download,
                    contentDescription = t(Str.downloadChapter),
                    tint = if (downloaded) AccentSoft else Ink.copy(alpha = 0.85f),
                )
            }
        } else {
            Spacer(Modifier.width(4.dp))
        }
        Icon(Icons.Rounded.ChevronLeft, contentDescription = null, tint = AccentSoft.copy(alpha = 0.9f), modifier = Modifier.size(20.dp))
    }
}
