package com.vibecomics.app

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.vibecomics.app.core.Str
import com.vibecomics.app.core.t
import com.vibecomics.app.ui.OnboardingScreen
import com.vibecomics.app.ui.browser.BrowserScreen
import com.vibecomics.app.ui.components.AuroraBackground
import com.vibecomics.app.ui.components.pressable
import com.vibecomics.app.ui.home.HomeScreen
import com.vibecomics.app.data.DownloadStatus
import com.vibecomics.app.ui.lock.LockScreen
import com.vibecomics.app.ui.notes.NotebooksScreen
import com.vibecomics.app.ui.online.DownloadsTab
import com.vibecomics.app.ui.online.OnlineScreen
import com.vibecomics.app.ui.reader.ReaderRequest
import com.vibecomics.app.ui.reader.ReaderScreen
import com.vibecomics.app.ui.settings.SettingsScreen
import com.vibecomics.app.ui.stats.StatsScreen
import com.vibecomics.app.ui.theme.Accent
import com.vibecomics.app.ui.theme.AccentDeep
import com.vibecomics.app.ui.theme.AccentSoft
import com.vibecomics.app.ui.theme.Line
import com.vibecomics.app.ui.theme.LineStrong
import com.vibecomics.app.ui.theme.Muted

@Composable
fun VibeApp() {
    val app = LocalApp.current
    val prefs = app.prefs
    var request by remember { mutableStateOf<ReaderRequest?>(null) }
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var pendingFolder by remember { mutableStateOf<String?>(null) }
    var pendingCollection by remember { mutableStateOf<String?>(null) }

    // App lock: starts locked on cold start and locks again when the app leaves the foreground.
    var unlocked by remember { mutableStateOf(!prefs.lockEnabled) }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, prefs.lockEnabled, prefs.lockOnBackground) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP && prefs.lockEnabled && prefs.lockOnBackground) {
                unlocked = false
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    if (prefs.lockEnabled && !unlocked) {
        LockScreen(onUnlocked = { unlocked = true })
        return
    }

    val openReader: (String, com.vibecomics.app.core.ComicKind, Int?, String?) -> Unit = { path, kind, startPage, startName ->
        request = ReaderRequest(path, kind, startPage, startName)
    }

    val active = request
    if (active != null) {
        androidx.compose.runtime.key(active.path, active.kind, active.startName) {
            ReaderScreen(
                request = active,
                onBack = { request = null },
                onOpenReader = { request = it },
            )
        }
        return
    }

    if (!prefs.onboarded) {
        OnboardingScreen(onDone = { prefs.completeOnboarding() })
        return
    }

    BackHandler(enabled = tab != 0) { tab = 0 }

    val activeDownloads by remember {
        derivedStateOf {
            app.downloads.tasks.count {
                it.status == DownloadStatus.DOWNLOADING || it.status == DownloadStatus.QUEUED
            }
        }
    }
    var onlineImmersive by remember { mutableStateOf(false) }

    AuroraBackground {
        Scaffold(
            containerColor = Color.Transparent,
            bottomBar = {
                if (!(tab == 4 && onlineImmersive)) {
                    VibeBottomBar(
                        tab = tab,
                        activeDownloads = activeDownloads,
                        onSelect = {
                            if (it != 4) onlineImmersive = false
                            tab = it
                        },
                    )
                }
            },
        ) { padding ->
            val contentModifier = if (tab == 4 && onlineImmersive) {
                Modifier.fillMaxSize()
            } else {
                Modifier.padding(padding).fillMaxSize()
            }
            Box(contentModifier) {
                AnimatedContent(
                    targetState = tab,
                    transitionSpec = {
                        fadeIn(tween(110)) togetherWith fadeOut(tween(55))
                    },
                    label = "tabContent",
                ) { currentTab ->
                    when (currentTab) {
                        0 -> HomeScreen(
                            onOpenReader = openReader,
                            onGoFiles = { tab = 1 },
                            onOpenSettings = { tab = 2 },
                            onOpenStats = { tab = 3 },
                            onOpenFolder = { path ->
                                pendingFolder = path
                                pendingCollection = null
                                tab = 1
                            },
                            onOpenCollection = { id ->
                                pendingCollection = id
                                pendingFolder = null
                                tab = 1
                            },
                        )
                        1 -> BrowserScreen(
                            onOpenReader = openReader,
                            onGoSettings = { tab = 2 },
                            openFolderRequest = pendingFolder,
                            onFolderRequestConsumed = { pendingFolder = null },
                            openCollectionRequest = pendingCollection,
                            onCollectionRequestConsumed = { pendingCollection = null },
                        )
                        2 -> SettingsScreen()
                        3 -> StatsScreen(onOpenReader = openReader)
                        5 -> NotebooksScreen()
                        6 -> DownloadsTab(onOpenReader = { request = it })
                        else -> OnlineScreen(
                            onOpenReader = { request = it },
                            onImmersiveChanged = { onlineImmersive = it },
                        )
                    }
                }
            }
        }
    }
}

