package com.vibecomics.app.data

import android.graphics.Bitmap
import com.vibecomics.app.core.QualityResource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Pure pixel math for the studio-grade image restoration & enhancement engine.
 * Zero Android dependencies so every stage is JVM unit-testable.
 *
 * Restoration Pipeline v5 (Artifact-Free, Exposure-Safe):
 *  1. analyze           - measures luminance percentiles, color saturation, & mood (dark vs faded)
 *  2. bilateralDenoise  - 8-neighbor edge-preserving luma + chroma denoise (keeps lineart razor-sharp)
 *  3. safeLevels        - conservative ratio-preserving levels with soft-knee highlight/shadow roll-off
 *                         (never blows out exposure, never turns dark night panels chalky/gray)
 *  4. naturalTone       - smooth S-curve filmic contrast + skin/neon-safe vibrance (no clipping)
 *  5. smartUnsharp      - 3x3 Gaussian unsharp mask with noise coring + local min/max anti-halo clamp
 *                         (restores crisp ink lines and typography with zero ringing or white halos)
 *  6. subtleClarity     - optional gentle mid-tone micro-contrast with strict shadow/highlight guards
 *  7. catmullRomScale   - crisp edge-aware resampling for small low-DPI scans (replaces blurry bilinear)
 */
object EnhanceLogic {
    fun clamp(v: Int): Int = if (v < 0) 0 else if (v > 255) 255 else v

    private fun clampF(v: Float): Float = if (v < 0f) 0f else if (v > 255f) 255f else v

    private fun luma(c: Int): Float =
        0.299f * ((c shr 16) and 0xFF) + 0.587f * ((c shr 8) and 0xFF) + 0.114f * (c and 0xFF)

    /** Lightweight summary of a page's exposure and color character. */
    data class ImageStats(
        val p1: Int,
        val p5: Int,
        val p50: Int,
        val p95: Int,
        val p99: Int,
        val meanChroma: Float,
        val isGrayscale: Boolean,
        val isDarkScene: Boolean,
        val isFaded: Boolean,
    )

    /** Samples up to ~40k pixels to determine safe restoration parameters without shifting mood. */
    fun analyze(pixels: IntArray, w: Int, h: Int): ImageStats {
        if (w <= 0 || h <= 0 || pixels.isEmpty()) {
            return ImageStats(0, 0, 128, 255, 255, 0f, isGrayscale = true, isDarkScene = false, isFaded = false)
        }
        val hist = IntArray(256)
        val stride = max(1, (w * h) / 40_000)
        var total = 0
        var chromaSum = 0f
        var i = 0
        while (i < pixels.size) {
            val c = pixels[i]
            if ((c ushr 24) != 0) {
                val r = (c shr 16) and 0xFF
                val g = (c shr 8) and 0xFF
                val b = c and 0xFF
                val l = (0.299f * r + 0.587f * g + 0.114f * b).roundToInt().coerceIn(0, 255)
                hist[l]++
                val mx = max(r, max(g, b))
                val mn = min(r, min(g, b))
                chromaSum += (mx - mn)
                total++
            }
            i += stride
        }
        if (total < 32) {
            return ImageStats(0, 0, 128, 255, 255, 0f, isGrayscale = true, isDarkScene = false, isFaded = false)
        }
        fun percentile(frac: Float): Int {
            val target = (total * frac).toInt().coerceIn(1, total)
            var acc = 0
            for (bin in 0..255) {
                acc += hist[bin]
                if (acc >= target) return bin
            }
            return 255
        }
        val p1 = percentile(0.01f)
        val p5 = percentile(0.05f)
        val p50 = percentile(0.50f)
        val p95 = percentile(0.95f)
        val p99 = percentile(0.99f)
        val meanChroma = chromaSum / total
        val isGrayscale = meanChroma < 6.5f
        // Intentional dark panels / night scenes have a dark median and low upper percentile.
        val isDarkScene = p50 < 85 && p95 < 205
        // A scan is genuinely faded only when BOTH shadows are lifted (washed blacks) or
        // dynamic range is compressed while still having bright paper/highlights.
        val isFaded = !isDarkScene && (p1 >= 18 || (p99 <= 236 && p50 >= 100 && (p99 - p1) < 200))
        return ImageStats(
            p1 = p1,
            p5 = p5,
            p50 = p50,
            p95 = p95,
            p99 = p99,
            meanChroma = meanChroma,
            isGrayscale = isGrayscale,
            isDarkScene = isDarkScene,
            isFaded = isFaded,
        )
    }

