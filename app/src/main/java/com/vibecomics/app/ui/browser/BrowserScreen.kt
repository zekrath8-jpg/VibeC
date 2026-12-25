package com.vibecomics.app.ui.browser

import android.graphics.Bitmap
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CollectionsBookmark
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.InsertDriveFile
import androidx.compose.material.icons.rounded.LibraryAdd
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SelectAll
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Sort
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.ViewList
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.vibecomics.app.LocalApp
import com.vibecomics.app.core.ComicKind
import com.vibecomics.app.core.NaturalOrder
import com.vibecomics.app.core.SortMode
import com.vibecomics.app.core.Str
import com.vibecomics.app.core.StorageAccess
import com.vibecomics.app.core.comicKindForName
import com.vibecomics.app.core.formatBytes
import com.vibecomics.app.core.formatDate
import com.vibecomics.app.core.isImageName
import com.vibecomics.app.core.t
import com.vibecomics.app.data.ComicCollection
import com.vibecomics.app.data.PageCache
import com.vibecomics.app.ui.components.CoverThumb
import com.vibecomics.app.ui.components.EmptyState
import com.vibecomics.app.ui.components.GradientButton
import com.vibecomics.app.ui.components.GradientText
import com.vibecomics.app.ui.components.SelectChip
import com.vibecomics.app.ui.components.VibeConfirmDialog
import com.vibecomics.app.ui.components.VibeInputDialog
import com.vibecomics.app.ui.components.VibeSearchField
import com.vibecomics.app.ui.components.findActivity
import com.vibecomics.app.ui.components.pressable
import com.vibecomics.app.ui.theme.Accent
import com.vibecomics.app.ui.theme.AccentDeep
import com.vibecomics.app.ui.theme.AccentSoft
import com.vibecomics.app.ui.theme.Amber
import com.vibecomics.app.ui.theme.BrandGradient
import com.vibecomics.app.ui.theme.Danger
import com.vibecomics.app.ui.theme.Ink
import com.vibecomics.app.ui.theme.Line
import com.vibecomics.app.ui.theme.LineStrong
import com.vibecomics.app.ui.theme.Muted
import com.vibecomics.app.ui.theme.Surface1
import com.vibecomics.app.ui.theme.Surface2
import java.io.File
import kotlin.random.Random

