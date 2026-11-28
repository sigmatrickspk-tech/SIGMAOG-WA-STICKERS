package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.audio.MemeSoundEffect
import java.io.File
import java.util.ArrayDeque
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

enum class AvatarEmotionTemplate(
    val id: String,
    val title: String,
    val badge: String,
    val captionTop: String,
    val captionBottom: String,
    val emojis: String,
    val accentHex: String,
    val secondaryHex: String,
    val animationStyle: StickerAnimationStyle,
    val soundEffect: MemeSoundEffect
) {
    FUNNY_ROFL(
        id = "funny_rofl",
        title = "Funny ROFL",
        badge = "FUNNY",
        captionTop = "HAS HAS KE",
        captionBottom = "LOTPOT BRO 😂",
        emojis = "😂,🤣",
        accentHex = "#FFB300",
        secondaryHex = "#FF6D00",
        animationStyle = StickerAnimationStyle.WOBBLE,
        soundEffect = MemeSoundEffect.COMEDY_DRUM
    ),
    SAD_MOYE(
        id = "sad_moye",
        title = "Sad Moye",
        badge = "SAD",
        captionTop = "MOYE MOYE",
        captionBottom = "DIL TOOT GAYA 😭",
        emojis = "😭,💔",
        accentHex = "#3B82F6",
        secondaryHex = "#1E3A8A",
        animationStyle = StickerAnimationStyle.WOBBLE,
        soundEffect = MemeSoundEffect.SAD_VIOLIN_MOYE
    ),
    ANGRY_ROAST(
        id = "angry_roast",
        title = "Angry Roast",
        badge = "ANGRY",
        captionTop = "CHUP KAR BHAI!",
        captionBottom = "FULL ROAST 🔥",
        emojis = "😡,🔥",
        accentHex = "#FF3B30",
        secondaryHex = "#FF8F00",
        animationStyle = StickerAnimationStyle.GLITCH_SHAKE,
        soundEffect = MemeSoundEffect.VINE_BOOM
    ),
    SIGMA_BOSS(
        id = "sigma_boss",
        title = "Sigma Boss",
        badge = "SIGMA",
        captionTop = "SIGMA MODE",
        captionBottom = "ATTITUDE 100% 🗿",
        emojis = "😎,🗿",
        accentHex = "#25D366",
        secondaryHex = "#00E5FF",
        animationStyle = StickerAnimationStyle.PULSE,
        soundEffect = MemeSoundEffect.SIGMA_PHONK
    ),
    SHOCKED_WTF(
        id = "shocked_wtf",
        title = "Shocked Bro",
        badge = "SHOCKED",
        captionTop = "KYA SCENE HAI?!",
        captionBottom = "FULL SHOCK 😱",
        emojis = "😱,⚡",
        accentHex = "#00E5FF",
        secondaryHex = "#7C3AED",
        animationStyle = StickerAnimationStyle.GLITCH_SHAKE,
        soundEffect = MemeSoundEffect.BRUH_DROP
    ),
    LOVE_HEART(
        id = "love_heart",
        title = "Love Vibes",
        badge = "LOVE",
        captionTop = "DIL SE PYAR",
        captionBottom = "BESTIE FOREVER ❤️",
        emojis = "❤️,😍",
        accentHex = "#FF3B8D",
        secondaryHex = "#FFB300",
        animationStyle = StickerAnimationStyle.PULSE,
        soundEffect = MemeSoundEffect.CRICKET_ROAR
    ),
    THUMBS_UP(
        id = "thumbs_up",
        title = "Thumbs Up",
        badge = "ACTION",
        captionTop = "SCENE ON HAI!",
        captionBottom = "FULL SUPPORT 👍",
        emojis = "👍,🔥",
        accentHex = "#25D366",
        secondaryHex = "#FFB300",
        animationStyle = StickerAnimationStyle.BOUNCE,
        soundEffect = MemeSoundEffect.AIRHORN_HYPE
    ),
    CHAI_CHILL(
        id = "chai_chill",
        title = "Chai Action",
        badge = "ACTION",
        captionTop = "CHAI PEELO",
        captionBottom = "CHILL KARO BRO ☕",
        emojis = "☕,😎",
        accentHex = "#F59E0B",
        secondaryHex = "#25D366",
        animationStyle = StickerAnimationStyle.BOUNCE,
        soundEffect = MemeSoundEffect.CHAI_CHIME
    ),
    FACEPALM_BRUH(
        id = "facepalm_bruh",
        title = "Bruh Facepalm",
        badge = "ACTION",
        captionTop = "BRUH MOMENT",
        captionBottom = "KYA KAR DIYA 🤦",
        emojis = "🤦,💀",
        accentHex = "#8B5CF6",
        secondaryHex = "#FF3B8D",
        animationStyle = StickerAnimationStyle.WOBBLE,
        soundEffect = MemeSoundEffect.BRUH_DROP
    ),
    PARTY_DANCE(
        id = "party_dance",
        title = "Party Dance",
        badge = "ACTION",
        captionTop = "FULL PARTY",
        captionBottom = "NACHO BRO 🕺",
        emojis = "🕺,🎉",
        accentHex = "#EC4899",
        secondaryHex = "#00E5FF",
        animationStyle = StickerAnimationStyle.SPIN_POP,
        soundEffect = MemeSoundEffect.AIRHORN_HYPE
    ),
    SLEEPY_ZZZ(
        id = "sleepy_zzz",
        title = "Sleepy Mode",
        badge = "MOOD",
        captionTop = "5 MIN AUR",
        captionBottom = "SONE DO BRO 😴",
        emojis = "😴,🌙",
        accentHex = "#6366F1",
        secondaryHex = "#00E5FF",
        animationStyle = StickerAnimationStyle.NEON_GLOW,
        soundEffect = MemeSoundEffect.SAD_VIOLIN_MOYE
    ),
    MIC_DROP(
        id = "mic_drop",
        title = "Mic Drop",
        badge = "ACTION",
        captionTop = "MIC DROP BOSS",
        captionBottom = "GAME OVER 🎤",
        emojis = "🎤,👑",
        accentHex = "#FFB300",
        secondaryHex = "#25D366",
        animationStyle = StickerAnimationStyle.GLITCH_SHAKE,
        soundEffect = MemeSoundEffect.SIGMA_PHONK
    )
}

