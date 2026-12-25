package com.vibecomics.app.ui.notes

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.vibecomics.app.LocalApp
import com.vibecomics.app.core.Str
import com.vibecomics.app.core.formatDate
import com.vibecomics.app.core.t
import com.vibecomics.app.data.Highlight
import com.vibecomics.app.data.Notebook
import com.vibecomics.app.data.PageNote
import androidx.compose.material3.minimumInteractiveComponentSize
import com.vibecomics.app.ui.components.GhostButton
import com.vibecomics.app.ui.components.GlassPanel
import com.vibecomics.app.ui.components.GradientButton
import com.vibecomics.app.ui.components.GradientText
import com.vibecomics.app.ui.components.SelectChip
import com.vibecomics.app.ui.components.VibeInputDialog
import com.vibecomics.app.ui.components.VibeSearchField
import com.vibecomics.app.ui.components.ambientBreath
import com.vibecomics.app.ui.components.pressable
import com.vibecomics.app.ui.components.staggeredReveal
import com.vibecomics.app.ui.theme.Accent
import com.vibecomics.app.ui.theme.AccentDeep
import com.vibecomics.app.ui.theme.AccentSoft
import com.vibecomics.app.ui.theme.Ice
import com.vibecomics.app.ui.theme.Ink
import com.vibecomics.app.ui.theme.Line
import com.vibecomics.app.ui.theme.LineStrong
import com.vibecomics.app.ui.theme.Muted
import com.vibecomics.app.ui.theme.Surface1
import java.io.File

private val NOTE_COLORS = listOf(
    0xFF7C86FF, 0xFFFF6B85, 0xFF3DDC97, 0xFFE6B25A, 0xFFFF9F5A, 0xFF4FC3F7, 0xFFC08BFF, 0xFF6C8CFF,
)

private val NOTE_ICONS = listOf("book", "star", "heart", "bookmark", "edit", "menu")

private fun iconFor(key: String): ImageVector = when (key) {
    "star" -> Icons.Rounded.Star
    "heart" -> Icons.Rounded.Favorite
    "bookmark" -> Icons.Rounded.Bookmark
    "edit" -> Icons.Rounded.Edit
    "menu" -> Icons.Rounded.MenuBook
    else -> Icons.Rounded.AutoStories
}

