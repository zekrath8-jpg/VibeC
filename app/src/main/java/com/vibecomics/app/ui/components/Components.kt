package com.vibecomics.app.ui.components

import android.graphics.Bitmap
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vibecomics.app.LocalApp
import com.vibecomics.app.R
import com.vibecomics.app.core.BgStyle
import com.vibecomics.app.core.ComicKind
import com.vibecomics.app.data.PageCache
import com.vibecomics.app.ui.theme.Accent
import com.vibecomics.app.ui.theme.AccentDeep
import com.vibecomics.app.ui.theme.Amber
import com.vibecomics.app.ui.theme.AccentSoft
import com.vibecomics.app.ui.theme.Bg
import com.vibecomics.app.ui.theme.BrandGradient
import com.vibecomics.app.ui.theme.GlassHi
import com.vibecomics.app.ui.theme.GlassLo
import com.vibecomics.app.ui.theme.Ice
import com.vibecomics.app.ui.theme.Ink
import com.vibecomics.app.ui.theme.Line
import com.vibecomics.app.ui.theme.LineStrong
import com.vibecomics.app.ui.theme.Muted
import com.vibecomics.app.ui.theme.Surface1
import com.vibecomics.app.ui.theme.Surface2
import com.vibecomics.app.ui.theme.Surface3
import com.vibecomics.app.ui.theme.ThemeGlow
import kotlinx.coroutines.delay
import kotlin.math.cos
import kotlin.math.sin

/**
 * Deep obsidian canvas: a single slow cool glow, faint grid, drifting star dust and a
 * heavy vignette. Rich but cheap: one Canvas, no bitmaps, loops seamlessly.
 */
private fun mix(a: Color, b: Color, t: Float): Color = Color(
    red = a.red + (b.red - a.red) * t,
    green = a.green + (b.green - a.green) * t,
    blue = a.blue + (b.blue - a.blue) * t,
    alpha = 1f,
)

