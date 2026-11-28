package com.example.data

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt

data class EdgeAutoCropResult(
    val bitmap: Bitmap,
    val removedBackgroundPercent: Int,
    val subjectWidth: Int,
    val subjectHeight: Int,
    val usedSalientFallback: Boolean = false
)

/**
 * On-device edge-detection auto-cropper and background remover for uploaded/AI sticker images.
 *
 * Pipeline:
 * 1. Downscales large photos to a fast working resolution (max 512px) while preserving aspect ratio.
 * 2. Computes Sobel gradient magnitude (Gx, Gy) on perceptual luminance to locate crisp subject edges.
 * 3. Samples pixels along all 4 borders to build a representative background color cluster.
 * 4. Runs an edge-aware BFS flood-fill from every image border pixel: pixels whose color stays close
 *    to the local/border background AND whose Sobel edge response is below the edge barrier are
 *    classified as transparent background.
 * 5. Removes small isolated background holes only where strongly connected to border, applies a
 *    1-pass alpha feathering along the foreground edge for smooth anti-aliased cutouts, and crops
 *    tightly around the detected foreground subject bounding box with balanced padding.
 * 6. Includes a salient-region fallback when an image has a very busy/textured background so the
 *    user never receives an empty transparent sticker.
 */
object EdgeAutoCropper {

    private const val MAX_WORKING_DIMENSION = 512