@Composable
fun NotebooksScreen() {
    val app = LocalApp.current
    val store = app.notes
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var selectedId by remember { mutableStateOf(store.defaultNotebookId) }
    val active = store.notebook(selectedId)
    if (active != null && active.id != selectedId) selectedId = active.id
    var query by remember { mutableStateOf("") }
    var editDialog by remember { mutableStateOf<Notebook?>(null) }
    var creating by remember { mutableStateOf(false) }
    var deleteNotebookTarget by remember { mutableStateOf<Notebook?>(null) }
    var editHighlight by remember { mutableStateOf<Highlight?>(null) }
    var moveHighlight by remember { mutableStateOf<Highlight?>(null) }
    var confirmClear by remember { mutableStateOf(false) }
    val exportDoneMsg = t(Str.exportDone)
    val importDoneMsg = t(Str.importDone)
    val importFailedMsg = t(Str.importFailed)
    val failedMsg = t(Str.failed)
    val notebookSavedMsg = t(Str.notebookSaved)
    val notebookDeletedMsg = t(Str.notebookDeleted)
    val copiedMsg = t(Str.copiedText)

    fun toast(msg: String) = Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
    val notesForSelected = store.pageNotes.filter { note -> note.strokes.any { it.notebookId == selectedId } || note.texts.any { it.notebookId == selectedId } }
    val highlightsForSelected = store.highlightsForNotebook(selectedId)
    val q = query.trim().lowercase()
    val filteredHighlights = if (q.isEmpty()) highlightsForSelected else highlightsForSelected.filter {
        it.text.lowercase().contains(q) || it.workTitle.lowercase().contains(q)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 114.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(
                modifier = Modifier.staggeredReveal(0),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    GradientText(
                        text = t(Str.notebooks),
                        size = 28,
                        style = MaterialTheme.typography.headlineMedium,
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = "${store.highlights.size} ${t(Str.highlightsCount)} · ${store.pageNotes.size} ${t(Str.notesCount)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = AccentSoft,
                    )
                }
                GhostButton(
                    text = t(Str.newNotebook),
                    onClick = { creating = true },
                    icon = Icons.Rounded.MenuBook,
                )
            }
        }
        item {
            Row(
                modifier = Modifier.staggeredReveal(1),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SmallButton(t(Str.exportNotes), Icons.Rounded.Download) {
                    runCatching {
                        val file = File(context.filesDir, "notes_export.json")
                        file.writeText(store.exportJson())
                        toast(exportDoneMsg + " · " + file.absolutePath)
                    }.onFailure { toast(failedMsg) }
                }
                SmallButton(t(Str.importNotes), Icons.Rounded.Upload) {
                    val ok = runCatching {
                        val file = File(context.filesDir, "notes_export.json")
                        if (!file.exists()) false else store.importJson(file.readText())
                    }.getOrDefault(false)
                    toast(if (ok) importDoneMsg else importFailedMsg)
                    selectedId = store.defaultNotebookId
                }
                SmallButton(t(Str.clearAllNotes), Icons.Rounded.DeleteOutline, danger = true) {
                    confirmClear = true
                }
            }
        }
        item {
            Row(
                modifier = Modifier
                    .staggeredReveal(2)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                store.notebooks.forEach { nb ->
                    val selected = nb.id == selectedId
                    Column(
                        modifier = Modifier
                            .width(152.dp)
                            .clip(RoundedCornerShape(22.dp))
                            .background(
                                if (selected) Brush.verticalGradient(listOf(Color(nb.color).copy(alpha = 0.42f), Color(0xFF10101E)))
                                else Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.08f), Color.White.copy(alpha = 0.025f)))
                            )
                            .border(
                                1.dp,
                                if (selected) Brush.linearGradient(listOf(Color(nb.color).copy(alpha = 0.90f), AccentSoft.copy(alpha = 0.35f)))
                                else Brush.linearGradient(listOf(LineStrong, Line)),
                                RoundedCornerShape(22.dp),
                            )
                            .pressable(onClick = { selectedId = nb.id }, scaleDown = 0.96f)
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(11.dp))
                                    .background(Color(nb.color).copy(alpha = 0.25f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(iconFor(nb.icon), null, tint = Color(nb.color), modifier = Modifier.size(19.dp))
                            }
                            Spacer(Modifier.weight(1f))
                            if (nb.id == store.defaultNotebookId) {
                                Text(
                                    text = t(Str.isDefaultNotebook),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = AccentSoft,
                                    maxLines = 1,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .background(Accent.copy(alpha = 0.18f))
                                        .padding(horizontal = 6.dp, vertical = 2.dp),
                                )
                            }
                        }
                        Text(nb.name, style = MaterialTheme.typography.titleSmall, color = Ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            text = "${store.highlightsForNotebook(nb.id).size} ${t(Str.highlightsCount)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Muted,
                            maxLines = 1,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            MiniIcon(Icons.Rounded.Edit, t(Str.edit)) { editDialog = nb }
                            if (nb.id != store.defaultNotebookId) {
                                MiniIcon(Icons.Rounded.Bookmark, t(Str.defaultNotebook)) { store.setDefaultNotebook(nb.id) }
                            }
                            if (store.notebooks.size > 1) {
                                MiniIcon(Icons.Rounded.DeleteOutline, t(Str.delete)) { deleteNotebookTarget = nb }
                            }
                        }
                    }
                }
            }
        }
        if (active != null) {
            item {
                GlassPanel(padding = PaddingValues(14.dp)) {
                    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(iconFor(active.icon), null, tint = Color(active.color), modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(active.name, style = MaterialTheme.typography.titleMedium, color = Ink, modifier = Modifier.weight(1f))
                            if (active.id != store.defaultNotebookId) {
                                Text(
                                    text = t(Str.defaultNotebook),
                                    color = AccentSoft,
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .background(Accent.copy(alpha = 0.15f))
                                        .clickable { store.setDefaultNotebook(active.id) }
                                        .padding(horizontal = 8.dp, vertical = 4.dp),
                                )
                            }
                        }
                        if (active.description.isNotBlank()) {
                            Text(active.description, style = MaterialTheme.typography.bodySmall, color = Muted)
                        }
                    }
                }
            }
        }
        item {
            VibeSearchField(
                value = query,
                onValueChange = { query = it },
                placeholder = t(Str.searchNotes),
                onIme = {},
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (filteredHighlights.isEmpty() && notesForSelected.isEmpty()) {
            item {
                GlassPanel(padding = PaddingValues(4.dp)) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 30.dp, horizontal = 14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Icon(Icons.Rounded.MenuBook, null, tint = Muted, modifier = Modifier.size(40.dp))
                        Spacer(Modifier.height(10.dp))
                        Text(t(Str.notebooksEmpty), style = MaterialTheme.typography.titleMedium, color = Ink)
                        Spacer(Modifier.height(4.dp))
                        Text(t(Str.notebooksEmptyBody), style = MaterialTheme.typography.bodySmall, color = Muted)
                    }
                }
            }
        }
        if (filteredHighlights.isNotEmpty()) {
            item { Text(t(Str.highlightsCount), style = MaterialTheme.typography.titleSmall, color = Ink) }
            items(filteredHighlights, key = { it.id }) { hl ->
                HighlightCard(
                    hl = hl,
                    onEdit = { editHighlight = hl },
                    onCopy = {
                        clipboard.setText(AnnotatedString(hl.text))
                        toast(copiedMsg)
                    },
                    onMove = { moveHighlight = hl },
                    onDelete = { store.deleteHighlight(hl.id) },
                )
            }
        }
        if (notesForSelected.isNotEmpty()) {
            item { Text(t(Str.notesCount), style = MaterialTheme.typography.titleSmall, color = Ink) }
            items(notesForSelected, key = { "${it.workPath}#${it.pageIndex}" }) { note ->
                NoteCard(note = note, onDelete = { store.deletePageNote(note.workPath, note.pageIndex) })
            }
        }
    }

    if (creating || editDialog != null) {
        val editing = editDialog
        NotebookEditDialog(
            initial = editing,
            onDismiss = {
                creating = false
                editDialog = null
            },
            onSave = { name, desc, color, icon ->
                if (editing == null) {
                    val nb = store.addNotebook(name, color, icon, desc)
                    selectedId = nb.id
                } else {
                    store.updateNotebook(editing.copy(name = name.trim().ifBlank { editing.name }, description = desc.trim(), color = color, icon = icon))
                }
                toast(notebookSavedMsg)
                creating = false
                editDialog = null
            },
        )
    }

    deleteNotebookTarget?.let { nb ->
        AlertDialog(
            onDismissRequest = { deleteNotebookTarget = null },
            containerColor = Surface1,
            title = { Text(t(Str.deleteNotebook), color = Ink) },
            text = { Text(t(Str.deleteNotebookBody), color = Ink.copy(alpha = 0.85f)) },
            confirmButton = {
                TextButton(onClick = {
                    store.deleteNotebook(nb.id)
                    deleteNotebookTarget = null
                    selectedId = store.defaultNotebookId
                    toast(notebookDeletedMsg)
                }) { Text(t(Str.delete), color = AccentSoft) }
            },
            dismissButton = {
                TextButton(onClick = { deleteNotebookTarget = null }) { Text(t(Str.cancel), color = Muted) }
            },
        )
    }

    editHighlight?.let { hl ->
        VibeInputDialog(
            title = t(Str.editText),
            initial = hl.text,
            confirmLabel = t(Str.save),
            hint = t(Str.highlightText),
            onConfirm = { raw ->
                editHighlight = null
                if (raw.isNotBlank()) store.updateHighlight(hl.copy(text = raw.trim()))
            },
            onDismiss = { editHighlight = null },
        )
    }

    moveHighlight?.let { hl ->
        AlertDialog(
            onDismissRequest = { moveHighlight = null },
            containerColor = Surface1,
            title = { Text(t(Str.moveToNotebook), color = Ink) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    store.notebooks.forEach { nb ->
                        SelectChip(
                            text = nb.name,
                            selected = nb.id == hl.notebookId,
                            onClick = {
                                store.updateHighlight(hl.copy(notebookId = nb.id))
                                moveHighlight = null
                            },
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { moveHighlight = null }) { Text(t(Str.cancel), color = AccentSoft) }
            },
        )
    }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            containerColor = Surface1,
            title = { Text(t(Str.clearAllNotes), color = Ink) },
            text = { Text(t(Str.confirmClearNotes), color = Ink.copy(alpha = 0.85f)) },
            confirmButton = {
                TextButton(onClick = {
                    store.deleteAll()
                    confirmClear = false
                }) { Text(t(Str.delete), color = AccentSoft) }
            },
            dismissButton = {
                TextButton(onClick = { confirmClear = false }) { Text(t(Str.cancel), color = Muted) }
            },
        )
    }
}

