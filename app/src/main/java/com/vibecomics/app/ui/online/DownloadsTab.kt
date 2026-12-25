package com.vibecomics.app.ui.online

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.vibecomics.app.LocalApp
import com.vibecomics.app.core.ComicKind
import com.vibecomics.app.core.Str
import com.vibecomics.app.core.formatBytes
import com.vibecomics.app.core.t
import com.vibecomics.app.data.DownloadSeriesGroup
import com.vibecomics.app.data.DownloadStatus
import com.vibecomics.app.data.DownloadTask
import com.vibecomics.app.data.groupDownloadsBySeries
import com.vibecomics.app.ui.components.GlassPanel
import com.vibecomics.app.ui.components.IconTile
import com.vibecomics.app.ui.components.ScreenHeader
import com.vibecomics.app.ui.components.pressable
import com.vibecomics.app.ui.components.staggeredReveal
import com.vibecomics.app.ui.reader.ReaderRequest
import com.vibecomics.app.ui.theme.Accent
import com.vibecomics.app.ui.theme.AccentDeep
import com.vibecomics.app.ui.theme.AccentSoft
import com.vibecomics.app.ui.theme.Amber
import com.vibecomics.app.ui.theme.Ice
import com.vibecomics.app.ui.theme.Ink
import com.vibecomics.app.ui.theme.Line
import com.vibecomics.app.ui.theme.LineStrong
import com.vibecomics.app.ui.theme.Mint
import com.vibecomics.app.ui.theme.Muted
import com.vibecomics.app.ui.theme.Surface1

@Composable
private fun statusLabel(task: DownloadTask): String = when (task.status) {
    DownloadStatus.QUEUED -> t(Str.downloadQueuedStatus)
    DownloadStatus.DOWNLOADING -> t(Str.downloading)
    DownloadStatus.PAUSED -> t(Str.downloadPaused)
    DownloadStatus.DONE -> t(Str.downloadDone)
    DownloadStatus.FAILED -> t(Str.downloadFailed)
    DownloadStatus.CANCELED -> t(Str.downloadCanceled)
}

private fun etaText(task: DownloadTask): String {
    if (task.status != DownloadStatus.DOWNLOADING) return ""
    if (task.speedBps <= 0L || task.donePages <= 0 || task.totalPages <= task.donePages) return ""
    val avgBytes = (task.bytes.toFloat() / task.donePages).coerceAtLeast(1f)
    val remaining = avgBytes * (task.totalPages - task.donePages)
    val seconds = (remaining / task.speedBps).toLong().coerceIn(1L, 86_400L)
    val m = seconds / 60
    val s = seconds % 60
    return if (m > 0) "${m}m ${s}s" else "${s}s"
}