    fun autoCropRemoveBackground(
        source: Bitmap,
        sensitivity: Float = 0.50f
    ): EdgeAutoCropResult {
        val clampedSensitivity = sensitivity.coerceIn(0.15f, 0.88f)
        val working = scaleDownForProcessing(source)
        val width = working.width
        val height = working.height
        val totalPixels = width * height

        val pixels = IntArray(totalPixels)
        working.getPixels(pixels, 0, width, 0, 0, width, height)

        // 1. Perceptual luminance array for Sobel edge detection
        val lum = FloatArray(totalPixels)
        for (i in 0 until totalPixels) {
            val c = pixels[i]
            val a = Color.alpha(c)
            if (a < 16) {
                lum[i] = 0f
            } else {
                lum[i] = 0.299f * Color.red(c) + 0.587f * Color.green(c) + 0.114f * Color.blue(c)
            }
        }

        // 2. Sobel edge gradient magnitude (normalized ~0..255)
        val edgeMag = FloatArray(totalPixels)
        for (y in 1 until height - 1) {
            val rowOffset = y * width
            for (x in 1 until width - 1) {
                val tl = lum[rowOffset - width + x - 1]
                val tc = lum[rowOffset - width + x]
                val tr = lum[rowOffset - width + x + 1]
                val ml = lum[rowOffset + x - 1]
                val mr = lum[rowOffset + x + 1]
                val bl = lum[rowOffset + width + x - 1]
                val bc = lum[rowOffset + width + x]
                val br = lum[rowOffset + width + x + 1]

                val gx = -tl + tr - 2f * ml + 2f * mr - bl + br
                val gy = -tl - 2f * tc - tr + bl + 2f * bc + br
                edgeMag[rowOffset + x] = min(255f, hypot(gx, gy) * 0.25f)
            }
        }

        // 3. Collect representative border background color anchors (4 corners + edge medians)
        val borderSeeds = sampleBorderColorAnchors(pixels, width, height)

        // Dynamic thresholds driven by user sensitivity slider (0.15 = gentle, 0.88 = aggressive)
        val globalBgThreshold = 26f + clampedSensitivity * 76f // ~37 .. 93 RGB Euclidean distance
        val neighborStepThreshold = 14f + clampedSensitivity * 34f // ~19 .. 44 smooth gradient tolerance
        val edgeBarrierThreshold = 24f + clampedSensitivity * 46f // Sobel magnitude wall stopping bleed

        // 4. Edge-aware BFS flood-fill starting from all 4 image edges
        val isBackground = BooleanArray(totalPixels)
        val queue = IntArray(totalPixels)
        var head = 0
        var tail = 0

        fun tryEnqueueBorder(idx: Int) {
            if (isBackground[idx]) return
            val c = pixels[idx]
            if (Color.alpha(c) < 20 || minColorDistance(c, borderSeeds) <= globalBgThreshold * 1.15f) {
                isBackground[idx] = true
                queue[tail++] = idx
            }
        }

        for (x in 0 until width) {
            tryEnqueueBorder(x)
            tryEnqueueBorder((height - 1) * width + x)
        }
        for (y in 1 until height - 1) {
            tryEnqueueBorder(y * width)
            tryEnqueueBorder(y * width + (width - 1))
        }

        val dx = intArrayOf(1, -1, 0, 0)
        val dy = intArrayOf(0, 0, 1, -1)

        while (head < tail) {
            val currentIdx = queue[head++]
            val cx = currentIdx % width
            val cy = currentIdx / width
            val currentColor = pixels[currentIdx]

            for (dir in 0..3) {
                val nx = cx + dx[dir]
                val ny = cy + dy[dir]
                if (nx < 0 || nx >= width || ny < 0 || ny >= height) continue
                val nIdx = ny * width + nx
                if (isBackground[nIdx]) continue

                val nColor = pixels[nIdx]
                if (Color.alpha(nColor) < 20) {
                    isBackground[nIdx] = true
                    queue[tail++] = nIdx
                    continue
                }

                // Strong Sobel edge acts as a crisp boundary wall around the subject
                if (edgeMag[nIdx] > edgeBarrierThreshold) continue

                val distToBorder = minColorDistance(nColor, borderSeeds)
                val distToNeighbor = colorDistance(currentColor, nColor)

                val matchesGlobalBg = distToBorder <= globalBgThreshold && distToNeighbor <= neighborStepThreshold * 1.65f
                val matchesSmoothGradientBg = distToNeighbor <= neighborStepThreshold * 0.72f && distToBorder <= globalBgThreshold * 1.45f

                if (matchesGlobalBg || matchesSmoothGradientBg) {
                    isBackground[nIdx] = true
                    queue[tail++] = nIdx
                }
            }
        }

        // Count removed pixels and guard against over-removal or near-zero removal
        var removedCount = 0
        for (i in 0 until totalPixels) {
            if (isBackground[i]) removedCount++
        }
        val removedFraction = removedCount.toFloat() / totalPixels.toFloat()

        // If flood-fill removed >92% (e.g. uniform object matching border) or <2% (very busy photo),
        // run salient Sobel edge-density bounding crop + smooth radial subject mask fallback.
        if (removedFraction > 0.92f || removedFraction < 0.02f) {
            return salientEdgeCropFallback(working, pixels, edgeMag, width, height)
        }

        // 5. Build alpha mask with 1-pass boundary anti-aliasing / feathering
        val outputPixels = pixels.copyOf()
        var minX = width
        var minY = height
        var maxX = -1
        var maxY = -1

        for (y in 0 until height) {
            val row = y * width
            for (x in 0 until width) {
                val idx = row + x
                if (isBackground[idx]) {
                    outputPixels[idx] = Color.TRANSPARENT
                } else {
                    val originalAlpha = Color.alpha(outputPixels[idx])
                    if (originalAlpha > 16) {
                        // Count 4-connected background neighbors for smooth edge anti-aliasing
                        var bgNeighbors = 0
                        if (x > 0 && isBackground[idx - 1]) bgNeighbors++
                        if (x < width - 1 && isBackground[idx + 1]) bgNeighbors++
                        if (y > 0 && isBackground[idx - width]) bgNeighbors++
                        if (y < height - 1 && isBackground[idx + width]) bgNeighbors++

                        val featheredAlpha = when (bgNeighbors) {
                            0 -> originalAlpha
                            1 -> (originalAlpha * 0.82f).roundToInt()
                            2 -> (originalAlpha * 0.56f).roundToInt()
                            else -> (originalAlpha * 0.25f).roundToInt()
                        }.coerceIn(0, 255)

                        val c = outputPixels[idx]
                        outputPixels[idx] = Color.argb(featheredAlpha, Color.red(c), Color.green(c), Color.blue(c))

                        if (featheredAlpha >= 60) {
                            if (x < minX) minX = x
                            if (x > maxX) maxX = x
                            if (y < minY) minY = y
                            if (y > maxY) maxY = y
                        }
                    }
                }
            }
        }

        if (maxX <= minX || maxY <= minY) {
            return salientEdgeCropFallback(working, pixels, edgeMag, width, height)
        }

        val maskedBitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        maskedBitmap.setPixels(outputPixels, 0, width, 0, 0, width, height)

        // 6. Tight square crop centered on detected foreground bounding box with 6% breathing room
        val cropped = cropSubjectSquare(maskedBitmap, minX, minY, maxX, maxY)
        if (maskedBitmap != cropped) maskedBitmap.recycle()

        return EdgeAutoCropResult(
            bitmap = cropped,
            removedBackgroundPercent = (removedFraction * 100f).roundToInt().coerceIn(1, 99),
            subjectWidth = (maxX - minX + 1),
            subjectHeight = (maxY - minY + 1),
            usedSalientFallback = false
        )
    }

