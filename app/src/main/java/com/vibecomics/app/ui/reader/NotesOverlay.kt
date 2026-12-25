package com.vibecomics.app.ui.reader

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vibecomics.app.core.Str
import com.vibecomics.app.core.t
import com.vibecomics.app.data.Highlight
import com.vibecomics.app.data.NotePoint
import com.vibecomics.app.data.NoteStroke
import com.vibecomics.app.data.NoteText
import com.vibecomics.app.data.NotesStore
import com.vibecomics.app.data.PageNote
import com.vibecomics.app.ui.theme.Accent
import com.vibecomics.app.ui.theme.AccentSoft
import com.vibecomics.app.ui.theme.Ink
import com.vibecomics.app.ui.theme.Line
import com.vibecomics.app.ui.theme.LineStrong
import com.vibecomics.app.ui.theme.Muted
import kotlin.math.roundToInt

/**
 * Draws the hidden notes of one page and, when [interactive], captures pen / eraser input.
 * Strokes and text positions are normalised (0..1) so they stay aligned at any screen size.
 */
@Composable
fun PageNotesLayer(
    note: PageNote?,
    highlights: List<Highlight>,
    visible: Boolean,
    interactive: Boolean,
    eraser: Boolean,
    penColor: Long,
    penWidth: Float,
    onStrokeEnd: (List<NotePoint>) -> Unit,
    onEraseAt: (NotePoint) -> Unit,
    onTap: (NotePoint) -> Unit,
    modifier: Modifier = Modifier,
) {
    var size by remember { mutableStateOf(IntSize.Zero) }
    val active = remember { mutableStateListOf<NotePoint>() }
    val density = LocalDensity.current
    val widthPx = with(density) { penWidth.dp.toPx() }
    val currentOnStrokeEnd by rememberUpdatedState(onStrokeEnd)
    val currentOnEraseAt by rememberUpdatedState(onEraseAt)
    val currentOnTap by rememberUpdatedState(onTap)
    val pulse by rememberInfiniteTransition(label = "hlPulse").animateFloat(
        initialValue = 0.55f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1100), RepeatMode.Reverse),
        label = "hlPulseValue",
    )

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Box(
            modifier = modifier
                .then(
                    if (interactive) {
                        Modifier
                            .pointerInput(eraser) {
                                detectTapGestures { pos ->
                                    if (size.width > 0 && size.height > 0) {
                                        val pt = NotePoint(
                                            (pos.x / size.width).coerceIn(0f, 1f),
                                            (pos.y / size.height).coerceIn(0f, 1f),
                                        )
                                        if (eraser) currentOnEraseAt(pt) else currentOnTap(pt)
                                    }
                                }
                            }
                            .pointerInput(eraser, penColor, penWidth) {
                                detectDragGestures(
                                    onDragStart = { pos ->
                                        if (size.width > 0 && size.height > 0) {
                                            val pt = NotePoint(
                                                (pos.x / size.width).coerceIn(0f, 1f),
                                                (pos.y / size.height).coerceIn(0f, 1f),
                                            )
                                            if (eraser) {
                                                currentOnEraseAt(pt)
                                            } else {
                                                active.clear()
                                                active.add(pt)
                                            }
                                        }
                                    },
                                    onDrag = { change, _ ->
                                        if (size.width > 0 && size.height > 0) {
                                            val pt = NotePoint(
                                                (change.position.x / size.width).coerceIn(0f, 1f),
                                                (change.position.y / size.height).coerceIn(0f, 1f),
                                            )
                                            if (eraser) {
                                                currentOnEraseAt(pt)
                                            } else {
                                                active.add(pt)
                                            }
                                        }
                                        change.consume()
                                    },
                                    onDragEnd = {
                                        if (!eraser && active.isNotEmpty()) {
                                            currentOnStrokeEnd(active.toList())
                                        }
                                        active.clear()
                                    },
                                    onDragCancel = { active.clear() },
                                )
                            }
                    } else Modifier
                )
        ) {
            Canvas(Modifier.fillMaxSize().onSizeChanged { size = it }) {
                val w = size.width.toFloat()
                val h = size.height.toFloat()
                if (w <= 0f || h <= 0f) return@Canvas
                if (visible) {
                    // Saved highlights on this page (yellow glow).
                    highlights.forEach { hl ->
                        val rectSize = Size((hl.right - hl.left) * w, (hl.bottom - hl.top) * h)
                        val topLeft = Offset(hl.left * w, hl.top * h)
                        drawRoundRect(
                            color = Color(0xFFFFD54F).copy(alpha = 0.22f * pulse),
                            topLeft = topLeft,
                            size = rectSize,
                            cornerRadius = androidx.compose.ui.geometry.CornerRadius(8f, 8f),
                        )
                        drawRoundRect(
                            color = Color(0xFFFFE082).copy(alpha = 0.85f * pulse),
                            topLeft = topLeft,
                            size = rectSize,
                            cornerRadius = androidx.compose.ui.geometry.CornerRadius(8f, 8f),
                            style = Stroke(width = 2.5f),
                        )
                    }
                    note?.strokes?.forEach { stroke ->
                        drawStroke(stroke.points, Color(stroke.color), stroke.width.dp.toPx(), w, h)
                    }
                }
                if (active.isNotEmpty()) {
                    drawStroke(active.toList(), Color(penColor), widthPx, w, h)
                }
            }
            if (visible && size.width > 0 && size.height > 0) {
                note?.texts?.forEach { tx ->
                    val offset = IntOffset((tx.x.coerceIn(0f, 1f) * size.width).toInt(), (tx.y.coerceIn(0f, 1f) * size.height).toInt())
                    Text(
                        text = tx.text,
                        color = Color(tx.color),
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontSize = tx.size.sp,
                        ),
                        modifier = Modifier.offset { offset },
                    )
                }
            }
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawStroke(
    points: List<NotePoint>,
    color: Color,
    widthPx: Float,
    w: Float,
    h: Float,
) {
    if (points.isEmpty()) return
    if (points.size == 1) {
        drawCircle(color = color, radius = widthPx / 2f, center = Offset(points[0].x * w, points[0].y * h))
        return
    }
    val path = Path()
    path.moveTo(points[0].x * w, points[0].y * h)
    for (i in 1 until points.size) path.lineTo(points[i].x * w, points[i].y * h)
    drawPath(
        path = path,
        color = color,
        style = Stroke(width = widthPx, cap = StrokeCap.Round, join = StrokeJoin.Round),
    )
}