    /**
     * Separable box blur of luminance. O(w*h) regardless of radius.
     */
    fun boxBlurLuma(pixels: IntArray, w: Int, h: Int, radius: Int): FloatArray {
        val r = radius.coerceAtLeast(1)
        val src = FloatArray(w * h) { i ->
            val c = pixels[i]
            if ((c ushr 24) == 0) 0f else luma(c)
        }
        val tmp = FloatArray(w * h)
        val out = FloatArray(w * h)
        val div = (2 * r + 1).toFloat()
        for (y in 0 until h) {
            val row = y * w
            var sum = 0f
            for (k in -r..r) sum += src[row + k.coerceIn(0, w - 1)]
            for (x in 0 until w) {
                tmp[row + x] = sum / div
                val add = src[row + (x + r + 1).coerceIn(0, w - 1)]
                val sub = src[row + (x - r).coerceIn(0, w - 1)]
                sum += add - sub
            }
        }
        for (x in 0 until w) {
            var sum = 0f
            for (k in -r..r) sum += tmp[k.coerceIn(0, h - 1) * w + x]
            for (y in 0 until h) {
                out[y * w + x] = sum / div
                val add = tmp[(y + r + 1).coerceIn(0, h - 1) * w + x]
                val sub = tmp[(y - r).coerceIn(0, h - 1) * w + x]
                sum += add - sub
            }
        }
        return out
    }

    /**
     * Fast separable 3x3 Gaussian blur of luminance (`[1, 2, 1] / 4`).
     * Far cleaner than a 4-neighbor cross Laplacian — avoids diagonal ringing and aliasing.
     */
    private fun gaussian3BlurLuma(pixels: IntArray, w: Int, h: Int): FloatArray {
        val n = w * h
        val lumaBuf = FloatArray(n) { i ->
            val c = pixels[i]
            if ((c ushr 24) == 0) 0f else luma(c)
        }
        val tmp = FloatArray(n)
        for (y in 0 until h) {
            val row = y * w
            for (x in 0 until w) {
                val xl = (x - 1).coerceAtLeast(0)
                val xr = (x + 1).coerceAtMost(w - 1)
                tmp[row + x] = (lumaBuf[row + xl] + 2f * lumaBuf[row + x] + lumaBuf[row + xr]) * 0.25f
            }
        }
        val out = FloatArray(n)
        for (y in 0 until h) {
            val yu = (y - 1).coerceAtLeast(0) * w
            val ym = y * w
            val yd = (y + 1).coerceAtMost(h - 1) * w
            for (x in 0 until w) {
                out[ym + x] = (tmp[yu + x] + 2f * tmp[ym + x] + tmp[yd + x]) * 0.25f
            }
        }
        return out
    }

    /**
     * Halo-free Gaussian Unsharp Mask on luminance with noise coring and local min/max clamping.
     * - Flat areas stay byte-identical (dead-zone coring ignores noise/JPEG grain).
     * - Anti-halo clamp prevents ugly white/black ringing around ink lines and speech bubbles.
     * - Shadow/highlight taper prevents amplifying dust or dark compression blocks.
     */
    fun unsharp(pixels: IntArray, w: Int, h: Int, sharpen: Float): IntArray {
        if (w < 3 || h < 3 || sharpen <= 0f) return pixels
        val amount = sharpen.coerceIn(0f, 1f)
        val blur = gaussian3BlurLuma(pixels, w, h)
        val out = IntArray(pixels.size)
        // Gentler, natural sharpening multiplier; avoids harsh plastic lines.
        val gainScale = 1.05f * amount
        val maxDelta = 26f * amount
        // Noise coring threshold: flat tones & mild JPEG noise stay untouched.
        val coring = 2.6f
        for (y in 0 until h) {
            val yu = (y - 1).coerceAtLeast(0) * w
            val ym = y * w
            val yd = (y + 1).coerceAtMost(h - 1) * w
            for (x in 0 until w) {
                val idx = ym + x
                val c = pixels[idx]
                if ((c ushr 24) == 0) {
                    out[idx] = c
                    continue
                }
                val lc = luma(c)
                val detail = lc - blur[idx]
                val mag = abs(detail)
                if (mag <= coring) {
                    out[idx] = c
                    continue
                }
                // Local 3x3 luminance range for anti-halo overshoot clamping.
                val xl = (x - 1).coerceAtLeast(0)
                val xr = (x + 1).coerceAtMost(w - 1)
                var lMin = lc
                var lMax = lc
                val n0 = luma(pixels[yu + xl])
                val n1 = luma(pixels[yu + x])
                val n2 = luma(pixels[yu + xr])
                val n3 = luma(pixels[ym + xl])
                val n4 = luma(pixels[ym + xr])
                val n5 = luma(pixels[yd + xl])
                val n6 = luma(pixels[yd + x])
                val n7 = luma(pixels[yd + xr])
                if (n0 < lMin) lMin = n0 else if (n0 > lMax) lMax = n0
                if (n1 < lMin) lMin = n1 else if (n1 > lMax) lMax = n1
                if (n2 < lMin) lMin = n2 else if (n2 > lMax) lMax = n2
                if (n3 < lMin) lMin = n3 else if (n3 > lMax) lMax = n3
                if (n4 < lMin) lMin = n4 else if (n4 > lMax) lMax = n4
                if (n5 < lMin) lMin = n5 else if (n5 > lMax) lMax = n5
                if (n6 < lMin) lMin = n6 else if (n6 > lMax) lMax = n6
                if (n7 < lMin) lMin = n7 else if (n7 > lMax) lMax = n7

                val softGate = (mag - coring) / mag
                // Protect pure deep shadows and pure paper highlights from popping artifacts.
                val shadowGuard = ((lc + 4f) / 28f).coerceIn(0.35f, 1f)
                val highlightGuard = ((259f - lc) / 28f).coerceIn(0.35f, 1f)
                val envelope = min(shadowGuard, highlightGuard)

                var delta = detail * gainScale * softGate * envelope
                delta = delta.coerceIn(-maxDelta, maxDelta)

                // Anti-halo limiter: allow only a tiny controlled micro-overshoot proportional to edge contrast.
                val localRange = lMax - lMin
                val overshoot = min(8f * amount, localRange * 0.08f)
                val targetL = (lc + delta).coerceIn(lMin - overshoot, lMax + overshoot)
                val finalDelta = targetL - lc
                if (abs(finalDelta) < 0.5f) {
                    out[idx] = c
                    continue
                }
                val a = c and 0xFF000000.toInt()
                val r = ((c shr 16) and 0xFF)
                val g = ((c shr 8) and 0xFF)
                val b = (c and 0xFF)
                // Shift proportionally near extremes so colors never shift hue on bright edges.
                val nr = clamp((r + finalDelta).roundToInt())
                val ng = clamp((g + finalDelta).roundToInt())
                val nb = clamp((b + finalDelta).roundToInt())
                out[idx] = a or (nr shl 16) or (ng shl 8) or nb
            }
        }
        return out
    }

