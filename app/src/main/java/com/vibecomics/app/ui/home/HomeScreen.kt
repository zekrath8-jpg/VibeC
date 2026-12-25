package com.vibecomics.app.ui.home

import android.widget.Toast
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CollectionsBookmark
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Sort
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.vibecomics.app.LocalApp
import com.vibecomics.app.data.ComicCollection
import com.vibecomics.app.core.ComicEntry
import com.vibecomics.app.core.ComicKind
import com.vibecomics.app.core.L
import com.vibecomics.app.core.StorageAccess
import com.vibecomics.app.core.Str
import com.vibecomics.app.core.comicKindForName
import com.vibecomics.app.core.pagesLabel
import com.vibecomics.app.core.t
import com.vibecomics.app.ui.components.BrandMark
import com.vibecomics.app.ui.components.CoverThumb
import com.vibecomics.app.ui.components.EmptyState
import com.vibecomics.app.ui.components.GlassCard
import com.vibecomics.app.ui.components.GlassPanel
import com.vibecomics.app.ui.components.GradientButton
import com.vibecomics.app.ui.components.GradientText
import com.vibecomics.app.ui.components.IconTile
import com.vibecomics.app.ui.components.SectionHeader
import com.vibecomics.app.ui.components.SelectChip
import com.vibecomics.app.ui.components.VibeSearchField
import com.vibecomics.app.ui.components.ambientBreath
import com.vibecomics.app.ui.components.findActivity
import com.vibecomics.app.ui.components.pressable
import com.vibecomics.app.ui.components.sheenSweep
import com.vibecomics.app.ui.components.staggeredReveal
import com.vibecomics.app.ui.theme.Accent
import com.vibecomics.app.ui.theme.AccentDeep
import com.vibecomics.app.ui.theme.AccentSoft
import com.vibecomics.app.ui.theme.Amber
import com.vibecomics.app.ui.theme.Danger
import com.vibecomics.app.ui.theme.Ice
import com.vibecomics.app.ui.theme.Ink
import com.vibecomics.app.ui.theme.Line
import com.vibecomics.app.ui.theme.LineStrong
import com.vibecomics.app.ui.theme.Muted
import com.vibecomics.app.ui.theme.Surface1
import com.vibecomics.app.ui.theme.Surface2
import java.io.File
import java.util.Calendar
import kotlin.random.Random

private fun greetingForHour(hour: Int): L = when {
    hour in 5..11 -> Str.greetMorning
    hour in 12..15 -> Str.greetNoon
    hour in 16..19 -> Str.greetEvening
    else -> Str.greetNight
}