    private fun salientEdgeCropFallback(
        working: Bitmap,
        pixels: IntArray,
        edgeMag: FloatArray,
        width: Int,
        height: Int
    ): EdgeAutoCropResult {
        // Locate region with highest Sobel edge energy (the main subject)
        val marginX = (width * 0.06f).roundToInt()
        val marginY = (height * 0.06f).roundToInt()
        var minX = width
        var minY = height
        var maxX = 0
        var maxY = 0
        var edgeHits = 0

        for (y in marginY until (height - marginY)) {
            val row = y * width
            for (x in marginX until (width - marginX)) {
                if (edgeMag[row + x] >= 28f) {
                    if (x < minX) minX = x
                    if (x > maxX) maxX = x
                    if (y < minY) minY = y
                    if (y > maxY) maxY = y
                    edgeHits++
                }
            }
        }

        if (edgeHits < 40 || maxX - minX < width / 5 || maxY - minY < height / 5) {
            minX = (width * 0.10f).roundToInt()
            maxX = (width * 0.90f).roundToInt()
            minY = (height * 0.10f).roundToInt()
            maxY = (height * 0.90f).roundToInt()
        }

        // Apply soft elliptical subject cutout around detected salient region
        val cx = (minX + maxX) * 0.5f
        val cy = (minY + maxY) * 0.5f
        val rx = max(12f, (maxX - minX) * 0.56f)
        val ry = max(12f, (maxY - minY) * 0.56f)

        val outPixels = pixels.copyOf()
        var removed = 0
        for (y in 0 until height) {
            val row = y * width
            val dyNorm = (y - cy) / ry
            for (x in 0 until width) {
                val dxNorm = (x - cx) / rx
                val dist = sqrt(dxNorm * dxNorm + dyNorm * dyNorm)
                val idx = row + x
                if (dist >= 1.0f) {
                    outPixels[idx] = Color.TRANSPARENT
                    removed++
                } else if (dist > 0.88f) {
                    val feather = ((1.0f - dist) / 0.12f).coerceIn(0f, 1f)
                    val c = outPixels[idx]
                    val a = (Color.alpha(c) * feather).roundToInt()
                    outPixels[idx] = Color.argb(a, Color.red(c), Color.green(c), Color.blue(c))
                }
            }
        }

        val masked = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        masked.setPixels(outPixels, 0, width, 0, 0, width, height)
        val cropped = cropSubjectSquare(masked, minX, minY, maxX, maxY)
        if (masked != cropped) masked.recycle()

        val pct = ((removed.toFloat() / (width * height).toFloat()) * 100f).roundToInt().coerceIn(5, 85)
        return EdgeAutoCropResult(
            bitmap = cropped,
            removedBackgroundPercent = pct,
            subjectWidth = (maxX - minX + 1),
            subjectHeight = (maxY - minY + 1),
            usedSalientFallback = true
        )
    }