@Composable
fun AuroraBackground(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val style = LocalApp.current.prefs.bgStyle
    if (style == BgStyle.AMOLED) {
        Box(modifier.fillMaxSize().background(Color.Black)) { content() }
        return
    }
    if (style == BgStyle.CALM) {
        Box(modifier.fillMaxSize().background(Bg)) {
            Canvas(Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                drawRect(
                    brush = Brush.verticalGradient(
                        listOf(Color(0xFF08080F), Bg, Color(0xFF010102)),
                        startY = 0f,
                        endY = h,
                    )
                )
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(Accent.copy(alpha = 0.20f), Accent.copy(alpha = 0.04f), Color.Transparent),
                        center = Offset(w * 0.12f, h * 0.02f),
                        radius = w * 0.95f,
                    )
                )
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(Ice.copy(alpha = 0.06f), Color.Transparent),
                        center = Offset(w * 0.98f, h * 0.9f),
                        radius = w * 0.8f,
                    )
                )
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(Color.Transparent, Color(0xD9000104)),
                        center = Offset(w * 0.5f, h * 0.42f),
                        radius = maxOf(w, h) * 0.82f,
                    )
                )
            }
            content()
        }
        return
    }
    val glow = ThemeGlow
    if (style == BgStyle.GRADIENT) {
        Box(modifier.fillMaxSize().background(Bg)) {
            Canvas(Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                drawRect(
                    brush = Brush.linearGradient(
                        listOf(
                            mix(AccentDeep, Color.Black, 0.55f),
                            Bg,
                            mix(Ice, Color.Black, 0.72f),
                            Color(0xFF010102),
                        ),
                        start = Offset(0f, 0f),
                        end = Offset(w, h),
                    )
                )
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(Accent.copy(alpha = 0.26f * glow), Color.Transparent),
                        center = Offset(w * 0.85f, h * 0.10f),
                        radius = w * 0.9f,
                    )
                )
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(Ice.copy(alpha = 0.16f * glow), Color.Transparent),
                        center = Offset(w * 0.10f, h * 0.92f),
                        radius = w * 0.85f,
                    )
                )
            }
            content()
        }
        return
    }
    if (style == BgStyle.NEON) {
        Box(modifier.fillMaxSize().background(Color(0xFF020205))) {
            Canvas(Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                drawRect(
                    brush = Brush.verticalGradient(listOf(Color(0xFF05050B), Color(0xFF020205))),
                )
                val step = 64.dp.toPx()
                var gx = 0f
                while (gx < w) {
                    drawLine(Accent.copy(alpha = 0.10f * glow + 0.02f), Offset(gx, 0f), Offset(gx, h), 1f)
                    gx += step
                }
                var gy = 0f
                while (gy < h) {
                    drawLine(Accent.copy(alpha = 0.10f * glow + 0.02f), Offset(0f, gy), Offset(w, gy), 1f)
                    gy += step
                }
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(Accent.copy(alpha = 0.30f * glow), Accent.copy(alpha = 0.06f * glow), Color.Transparent),
                        center = Offset(w * 0.5f, h * 0.0f),
                        radius = w * 1.05f,
                    )
                )
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(Ice.copy(alpha = 0.22f * glow), Color.Transparent),
                        center = Offset(w * 0.9f, h * 0.92f),
                        radius = w * 0.8f,
                    )
                )
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(Color.Transparent, Color(0xE6000000)),
                        center = Offset(w * 0.5f, h * 0.45f),
                        radius = maxOf(w, h) * 0.85f,
                    )
                )
            }
            content()
        }
        return
    }
    if (style == BgStyle.MESH) {
        Box(modifier.fillMaxSize().background(Color(0xFF030306))) {
            Canvas(Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(Accent.copy(alpha = 0.34f * glow + 0.04f), Color.Transparent),
                        center = Offset(w * 0.12f, h * 0.08f),
                        radius = w * 0.85f,
                    )
                )
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(Ice.copy(alpha = 0.26f * glow + 0.03f), Color.Transparent),
                        center = Offset(w * 0.92f, h * 0.22f),
                        radius = w * 0.8f,
                    )
                )
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(Amber.copy(alpha = 0.14f * glow), Color.Transparent),
                        center = Offset(w * 0.25f, h * 0.88f),
                        radius = w * 0.85f,
                    )
                )
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(AccentDeep.copy(alpha = 0.32f * glow + 0.04f), Color.Transparent),
                        center = Offset(w * 0.78f, h * 0.78f),
                        radius = w * 0.9f,
                    )
                )
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(Color.Transparent, Color(0xCC000000)),
                        center = Offset(w * 0.5f, h * 0.45f),
                        radius = maxOf(w, h) * 0.9f,
                    )
                )
            }
            content()
        }
        return
    }
    Box(modifier.fillMaxSize().background(Bg)) {
        // Static base: gradient, light beam, grid and star dust. Drawn once, never per frame.
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            drawRect(
                brush = Brush.verticalGradient(
                    listOf(Color(0xFF06060C), Bg, Color(0xFF010102)),
                    startY = 0f,
                    endY = h,
                )
            )
            val beam = Path().apply {
                moveTo(0f, h * 0.72f)
                lineTo(w * 0.9f, 0f)
                lineTo(w * 1.0f, 0f)
                lineTo(0f, h * 0.9f)
                close()
            }
            drawPath(
                path = beam,
                brush = Brush.linearGradient(
                    listOf(Color.Transparent, Color.White.copy(alpha = 0.018f), Color.Transparent),
                    start = Offset(0f, h),
                    end = Offset(w, 0f),
                ),
            )
            val step = 72.dp.toPx()
            var gx = 0f
            while (gx < w) {
                drawLine(Color.White.copy(alpha = 0.016f), Offset(gx, 0f), Offset(gx, h), 1f)
                gx += step
            }
            var gy = 0f
            while (gy < h) {
                drawLine(Color.White.copy(alpha = 0.016f), Offset(0f, gy), Offset(w, gy), 1f)
                gy += step
            }
            for (i in 0 until 36) {
                val fx = ((sin(i * 12.9898 + 4.1) * 43758.5453) % 1.0 + 1.0) % 1.0
                val fy = ((sin(i * 78.233 + 1.7) * 12543.123) % 1.0 + 1.0) % 1.0
                val alpha = 0.06f + 0.12f * ((i * 37 % 11) / 10f)
                val radius = if (i % 7 == 0) 2.0f else 1.1f
                drawCircle(
                    color = if (i % 3 == 0) AccentSoft.copy(alpha = alpha) else Color.White.copy(alpha = alpha),
                    radius = radius,
                    center = Offset(fx.toFloat() * w, fy.toFloat() * h),
                )
            }
        }
        // Static atmospheric glows cached cleanly in a single layer with zero per-frame GPU redraw.
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(Accent.copy(alpha = 0.20f), Accent.copy(alpha = 0.04f), Color.Transparent),
                    center = Offset(w * 0.14f, h * 0.05f),
                    radius = w * 0.95f,
                )
            )
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(Ice.copy(alpha = 0.07f), Color.Transparent),
                    center = Offset(w * 0.94f, h * 0.86f),
                    radius = w * 0.8f,
                )
            )
        }
        // Heavy vignette keeps focus centered and the look truly dark.
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(Color.Transparent, Color(0xD9000104)),
                    center = Offset(w * 0.5f, h * 0.42f),
                    radius = maxOf(w, h) * 0.82f,
                )
            )
        }
        content()
    }
}