private val NAV_ITEMS = listOf(
    Triple(Str.library, Icons.Rounded.AutoStories, 0),
    Triple(Str.files, Icons.Rounded.Folder, 1),
    Triple(Str.explore, Icons.Rounded.Explore, 4),
    Triple(Str.downloads, Icons.Rounded.CloudDownload, 6),
    Triple(Str.notebooks, Icons.Rounded.MenuBook, 5),
    Triple(Str.stats, Icons.Rounded.Insights, 3),
    Triple(Str.settings, Icons.Rounded.Tune, 2),
)

private val NAV_BAR_BG = Brush.verticalGradient(listOf(Color(0xF5181828), Color(0xF7090912)))

@Composable
private fun VibeBottomBar(tab: Int, activeDownloads: Int, onSelect: (Int) -> Unit) {
    val barBorder = remember(AccentSoft, LineStrong, Line) {
        Brush.linearGradient(
            listOf(
                AccentSoft.copy(alpha = 0.42f),
                LineStrong,
                Line,
                AccentSoft.copy(alpha = 0.14f),
            )
        )
    }
    val activePillBg = remember(Accent, AccentDeep) {
        Brush.linearGradient(
            listOf(
                Accent.copy(alpha = 0.36f),
                AccentDeep.copy(alpha = 0.20f),
                Color.Transparent,
            )
        )
    }
    val indicatorBrush = remember(Accent, AccentSoft) {
        Brush.horizontalGradient(listOf(Accent, AccentSoft))
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 8.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier = Modifier
                .wrapContentWidth()
                .shadow(
                    elevation = 8.dp,
                    shape = CircleShape,
                    spotColor = Accent.copy(alpha = 0.24f),
                    ambientColor = Color.Black.copy(alpha = 0.55f),
                )
                .clip(CircleShape)
                .background(NAV_BAR_BG)
                .border(1.dp, barBorder, CircleShape)
                .padding(horizontal = 4.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(0.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            NAV_ITEMS.forEach { (label, icon, index) ->
                val isSelected = tab == index
                val alpha by animateFloatAsState(
                    targetValue = if (isSelected) 1f else 0f,
                    animationSpec = tween(150),
                    label = "tabBg",
                )
                val iconScale by animateFloatAsState(
                    targetValue = if (isSelected) 1.12f else 1f,
                    animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMediumLow),
                    label = "tabIcon",
                )
                val iconTint by animateColorAsState(
                    targetValue = if (isSelected) AccentSoft else Muted,
                    animationSpec = tween(150),
                    label = "tabTint",
                )
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(48.dp)
                        .testTag("nav_tab_$index")
                        .semantics {
                            role = Role.Tab
                            selected = isSelected
                        }
                        .clip(CircleShape)
                        .pressable(onClick = { onSelect(index) }, scaleDown = 0.88f),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(modifier = Modifier.size(38.dp), contentAlignment = Alignment.Center) {
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .graphicsLayer { this.alpha = alpha }
                                .clip(CircleShape)
                                .background(activePillBg)
                                .border(1.dp, AccentSoft.copy(alpha = 0.44f), CircleShape),
                        )
                        Icon(
                            imageVector = icon,
                            contentDescription = t(label),
                            tint = iconTint,
                            modifier = Modifier
                                .size(20.dp)
                                .graphicsLayer {
                                    scaleX = iconScale
                                    scaleY = iconScale
                                    translationY = -1.5.dp.toPx() * alpha
                                },
                        )
                        if (index == 6 && activeDownloads > 0) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(top = 5.dp, end = 5.dp)
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(AccentSoft)
                                    .border(1.dp, Color(0xFF0C0C17), CircleShape),
                            )
                        }
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 3.dp)
                                .size(width = 11.dp, height = 2.dp)
                                .graphicsLayer {
                                    this.alpha = alpha
                                    scaleX = 0.35f + 0.65f * alpha
                                }
                                .clip(CircleShape)
                                .background(indicatorBrush),
                        )
                    }
                }
            }
        }
    }
}