@Composable
fun HomeScreen(
    onOpenReader: (String, ComicKind, Int?, String?) -> Unit,
    onGoFiles: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenStats: () -> Unit,
    onOpenFolder: (String) -> Unit,
    onOpenCollection: (String) -> Unit,
) {
    val app = LocalApp.current
    val prefs = app.prefs
    val library = app.library
    val stats = app.stats
    val collections = app.collections.collections
    val pinned = app.folders.pinned
    val context = LocalContext.current
    val activity = context.findActivity()
    var hasAccess by remember { mutableStateOf(StorageAccess.hasAccess(context)) }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) hasAccess = StorageAccess.hasAccess(context)
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    var searchOpen by rememberSaveable { mutableStateOf(false) }
    var query by rememberSaveable { mutableStateOf("") }
    var sortMenu by remember { mutableStateOf(false) }
    val filter = prefs.libraryFilter
    val sort = prefs.librarySort
    val greeting = remember { greetingForHour(Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) }

    val items = library.items
    val hero = items.filter { it.totalPages > 0 }.maxByOrNull { it.updatedAt }

    val randomEmptyMsg = t(Str.randomPickEmpty)
    fun surprise() {
        val pool = items.filter { it.totalPages > 0 }
        if (pool.isEmpty()) {
            Toast.makeText(context, randomEmptyMsg, Toast.LENGTH_SHORT).show()
            return
        }
        val pick = pool[Random.nextInt(pool.size)]
        onOpenReader(pick.path, pick.kind, pick.page, null)
    }

    val unfinished = items.filter { it.totalPages > 0 && it.isInProgress }.sortedByDescending { it.updatedAt }
    val filtered = when (filter) {
        1 -> items.filter { it.favorite }
        2 -> items.toList()
        3 -> unfinished
        4 -> items.filter { it.completed }.sortedByDescending { it.updatedAt }
        else -> items.filter { it.totalPages > 0 }
    }.let { list ->
        if (query.isBlank()) list else list.filter { it.title.contains(query.trim(), ignoreCase = true) }
    }.let { list ->
        when (sort) {
            1 -> list.sortedBy { it.title.lowercase() }
            2 -> list.sortedByDescending { it.progress }
            else -> list.sortedByDescending { it.updatedAt }
        }
    }

    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 150.dp),
        modifier = Modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 114.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            HomeHeader(
                greeting = t(greeting),
                searchOpen = searchOpen,
                onToggleSearch = {
                    searchOpen = !searchOpen
                    if (!searchOpen) query = ""
                },
                onOpenSettings = onOpenSettings,
            )
        }
        item(span = { GridItemSpan(maxLineSpan) }) {
            AnimatedVisibility(
                visible = searchOpen,
                enter = expandVertically(tween(240)) + fadeIn(tween(240)),
                exit = shrinkVertically(tween(200)) + fadeOut(tween(120)),
            ) {
                VibeSearchField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = t(Str.searchLibrary),
                )
            }
        }
        if (!hasAccess) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                AccessBanner(
                    onAllow = { activity?.let { StorageAccess.request(it) } },
                    onManage = onOpenSettings,
                )
            }
        }
        if (!searchOpen) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Box(Modifier.staggeredReveal(index = 1)) {
                    StatsStrip(
                        streak = stats.streak(),
                        todayPages = stats.pagesToday(),
                        goal = prefs.dailyGoal,
                        onClick = onOpenStats,
                    )
                }
            }
            item(span = { GridItemSpan(maxLineSpan) }) {
                Box(Modifier.staggeredReveal(index = 2)) {
                    HeroCard(
                        hero = hero,
                        onResume = { entry -> onOpenReader(entry.path, entry.kind, entry.page, null) },
                        onGoFiles = onGoFiles,
                        onSurprise = { surprise() },
                    )
                }
            }
            item(span = { GridItemSpan(maxLineSpan) }) {
                Box(Modifier.staggeredReveal(index = 3)) {
                    QuickTiles(onGoFiles = onGoFiles, onSurprise = { surprise() }, onOpenStats = onOpenStats)
                }
            }
            if (unfinished.size >= 2) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            SectionHeader(
                                title = t(Str.continueUnfinished),
                                modifier = Modifier.weight(1f),
                            ) {
                                Box(
                                    Modifier
                                        .clip(RoundedCornerShape(50))
                                        .background(Amber.copy(alpha = 0.14f))
                                        .border(1.dp, Amber.copy(alpha = 0.30f), RoundedCornerShape(50))
                                        .padding(horizontal = 9.dp, vertical = 3.dp)
                                ) {
                                    Text("${unfinished.size}", style = MaterialTheme.typography.labelSmall, color = Amber)
                                }
                            }
                        }
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(unfinished.take(10), key = { "unfinished:" + it.path }) { entry ->
                                UnfinishedCard(entry = entry, onClick = { onOpenReader(entry.path, entry.kind, entry.page, null) })
                            }
                        }
                    }
                }
            }
            if (pinned.isNotEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                        SectionHeader(title = t(Str.pinnedFolders))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(pinned.toList(), key = { it }) { path ->
                                SelectChip(
                                    text = File(path).name.ifEmpty { path },
                                    selected = false,
                                    onClick = { onOpenFolder(path) },
                                    icon = Icons.Rounded.Star,
                                )
                            }
                        }
                    }
                }
            }
            if (collections.isNotEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            SectionHeader(
                                title = t(Str.collections),
                                modifier = Modifier.weight(1f),
                            ) {
                                Box(
                                    Modifier
                                        .clip(RoundedCornerShape(50))
                                        .background(Accent.copy(alpha = 0.14f))
                                        .border(1.dp, Accent.copy(alpha = 0.30f), RoundedCornerShape(50))
                                        .padding(horizontal = 9.dp, vertical = 3.dp)
                                ) {
                                    Text("${collections.size}", style = MaterialTheme.typography.labelSmall, color = AccentSoft)
                                }
                            }
                        }
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(collections.toList(), key = { it.id }) { collection ->
                                CollectionCard(collection = collection, onClick = { onOpenCollection(collection.id) })
                            }
                        }
                    }
                }
            }
        }
        item(span = { GridItemSpan(maxLineSpan) }) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.weight(1f).horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SelectChip(t(Str.recent), filter == 0, { prefs.setLibraryFilter(0) })
                    SelectChip(t(Str.inProgress), filter == 3, { prefs.setLibraryFilter(3) })
                    SelectChip(t(Str.completedTab), filter == 4, { prefs.setLibraryFilter(4) })
                    SelectChip(t(Str.favorites), filter == 1, { prefs.setLibraryFilter(1) })
                    SelectChip(t(Str.all), filter == 2, { prefs.setLibraryFilter(2) })
                }
                Box {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .pressable(onClick = { sortMenu = true }, scaleDown = 0.92f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color.White.copy(alpha = 0.06f))
                            .border(1.dp, Line, RoundedCornerShape(14.dp)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Rounded.Sort, contentDescription = t(Str.sortLibrary), tint = Ink.copy(alpha = 0.85f), modifier = Modifier.size(19.dp))
                    }
                    DropdownMenu(
                        expanded = sortMenu,
                        onDismissRequest = { sortMenu = false },
                        containerColor = Surface2,
                    ) {
                        val options = listOf(Str.sortLastRead, Str.sortName, Str.sortProgress)
                        options.forEachIndexed { index, label ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = t(label),
                                        color = if (sort == index) AccentSoft else Ink,
                                        style = MaterialTheme.typography.bodyMedium,
                                    )
                                },
                                trailingIcon = {
                                    if (sort == index) Icon(Icons.Rounded.CheckCircle, null, tint = Accent, modifier = Modifier.size(18.dp))
                                },
                                onClick = {
                                    sortMenu = false
                                    prefs.setLibrarySort(index)
                                },
                            )
                        }
                    }
                }
            }
        }
        if (filtered.isEmpty()) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                val title: String
                val body: String
                when {
                    query.isNotBlank() -> {
                        title = t(Str.noResults)
                        body = ""
                    }
                    filter == 1 -> {
                        title = t(Str.favoritesEmpty)
                        body = t(Str.emptyBody)
                    }
                    filter == 0 -> {
                        title = t(Str.recentEmpty)
                        body = t(Str.emptyBody)
                    }
                    filter == 3 -> {
                        title = t(Str.unfinishedEmpty)
                        body = t(Str.emptyBody)
                    }
                    filter == 4 -> {
                        title = t(Str.completedTab)
                        body = t(Str.emptyBody)
                    }
                    else -> {
                        title = t(Str.emptyTitle)
                        body = t(Str.emptyBody)
                    }
                }
                GlassPanel(padding = PaddingValues(4.dp)) {
                    EmptyState(
                        icon = Icons.Rounded.AutoStories,
                        title = title,
                        body = body,
                        actions = {
                            if (query.isBlank()) {
                                GradientButton(t(Str.browseFiles), onGoFiles, icon = Icons.Rounded.FolderOpen)
                            }
                        },
                    )
                }
            }
        }
        items(filtered, key = { it.path }) { entry ->
            Box(Modifier.staggeredReveal(index = (filtered.indexOf(entry)).coerceAtMost(6), offsetDp = 14f, stepMs = 38)) {
                ComicCard(
                    entry = entry,
                    onClick = { onOpenReader(entry.path, entry.kind, entry.page, null) },
                    onToggleFavorite = {
                        if (library.find(entry.path) == null) {
                            library.touch(entry.path, entry.title, entry.kind, entry.page, entry.totalPages)
                        }
                        library.toggleFavorite(entry.path)
                    },
                    onToggleCompleted = { library.setCompleted(entry.path, !entry.completed) },
                    onRemove = { library.remove(entry.path) },
                )
            }
        }
    }
}