private fun sortFiles(list: List<File>, mode: SortMode): List<File> {
    val folders = list.filter { it.isDirectory }
    val files = list.filter { !it.isDirectory }
    val asc = Comparator<File> { a, b -> NaturalOrder.compare(a.name, b.name) }
    val desc = Comparator<File> { a, b -> NaturalOrder.compare(b.name, a.name) }
    val sortedFolders = when (mode) {
        SortMode.NAME_DESC -> folders.sortedWith(desc)
        SortMode.DATE_NEW -> folders.sortedByDescending { it.lastModified() }
        SortMode.DATE_OLD -> folders.sortedBy { it.lastModified() }
        SortMode.SIZE_DESC -> folders.sortedWith(asc)
        SortMode.SIZE_ASC -> folders.sortedWith(asc)
        SortMode.NAME_ASC -> folders.sortedWith(asc)
    }
    val sortedFiles = when (mode) {
        SortMode.NAME_ASC -> files.sortedWith(asc)
        SortMode.NAME_DESC -> files.sortedWith(desc)
        SortMode.DATE_NEW -> files.sortedByDescending { it.lastModified() }
        SortMode.DATE_OLD -> files.sortedBy { it.lastModified() }
        SortMode.SIZE_DESC -> files.sortedByDescending { it.length() }
        SortMode.SIZE_ASC -> files.sortedBy { it.length() }
    }
    return sortedFolders + sortedFiles
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun BrowserScreen(
    onOpenReader: (String, ComicKind, Int?, String?) -> Unit,
    onGoSettings: () -> Unit,
    openFolderRequest: String? = null,
    onFolderRequestConsumed: () -> Unit = {},
    openCollectionRequest: String? = null,
    onCollectionRequestConsumed: () -> Unit = {},
) {
    val app = LocalApp.current
    val prefs = app.prefs
    val folders = app.folders
    val collections = app.collections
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

    val roots = remember { StorageAccess.roots(context) }
    val initialRoot = remember {
        val stored = folders.lastPath
        roots.firstOrNull { r -> stored == r.path || stored.startsWith(r.path.trimEnd('/') + "/") }?.path
            ?: roots.firstOrNull()?.path ?: ""
    }
    val initialPath = remember {
        val stored = folders.lastPath
        if (stored.isNotEmpty() && File(stored).isDirectory && roots.any { stored == it.path || stored.startsWith(it.path.trimEnd('/') + "/") }) stored else initialRoot
    }
    var rootPath by rememberSaveable { mutableStateOf(initialRoot) }
    var path by rememberSaveable { mutableStateOf(initialPath) }
    var activeCollectionId by rememberSaveable { mutableStateOf<String?>(null) }
    var searchOpen by rememberSaveable { mutableStateOf(false) }
    var query by rememberSaveable { mutableStateOf("") }
    var sortMenu by remember { mutableStateOf(false) }
    var moreMenu by remember { mutableStateOf(false) }
    var showNewFolder by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<File?>(null) }
    var deleteTargets by remember { mutableStateOf<List<File>>(emptyList()) }
    var selected by remember { mutableStateOf(setOf<String>()) }
    var version by remember { mutableIntStateOf(0) }

    // Collection dialogs
    var showNewCollection by remember { mutableStateOf(false) }
    var addSelectedAfterCreate by remember { mutableStateOf(false) }
    var pickCollectionForSelection by remember { mutableStateOf(false) }
    var renameCollectionTarget by remember { mutableStateOf<ComicCollection?>(null) }
    var deleteCollectionTarget by remember { mutableStateOf<ComicCollection?>(null) }

    val grid = prefs.browserGrid
    val sort = prefs.browserSort

    val dir = remember(path) { File(path) }
    val dirSnapshot by produceState(
        initialValue = emptyList<File>() to 0,
        path, sort, version,
    ) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                val entries = dir.listFiles().orEmpty()
                val items = entries.filter { f ->
                    f.isDirectory || (f.isFile && comicKindForName(f.name) != null)
                }.let { sortFiles(it, sort) }
                val imgs = entries.count { it.isFile && isImageName(it.name) }
                items to imgs
            }.getOrDefault(emptyList<File>() to 0)
        }
    }
    val allItems = dirSnapshot.first
    val shown = remember(allItems, query) {
        if (query.isBlank()) allItems else allItems.filter {
            it.name.contains(query.trim(), ignoreCase = true)
        }
    }
    val imageCount = dirSnapshot.second
    val selectionMode = selected.isNotEmpty()

    fun toast(message: String) {
        Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
    }
    val failedMsg = t(Str.failed)
    val deletedMsg = t(Str.deleted)
    val pinnedMsg = t(Str.pinnedToast)
    val unpinnedMsg = t(Str.unpinnedToast)
    val removedMsg = t(Str.removedFromCollection)
    val addedMsg = t(Str.addedToCollection)
    val alreadyMsg = t(Str.alreadyInCollection)
    val createdMsg = t(Str.collectionCreated)
    val historyClearedMsg = t(Str.historyCleared)

    fun navigate(target: String) {
        path = target
        val matchedRoot = roots.firstOrNull { r -> target == r.path || target.startsWith(r.path.trimEnd('/') + "/") }
        if (matchedRoot != null) rootPath = matchedRoot.path
        activeCollectionId = null
        query = ""
        selected = emptySet()
        searchOpen = false
        folders.visit(target)
    }

    fun openFile(file: File) {
        val kind = comicKindForName(file.name) ?: return
        if (kind == ComicKind.IMAGE) {
            onOpenReader(file.parent ?: path, ComicKind.FOLDER, null, file.name)
        } else {
            onOpenReader(file.absolutePath, kind, null, null)
        }
    }

    fun toggleSelect(file: File) {
        val key = file.absolutePath
        selected = if (selected.contains(key)) selected - key else selected + key
    }

    fun openRandom() {
        val pool = allItems.filter { it.isFile && comicKindForName(it.name) != null }
        if (pool.isEmpty()) {
            toast(failedMsg)
            return
        }
        openFile(pool[Random.nextInt(pool.size)])
    }

    val activeCollection = activeCollectionId?.let { collections.find(it) }
    val collectionFiles = remember(activeCollection?.items, version) {
        activeCollection?.items?.map { File(it) }?.filter { it.exists() } ?: emptyList()
    }

    LaunchedEffect(Unit) { folders.visit(path) }

    BackHandler(enabled = selectionMode || activeCollection != null) {
        if (selectionMode) selected = emptySet() else activeCollectionId = null
    }

    LaunchedEffect(openFolderRequest) {
        val req = openFolderRequest ?: return@LaunchedEffect
        if (File(req).isDirectory) navigate(req)
        onFolderRequestConsumed()
    }

    LaunchedEffect(openCollectionRequest) {
        val req = openCollectionRequest ?: return@LaunchedEffect
        if (collections.find(req) != null) {
            activeCollectionId = req
            selected = emptySet()
            searchOpen = false
        }
        onCollectionRequestConsumed()
    }

    fun deleteTargetsInternal(targets: List<File>) {
        var ok = true
        targets.forEach { target ->
            val deleted = runCatching {
                if (target.isDirectory) target.deleteRecursively() else target.delete()
            }.getOrDefault(false)
            if (!deleted) ok = false
            app.library.items.toList().forEach { entry ->
                if (entry.path == target.absolutePath || entry.path.startsWith(target.absolutePath + "/")) {
                    app.library.remove(entry.path)
                    app.bookmarks.clearComic(entry.path)
                }
            }
            collections.removePath(target.absolutePath)
            folders.remove(target.absolutePath)
        }
        if (activeCollection == null && dir.exists()) folders.visit(path)
        PageCache.clear()
        version++
        toast(if (ok) deletedMsg else failedMsg)
    }

    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        // ---------- Top bar ----------
        if (selectionMode) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BarIcon(Icons.Rounded.Close, t(Str.cancelSelection)) { selected = emptySet() }
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "${selected.size}",
                    style = MaterialTheme.typography.titleLarge,
                    color = Ink,
                    modifier = Modifier.weight(1f),
                )
                BarIcon(Icons.Rounded.SelectAll, t(Str.selectAll)) {
                    selected = allItems.map { it.absolutePath }.toSet()
                }
            }
        } else if (activeCollection != null) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BarIcon(Icons.AutoMirrored.Rounded.ArrowBack, t(Str.backToFiles)) {
                    activeCollectionId = null
                }
                Spacer(Modifier.width(4.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = activeCollection.name,
                        style = MaterialTheme.typography.titleLarge,
                        color = Ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${collectionFiles.size} ${t(Str.itemsUnit)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = Muted,
                    )
                }
                var colMenu by remember(activeCollection.id) { mutableStateOf(false) }
                Box {
                    BarIcon(Icons.Rounded.MoreVert, t(Str.moreActions)) { colMenu = true }
                    DropdownMenu(expanded = colMenu, onDismissRequest = { colMenu = false }, containerColor = Surface2) {
                        DropdownMenuItem(
                            text = { Text(t(Str.renameCollection)) },
                            leadingIcon = { Icon(Icons.Rounded.Edit, null) },
                            onClick = {
                                colMenu = false
                                renameCollectionTarget = activeCollection
                            },
                        )
                        DropdownMenuItem(
                            text = { Text(t(Str.deleteCollection), color = Danger) },
                            leadingIcon = { Icon(Icons.Rounded.DeleteOutline, null, tint = Danger) },
                            onClick = {
                                colMenu = false
                                deleteCollectionTarget = activeCollection
                            },
                        )
                    }
                }
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Column(Modifier.weight(1f).padding(end = 4.dp)) {
                    GradientText(
                        text = when {
                            path == rootPath -> t(roots.firstOrNull { it.path == rootPath }?.label ?: Str.files)
                            else -> dir.name.ifEmpty { t(Str.files) }
                        },
                        size = 24,
                        style = MaterialTheme.typography.titleLarge,
                    )
                    Text(
                        text = path.removePrefix(rootPath).trimStart('/').ifEmpty { t(Str.files) },
                        style = MaterialTheme.typography.bodySmall,
                        color = Muted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                BarIcon(
                    icon = if (searchOpen) Icons.Rounded.Close else Icons.Rounded.Search,
                    description = t(Str.searchFiles),
                ) {
                    searchOpen = !searchOpen
                    if (!searchOpen) query = ""
                }
                Box {
                    BarIcon(Icons.Rounded.Sort, t(Str.sortBy)) { sortMenu = true }
                    SortMenu(expanded = sortMenu, current = sort, onDismiss = { sortMenu = false }, onSelect = {
                        prefs.setBrowserSort(it)
                        sortMenu = false
                    })
                }
                Box {
                    BarIcon(Icons.Rounded.MoreVert, t(Str.moreActions)) { moreMenu = true }
                    DropdownMenu(expanded = moreMenu, onDismissRequest = { moreMenu = false }, containerColor = Surface2) {
                        DropdownMenuItem(
                            text = { Text(t(Str.newFolder)) },
                            leadingIcon = { Icon(Icons.Rounded.CreateNewFolder, null) },
                            onClick = {
                                moreMenu = false
                                showNewFolder = true
                            },
                        )
                        DropdownMenuItem(
                            text = { Text(t(Str.randomPick)) },
                            leadingIcon = { Icon(Icons.Rounded.Shuffle, null) },
                            onClick = {
                                moreMenu = false
                                openRandom()
                            },
                        )
                        DropdownMenuItem(
                            text = { Text(t(if (grid) Str.listView else Str.gridView)) },
                            leadingIcon = { Icon(if (grid) Icons.Rounded.ViewList else Icons.Rounded.GridView, null) },
                            onClick = {
                                moreMenu = false
                                prefs.setBrowserGrid(!grid)
                            },
                        )
                        DropdownMenuItem(
                            text = { Text(t(Str.selectAll)) },
                            leadingIcon = { Icon(Icons.Rounded.SelectAll, null) },
                            onClick = {
                                moreMenu = false
                                selected = allItems.map { it.absolutePath }.toSet()
                            },
                        )
                        DropdownMenuItem(
                            text = { Text(t(Str.refresh)) },
                            leadingIcon = { Icon(Icons.Rounded.Refresh, null) },
                            onClick = {
                                moreMenu = false
                                version++
                            },
                        )
                        DropdownMenuItem(
                            text = { Text(t(Str.openSettings)) },
                            leadingIcon = { Icon(Icons.Rounded.Tune, null) },
                            onClick = {
                                moreMenu = false
                                onGoSettings()
                            },
                        )
                    }
                }
            }
        }

        // ---------- Collection view body ----------
        if (activeCollection != null && !selectionMode) {
            if (collectionFiles.isEmpty()) {
                Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                    EmptyState(
                        icon = Icons.Rounded.CollectionsBookmark,
                        title = t(Str.collectionEmpty),
                        body = t(Str.collectionEmptyBody),
                        actions = { GradientButton(t(Str.files), { activeCollectionId = null }, icon = Icons.Rounded.FolderOpen) },
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 120.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(collectionFiles, key = { it.absolutePath }) { file ->
                        val kind = comicKindForName(file.name)
                        ListRow(
                            file = file,
                            selected = false,
                            selectionMode = false,
                            onClick = {
                                if (file.isDirectory) {
                                    navigate(file.absolutePath)
                                } else {
                                    openFile(file)
                                }
                            },
                            onLongClick = { },
                            trailingRemove = {
                                collections.removeItem(activeCollection.id, file.absolutePath)
                                toast(removedMsg)
                            },
                        )
                    }
                }
            }
            Dialogs(
                showNewFolder = showNewFolder,
                onDismissNewFolder = { showNewFolder = false },
                dir = dir,
                version = version,
                onVersion = { version++ },
                renameTarget = renameTarget,
                onDismissRename = { renameTarget = null },
                deleteTargets = deleteTargets,
                onDismissDelete = { deleteTargets = emptyList() },
                onDeleteTargets = { targets ->
                    deleteTargets = emptyList()
                    selected = emptySet()
                    deleteTargetsInternal(targets)
                },
                collections = collections.collections.toList(),
                showPicker = pickCollectionForSelection,
                onDismissPicker = { pickCollectionForSelection = false },
                onPickCollection = { c ->
                    val added = collections.addItems(c.id, selected)
                    toast(if (added > 0) addedMsg else alreadyMsg)
                    pickCollectionForSelection = false
                    selected = emptySet()
                },
                onNewFromPicker = {
                    pickCollectionForSelection = false
                    addSelectedAfterCreate = true
                    showNewCollection = true
                },
                showNewCollection = showNewCollection,
                onDismissNewCollection = { showNewCollection = false },
                onCreateCollection = { name ->
                    val c = collections.create(name)
                    if (addSelectedAfterCreate) {
                        val added = collections.addItems(c.id, selected)
                        toast(if (added > 0) addedMsg else createdMsg)
                        selected = emptySet()
                    } else {
                        toast(createdMsg)
                    }
                    addSelectedAfterCreate = false
                    showNewCollection = false
                },
                renameCollectionTarget = renameCollectionTarget,
                onDismissRenameCollection = { renameCollectionTarget = null },
                onRenameCollection = { c, name ->
                    collections.rename(c.id, name)
                    renameCollectionTarget = null
                },
                deleteCollectionTarget = deleteCollectionTarget,
                onDismissDeleteCollection = { deleteCollectionTarget = null },
                onDeleteCollection = { c ->
                    collections.delete(c.id)
                    if (activeCollectionId == c.id) activeCollectionId = null
                    deleteCollectionTarget = null
                },
            )
            return@Column
        }

        // ---------- Breadcrumbs / roots ----------
        if (!selectionMode) {
            val rootLabelText = roots.firstOrNull { it.path == rootPath }?.label?.let { t(it) } ?: "/"
            val crumbs = remember(path, rootPath, rootLabelText) {
                val list = ArrayList<Pair<String, String>>()
                if (rootPath.isNotEmpty()) {
                    list.add(rootLabelText to rootPath)
                    val rel = path.removePrefix(rootPath).trimStart('/')
                    if (rel.isNotEmpty()) {
                        var acc = rootPath
                        rel.split('/').forEach { seg ->
                            acc = "$acc/$seg"
                            list.add(seg to acc)
                        }
                    }
                }
                list
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (path != rootPath && path.isNotEmpty()) {
                    SelectChip(
                        text = t(Str.files),
                        selected = false,
                        onClick = { navigate(File(path).parent ?: rootPath) },
                        icon = Icons.Rounded.ArrowUpward,
                    )
                }
                if (path.isNotEmpty()) {
                    val pinned = folders.isPinned(path)
                    SelectChip(
                        text = t(if (pinned) Str.unpinFolder else Str.pinFolder),
                        selected = pinned,
                        onClick = {
                            val nowPinned = folders.togglePin(path)
                            toast(if (nowPinned) pinnedMsg else unpinnedMsg)
                        },
                        icon = if (pinned) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                    )
                }
                if (roots.size > 1) {
                    roots.forEach { root ->
                        SelectChip(
                            text = t(root.label),
                            selected = rootPath == root.path,
                            onClick = { navigate(root.path) },
                        )
                    }
                }
                crumbs.forEachIndexed { index, (label, full) ->
                    val isLast = index == crumbs.lastIndex
                    SelectChip(
                        text = label,
                        selected = isLast,
                        onClick = { navigate(full) },
                    )
                }
            }
        }

        // ---------- Quick access: pinned + recent folders ----------
        if (!selectionMode && !searchOpen) {
            val pinnedPaths = folders.pinned.toList()
            val recentPaths = folders.recent.toList().filter { it != path && !pinnedPaths.contains(it) }.take(8)
            if (pinnedPaths.isNotEmpty() || recentPaths.isNotEmpty()) {
                Column(Modifier.padding(bottom = 2.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(start = 18.dp, end = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Rounded.History, null, tint = Muted, modifier = Modifier.size(13.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(t(Str.quickAccess), style = MaterialTheme.typography.labelSmall, color = Muted, modifier = Modifier.weight(1f))
                        if (folders.recent.isNotEmpty()) {
                            Text(
                                text = t(Str.clearHistory),
                                style = MaterialTheme.typography.labelSmall,
                                color = AccentSoft,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .clickable {
                                        folders.clearRecent()
                                        toast(historyClearedMsg)
                                    }
                                    .padding(horizontal = 8.dp, vertical = 5.dp),
                            )
                        }
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        pinnedPaths.forEach { p ->
                            SelectChip(
                                text = File(p).name.ifEmpty { p },
                                selected = false,
                                onClick = { navigate(p) },
                                icon = Icons.Rounded.Star,
                            )
                        }
                        recentPaths.forEach { p ->
                            SelectChip(
                                text = File(p).name.ifEmpty { p },
                                selected = false,
                                onClick = { navigate(p) },
                                icon = Icons.Rounded.History,
                            )
                        }
                    }
                }
            }
            // Collections chips
            Column(Modifier.padding(bottom = 2.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(start = 18.dp, end = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.CollectionsBookmark, null, tint = Muted, modifier = Modifier.size(13.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(t(Str.collections), style = MaterialTheme.typography.labelSmall, color = Muted)
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SelectChip(
                        text = t(Str.newCollection),
                        selected = false,
                        onClick = {
                            addSelectedAfterCreate = false
                            showNewCollection = true
                        },
                        icon = Icons.Rounded.Add,
                    )
                    collections.collections.forEach { c ->
                        SelectChip(
                            text = "${c.name} · ${c.items.size}",
                            selected = activeCollectionId == c.id,
                            onClick = {
                                activeCollectionId = c.id
                                selected = emptySet()
                                searchOpen = false
                            },
                            icon = Icons.Rounded.CollectionsBookmark,
                        )
                    }
                }
            }
        }

        if (searchOpen && !selectionMode) {
            VibeSearchField(
                value = query,
                onValueChange = { query = it },
                placeholder = t(Str.searchFiles),
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
            )
        }

        // ---------- Body ----------
        if (!hasAccess) {
            Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                EmptyState(
                    icon = Icons.Rounded.FolderOpen,
                    title = t(Str.storageNeededTitle),
                    body = t(Str.storageNeededBody),
                    actions = {
                        GradientButton(
                            text = t(Str.allow),
                            onClick = { activity?.let { StorageAccess.request(it) } },
                            icon = Icons.Rounded.FolderOpen,
                        )
                    },
                )
            }
        } else if (!dir.exists() || !dir.isDirectory) {
            Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                EmptyState(
                    icon = Icons.Rounded.FolderOpen,
                    title = t(Str.folderEmpty),
                    body = "",
                    actions = {
                        if (rootPath.isNotEmpty()) {
                            GradientButton(t(Str.files), { navigate(rootPath) }, icon = Icons.Rounded.FolderOpen)
                        }
                    },
                )
            }
        } else if (grid) {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 112.dp),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 120.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (imageCount > 0 && query.isBlank() && !selectionMode) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        ReadFolderCard(count = imageCount, onClick = { onOpenReader(path, ComicKind.FOLDER, 0, null) })
                    }
                }
                if (shown.isEmpty()) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        EmptyState(
                            icon = Icons.Rounded.Folder,
                            title = if (query.isNotBlank()) t(Str.noResults) else t(Str.folderEmpty),
                            body = "",
                        )
                    }
                }
                items(shown, key = { it.absolutePath }) { file ->
                    val key = file.absolutePath
                    GridItem(
                        file = file,
                        selected = selected.contains(key),
                        selectionMode = selectionMode,
                        onClick = {
                            if (selectionMode) toggleSelect(file)
                            else if (file.isDirectory) navigate(file.absolutePath)
                            else openFile(file)
                        },
                        onLongClick = { toggleSelect(file) },
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 120.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (imageCount > 0 && query.isBlank() && !selectionMode) {
                    item { ReadFolderCard(count = imageCount, onClick = { onOpenReader(path, ComicKind.FOLDER, 0, null) }) }
                }
                if (shown.isEmpty()) {
                    item {
                        EmptyState(
                            icon = Icons.Rounded.Folder,
                            title = if (query.isNotBlank()) t(Str.noResults) else t(Str.folderEmpty),
                            body = "",
                        )
                    }
                }
                items(shown, key = { it.absolutePath }) { file ->
                    val key = file.absolutePath
                    ListRow(
                        file = file,
                        selected = selected.contains(key),
                        selectionMode = selectionMode,
                        onClick = {
                            if (selectionMode) toggleSelect(file)
                            else if (file.isDirectory) navigate(file.absolutePath)
                            else openFile(file)
                        },
                        onLongClick = { toggleSelect(file) },
                    )
                }
            }
        }
    }

    // ---------- Selection action bar ----------
    if (selectionMode) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
            val targets = selected.mapNotNull { key -> allItems.firstOrNull { it.absolutePath == key } }
            Row(
                modifier = Modifier
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(28.dp))
                    .background(Brush.verticalGradient(listOf(Color(0xFA14141F), Color(0xFA08080F))))
                    .border(1.dp, Brush.linearGradient(listOf(Accent.copy(alpha = 0.45f), LineStrong, Line)), RoundedCornerShape(28.dp))
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier
                        .pressable(onClick = { pickCollectionForSelection = true }, scaleDown = 0.94f)
                        .clip(RoundedCornerShape(50))
                        .background(Brush.linearGradient(listOf(AccentDeep, Accent)))
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.LibraryAdd, null, tint = Color.White, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(t(Str.addToCollection), color = Color.White, style = MaterialTheme.typography.labelMedium)
                }
                if (targets.size == 1) {
                    ActionBarButton(Icons.Rounded.Edit, t(Str.rename)) {
                        renameTarget = targets.first()
                        selected = emptySet()
                    }
                }
                ActionBarButton(Icons.Rounded.DeleteOutline, t(Str.delete), tint = Danger) {
                    deleteTargets = targets
                }
            }
        }
    }

    // ---------- Dialogs ----------
    if (activeCollection != null) return
    Dialogs(
        showNewFolder = showNewFolder,
        onDismissNewFolder = { showNewFolder = false },
        dir = dir,
        version = version,
        onVersion = { version++ },
        renameTarget = renameTarget,
        onDismissRename = { renameTarget = null },
        deleteTargets = deleteTargets,
        onDismissDelete = { deleteTargets = emptyList() },
        onDeleteTargets = { targets ->
            deleteTargets = emptyList()
            selected = emptySet()
            deleteTargetsInternal(targets)
        },
        collections = collections.collections.toList(),
        showPicker = pickCollectionForSelection,
        onDismissPicker = { pickCollectionForSelection = false },
        onPickCollection = { c ->
            val added = collections.addItems(c.id, selected)
            toast(if (added > 0) addedMsg else alreadyMsg)
            pickCollectionForSelection = false
            selected = emptySet()
        },
        onNewFromPicker = {
            pickCollectionForSelection = false
            addSelectedAfterCreate = true
            showNewCollection = true
        },
        showNewCollection = showNewCollection,
        onDismissNewCollection = { showNewCollection = false },
        onCreateCollection = { name ->
            val c = collections.create(name)
            if (addSelectedAfterCreate) {
                val added = collections.addItems(c.id, selected)
                toast(if (added > 0) addedMsg else createdMsg)
                selected = emptySet()
            } else {
                toast(createdMsg)
            }
            addSelectedAfterCreate = false
            showNewCollection = false
        },
        renameCollectionTarget = renameCollectionTarget,
        onDismissRenameCollection = { renameCollectionTarget = null },
        onRenameCollection = { c, name ->
            collections.rename(c.id, name)
            renameCollectionTarget = null
        },
        deleteCollectionTarget = deleteCollectionTarget,
        onDismissDeleteCollection = { deleteCollectionTarget = null },
        onDeleteCollection = { c ->
            collections.delete(c.id)
            if (activeCollectionId == c.id) activeCollectionId = null
            deleteCollectionTarget = null
        },
    )
}