/** Adds a springy press-down scale to any clickable. */
@Composable
fun Modifier.pressable(
    onClick: () -> Unit,
    enabled: Boolean = true,
    scaleDown: Float = 0.96f,
): Modifier {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) scaleDown else 1f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = 650f),
        label = "pressScale",
    )
    return this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .clickable(
            interactionSource = interaction,
            indication = null,
            enabled = enabled,
            onClick = onClick,
        )
}

/**
 * Smooth staggered entrance animation (fade + gentle rise + subtle scale).
 * Runs once on composition via GPU graphicsLayer so scrolling stays silky-smooth.
 */
fun Modifier.staggeredReveal(
    index: Int = 0,
    offsetDp: Float = 10f,
    stepMs: Int = 18,
): Modifier = composed {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        val wait = (index.coerceIn(0, 4) * stepMs).toLong()
        if (wait > 0L) delay(wait)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing),
        )
    }
    this.graphicsLayer {
        val p = progress.value
        alpha = p.coerceIn(0f, 1f)
        translationY = (1f - p) * offsetDp.dp.toPx()
    }
}

/** Kept as a zero-overhead modifier to avoid 20+ simultaneous infinite GPU animations across screens. */
fun Modifier.ambientBreath(
    minAlpha: Float = 0.65f,
    maxAlpha: Float = 1f,
    durationMs: Int = 2600,
): Modifier = this

/** Kept as a zero-overhead modifier to avoid per-frame Brush shader allocations on cards and CTAs. */
fun Modifier.sheenSweep(
    alpha: Float = 0.14f,
    durationMs: Int = 3400,
    delayMs: Int = 1200,
): Modifier = this

/** App mark: obsidian tile with soft pulsing halo, gradient hairline and the book-spark glyph. */
@Composable
fun BrandMark(size: Dp = 40.dp) {
    Box(contentAlignment = Alignment.Center) {
        Box(
            modifier = Modifier
                .size(size + 10.dp)
                .ambientBreath(minAlpha = 0.38f, maxAlpha = 0.85f, durationMs = 2800)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        listOf(Accent.copy(alpha = 0.42f), Accent.copy(alpha = 0.08f), Color.Transparent)
                    )
                )
        )
        Box(
            modifier = Modifier
                .size(size)
                .shadow(
                    elevation = 10.dp,
                    shape = RoundedCornerShape(size * 0.30f),
                    spotColor = Accent.copy(alpha = 0.55f),
                    ambientColor = AccentDeep.copy(alpha = 0.45f),
                )
                .clip(RoundedCornerShape(size * 0.30f))
                .background(Brush.linearGradient(listOf(Color(0xFF1A1E3D), Color(0xFF07070F))))
                .border(
                    1.dp,
                    Brush.linearGradient(listOf(AccentSoft.copy(alpha = 0.85f), Accent.copy(alpha = 0.45f), Line)),
                    RoundedCornerShape(size * 0.30f),
                ),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                painter = painterResource(R.drawable.ic_brand),
                contentDescription = null,
                modifier = Modifier.size(size * 0.78f),
            )
        }
    }
}

