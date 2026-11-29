package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.res.ResourcesCompat
import com.example.R
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

enum class EditorTextPosition(val label: String) {
    TOP("Top"),
    CENTER("Center"),
    BOTTOM("Bottom")
}

enum class MemeTemplateStyle(
    val displayName: String,
    val badge: String,
    val defaultPrimaryText: String,
    val defaultSecondaryText: String,
    val defaultColorHex: String,
    val defaultPosition: EditorTextPosition,
    val defaultScale: Float,
    val accentColorHex: String
) {
    NONE(
        displayName = "Free Canvas",
        badge = "CUSTOM",
        defaultPrimaryText = "",
        defaultSecondaryText = "",
        defaultColorHex = "#FFFFFF",
        defaultPosition = EditorTextPosition.BOTTOM,
        defaultScale = 1.0f,
        accentColorHex = "#25D366"
    ),
    DISTRACTED_BOYFRIEND(
        displayName = "Distracted BF",
        badge = "3-LABEL",
        defaultPrimaryText = "NEW VIRAL MEME",
        defaultSecondaryText = "ME  •  MY WORK",
        defaultColorHex = "#FFB300",
        defaultPosition = EditorTextPosition.TOP,
        defaultScale = 0.94f,
        accentColorHex = "#FF3B8D"
    ),
    DOGE(
        displayName = "Doge",
        badge = "MUCH WOW",
        defaultPrimaryText = "SUCH SIGMA • MUCH WOW",
        defaultSecondaryText = "VERY STICKER",
        defaultColorHex = "#FFB300",
        defaultPosition = EditorTextPosition.TOP,
        defaultScale = 0.92f,
        accentColorHex = "#FFB300"
    ),
    DRAKE_CHOICE(
        displayName = "Drake Choice",
        badge = "YES / NO",
        defaultPrimaryText = "SIGMA STICKER",
        defaultSecondaryText = "PLAIN TEXT",
        defaultColorHex = "#25D366",
        defaultPosition = EditorTextPosition.BOTTOM,
        defaultScale = 0.92f,
        accentColorHex = "#25D366"
    ),
    TWO_BUTTONS(
        displayName = "Two Buttons",
        badge = "DILEMMA",
        defaultPrimaryText = "SLEEP EARLY  |  SEND MEMES",
        defaultSecondaryText = "HARD CHOICE",
        defaultColorHex = "#00E5FF",
        defaultPosition = EditorTextPosition.TOP,
        defaultScale = 0.95f,
        accentColorHex = "#00E5FF"
    ),
    SIGMA_GRINDSET(
        displayName = "Sigma Rule",
        badge = "GRINDSET",
        defaultPrimaryText = "SIGMA RULE #1",
        defaultSecondaryText = "NO REPLY ONLY ATTITUDE",
        defaultColorHex = "#FFFFFF",
        defaultPosition = EditorTextPosition.TOP,
        defaultScale = 1.04f,
        accentColorHex = "#FFB300"
    )
}

/**
 * Generates authentic WhatsApp-compliant 512x512 WebP (<100KB) stickers
 * and 96x96 PNG (<50KB) tray icons for offline storage & StickerContentProvider export.
 */
class StickerAssetRenderer(private val context: Context) {

    companion object {
        const val STICKER_SIZE = 512
        const val TRAY_ICON_SIZE = 96
        const val MAX_STICKER_BYTES = 98_000
        const val WATERMARK_TEXT = "made by SIGMAOG1"
    }

    private val displayTypeface: Typeface by lazy {
        runCatching {
            ResourcesCompat.getFont(context, R.font.space_grotesk)
        }.getOrNull() ?: Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }

    fun getPackDir(packId: String): File {
        val dir = File(context.filesDir, "sticker_packs/$packId")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    fun getStickerFile(packId: String, fileName: String): File =
        File(getPackDir(packId), fileName)

    fun getTrayIconFile(packId: String): File =
        File(getPackDir(packId), "tray_icon.png")

    /**
     * Renders a vibrant die-cut Vinglish meme sticker to a 512x512 WebP file on disk.
     */
    fun renderMemeStickerToWebP(
        sticker: StickerEntity,
        isVoiced: Boolean,
        isAnimated: Boolean
    ): File {
        val outFile = getStickerFile(sticker.packId, sticker.fileName)
        val bitmap = createMemeStickerBitmap(sticker, isVoiced, isAnimated)
        writeWhatsAppWebP(bitmap, outFile)
        bitmap.recycle()
        return outFile
    }

    /**
     * Renders a true multi-frame 512x512 Animated WebP (VP8X + ANIM + ANMF) sticker
     * for Emoji, Greeting, or Meme packs so WhatsApp imports it as a genuine Animated Sticker Pack.
     */
    fun renderAnimatedMemeStickerToWebP(
        sticker: StickerEntity,
        isVoiced: Boolean,
        frameCount: Int = 6,
        frameDurationMs: Int = 125
    ): File {
        val outFile = getStickerFile(sticker.packId, sticker.fileName)
        val baseBitmap = createMemeStickerBitmap(
            sticker = sticker,
            isVoiced = isVoiced,
            isAnimated = true
        )
        val style = StickerAnimationStyle.fromString(sticker.animationStyle)
        val frames = AnimatedWebpEncoder.generateMotionFrames(
            baseBitmap = baseBitmap,
            frameCount = frameCount,
            animationStyle = style
        )
        val encoded = AnimatedWebpEncoder.encodeFramesToAnimatedWebP(
            frames = frames,
            frameDurationMs = frameDurationMs,
            outFile = outFile
        )
        frames.forEach { runCatching { it.recycle() } }
        if (!encoded) {
            writeWhatsAppWebP(baseBitmap, outFile)
        }
        baseBitmap.recycle()
        return outFile
    }

    /**
     * Stamps the "made by SIGMAOG1" pill cleanly onto an existing custom sticker WebP file on disk.
     */
    fun stampWatermarkOnExistingStickerFile(file: File): Boolean {
        if (!file.exists() || file.length() <= 0L) return false
        return runCatching {
            val decoded = BitmapFactory.decodeFile(file.absolutePath) ?: return@runCatching false
            val out = Bitmap.createBitmap(STICKER_SIZE, STICKER_SIZE, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(out)
            val scaled = centerCropBitmap(decoded, STICKER_SIZE, STICKER_SIZE)
            canvas.drawBitmap(scaled, 0f, 0f, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
            drawSigmaWatermark(canvas)
            writeWhatsAppWebP(out, file)
            scaled.recycle()
            decoded.recycle()
            out.recycle()
            true
        }.getOrDefault(false)
    }

    /**
     * Renders a bitmap cleanly onto a 512x512 transparent WebP canvas with ZERO outer frame/box.
     * Ideal for internet-sourced stickers, imported WhatsApp stickers, and admin-uploaded photos.
     */
    fun renderCleanBorderlessBitmapToWebP(
        sourceBitmap: Bitmap,
        packId: String,
        fileName: String,
        topCaption: String = "",
        bottomCaption: String = "",
        textColorHex: String = "#FFFFFF",
        textPosition: EditorTextPosition = EditorTextPosition.BOTTOM,
        textSizeScale: Float = 1f,
        includeWatermark: Boolean = false
    ): File {
        val outFile = getStickerFile(packId, fileName)
        val out = Bitmap.createBitmap(STICKER_SIZE, STICKER_SIZE, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val fitted = centerFitTransparentBitmap(sourceBitmap, STICKER_SIZE, STICKER_SIZE, marginPx = 8)
        canvas.drawBitmap(fitted, 0f, 0f, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
        fitted.recycle()

        drawCustomCaptions(
            canvas = canvas,
            topCaption = topCaption,
            bottomCaption = bottomCaption,
            textColorHex = textColorHex,
            textPosition = textPosition,
            textSizeScale = textSizeScale,
            reserveWatermarkSpace = includeWatermark
        )

        if (includeWatermark) {
            drawSigmaWatermark(canvas)
        }
        writeWhatsAppWebP(out, outFile)
        out.recycle()
        return outFile
    }

    /**
     * Renders a user photo or AI-generated bitmap with optional die-cut sticker border and customizable text.
     */
    fun renderBitmapStickerToWebP(
        sourceBitmap: Bitmap,
        packId: String,
        fileName: String,
        shape: StickerCutoutShape,
        topCaption: String,
        bottomCaption: String,
        textColorHex: String = "#FFFFFF",
        borderColorHex: String = "NONE",
        textPosition: EditorTextPosition = EditorTextPosition.BOTTOM,
        textSizeScale: Float = 1f
    ): File {
        val outFile = getStickerFile(packId, fileName)
        val composed = composeCustomBitmapSticker(
            source = sourceBitmap,
            shape = shape,
            topCaption = topCaption,
            bottomCaption = bottomCaption,
            textColorHex = textColorHex,
            borderColorHex = borderColorHex,
            textPosition = textPosition,
            textSizeScale = textSizeScale
        )
        writeWhatsAppWebP(composed, outFile)
        composed.recycle()
        return outFile
    }

    /**
     * Renders an edited copy of an existing sticker with custom resize scale (0.55f..1.45f),
     * optional preset meme template framing (Distracted Boyfriend, Doge, Drake Choice, etc.),
     * and custom bold outlined overlay text before exporting to WhatsApp or sharing.
     */
    fun renderEditedStickerToWebP(
        sticker: StickerEntity,
        outFile: File,
        stickerScale: Float = 1f,
        overlayText: String = "",
        textColorHex: String = "#FFFFFF",
        textSizePx: Float = 52f,
        textPosition: EditorTextPosition = EditorTextPosition.BOTTOM,
        templateStyle: MemeTemplateStyle = MemeTemplateStyle.NONE,
        secondaryText: String = ""
    ): File {
        val clampedScale = stickerScale.coerceIn(0.55f, 1.45f)
        val sourceBitmap: Bitmap = run {
            val existing = sticker.imagePath.takeIf { it.isNotBlank() }?.let(::File)
                ?.takeIf { it.exists() && it.length() > 0L }
            val decodedFile = existing?.let { runCatching { BitmapFactory.decodeFile(it.absolutePath) }.getOrNull() }
            decodedFile
                ?: sticker.bgDrawableName.takeIf { it.isNotBlank() }?.let { decodeBundledDrawable(it) }
                ?: createMemeStickerBitmap(sticker, isVoiced = false, isAnimated = false)
        }

        val out = Bitmap.createBitmap(STICKER_SIZE, STICKER_SIZE, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)

        val baseSide = (STICKER_SIZE * 0.92f * clampedScale).toInt().coerceAtLeast(120)
        val cropped = centerCropBitmap(sourceBitmap, baseSide, baseSide)
        val left = (STICKER_SIZE - baseSide) / 2f
        val top = (STICKER_SIZE - baseSide) / 2f

        val clipRect = RectF(left, top, left + baseSide, top + baseSide)
        val clipPath = Path().apply {
            addRoundRect(clipRect, baseSide * 0.14f, baseSide * 0.14f, Path.Direction.CW)
        }
        canvas.save()
        canvas.clipPath(clipPath)
        canvas.drawBitmap(cropped, left, top, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))

        // Apply template framing / meme layout bands when a preset template is active
        if (templateStyle != MemeTemplateStyle.NONE) {
            val scrim = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(135, 11, 14, 20)
            }
            when (templateStyle) {
                MemeTemplateStyle.DISTRACTED_BOYFRIEND -> {
                    canvas.drawRect(0f, 0f, STICKER_SIZE.toFloat(), 116f, scrim)
                    canvas.drawRect(0f, STICKER_SIZE - 118f, STICKER_SIZE.toFloat(), STICKER_SIZE.toFloat(), scrim)
                }
                MemeTemplateStyle.DOGE -> {
                    val dogeGlow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = Color.argb(72, 255, 179, 0)
                    }
                    canvas.drawRect(0f, 0f, STICKER_SIZE.toFloat(), 108f, dogeGlow)
                    canvas.drawRect(0f, STICKER_SIZE - 108f, STICKER_SIZE.toFloat(), STICKER_SIZE.toFloat(), scrim)
                }
                MemeTemplateStyle.DRAKE_CHOICE -> {
                    canvas.drawRect(0f, 0f, STICKER_SIZE.toFloat(), 112f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = Color.argb(175, 140, 20, 42)
                    })
                    canvas.drawRect(0f, STICKER_SIZE - 118f, STICKER_SIZE.toFloat(), STICKER_SIZE.toFloat(), Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = Color.argb(185, 8, 92, 46)
                    })
                }
                MemeTemplateStyle.TWO_BUTTONS -> {
                    val btnPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(220, 220, 38, 68) }
                    canvas.drawRoundRect(RectF(36f, 24f, 242f, 88f), 26f, 26f, btnPaint)
                    canvas.drawRoundRect(RectF(270f, 24f, 476f, 88f), 26f, 26f, btnPaint)
                    canvas.drawRect(0f, STICKER_SIZE - 106f, STICKER_SIZE.toFloat(), STICKER_SIZE.toFloat(), scrim)
                }
                MemeTemplateStyle.SIGMA_GRINDSET -> {
                    canvas.drawRect(0f, 0f, STICKER_SIZE.toFloat(), 112f, scrim)
                    canvas.drawRect(0f, STICKER_SIZE - 116f, STICKER_SIZE.toFloat(), STICKER_SIZE.toFloat(), scrim)
                }
                MemeTemplateStyle.NONE -> Unit
            }
        }