    /**
     * Smooth filmic S-curve contrast and natural vibrance (protects already saturated colors
     * and skin tones from neon clipping, preserves exact alpha and pure gray neutrality).
     */
    fun tone(
        pixels: IntArray,
        contrast: Float,
        saturation: Float,
        brightness: Int = 0,
    ): IntArray {
        if (pixels.isEmpty()) return pixels
        val out = IntArray(pixels.size)
        val c = contrast.coerceIn(0.5f, 1.5f)
        val s = saturation.coerceIn(0f, 1.6f)
        val vibranceAmt = s - 1f
        // Precompute smooth S-curve LUT so there is zero hard mid-tone clipping.
        val curve = FloatArray(256) { i ->
            val x = i / 255f
            val centered = x - 0.5f
            // Linear contrast blend modulated gently by a soft roll-off toward 0 and 1.
            val softWeight = 1f - 0.35f * (4f * centered * centered)
            val shaped = 0.5f + centered * (1f + (c - 1f) * softWeight) + brightness / 255f
            clampF(shaped * 255f)
        }
        for (i in pixels.indices) {
            val p = pixels[i]
            val a = (p ushr 24) and 0xFF
            if (a == 0) {
                out[i] = p
                continue
            }
            val r = ((p shr 16) and 0xFF).toFloat()
            val g = ((p shr 8) and 0xFF).toFloat()
            val b = (p and 0xFF).toFloat()
            val lum = 0.299f * r + 0.587f * g + 0.114f * b
            // Vibrance: gently lift muted colors more than already saturated colors.
            val mx = max(r, max(g, b))
            val mn = min(r, min(g, b))
            val curSat = if (mx > 0f) (mx - mn) / mx else 0f
            val effectiveSat = if (vibranceAmt > 0f) {
                1f + vibranceAmt * (1f - curSat * 0.65f)
            } else {
                s
            }
            val satR = clampF(lum + (r - lum) * effectiveSat)
            val satG = clampF(lum + (g - lum) * effectiveSat)
            val satB = clampF(lum + (b - lum) * effectiveSat)

            val nr = curve[satR.roundToInt().coerceIn(0, 255)].roundToInt()
            val ng = curve[satG.roundToInt().coerceIn(0, 255)].roundToInt()
            val nb = curve[satB.roundToInt().coerceIn(0, 255)].roundToInt()
            out[i] = (a shl 24) or (nr shl 16) or (ng shl 8) or nb
        }
        return out
    }