@Composable
private fun Dialogs(
    showNewFolder: Boolean,
    onDismissNewFolder: () -> Unit,
    dir: File,
    version: Int,
    onVersion: () -> Unit,
    renameTarget: File?,
    onDismissRename: () -> Unit,
    deleteTargets: List<File>,
    onDismissDelete: () -> Unit,
    onDeleteTargets: (List<File>) -> Unit,
    collections: List<ComicCollection>,
    showPicker: Boolean,
    onDismissPicker: () -> Unit,
    onPickCollection: (ComicCollection) -> Unit,
    onNewFromPicker: () -> Unit,
    showNewCollection: Boolean,
    onDismissNewCollection: () -> Unit,
    onCreateCollection: (String) -> Unit,
    renameCollectionTarget: ComicCollection?,
    onDismissRenameCollection: () -> Unit,
    onRenameCollection: (ComicCollection, String) -> Unit,
    deleteCollectionTarget: ComicCollection?,
    onDismissDeleteCollection: () -> Unit,
    onDeleteCollection: (ComicCollection) -> Unit,
) {
    val context = LocalContext.current
    fun toast(message: String) {
        Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
    }
    val msgFailed = t(Str.failed)
    val msgCreated = t(Str.folderCreated)
    val msgRenamed = t(Str.renamed)
    if (showNewFolder) {
        VibeInputDialog(
            title = t(Str.newFolder),
            hint = t(Str.newFolderHint),
            confirmLabel = t(Str.create),
            onConfirm = { name ->
                onDismissNewFolder()
                val target = File(dir, name)
                val ok = runCatching { target.mkdirs() }.getOrDefault(false)
                onVersion()
                toast(if (ok) msgCreated else msgFailed)
            },
            onDismiss = onDismissNewFolder,
        )
    }

    if (renameTarget != null) {
        VibeInputDialog(
            title = t(Str.rename),
            initial = renameTarget.name,
            hint = t(Str.renameHint),
            confirmLabel = t(Str.save),
            onConfirm = { name ->
                onDismissRename()
                val newFile = File(renameTarget.parentFile, name)
                if (newFile.exists()) {
                    toast(msgFailed)
                } else {
                    val ok = runCatching { renameTarget.renameTo(newFile) }.getOrDefault(false)
                    onVersion()
                    toast(if (ok) msgRenamed else msgFailed)
                }
            },
            onDismiss = onDismissRename,
        )
    }

    if (deleteTargets.isNotEmpty()) {
        VibeConfirmDialog(
            title = t(Str.deleteTitle),
            body = t(Str.deleteBody) + "\n\n" + deleteTargets.take(3).joinToString("\n") { it.name } +
                if (deleteTargets.size > 3) "\n…" else "",
            confirmLabel = t(Str.delete),
            danger = true,
            onConfirm = { onDeleteTargets(deleteTargets) },
            onDismiss = onDismissDelete,
        )
    }

    if (showPicker) {
        CollectionPickerDialog(
            collections = collections,
            onPick = onPickCollection,
            onNew = onNewFromPicker,
            onDismiss = onDismissPicker,
        )
    }

    if (showNewCollection) {
        VibeInputDialog(
            title = t(Str.newCollection),
            hint = t(Str.collectionName),
            confirmLabel = t(Str.create),
            onConfirm = { name -> onCreateCollection(name) },
            onDismiss = onDismissNewCollection,
        )
    }

    if (renameCollectionTarget != null) {
        VibeInputDialog(
            title = t(Str.renameCollection),
            initial = renameCollectionTarget.name,
            hint = t(Str.collectionName),
            confirmLabel = t(Str.save),
            onConfirm = { name -> onRenameCollection(renameCollectionTarget, name) },
            onDismiss = onDismissRenameCollection,
        )
    }

    if (deleteCollectionTarget != null) {
        VibeConfirmDialog(
            title = t(Str.deleteCollection),
            body = t(Str.deleteCollectionBody),
            confirmLabel = t(Str.delete),
            danger = true,
            onConfirm = { onDeleteCollection(deleteCollectionTarget) },
            onDismiss = onDismissDeleteCollection,
        )
    }
}