@Composable
private fun HomeHeader(greeting: String, searchOpen: Boolean, onToggleSearch: () -> Unit, onOpenSettings: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BrandMark(size = 46.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = t(Str.homeEyebrow),
                style = MaterialTheme.typography.labelSmall,
                color = AccentSoft.copy(alpha = 0.92f),
                maxLines = 1,
            )
            GradientText(text = t(Str.appName), size = 23, style = MaterialTheme.typography.titleLarge, modifier = Modifier.fillMaxWidth())
            Text(greeting, style = MaterialTheme.typography.bodySmall, color = Muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Spacer(Modifier.width(8.dp))
        HeaderIcon(
            icon = if (searchOpen) Icons.Rounded.Close else Icons.Rounded.Search,
            description = t(Str.searchLibrary),
            onClick = onToggleSearch,
        )
        Spacer(Modifier.width(8.dp))
        HeaderIcon(
            icon = Icons.Rounded.Settings,
            description = t(Str.settings),
            onClick = onOpenSettings,
        )
    }
}

@Composable
private fun HeaderIcon(icon: androidx.compose.ui.graphics.vector.ImageVector, description: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(48.dp)
            .pressable(onClick = onClick, scaleDown = 0.88f),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(RoundedCornerShape(15.dp))
                .background(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.10f), Color.White.copy(alpha = 0.04f))))
                .border(1.dp, LineStrong, RoundedCornerShape(15.dp)),
            contentAlignment = Alignment.Center,
        ) {
            AnimatedContent(
                targetState = icon,
                transitionSpec = {
                    (fadeIn(tween(180)) + scaleIn(initialScale = 0.6f, animationSpec = tween(220))) togetherWith
                        (fadeOut(tween(120)) + scaleOut(targetScale = 0.6f, animationSpec = tween(150)))
                },
                label = "headerIconSwap",
            ) { current ->
                Icon(current, contentDescription = description, tint = Ink, modifier = Modifier.size(20.dp))
            }
        }
    }
}

