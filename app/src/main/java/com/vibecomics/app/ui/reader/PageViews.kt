package com.vibecomics.app.ui.reader

import android.graphics.Bitmap
import android.graphics.RectF
import android.os.SystemClock
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.draw.clip
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.vibecomics.app.LocalApp
import com.vibecomics.app.core.FilterMode
import com.vibecomics.app.core.FitMode
import com.vibecomics.app.core.Lang
import com.vibecomics.app.core.LocalLang
import com.vibecomics.app.core.Str
import com.vibecomics.app.core.t
import com.vibecomics.app.data.BilingualBlock
import com.vibecomics.app.data.ComicSource
import com.vibecomics.app.data.CropDetector
import com.vibecomics.app.data.Highlight
import com.vibecomics.app.data.NotePoint
import com.vibecomics.app.data.PageCache
import com.vibecomics.app.data.PageNote
import com.vibecomics.app.data.TranslationPipeline
import com.vibecomics.app.ui.theme.Violet
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

fun colorMatrixFor(mode: FilterMode, contrast: Int = 50): FloatArray? {
    if (mode == FilterMode.NONE && contrast == 50) return null
    val m: FloatArray = when (mode) {
        FilterMode.NONE -> floatArrayOf(
            1f, 0f, 0f, 0f, 0f,
            0f, 1f, 0f, 0f, 0f,
            0f, 0f, 1f, 0f, 0f,
            0f, 0f, 0f, 1f, 0f,
        )
        FilterMode.GRAY -> floatArrayOf(
            0.299f, 0.587f, 0.114f, 0f, 0f,
            0.299f, 0.587f, 0.114f, 0f, 0f,
            0.299f, 0.587f, 0.114f, 0f, 0f,
            0f, 0f, 0f, 1f, 0f,
        )
        FilterMode.SEPIA -> floatArrayOf(
            0.393f, 0.769f, 0.189f, 0f, 0f,
            0.349f, 0.686f, 0.168f, 0f, 0f,
            0.272f, 0.534f, 0.131f, 0f, 0f,
            0f, 0f, 0f, 1f, 0f,
        )
        FilterMode.INVERT -> floatArrayOf(
            -1f, 0f, 0f, 0f, 255f,
            0f, -1f, 0f, 0f, 255f,
            0f, 0f, -1f, 0f, 255f,
            0f, 0f, 0f, 1f, 0f,
        )
        FilterMode.WARM -> floatArrayOf(
            1.10f, 0f, 0f, 0f, 8f,
            0f, 1.03f, 0f, 0f, 0f,
            0f, 0f, 0.88f, 0f, 0f,
            0f, 0f, 0f, 1f, 0f,
        )
        FilterMode.COOL -> floatArrayOf(
            0.90f, 0f, 0f, 0f, 0f,
            0f, 1.00f, 0f, 0f, 4f,
            0f, 0f, 1.12f, 0f, 10f,
            0f, 0f, 0f, 1f, 0f,
        )
        FilterMode.CONTRAST -> floatArrayOf(
            1.35f, 0f, 0f, 0f, -45f,
            0f, 1.35f, 0f, 0f, -45f,
            0f, 0f, 1.35f, 0f, -45f,
            0f, 0f, 0f, 1f, 0f,
        )
    }
    val c = 1f + ((contrast.coerceIn(0, 100) - 50) / 50f) * 0.35f
    if (c == 1f) return m
    // Apply contrast around mid-gray after the filter.
    val t = 128f * (1f - c)
    val cm = floatArrayOf(
        c, 0f, 0f, 0f, t,
        0f, c, 0f, 0f, t,
        0f, 0f, c, 0f, t,
        0f, 0f, 0f, 1f, 0f,
    )
    return multiplyColorMatrices(cm, m)
}

/** Result = left * right (row-major 4x5 matrices). */
fun multiplyColorMatrices(left: FloatArray, right: FloatArray): FloatArray {
    val out = FloatArray(20)
    for (row in 0 until 4) {
        for (col in 0 until 5) {
            var sum = if (col == 4) left[row * 5 + 4] else 0f
            for (k in 0 until 4) sum += left[row * 5 + k] * right[k * 5 + col]
            out[row * 5 + col] = sum
        }
    }
    return out
}

fun FilterMode.toColorFilter(): ColorFilter? = colorMatrixFor(this, 50)?.let { ColorFilter.colorMatrix(ColorMatrix(it)) }