@Composable
private fun CollectionPickerDialog(
    collections: List<ComicCollection>,
    onPick: (ComicCollection) -> Unit,
    onNew: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Surface1,
        shape = RoundedCornerShape(30.dp),
        title = { Text(t(Str.chooseCollection), style = MaterialTheme.typography.titleLarge, color = Ink) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (collections.isEmpty()) {
                    Text(
                        text = t(Str.noCollections),
                        style = MaterialTheme.typography.bodyMedium,
                        color = Muted,
                        modifier = Modifier.padding(bottom = 4.dp),
                    )
                }
                collections.forEach { c ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color.White.copy(alpha = 0.05f))
                            .clickable { onPick(c) }
                            .padding(horizontal = 12.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Rounded.CollectionsBookmark, null, tint = AccentSoft, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = c.name,
                                style = MaterialTheme.typography.titleSmall,
                                color = Ink,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "${c.items.size} ${t(Str.itemsUnit)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Muted,
                            )
                        }
                        Icon(Icons.Rounded.Add, null, tint = Accent, modifier = Modifier.size(18.dp))
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(Accent.copy(alpha = 0.14f))
                        .border(1.dp, Accent.copy(alpha = 0.28f), RoundedCornerShape(16.dp))
                        .clickable(onClick = onNew)
                        .padding(horizontal = 12.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.Add, null, tint = AccentSoft, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(10.dp))
                    Text(t(Str.newCollection), style = MaterialTheme.typography.titleSmall, color = Ink)
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                colors = ButtonDefaults.textButtonColors(contentColor = Muted),
            ) { Text(t(Str.cancel)) }
        },
    )
}