@Composable
private fun AccessBanner(onAllow: () -> Unit, onManage: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(Brush.linearGradient(listOf(Accent.copy(alpha = 0.18f), Accent.copy(alpha = 0.06f))))
            .border(1.dp, Accent.copy(alpha = 0.32f), RoundedCornerShape(24.dp))
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconTile(Icons.Rounded.Folder, AccentSoft, 42.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(t(Str.storageNeededTitle), style = MaterialTheme.typography.titleSmall, color = Ink, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(t(Str.storageNeededBody), style = MaterialTheme.typography.bodySmall, color = Muted, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        Spacer(Modifier.width(8.dp))
        Text(
            text = t(Str.allow),
            color = Color.White,
            style = MaterialTheme.typography.labelMedium,
            maxLines = 1,
            modifier = Modifier
                .pressable(onClick = onAllow, scaleDown = 0.94f)
                .clip(RoundedCornerShape(50))
                .background(Brush.linearGradient(listOf(AccentDeep, Accent, AccentSoft)))
                .padding(horizontal = 14.dp, vertical = 9.dp),
        )
    }
}

@Composable
private fun StatsStrip(streak: Int, todayPages: Int, goal: Int, onClick: () -> Unit) {
    val rawProgress = (todayPages.toFloat() / goal.coerceAtLeast(1)).coerceIn(0f, 1f)
    val animatedProgress by animateFloatAsState(
        targetValue = rawProgress,
        animationSpec = tween(durationMillis = 700, easing = FastOutSlowInEasing),
        label = "goalProgress",
    )
    GlassPanel(
        modifier = Modifier.pressable(onClick = onClick, scaleDown = 0.98f),
        shape = RoundedCornerShape(22.dp),
        padding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(Amber.copy(alpha = 0.14f))
                    .border(1.dp, Amber.copy(alpha = 0.28f), RoundedCornerShape(50))
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    Icons.Rounded.LocalFireDepartment,
                    null,
                    tint = Amber,
                    modifier = Modifier
                        .size(16.dp)
                        .then(if (streak > 0) Modifier.ambientBreath(0.68f, 1f, 1800) else Modifier),
                )
                Spacer(Modifier.width(5.dp))
                Text(
                    text = "$streak ${t(Str.streakUnit)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = Amber,
                    maxLines = 1,
                )
            }
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = t(Str.today),
                        style = MaterialTheme.typography.labelSmall,
                        color = Muted,
                    )
                    Spacer(Modifier.weight(1f))
                    Text(
                        text = "$todayPages / $goal ${t(Str.pageUnit)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = AccentSoft,
                        maxLines = 1,
                    )
                }
                Spacer(Modifier.height(6.dp))
                LinearProgressIndicator(
                    progress = { animatedProgress },
                    modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(50)),
                    color = AccentSoft,
                    trackColor = Color.White.copy(alpha = 0.10f),
                    drawStopIndicator = {},
                )
            }
        }
    }
}