/** Per-page note & highlight overlay config anchored directly to the rendered artwork bounds. */
data class PageNoteConfig(
    val note: PageNote?,
    val highlights: List<Highlight>,
    val visible: Boolean,
    val interactive: Boolean,
    val highlightMode: Boolean,
    val eraser: Boolean,
    val penColor: Long,
    val penWidth: Float,
    val onStrokeEnd: (List<NotePoint>) -> Unit,
    val onEraseAt: (NotePoint) -> Unit,
    val onTap: (NotePoint) -> Unit,
    val onHighlightSelect: (left: Float, top: Float, right: Float, bottom: Float, bmp: Bitmap, cropRect: RectF) -> Unit,
)

/**
 * Draws one page with the selected fit mode, optional auto-crop and color filter.
 * Decoding happens off the main thread and is cancelled automatically when the page leaves composition.
 */
@Composable
fun PageImage(
    source: ComicSource,
    path: String,
    index: Int,
    fit: FitMode,
    crop: Boolean,
    filter: FilterMode,
    reqW: Int,
    reqH: Int,
    enhanceLevel: Int = 0,
    contrast: Int = 50,
    noteConfig: PageNoteConfig? = null,
    modifier: Modifier = Modifier,
    onBitmapLoaded: (Int, Int) -> Unit = { _, _ -> },
) {
    val prefs = LocalApp.current.prefs
    val lang = LocalLang.current
    val bitmap by produceState<Bitmap?>(
        initialValue = PageCache.peek(path, index, reqW, reqH, enhanceLevel),
        source, path, index, reqW, reqH, enhanceLevel,
    ) {
        value = PageCache.load(source, path, index, reqW, reqH, enhanceLevel)
    }
    val bmp = bitmap
    val currentOnBitmap by rememberUpdatedState(onBitmapLoaded)
    LaunchedEffect(bmp) {
        if (bmp != null && !bmp.isRecycled && bmp.width > 0 && bmp.height > 0) {
            currentOnBitmap(bmp.width, bmp.height)
        }
    }
    if (bmp == null || bmp.isRecycled) {
        Box(
            modifier = modifier.background(
                Brush.verticalGradient(listOf(Color(0xFF141726), Color(0xFF07070D)))
            ),
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                CircularProgressIndicator(color = Violet, strokeWidth = 2.5.dp, modifier = Modifier.size(28.dp))
                Spacer(Modifier.height(10.dp))
                Text(
                    text = t(Str.loading),
                    color = Color.White.copy(alpha = 0.55f),
                    style = MaterialTheme.typography.labelSmall,
                )
            }
        }
        return
    }
    val image = remember(bmp) { bmp.asImageBitmap() }
    val cropRect = remember(bmp, crop, path, index) {
        if (crop) CropDetector.detect(bmp, "$path#$index#${bmp.width}x${bmp.height}") else CropDetector.FULL
    }
    val colorFilter = remember(filter, contrast) {
        colorMatrixFor(filter, contrast)?.let { ColorFilter.colorMatrix(ColorMatrix(it)) }
    }

    // OCR + in-place translation overlay (optional, cached per page / script / language).
    val translateOn = prefs.translateEnabled
    val script = prefs.translateScript
    val engine = prefs.translateEngine
    val target = prefs.translateTarget.ifBlank { if (lang == Lang.FA) "fa" else "en" }
    val pipelineVersion = TranslationPipeline.version.intValue
    val cacheKey = remember(path, index, script, target, engine, prefs.aiTranslatePrompt, prefs.translatorGlossary) {
        TranslationPipeline.stableKey(path, index, script, target, engine)
    }
    var bubbles by remember(cacheKey, translateOn) {
        mutableStateOf(if (translateOn) TranslationPipeline.cached(cacheKey).orEmpty() else emptyList<BilingualBlock>())
    }
    var translating by remember(cacheKey, translateOn) { mutableStateOf(false) }
    LaunchedEffect(cacheKey, translateOn, pipelineVersion) {
        if (!translateOn) {
            bubbles = emptyList()
            translating = false
            return@LaunchedEffect
        }
        val cached = TranslationPipeline.cached(cacheKey)
        if (cached != null) {
            bubbles = cached
            translating = false
            return@LaunchedEffect
        }
        translating = true
        bubbles = runCatching { TranslationPipeline.translatePage(bmp, cacheKey, script, target) }.getOrDefault(emptyList())
        translating = false
    }

    val density = LocalDensity.current
    BoxWithConstraints(modifier.clipToBounds()) {
        val vw = constraints.maxWidth.toFloat()
        val vh = constraints.maxHeight.toFloat()
        val tr = remember(bmp, cropRect, fit, vw, vh) {
            if (vw > 0f && vh > 0f) pageTransform(bmp.width, bmp.height, cropRect, fit, vw, vh) else null
        }
        Canvas(Modifier.fillMaxSize()) {
            val t = pageTransform(bmp.width, bmp.height, cropRect, fit, size.width, size.height) ?: return@Canvas
            drawImage(
                image = image,
                srcOffset = IntOffset(t.sx, t.sy),
                srcSize = IntSize(t.sw, t.sh),
                dstOffset = IntOffset(t.dx.roundToInt(), t.dy.roundToInt()),
                dstSize = IntSize(t.dw.roundToInt().coerceAtLeast(1), t.dh.roundToInt().coerceAtLeast(1)),
                filterQuality = if (enhanceLevel > 0) FilterQuality.High else FilterQuality.Medium,
                colorFilter = colorFilter,
            )
        }
        if (translateOn) {
            TranslationOverlay(
                bubbles = bubbles,
                bmpW = bmp.width,
                bmpH = bmp.height,
                crop = cropRect,
                fit = fit,
                modifier = Modifier.matchParentSize(),
            )
            if (translating) {
                Row(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(10.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color.Black.copy(alpha = 0.78f))
                        .border(1.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(50))
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CircularProgressIndicator(color = Color.White, strokeWidth = 1.5.dp, modifier = Modifier.size(12.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(t(Str.translating), color = Color.White, style = MaterialTheme.typography.labelSmall)
                }
            }
        }
        if (noteConfig != null && tr != null && (noteConfig.visible || noteConfig.interactive || noteConfig.highlightMode)) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopStart) {
                    val noteMod = Modifier
                        .absoluteOffset { IntOffset(tr.dx.roundToInt(), tr.dy.roundToInt()) }
                        .size(
                            with(density) { tr.dw.coerceAtLeast(1f).toDp() },
                            with(density) { tr.dh.coerceAtLeast(1f).toDp() },
                        )
                    if (noteConfig.visible || noteConfig.interactive) {
                        PageNotesLayer(
                            note = noteConfig.note,
                            highlights = noteConfig.highlights,
                            visible = noteConfig.visible,
                            interactive = noteConfig.interactive && !noteConfig.highlightMode,
                            eraser = noteConfig.eraser,
                            penColor = noteConfig.penColor,
                            penWidth = noteConfig.penWidth,
                            onStrokeEnd = noteConfig.onStrokeEnd,
                            onEraseAt = noteConfig.onEraseAt,
                            onTap = noteConfig.onTap,
                            modifier = noteMod,
                        )
                    }
                    if (noteConfig.highlightMode) {
                        HighlightSelectLayer(
                            onSelect = { l, t, r, b -> noteConfig.onHighlightSelect(l, t, r, b, bmp, cropRect) },
                            modifier = noteMod,
                        )
                    }
                }
            }
        }
    }
}