/**
 * High-precision Avatar Face Cutout & 12-Template Emotion/Action Compositor.
 * Cleanly isolates the avatar head (removing dark/solid backdrops with zero boxy mess),
 * mounts it seamlessly onto expressive cartoon action bodies & emotion scenes,
 * stamps "made by SIGMAOG1", and supports both static & true Animated WebP export.
 */
class AvatarStickerEngine(private val context: Context) {

    companion object {
        const val PACK_PUBLISHER_BRAND = "made by SIGMA OG 1 • SigmaOG WA Stickers"
        const val CREATOR_AVATAR_PACK_ID = "pack_sigmaog1_avatar_emotions"
        const val CREATOR_AVATAR_ANIMATED_PACK_ID = "pack_sigmaog1_avatar_animated"
        private const val SIZE = 512
    }

    private val displayTypeface: Typeface by lazy {
        runCatching { ResourcesCompat.getFont(context, R.font.space_grotesk) }
            .getOrNull() ?: Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }

    /**
     * Loads the bundled creator avatar (SIGMA OG 1's chibi face) cleanly as a transparent head cutout.
     */
    fun loadCreatorAvatarHead(): Bitmap? {
        val raw = runCatching {
            BitmapFactory.decodeResource(context.resources, R.drawable.sigmaog_creator_avatar)
        }.getOrNull() ?: return null
        val head = extractCleanAvatarHead(raw)
        if (head !== raw) raw.recycle()
        return head
    }