@Composable
fun DownloadsTab(
    onOpenReader: (ReaderRequest) -> Unit,
    onBack: (() -> Unit)? = null,
) {
    val app = LocalApp.current
    val manager = app.downloads
    val store = app.online
    val context = LocalContext.current
    val tasks = manager.tasks.toList()
    val active = tasks.filter { it.status != DownloadStatus.DONE }
    val done = tasks.filter { it.status == DownloadStatus.DONE }
    val groupedDone = remember(done, store.readChapters) { groupDownloadsBySeries(done) }
    val expandedMap = remember { mutableStateMapOf<String, Boolean>() }
    val memUsed = remember(tasks) { tasks.sumOf { it.bytes } }
    val diskUsed by produceState(initialValue = memUsed, tasks.size) {
        value = withContext(Dispatchers.IO) { manager.sizeBytes() }
    }
    val used = maxOf(memUsed, diskUsed)
    val hasRunning = active.any { it.status == DownloadStatus.DOWNLOADING || it.status == DownloadStatus.QUEUED }
    val hasPaused = active.any { it.status == DownloadStatus.PAUSED || it.status == DownloadStatus.FAILED }
    var confirmDeleteAll by remember { mutableStateOf(false) }
    var confirmDeleteSeries by remember { mutableStateOf<DownloadSeriesGroup?>(null) }
    val cleanedMsg = t(Str.readCleanedMsg)
    val nothingToCleanMsg = t(Str.nothingToClean)

    LazyColumn(
        modifier = Modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 114.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            if (onBack != null) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(48.dp)
                            .clip(RoundedCornerShape(15.dp))
                            .background(Color.White.copy(alpha = 0.07f))
                            .border(1.dp, LineStrong, RoundedCornerShape(15.dp))
                            .pressable(onClick = onBack, scaleDown = 0.92f),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = t(Str.goBack), tint = Ink)
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(t(Str.downloads), style = MaterialTheme.typography.headlineSmall, color = Ink, maxLines = 1)
                        Text(
                            text = "${t(Str.downloadsUsed)}: ${formatBytes(used)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = AccentSoft,
                            maxLines = 1,
                        )
                    }
                }
            } else {
                ScreenHeader(
                    eyebrow = t(Str.appName),
                    title = t(Str.downloads),
                    subtitle = "${t(Str.downloadsUsed)}: ${formatBytes(used)}",
                    modifier = Modifier.padding(vertical = 2.dp),
                )
            }
        }
        item {
            Text(t(Str.downloadHint), style = MaterialTheme.typography.bodySmall, color = Muted)
        }

        // Batch controls bar (Pause All / Resume All / Clean Read / Delete All)
        if (tasks.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (hasRunning) {
                        SmallAction(
                            label = t(Str.pauseAll),
                            icon = Icons.Rounded.Pause,
                            onClick = { manager.pauseAll() },
                            modifier = Modifier.testTag("downloads_pause_all"),
                        )
                    }
                    if (hasPaused) {
                        SmallAction(
                            label = t(Str.resumeAll),
                            icon = Icons.Rounded.PlayArrow,
                            primary = true,
                            onClick = { manager.resumeAll() },
                            modifier = Modifier.testTag("downloads_resume_all"),
                        )
                    }
                    if (done.isNotEmpty()) {
                        SmallAction(
                            label = t(Str.deleteReadDownloads),
                            icon = Icons.Rounded.CleaningServices,
                            tint = Mint,
                            onClick = {
                                val removed = manager.deleteRead { src, mId, chId ->
                                    store.isChapterRead(src, mId, chId)
                                }
                                Toast.makeText(
                                    context,
                                    if (removed > 0) "$removed $cleanedMsg" else nothingToCleanMsg,
                                    Toast.LENGTH_SHORT,
                                ).show()
                            },
                            modifier = Modifier.testTag("downloads_clean_read"),
                        )
                        SmallAction(
                            label = t(Str.deleteAllDownloads),
                            icon = Icons.Rounded.DeleteOutline,
                            tint = Color(0xFFFF8FA3),
                            onClick = { confirmDeleteAll = true },
                        )
                    }
                }
            }
        }

        if (tasks.isEmpty()) {
            item {
                GlassPanel(padding = PaddingValues(4.dp)) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 34.dp, horizontal = 14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        IconTile(Icons.Rounded.CloudDownload, AccentSoft, 56.dp)
                        Spacer(Modifier.height(12.dp))
                        Text(t(Str.downloadsEmpty), style = MaterialTheme.typography.titleMedium, color = Ink)
                        Spacer(Modifier.height(4.dp))
                        Text(t(Str.downloadsEmptyBody), style = MaterialTheme.typography.bodySmall, color = Muted)
                    }
                }
            }
        }
        if (active.isNotEmpty()) {
            item {
                Text(
                    text = "${t(Str.activeDownloads)} (${active.size})",
                    style = MaterialTheme.typography.titleSmall,
                    color = Ink,
                )
            }
            items(active, key = { it.id }) { task ->
                Box(Modifier.staggeredReveal(index = active.indexOf(task).coerceAtMost(5), offsetDp = 14f)) {
                    DownloadRow(
                        task = task,
                        onPause = { manager.pause(task.id) },
                        onResume = { manager.resume(task.id) },
                        onRetry = { manager.retry(task.id) },
                        onCancel = { manager.cancel(task.id) },
                        onDelete = { manager.delete(task.id) },
                        onRead = {},
                    )
                }
            }
        }
        if (groupedDone.isNotEmpty()) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "${t(Str.finishedDownloads)} (${done.size})",
                        style = MaterialTheme.typography.titleSmall,
                        color = Ink,
                        modifier = Modifier.weight(1f),
                    )
                    SmallAction(label = t(Str.clearCompleted), onClick = { manager.clearCompleted() })
                }
            }
            items(groupedDone, key = { "grp:${it.key}" }) { group ->
                val expanded = expandedMap[group.key] ?: (groupedDone.size == 1)
                val readInGroup = group.chapters.count {
                    store.isChapterRead(it.sourceId, it.mangaId, it.chapterId)
                }
                SeriesDownloadCard(
                    group = group,
                    readCount = readInGroup,
                    expanded = expanded,
                    onToggle = { expandedMap[group.key] = !expanded },
                    onDeleteSeries = { confirmDeleteSeries = group },
                    isChapterRead = { ch -> store.isChapterRead(ch.sourceId, ch.mangaId, ch.chapterId) },
                    onRead = { task ->
                        store.markChapterRead(task.sourceId, task.mangaId, task.chapterId)
                        onOpenReader(
                            ReaderRequest(
                                path = manager.readableDir(task),
                                kind = ComicKind.FOLDER,
                                title = "${task.title} · ${task.chapterLabel}",
                            )
                        )
                    },
                    onDeleteChapter = { task -> manager.delete(task.id) },
                )
            }
        }
    }

    if (confirmDeleteAll) {
        AlertDialog(
            onDismissRequest = { confirmDeleteAll = false },
            containerColor = Surface1,
            title = { Text(t(Str.deleteAllDownloads), color = Ink) },
            text = { Text(t(Str.confirmDeleteAll), color = Ink.copy(alpha = 0.85f)) },
            confirmButton = {
                TextButton(onClick = {
                    manager.deleteAll()
                    confirmDeleteAll = false
                }) { Text(t(Str.delete), color = AccentSoft) }
            },
            dismissButton = {
                TextButton(onClick = { confirmDeleteAll = false }) { Text(t(Str.cancel), color = Muted) }
            },
        )
    }

    confirmDeleteSeries?.let { target ->
        AlertDialog(
            onDismissRequest = { confirmDeleteSeries = null },
            containerColor = Surface1,
            title = { Text(t(Str.deleteSeriesDownloads), color = Ink) },
            text = {
                Text(
                    text = "${target.title} (${target.chapters.size} ${t(Str.chaptersWord)} · ${formatBytes(target.totalBytes)})",
                    color = Ink.copy(alpha = 0.85f),
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    manager.deleteSeries(target.sourceId, target.mangaId)
                    confirmDeleteSeries = null
                }) { Text(t(Str.delete), color = Color(0xFFFF8FA3)) }
            },
            dismissButton = {
                TextButton(onClick = { confirmDeleteSeries = null }) { Text(t(Str.cancel), color = Muted) }
            },
        )
    }
}