private fun clampOffset(o: Offset, s: Float, size: IntSize): Offset {
    if (s <= 1f || size.width <= 0 || size.height <= 0) return Offset.Zero
    val maxX = size.width * (s - 1f) / 2f
    val maxY = size.height * (s - 1f) / 2f
    return Offset(o.x.coerceIn(-maxX, maxX), o.y.coerceIn(-maxY, maxY))
}

/**
 * Wraps page content with tap navigation and pinch/double-tap zoom.
 * Single finger drags are never consumed at 1x, so the pager can swipe freely.
 */
@Composable
fun ZoomablePage(
    resetKey: Any?,
    resetSignal: Int,
    enableZoom: Boolean,
    enableGestures: Boolean = true,
    onTap: (xFraction: Float, yFraction: Float) -> Unit,
    onZoomChanged: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val scale = remember { Animatable(1f) }
    val offset = remember { Animatable(Offset.Zero, Offset.VectorConverter) }
    var size by remember { mutableStateOf(IntSize.Zero) }
    var lastTapTime by remember { mutableLongStateOf(0L) }
    var lastTapPos by remember { mutableStateOf(Offset.Zero) }
    var pendingTap by remember { mutableStateOf<Job?>(null) }
    val currentOnTap by rememberUpdatedState(onTap)
    val zoomed = scale.value > 1.01f

    LaunchedEffect(zoomed) { onZoomChanged(zoomed) }

    LaunchedEffect(resetSignal, resetKey) {
        pendingTap?.cancel()
        pendingTap = null
        if (scale.value != 1f || offset.value != Offset.Zero) {
            scale.snapTo(1f)
            offset.snapTo(Offset.Zero)
        }
    }

    Box(
        modifier = modifier
            .onSizeChanged { size = it }
            .then(
                if (enableGestures) {
                    Modifier.pointerInput(enableZoom, enableGestures, resetKey) {
                awaitPointerEventScope {
                    while (true) {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        var transformed = false
                        var moved = false
                        var curScale = scale.value
                        var curOffset = offset.value
                        var last = down.position
                        while (true) {
                            val event = awaitPointerEvent()
                            val pressed = event.changes.filter { it.pressed }
                            if (pressed.isEmpty()) break
                            if (enableZoom && pressed.size >= 2) {
                                val zoomChange = event.calculateZoom()
                                val panChange = event.calculatePan()
                                if (zoomChange != 1f || panChange != Offset.Zero) {
                                    transformed = true
                                    val centroid = event.calculateCentroid(useCurrent = true) -
                                        Offset(size.width / 2f, size.height / 2f)
                                    val newScale = (curScale * zoomChange).coerceIn(1f, 5f)
                                    curOffset = if (newScale <= 1.001f) {
                                        Offset.Zero
                                    } else {
                                        centroid + panChange - (centroid - curOffset) * (newScale / curScale)
                                    }
                                    curScale = newScale
                                    curOffset = clampOffset(curOffset, curScale, size)
                                    scope.launch { scale.snapTo(curScale) }
                                    scope.launch { offset.snapTo(curOffset) }
                                    event.changes.forEach { it.consume() }
                                }
                            } else if (!transformed) {
                                val change = pressed.first()
                                last = change.position
                                val dragging = (change.position - down.position).getDistance() > viewConfiguration.touchSlop
                                if (dragging) moved = true
                                if (enableZoom && curScale > 1.01f && dragging) {
                                    // While zoomed, one finger pans the enlarged page (the pager is locked).
                                    val delta = change.position - change.previousPosition
                                    curOffset = clampOffset(curOffset + delta, curScale, size)
                                    scope.launch { offset.snapTo(curOffset) }
                                    change.consume()
                                }
                            }
                        }
                        if (!transformed && !moved && size.width > 0 && size.height > 0) {
                            val now = SystemClock.uptimeMillis()
                            val isDouble = enableZoom && now - lastTapTime in 0..350L &&
                                (last - lastTapPos).getDistance() < 140f
                            if (isDouble) {
                                lastTapTime = 0L
                                pendingTap?.cancel()
                                pendingTap = null
                                scope.launch {
                                    if (scale.value > 1.01f) {
                                        launch { scale.animateTo(1f, tween(220)) }
                                        offset.animateTo(Offset.Zero, tween(220))
                                    } else {
                                        val target = 2.6f
                                        val c = last - Offset(size.width / 2f, size.height / 2f)
                                        val targetOffset = clampOffset(c * (1f - target), target, size)
                                        launch { scale.animateTo(target, tween(220)) }
                                        offset.animateTo(targetOffset, tween(220))
                                    }
                                }
                            } else {
                                lastTapTime = now
                                lastTapPos = last
                                pendingTap?.cancel()
                                val x = last.x / size.width
                                val y = last.y / size.height
                                if (enableZoom) {
                                    pendingTap = scope.launch {
                                        delay(260)
                                        currentOnTap(x, y)
                                    }
                                } else {
                                    currentOnTap(x, y)
                                }
                            }
                        }
                    }
                }
                    }
                } else Modifier
            ),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = scale.value
                    scaleY = scale.value
                    translationX = offset.value.x
                    translationY = offset.value.y
                    transformOrigin = TransformOrigin.Center
                },
        ) {
            content()
        }
    }
}

