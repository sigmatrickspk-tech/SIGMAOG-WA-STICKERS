package com.example.data

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Movie
import android.graphics.Paint
import android.os.Build
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.sin

/**
 * Pure-Kotlin standards-compliant RIFF Extended Animated WebP (VP8X + ANIM + ANMF) encoder
 * and detector for WhatsApp-compatible 512x512 animated stickers (< 500 KB).
 */
object AnimatedWebpEncoder {

    private const val CANVAS_SIZE = 512
    private const val MAX_ANIMATED_STICKER_BYTES = 480_000

    /**
     * Checks whether an existing WebP file on disk is a genuine Animated WebP (VP8X animation flag + ANIM).
     */
    fun isAnimatedWebP(file: File): Boolean {
        if (!file.exists() || file.length() < 32L) return false
        return runCatching {
            val header = ByteArray(48)
            val read = file.inputStream().use { it.read(header) }
            if (read < 22) return@runCatching false
            val isRiff = header[0] == 'R'.code.toByte() && header[1] == 'I'.code.toByte() &&
                header[2] == 'F'.code.toByte() && header[3] == 'F'.code.toByte()
            val isWebp = header[8] == 'W'.code.toByte() && header[9] == 'E'.code.toByte() &&
                header[10] == 'B'.code.toByte() && header[11] == 'P'.code.toByte()
            val isVp8x = header[12] == 'V'.code.toByte() && header[13] == 'P'.code.toByte() &&
                header[14] == '8'.code.toByte() && header[15] == 'X'.code.toByte()
            if (!isRiff || !isWebp || !isVp8x) return@runCatching false
            val flags = header[20].toInt() and 0xFF
            (flags and 0x02) != 0
        }.getOrDefault(false)
    }

    /**
     * Encodes a list of 512x512 Bitmaps into a WhatsApp-compliant Animated WebP file on disk,
     * automatically scaling compression quality down if needed to stay safely below 500 KB.
     */
    fun encodeFramesToAnimatedWebP(
        frames: List<Bitmap>,
        frameDurationMs: Int = 125,
        outFile: File
    ): Boolean {
        if (frames.size < 2) return false
        val safeDuration = frameDurationMs.coerceIn(40, 600)
        val qualities = listOf(76, 62, 48, 36)

        for (quality in qualities) {
            val encodedBytes = buildAnimatedWebpBytes(frames, safeDuration, quality) ?: continue
            if (encodedBytes.size <= MAX_ANIMATED_STICKER_BYTES || quality == qualities.last()) {
                return runCatching {
                    outFile.parentFile?.mkdirs()
                    FileOutputStream(outFile).use { it.write(encodedBytes) }
                    outFile.exists() && outFile.length() > 64L
                }.getOrDefault(false)
            }
        }
        return false
    }