@Composable
fun GradientText(
    text: String,
    modifier: Modifier = Modifier,
    size: Int = 28,
    weight: FontWeight = FontWeight.Bold,
    style: androidx.compose.ui.text.TextStyle = MaterialTheme.typography.headlineLarge,
) {
    Text(
        text = text,
        modifier = modifier,
        style = style.copy(
            brush = Brush.linearGradient(listOf(Color.White, AccentSoft)),
            fontSize = size.sp,
            fontWeight = weight,
        ),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}

/** Glassy card: deep surface, gradient hairline border, soft inner top light. */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    shape: RoundedCornerShape = RoundedCornerShape(24.dp),
    onClick: (() -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    content: @Composable () -> Unit,
) {
    val base = modifier
        .shadow(10.dp, shape, ambientColor = Accent.copy(alpha = 0.16f), spotColor = Color.Black.copy(alpha = 0.55f))
        .clip(shape)
        .background(Brush.verticalGradient(listOf(GlassHi, GlassLo)))
        .border(
            1.dp,
            Brush.linearGradient(listOf(LineStrong, Line, Color.Transparent)),
            shape,
        )
    Box(modifier = if (onClick != null) base.pressable(onClick = onClick, scaleDown = 0.98f) else base) {
        Box(Modifier.padding(contentPadding)) { content() }
    }
}

/**
 * Luxe glass panel used across every screen: soft vertical gradient, one accent hairline and
 * a faint inner highlight along the top edge. Replaces the old flat surfaces so the whole
 * app reads as one design system.
 */
@Composable
fun GlassPanel(
    modifier: Modifier = Modifier,
    shape: RoundedCornerShape = RoundedCornerShape(26.dp),
    padding: PaddingValues = PaddingValues(16.dp),
    accentBorder: Boolean = false,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = 16.dp,
                shape = shape,
                ambientColor = Accent.copy(alpha = 0.22f),
                spotColor = Color.Black.copy(alpha = 0.65f),
            )
            .clip(shape)
            .background(Brush.verticalGradient(listOf(GlassHi.copy(alpha = 0.96f), GlassLo.copy(alpha = 0.98f))))
            .border(
                1.dp,
                Brush.linearGradient(
                    listOf(
                        if (accentBorder) Accent.copy(alpha = 0.55f) else LineStrong,
                        Line,
                        Color.Transparent,
                    )
                ),
                shape,
            ),
    ) {
        // Thin specular highlight line on top of every panel for a polished glass edge.
        Box(
            Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            Color.Transparent,
                            (if (accentBorder) AccentSoft else Color.White).copy(alpha = 0.22f),
                            Color.Transparent,
                        )
                    )
                )
        )
        Box(Modifier.padding(padding), content = content)
    }
}

/**
 * Big screen title block: optional eyebrow label, gradient title and a muted subtitle.
 * Trailing actions sit in their own weight so they can never overlap the title.
 */
@Composable
fun ScreenHeader(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    eyebrow: String? = null,
    trailing: @Composable RowScope.() -> Unit = {},
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            if (!eyebrow.isNullOrBlank()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier
                            .size(width = 16.dp, height = 2.dp)
                            .clip(RoundedCornerShape(50))
                            .background(Brush.horizontalGradient(BrandGradient))
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = eyebrow,
                        style = MaterialTheme.typography.labelSmall,
                        color = AccentSoft.copy(alpha = 0.95f),
                    )
                }
                Spacer(Modifier.height(4.dp))
            }
            GradientText(
                text = title,
                size = 29,
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.fillMaxWidth(),
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(Modifier.height(3.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = Muted,
                )
            }
        }
        Spacer(Modifier.width(10.dp))
        trailing()
    }
}