@Composable
private fun HeroCard(hero: ComicEntry?, onResume: (ComicEntry) -> Unit, onGoFiles: () -> Unit, onSurprise: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(
                Brush.linearGradient(
                    listOf(AccentDeep.copy(alpha = 0.55f), Color(0xFF10101E), Color(0xFF06060C))
                )
            )
            .border(
                1.dp,
                Brush.linearGradient(listOf(Accent.copy(alpha = 0.50f), LineStrong, Line)),
                RoundedCornerShape(28.dp),
            ),
    ) {
        // Soft breathing corner glow for depth.
        Box(
            Modifier
                .size(190.dp)
                .align(Alignment.TopEnd)
                .ambientBreath(minAlpha = 0.45f, maxAlpha = 0.95f, durationMs = 3200)
                .clip(CircleShape)
                .background(Brush.radialGradient(listOf(Accent.copy(alpha = 0.34f), Color.Transparent)))
        )
        if (hero != null) {
            val heroProgress by animateFloatAsState(
                targetValue = hero.progress,
                animationSpec = tween(durationMillis = 700, easing = FastOutSlowInEasing),
                label = "heroProgress",
            )
            CoverThumb(
                path = hero.path,
                kind = hero.kind,
                modifier = Modifier.matchParentSize().alpha(0.88f),
                corner = 28.dp,
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.horizontalGradient(
                            listOf(Color(0xF506060C), Color(0xD906060C), Color(0x7A06060C)),
                        )
                    )
                    .sheenSweep(alpha = 0.08f, durationMs = 4200, delayMs = 2000),
            )
            Row(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .width(92.dp)
                        .height(130.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .border(1.dp, AccentSoft.copy(alpha = 0.35f), RoundedCornerShape(18.dp)),
                ) {
                    CoverThumb(path = hero.path, kind = hero.kind, modifier = Modifier.fillMaxSize(), corner = 18.dp)
                }
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier
                                .size(6.dp)
                                .ambientBreath(0.35f, 1f, 1400)
                                .clip(CircleShape)
                                .background(AccentSoft)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = t(Str.resumeLast),
                            style = MaterialTheme.typography.labelSmall,
                            color = AccentSoft,
                            maxLines = 1,
                        )
                    }
                    Spacer(Modifier.height(5.dp))
                    Text(
                        text = hero.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = Ink,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(5.dp))
                    Text(
                        text = pagesLabel(hero.page, hero.totalPages),
                        style = MaterialTheme.typography.bodySmall,
                        color = Muted,
                        maxLines = 1,
                    )
                    Spacer(Modifier.height(9.dp))
                    LinearProgressIndicator(
                        progress = { heroProgress },
                        modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(50)),
                        color = AccentSoft,
                        trackColor = Color.White.copy(alpha = 0.14f),
                        drawStopIndicator = {},
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier
                                .pressable(onClick = { onResume(hero) }, scaleDown = 0.93f)
                                .clip(RoundedCornerShape(50))
                                .background(Brush.linearGradient(listOf(AccentDeep, Accent, AccentSoft)))
                                .sheenSweep(alpha = 0.22f, durationMs = 2800, delayMs = 1200)
                                .border(1.dp, Color.White.copy(alpha = 0.26f), RoundedCornerShape(50))
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Rounded.PlayArrow, null, tint = Color.White, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(t(Str.resume), color = Color.White, style = MaterialTheme.typography.labelLarge, maxLines = 1)
                        }
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .pressable(onClick = onSurprise, scaleDown = 0.9f)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.08f))
                                .border(1.dp, LineStrong, CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Rounded.Shuffle, contentDescription = t(Str.randomPick), tint = Ink, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        } else {
            Column(Modifier.fillMaxWidth().padding(20.dp)) {
                IconTile(Icons.Rounded.AutoStories, AccentSoft, 44.dp)
                Spacer(Modifier.height(12.dp))
                Text(
                    text = t(Str.onboardHeadline).replace("\n", " "),
                    style = MaterialTheme.typography.headlineSmall,
                    color = Ink,
                )
                Spacer(Modifier.height(6.dp))
                Text(t(Str.emptyBody), style = MaterialTheme.typography.bodyMedium, color = Muted)
                Spacer(Modifier.height(16.dp))
                GradientButton(t(Str.browseFiles), onGoFiles, icon = Icons.Rounded.FolderOpen)
            }
        }
    }
}