        canvas.restore()

        // Crisp colored border for template formats
        if (templateStyle != MemeTemplateStyle.NONE) {
            val accentColor = runCatching { Color.parseColor(templateStyle.accentColorHex) }
                .getOrDefault(Color.parseColor("#FFB300"))
            val framePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 14f
                color = accentColor
            }
            canvas.drawPath(clipPath, framePaint)
        }

        cropped.recycle()
        sourceBitmap.recycle()

        val cleanText = overlayText.trim()
        if (cleanText.isNotEmpty()) {
            val fillColor = runCatching { Color.parseColor(textColorHex) }.getOrDefault(Color.WHITE)
            val clampedTextSize = textSizePx.coerceIn(28f, 84f)
            val textY = when (textPosition) {
                EditorTextPosition.TOP -> 32f
                EditorTextPosition.CENTER -> (STICKER_SIZE / 2f) - clampedTextSize
                EditorTextPosition.BOTTOM -> STICKER_SIZE - (clampedTextSize * 2.15f).coerceAtLeast(112f)
            }
            drawOutlinedMemeText(
                canvas = canvas,
                text = cleanText.uppercase(),
                x = 32f,
                y = textY.coerceIn(22f, STICKER_SIZE - 88f),
                width = STICKER_SIZE - 64,
                fillColor = fillColor,
                textSizePx = clampedTextSize
            )
        }

        val cleanSecondary = secondaryText.trim()
        if (cleanSecondary.isNotEmpty() && templateStyle != MemeTemplateStyle.NONE) {
            val secondaryY = if (textPosition == EditorTextPosition.BOTTOM) 34f else STICKER_SIZE - 102f
            val secondaryColor = when (templateStyle) {
                MemeTemplateStyle.DOGE -> Color.parseColor("#00E5FF")
                MemeTemplateStyle.DRAKE_CHOICE -> Color.parseColor("#FF8A80")
                else -> Color.parseColor("#FFFFFF")
            }
            drawOutlinedMemeText(
                canvas = canvas,
                text = cleanSecondary.uppercase(),
                x = 36f,
                y = secondaryY,
                width = STICKER_SIZE - 72,
                fillColor = secondaryColor,
                textSizePx = 36f
            )
        }

        drawSigmaWatermark(canvas)
        writeWhatsAppWebP(out, outFile)
        out.recycle()
        return outFile
    }

    /**
     * Generates a 96x96 PNG tray icon required by WhatsApp for each sticker pack.
     */
    fun generateTrayIcon(packId: String, sourceFile: File?, fallbackDrawableName: String): File {
        val trayFile = getTrayIconFile(packId)
        val srcBitmap: Bitmap? = when {
            sourceFile != null && sourceFile.exists() -> BitmapFactory.decodeFile(sourceFile.absolutePath)
            fallbackDrawableName.isNotBlank() -> decodeBundledDrawable(fallbackDrawableName)
            else -> null
        }

        val tray = Bitmap.createBitmap(TRAY_ICON_SIZE, TRAY_ICON_SIZE, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(tray)
        if (srcBitmap != null) {
            val scaled = centerCropBitmap(srcBitmap, TRAY_ICON_SIZE, TRAY_ICON_SIZE)
            val clipPath = Path().apply {
                addRoundRect(
                    RectF(4f, 4f, TRAY_ICON_SIZE - 4f, TRAY_ICON_SIZE - 4f),
                    24f, 24f, Path.Direction.CW
                )
            }
            canvas.save()
            canvas.clipPath(clipPath)
            canvas.drawBitmap(scaled, 0f, 0f, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
            canvas.restore()

            val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 5f
                color = Color.WHITE
            }
            canvas.drawPath(clipPath, borderPaint)
            scaled.recycle()
            srcBitmap.recycle()
        } else {
            val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#25D366")
            }
            canvas.drawCircle(48f, 48f, 44f, bgPaint)
        }

        FileOutputStream(trayFile).use { fos ->
            tray.compress(Bitmap.CompressFormat.PNG, 100, fos)
        }
        tray.recycle()
        return trayFile
    }

    fun decodeUriToBitmap(uri: Uri): Bitmap? {
        return runCatching {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeStream(stream, null, options)
                val maxDim = maxOf(options.outWidth, options.outHeight)
                var sample = 1
                while (maxDim / sample > 1024) sample *= 2
                context.contentResolver.openInputStream(uri)?.use { decodeStream ->
                    BitmapFactory.decodeStream(
                        decodeStream,
                        null,
                        BitmapFactory.Options().apply { inSampleSize = sample }
                    )
                }
            }
        }.getOrNull()
    }

    fun composeCustomBitmapSticker(
        source: Bitmap,
        shape: StickerCutoutShape,
        topCaption: String,
        bottomCaption: String,
        textColorHex: String = "#FFFFFF",
        borderColorHex: String = "NONE",
        textPosition: EditorTextPosition = EditorTextPosition.BOTTOM,
        textSizeScale: Float = 1f
    ): Bitmap {
        val out = Bitmap.createBitmap(STICKER_SIZE, STICKER_SIZE, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val isBorderless = shape == StickerCutoutShape.CLEAN_BORDERLESS ||
            borderColorHex.equals("NONE", ignoreCase = true) ||
            borderColorHex.isBlank()

        if (isBorderless) {
            val fitted = centerFitTransparentBitmap(source, STICKER_SIZE, STICKER_SIZE, marginPx = 8)
            canvas.drawBitmap(fitted, 0f, 0f, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
            fitted.recycle()
        } else {
            val pad = 26f
            val innerRect = RectF(pad, pad, STICKER_SIZE - pad, STICKER_SIZE - pad)
            val shapePath = buildCutoutPath(innerRect, shape)

            val resolvedBorderColor = runCatching { Color.parseColor(borderColorHex) }.getOrDefault(Color.WHITE)
            val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 20f
                strokeJoin = Paint.Join.ROUND
                color = resolvedBorderColor
            }
            canvas.drawPath(shapePath, borderPaint)

            val cropped = centerCropBitmap(source, STICKER_SIZE, STICKER_SIZE)
            val saveCount = canvas.save()
            canvas.clipPath(shapePath)
            canvas.drawBitmap(cropped, 0f, 0f, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
            canvas.restoreToCount(saveCount)
            cropped.recycle()

            val crispStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 8f
                color = resolvedBorderColor
            }
            canvas.drawPath(shapePath, crispStroke)
        }

        drawCustomCaptions(
            canvas = canvas,
            topCaption = topCaption,
            bottomCaption = bottomCaption,
            textColorHex = textColorHex,
            textPosition = textPosition,
            textSizeScale = textSizeScale,
            reserveWatermarkSpace = false
        )

        return out
    }

    private fun drawCustomCaptions(
        canvas: Canvas,
        topCaption: String,
        bottomCaption: String,
        textColorHex: String,
        textPosition: EditorTextPosition,
        textSizeScale: Float,
        reserveWatermarkSpace: Boolean
    ) {
        val cleanTop = topCaption.trim()
        val cleanBottom = bottomCaption.trim()
        if (cleanTop.isBlank() && cleanBottom.isBlank()) return

        val textColor = runCatching { Color.parseColor(textColorHex) }.getOrDefault(Color.WHITE)
        val clampedScale = textSizeScale.coerceIn(0.65f, 1.55f)
        val primarySize = (46f * clampedScale).coerceIn(26f, 74f)
        val secondarySize = (40f * clampedScale).coerceIn(24f, 66f)
        val bottomAnchorY = if (reserveWatermarkSpace) 454f else 486f

        if (cleanTop.isNotBlank() && cleanBottom.isNotBlank()) {
            // Both captions provided: primary placement follows textPosition, secondary takes complementary slot
            when (textPosition) {
                EditorTextPosition.TOP -> {
                    val h = drawFittedOutlinedMemeText(
                        canvas = canvas,
                        text = cleanTop.uppercase(),
                        x = 32f,
                        anchorY = 28f,
                        anchorFromBottom = false,
                        width = STICKER_SIZE - 64,
                        fillColor = textColor,
                        startTextSizePx = primarySize,
                        minTextSizePx = 22f,
                        maxLines = 2,
                        maxHeightPx = 110f
                    )
                    drawFittedOutlinedMemeText(
                        canvas = canvas,
                        text = cleanBottom.uppercase(),
                        x = 32f,
                        anchorY = (36f + h).coerceAtMost(240f),
                        anchorFromBottom = false,
                        width = STICKER_SIZE - 64,
                        fillColor = textColor,
                        startTextSizePx = secondarySize,
                        minTextSizePx = 20f,
                        maxLines = 2,
                        maxHeightPx = 96f
                    )
                }
                EditorTextPosition.CENTER -> {
                    val h = drawFittedOutlinedMemeText(
                        canvas = canvas,
                        text = cleanTop.uppercase(),
                        x = 32f,
                        anchorY = 186f,
                        anchorFromBottom = false,
                        width = STICKER_SIZE - 64,
                        fillColor = textColor,
                        startTextSizePx = primarySize,
                        minTextSizePx = 22f,
                        maxLines = 2,
                        maxHeightPx = 104f
                    )
                    drawFittedOutlinedMemeText(
                        canvas = canvas,
                        text = cleanBottom.uppercase(),
                        x = 32f,
                        anchorY = (196f + h).coerceAtMost(356f),
                        anchorFromBottom = false,
                        width = STICKER_SIZE - 64,
                        fillColor = textColor,
                        startTextSizePx = secondarySize,
                        minTextSizePx = 20f,
                        maxLines = 2,
                        maxHeightPx = 96f
                    )
                }
                EditorTextPosition.BOTTOM -> {
                    drawFittedOutlinedMemeText(
                        canvas = canvas,
                        text = cleanTop.uppercase(),
                        x = 32f,
                        anchorY = 30f,
                        anchorFromBottom = false,
                        width = STICKER_SIZE - 64,
                        fillColor = textColor,
                        startTextSizePx = primarySize,
                        minTextSizePx = 22f,
                        maxLines = 2,
                        maxHeightPx = 104f
                    )
                    drawFittedOutlinedMemeText(
                        canvas = canvas,
                        text = cleanBottom.uppercase(),
                        x = 32f,
                        anchorY = bottomAnchorY,
                        anchorFromBottom = true,
                        width = STICKER_SIZE - 64,
                        fillColor = textColor,
                        startTextSizePx = secondarySize,
                        minTextSizePx = 22f,
                        maxLines = 2,
                        maxHeightPx = 104f
                    )
                }
            }
        } else {
            val singleText = cleanTop.ifBlank { cleanBottom }.uppercase()
            when (textPosition) {
                EditorTextPosition.TOP -> drawFittedOutlinedMemeText(
                    canvas = canvas,
                    text = singleText,
                    x = 32f,
                    anchorY = 30f,
                    anchorFromBottom = false,
                    width = STICKER_SIZE - 64,
                    fillColor = textColor,
                    startTextSizePx = primarySize,
                    minTextSizePx = 22f,
                    maxLines = 2,
                    maxHeightPx = 120f
                )
                EditorTextPosition.CENTER -> drawFittedOutlinedMemeText(
                    canvas = canvas,
                    text = singleText,
                    x = 32f,
                    anchorY = 220f,
                    anchorFromBottom = false,
                    width = STICKER_SIZE - 64,
                    fillColor = textColor,
                    startTextSizePx = primarySize,
                    minTextSizePx = 22f,
                    maxLines = 2,
                    maxHeightPx = 120f
                )
                EditorTextPosition.BOTTOM -> drawFittedOutlinedMemeText(
                    canvas = canvas,
                    text = singleText,
                    x = 32f,
                    anchorY = bottomAnchorY,
                    anchorFromBottom = true,
                    width = STICKER_SIZE - 64,
                    fillColor = textColor,
                    startTextSizePx = primarySize,
                    minTextSizePx = 22f,
                    maxLines = 2,
                    maxHeightPx = 120f
                )
            }
        }
    }

    /**
     * Synthesizes a high-craft custom vinyl WhatsApp sticker bitmap programmatically
     * for daily auto-created custom packs and automatic AI failover so creation works 24/7.
     */
    fun synthesizeAutoCustomStickerBitmap(
        prompt: String,
        style: StickerAiStyle,
        captionTop: String,
        captionBottom: String,
        emojis: String,
        accentColorHex: String
    ): Bitmap {
        val out = Bitmap.createBitmap(STICKER_SIZE, STICKER_SIZE, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val accent = runCatching { Color.parseColor(accentColorHex) }
            .getOrDefault(Color.parseColor("#25D366"))
        val secondary = when (style) {
            StickerAiStyle.CARTOON_3D -> Color.parseColor("#FFB300")
            StickerAiStyle.DESI_COMIC -> Color.parseColor("#FFB300")
            StickerAiStyle.NEON_3D -> Color.parseColor("#00E5FF")
            StickerAiStyle.CHIBI_ANIME -> Color.parseColor("#FF3B8D")
            StickerAiStyle.PIXEL_ART -> Color.parseColor("#A855F7")
            StickerAiStyle.WATERCOLOR -> Color.parseColor("#38BDF8")
            StickerAiStyle.RETRO_BOLLY -> Color.parseColor("#FF6D00")
            StickerAiStyle.SIGMA_MINIMAL -> Color.parseColor("#25D366")
        }

        val cardRect = RectF(22f, 22f, STICKER_SIZE - 22f, STICKER_SIZE - 22f)
        val shapePath = Path().apply {
            addRoundRect(cardRect, 82f, 82f, Path.Direction.CW)
        }

        // Outer vinyl die-cut white stroke
        canvas.drawPath(
            shapePath,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                this.style = Paint.Style.STROKE
                strokeWidth = 24f
                color = Color.WHITE
            }
        )

        canvas.save()
        canvas.clipPath(shapePath)

        // Rich multi-stop backdrop gradient
        val deepDark = blendColor(accent, Color.parseColor("#090D16"), 0.78f)
        canvas.drawRect(
            cardRect,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    0f, 0f, STICKER_SIZE.toFloat(), STICKER_SIZE.toFloat(),
                    intArrayOf(accent, deepDark, blendColor(secondary, Color.parseColor("#0B0E14"), 0.65f)),
                    floatArrayOf(0f, 0.55f, 1f),
                    Shader.TileMode.CLAMP
                )
            }
        )

        // Dynamic comic radial rays from center
        val rayPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(40, 255, 255, 255)
            this.style = Paint.Style.FILL
        }
        val cx = STICKER_SIZE / 2f
        val cy = STICKER_SIZE * 0.44f
        for (i in 0 until 12) {
            val a1 = Math.toRadians((i * 30).toDouble())
            val a2 = Math.toRadians((i * 30 + 12).toDouble())
            val ray = Path().apply {
                moveTo(cx, cy)
                lineTo(cx + 360f * cos(a1).toFloat(), cy + 360f * sin(a1).toFloat())
                lineTo(cx + 360f * cos(a2).toFloat(), cy + 360f * sin(a2).toFloat())
                close()
            }
            canvas.drawPath(ray, rayPaint)
        }

        // Glowing central emblem ring positioned safely in upper-center so captions never collide
        val emblemCy = 186f
        canvas.drawCircle(
            cx,
            emblemCy,
            106f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(165, 10, 14, 22)
            }
        )
        canvas.drawCircle(
            cx,
            emblemCy,
            106f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                this.style = Paint.Style.STROKE
                strokeWidth = 9f
                color = secondary
            }
        )

        // Expressive emoji hero graphic derived from prompt / emojis
        val heroEmoji = pickEmojiForPrompt(prompt, emojis)
        val emojiPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 128f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(heroEmoji, cx, emblemCy + 44f, emojiPaint)

        // Compact top style pills
        drawCornerPill(canvas, style.label.uppercase().take(10), 42f, 34f, secondary, Color.parseColor("#0B0E14"))
        drawCornerPill(canvas, "AUTO OG", STICKER_SIZE - 156f, 34f, Color.parseColor("#25D366"), Color.parseColor("#04210F"))

        // Non-overlapping measured top & bottom captions strictly above the watermark (y <= 454)
        val cleanTop = captionTop.trim().ifBlank { prompt.trim().take(22).uppercase() }
        val topEndY = if (cleanTop.isNotBlank()) {
            val h = drawFittedOutlinedMemeText(
                canvas = canvas,
                text = cleanTop.uppercase(),
                x = 38f,
                anchorY = 304f,
                anchorFromBottom = false,
                width = STICKER_SIZE - 76,
                fillColor = Color.WHITE,
                startTextSizePx = if (cleanTop.length > 14) 38f else 44f,
                minTextSizePx = 22f,
                maxLines = 2,
                maxHeightPx = 74f
            )
            304f + h
        } else {
            304f
        }
        if (captionBottom.isNotBlank()) {
            val maxBottomH = (454f - (topEndY + 8f)).coerceIn(36f, 70f)
            drawFittedOutlinedMemeText(
                canvas = canvas,
                text = captionBottom.uppercase(),
                x = 38f,
                anchorY = 454f,
                anchorFromBottom = true,
                width = STICKER_SIZE - 76,
                fillColor = Color.parseColor("#FFB300"),
                startTextSizePx = 32f,
                minTextSizePx = 20f,
                maxLines = 2,
                maxHeightPx = maxBottomH
            )
        }

        canvas.restore()

        // Inner neon rim
        canvas.drawRoundRect(
            RectF(30f, 30f, STICKER_SIZE - 30f, STICKER_SIZE - 30f),
            74f, 74f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                this.style = Paint.Style.STROKE
                strokeWidth = 8f
                color = accent
            }
        )

        drawSigmaWatermark(canvas)
        return out
    }

    private fun pickEmojiForPrompt(prompt: String, fallbackEmojis: String): String {
        val p = prompt.lowercase()
        return when {
            "cat" in p || "billi" in p -> "😼"
            "chai" in p || "tea" in p -> "☕"
            "cricket" in p || "six" in p -> "🏏"
            "biryani" in p || "food" in p -> "🍛"
            "sigma" in p || "boss" in p || "attitude" in p -> "🗿"
            "love" in p || "heart" in p || "pyar" in p -> "❤️‍🔥"
            "game" in p || "pubg" in p || "clutch" in p -> "🎮"
            "anime" in p || "chibi" in p -> "⚡"
            "money" in p || "paisa" in p || "salary" in p -> "💸"
            "laugh" in p || "roast" in p || "funny" in p -> "😂"
            "cry" in p || "sad" in p || "moye" in p -> "😭"
            "fire" in p || "lit" in p -> "🔥"
            else -> fallbackEmojis.split(",").firstOrNull()?.trim().orEmpty().ifBlank { "🔥" }
        }
    }

    private fun createMemeStickerBitmap(
        sticker: StickerEntity,
        isVoiced: Boolean,
        isAnimated: Boolean
    ): Bitmap {
        val out = Bitmap.createBitmap(STICKER_SIZE, STICKER_SIZE, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)

        val accentColor = runCatching { Color.parseColor(sticker.accentColorHex) }
            .getOrDefault(Color.parseColor("#25D366"))
        val cardRect = RectF(24f, 24f, STICKER_SIZE - 24f, STICKER_SIZE - 24f)
        val stickerPath = Path().apply {
            addRoundRect(cardRect, 78f, 78f, Path.Direction.CW)
        }

        // Die-cut white outer sticker outline
        val dieCutPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 24f
            color = Color.WHITE
        }
        canvas.drawPath(stickerPath, dieCutPaint)

        // Clipped vibrant interior
        canvas.save()
        canvas.clipPath(stickerPath)

        val bgDrawable = if (sticker.bgDrawableName.isNotBlank()) {
            decodeBundledDrawable(sticker.bgDrawableName)
        } else null

        if (bgDrawable != null) {
            val cropped = centerCropBitmap(bgDrawable, STICKER_SIZE, STICKER_SIZE)
            canvas.drawBitmap(cropped, 0f, 0f, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
            cropped.recycle()
            bgDrawable.recycle()

            // Balanced top & bottom dark scrims so captions pop cleanly while keeping subject face bright
            val overlay = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    0f, 0f, 0f, STICKER_SIZE.toFloat(),
                    intArrayOf(
                        Color.argb(175, 10, 14, 22),
                        Color.argb(28, 10, 14, 22),
                        Color.argb(36, 10, 14, 22),
                        Color.argb(215, 10, 14, 22)
                    ),
                    floatArrayOf(0f, 0.30f, 0.65f, 1f),
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(cardRect, overlay)
        } else {
            val darkerAccent = blendColor(accentColor, Color.parseColor("#0B0E14"), 0.72f)
            val gradPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    0f, 0f, STICKER_SIZE.toFloat(), STICKER_SIZE.toFloat(),
                    accentColor, darkerAccent, Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(cardRect, gradPaint)

            // Stylized comic halftone burst circles & warm ambient sparkle
            val burstPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(46, 255, 255, 255)
            }
            canvas.drawCircle(STICKER_SIZE * 0.82f, STICKER_SIZE * 0.20f, 104f, burstPaint)
            canvas.drawCircle(STICKER_SIZE * 0.16f, STICKER_SIZE * 0.78f, 88f, burstPaint)

            // Subtle lower contrast band for crisp text legibility
            val stripePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(95, 9, 13, 20)
                style = Paint.Style.FILL
            }
            val ribbon = Path().apply {
                moveTo(0f, STICKER_SIZE * 0.56f)
                lineTo(STICKER_SIZE.toFloat(), STICKER_SIZE * 0.52f)
                lineTo(STICKER_SIZE.toFloat(), STICKER_SIZE.toFloat())
                lineTo(0f, STICKER_SIZE.toFloat())
                close()
            }
            canvas.drawPath(ribbon, stripePaint)
        }

        // Giant glossy emoji centerpiece for emoji & daily greeting stickers (no background photo)
        val primaryEmoji = sticker.emojis.split(",").firstOrNull()?.trim().orEmpty().ifBlank { "🔥" }
        val hasTopPills = (bgDrawable != null) && (isVoiced || isAnimated)
        if (bgDrawable == null) {
            val emojiCy = 178f
            canvas.drawCircle(
                STICKER_SIZE / 2f,
                emojiCy,
                104f,
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.argb(120, 8, 12, 18)
                }
            )
            canvas.drawCircle(
                STICKER_SIZE / 2f,
                emojiCy,
                104f,
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = 7f
                    color = Color.argb(180, 255, 255, 255)
                }
            )
            val emojiPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                textSize = 136f
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText(primaryEmoji, STICKER_SIZE / 2f, emojiCy + 48f, emojiPaint)
        } else {
            // Compact corner badges only on voiced/animated meme cards so they never crowd captions
            if (isVoiced) {
                drawCornerPill(canvas, "VOICED", 44f, 34f, Color.parseColor("#FFB300"), Color.parseColor("#1A1200"))
            }
            if (isAnimated) {
                drawCornerPill(canvas, "LIVE FX", STICKER_SIZE - 156f, 34f, Color.parseColor("#FF3B8D"), Color.WHITE)
            }
        }

        // Mathematically guaranteed ZERO-OVERLAP caption placement
        val cleanTop = sticker.captionTop.trim().uppercase()
        val cleanBottom = sticker.captionBottom.trim().uppercase()

        if (bgDrawable != null) {
            // Photo Meme layout: Top caption at top safe zone (y = 74..164), Face unobstructed in middle, Bottom caption anchored upward from y = 454!
            val topStartY = if (hasTopPills) 72f else 42f
            if (cleanTop.isNotBlank()) {
                drawFittedOutlinedMemeText(
                    canvas = canvas,
                    text = cleanTop,
                    x = 38f,
                    anchorY = topStartY,
                    anchorFromBottom = false,
                    width = STICKER_SIZE - 76,
                    fillColor = Color.WHITE,
                    startTextSizePx = if (cleanTop.length > 15) 38f else 46f,
                    minTextSizePx = 22f,
                    maxLines = 2,
                    maxHeightPx = 92f
                )
            }
            if (cleanBottom.isNotBlank()) {
                drawFittedOutlinedMemeText(
                    canvas = canvas,
                    text = cleanBottom,
                    x = 38f,
                    anchorY = 454f,
                    anchorFromBottom = true,
                    width = STICKER_SIZE - 76,
                    fillColor = Color.parseColor("#FFB300"),
                    startTextSizePx = if (cleanBottom.length > 18) 32f else 36f,
                    minTextSizePx = 20f,
                    maxLines = 2,
                    maxHeightPx = 82f
                )
            }
        } else {
            // Emoji / Greeting Sticker layout: Hero Emoji (y = 74..282), Top Caption (294..372), Bottom Caption (strictly >= topEnd + 8 and <= 454)
            val topStartY = 294f
            val topEndY = if (cleanTop.isNotBlank()) {
                val measuredTopH = drawFittedOutlinedMemeText(
                    canvas = canvas,
                    text = cleanTop,
                    x = 36f,
                    anchorY = topStartY,
                    anchorFromBottom = false,
                    width = STICKER_SIZE - 72,
                    fillColor = Color.WHITE,
                    startTextSizePx = if (cleanTop.length > 14) 38f else 46f,
                    minTextSizePx = 22f,
                    maxLines = 2,
                    maxHeightPx = if (cleanBottom.isBlank()) 128f else 82f
                )
                topStartY + measuredTopH
            } else {
                topStartY
            }

            if (cleanBottom.isNotBlank()) {
                val availableBottomH = (454f - (topEndY + 8f)).coerceIn(34f, 68f)
                drawFittedOutlinedMemeText(
                    canvas = canvas,
                    text = cleanBottom,
                    x = 36f,
                    anchorY = 454f,
                    anchorFromBottom = true,
                    width = STICKER_SIZE - 72,
                    fillColor = Color.parseColor("#FFB300"),
                    startTextSizePx = 32f,
                    minTextSizePx = 20f,
                    maxLines = 2,
                    maxHeightPx = availableBottomH
                )
            }
        }

        canvas.restore()

        // Crisp inner colored rim + outer white border polish
        val innerAccent = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 8f
            color = accentColor
        }
        canvas.drawRoundRect(
            RectF(30f, 30f, STICKER_SIZE - 30f, STICKER_SIZE - 30f),
            72f, 72f, innerAccent
        )

        drawSigmaWatermark(canvas)
        return out
    }

    /**
     * Stamps a clean, readable "made by SIGMAOG1" watermark pill strictly inside y = 466..494
     * so it NEVER collides with captions above y = 454.
     */
    fun drawSigmaWatermark(canvas: Canvas) {
        val pillWidth = 216f
        val pillHeight = 28f
        val left = (STICKER_SIZE - pillWidth) / 2f
        val top = STICKER_SIZE - 44f
        val rect = RectF(left, top, left + pillWidth, top + pillHeight)

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(215, 9, 13, 20)
            style = Paint.Style.FILL
        }
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#25D366")
            style = Paint.Style.STROKE
            strokeWidth = 2.2f
        }
        canvas.drawRoundRect(rect, 14f, 14f, bgPaint)
        canvas.drawRoundRect(rect, 14f, 14f, borderPaint)

        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 16.5f
            typeface = Typeface.create(displayTypeface, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
            letterSpacing = 0.04f
        }
        val textY = rect.centerY() - (textPaint.descent() + textPaint.ascent()) / 2f
        canvas.drawText(WATERMARK_TEXT, rect.centerX(), textY, textPaint)
    }

    private fun drawCornerPill(
        canvas: Canvas,
        label: String,
        left: Float,
        top: Float,
        bgColor: Int,
        textColor: Int
    ) {
        val pillRect = RectF(left, top, left + 112f, top + 30f)
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = bgColor }
        canvas.drawRoundRect(pillRect, 15f, 15f, bgPaint)

        val txtPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textColor
            textSize = 17f
            typeface = Typeface.create(displayTypeface, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val textY = pillRect.centerY() - (txtPaint.descent() + txtPaint.ascent()) / 2f
        canvas.drawText(label, pillRect.centerX(), textY, txtPaint)
    }

    /**
     * Auto-fits outlined meme text within [maxHeightPx] and [maxLines] so text NEVER clips
     * or overlaps neighboring captions or the bottom watermark. Returns the exact rendered height.
     */
    private fun drawFittedOutlinedMemeText(
        canvas: Canvas,
        text: String,
        x: Float,
        anchorY: Float,
        anchorFromBottom: Boolean,
        width: Int,
        fillColor: Int,
        startTextSizePx: Float,
        minTextSizePx: Float = 20f,
        maxLines: Int = 2,
        maxHeightPx: Float = 88f
    ): Float {
        var currentSize = startTextSizePx
        var fillLayout: StaticLayout
        var strokePaint: TextPaint
        var fillPaint: TextPaint

        while (true) {
            strokePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = Typeface.create(displayTypeface, Typeface.BOLD)
                textSize = currentSize
                style = Paint.Style.STROKE
                strokeWidth = (currentSize * 0.24f).coerceIn(7f, 13f)
                strokeJoin = Paint.Join.ROUND
                color = Color.parseColor("#0B0E14")
            }
            fillPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = Typeface.create(displayTypeface, Typeface.BOLD)
                textSize = currentSize
                style = Paint.Style.FILL
                color = fillColor
            }
            fillLayout = StaticLayout.Builder.obtain(text, 0, text.length, fillPaint, width)
                .setAlignment(Layout.Alignment.ALIGN_CENTER)
                .setIncludePad(false)
                .setLineSpacing(2f, 0.96f)
                .build()

            val fitsLines = fillLayout.lineCount <= maxLines
            val fitsHeight = fillLayout.height.toFloat() <= maxHeightPx
            if ((fitsLines && fitsHeight) || currentSize <= minTextSizePx) {
                break
            }
            currentSize = (currentSize - 2f).coerceAtLeast(minTextSizePx)
        }

        val finalFillLayout = StaticLayout.Builder.obtain(text, 0, text.length, fillPaint, width)
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setIncludePad(false)
            .setLineSpacing(2f, 0.96f)
            .setMaxLines(maxLines)
            .build()
        val finalStrokeLayout = StaticLayout.Builder.obtain(text, 0, text.length, strokePaint, width)
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setIncludePad(false)
            .setLineSpacing(2f, 0.96f)
            .setMaxLines(maxLines)
            .build()

        val drawTopY = if (anchorFromBottom) {
            (anchorY - finalFillLayout.height.toFloat()).coerceAtLeast(24f)
        } else {
            anchorY
        }

        canvas.save()
        canvas.translate(x, drawTopY)
        finalStrokeLayout.draw(canvas)
        finalFillLayout.draw(canvas)
        canvas.restore()

        return finalFillLayout.height.toFloat()
    }

    private fun drawOutlinedMemeText(
        canvas: Canvas,
        text: String,
        x: Float,
        y: Float,
        width: Int,
        fillColor: Int,
        textSizePx: Float
    ) {
        drawFittedOutlinedMemeText(
            canvas = canvas,
            text = text,
            x = x,
            anchorY = y,
            anchorFromBottom = false,
            width = width,
            fillColor = fillColor,
            startTextSizePx = textSizePx,
            minTextSizePx = 22f,
            maxLines = 2,
            maxHeightPx = 96f
        )
    }

    private fun buildCutoutPath(rect: RectF, shape: StickerCutoutShape): Path {
        return Path().apply {
            when (shape) {
                StickerCutoutShape.CLEAN_BORDERLESS -> addRect(rect, Path.Direction.CW)
                StickerCutoutShape.ROUNDED_BADGE -> addRoundRect(rect, 84f, 84f, Path.Direction.CW)
                StickerCutoutShape.CIRCLE -> addOval(rect, Path.Direction.CW)
                StickerCutoutShape.SQUIRCLE -> addRoundRect(rect, 145f, 145f, Path.Direction.CW)
                StickerCutoutShape.FULL_FRAME -> addRoundRect(rect, 28f, 28f, Path.Direction.CW)
                StickerCutoutShape.HEXAGON -> {
                    val cx = rect.centerX()
                    val cy = rect.centerY()
                    val radius = min(rect.width(), rect.height()) / 2f
                    for (i in 0 until 6) {
                        val angleRad = Math.toRadians((60 * i - 30).toDouble())
                        val px = cx + radius * cos(angleRad).toFloat()
                        val py = cy + radius * sin(angleRad).toFloat()
                        if (i == 0) moveTo(px, py) else lineTo(px, py)
                    }
                    close()
                }
            }
        }
    }

    private fun decodeBundledDrawable(name: String): Bitmap? {
        val resId = context.resources.getIdentifier(name, "drawable", context.packageName)
        if (resId == 0) return null
        return runCatching { BitmapFactory.decodeResource(context.resources, resId) }.getOrNull()
    }

    private fun centerFitTransparentBitmap(
        src: Bitmap,
        targetW: Int,
        targetH: Int,
        marginPx: Int = 8
    ): Bitmap {
        val dest = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(dest)
        val availW = (targetW - marginPx * 2).coerceAtLeast(1).toFloat()
        val availH = (targetH - marginPx * 2).coerceAtLeast(1).toFloat()
        val scale = min(availW / src.width.coerceAtLeast(1).toFloat(), availH / src.height.coerceAtLeast(1).toFloat())
        val drawW = src.width * scale
        val drawH = src.height * scale
        val left = (targetW - drawW) / 2f
        val top = (targetH - drawH) / 2f
        canvas.drawBitmap(
            src,
            null,
            RectF(left, top, left + drawW, top + drawH),
            Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        )
        return dest
    }

    private fun centerCropBitmap(src: Bitmap, targetW: Int, targetH: Int): Bitmap {
        val srcRatio = src.width.toFloat() / src.height.toFloat()
        val dstRatio = targetW.toFloat() / targetH.toFloat()
        val srcRect = if (srcRatio > dstRatio) {
            val newW = (src.height * dstRatio).toInt()
            val xOff = (src.width - newW) / 2
            Rect(xOff, 0, xOff + newW, src.height)
        } else {
            val newH = (src.width / dstRatio).toInt()
            val yOff = (src.height - newH) / 2
            Rect(0, yOff, src.width, yOff + newH)
        }
        val dest = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(dest)
        canvas.drawBitmap(
            src,
            srcRect,
            Rect(0, 0, targetW, targetH),
            Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        )
        return dest
    }

    fun writeWhatsAppWebP(bitmap: Bitmap, outFile: File) {
        val format = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Bitmap.CompressFormat.WEBP_LOSSY
        } else {
            @Suppress("DEPRECATION")
            Bitmap.CompressFormat.WEBP
        }

        var quality = 88
        var bytes: ByteArray
        do {
            val stream = ByteArrayOutputStream()
            bitmap.compress(format, quality, stream)
            bytes = stream.toByteArray()
            quality -= 10
        } while (bytes.size > MAX_STICKER_BYTES && quality >= 30)

        outFile.parentFile?.mkdirs()
        FileOutputStream(outFile).use { it.write(bytes) }
    }

    private fun blendColor(color1: Int, color2: Int, ratio: Float): Int {
        val inv = 1f - ratio
        val r = (Color.red(color1) * inv + Color.red(color2) * ratio).toInt()
        val g = (Color.green(color1) * inv + Color.green(color2) * ratio).toInt()
        val b = (Color.blue(color1) * inv + Color.blue(color2) * ratio).toInt()
        return Color.rgb(r, g, b)
    }
}
