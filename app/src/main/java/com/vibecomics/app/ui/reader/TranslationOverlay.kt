package com.vibecomics.app.ui.reader

import android.graphics.RectF
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vibecomics.app.core.FitMode
import com.vibecomics.app.data.BilingualBlock
import kotlin.math.max
import kotlin.math.roundToInt

/** Geometry of one page drawn inside a canvas: source crop rect + destination rect. */
data class PageTransform(
    val sx: Int,
    val sy: Int,
    val sw: Int,
    val sh: Int,
    val dx: Float,
    val dy: Float,
    val dw: Float,
    val dh: Float,
    val scale: Float,
)

/**
 * Same math as the page canvas: returns the crop rect in source pixels and the destination
 * rectangle inside a [cw] x [ch] viewport. Returns null when there is nothing to draw.
 */
fun pageTransform(
    bmpW: Int,
    bmpH: Int,
    crop: RectF,
    fit: FitMode,
    cw: Float,
    ch: Float,
): PageTransform? {
    if (bmpW <= 0 || bmpH <= 0 || cw <= 0f || ch <= 0f) return null
    val sx = (crop.left * bmpW).toInt().coerceIn(0, bmpW - 1)
    val sy = (crop.top * bmpH).toInt().coerceIn(0, bmpH - 1)
    val sw = ((crop.right - crop.left) * bmpW).toInt().coerceIn(1, bmpW - sx)
    val sh = ((crop.bottom - crop.top) * bmpH).toInt().coerceIn(1, bmpH - sy)
    val scale = when (fit) {
        FitMode.HEIGHT -> minOf(cw / sw, ch / sh)
        FitMode.WIDTH -> cw / sw
        FitMode.SCREEN -> maxOf(cw / sw, ch / sh)
    }
    val dw = sw * scale
    val dh = sh * scale
    val dx = (cw - dw) / 2f
    val dy = if (fit == FitMode.WIDTH) 0f else (ch - dh) / 2f
    return PageTransform(sx, sy, sw, sh, dx, dy, dw, dh, scale)
}

/** One bubble already converted to viewport pixels, anchored at the page's top-left corner. */
private data class PlacedBubble(
    val x: Int,
    val y: Int,
    val w: Int,
    val h: Int,
    val padH: Float,
    val padV: Float,
    val radius: Float,
    val block: BilingualBlock,
)

/**
 * Draws each translated block exactly over the original text area, with the bubble's own
 * color as background so the page stays clean and nothing overlaps. Text auto-fits its box.
 *
 * The whole overlay tree is pinned to left-to-right and every box is placed with absolute
 * [Layout] coordinates (place(x, y)), so a right-to-left app language can never mirror or
 * shift the boxes away from the page pixels.
 */