/** Drag-to-select rectangle for the highlight engine. Coordinates are normalised (0..1). */
@Composable
fun HighlightSelectLayer(
    onSelect: (left: Float, top: Float, right: Float, bottom: Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    var size by remember { mutableStateOf(IntSize.Zero) }
    var start by remember { mutableStateOf<Offset?>(null) }
    var current by remember { mutableStateOf<Offset?>(null) }
    val currentOnSelect by rememberUpdatedState(onSelect)

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Box(
            modifier = modifier.pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = { pos ->
                        val clamped = Offset(
                            pos.x.coerceIn(0f, size.width.toFloat().coerceAtLeast(1f)),
                            pos.y.coerceIn(0f, size.height.toFloat().coerceAtLeast(1f)),
                        )
                        start = clamped
                        current = clamped
                    },
                    onDrag = { change, _ ->
                        current = Offset(
                            change.position.x.coerceIn(0f, size.width.toFloat().coerceAtLeast(1f)),
                            change.position.y.coerceIn(0f, size.height.toFloat().coerceAtLeast(1f)),
                        )
                        change.consume()
                    },
                    onDragEnd = {
                        val s = start
                        val c = current
                        start = null
                        current = null
                        if (s != null && c != null && size.width > 0 && size.height > 0) {
                            val l = (minOf(s.x, c.x) / size.width).coerceIn(0f, 1f)
                            val t = (minOf(s.y, c.y) / size.height).coerceIn(0f, 1f)
                            val r = (maxOf(s.x, c.x) / size.width).coerceIn(0f, 1f)
                            val b = (maxOf(s.y, c.y) / size.height).coerceIn(0f, 1f)
                            if ((r - l) > 0.02f && (b - t) > 0.02f) currentOnSelect(l, t, r, b)
                        }
                    },
                    onDragCancel = {
                        start = null
                        current = null
                    },
                )
            },
        ) {
            Canvas(Modifier.fillMaxSize().onSizeChanged { size = it }) {
                val s = start
                val c = current
                if (s == null || c == null) return@Canvas
                val left = minOf(s.x, c.x)
                val top = minOf(s.y, c.y)
                val w = kotlin.math.abs(c.x - s.x)
                val h = kotlin.math.abs(c.y - s.y)
                drawRect(Color(0xFFFFD54F).copy(alpha = 0.22f), topLeft = Offset(left, top), size = Size(w, h))
                drawRect(
                    Color(0xFFFFE082).copy(alpha = 0.9f),
                    topLeft = Offset(left, top),
                    size = Size(w, h),
                    style = Stroke(width = 2.5f),
                )
            }
        }
    }
}