    /**
     * Exposure-safe Auto Levels:
     * - NEVER blows out dark/moody scenes or night panels.
     * - Only rescues genuinely faded/hazy scans (washed blacks or dim gray paper).
     * - Uses ratio-preserving luminance scaling with a soft-knee roll-off so colors never shift
     *   and highlights never clip to chalky flat white.
     */
    fun autoLevels(pixels: IntArray, w: Int, h: Int): IntArray =
        autoLevelsSafe(pixels, w, h, analyze(pixels, w, h), strengthScale = 1f)

    fun autoLevelsSafe(
        pixels: IntArray,
        w: Int,
        h: Int,
        stats: ImageStats,
        strengthScale: Float = 1f,
    ): IntArray {
        if (w <= 0 || h <= 0 || pixels.size < w * h || !stats.isFaded) return pixels
        // Conservative black/white point anchors so outliers & small bright sparks never skew exposure.
        val rawLo = stats.p1
        val rawHi = stats.p99
        val range = rawHi - rawLo
        if (range < 48 || (rawLo <= 10 && rawHi >= 244)) return pixels

        // Hard safety caps prevent aggressive brightness blasting!
        val lo = min(rawLo, 46)
        val hi = max(rawHi, 212)
        val safeRange = (hi - lo).coerceAtLeast(1)
        val gain = (255f / safeRange).coerceAtMost(1.32f)

        // Very gentle restoration blend: rescues haze without flattening original lighting.
        val baseStrength = when {
            range < 140 -> 0.45f
            range < 185 -> 0.32f
            else -> 0.20f
        } * strengthScale.coerceIn(0f, 1f)

        // Precompute smooth LUT mapping old luminance -> target luminance with highlight roll-off.
        val lutTarget = FloatArray(256)
        for (i in 0..255) {
            val l = i.toFloat()
            val mapped = clampF((l - lo) * gain)
            // Soft-knee blend keeps deep blacks & bright whites graceful.
            val blended = l + (mapped - l) * baseStrength
            lutTarget[i] = clampF(blended)
        }

        val out = IntArray(pixels.size)
        for (i in pixels.indices) {
            val p = pixels[i]
            if ((p ushr 24) == 0) {
                out[i] = p
                continue
            }
            val r = ((p shr 16) and 0xFF).toFloat()
            val g = ((p shr 8) and 0xFF).toFloat()
            val b = (p and 0xFF).toFloat()
            val lum = 0.299f * r + 0.587f * g + 0.114f * b
            val li = lum.roundToInt().coerceIn(0, 255)
            val newLum = lutTarget[li]
            val diff = newLum - lum
            if (abs(diff) < 0.4f) {
                out[i] = p
                continue
            }
            // Ratio-preserving scaling preserves original hue/saturation accurately!
            val a = p and 0xFF000000.toInt()
            if (lum > 12f) {
                val ratio = (newLum / lum).coerceIn(0.75f, 1.32f)
                val nr = clamp((r * ratio).roundToInt())
                val ng = clamp((g * ratio).roundToInt())
                val nb = clamp((b * ratio).roundToInt())
                out[i] = a or (nr shl 16) or (ng shl 8) or nb
            } else {
                val nr = clamp((r + diff).roundToInt())
                val ng = clamp((g + diff).roundToInt())
                val nb = clamp((b + diff).roundToInt())
                out[i] = a or (nr shl 16) or (ng shl 8) or nb
            }
        }
        return out
    }

    /**
     * Gentle mid-tone local contrast ("clarity"). Strictly fades near pure shadows & paper
     * highlights and caps every pixel delta so lineart and sky gradients stay silky-clean.
     */
    fun clarity(pixels: IntArray, w: Int, h: Int, strength: Float): IntArray {
        if (w < 5 || h < 5 || strength <= 0f) return pixels
        val amount = strength.coerceIn(0f, 0.35f)
        val blur = boxBlurLuma(pixels, w, h, 3)
        val out = IntArray(pixels.size)
        for (y in 0 until h) {
            for (x in 0 until w) {
                val idx = y * w + x
                val c = pixels[idx]
                if ((c ushr 24) == 0) {
                    out[idx] = c
                    continue
                }
                val lc = luma(c)
                val detail = lc - blur[idx]
                // Smooth bell-shaped mid-tone mask protects both ink blacks and paper whites.
                val lowFade = (lc / 56f).coerceIn(0f, 1f)
                val highFade = ((255f - lc) / 56f).coerceIn(0f, 1f)
                val envelope = lowFade * highFade
                val delta = (detail * amount * envelope).coerceIn(-12f, 12f)
                if (abs(delta) < 0.5f) {
                    out[idx] = c
                    continue
                }
                val a = c and 0xFF000000.toInt()
                val r = clamp(((c shr 16) and 0xFF) + delta.roundToInt())
                val g = clamp(((c shr 8) and 0xFF) + delta.roundToInt())
                val b = clamp((c and 0xFF) + delta.roundToInt())
                out[idx] = a or (r shl 16) or (g shl 8) or b
            }
        }
        return out
    }