@Composable
private fun SmallButton(
    label: String,
    icon: ImageVector,
    danger: Boolean = false,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(50)
    Row(
        modifier = Modifier
            .clip(shape)
            .background(Color.White.copy(alpha = 0.07f))
            .border(1.dp, LineStrong, shape)
            .pressable(onClick = onClick, scaleDown = 0.94f)
            .padding(horizontal = 11.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = if (danger) Color(0xFFFF8FA3) else Ink, modifier = Modifier.size(15.dp))
        Spacer(Modifier.width(5.dp))
        Text(label, color = if (danger) Color(0xFFFF8FA3) else Ink, style = MaterialTheme.typography.labelSmall, maxLines = 1)
    }
}

@Composable
private fun MiniIcon(icon: ImageVector, description: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .size(34.dp)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.07f))
            .border(1.dp, Line, CircleShape)
            .pressable(onClick = onClick, scaleDown = 0.90f),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = description, tint = Ink.copy(alpha = 0.88f), modifier = Modifier.size(16.dp))
    }
}

@Composable
private fun HighlightCard(
    hl: Highlight,
    onEdit: () -> Unit,
    onCopy: () -> Unit,
    onMove: () -> Unit,
    onDelete: () -> Unit,
) {
    GlassPanel(padding = PaddingValues(12.dp)) {
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFFFD54F)),
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "${hl.workTitle.ifBlank { "-" }} · p.${hl.pageIndex + 1}",
                    style = MaterialTheme.typography.labelSmall,
                    color = AccentSoft,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = formatDate(hl.createdAt),
                    style = MaterialTheme.typography.labelSmall,
                    color = Muted,
                    maxLines = 1,
                )
            }
            Text(hl.text, style = MaterialTheme.typography.bodyMedium, color = Ink)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                MiniIcon(Icons.Rounded.Edit, t(Str.edit), onEdit)
                MiniIcon(Icons.Rounded.ContentCopy, t(Str.copyText), onCopy)
                MiniIcon(Icons.Rounded.MenuBook, t(Str.moveToNotebook), onMove)
                MiniIcon(Icons.Rounded.DeleteOutline, t(Str.delete), onDelete)
            }
        }
    }
}