    /**
     * Generates 6 lively 512x512 motion frames from a base sticker bitmap for true animated
     * WhatsApp sticker playback matching the chosen [StickerAnimationStyle].
     */
    fun generateMotionFrames(
        baseBitmap: Bitmap,
        animationStyle: StickerAnimationStyle,
        frameCount: Int = 6
    ): List<Bitmap> {
        val normalized = if (baseBitmap.width == CANVAS_SIZE && baseBitmap.height == CANVAS_SIZE) {
            baseBitmap
        } else {
            Bitmap.createScaledBitmap(baseBitmap, CANVAS_SIZE, CANVAS_SIZE, true)
        }
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        val frames = ArrayList<Bitmap>(frameCount)

        for (i in 0 until frameCount) {
            val phase = (i.toDouble() / frameCount.toDouble()) * 2.0 * PI
            val wave = sin(phase).toFloat()
            val frame = Bitmap.createBitmap(CANVAS_SIZE, CANVAS_SIZE, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(frame)
            canvas.drawColor(Color.TRANSPARENT)

            val matrix = Matrix()
            val cx = CANVAS_SIZE / 2f
            val cy = CANVAS_SIZE / 2f

            when (animationStyle) {
                StickerAnimationStyle.BOUNCE -> {
                    val scale = 0.92f + 0.06f * (1f - kotlin.math.abs(wave))
                    val dy = -18f * kotlin.math.abs(wave)
                    matrix.postScale(scale, scale, cx, cy)
                    matrix.postTranslate(0f, dy)
                }
                StickerAnimationStyle.WOBBLE -> {
                    matrix.postScale(0.92f, 0.92f, cx, cy)
                    matrix.postRotate(wave * 8.5f, cx, cy)
                }
                StickerAnimationStyle.PULSE -> {
                    val scale = 0.90f + 0.08f * ((wave + 1f) / 2f)
                    matrix.postScale(scale, scale, cx, cy)
                }
                StickerAnimationStyle.SPIN_POP -> {
                    val scale = 0.91f + 0.05f * kotlin.math.abs(wave)
                    matrix.postScale(scale, scale, cx, cy)
                    matrix.postRotate(wave * 11f, cx, cy)
                }
                StickerAnimationStyle.NEON_GLOW -> {
                    val scale = 0.91f + 0.06f * ((wave + 1f) / 2f)
                    val dy = wave * 7f
                    matrix.postScale(scale, scale, cx, cy)
                    matrix.postTranslate(0f, dy)
                }
                StickerAnimationStyle.GLITCH_SHAKE -> {
                    val dx = wave * 12f
                    val rot = wave * 5.5f
                    matrix.postScale(0.92f, 0.92f, cx, cy)
                    matrix.postRotate(rot, cx, cy)
                    matrix.postTranslate(dx, 0f)
                }
            }

            canvas.drawBitmap(normalized, matrix, paint)
            frames.add(frame)
        }

        if (normalized !== baseBitmap) {
            normalized.recycle()
        }
        return frames
    }

    /**
     * Extracts up to 6 animation frames from a downloaded internet GIF byte array so real
     * animated internet stickers become genuine Animated WebP WhatsApp stickers.
     */
    @Suppress("DEPRECATION")
    fun decodeGifFramesToBitmaps(gifBytes: ByteArray, maxFrames: Int = 6): List<Bitmap> {
        if (gifBytes.size < 32) return emptyList()
        return runCatching {
            val movie = Movie.decodeByteArray(gifBytes, 0, gifBytes.size) ?: return@runCatching emptyList()
            val mw = movie.width()
            val mh = movie.height()
            if (mw <= 0 || mh <= 0) return@runCatching emptyList()
            val duration = movie.duration().takeIf { it > 0 } ?: 1000
            val frames = ArrayList<Bitmap>(maxFrames)
            val scale = minOf(CANVAS_SIZE.toFloat() / mw.toFloat(), CANVAS_SIZE.toFloat() / mh.toFloat())
            val dx = (CANVAS_SIZE - mw * scale) / 2f
            val dy = (CANVAS_SIZE - mh * scale) / 2f

            for (i in 0 until maxFrames) {
                val timeMs = ((i.toLong() * duration.toLong()) / maxFrames.toLong()).toInt()
                movie.setTime(timeMs)
                val bmp = Bitmap.createBitmap(CANVAS_SIZE, CANVAS_SIZE, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(bmp)
                canvas.drawColor(Color.TRANSPARENT)
                canvas.save()
                canvas.translate(dx, dy)
                canvas.scale(scale, scale)
                movie.draw(canvas, 0f, 0f)
                canvas.restore()
                frames.add(bmp)
            }
            frames
        }.getOrDefault(emptyList())
    }

    private fun buildAnimatedWebpBytes(
        frames: List<Bitmap>,
        frameDurationMs: Int,
        quality: Int
    ): ByteArray? {
        val framePayloads = ArrayList<ByteArray>(frames.size)
        var hasAlphaAny = false

        for (frame in frames) {
            val singleWebp = compressSingleFrameWebP(frame, quality) ?: return null
            val payload = extractImagePayloadFromWebp(singleWebp) ?: return null
            if (payload.hasAlpha) hasAlphaAny = true
            framePayloads.add(payload.chunksBytes)
        }

        val body = ByteArrayOutputStream()

        // 1. VP8X chunk (10-byte payload)
        val vp8xFlags = (0x02 or if (hasAlphaAny) 0x10 else 0x00)
        val vp8xPayload = ByteArray(10)
        vp8xPayload[0] = vp8xFlags.toByte()
        writeUInt24LE(vp8xPayload, 4, CANVAS_SIZE - 1)
        writeUInt24LE(vp8xPayload, 7, CANVAS_SIZE - 1)
        writeChunk(body, "VP8X", vp8xPayload)

        // 2. ANIM chunk (6-byte payload: BGRA background 0x00000000 + loop count 0 = infinite)
        val animPayload = ByteArray(6) // all zeros => transparent bg, infinite loop
        writeChunk(body, "ANIM", animPayload)

        // 3. ANMF chunks (16-byte header + frame bitstream chunks)
        for (chunkBytes in framePayloads) {
            val anmfOut = ByteArrayOutputStream(16 + chunkBytes.size)
            val header = ByteArray(16)
            // Frame X = 0, Frame Y = 0
            writeUInt24LE(header, 0, 0)
            writeUInt24LE(header, 3, 0)
            // Frame Width - 1, Frame Height - 1
            writeUInt24LE(header, 6, CANVAS_SIZE - 1)
            writeUInt24LE(header, 9, CANVAS_SIZE - 1)
            // Frame Duration (24-bit ms)
            writeUInt24LE(header, 12, frameDurationMs)
            // Flags: bit 1 (0x02) = do not blend (replace), bit 0 (0x01) = dispose to background
            header[15] = 0x03.toByte()
            anmfOut.write(header)
            anmfOut.write(chunkBytes)
            writeChunk(body, "ANMF", anmfOut.toByteArray())
        }

        val bodyBytes = body.toByteArray()
        val riffTotalSize = 4 + bodyBytes.size
        val result = ByteArrayOutputStream(8 + riffTotalSize)
        result.write("RIFF".toByteArray(Charsets.US_ASCII))
        result.write(int32LE(riffTotalSize))
        result.write("WEBP".toByteArray(Charsets.US_ASCII))
        result.write(bodyBytes)
        return result.toByteArray()
    }

    private data class ExtractedFramePayload(
        val chunksBytes: ByteArray,
        val hasAlpha: Boolean
    )

    private fun extractImagePayloadFromWebp(webpBytes: ByteArray): ExtractedFramePayload? {
        if (webpBytes.size < 20) return null
        val out = ByteArrayOutputStream()
        var pos = 12 // skip RIFF + size + WEBP
        var hasAlpha = false
        var hasImage = false

        while (pos + 8 <= webpBytes.size) {
            val fourCc = String(webpBytes, pos, 4, Charsets.US_ASCII)
            val chunkSize = ByteBuffer.wrap(webpBytes, pos + 4, 4).order(ByteOrder.LITTLE_ENDIAN).int
            val paddedSize = chunkSize + (chunkSize and 1)
            if (chunkSize < 0 || pos + 8 + chunkSize > webpBytes.size) break

            when (fourCc) {
                "ALPH" -> {
                    hasAlpha = true
                    out.write(webpBytes, pos, 8 + chunkSize)
                    if ((chunkSize and 1) == 1) out.write(0)
                }
                "VP8 " -> {
                    hasImage = true
                    out.write(webpBytes, pos, 8 + chunkSize)
                    if ((chunkSize and 1) == 1) out.write(0)
                }
                "VP8L" -> {
                    hasAlpha = true
                    hasImage = true
                    out.write(webpBytes, pos, 8 + chunkSize)
                    if ((chunkSize and 1) == 1) out.write(0)
                }
            }
            pos += 8 + paddedSize
        }

        return if (hasImage) ExtractedFramePayload(out.toByteArray(), hasAlpha) else null
    }

    @Suppress("DEPRECATION")
    private fun compressSingleFrameWebP(bitmap: Bitmap, quality: Int): ByteArray? {
        val baos = ByteArrayOutputStream()
        val format = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Bitmap.CompressFormat.WEBP_LOSSY
        } else {
            Bitmap.CompressFormat.WEBP
        }
        val ok = bitmap.compress(format, quality, baos)
        return if (ok && baos.size() > 20) baos.toByteArray() else null
    }

    private fun writeChunk(out: ByteArrayOutputStream, fourCc: String, payload: ByteArray) {
        out.write(fourCc.toByteArray(Charsets.US_ASCII))
        out.write(int32LE(payload.size))
        out.write(payload)
        if ((payload.size and 1) == 1) {
            out.write(0)
        }
    }

    private fun writeUInt24LE(dst: ByteArray, offset: Int, value: Int) {
        dst[offset] = (value and 0xFF).toByte()
        dst[offset + 1] = ((value ushr 8) and 0xFF).toByte()
        dst[offset + 2] = ((value ushr 16) and 0xFF).toByte()
    }

    private fun int32LE(value: Int): ByteArray =
        ByteBuffer.allocate(4).order(ByteOrder.LITTLE_ENDIAN).putInt(value).array()
}