    /**
     * Removes any solid/dark outer backdrop from an AI or chibi avatar bitmap via border flood-fill
     * alpha matting + soft edge feathering, then tightly crops and centers the clean head silhouette.
     */
    fun extractCleanAvatarHead(source: Bitmap): Bitmap {
        val working = scaleToMaxSide(source, 360)
        val w = working.width
        val h = working.height
        val pixels = IntArray(w * h)
        working.getPixels(pixels, 0, w, 0, 0, w, h)

        // Sample corner background color average
        val cornerSamples = listOf(
            pixels[0],
            pixels[w - 1],
            pixels[(h - 1) * w],
            pixels[(h - 1) * w + (w - 1)],
            pixels[w / 2],
            pixels[(h - 1) * w + w / 2]
        )
        val avgR = cornerSamples.map { Color.red(it) }.average().toInt()
        val avgG = cornerSamples.map { Color.green(it) }.average().toInt()
        val avgB = cornerSamples.map { Color.blue(it) }.average().toInt()

        val visited = BooleanArray(w * h)
        val isBg = BooleanArray(w * h)
        val queue = ArrayDeque<Int>(w * 4)

        fun colorDist(c: Int): Float {
            val dr = (Color.red(c) - avgR).toFloat()
            val dg = (Color.green(c) - avgG).toFloat()
            val db = (Color.blue(c) - avgB).toFloat()
            return kotlin.math.sqrt(dr * dr + dg * dg + db * db)
        }

        // Seed border pixels that match corner backdrop tone
        for (x in 0 until w) {
            val topIdx = x
            val botIdx = (h - 1) * w + x
            if (Color.alpha(pixels[topIdx]) < 24 || colorDist(pixels[topIdx]) < 62f) {
                visited[topIdx] = true; isBg[topIdx] = true; queue.add(topIdx)
            }
            if (Color.alpha(pixels[botIdx]) < 24 || colorDist(pixels[botIdx]) < 62f) {
                visited[botIdx] = true; isBg[botIdx] = true; queue.add(botIdx)
            }
        }
        for (y in 0 until h) {
            val leftIdx = y * w
            val rightIdx = y * w + (w - 1)
            if (!visited[leftIdx] && (Color.alpha(pixels[leftIdx]) < 24 || colorDist(pixels[leftIdx]) < 62f)) {
                visited[leftIdx] = true; isBg[leftIdx] = true; queue.add(leftIdx)
            }
            if (!visited[rightIdx] && (Color.alpha(pixels[rightIdx]) < 24 || colorDist(pixels[rightIdx]) < 62f)) {
                visited[rightIdx] = true; isBg[rightIdx] = true; queue.add(rightIdx)
            }
        }

        val dx4 = intArrayOf(1, -1, 0, 0)
        val dy4 = intArrayOf(0, 0, 1, -1)
        while (queue.isNotEmpty()) {
            val idx = queue.removeFirst()
            val cx = idx % w
            val cy = idx / w
            for (d in 0 until 4) {
                val nx = cx + dx4[d]
                val ny = cy + dy4[d]
                if (nx in 0 until w && ny in 0 until h) {
                    val nIdx = ny * w + nx
                    if (!visited[nIdx]) {
                        val c = pixels[nIdx]
                        if (Color.alpha(c) < 24 || colorDist(c) < 58f) {
                            visited[nIdx] = true
                            isBg[nIdx] = true
                            queue.add(nIdx)
                        }
                    }
                }
            }
        }

        // Apply transparency + 1px anti-aliased edge feathering
        var minX = w
        var maxX = 0
        var minY = h
        var maxY = 0
        var foregroundCount = 0

        for (y in 0 until h) {
            for (x in 0 until w) {
                val idx = y * w + x
                if (isBg[idx]) {
                    pixels[idx] = Color.TRANSPARENT
                } else {
                    val dist = colorDist(pixels[idx])
                    val touchesBg = (x > 0 && isBg[idx - 1]) || (x < w - 1 && isBg[idx + 1]) ||
                        (y > 0 && isBg[idx - w]) || (y < h - 1 && isBg[idx + w])
                    if (touchesBg && dist < 85f) {
                        val alpha = ((dist / 85f) * 230f).toInt().coerceIn(30, 230)
                        val c = pixels[idx]
                        pixels[idx] = Color.argb(alpha, Color.red(c), Color.green(c), Color.blue(c))
                    }
                    foregroundCount++
                    if (x < minX) minX = x
                    if (x > maxX) maxX = x
                    if (y < minY) minY = y
                    if (y > maxY) maxY = y
                }
            }
        }

        // If flood fill left almost nothing or took less than 5% background (e.g., busy photo), use clean circular portrait mask
        val bgRatio = 1f - (foregroundCount.toFloat() / (w * h).toFloat())
        if (foregroundCount < (w * h * 0.10f) || bgRatio < 0.04f) {
            val circleHead = createCleanDieCutHeadFromPhoto(working)
            if (working !== source) working.recycle()
            return circleHead
        }

        val masked = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        masked.setPixels(pixels, 0, w, 0, 0, w, h)
        if (working !== source) working.recycle()

        val cropW = (maxX - minX + 1).coerceAtLeast(16)
        val cropH = (maxY - minY + 1).coerceAtLeast(16)
        val cropped = Bitmap.createBitmap(masked, minX, minY, cropW, cropH)
        masked.recycle()

        // Normalize into a crisp centered 320x320 transparent head canvas
        val out = Bitmap.createBitmap(320, 320, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val pad = 12f
        val avail = 320f - pad * 2f
        val scale = min(avail / cropW.toFloat(), avail / cropH.toFloat())
        val dw = cropW * scale
        val dh = cropH * scale
        val left = (320f - dw) / 2f
        val top = (320f - dh) / 2f
        canvas.drawBitmap(
            cropped,
            null,
            RectF(left, top, left + dw, top + dh),
            Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        )
        cropped.recycle()
        return out
    }

    /**
     * Self-healing on-device cartoon face avatar synthesizer used automatically if Cloud AI is
     * offline/rate-limited. Produces a vibrant cartoonized, die-cut head avatar with crisp white
     * sticker border and zero messy background.
     */
    fun createOnDeviceCartoonAvatar(sourcePhoto: Bitmap): Bitmap {
        val base = createCleanDieCutHeadFromPhoto(sourcePhoto)
        val w = base.width
        val h = base.height
        val stylized = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(stylized)

        // Boost vibrancy & warm comic contrast
        val cm = ColorMatrix().apply {
            setSaturation(1.32f)
        }
        val contrast = 1.14f
        val translate = (-0.5f * contrast + 0.5f) * 255f
        val contrastMatrix = ColorMatrix(
            floatArrayOf(
                contrast, 0f, 0f, 0f, translate,
                0f, contrast, 0f, 0f, translate,
                0f, 0f, contrast, 0f, translate,
                0f, 0f, 0f, 1f, 0f
            )
        )
        cm.postConcat(contrastMatrix)
        canvas.drawBitmap(
            base,
            0f,
            0f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { colorFilter = ColorMatrixColorFilter(cm) }
        )

        // Subtle toon quantization on opaque pixels for authentic cartoon illustration feel
        val px = IntArray(w * h)
        stylized.getPixels(px, 0, w, 0, 0, w, h)
        for (i in px.indices) {
            val c = px[i]
            val a = Color.alpha(c)
            if (a > 24) {
                val r = ((Color.red(c) / 22) * 22 + 10).coerceIn(0, 255)
                val g = ((Color.green(c) / 22) * 22 + 10).coerceIn(0, 255)
                val b = ((Color.blue(c) / 22) * 22 + 10).coerceIn(0, 255)
                px[i] = Color.argb(a, r, g, b)
            }
        }
        stylized.setPixels(px, 0, w, 0, 0, w, h)
        base.recycle()
        return stylized
    }

    private fun createCleanDieCutHeadFromPhoto(sourcePhoto: Bitmap): Bitmap {
        val side = min(sourcePhoto.width, sourcePhoto.height)
        val left = (sourcePhoto.width - side) / 2
        // Slightly bias upper-center where faces sit in selfies
        val top = ((sourcePhoto.height - side) * 0.35f).toInt().coerceIn(0, max(0, sourcePhoto.height - side))
        val cropped = Bitmap.createBitmap(sourcePhoto, left, top, side, side)
        val scaled = Bitmap.createScaledBitmap(cropped, 290, 290, true)
        if (cropped !== sourcePhoto) cropped.recycle()

        val out = Bitmap.createBitmap(320, 320, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val ovalRect = RectF(24f, 16f, 296f, 304f)
        val clipPath = Path().apply { addOval(ovalRect, Path.Direction.CW) }

        // Crisp white die-cut sticker outline
        canvas.drawOval(
            RectF(14f, 6f, 306f, 314f),
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
        )
        canvas.drawOval(
            RectF(20f, 12f, 300f, 308f),
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#1D1917") }
        )

        canvas.save()
        canvas.clipPath(clipPath)
        canvas.drawBitmap(scaled, null, ovalRect, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
        canvas.restore()
        scaled.recycle()
        return out
    }

    /**
     * Composites a clean transparent avatar head onto a specific Emotion / Action Template
     * (with exact cartoon body, hands, props, aura, bold caption, and "made by SIGMAOG1" stamp).
     * Supports [animPhase] (0f..1f) so animated frames move props, tears, fire, hands & head smoothly!
     */
    fun renderTemplateStickerBitmap(
        avatarHead: Bitmap,
        template: AvatarEmotionTemplate,
        customTopCaption: String = template.captionTop,
        customBottomCaption: String = template.captionBottom,
        animPhase: Float = 0f
    ): Bitmap {
        val out = Bitmap.createBitmap(SIZE, SIZE, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val accent = Color.parseColor(template.accentHex)
        val secondary = Color.parseColor(template.secondaryHex)
        val wave = sin(animPhase * 2.0 * Math.PI).toFloat()

        // 1. Clean circular/badge die-cut scene aura (never messy square edges)
        val auraRect = RectF(24f, 28f, SIZE - 24f, SIZE - 28f)
        val badgePath = Path().apply { addRoundRect(auraRect, 96f, 96f, Path.Direction.CW) }

        // Outer vinyl white border
        canvas.drawPath(
            badgePath,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                this.style = Paint.Style.STROKE
                strokeWidth = 20f
                color = Color.WHITE
            }
        )

        canvas.save()
        canvas.clipPath(badgePath)

        // Rich atmospheric backdrop tailored to emotion
        val darkTone = Color.parseColor("#0B1018")
        canvas.drawRect(
            auraRect,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = RadialGradient(
                    SIZE / 2f,
                    SIZE * 0.46f,
                    SIZE * 0.62f,
                    intArrayOf(blend(accent, darkTone, 0.35f), blend(secondary, darkTone, 0.72f), darkTone),
                    floatArrayOf(0f, 0.58f, 1f),
                    Shader.TileMode.CLAMP
                )
            }
        )

        // Dynamic comic burst rays behind character
        val rayPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(38, 255, 255, 255)
            this.style = Paint.Style.FILL
        }
        val rcx = SIZE / 2f
        val rcy = SIZE * 0.46f
        for (i in 0 until 12) {
            val baseDeg = i * 30f + wave * 6f
            val a1 = Math.toRadians(baseDeg.toDouble())
            val a2 = Math.toRadians((baseDeg + 11f).toDouble())
            val ray = Path().apply {
                moveTo(rcx, rcy)
                lineTo(rcx + 360f * cos(a1).toFloat(), rcy + 360f * sin(a1).toFloat())
                lineTo(rcx + 360f * cos(a2).toFloat(), rcy + 360f * sin(a2).toFloat())
                close()
            }
            canvas.drawPath(ray, rayPaint)
        }

        // 2. Draw cartoon hoodie/body shoulders aligned precisely under the avatar head
        drawCartoonActionBody(canvas, template, accent, secondary, wave)

        // 3. Place avatar head with emotion-matched tilt/bounce (properly anchored, zero mess)
        val headSize = when (template) {
            AvatarEmotionTemplate.THUMBS_UP,
            AvatarEmotionTemplate.CHAI_CHILL,
            AvatarEmotionTemplate.PARTY_DANCE,
            AvatarEmotionTemplate.MIC_DROP -> 236f
            else -> 252f
        }
        val headCx = SIZE / 2f + when (template) {
            AvatarEmotionTemplate.ANGRY_ROAST, AvatarEmotionTemplate.SHOCKED_WTF -> wave * 8f
            else -> 0f
        }
        val headCy = 224f + when (template) {
            AvatarEmotionTemplate.FUNNY_ROFL, AvatarEmotionTemplate.PARTY_DANCE -> -abs(wave) * 10f
            AvatarEmotionTemplate.SAD_MOYE, AvatarEmotionTemplate.SLEEPY_ZZZ -> wave * 5f
            else -> -wave * 6f
        }
        val headTilt = when (template) {
            AvatarEmotionTemplate.FUNNY_ROFL -> -8f + wave * 8f
            AvatarEmotionTemplate.SAD_MOYE -> -5f + wave * 3f
            AvatarEmotionTemplate.PARTY_DANCE -> wave * 11f
            AvatarEmotionTemplate.FACEPALM_BRUH -> 7f + wave * 3f
            AvatarEmotionTemplate.ANGRY_ROAST -> wave * 6f
            else -> wave * 3.5f
        }

        canvas.save()
        canvas.rotate(headTilt, headCx, headCy)
        val headRect = RectF(
            headCx - headSize / 2f,
            headCy - headSize / 2f,
            headCx + headSize / 2f,
            headCy + headSize / 2f
        )
        // Subtle glow halo behind head
        canvas.drawCircle(
            headCx,
            headCy,
            headSize * 0.48f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(65, Color.red(accent), Color.green(accent), Color.blue(accent)) }
        )
        canvas.drawBitmap(
            avatarHead,
            null,
            headRect,
            Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        )

        // 4. Draw face-aligned emotion props (pixel shades, tears, anger mark, sweat, blush)
        drawFaceAlignedProps(canvas, template, headRect, wave)
        canvas.restore()

        // 5. Draw foreground action hands & props (thumbs up, chai cup, mic drop, facepalm, hearts, rain, Zzz)
        drawForegroundActionProps(canvas, template, accent, secondary, wave)

        // 6. Top & bottom bold meme captions (strictly non-overlapping, bottom-anchored above watermark)
        val topText = customTopCaption.trim().uppercase()
        if (topText.isNotBlank()) {
            drawOutlinedCaption(
                canvas = canvas,
                text = topText,
                anchorY = 40f,
                anchorFromBottom = false,
                fillColor = Color.WHITE,
                startTextSizePx = if (topText.length > 14) 34f else 42f,
                maxHeightPx = 78f
            )
        }
        val bottomText = customBottomCaption.trim().uppercase()
        if (bottomText.isNotBlank()) {
            drawOutlinedCaption(
                canvas = canvas,
                text = bottomText,
                anchorY = SIZE - 52f,
                anchorFromBottom = true,
                fillColor = Color.parseColor("#FFB300"),
                startTextSizePx = if (bottomText.length > 14) 30f else 36f,
                maxHeightPx = 74f
            )
        }

        canvas.restore()

        // Inner neon rim
        canvas.drawRoundRect(
            RectF(30f, 34f, SIZE - 30f, SIZE - 34f),
            88f,
            88f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                this.style = Paint.Style.STROKE
                strokeWidth = 7f
                color = accent
            }
        )