@Composable
private fun NoteCard(note: PageNote, onDelete: () -> Unit) {
    GlassPanel(padding = PaddingValues(12.dp)) {
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "${note.workPath.substringAfterLast('/')} · p.${note.pageIndex + 1}",
                    style = MaterialTheme.typography.labelSmall,
                    color = AccentSoft,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Text(formatDate(note.updatedAt), style = MaterialTheme.typography.labelSmall, color = Muted)
                Spacer(Modifier.width(6.dp))
                MiniIcon(Icons.Rounded.DeleteOutline, t(Str.delete), onDelete)
            }
            Text(
                text = buildString {
                    if (note.strokes.isNotEmpty()) append("${note.strokes.size}× ").append(t(Str.notesMode))
                    if (note.texts.isNotEmpty()) {
                        if (isNotEmpty()) append(" · ")
                        append(note.texts.joinToString(", ") { it.text }.take(140))
                    }
                },
                style = MaterialTheme.typography.bodySmall,
                color = Ink.copy(alpha = 0.88f),
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun NotebookEditDialog(
    initial: Notebook?,
    onDismiss: () -> Unit,
    onSave: (name: String, desc: String, color: Long, icon: String) -> Unit,
) {
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var desc by remember { mutableStateOf(initial?.description ?: "") }
    var color by remember { mutableStateOf(initial?.color ?: NOTE_COLORS.first()) }
    var icon by remember { mutableStateOf(initial?.icon ?: NOTE_ICONS.first()) }
    val fieldColors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
        focusedTextColor = Ink,
        unfocusedTextColor = Ink,
        focusedBorderColor = AccentSoft,
        unfocusedBorderColor = LineStrong,
        cursorColor = AccentSoft,
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Surface1,
        title = { Text(t(if (initial == null) Str.newNotebook else Str.editNotebook), color = Ink) },
        text = {
            Column(
                modifier = Modifier.heightIn(max = 460.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(t(Str.notebookName)) },
                    singleLine = true,
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = desc,
                    onValueChange = { desc = it },
                    label = { Text(t(Str.notebookDesc)) },
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(t(Str.notebookColor), style = MaterialTheme.typography.labelMedium, color = AccentSoft)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    NOTE_COLORS.forEach { c ->
                        Box(
                            modifier = Modifier
                                .size(if (c == color) 32.dp else 28.dp)
                                .clip(CircleShape)
                                .background(Color(c))
                                .border(if (c == color) 2.dp else 1.dp, if (c == color) Color.White else LineStrong, CircleShape)
                                .clickable { color = c },
                        )
                    }
                }
                Text(t(Str.notebookIcon), style = MaterialTheme.typography.labelMedium, color = AccentSoft)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NOTE_ICONS.forEach { key ->
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (key == icon) Color(color).copy(alpha = 0.35f) else Color.White.copy(alpha = 0.07f))
                                .border(1.dp, if (key == icon) Color(color) else Line, RoundedCornerShape(12.dp))
                                .clickable { icon = key },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(iconFor(key), null, tint = if (key == icon) Color.White else Muted, modifier = Modifier.size(20.dp))
                        }
                    }
                }
            }
        },
        confirmButton = {
            GradientButton(
                text = t(Str.save),
                onClick = { onSave(name.trim().ifBlank { "دفترچه" }, desc, color, icon) },
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(t(Str.cancel), color = Muted) }
        },
    )
}
