package com.example.data

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/**
 * Real multi-pass on-device Cartoon / Anime / Comic / Pixel-Art / Watercolor stylizer.
 * Uses edge-preserving bilateral smoothing, style-tuned cel-shading quantization,
 * and Sobel edge ink contours so uploaded photos ALWAYS genuinely transform into
 * crisp cartoon illustrations even when Cloud AI is offline or rate-limited.
 */
object CartoonizerEngine {

    fun cartoonizeBitmap(
        source: Bitmap,
        style: StickerAiStyle = StickerAiStyle.CARTOON_3D,
        targetMaxSide: Int = 512
    ): Bitmap {
        val scaled = scalePreservingAspect(source, targetMaxSide.coerceIn(192, 512))
        val w = scaled.width
        val h = scaled.height

        if (style == StickerAiStyle.PIXEL_ART) {
            return applyPixelArtStyle(scaled, source)
        }

        // Step 1: Boost saturation & comic vibrancy before cel-shading
        val boosted = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val sat = when (style) {
            StickerAiStyle.CARTOON_3D -> 1.48f
            StickerAiStyle.CHIBI_ANIME -> 1.42f
            StickerAiStyle.DESI_COMIC -> 1.65f
            StickerAiStyle.NEON_3D -> 1.75f
            StickerAiStyle.WATERCOLOR -> 1.28f
            StickerAiStyle.RETRO_BOLLY -> 1.55f
            StickerAiStyle.SIGMA_MINIMAL -> 1.15f
            StickerAiStyle.PIXEL_ART -> 1.5f
        }
        val contrast = when (style) {
            StickerAiStyle.SIGMA_MINIMAL -> 1.32f
            StickerAiStyle.DESI_COMIC -> 1.24f
            StickerAiStyle.CARTOON_3D -> 1.18f
            else -> 1.16f
        }
        val cm = ColorMatrix().apply { setSaturation(sat) }
        val translate = (-0.5f * contrast + 0.5f) * 255f
        cm.postConcat(
            ColorMatrix(
                floatArrayOf(
                    contrast, 0f, 0f, 0f, translate,
                    0f, contrast, 0f, 0f, translate,
                    0f, 0f, contrast, 0f, translate,
                    0f, 0f, 0f, 1f, 0f
                )
            )
        )
        Canvas(boosted).drawBitmap(
            scaled,
            0f,
            0f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { colorFilter = ColorMatrixColorFilter(cm) }
        )

        val rawPixels = IntArray(w * h)
        boosted.getPixels(rawPixels, 0, w, 0, 0, w, h)
        boosted.recycle()
        if (scaled !== source) scaled.recycle()

        // Step 2: Two passes of edge-preserving bilateral smoothing (flattens skin/surfaces like cartoon paint)
        val pass1 = bilateralSmooth(rawPixels, w, h, rangeThreshold = 42)
        val smooth = bilateralSmooth(pass1, w, h, rangeThreshold = 34)

        // Step 3: Compute luminance map for Sobel comic ink line detection
        val lum = IntArray(w * h)
        for (i in smooth.indices) {
            val c = smooth[i]
            lum[i] = (Color.red(c) * 299 + Color.green(c) * 587 + Color.blue(c) * 114) / 1000
        }

        // Step 4: Cel-shading quantization + Sobel comic ink outlines
        val quantStep = when (style) {
            StickerAiStyle.CARTOON_3D -> 38
            StickerAiStyle.CHIBI_ANIME -> 42
            StickerAiStyle.DESI_COMIC -> 48
            StickerAiStyle.NEON_3D -> 40
            StickerAiStyle.WATERCOLOR -> 34
            StickerAiStyle.RETRO_BOLLY -> 46
            StickerAiStyle.SIGMA_MINIMAL -> 56
            StickerAiStyle.PIXEL_ART -> 48
        }
        val edgeThreshold = when (style) {
            StickerAiStyle.DESI_COMIC, StickerAiStyle.CHIBI_ANIME -> 68
            StickerAiStyle.SIGMA_MINIMAL -> 62
            StickerAiStyle.WATERCOLOR -> 95
            else -> 76
        }
        val inkColor = when (style) {
            StickerAiStyle.NEON_3D -> Color.rgb(12, 24, 38)
            StickerAiStyle.WATERCOLOR -> Color.rgb(42, 34, 52)
            else -> Color.rgb(18, 18, 24)
        }
        val inkR = Color.red(inkColor)
        val inkG = Color.green(inkColor)
        val inkB = Color.blue(inkColor)

        val outPixels = IntArray(w * h)
        for (y in 0 until h) {
            val yUp = max(0, y - 1) * w
            val yMid = y * w
            val yDown = min(h - 1, y + 1) * w
            for (x in 0 until w) {
                val idx = yMid + x
                val c = smooth[idx]
                val a = Color.alpha(c)
                if (a < 20) {
                    outPixels[idx] = Color.TRANSPARENT
                    continue
                }

                // Cel-shaded quantized color
                var r = quantizeChannel(Color.red(c), quantStep)
                var g = quantizeChannel(Color.green(c), quantStep)
                var b = quantizeChannel(Color.blue(c), quantStep)

                // Style-specific artistic color grading
                when (style) {
                    StickerAiStyle.CARTOON_3D -> {
                        // Warm Pixar-like highlight lift
                        r = min(255, (r * 1.06f + 8f).toInt())
                        g = min(255, (g * 1.03f + 4f).toInt())
                    }
                    StickerAiStyle.CHIBI_ANIME -> {
                        // Soft luminous anime pastel tint
                        r = min(255, (r * 1.05f + 10f).toInt())
                        b = min(255, (b * 1.06f + 10f).toInt())
                    }
                    StickerAiStyle.NEON_3D -> {
                        // Cool cyan-emerald shadow & bright highlights
                        val l = (r + g + b) / 3
                        if (l < 90) {
                            g = min(255, g + 16)
                            b = min(255, b + 28)
                        } else if (l > 175) {
                            r = min(255, r + 14)
                            g = min(255, g + 18)
                        }
                    }
                    StickerAiStyle.RETRO_BOLLY -> {
                        // Warm golden vintage film poster tone
                        r = min(255, r + 18)
                        g = min(255, g + 8)
                        b = max(0, b - 10)
                    }
                    StickerAiStyle.WATERCOLOR -> {
                        // Soft painterly blend toward luminous midtones
                        r = (r * 0.88f + 26f).toInt().coerceIn(0, 255)
                        g = (g * 0.88f + 24f).toInt().coerceIn(0, 255)
                        b = (b * 0.90f + 26f).toInt().coerceIn(0, 255)
                    }
                    else -> Unit
                }

                // Sobel edge gradient on smoothed luminance
                val xL = max(0, x - 1)
                val xR = min(w - 1, x + 1)
                val gx = -lum[yUp + xL] + lum[yUp + xR] -
                    2 * lum[yMid + xL] + 2 * lum[yMid + xR] -
                    lum[yDown + xL] + lum[yDown + xR]
                val gy = -lum[yUp + xL] - 2 * lum[yUp + x] - lum[yUp + xR] +
                    lum[yDown + xL] + 2 * lum[yDown + x] + lum[yDown + xR]
                val mag = sqrt((gx * gx + gy * gy).toDouble()).toInt()

                if (mag > edgeThreshold) {
                    val edgeStrength = ((mag - edgeThreshold) / 70f).coerceIn(0.38f, 0.94f)
                    val inv = 1f - edgeStrength
                    r = (r * inv + inkR * edgeStrength).toInt().coerceIn(0, 255)
                    g = (g * inv + inkG * edgeStrength).toInt().coerceIn(0, 255)
                    b = (b * inv + inkB * edgeStrength).toInt().coerceIn(0, 255)
                }

                outPixels[idx] = Color.argb(a, r, g, b)
            }
        }

        return Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).apply {
            setPixels(outPixels, 0, w, 0, 0, w, h)
        }
    }

    private fun applyPixelArtStyle(scaled: Bitmap, original: Bitmap): Bitmap {
        val w = scaled.width
        val h = scaled.height
        val smallW = max(28, w / 8)
        val smallH = max(28, h / 8)
        val tiny = Bitmap.createScaledBitmap(scaled, smallW, smallH, false)
        val px = IntArray(smallW * smallH)
        tiny.getPixels(px, 0, smallW, 0, 0, smallW, smallH)
        for (i in px.indices) {
            val c = px[i]
            val a = Color.alpha(c)
            if (a < 24) {
                px[i] = Color.TRANSPARENT
            } else {
                val r = quantizeChannel(Color.red(c), 48)
                val g = quantizeChannel(Color.green(c), 48)
                val b = quantizeChannel(Color.blue(c), 48)
                px[i] = Color.argb(a, r, g, b)
            }
        }
        tiny.setPixels(px, 0, smallW, 0, 0, smallW, smallH)
        val blocky = Bitmap.createScaledBitmap(tiny, w, h, false)
        tiny.recycle()
        if (scaled !== original) scaled.recycle()
        return blocky
    }

    private fun bilateralSmooth(src: IntArray, w: Int, h: Int, rangeThreshold: Int): IntArray {
        val dst = IntArray(w * h)
        for (y in 0 until h) {
            val yMin = max(0, y - 2)
            val yMax = min(h - 1, y + 2)
            for (x in 0 until w) {
                val idx = y * w + x
                val center = src[idx]
                val ca = Color.alpha(center)
                if (ca < 20) {
                    dst[idx] = Color.TRANSPARENT
                    continue
                }
                val cr = Color.red(center)
                val cg = Color.green(center)
                val cb = Color.blue(center)

                var sumR = cr * 2
                var sumG = cg * 2
                var sumB = cb * 2
                var weight = 2

                val xMin = max(0, x - 2)
                val xMax = min(w - 1, x + 2)
                var ny = yMin
                while (ny <= yMax) {
                    val row = ny * w
                    var nx = xMin
                    while (nx <= xMax) {
                        val nc = src[row + nx]
                        if (Color.alpha(nc) >= 20) {
                            val nr = Color.red(nc)
                            val ng = Color.green(nc)
                            val nb = Color.blue(nc)
                            val diff = abs(nr - cr) + abs(ng - cg) + abs(nb - cb)
                            if (diff <= rangeThreshold * 3) {
                                sumR += nr
                                sumG += ng
                                sumB += nb
                                weight++
                            }
                        }
                        nx += 2
                    }
                    ny += 2
                }
                dst[idx] = Color.argb(ca, sumR / weight, sumG / weight, sumB / weight)
            }
        }
        return dst
    }

    private fun quantizeChannel(value: Int, step: Int): Int {
        val bucket = ((value + step / 2) / step) * step
        return bucket.coerceIn(0, 255)
    }

    private fun scalePreservingAspect(source: Bitmap, maxSide: Int): Bitmap {
        val maxDim = max(source.width, source.height)
        if (maxDim <= maxSide) return source
        val scale = maxSide.toFloat() / maxDim.toFloat()
        val nw = max(32, (source.width * scale).toInt())
        val nh = max(32, (source.height * scale).toInt())
        return Bitmap.createScaledBitmap(source, nw, nh, true)
    }
}