@Composable
private fun QuickTiles(onGoFiles: () -> Unit, onSurprise: () -> Unit, onOpenStats: () -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
        QuickTile(
            icon = Icons.Rounded.Folder,
            label = t(Str.files),
            tint = Ice,
            onClick = onGoFiles,
            modifier = Modifier.weight(1f),
        )
        QuickTile(
            icon = Icons.Rounded.Shuffle,
            label = t(Str.randomPick),
            tint = AccentSoft,
            onClick = onSurprise,
            modifier = Modifier.weight(1f),
        )
        QuickTile(
            icon = Icons.Rounded.Insights,
            label = t(Str.stats),
            tint = Amber,
            onClick = onOpenStats,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun QuickTile(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .pressable(onClick = onClick, scaleDown = 0.96f)
            .clip(RoundedCornerShape(22.dp))
            .background(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.085f), Color.White.copy(alpha = 0.035f))))
            .border(1.dp, Line, RoundedCornerShape(22.dp))
            .padding(horizontal = 8.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        IconTile(icon, tint, 38.dp)
        Spacer(Modifier.height(8.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = Ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun CollectionCard(collection: ComicCollection, onClick: () -> Unit) {
    val first = collection.items.firstOrNull()
    val firstFile = first?.let { File(it) }
    val kind = firstFile?.let { if (it.isFile) comicKindForName(it.name) else null }
    Row(
        modifier = Modifier
            .width(182.dp)
            .pressable(onClick = onClick, scaleDown = 0.96f)
            .clip(RoundedCornerShape(22.dp))
            .background(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.085f), Color.White.copy(alpha = 0.035f))))
            .border(1.dp, Line, RoundedCornerShape(22.dp))
            .padding(9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .width(46.dp)
                .height(60.dp)
                .clip(RoundedCornerShape(13.dp))
                .background(Brush.linearGradient(listOf(Color(0xFF1A1F3D), Color(0xFF0A0A12)))),
            contentAlignment = Alignment.Center,
        ) {
            if (firstFile != null && kind != null && firstFile.exists()) {
                CoverThumb(firstFile.absolutePath, kind, Modifier.fillMaxSize(), corner = 13.dp)
            } else {
                Icon(Icons.Rounded.CollectionsBookmark, null, tint = AccentSoft.copy(alpha = 0.85f), modifier = Modifier.size(22.dp))
            }
        }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = collection.name,
                style = MaterialTheme.typography.titleSmall,
                color = Ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(3.dp))
            Text(
                text = "${collection.items.size} ${t(Str.itemsUnit)}",
                style = MaterialTheme.typography.labelSmall,
                color = Muted,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun UnfinishedCard(entry: ComicEntry, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .width(220.dp)
            .pressable(onClick = onClick, scaleDown = 0.96f)
            .clip(RoundedCornerShape(22.dp))
            .background(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.085f), Color.White.copy(alpha = 0.035f))))
            .border(1.dp, Line, RoundedCornerShape(22.dp))
            .padding(9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CoverThumb(entry.path, entry.kind, Modifier.width(54.dp).height(74.dp), corner = 14.dp)
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = entry.title,
                style = MaterialTheme.typography.titleSmall,
                color = Ink,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(6.dp).clip(CircleShape).background(Amber))
                Spacer(Modifier.width(5.dp))
                Text(t(Str.unfinishedLabel), style = MaterialTheme.typography.labelSmall, color = Amber, maxLines = 1)
            }
            Spacer(Modifier.height(5.dp))
            LinearProgressIndicator(
                progress = { entry.progress },
                modifier = Modifier.fillMaxWidth().height(3.dp).clip(RoundedCornerShape(50)),
                color = AccentSoft,
                trackColor = Color.White.copy(alpha = 0.12f),
                drawStopIndicator = {},
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = pagesLabel(entry.page, entry.totalPages),
                style = MaterialTheme.typography.labelSmall,
                color = Muted,
                maxLines = 1,
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ComicCard(
    entry: ComicEntry,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    onToggleCompleted: () -> Unit,
    onRemove: () -> Unit,
) {
    var menu by remember { mutableStateOf(false) }
    Box {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.085f), Color.White.copy(alpha = 0.03f))))
                .border(1.dp, Line, RoundedCornerShape(24.dp))
                .combinedClickable(onClick = onClick, onLongClick = { menu = true })
                .padding(8.dp),
        ) {
            Box(Modifier.fillMaxWidth().aspectRatio(0.70f)) {
                CoverThumb(entry.path, entry.kind, Modifier.fillMaxSize(), corner = 18.dp)
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(56.dp)
                        .clip(RoundedCornerShape(bottomStart = 18.dp, bottomEnd = 18.dp))
                        .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.86f)))),
                )
                if (entry.totalPages > 0) {
                    LinearProgressIndicator(
                        progress = { entry.progress },
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 9.dp)
                            .height(3.dp)
                            .clip(RoundedCornerShape(50)),
                        color = if (entry.completed) AccentSoft else Accent,
                        trackColor = Color.White.copy(alpha = 0.18f),
                        drawStopIndicator = {},
                    )
                }
                if (entry.completed) {
                    Row(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(7.dp)
                            .clip(RoundedCornerShape(50))
                            .background(Accent.copy(alpha = 0.94f))
                            .border(1.dp, Color.White.copy(alpha = 0.28f), RoundedCornerShape(50))
                            .padding(horizontal = 7.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Rounded.CheckCircle, null, tint = Color.White, modifier = Modifier.size(11.dp))
                        Spacer(Modifier.width(3.dp))
                        Text(t(Str.finishedLabel), color = Color.White, style = MaterialTheme.typography.labelSmall, maxLines = 1)
                    }
                } else if (entry.isInProgress) {
                    Row(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(7.dp)
                            .clip(RoundedCornerShape(50))
                            .background(Color.Black.copy(alpha = 0.70f))
                            .border(1.dp, Amber.copy(alpha = 0.55f), RoundedCornerShape(50))
                            .padding(horizontal = 7.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(Modifier.size(6.dp).clip(CircleShape).background(Amber))
                        Spacer(Modifier.width(4.dp))
                        Text(t(Str.unfinishedLabel), color = Amber, style = MaterialTheme.typography.labelSmall, maxLines = 1)
                    }
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .minimumInteractiveComponentSize()
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable { onToggleFavorite() },
                    contentAlignment = Alignment.TopEnd,
                ) {
                    Box(
                        modifier = Modifier
                            .padding(7.dp)
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.55f))
                            .border(1.dp, LineStrong, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = if (entry.favorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = null,
                            tint = if (entry.favorite) AccentSoft else Color.White.copy(alpha = 0.85f),
                            modifier = Modifier.size(15.dp),
                        )
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = entry.title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = Ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
            Spacer(Modifier.height(2.dp))
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (entry.totalPages > 0) pagesLabel(entry.page, entry.totalPages) else t(Str.page),
                    style = MaterialTheme.typography.bodySmall,
                    color = Muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (entry.totalPages > 0) {
                    Text(
                        text = "${(entry.progress * 100).toInt()}%",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (entry.completed) AccentSoft else Muted,
                        maxLines = 1,
                    )
                }
            }
        }
        DropdownMenu(expanded = menu, onDismissRequest = { menu = false }, containerColor = Surface2) {
            DropdownMenuItem(
                text = { Text(t(if (entry.favorite) Str.removeFavorite else Str.addFavorite)) },
                onClick = {
                    menu = false
                    onToggleFavorite()
                },
                leadingIcon = { Icon(Icons.Rounded.FavoriteBorder, null) },
            )
            DropdownMenuItem(
                text = { Text(t(if (entry.completed) Str.markUnfinished else Str.markFinished)) },
                onClick = {
                    menu = false
                    onToggleCompleted()
                },
                leadingIcon = { Icon(Icons.Rounded.CheckCircle, null) },
            )
            DropdownMenuItem(
                text = { Text(t(Str.removeFromLibrary), color = Danger) },
                onClick = {
                    menu = false
                    onRemove()
                },
                leadingIcon = { Icon(Icons.Rounded.DeleteOutline, null, tint = Danger) },
            )
        }
    }
}