    private fun cropSubjectSquare(
        maskedBitmap: Bitmap,
        minX: Int,
        minY: Int,
        maxX: Int,
        maxY: Int
    ): Bitmap {
        val subjW = (maxX - minX + 1).coerceAtLeast(1)
        val subjH = (maxY - minY + 1).coerceAtLeast(1)
        val pad = (max(subjW, subjH) * 0.06f).roundToInt().coerceAtLeast(8)
        val targetSide = (max(subjW, subjH) + pad * 2).coerceIn(128, MAX_WORKING_DIMENSION)

        val out = Bitmap.createBitmap(targetSide, targetSide, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

        val availSide = (targetSide - pad * 2).toFloat()
        val scale = min(availSide / subjW.toFloat(), availSide / subjH.toFloat())
        val drawW = (subjW * scale).roundToInt()
        val drawH = (subjH * scale).roundToInt()
        val left = (targetSide - drawW) / 2
        val top = (targetSide - drawH) / 2

        val srcRect = Rect(minX, minY, maxX + 1, maxY + 1)
        val dstRect = Rect(left, top, left + drawW, top + drawH)
        canvas.drawBitmap(maskedBitmap, srcRect, dstRect, paint)
        return out
    }

    private fun sampleBorderColorAnchors(pixels: IntArray, width: Int, height: Int): IntArray {
        val samples = ArrayList<Int>(40)
        val stepX = max(1, width / 10)
        val stepY = max(1, height / 10)

        for (x in 0 until width step stepX) {
            samples.add(pixels[x])
            samples.add(pixels[(height - 1) * width + x])
        }
        for (y in 0 until height step stepY) {
            samples.add(pixels[y * width])
            samples.add(pixels[y * width + (width - 1)])
        }

        // Keep up to 10 distinct representative background colors so gradients/dual-tone BGs work smoothly
        val anchors = ArrayList<Int>(10)
        for (color in samples) {
            if (Color.alpha(color) < 20) continue
            if (anchors.none { colorDistance(it, color) < 22f }) {
                anchors.add(color)
                if (anchors.size >= 10) break
            }
        }
        if (anchors.isEmpty()) {
            anchors.add(pixels[0])
        }
        return anchors.toIntArray()
    }

    private fun minColorDistance(color: Int, anchors: IntArray): Float {
        var best = Float.MAX_VALUE
        for (anchor in anchors) {
            val d = colorDistance(color, anchor)
            if (d < best) best = d
        }
        return best
    }

    private fun colorDistance(c1: Int, c2: Int): Float {
        val dr = (Color.red(c1) - Color.red(c2)).toFloat()
        val dg = (Color.green(c1) - Color.green(c2)).toFloat()
        val db = (Color.blue(c1) - Color.blue(c2)).toFloat()
        // Perceptually weighted RGB distance
        return sqrt(0.30f * dr * dr + 0.59f * dg * dg + 0.11f * db * db) * 1.732f
    }

    private fun scaleDownForProcessing(source: Bitmap): Bitmap {
        val w = source.width.coerceAtLeast(1)
        val h = source.height.coerceAtLeast(1)
        val maxDim = max(w, h)
        if (maxDim <= MAX_WORKING_DIMENSION && source.config == Bitmap.Config.ARGB_8888) {
            return source
        }
        val scale = if (maxDim > MAX_WORKING_DIMENSION) {
            MAX_WORKING_DIMENSION.toFloat() / maxDim.toFloat()
        } else {
            1f
        }
        val newW = max(1, (w * scale).roundToInt())
        val newH = max(1, (h * scale).roundToInt())
        val out = Bitmap.createBitmap(newW, newH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        canvas.drawBitmap(source, null, Rect(0, 0, newW, newH), paint)
        return out
    }
}