    /**
     * Subtle medium-radius micro-contrast restoration for soft scans.
     * Kept conservative and gated so it never creates blotches or white borders.
     */
    fun detailBoost(pixels: IntArray, w: Int, h: Int, amount: Float): IntArray {
        if (w < 5 || h < 5 || amount <= 0f) return pixels
        val a = amount.coerceIn(0f, 0.6f) * 0.30f
        val blur = boxBlurLuma(pixels, w, h, 4)
        val out = IntArray(pixels.size)
        val cap = 14f
        for (y in 0 until h) {
            for (x in 0 until w) {
                val idx = y * w + x
                val c = pixels[idx]
                if ((c ushr 24) == 0) {
                    out[idx] = c
                    continue
                }
                val lc = luma(c)
                val detail = lc - blur[idx]
                val mag = abs(detail)
                val gate = if (mag < 5f) 0f else (mag - 5f) / mag
                val envelope = (lc / 48f).coerceIn(0f, 1f) * ((255f - lc) / 48f).coerceIn(0f, 1f)
                val delta = (detail * a * gate * envelope).coerceIn(-cap, cap)
                if (abs(delta) < 0.5f) {
                    out[idx] = c
                    continue
                }
                val al = c and 0xFF000000.toInt()
                val d = delta.roundToInt()
                val r = clamp(((c shr 16) and 0xFF) + d)
                val g = clamp(((c shr 8) and 0xFF) + d)
                val b = clamp((c and 0xFF) + d)
                out[idx] = al or (r shl 16) or (g shl 8) or b
            }
        }
        return out
    }

    /**
     * 8-Neighbor Bilateral Edge-Preserving Denoise (luma + optional chroma smoothing).
     * Eliminates JPEG ringing, scanner dust, and color blotches while preserving diagonal ink lines!
     */
    fun denoise(pixels: IntArray, w: Int, h: Int, strength: Float): IntArray =
        bilateralDenoise(pixels, w, h, strength, smoothChroma = true)

    fun bilateralDenoise(
        pixels: IntArray,
        w: Int,
        h: Int,
        strength: Float,
        smoothChroma: Boolean = true,
    ): IntArray {
        if (w < 3 || h < 3 || strength <= 0f) return pixels
        val amount = strength.coerceIn(0f, 1f)
        val out = IntArray(pixels.size)
        // Gaussian range falloff LUT (diff 0..255) for blazing fast bilateral weighting.
        val sigmaR = 14f + amount * 8f
        val invTwoSigmaSq = 1f / (2f * sigmaR * sigmaR)
        val rangeLut = FloatArray(256) { d -> exp(-(d * d) * invTwoSigmaSq) }
        // Slight chroma tolerance helps clean ugly JPEG color blocks on colored comics.
        val sigmaC = 22f + amount * 10f
        val invTwoSigmaCSq = 1f / (2f * sigmaC * sigmaC)
        val chromaLut = FloatArray(256) { d -> exp(-(d * d) * invTwoSigmaCSq) }

        val diagWeight = 0.707f
        for (y in 0 until h) {
            val yu = (y - 1).coerceAtLeast(0) * w
            val ym = y * w
            val yd = (y + 1).coerceAtMost(h - 1) * w
            for (x in 0 until w) {
                val idx = ym + x
                val c = pixels[idx]
                val alpha = c and 0xFF000000.toInt()
                if (alpha == 0) {
                    out[idx] = c
                    continue
                }
                val r0 = (c shr 16) and 0xFF
                val g0 = (c shr 8) and 0xFF
                val b0 = c and 0xFF
                val l0 = (0.299f * r0 + 0.587f * g0 + 0.114f * b0)
                val l0i = l0.roundToInt().coerceIn(0, 255)

                val xl = (x - 1).coerceAtLeast(0)
                val xr = (x + 1).coerceAtMost(w - 1)

                var lSum = l0 * 2.2f
                var lW = 2.2f
                var rSum = r0 * 2.2f
                var gSum = g0 * 2.2f
                var bSum = b0 * 2.2f
                var cW = 2.2f

                fun sample(p: Int, spatial: Float) {
                    if ((p ushr 24) == 0) return
                    val nr = (p shr 16) and 0xFF
                    val ng = (p shr 8) and 0xFF
                    val nb = p and 0xFF
                    val nl = 0.299f * nr + 0.587f * ng + 0.114f * nb
                    val dL = abs(nl - l0).roundToInt().coerceIn(0, 255)
                    val wl = spatial * rangeLut[dL]
                    lSum += nl * wl
                    lW += wl
                    if (smoothChroma && dL < 48) {
                        val dC = ((abs(nr - r0) + abs(ng - g0) + abs(nb - b0)) / 3).coerceIn(0, 255)
                        val wc = spatial * chromaLut[dC] * rangeLut[dL]
                        rSum += nr * wc
                        gSum += ng * wc
                        bSum += nb * wc
                        cW += wc
                    }
                }

                // Axial neighbors (weight 1.0)
                sample(pixels[yu + x], 1.0f)
                sample(pixels[yd + x], 1.0f)
                sample(pixels[ym + xl], 1.0f)
                sample(pixels[ym + xr], 1.0f)
                // Diagonal neighbors (weight 0.707) — preserves diagonal ink lines!
                sample(pixels[yu + xl], diagWeight)
                sample(pixels[yu + xr], diagWeight)
                sample(pixels[yd + xl], diagWeight)
                sample(pixels[yd + xr], diagWeight)

                val lFiltered = lSum / lW
                val lDelta = (lFiltered - l0) * amount
                if (smoothChroma) {
                    val cMix = (amount * 0.85f).coerceIn(0f, 1f)
                    val rf = r0 + (rSum / cW - r0) * cMix
                    val gf = g0 + (gSum / cW - g0) * cMix
                    val bf = b0 + (bSum / cW - b0) * cMix
                    val lf = 0.299f * rf + 0.587f * gf + 0.114f * bf
                    val shift = (l0 + lDelta - lf).coerceIn(-18f, 18f)
                    val nr = clamp((rf + shift).roundToInt())
                    val ng = clamp((gf + shift).roundToInt())
                    val nb = clamp((bf + shift).roundToInt())
                    out[idx] = alpha or (nr shl 16) or (ng shl 8) or nb
                } else {
                    val d = lDelta.coerceIn(-18f, 18f)
                    if (abs(d) < 0.5f) {
                        out[idx] = c
                    } else {
                        val di = d.roundToInt()
                        out[idx] = alpha or (clamp(r0 + di) shl 16) or (clamp(g0 + di) shl 8) or clamp(b0 + di)
                    }
                }
            }
        }
        return out
    }