/**
 * A group of small selectable chips that wrap to the next line instead of overflowing.
 * Used for every settings selector so buttons stay readable on narrow screens.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ChipFlow(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        content()
    }
}

/**
 * Whisper-smooth breathing glass placeholder used while covers load.
 * Animates only layer alpha so grids stay fluid and zero-jank.
 */
@Composable
fun Modifier.shimmer(shape: RoundedCornerShape): Modifier = this
    .clip(shape)
    .background(
        Brush.linearGradient(
            colors = listOf(Color(0xFF1B1B2B), Color(0xFF0E0E17), Color(0xFF171726)),
            start = Offset(0f, 0f),
            end = Offset(600f, 500f),
        )
    )
    .border(1.dp, Line, shape)
    .ambientBreath(minAlpha = 0.58f, maxAlpha = 1f, durationMs = 1300)

@Composable
fun GradientButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
) {
    val shape = RoundedCornerShape(50)
    Row(
        modifier = modifier
            .shadow(
                elevation = if (enabled) 12.dp else 0.dp,
                shape = shape,
                ambientColor = Accent.copy(alpha = 0.55f),
                spotColor = AccentDeep.copy(alpha = 0.65f),
            )
            .pressable(onClick = onClick, enabled = enabled, scaleDown = 0.94f)
            .clip(shape)
            .background(
                if (enabled) Brush.linearGradient(listOf(AccentDeep, Accent, AccentSoft))
                else Brush.linearGradient(listOf(Surface2, Surface2))
            )
            .then(if (enabled) Modifier.sheenSweep(alpha = 0.22f, durationMs = 2600, delayMs = 1400) else Modifier)
            .border(1.dp, if (enabled) Color.White.copy(alpha = 0.30f) else Line, shape)
            .padding(horizontal = 24.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        if (icon != null) {
            Icon(icon, null, tint = if (enabled) Color.White else Muted, modifier = Modifier.size(20.dp))
            Spacer(Modifier.size(8.dp))
        }
        Text(
            text = text,
            color = if (enabled) Color.White else Muted,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold, fontSize = 15.sp),
        )
    }
}

@Composable
fun GhostButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
) {
    val shape = RoundedCornerShape(50)
    Row(
        modifier = modifier
            .pressable(onClick = onClick)
            .clip(shape)
            .background(Color.White.copy(alpha = 0.04f))
            .border(1.dp, Line, shape)
            .padding(horizontal = 20.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        if (icon != null) {
            Icon(icon, null, tint = Ink, modifier = Modifier.size(18.dp))
            Spacer(Modifier.size(8.dp))
        }
        Text(text, color = Ink, style = MaterialTheme.typography.labelLarge)
    }
}

/** Small selectable chip used across reader settings, filters and quick rows. */
@Composable
fun SelectChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
) {
    val shape = RoundedCornerShape(50)
    val bg by animateFloatAsState(if (selected) 1f else 0f, tween(180), label = "chipBg")
    Row(
        modifier = modifier
            .shadow(
                elevation = if (selected) 6.dp else 0.dp,
                shape = shape,
                ambientColor = Accent.copy(alpha = 0.45f),
                spotColor = AccentDeep.copy(alpha = 0.5f),
            )
            .pressable(onClick = onClick, scaleDown = 0.94f)
            .clip(shape)
            .background(
                if (selected) Brush.linearGradient(listOf(AccentSoft, Accent, AccentDeep))
                else Brush.linearGradient(listOf(Color.White.copy(alpha = 0.075f), Color.White.copy(alpha = 0.025f)))
            )
            .border(
                1.dp,
                if (selected) Color.White.copy(alpha = 0.24f) else Line,
                shape,
            )
            .padding(horizontal = 15.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) Color.White else if (bg > 0.5f) Ink else Muted,
                modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.size(6.dp))
        }
        Text(
            text = text,
            color = if (selected) Color.White else Ink,
            style = MaterialTheme.typography.labelMedium,
            maxLines = 1,
        )
    }
}