/** Small draggable notebook panel inside the reader. Never blocks touches outside its bounds. */
@Composable
fun FloatingNotebookPanel(
    store: NotesStore,
    workPath: String,
    workTitle: String,
    chapter: Int,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var collapsed by remember { mutableStateOf(false) }
    var large by remember { mutableStateOf(false) }
    var opacity by remember { mutableFloatStateOf(0.9f) }
    var offsetX by remember { mutableFloatStateOf(0f) }
    var offsetY by remember { mutableFloatStateOf(140f) }
    var notebookId by remember { mutableStateOf(store.defaultNotebookId) }
    val notebook = store.notebook(notebookId)
    val highlights = remember(store.highlights.size, notebookId, workPath) {
        store.highlights.filter { it.notebookId == notebookId }
            .sortedByDescending { it.createdAt }
    }
    val panelWidth = if (large) 300.dp else 232.dp

    Box(
        modifier = modifier
            .offset { IntOffset(offsetX.roundToInt(), offsetY.roundToInt()) }
            .width(panelWidth)
            .clip(RoundedCornerShape(22.dp))
            .background(Color(0xFF0E0E18).copy(alpha = opacity))
            .border(1.dp, Brush.linearGradient(listOf(AccentSoft.copy(alpha = 0.55f), LineStrong)), RoundedCornerShape(22.dp))
            .pointerInput(Unit) {
                detectDragGestures { change, dragAmount ->
                    offsetX += dragAmount.x
                    offsetY += dragAmount.y
                    change.consume()
                }
            },
    ) {
        if (collapsed) {
            Row(
                modifier = Modifier.clickable { collapsed = false }.padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Rounded.MenuBook, null, tint = AccentSoft, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(6.dp))
                Text(t(Str.floatingNotebook), color = Ink, style = MaterialTheme.typography.labelSmall, maxLines = 1)
            }
        } else {
            Column(Modifier.padding(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.MenuBook, null, tint = AccentSoft, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = notebook?.name ?: t(Str.notebook),
                        color = Ink,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    PanelIcon(
                        icon = if (large) Icons.Rounded.FullscreenExit else Icons.Rounded.Fullscreen,
                        onClick = { large = !large },
                    )
                    PanelIcon(icon = Icons.Rounded.Close, onClick = onClose)
                }
                Spacer(Modifier.size(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(t(Str.opacityLabel), color = Muted, style = MaterialTheme.typography.labelSmall)
                    Slider(
                        value = opacity,
                        onValueChange = { opacity = it },
                        valueRange = 0.35f..1f,
                        modifier = Modifier.weight(1f).padding(horizontal = 6.dp),
                        colors = SliderDefaults.colors(
                            thumbColor = AccentSoft,
                            activeTrackColor = Accent,
                            inactiveTrackColor = Color.White.copy(alpha = 0.15f),
                        ),
                    )
                }
                // Notebook selector.
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    store.notebooks.forEach { nb ->
                        val selected = nb.id == notebookId
                        Text(
                            text = nb.name,
                            color = if (selected) Color.White else Ink.copy(alpha = 0.8f),
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(
                                    if (selected) Brush.linearGradient(listOf(Accent, AccentSoft))
                                    else Brush.linearGradient(listOf(Color.White.copy(alpha = 0.08f), Color.White.copy(alpha = 0.04f)))
                                )
                                .border(1.dp, if (selected) Color.White.copy(alpha = 0.3f) else Line, RoundedCornerShape(50))
                                .clickable { notebookId = nb.id }
                                .padding(horizontal = 9.dp, vertical = 4.dp),
                        )
                    }
                }
                Spacer(Modifier.size(8.dp))
                if (highlights.isEmpty()) {
                    Text(
                        text = t(Str.highlightsCount) + " 0",
                        color = Muted,
                        style = MaterialTheme.typography.labelSmall,
                    )
                } else {
                    Column(
                        modifier = Modifier.heightIn(max = 220.dp).verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        highlights.forEach { hl ->
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color.White.copy(alpha = 0.06f))
                                    .border(1.dp, Line, RoundedCornerShape(12.dp))
                                    .padding(8.dp),
                            ) {
                                Text(
                                    text = hl.text,
                                    color = Ink,
                                    style = MaterialTheme.typography.bodySmall,
                                    maxLines = 4,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Spacer(Modifier.size(3.dp))
                                Text(
                                    text = "p.${hl.pageIndex + 1} · ${hl.workTitle.take(22)}",
                                    color = AccentSoft,
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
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
private fun PanelIcon(icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(30.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.08f))
                .border(1.dp, Line, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, null, tint = Ink.copy(alpha = 0.90f), modifier = Modifier.size(16.dp))
        }
    }
}

/** Pen / color / width toolbar shown at the bottom while a note or highlight mode is active. */
@Composable
fun NoteToolbar(
    highlightMode: Boolean,
    eraser: Boolean,
    penColor: Long,
    penWidth: Float,
    notebooks: List<com.vibecomics.app.data.Notebook>,
    selectedNotebookId: String,
    onPickColor: (Long) -> Unit,
    onPickWidth: (Float) -> Unit,
    onToggleEraser: () -> Unit,
    onPickNotebook: (String) -> Unit,
    onAddText: (() -> Unit)?,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = listOf(0xFFFFD54F, 0xFFFF6B6B, 0xFF4FC3F7, 0xFF69F0AE, 0xFFFFFFFF, 0xFFC08BFF)
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(24.dp))
            .background(Brush.verticalGradient(listOf(Color(0xF0151524), Color(0xF50A0A14))))
            .border(1.dp, Brush.linearGradient(listOf(AccentSoft.copy(alpha = 0.35f), LineStrong)), RoundedCornerShape(24.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = if (highlightMode) t(Str.highlightHint) else if (eraser) t(Str.eraser) else t(Str.notesMode),
                color = Color.White,
                style = MaterialTheme.typography.labelSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            PanelIcon(icon = Icons.Rounded.Close, onClick = onClose)
        }
        if (!highlightMode) {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                colors.forEach { c ->
                    val selected = c == penColor && !eraser
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(if (selected) 28.dp else 24.dp)
                            .clip(CircleShape)
                            .background(Color(c))
                            .border(if (selected) 2.5.dp else 1.dp, if (selected) Color.White else LineStrong, CircleShape)
                            .clickable { onPickColor(c) },
                    )
                }
                Text(
                    text = t(Str.eraser),
                    color = if (eraser) Color.White else Ink.copy(alpha = 0.85f),
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 1,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(if (eraser) Accent.copy(alpha = 0.6f) else Color.White.copy(alpha = 0.08f))
                        .border(1.dp, if (eraser) AccentSoft else Line, RoundedCornerShape(50))
                        .clickable { onToggleEraser() }
                        .padding(horizontal = 9.dp, vertical = 4.dp),
                )
                Text(
                    text = t(Str.penWidth) + " " + penWidth.toInt(),
                    color = Ink.copy(alpha = 0.85f),
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 1,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(Color.White.copy(alpha = 0.08f))
                        .border(1.dp, Line, RoundedCornerShape(50))
                        .clickable { onPickWidth(if (penWidth >= 11f) 3f else penWidth + 3f) }
                        .padding(horizontal = 9.dp, vertical = 4.dp),
                )
                if (onAddText != null) {
                    Text(
                        text = t(Str.textNote),
                        color = Color.White,
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(Brush.linearGradient(listOf(Accent, AccentSoft)))
                            .clickable { onAddText() }
                            .padding(horizontal = 9.dp, vertical = 4.dp),
                    )
                }
            }
        }
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(t(Str.notebook), color = Muted, style = MaterialTheme.typography.labelSmall)
            notebooks.forEach { nb ->
                val selected = nb.id == selectedNotebookId
                Text(
                    text = nb.name,
                    color = if (selected) Color.White else Ink.copy(alpha = 0.8f),
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 1,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(if (selected) Accent.copy(alpha = 0.6f) else Color.White.copy(alpha = 0.07f))
                        .border(1.dp, if (selected) AccentSoft else Line, RoundedCornerShape(50))
                        .clickable { onPickNotebook(nb.id) }
                        .padding(horizontal = 9.dp, vertical = 4.dp),
                )
            }
        }
    }
}