    /**
     * Crisp Catmull-Rom / bicubic-style upscaler with overshoot clamping (zero halo ringing).
     * Used instead of blurry bilinear scaling for small low-resolution scans.
     */
    fun upscaleCrisp(src: IntArray, sw: Int, sh: Int, dw: Int, dh: Int): IntArray {
        if (sw < 2 || sh < 2 || dw <= 0 || dh <= 0) return src
        val out = IntArray(dw * dh)
        fun cubicWeight(t: Float): Float {
            val a = -0.5f
            val x = abs(t)
            return when {
                x <= 1f -> ((a + 2f) * x - (a + 3f)) * x * x + 1f
                x < 2f -> ((a * x - 5f * a) * x + 8f * a) * x - 4f * a
                else -> 0f
            }
        }
        val sxRatio = (sw - 1).toFloat() / max(1, dw - 1)
        val syRatio = (sh - 1).toFloat() / max(1, dh - 1)

        // Precompute horizontal indices & weights for speed.
        val xIdx = IntArray(dw * 4)
        val xW = FloatArray(dw * 4)
        for (dx in 0 until dw) {
            val fx = dx * sxRatio
            val ix = fx.toInt()
            val tx = fx - ix
            var sum = 0f
            for (k in -1..2) {
                val p = (ix + k).coerceIn(0, sw - 1)
                val w = cubicWeight(k - tx)
                xIdx[dx * 4 + k + 1] = p
                xW[dx * 4 + k + 1] = w
                sum += w
            }
            if (sum != 0f) {
                val inv = 1f / sum
                for (k in 0..3) xW[dx * 4 + k] *= inv
            }
        }

        // Separable horizontal pass into ARGB float buffers (tiny overhead since only used on small pages).
        val tmpA = FloatArray(dw * sh)
        val tmpR = FloatArray(dw * sh)
        val tmpG = FloatArray(dw * sh)
        val tmpB = FloatArray(dw * sh)
        for (y in 0 until sh) {
            val sRow = y * sw
            val dRow = y * dw
            for (dx in 0 until dw) {
                val base = dx * 4
                var a = 0f; var r = 0f; var g = 0f; var b = 0f
                var minR = 255f; var maxR = 0f
                var minG = 255f; var maxG = 0f
                var minB = 255f; var maxB = 0f
                for (k in 0..3) {
                    val c = src[sRow + xIdx[base + k]]
                    val w = xW[base + k]
                    val ca = ((c ushr 24) and 0xFF).toFloat()
                    val cr = ((c shr 16) and 0xFF).toFloat()
                    val cg = ((c shr 8) and 0xFF).toFloat()
                    val cb = (c and 0xFF).toFloat()
                    a += ca * w; r += cr * w; g += cg * w; b += cb * w
                    if (k == 1 || k == 2) {
                        if (cr < minR) minR = cr; if (cr > maxR) maxR = cr
                        if (cg < minG) minG = cg; if (cg > maxG) maxG = cg
                        if (cb < minB) minB = cb; if (cb > maxB) maxB = cb
                    }
                }
                // Overshoot clamp removes Catmull-Rom ringing around sharp black/white text!
                tmpA[dRow + dx] = clampF(a)
                tmpR[dRow + dx] = r.coerceIn(minR, maxR)
                tmpG[dRow + dx] = g.coerceIn(minG, maxG)
                tmpB[dRow + dx] = b.coerceIn(minB, maxB)
            }
        }

        // Vertical pass
        for (dy in 0 until dh) {
            val fy = dy * syRatio
            val iy = fy.toInt()
            val ty = fy - iy
            val y0 = (iy - 1).coerceIn(0, sh - 1) * dw
            val y1 = iy.coerceIn(0, sh - 1) * dw
            val y2 = (iy + 1).coerceIn(0, sh - 1) * dw
            val y3 = (iy + 2).coerceIn(0, sh - 1) * dw
            var w0 = cubicWeight(-1f - ty)
            var w1 = cubicWeight(-ty)
            var w2 = cubicWeight(1f - ty)
            var w3 = cubicWeight(2f - ty)
            val ws = w0 + w1 + w2 + w3
            if (ws != 0f) {
                val inv = 1f / ws
                w0 *= inv; w1 *= inv; w2 *= inv; w3 *= inv
            }
            val oRow = dy * dw
            for (dx in 0 until dw) {
                val a = clamp((tmpA[y0 + dx] * w0 + tmpA[y1 + dx] * w1 + tmpA[y2 + dx] * w2 + tmpA[y3 + dx] * w3).roundToInt())
                val minR = min(tmpR[y1 + dx], tmpR[y2 + dx])
                val maxR = max(tmpR[y1 + dx], tmpR[y2 + dx])
                val minG = min(tmpG[y1 + dx], tmpG[y2 + dx])
                val maxG = max(tmpG[y1 + dx], tmpG[y2 + dx])
                val minB = min(tmpB[y1 + dx], tmpB[y2 + dx])
                val maxB = max(tmpB[y1 + dx], tmpB[y2 + dx])
                val r = clamp((tmpR[y0 + dx] * w0 + tmpR[y1 + dx] * w1 + tmpR[y2 + dx] * w2 + tmpR[y3 + dx] * w3).coerceIn(minR, maxR).roundToInt())
                val g = clamp((tmpG[y0 + dx] * w0 + tmpG[y1 + dx] * w1 + tmpG[y2 + dx] * w2 + tmpG[y3 + dx] * w3).coerceIn(minG, maxG).roundToInt())
                val b = clamp((tmpB[y0 + dx] * w0 + tmpB[y1 + dx] * w1 + tmpB[y2 + dx] * w2 + tmpB[y3 + dx] * w3).coerceIn(minB, maxB).roundToInt())
                out[oRow + dx] = (a shl 24) or (r shl 16) or (g shl 8) or b
            }
        }
        return out
    }