/** Compact square icon tile with tinted glass background. */
@Composable
fun IconTile(
    icon: ImageVector,
    tint: Color = Accent,
    size: Dp = 40.dp,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .size(size)
            .shadow(5.dp, RoundedCornerShape(size * 0.32f), ambientColor = tint.copy(alpha = 0.35f), spotColor = Color.Black.copy(alpha = 0.5f))
            .clip(RoundedCornerShape(size * 0.32f))
            .background(
                Brush.verticalGradient(
                    listOf(tint.copy(alpha = 0.30f), tint.copy(alpha = 0.08f))
                )
            )
            .border(1.dp, tint.copy(alpha = 0.32f), RoundedCornerShape(size * 0.32f)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(size * 0.5f))
    }
}

/** Async cover image for a comic file or folder. Fades in when decoded, shimmers while loading. */
@Composable
fun CoverThumb(
    path: String,
    kind: ComicKind,
    modifier: Modifier = Modifier,
    corner: Dp = 18.dp,
) {
    val bitmap by produceState<Bitmap?>(initialValue = null, path) {
        value = PageCache.coverFor(path, kind)
    }
    val shape = RoundedCornerShape(corner)
    Box(
        modifier = modifier
            .clip(shape)
            .background(Brush.linearGradient(listOf(Color(0xFF1A1D33), Color(0xFF08080F)))),
        contentAlignment = Alignment.Center,
    ) {
        val bmp = bitmap
        if (bmp == null || bmp.isRecycled) {
            Box(Modifier.fillMaxSize().shimmer(shape)) {
                Icon(
                    imageVector = Icons.Rounded.AutoStories,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.22f),
                    modifier = Modifier.align(Alignment.Center).size(30.dp),
                )
            }
        }
        AnimatedVisibility(
            visible = bmp != null && !bmp.isRecycled,
            enter = fadeIn(tween(280)),
        ) {
            if (bmp != null) {
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
    }
}

@Composable
fun SectionHeader(title: String, modifier: Modifier = Modifier, trailing: @Composable RowScope.() -> Unit = {}) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            Box(
                Modifier
                    .size(width = 3.dp, height = 17.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Brush.verticalGradient(BrandGradient))
            )
            Spacer(Modifier.width(8.dp))
            Text(title, style = MaterialTheme.typography.titleMedium, color = Ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        trailing()
    }
}

@Composable
fun EmptyState(
    icon: ImageVector,
    title: String,
    body: String,
    modifier: Modifier = Modifier,
    actions: @Composable () -> Unit = {},
) {
    val infinite = rememberInfiniteTransition(label = "emptyFloat")
    val floatY by infinite.animateFloat(
        initialValue = -4f,
        targetValue = 4f,
        animationSpec = infiniteRepeatable(
            animation = tween(2600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "floatY",
    )
    Column(
        modifier = modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Box(
                modifier = Modifier
                    .size(116.dp)
                    .ambientBreath(minAlpha = 0.25f, maxAlpha = 0.72f, durationMs = 2600)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            listOf(Accent.copy(alpha = 0.28f), Accent.copy(alpha = 0.05f), Color.Transparent),
                        )
                    )
            )
            Box(
                modifier = Modifier
                    .size(86.dp)
                    .graphicsLayer { translationY = floatY.dp.toPx() }
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            listOf(Accent.copy(alpha = 0.36f), Accent.copy(alpha = 0.10f), Color.Transparent),
                        )
                    )
                    .border(1.dp, AccentSoft.copy(alpha = 0.35f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, null, tint = AccentSoft, modifier = Modifier.size(36.dp))
            }
        }
        Spacer(Modifier.height(16.dp))
        Text(title, style = MaterialTheme.typography.titleLarge, color = Ink, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        if (body.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium,
                color = Muted,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
        }
        Spacer(Modifier.height(20.dp))
        actions()
    }
}

/** Reusable dark page section title with accent tick. */
@Composable
fun AccentLabel(text: String, modifier: Modifier = Modifier) {
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .size(width = 3.dp, height = 12.dp)
                .clip(RoundedCornerShape(50))
                .background(Brush.verticalGradient(BrandGradient))
        )
        Spacer(Modifier.size(7.dp))
        Text(text, style = MaterialTheme.typography.labelMedium, color = AccentSoft.copy(alpha = 0.9f))
    }
}