@Composable
private fun BarIcon(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    description: String,
    tint: Color = Ink,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .pressable(onClick = onClick, scaleDown = 0.9f),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(13.dp))
                .background(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.09f), Color.White.copy(alpha = 0.03f))))
                .border(1.dp, LineStrong, RoundedCornerShape(13.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = description, tint = tint, modifier = Modifier.size(19.dp))
        }
    }
}

@Composable
private fun SortMenu(expanded: Boolean, current: SortMode, onDismiss: () -> Unit, onSelect: (SortMode) -> Unit) {
    val options = listOf(
        SortMode.NAME_ASC to Str.sortNameAsc,
        SortMode.NAME_DESC to Str.sortNameDesc,
        SortMode.DATE_NEW to Str.sortDateNew,
        SortMode.DATE_OLD to Str.sortDateOld,
        SortMode.SIZE_DESC to Str.sortSizeDesc,
        SortMode.SIZE_ASC to Str.sortSizeAsc,
    )
    DropdownMenu(expanded = expanded, onDismissRequest = onDismiss, containerColor = Surface2) {
        options.forEach { (mode, label) ->
            DropdownMenuItem(
                text = {
                    Text(
                        text = t(label),
                        color = if (mode == current) AccentSoft else Ink,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                },
                trailingIcon = {
                    if (mode == current) Icon(Icons.Rounded.CheckCircle, null, tint = Accent, modifier = Modifier.size(18.dp))
                },
                onClick = { onSelect(mode) },
            )
        }
    }
}

@Composable
private fun ReadFolderCard(count: Int, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .pressable(onClick = onClick, scaleDown = 0.98f)
            .clip(RoundedCornerShape(24.dp))
            .background(Brush.linearGradient(listOf(AccentDeep.copy(alpha = 0.45f), Color(0xFF0B0B16), Color(0xFF06060C))))
            .border(1.dp, Brush.linearGradient(listOf(AccentSoft.copy(alpha = 0.55f), LineStrong, Line)), RoundedCornerShape(24.dp))
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(46.dp)
                .clip(RoundedCornerShape(15.dp))
                .background(Brush.linearGradient(listOf(AccentDeep, Accent, AccentSoft)))
                .border(1.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(15.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Rounded.AutoStories, null, tint = Color.White, modifier = Modifier.size(23.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(t(Str.readFolder), style = MaterialTheme.typography.titleMedium, color = Ink)
            Text(
                text = "$count ${t(Str.imagesCount)} • ${t(Str.readFolderSub)}",
                style = MaterialTheme.typography.bodySmall,
                color = Muted,
            )
        }
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(Brush.linearGradient(listOf(AccentDeep, Accent)))
                .padding(horizontal = 15.dp, vertical = 9.dp),
        ) {
            Text(t(Str.resume), color = Color.White, style = MaterialTheme.typography.labelMedium)
        }
    }
}

@Composable
private fun FileThumb(file: File, kind: ComicKind?, modifier: Modifier = Modifier, corner: Dp = 16.dp) {
    val shape = RoundedCornerShape(corner)
    when {
        file.isDirectory -> Box(
            modifier = modifier
                .clip(shape)
                .background(Brush.linearGradient(listOf(Color(0xFF151933), Color(0xFF0A0A12))))
                .border(1.dp, Line, shape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Rounded.Folder, null, tint = AccentSoft, modifier = Modifier.size(32.dp))
        }
        kind == ComicKind.IMAGE -> {
            val bitmap by produceState<Bitmap?>(initialValue = null, file.absolutePath, file.lastModified()) {
                value = PageCache.coverFile(file)
            }
            Box(
                modifier = modifier.clip(shape).background(Surface2),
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
                    Icon(Icons.Rounded.InsertDriveFile, null, tint = Muted, modifier = Modifier.size(28.dp))
                }
            }
        }
        kind != null -> CoverThumb(file.absolutePath, kind, modifier, corner)
        else -> Box(
            modifier = modifier.clip(shape).background(Surface2),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Rounded.InsertDriveFile, null, tint = Muted, modifier = Modifier.size(28.dp))
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun GridItem(
    file: File,
    selected: Boolean,
    selectionMode: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    val kind = comicKindForName(file.name)
    val shape = RoundedCornerShape(20.dp)
    Box(
        modifier = Modifier
            .clip(shape)
            .background(
                if (selected) Brush.verticalGradient(listOf(Accent.copy(alpha = 0.26f), Accent.copy(alpha = 0.10f)))
                else Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.085f), Color.White.copy(alpha = 0.03f)))
            )
            .border(
                1.dp,
                if (selected) Accent else LineStrong,
                shape,
            )
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(7.dp),
    ) {
        Column(Modifier.fillMaxWidth()) {
            Box(Modifier.fillMaxWidth().aspectRatio(0.72f)) {
                FileThumb(file, kind, Modifier.fillMaxSize(), corner = 15.dp)
                val typeIcon = when {
                    file.isDirectory -> Icons.Rounded.FolderOpen
                    kind == ComicKind.PDF -> Icons.Rounded.PictureAsPdf
                    kind == ComicKind.ARCHIVE -> Icons.Rounded.AutoStories
                    else -> null
                }
                if (typeIcon != null) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(6.dp)
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.6f))
                            .border(1.dp, Line, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(typeIcon, null, tint = Color.White, modifier = Modifier.size(13.dp))
                    }
                }
                if (selectionMode) {
                    Icon(
                        imageVector = if (selected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                        contentDescription = null,
                        tint = if (selected) AccentSoft else Color.White,
                        modifier = Modifier.align(Alignment.TopStart).padding(6.dp).size(22.dp),
                    )
                } else {
                    val libEntry = LocalApp.current.library.items.firstOrNull { it.path == file.absolutePath }
                    if (libEntry != null) {
                        if (libEntry.completed) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(6.dp)
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(Accent)
                                    .border(1.dp, Color.White.copy(alpha = 0.25f), CircleShape),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = t(Str.finishedLabel), tint = Color.White, modifier = Modifier.size(14.dp))
                            }
                        } else if (libEntry.isInProgress) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(8.dp)
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(Amber)
                                    .border(1.dp, Color.Black.copy(alpha = 0.4f), CircleShape),
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(7.dp))
            Text(
                text = file.name,
                style = MaterialTheme.typography.bodyMedium,
                color = Ink,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 3.dp),
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = if (file.isDirectory) formatDate(file.lastModified())
                else "${formatBytes(file.length())} · ${formatDate(file.lastModified())}",
                style = MaterialTheme.typography.labelSmall,
                color = Muted,
                maxLines = 1,
                modifier = Modifier.padding(horizontal = 3.dp, vertical = 2.dp),
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ListRow(
    file: File,
    selected: Boolean,
    selectionMode: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    trailingRemove: (() -> Unit)? = null,
) {
    val kind = comicKindForName(file.name)
    val shape = RoundedCornerShape(20.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(
                if (selected) Brush.verticalGradient(listOf(Accent.copy(alpha = 0.26f), Accent.copy(alpha = 0.10f)))
                else Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.085f), Color.White.copy(alpha = 0.03f)))
            )
            .border(1.dp, if (selected) Accent else Line, shape)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (selectionMode) {
            Icon(
                imageVector = if (selected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                contentDescription = null,
                tint = if (selected) AccentSoft else Muted,
                modifier = Modifier.size(22.dp),
            )
            Spacer(Modifier.width(8.dp))
        }
        FileThumb(file, kind, Modifier.width(52.dp).height(68.dp), corner = 14.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = file.name,
                style = MaterialTheme.typography.titleSmall,
                color = Ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(3.dp))
            Text(
                text = if (file.isDirectory) t(Str.openFolder) + " · " + formatDate(file.lastModified())
                else "${formatBytes(file.length())} · ${formatDate(file.lastModified())}",
                style = MaterialTheme.typography.bodySmall,
                color = Muted,
                maxLines = 1,
            )
            val libEntry = LocalApp.current.library.items.firstOrNull { it.path == file.absolutePath }
            if (libEntry != null && (libEntry.completed || libEntry.isInProgress)) {
                Spacer(Modifier.height(3.dp))
                Text(
                    text = t(if (libEntry.completed) Str.finishedLabel else Str.unfinishedLabel),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (libEntry.completed) AccentSoft else Amber,
                )
            }
        }
        if (trailingRemove != null) {
            IconButton(onClick = trailingRemove) {
                Icon(Icons.Rounded.Close, contentDescription = t(Str.removeFromCollection), tint = Muted, modifier = Modifier.size(18.dp))
            }
        } else {
            val badge = when {
                file.isDirectory -> Icons.Rounded.Folder
                kind == ComicKind.PDF -> Icons.Rounded.PictureAsPdf
                kind == ComicKind.ARCHIVE -> Icons.Rounded.AutoStories
                else -> null
            }
            if (badge != null) {
                Icon(
                    badge,
                    null,
                    tint = if (file.isDirectory) AccentSoft else Muted,
                    modifier = Modifier.padding(start = 8.dp).size(20.dp),
                )
            }
        }
    }
}

@Composable
private fun ActionBarButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: Color = Ink,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(19.dp))
        Spacer(Modifier.width(5.dp))
        Text(label, color = tint, style = MaterialTheme.typography.labelMedium)
    }
}