    /**
     * Complete artifact-free restoration pipeline.
     */
    fun enhancePixels(
        pixels: IntArray,
        w: Int,
        h: Int,
        contrast: Float,
        saturation: Float,
        sharpen: Float,
    ): IntArray {
        if (w <= 0 || h <= 0 || pixels.size < w * h) return pixels
        val stats = analyze(pixels, w, h)
        val leveled = autoLevelsSafe(pixels, w, h, stats, strengthScale = 1f)
        val effSat = if (stats.isGrayscale) 1.0f else saturation
        val toned = tone(leveled, contrast, effSat)
        val clarified = if (sharpen >= 0.45f) clarity(toned, w, h, sharpen * 0.22f) else toned
        return unsharp(clarified, w, h, sharpen)
    }

    /**
     * Calibrated, natural per-level parameters:
     *  1 = Gentle  (subtle clean-up, preserves exact original character)
     *  2 = Balanced (crisp ink & clean paper, natural vibrance)
     *  3 = Studio  (full restoration with halo-free micro-contrast & denoise)
     */
    fun contrastFor(level: Int): Float = when {
        level >= 3 -> 1.11f
        level == 2 -> 1.07f
        else -> 1.04f
    }

    fun saturationFor(level: Int): Float = when {
        level >= 3 -> 1.14f
        level == 2 -> 1.08f
        else -> 1.04f
    }

    fun sharpenFor(level: Int): Float = when {
        level >= 3 -> 0.72f
        level == 2 -> 0.50f
        else -> 0.32f
    }
}