@Composable
fun TranslationOverlay(
    bubbles: List<BilingualBlock>,
    bmpW: Int,
    bmpH: Int,
    crop: RectF,
    fit: FitMode,
    modifier: Modifier = Modifier,
) {
    var size by remember { mutableStateOf(IntSize.Zero) }
    val density = LocalDensity.current
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Box(modifier.onSizeChanged { size = it }) {
            if (bubbles.isEmpty() || size.width <= 0 || size.height <= 0) return@Box
            val t = pageTransform(bmpW, bmpH, crop, fit, size.width.toFloat(), size.height.toFloat()) ?: return@Box
            val placed = ArrayList<PlacedBubble>(bubbles.size)
            bubbles.forEach { bubble ->
                if (bubble.translated.isBlank()) return@forEach
                val r = bubble.rectFor(bmpW, bmpH)
                val leftPx = t.dx + (r.left - t.sx) * t.scale
                val topPx = t.dy + (r.top - t.sy) * t.scale
                val wPx = r.width() * t.scale
                val hPx = r.height() * t.scale
                // Skip blocks fully outside the visible page area or too small to read.
                if (wPx < 10f || hPx < 10f) return@forEach
                if (leftPx > size.width || topPx > size.height || leftPx + wPx < 0f || topPx + hPx < 0f) return@forEach
                // Keep every box inside the page so nothing is clipped off the edge.
                val clampedLeft = leftPx.coerceIn(0f, (size.width - wPx).coerceAtLeast(0f))
                val clampedTop = topPx.coerceIn(0f, (size.height - hPx).coerceAtLeast(0f))
                placed.add(
                    PlacedBubble(
                        x = clampedLeft.toInt(),
                        y = clampedTop.toInt(),
                        w = wPx.toInt().coerceAtLeast(1),
                        h = hPx.toInt().coerceAtLeast(1),
                        padH = (wPx * 0.04f).coerceIn(2f, 10f),
                        padV = (hPx * 0.04f).coerceIn(1.5f, 8f),
                        radius = (minOf(wPx, hPx) * 0.14f).coerceIn(3f, 16f),
                        block = bubble,
                    )
                )
            }
            if (placed.isEmpty()) return@Box
            Layout(
                modifier = Modifier.fillMaxSize(),
                content = {
                    placed.forEach { item ->
                        val shape = RoundedCornerShape(with(density) { item.radius.toDp() })
                        val bgColor = Color(item.block.background)
                        val strokeColor = if (bgColor.luminance() > 0.5f) {
                            Color.Black.copy(alpha = 0.08f)
                        } else {
                            Color.White.copy(alpha = 0.14f)
                        }
                        Box(
                            modifier = Modifier
                                .clip(shape)
                                .background(bgColor)
                                .border(0.75.dp, strokeColor, shape)
                                .padding(
                                    horizontal = with(density) { item.padH.toDp() },
                                    vertical = with(density) { item.padV.toDp() },
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            BubbleText(
                                text = item.block.translated,
                                color = Color(item.block.foreground),
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                    }
                },
            ) { measurables, constraints ->
                val placeables = measurables.mapIndexed { index, measurable ->
                    val item = placed[index]
                    measurable.measure(Constraints.fixed(item.w, item.h))
                }
                layout(constraints.maxWidth, constraints.maxHeight) {
                    placeables.forEachIndexed { index, placeable ->
                        val item = placed[index]
                        placeable.place(item.x, item.y)
                    }
                }
            }
        }
    }
}

/** True when the text is written right-to-left (Persian, Arabic, Hebrew, Urdu...). */
private fun isRtlText(text: String): Boolean {
    for (ch in text) {
        when (Character.UnicodeBlock.of(ch)) {
            Character.UnicodeBlock.ARABIC,
            Character.UnicodeBlock.ARABIC_PRESENTATION_FORMS_A,
            Character.UnicodeBlock.ARABIC_PRESENTATION_FORMS_B,
            Character.UnicodeBlock.HEBREW,
            -> return true
            else -> {}
        }
        if (ch.isLetter()) return false
    }
    return false
}

/** Chooses the biggest font size (6sp..17sp) that fits the translated text inside the box. */
@Composable
private fun BubbleText(text: String, color: Color, modifier: Modifier = Modifier) {
    val measurer = rememberTextMeasurer()
    val rtl = remember(text) { isRtlText(text) }
    val direction = if (rtl) LayoutDirection.Rtl else LayoutDirection.Ltr
    val family = MaterialTheme.typography.bodyMedium.fontFamily
    BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
        val maxW = constraints.maxWidth
        val maxH = constraints.maxHeight
        if (maxW <= 0 || maxH <= 0) return@BoxWithConstraints
        val chosen = remember(text, maxW, maxH, rtl) {
            var size = 17f
            var picked = 6f
            while (size >= 6f) {
                val style = TextStyle(
                    fontSize = size.sp,
                    lineHeight = (size * 1.32f).sp,
                    fontWeight = FontWeight.Medium,
                    textAlign = TextAlign.Center,
                    fontFamily = family,
                )
                val layout = measurer.measure(
                    text = AnnotatedString(text),
                    style = style,
                    constraints = Constraints(maxWidth = maxW),
                    layoutDirection = direction,
                )
                if (layout.size.height <= maxH && layout.size.width <= maxW) {
                    picked = size
                    break
                }
                size -= 0.75f
            }
            picked
        }
        CompositionLocalProvider(LocalLayoutDirection provides direction) {
            Text(
                text = text,
                color = color,
                textAlign = TextAlign.Center,
                style = TextStyle(
                    fontSize = chosen.sp,
                    lineHeight = (chosen * 1.32f).sp,
                    fontWeight = FontWeight.Medium,
                    fontFamily = family,
                ),
                maxLines = max(1, (maxH / with(LocalDensity.current) { (chosen * 1.32f).sp.toPx() }.coerceAtLeast(1f)).roundToInt()),
                overflow = TextOverflow.Clip,
            )
        }
    }
}