/**
 * Pinch zoom for scrolling (webtoon) pages.
 *
 * Two fingers zoom in and out, one finger pans the page while it is zoomed, and a double tap
 * jumps between 1x and 2.6x. At 1x no gesture is consumed, so the list still scrolls freely.
 */
@Composable
fun PinchZoomBox(
    resetSignal: Int,
    enableGestures: Boolean = true,
    onZoomChanged: (Boolean) -> Unit,
    onTap: (xFraction: Float) -> Unit = {},
    modifier: Modifier = Modifier,
    maxScale: Float = 5f,
    content: @Composable () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val scale = remember { Animatable(1f) }
    val offset = remember { Animatable(Offset.Zero, Offset.VectorConverter) }
    var size by remember { mutableStateOf(IntSize.Zero) }
    var lastTapTime by remember { mutableLongStateOf(0L) }
    var lastTapPos by remember { mutableStateOf(Offset.Zero) }
    var pendingTap by remember { mutableStateOf<Job?>(null) }
    val currentOnTap by rememberUpdatedState(onTap)
    val zoomed = scale.value > 1.01f

    LaunchedEffect(zoomed) { onZoomChanged(zoomed) }

    LaunchedEffect(resetSignal) {
        pendingTap?.cancel()
        pendingTap = null
        if (scale.value != 1f || offset.value != Offset.Zero) {
            scale.snapTo(1f)
            offset.snapTo(Offset.Zero)
        }
    }

    Box(
        modifier = modifier
            .clipToBounds()
            .onSizeChanged { size = it }
            .then(
                if (enableGestures) {
                    Modifier.pointerInput(enableGestures) {
                awaitPointerEventScope {
                    while (true) {
                        // Listen in the Initial pass: the parent must see the pinch before the
                        // LazyColumn child starts a scroll, otherwise zoom and scroll fight.
                        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                        var pinching = false
                        var moved = false
                        var curScale = scale.value
                        var curOffset = offset.value
                        var last = down.position
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            val pressed = event.changes.filter { it.pressed }
                            if (pressed.isEmpty()) break
                            if (pressed.size >= 2) {
                                pinching = true
                                val zoomChange = event.calculateZoom()
                                val panChange = event.calculatePan()
                                if (zoomChange != 1f || panChange != Offset.Zero) {
                                    val centroid = event.calculateCentroid(useCurrent = true) -
                                        Offset(size.width / 2f, size.height / 2f)
                                    val newScale = (curScale * zoomChange).coerceIn(1f, maxScale)
                                    curOffset = if (newScale <= 1.001f) {
                                        Offset.Zero
                                    } else {
                                        centroid + panChange - (centroid - curOffset) * (newScale / curScale)
                                    }
                                    curScale = newScale
                                    curOffset = clampOffset(curOffset, curScale, size)
                                    scope.launch {
                                        scale.snapTo(curScale)
                                        offset.snapTo(curOffset)
                                    }
                                }
                                // Consume every two-finger event, even before the finger distance
                                // changes, so the list never scrolls underneath the pinch.
                                event.changes.forEach { it.consume() }
                            } else {
                                val change = pressed.first()
                                last = change.position
                                val dragging = (change.position - down.position).getDistance() > viewConfiguration.touchSlop
                                if (dragging) moved = true
                                if (curScale > 1.01f) {
                                    // While zoomed, one finger pans the enlarged page (the list is locked).
                                    val delta = change.position - change.previousPosition
                                    if (delta != Offset.Zero) {
                                        curOffset = clampOffset(curOffset + delta, curScale, size)
                                        scope.launch { offset.snapTo(curOffset) }
                                    }
                                    change.consume()
                                } else if (pinching) {
                                    // A finger left over after a pinch must not scroll the list.
                                    change.consume()
                                }
                                // At 1x with one fresh finger nothing is consumed, so the list scrolls.
                            }
                        }
                        if (!pinching && !moved && size.width > 0 && size.height > 0) {
                            val now = SystemClock.uptimeMillis()
                            val isDouble = now - lastTapTime in 0..350L &&
                                (last - lastTapPos).getDistance() < 140f
                            if (isDouble) {
                                lastTapTime = 0L
                                pendingTap?.cancel()
                                pendingTap = null
                                scope.launch {
                                    if (scale.value > 1.01f) {
                                        launch { scale.animateTo(1f, tween(220)) }
                                        offset.animateTo(Offset.Zero, tween(220))
                                    } else {
                                        val target = 2.6f.coerceAtMost(maxScale)
                                        val c = last - Offset(size.width / 2f, size.height / 2f)
                                        val targetOffset = clampOffset(c * (1f - target), target, size)
                                        launch { scale.animateTo(target, tween(220)) }
                                        offset.animateTo(targetOffset, tween(220))
                                    }
                                }
                            } else {
                                lastTapTime = now
                                lastTapPos = last
                                pendingTap?.cancel()
                                val x = last.x / size.width
                                pendingTap = scope.launch {
                                    delay(260)
                                    currentOnTap(x)
                                }
                            }
                        }
                    }
                }
                    }
                } else Modifier
            ),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = scale.value
                    scaleY = scale.value
                    translationX = offset.value.x
                    translationY = offset.value.y
                    transformOrigin = TransformOrigin.Center
                },
        ) {
            content()
        }
    }
}

@Composable
fun rememberPageDims(source: ComicSource, path: String, index: Int): Pair<Int, Int>? {
    val dims by produceState<Pair<Int, Int>?>(initialValue = null, source, path, index) {
        value = PageCache.pageDims(source, path, index)
    }
    return dims
}