/** Applies studio-grade restoration to a decoded page bitmap. Never throws and never recycles the input. */
object ImageEnhancer {
    /** Resource profile used by the background pipeline (kept in sync with Preferences). */
    @Volatile
    var resourceMode: QualityResource = QualityResource.BALANCED

    /**
     * Runs on [Dispatchers.Default]. [resource] controls processing depth:
     *  - LOW:      exposure-safe levels + smooth S-curve + halo-free Gaussian sharpen (fast)
     *  - BALANCED: adds light bilateral edge-preserving denoise + gentle mid-tone clarity
     *  - HIGH:     full bilateral luma+chroma denoise + Catmull-Rom crisp upscale for tiny scans
     *              + gentle micro-contrast + anti-halo Gaussian sharpening
     */
    suspend fun enhance(
        src: Bitmap,
        level: Int,
        resource: QualityResource = resourceMode,
    ): Bitmap {
        if (level <= 0 || src.isRecycled) return src
        if (src.width < 3 || src.height < 3) return src
        return withContext(Dispatchers.Default) {
            runCatching {
                val srcW = src.width
                val srcH = src.height
                val baseBitmap = if (src.config == Bitmap.Config.ARGB_8888) src
                else src.copy(Bitmap.Config.ARGB_8888, false) ?: return@runCatching src
                var w = srcW
                var h = srcH
                var pixels = IntArray(w * h)
                baseBitmap.getPixels(pixels, 0, w, 0, 0, w, h)
                if (baseBitmap !== src) {
                    baseBitmap.recycle()
                }

                // Analyze BEFORE any modification so dark scenes and grayscale manga stay faithful.
                val stats = EnhanceLogic.analyze(pixels, w, h)

                // 1. Bilateral denoise FIRST (before sharpening or upscaling!) so JPEG ringing is never amplified.
                when (resource) {
                    QualityResource.HIGH -> {
                        pixels = EnhanceLogic.bilateralDenoise(
                            pixels = pixels,
                            w = w,
                            h = h,
                            strength = (0.34f + level * 0.08f).coerceAtMost(0.62f),
                            smoothChroma = !stats.isGrayscale,
                        )
                    }
                    QualityResource.BALANCED -> {
                        if (level >= 2) {
                            pixels = EnhanceLogic.bilateralDenoise(
                                pixels = pixels,
                                w = w,
                                h = h,
                                strength = 0.22f + level * 0.04f,
                                smoothChroma = !stats.isGrayscale,
                            )
                        }
                    }
                    QualityResource.LOW -> Unit
                }

                // 2. Crisp Catmull-Rom overshoot-clamped upscale only for genuinely small scans in HIGH mode.
                if (resource == QualityResource.HIGH && level >= 2 && max(w, h) < 1280) {
                    val scale = if (max(w, h) < 860) 1.5f else 1.25f
                    val nw = (w * scale).roundToInt().coerceAtMost(1920)
                    val nh = (h * scale).roundToInt().coerceAtMost(2800)
                    if (nw > w && nh > h) {
                        pixels = EnhanceLogic.upscaleCrisp(pixels, w, h, nw, nh)
                        w = nw
                        h = nh
                    }
                }

                // 3. Exposure-safe levels (strictly skips dark/moody scenes, ratio-preserving).
                val levelStrength = when (level) {
                    1 -> 0.65f
                    2 -> 0.85f
                    else -> 1.0f
                }
                pixels = EnhanceLogic.autoLevelsSafe(pixels, w, h, stats, strengthScale = levelStrength)

                // 4. Filmic S-curve contrast + vibrance (keeps B&W manga neutral, protects skin tones & highlights).
                val contrast = EnhanceLogic.contrastFor(level)
                val saturation = if (stats.isGrayscale) 1.0f else EnhanceLogic.saturationFor(level)
                pixels = EnhanceLogic.tone(pixels, contrast, saturation)

                // 5. Gentle mid-tone clarity BEFORE final sharpening so halos are never stacked.
                val sharpen = EnhanceLogic.sharpenFor(level)
                if (resource != QualityResource.LOW) {
                    pixels = EnhanceLogic.clarity(pixels, w, h, sharpen * 0.20f)
                }
                if (resource == QualityResource.HIGH && level >= 3) {
                    pixels = EnhanceLogic.detailBoost(pixels, w, h, 0.28f)
                }

                // 6. Final halo-free Gaussian unsharp mask with noise coring and local min/max clamp.
                val finalSharpen = if (resource == QualityResource.LOW) sharpen * 0.78f else sharpen
                pixels = EnhanceLogic.unsharp(pixels, w, h, finalSharpen)

                val outBitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                outBitmap.setPixels(pixels, 0, w, 0, 0, w, h)
                outBitmap
            }.getOrElse { src }
        }
    }
}