@Composable
private fun SeriesDownloadCard(
    group: DownloadSeriesGroup,
    readCount: Int,
    expanded: Boolean,
    onToggle: () -> Unit,
    onDeleteSeries: () -> Unit,
    isChapterRead: (DownloadTask) -> Boolean,
    onRead: (DownloadTask) -> Unit,
    onDeleteChapter: (DownloadTask) -> Unit,
) {
    GlassPanel(padding = PaddingValues(12.dp)) {
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .pressable(onClick = onToggle, scaleDown = 0.98f),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .width(52.dp)
                        .height(72.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .border(1.dp, Line, RoundedCornerShape(12.dp)),
                ) {
                    RemoteImage(
                        url = group.coverUrl,
                        sourceId = group.sourceId,
                        modifier = Modifier.fillMaxSize(),
                        reqW = 240,
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = group.title,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = Ink,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${group.chapters.size} ${t(Str.chaptersWord)} · ${formatBytes(group.totalBytes)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = Ice,
                        maxLines = 1,
                    )
                    if (readCount > 0) {
                        Text(
                            text = "$readCount / ${group.chapters.size} ${t(Str.chapterRead)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Mint,
                            maxLines = 1,
                        )
                    }
                }
                IconButton(onClick = onDeleteSeries) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = t(Str.deleteSeriesDownloads),
                        tint = Color(0xFFFF8FA3),
                        modifier = Modifier.size(20.dp),
                    )
                }
                Icon(
                    imageVector = if (expanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                    contentDescription = null,
                    tint = AccentSoft,
                    modifier = Modifier.size(22.dp),
                )
            }
            AnimatedVisibility(visible = expanded) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    group.chapters.forEach { task ->
                        val read = isChapterRead(task)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .alpha(if (read) 0.72f else 1f)
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color.White.copy(alpha = 0.045f))
                                .border(1.dp, if (read) Mint.copy(alpha = 0.25f) else Line, RoundedCornerShape(14.dp))
                                .pressable(onClick = { onRead(task) }, scaleDown = 0.98f)
                                .padding(horizontal = 11.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            if (read) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = t(Str.chapterRead), tint = Mint, modifier = Modifier.size(16.dp))
                            }
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = task.chapterLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Ink,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = formatBytes(task.bytes) + if (task.totalPages > 0) " · ${task.totalPages} ${t(Str.weeklyPages)}" else "",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Muted,
                                    maxLines = 1,
                                )
                            }
                            SmallAction(
                                label = t(Str.readDownloaded),
                                icon = Icons.Rounded.DownloadDone,
                                primary = true,
                                onClick = { onRead(task) },
                            )
                            IconButton(onClick = { onDeleteChapter(task) }) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = t(Str.delete),
                                    tint = Color(0xFFFF8FA3),
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DownloadRow(
    task: DownloadTask,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onRetry: () -> Unit,
    onCancel: () -> Unit,
    onDelete: () -> Unit,
    onRead: () -> Unit,
) {
    GlassPanel(padding = PaddingValues(12.dp)) {
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .width(52.dp)
                        .height(72.dp)
                        .clip(RoundedCornerShape(12.dp)),
                ) {
                    RemoteImage(
                        url = task.coverUrl,
                        sourceId = task.sourceId,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = task.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = Ink,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = task.chapterLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = AccentSoft,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(4.dp))
                    val statusColor = when (task.status) {
                        DownloadStatus.DONE -> Ice
                        DownloadStatus.FAILED -> Color(0xFFFF8FA3)
                        DownloadStatus.PAUSED -> Amber
                        else -> AccentSoft
                    }
                    Text(
                        text = statusLabel(task) + if (task.totalPages > 0) " · ${task.donePages}/${task.totalPages}" else "",
                        style = MaterialTheme.typography.labelSmall,
                        color = statusColor,
                        maxLines = 1,
                    )
                }
            }
            if (task.status == DownloadStatus.DOWNLOADING || task.status == DownloadStatus.PAUSED || task.status == DownloadStatus.QUEUED) {
                val animatedProgress by animateFloatAsState(
                    targetValue = task.progress.coerceIn(0f, 1f),
                    animationSpec = tween(durationMillis = 380, easing = FastOutSlowInEasing),
                    label = "dlProgress",
                )
                LinearProgressIndicator(
                    progress = { animatedProgress },
                    modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(50)),
                    color = AccentSoft,
                    trackColor = Color.White.copy(alpha = 0.09f),
                    drawStopIndicator = {},
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                val meta = buildString {
                    append(formatBytes(task.bytes))
                    if (task.speedBps > 0L) append(" · ${formatBytes(task.speedBps)}/s")
                    val eta = etaText(task)
                    if (eta.isNotEmpty()) append(" · $eta")
                }
                Text(
                    text = meta,
                    style = MaterialTheme.typography.labelSmall,
                    color = Muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                when (task.status) {
                    DownloadStatus.DOWNLOADING, DownloadStatus.QUEUED -> {
                        SmallAction(t(Str.pause), onPause, icon = Icons.Rounded.Pause)
                        SmallAction(t(Str.cancelDownload), onCancel, tint = Color(0xFFFF8FA3))
                    }
                    DownloadStatus.PAUSED -> {
                        SmallAction(t(Str.resume), onResume, icon = Icons.Rounded.PlayArrow, primary = true)
                        SmallAction(t(Str.deleteDownload), onDelete, tint = Color(0xFFFF8FA3))
                    }
                    DownloadStatus.FAILED -> {
                        SmallAction(t(Str.retryDownload), onRetry, icon = Icons.Rounded.Refresh, primary = true)
                        SmallAction(t(Str.cancelDownload), onCancel, tint = Color(0xFFFF8FA3))
                    }
                    DownloadStatus.DONE -> {
                        SmallAction(t(Str.readDownloaded), onRead, icon = Icons.Rounded.DownloadDone, primary = true)
                        SmallAction(t(Str.delete), onDelete, icon = Icons.Rounded.DeleteOutline, tint = Color(0xFFFF8FA3))
                    }
                    else -> {}
                }
            }
        }
    }
}

@Composable
private fun SmallAction(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    primary: Boolean = false,
    tint: Color = Ink,
) {
    val shape = RoundedCornerShape(50)
    Row(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(shape)
            .then(
                if (primary) Modifier.background(Brush.linearGradient(listOf(AccentDeep, Accent, AccentSoft)))
                else Modifier.background(Color.White.copy(alpha = 0.08f))
            )
            .border(1.dp, if (primary) Color.White.copy(alpha = 0.22f) else Line, shape)
            .pressable(onClick = onClick, scaleDown = 0.94f)
            .padding(horizontal = 10.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(icon, null, tint = if (primary) Color.White else tint, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(4.dp))
        }
        Text(
            text = label,
            color = if (primary) Color.White else tint,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            maxLines = 1,
        )
    }
}