        // Mandatory creator watermark
        drawSigmaWatermark(canvas)
        return out
    }

    private fun drawCartoonActionBody(
        canvas: Canvas,
        template: AvatarEmotionTemplate,
        accent: Int,
        secondary: Int,
        wave: Float
    ) {
        val hoodieColor = when (template) {
            AvatarEmotionTemplate.SAD_MOYE -> Color.parseColor("#1D4ED8")
            AvatarEmotionTemplate.ANGRY_ROAST -> Color.parseColor("#B91C1C")
            AvatarEmotionTemplate.SIGMA_BOSS -> Color.parseColor("#111827")
            AvatarEmotionTemplate.LOVE_HEART -> Color.parseColor("#BE185D")
            AvatarEmotionTemplate.CHAI_CHILL -> Color.parseColor("#92400E")
            AvatarEmotionTemplate.SLEEPY_ZZZ -> Color.parseColor("#312E81")
            else -> blend(accent, Color.parseColor("#111827"), 0.45f)
        }

        // Stylized chibi hoodie torso anchored right beneath the head chin
        val torsoRect = RectF(146f, 310f + wave * 3f, 366f, 476f + wave * 3f)
        val torsoPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                torsoRect.left, torsoRect.top, torsoRect.right, torsoRect.bottom,
                hoodieColor, blend(secondary, Color.BLACK, 0.55f), Shader.TileMode.CLAMP
            )
        }
        canvas.drawRoundRect(torsoRect, 72f, 72f, torsoPaint)
        canvas.drawRoundRect(
            torsoRect,
            72f,
            72f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                this.style = Paint.Style.STROKE
                strokeWidth = 8f
                color = Color.WHITE
            }
        )

        // Hoodie collar drawstrings
        val cordPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            strokeWidth = 6f
            strokeCap = Paint.Cap.ROUND
        }
        canvas.drawLine(232f, 336f, 224f, 386f, cordPaint)
        canvas.drawLine(280f, 336f, 288f, 386f, cordPaint)
    }

    private fun drawFaceAlignedProps(
        canvas: Canvas,
        template: AvatarEmotionTemplate,
        headRect: RectF,
        wave: Float
    ) {
        val cx = headRect.centerX()
        val eyeY = headRect.top + headRect.height() * 0.54f
        val emojiPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER }

        when (template) {
            AvatarEmotionTemplate.SIGMA_BOSS -> {
                // Iconic pixel "Deal With It" sunglasses aligned cleanly across the eyes
                val gw = headRect.width() * 0.64f
                val gh = headRect.height() * 0.14f
                val left = cx - gw / 2f
                val top = eyeY - gh / 2f
                val glassPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#0A0D12") }
                val glintPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#25D366") }
                // Bridge bar
                canvas.drawRect(left, top, left + gw, top + gh * 0.35f, glassPaint)
                // Left lens
                canvas.drawRoundRect(RectF(left + gw * 0.05f, top, left + gw * 0.44f, top + gh), 6f, 6f, glassPaint)
                // Right lens
                canvas.drawRoundRect(RectF(left + gw * 0.56f, top, left + gw * 0.95f, top + gh), 6f, 6f, glassPaint)
                // Neon pixel glints
                canvas.drawRect(left + gw * 0.12f, top + gh * 0.25f, left + gw * 0.24f, top + gh * 0.52f, glintPaint)
                canvas.drawRect(left + gw * 0.63f, top + gh * 0.25f, left + gw * 0.75f, top + gh * 0.52f, glintPaint)
                // Crown perched cleanly on top of hair
                emojiPaint.textSize = 62f
                canvas.drawText("👑", cx, headRect.top + 24f + wave * 4f, emojiPaint)
            }
            AvatarEmotionTemplate.SAD_MOYE -> {
                // Animated blue tear streams from both eyes
                val tearPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.parseColor("#60A5FA")
                    this.style = Paint.Style.FILL
                }
                val leftEyeX = cx - headRect.width() * 0.16f
                val rightEyeX = cx + headRect.width() * 0.16f
                val tearShift = abs(wave) * 14f
                canvas.drawOval(RectF(leftEyeX - 9f, eyeY + 14f, leftEyeX + 9f, eyeY + 58f + tearShift), tearPaint)
                canvas.drawOval(RectF(rightEyeX - 9f, eyeY + 14f, rightEyeX + 9f, eyeY + 58f + tearShift), tearPaint)
                // Rain cloud above head
                emojiPaint.textSize = 62f
                canvas.drawText("🌧️", cx, headRect.top + 18f, emojiPaint)
            }
            AvatarEmotionTemplate.FUNNY_ROFL -> {
                // Flying crying-laughing tears on left & right of eyes
                val tearPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#38BDF8") }
                val spread = 8f + abs(wave) * 10f
                canvas.drawOval(RectF(headRect.left - 12f - spread, eyeY - 4f, headRect.left + 26f - spread, eyeY + 20f), tearPaint)
                canvas.drawOval(RectF(headRect.right - 26f + spread, eyeY - 4f, headRect.right + 12f + spread, eyeY + 20f), tearPaint)
            }
            AvatarEmotionTemplate.ANGRY_ROAST -> {
                // Fiery red comic anger vein & steam
                emojiPaint.textSize = 54f
                canvas.drawText("💢", headRect.right - 26f, headRect.top + 56f + wave * 4f, emojiPaint)
                emojiPaint.textSize = 46f
                canvas.drawText("🔥", headRect.left + 12f, headRect.top + 60f - wave * 4f, emojiPaint)
            }
            AvatarEmotionTemplate.SHOCKED_WTF -> {
                emojiPaint.textSize = 56f
                canvas.drawText("💧", headRect.right - 14f, headRect.top + 74f + abs(wave) * 8f, emojiPaint)
                canvas.drawText("⁉️", headRect.left + 14f, headRect.top + 54f, emojiPaint)
            }
            AvatarEmotionTemplate.LOVE_HEART -> {
                val blushPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(115, 255, 59, 141) }
                canvas.drawCircle(cx - headRect.width() * 0.21f, eyeY + 24f, 18f, blushPaint)
                canvas.drawCircle(cx + headRect.width() * 0.21f, eyeY + 24f, 18f, blushPaint)
                emojiPaint.textSize = 48f
                canvas.drawText("💖", headRect.left + 14f, headRect.top + 54f - abs(wave) * 8f, emojiPaint)
                canvas.drawText("💕", headRect.right - 12f, headRect.top + 58f + abs(wave) * 8f, emojiPaint)
            }
            AvatarEmotionTemplate.SLEEPY_ZZZ -> {
                emojiPaint.textSize = 54f
                canvas.drawText("💤", headRect.right - 12f, headRect.top + 46f - abs(wave) * 10f, emojiPaint)
                emojiPaint.textSize = 42f
                canvas.drawText("🌙", headRect.left + 18f, headRect.top + 52f, emojiPaint)
            }
            else -> Unit
        }
    }

    private fun drawForegroundActionProps(
        canvas: Canvas,
        template: AvatarEmotionTemplate,
        accent: Int,
        secondary: Int,
        wave: Float
    ) {
        val emojiPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
        }
        when (template) {
            AvatarEmotionTemplate.THUMBS_UP -> {
                emojiPaint.textSize = 86f
                canvas.drawText("👍", 118f, 366f - abs(wave) * 12f, emojiPaint)
                canvas.drawText("👍", 394f, 366f - abs(wave) * 12f, emojiPaint)
                emojiPaint.textSize = 46f
                canvas.drawText("✨", 94f, 240f, emojiPaint)
                canvas.drawText("✨", 418f, 240f, emojiPaint)
            }
            AvatarEmotionTemplate.CHAI_CHILL -> {
                emojiPaint.textSize = 96f
                canvas.drawText("☕", 374f, 376f - wave * 6f, emojiPaint)
                emojiPaint.textSize = 56f
                canvas.drawText("💨", 380f, 294f - abs(wave) * 10f, emojiPaint)
                emojiPaint.textSize = 64f
                canvas.drawText("😎", 122f, 360f, emojiPaint)
            }
            AvatarEmotionTemplate.FACEPALM_BRUH -> {
                emojiPaint.textSize = 96f
                canvas.drawText("🤦", 386f, 368f + wave * 5f, emojiPaint)
                emojiPaint.textSize = 54f
                canvas.drawText("💫", 118f, 224f + wave * 6f, emojiPaint)
                canvas.drawText("💀", 122f, 354f, emojiPaint)
            }
            AvatarEmotionTemplate.PARTY_DANCE -> {
                emojiPaint.textSize = 82f
                canvas.drawText("🙌", 112f, 330f - abs(wave) * 16f, emojiPaint)
                canvas.drawText("🎉", 398f, 330f - abs(wave) * 16f, emojiPaint)
                emojiPaint.textSize = 48f
                canvas.drawText("🎵", 94f, 198f + wave * 10f, emojiPaint)
                canvas.drawText("🎶", 418f, 198f - wave * 10f, emojiPaint)
            }
            AvatarEmotionTemplate.MIC_DROP -> {
                emojiPaint.textSize = 92f
                canvas.drawText("🎤", 384f, 372f + abs(wave) * 16f, emojiPaint)
                emojiPaint.textSize = 54f
                canvas.drawText("💥", 382f, 412f, emojiPaint)
                emojiPaint.textSize = 68f
                canvas.drawText("🔥", 118f, 364f, emojiPaint)
            }
            AvatarEmotionTemplate.FUNNY_ROFL -> {
                emojiPaint.textSize = 74f
                canvas.drawText("😂", 112f, 358f - abs(wave) * 10f, emojiPaint)
                canvas.drawText("🤣", 400f, 358f - abs(wave) * 10f, emojiPaint)
            }
            AvatarEmotionTemplate.SAD_MOYE -> {
                emojiPaint.textSize = 74f
                canvas.drawText("💔", 116f, 360f, emojiPaint)
                canvas.drawText("🎻", 396f, 360f + wave * 6f, emojiPaint)
            }
            AvatarEmotionTemplate.ANGRY_ROAST -> {
                emojiPaint.textSize = 78f
                canvas.drawText("🔥", 112f, 362f - abs(wave) * 8f, emojiPaint)
                canvas.drawText("🔥", 400f, 362f - abs(wave) * 8f, emojiPaint)
            }
            AvatarEmotionTemplate.LOVE_HEART -> {
                emojiPaint.textSize = 82f
                canvas.drawText("❤️", 116f, 364f - abs(wave) * 10f, emojiPaint)
                canvas.drawText("❤️", 396f, 364f - abs(wave) * 10f, emojiPaint)
            }
            AvatarEmotionTemplate.SHOCKED_WTF -> {
                emojiPaint.textSize = 76f
                canvas.drawText("⚡", 108f, 344f, emojiPaint)
                canvas.drawText("⚡", 404f, 344f, emojiPaint)
            }
            AvatarEmotionTemplate.SIGMA_BOSS -> {
                emojiPaint.textSize = 72f
                canvas.drawText("🗿", 114f, 362f, emojiPaint)
                canvas.drawText("⚡", 398f, 362f - abs(wave) * 8f, emojiPaint)
            }
            AvatarEmotionTemplate.SLEEPY_ZZZ -> {
                emojiPaint.textSize = 72f
                canvas.drawText("⭐", 114f, 348f, emojiPaint)
                canvas.drawText("☁️", 396f, 360f, emojiPaint)
            }
        }
    }

    /**
     * Generates a breaking-meme reaction sticker starring the SIGMA OG 1 avatar reacting to
     * a brand-new internet meme headline so every new viral meme automatically gets an avatar drop!
     */
    fun renderAvatarReactionToViralMeme(
        avatarHead: Bitmap,
        memeHeadline: String,
        reactionTemplate: AvatarEmotionTemplate
    ): Bitmap {
        val cleanHeadline = memeHeadline
            .replace(Regex("[^A-Za-z0-9\\s!?'-]"), "")
            .trim()
            .split(Regex("\\s+"))
            .take(3)
            .joinToString(" ")
            .uppercase()
            .ifBlank { reactionTemplate.captionTop }
            .take(18)

        return renderTemplateStickerBitmap(
            avatarHead = avatarHead,
            template = reactionTemplate,
            customTopCaption = cleanHeadline,
            customBottomCaption = reactionTemplate.captionBottom
        )
    }

    /**
     * Writes either a crisp 512x512 static WebP OR a genuine 6-frame Animated WebP sticker
     * from the avatar head + template directly into the target pack file on disk.
     */
    fun renderTemplateToStickerFile(
        avatarHead: Bitmap,
        template: AvatarEmotionTemplate,
        outFile: File,
        animatedWebp: Boolean,
        renderer: StickerAssetRenderer,
        customTopCaption: String = template.captionTop,
        customBottomCaption: String = template.captionBottom
    ): File {
        if (animatedWebp) {
            val frames = List(6) { idx ->
                renderTemplateStickerBitmap(
                    avatarHead = avatarHead,
                    template = template,
                    customTopCaption = customTopCaption,
                    customBottomCaption = customBottomCaption,
                    animPhase = idx / 6f
                )
            }
            val ok = AnimatedWebpEncoder.encodeFramesToAnimatedWebP(
                frames = frames,
                frameDurationMs = 120,
                outFile = outFile
            )
            frames.forEach { runCatching { it.recycle() } }
            if (ok) return outFile
        }

        val bmp = renderTemplateStickerBitmap(
            avatarHead = avatarHead,
            template = template,
            customTopCaption = customTopCaption,
            customBottomCaption = customBottomCaption
        )
        renderer.writeWhatsAppWebP(bmp, outFile)
        bmp.recycle()
        return outFile
    }

    private fun drawOutlinedCaption(
        canvas: Canvas,
        text: String,
        anchorY: Float,
        anchorFromBottom: Boolean = false,
        fillColor: Int,
        startTextSizePx: Float,
        maxHeightPx: Float = 80f
    ) {
        val width = SIZE - 76
        var currentSize = startTextSizePx
        var strokePaint: TextPaint
        var fillPaint: TextPaint

        while (true) {
            strokePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = displayTypeface
                textSize = currentSize
                color = Color.parseColor("#080B10")
                this.style = Paint.Style.STROKE
                strokeWidth = (currentSize * 0.25f).coerceIn(7f, 12f)
                strokeJoin = Paint.Join.ROUND
            }
            fillPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = displayTypeface
                textSize = currentSize
                color = fillColor
                this.style = Paint.Style.FILL
            }
            val probe = StaticLayout.Builder
                .obtain(text, 0, text.length, fillPaint, width)
                .setAlignment(Layout.Alignment.ALIGN_CENTER)
                .setIncludePad(false)
                .setLineSpacing(2f, 0.96f)
                .build()
            if ((probe.lineCount <= 2 && probe.height.toFloat() <= maxHeightPx) || currentSize <= 20f) {
                break
            }
            currentSize = (currentSize - 2f).coerceAtLeast(20f)
        }

        val strokeLayout = StaticLayout.Builder
            .obtain(text, 0, text.length, strokePaint, width)
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setIncludePad(false)
            .setLineSpacing(2f, 0.96f)
            .setMaxLines(2)
            .build()
        val fillLayout = StaticLayout.Builder
            .obtain(text, 0, text.length, fillPaint, width)
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setIncludePad(false)
            .setLineSpacing(2f, 0.96f)
            .setMaxLines(2)
            .build()

        val drawY = if (anchorFromBottom) {
            (anchorY - fillLayout.height.toFloat()).coerceAtLeast(24f)
        } else {
            anchorY
        }

        canvas.save()
        canvas.translate(38f, drawY)
        strokeLayout.draw(canvas)
        fillLayout.draw(canvas)
        canvas.restore()
    }

    private fun drawSigmaWatermark(canvas: Canvas) {
        val label = StickerAssetRenderer.WATERMARK_TEXT
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = displayTypeface
            textSize = 18f
            color = Color.parseColor("#E6FFFFFF")
            textAlign = Paint.Align.CENTER
        }
        val textW = textPaint.measureText(label)
        val pillW = textW + 24f
        val pillH = 26f
        val left = (SIZE - pillW) / 2f
        val top = SIZE - pillH - 12f
        val pillRect = RectF(left, top, left + pillW, top + pillH)
        canvas.drawRoundRect(
            pillRect,
            13f,
            13f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(195, 8, 12, 18) }
        )
        canvas.drawRoundRect(
            pillRect,
            13f,
            13f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                this.style = Paint.Style.STROKE
                strokeWidth = 2f
                color = Color.parseColor("#25D366")
            }
        )
        canvas.drawText(label, SIZE / 2f, top + 18.5f, textPaint)
    }

    private fun scaleToMaxSide(bitmap: Bitmap, maxSide: Int): Bitmap {
        val maxDim = max(bitmap.width, bitmap.height)
        if (maxDim <= maxSide) return bitmap
        val ratio = maxSide.toFloat() / maxDim.toFloat()
        return Bitmap.createScaledBitmap(
            bitmap,
            (bitmap.width * ratio).toInt().coerceAtLeast(1),
            (bitmap.height * ratio).toInt().coerceAtLeast(1),
            true
        )
    }

    private fun blend(a: Int, b: Int, ratioB: Float): Int {
        val rA = 1f - ratioB
        return Color.argb(
            255,
            (Color.red(a) * rA + Color.red(b) * ratioB).toInt().coerceIn(0, 255),
            (Color.green(a) * rA + Color.green(b) * ratioB).toInt().coerceIn(0, 255),
            (Color.blue(a) * rA + Color.blue(b) * ratioB).toInt().coerceIn(0, 255)
        )
    }
}
