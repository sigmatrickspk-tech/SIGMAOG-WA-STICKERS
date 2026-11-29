package com.example.ai

import android.graphics.Bitmap
import android.util.Log
import com.example.data.ResilientApiManager
import com.example.data.StickerAiStyle
import com.example.data.StickerAnimationStyle
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.ImagePart
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "GeminiStickerService"

data class VinglishCaptionIdea(
    val captionTop: String,
    val captionBottom: String,
    val voiceScript: String,
    val emojis: String,
    val animationStyle: StickerAnimationStyle
)

data class DiscoveredTrendSticker(
    val captionTop: String,
    val captionBottom: String,
    val voiceScript: String,
    val emojis: String,
    val animationStyle: StickerAnimationStyle,
    val accentColorHex: String
)

data class DiscoveredTrendPack(
    val packName: String,
    val category: String,
    val description: String,
    val trendSource: String,
    val heatScore: Int,
    val stickers: List<DiscoveredTrendSticker>
)

data class AiImageResult(
    val bitmap: Bitmap,
    val modelUsed: String,
    val usedFailover: Boolean
)

/**
 * Firebase AI Logic service with automatic multi-model failover chain:
 * - Image generation: gemini-nano-banana-2.1 -> gemini-3.1-flash-lite-image -> gemini-3-pro-image
 * - Text/JSON generation: gemini-3.8-flash -> gemini-3.5-flash-lite
 * Automatically switches models on failure/timeout/quota and reports health to ResilientApiManager.
 */
class GeminiStickerService {

    private val imageGenerationConfig by lazy {
        generationConfig {
            responseModalities = listOf(ResponseModality.IMAGE)
        }
    }

    private val imageModels by lazy {
        listOf(
            Triple(
                "ai_img_primary",
                "gemini-nano-banana-2.1",
                Firebase.ai.generativeModel("gemini-nano-banana-2.1", generationConfig = imageGenerationConfig)
            ),
            Triple(
                "ai_img_lite",
                "gemini-3.1-flash-lite-image",
                Firebase.ai.generativeModel("gemini-3.1-flash-lite-image", generationConfig = imageGenerationConfig)
            ),
            Triple(
                "ai_img_pro",
                "gemini-3-pro-image",
                Firebase.ai.generativeModel("gemini-3-pro-image", generationConfig = imageGenerationConfig)
            )
        )
    }

    private val vinglishIdeasConfig by lazy {
        val ideaSchema = Schema.obj(
            properties = mapOf(
                "ideas" to Schema.array(
                    items = Schema.obj(
                        properties = mapOf(
                            "captionTop" to Schema.string("Short punchy Urdu-English Vinglish top caption, max 3 words"),
                            "captionBottom" to Schema.string("Short funny punchline bottom caption, max 3 words"),
                            "voiceScript" to Schema.string("Expressive spoken Vinglish voice drop line under 12 words"),
                            "emojis" to Schema.string("2 comma-separated emojis like 🔥,😎"),
                            "animationStyle" to Schema.enumeration(
                                values = listOf("BOUNCE", "WOBBLE", "PULSE", "SPIN_POP", "NEON_GLOW"),
                                description = "Sticker tap animation style"
                            )
                        )
                    ),
                    description = "Exactly 4 hilarious Indian/Pakistani Vinglish WhatsApp sticker ideas"
                )
            )
        )
        generationConfig {
            responseMimeType = "application/json"
            responseSchema = ideaSchema
        }
    }

    private val vinglishModels by lazy {
        listOf(
            Triple(
                "ai_text_primary",
                "gemini-3.8-flash",
                Firebase.ai.generativeModel("gemini-3.8-flash", generationConfig = vinglishIdeasConfig)
            ),
            Triple(
                "ai_text_lite",
                "gemini-3.5-flash-lite",
                Firebase.ai.generativeModel("gemini-3.5-flash-lite", generationConfig = vinglishIdeasConfig)
            )
        )
    }

    private val trendDiscoveryConfig by lazy {
        val trendSchema = Schema.obj(
            properties = mapOf(
                "packs" to Schema.array(
                    items = Schema.obj(
                        properties = mapOf(
                            "packName" to Schema.string("Catchy viral sticker pack title, max 24 chars"),
                            "category" to Schema.string("Short category like Desi Memes, Reels Viral, Savage Roast, Cricket Hype"),
                            "description" to Schema.string("1-sentence hype description of why this trend is viral"),
                            "trendSource" to Schema.string("Social platform e.g. Instagram Reels, YouTube Shorts, X Trending, WhatsApp Viral"),
                            "heatScore" to Schema.integer("Trend virality score from 85 to 99"),
                            "stickers" to Schema.array(
                                items = Schema.obj(
                                    properties = mapOf(
                                        "captionTop" to Schema.string("Punchy Vinglish meme top line, max 3 words"),
                                        "captionBottom" to Schema.string("Punchy Vinglish bottom line, max 3 words"),
                                        "voiceScript" to Schema.string("Spoken Urdu/Hindi/English Vinglish voice line for voiced sticker"),
                                        "emojis" to Schema.string("2 comma-separated emojis"),
                                        "animationStyle" to Schema.enumeration(
                                            values = listOf("BOUNCE", "WOBBLE", "PULSE", "SPIN_POP", "NEON_GLOW")
                                        ),
                                        "accentColorHex" to Schema.string("Vibrant hex color like #25D366, #FFB300, #FF3B8D, #00E5FF, #8B5CF6")
                                    )
                                ),
                                description = "Exactly 4 stickers in this trending pack"
                            )
                        )
                    ),
                    description = "2 fresh viral Indian/Pakistani and global social media WhatsApp sticker packs"
                )
            )
        )
        generationConfig {
            responseMimeType = "application/json"
            responseSchema = trendSchema
        }
    }

    private val trendModels by lazy {
        listOf(
            Triple(
                "ai_text_primary",
                "gemini-3.8-flash",
                Firebase.ai.generativeModel("gemini-3.8-flash", generationConfig = trendDiscoveryConfig)
            ),
            Triple(
                "ai_text_lite",
                "gemini-3.5-flash-lite",
                Firebase.ai.generativeModel("gemini-3.5-flash-lite", generationConfig = trendDiscoveryConfig)
            )
        )
    }

    suspend fun generateStickerImageWithFailover(
        userPrompt: String,
        style: StickerAiStyle
    ): AiImageResult {
        val fullPrompt = buildString {
            append("Create a single centered WhatsApp sticker illustration of: ")
            append(userPrompt.trim())
            append(". Art style: ")
            append(style.promptDirective)
            append(". Make the subject super expressive, vibrant, clean isolated character or object with NO square box frame, NO rectangular border, and NO messy text. Place cleanly on a pure uniform solid background so it cuts out effortlessly.")
        }

        var lastError: Exception? = null
        imageModels.forEachIndexed { idx, (providerId, modelName, model) ->
            val start = System.currentTimeMillis()
            try {
                val response = withTimeout(55_000L) {
                    model.generateContent(fullPrompt)
                }
                val bitmap = response.candidates.firstOrNull()
                    ?.content?.parts?.filterIsInstance<ImagePart>()
                    ?.firstOrNull()?.image
                if (bitmap != null) {
                    ResilientApiManager.recordSuccess(
                        providerId = providerId,
                        latencyMs = System.currentTimeMillis() - start,
                        isBackupFailover = idx > 0
                    )
                    return AiImageResult(bitmap = bitmap, modelUsed = modelName, usedFailover = idx > 0)
                }
                val emptyErr = IllegalStateException("$modelName returned no image.")
                ResilientApiManager.recordFailure(providerId, emptyErr.message ?: "No image")
                lastError = emptyErr
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "AI image model $modelName failed, trying next model in failover chain: ${e.message}")
                ResilientApiManager.recordFailure(providerId, e.message ?: "Error")
                lastError = e
                // If API key itself is invalid (e.g., placeholder CI build), stop retrying remaining cloud models immediately
                if (e.message?.contains("API key not valid", ignoreCase = true) == true) {
                    throw e
                }
            }
        }
        throw lastError ?: IllegalStateException("AI image generation unavailable right now.")
    }

    suspend fun generateStickerImage(
        userPrompt: String,
        style: StickerAiStyle
    ): Bitmap = generateStickerImageWithFailover(userPrompt, style).bitmap

    suspend fun remixPhotoAsSticker(
        sourceBitmap: Bitmap,
        style: StickerAiStyle,
        extraInstruction: String
    ): Bitmap {
        val prompt = buildString {
            append("Completely transform this photo into an illustrated cartoon WhatsApp sticker (do NOT return the raw photograph — genuinely redraw it as cartoon/illustration art!). ")
            append("Target style: ${style.promptDirective}. ")
            if (extraInstruction.isNotBlank()) {
                append("Extra detail: ${extraInstruction.trim()}. ")
            }
            append("Keep the person or subject clearly recognizable with expressive cartoon eyes, clean cel-shaded colors, bold linework, isolated subject with NO square photo border and NO background clutter.")
        }

        var lastError: Exception? = null
        imageModels.forEachIndexed { idx, (providerId, modelName, model) ->
            val start = System.currentTimeMillis()
            try {
                val response = withTimeout(55_000L) {
                    model.generateContent(
                        content {
                            image(sourceBitmap)
                            text(prompt)
                        }
                    )
                }
                val bitmap = response.candidates.firstOrNull()
                    ?.content?.parts?.filterIsInstance<ImagePart>()
                    ?.firstOrNull()?.image
                if (bitmap != null) {
                    ResilientApiManager.recordSuccess(
                        providerId = providerId,
                        latencyMs = System.currentTimeMillis() - start,
                        isBackupFailover = idx > 0
                    )
                    return bitmap
                }
                ResilientApiManager.recordFailure(providerId, "No remixed image returned")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Photo remix model $modelName failed, switching failover: ${e.message}")
                ResilientApiManager.recordFailure(providerId, e.message ?: "Error")
                lastError = e
                if (e.message?.contains("API key not valid", ignoreCase = true) == true) {
                    throw e
                }
            }
        }
        throw lastError ?: IllegalStateException("AI photo remix failed. Please try again.")
    }

    /**
     * Converts a user's uploaded selfie/portrait into a crisp chibi cartoon face avatar head
     * on a clean solid dark background (#14181F) with a thick white die-cut outline so
     * AvatarStickerEngine can cleanly extract the head and place it onto all 12 emotion/action
     * sticker templates with zero messy edges.
     */
    suspend fun generateCartoonFaceAvatar(sourcePhoto: Bitmap): Bitmap {
        val prompt = """
            Turn the person in this photo into a super clean, adorable 2D chibi cartoon face avatar head sticker (head and face only, NO body, NO shoulders, NO text, NO props).
            Preserve the person's exact hairstyle, glasses if worn, beard/mustache if present, eyebrows, skin tone, and facial likeness in a charming expressive anime-chibi style with big bright eyes and smooth shading.
            Center the cartoon head neatly in the middle of the square canvas with a crisp thick white die-cut sticker outline around the head contour.
            Place the isolated head on a completely uniform flat dark charcoal background (#14181F) with zero gradients, zero patterns, and zero shadows outside the white border.
        """.trimIndent()

        var lastError: Exception? = null
        imageModels.forEachIndexed { idx, (providerId, modelName, model) ->
            val start = System.currentTimeMillis()
            try {
                val response = withTimeout(55_000L) {
                    model.generateContent(
                        content {
                            image(sourcePhoto)
                            text(prompt)
                        }
                    )
                }
                val bitmap = response.candidates.firstOrNull()
                    ?.content?.parts?.filterIsInstance<ImagePart>()
                    ?.firstOrNull()?.image
                if (bitmap != null) {
                    ResilientApiManager.recordSuccess(
                        providerId = providerId,
                        latencyMs = System.currentTimeMillis() - start,
                        isBackupFailover = idx > 0
                    )
                    return bitmap
                }
                ResilientApiManager.recordFailure(providerId, "No avatar image returned")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Avatar generation model $modelName failed, trying failover: ${e.message}")
                ResilientApiManager.recordFailure(providerId, e.message ?: "Error")
                lastError = e
                if (e.message?.contains("API key not valid", ignoreCase = true) == true) {
                    throw e
                }
            }
        }
        throw lastError ?: IllegalStateException("AI avatar generation temporarily unavailable.")
    }

    suspend fun generateVinglishCaptions(topic: String): List<VinglishCaptionIdea> {
        val prompt = """
            Generate 4 super funny, relatable Indian & Pakistani Vinglish (Roman Urdu / Hinglish + English slang like 'Kya bolti public', 'Scene kya hai', 'Full vibes', 'Bhai op') WhatsApp voiced sticker ideas about: "$topic".
            Keep captions ultra punchy for stickers and make voiceScript fun to hear aloud!
        """.trimIndent()

        var lastError: Exception? = null
        vinglishModels.forEachIndexed { idx, (providerId, modelName, model) ->
            val start = System.currentTimeMillis()
            try {
                val response = withTimeout(40_000L) {
                    model.generateContent(prompt)
                }
                val rawJson = response.text ?: throw IllegalStateException("Empty response from $modelName.")
                val root = JSONObject(rawJson)
                val ideasArr = root.getJSONArray("ideas")
                val parsed = buildList {
                    for (i in 0 until ideasArr.length()) {
                        val obj = ideasArr.getJSONObject(i)
                        add(
                            VinglishCaptionIdea(
                                captionTop = obj.getString("captionTop"),
                                captionBottom = obj.optString("captionBottom", ""),
                                voiceScript = obj.getString("voiceScript"),
                                emojis = obj.optString("emojis", "🔥,😎"),
                                animationStyle = StickerAnimationStyle.fromString(
                                    obj.optString("animationStyle", "BOUNCE")
                                )
                            )
                        )
                    }
                }
                if (parsed.isNotEmpty()) {
                    ResilientApiManager.recordSuccess(
                        providerId = providerId,
                        latencyMs = System.currentTimeMillis() - start,
                        isBackupFailover = idx > 0
                    )
                    return parsed
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Vinglish model $modelName failed, trying failover: ${e.message}")
                ResilientApiManager.recordFailure(providerId, e.message ?: "Error")
                lastError = e
            }
        }
        throw lastError ?: IllegalStateException("Could not generate Vinglish captions right now.")
    }

    suspend fun discoverTrendingStickerPacks(existingPackNames: List<String>): List<DiscoveredTrendPack> {
        val avoidClause = if (existingPackNames.isNotEmpty()) {
            "Avoid repeating these existing pack names: ${existingPackNames.joinToString(", ")}."
        } else ""

        val prompt = """
            You are the SigmaOG WA Stickers Social Trend Radar.
            Generate 2 fresh, viral, high-energy Indian/Pakistani Vinglish (Roman Urdu + Hinglish + Gen-Z English) & global meme WhatsApp sticker packs inspired by current Instagram Reels, YouTube Shorts, cricket/gaming, chai/biryani culture, and X/WhatsApp trends.
            Each pack must have 4 voiced + animated stickers with punchy captions and hilarious spoken Vinglish voice scripts.
            $avoidClause
        """.trimIndent()

        var lastError: Exception? = null
        trendModels.forEachIndexed { idx, (providerId, modelName, model) ->
            val start = System.currentTimeMillis()
            try {
                val response = withTimeout(45_000L) {
                    model.generateContent(prompt)
                }
                val rawJson = response.text ?: throw IllegalStateException("Trend discovery returned empty data.")
                val root = JSONObject(rawJson)
                val packsArr = root.getJSONArray("packs")
                val parsed = buildList {
                    for (i in 0 until packsArr.length()) {
                        val p = packsArr.getJSONObject(i)
                        val sArr = p.getJSONArray("stickers")
                        val stickers = buildList {
                            for (j in 0 until sArr.length()) {
                                val s = sArr.getJSONObject(j)
                                add(
                                    DiscoveredTrendSticker(
                                        captionTop = s.getString("captionTop"),
                                        captionBottom = s.optString("captionBottom", ""),
                                        voiceScript = s.getString("voiceScript"),
                                        emojis = s.optString("emojis", "🔥,😂"),
                                        animationStyle = StickerAnimationStyle.fromString(
                                            s.optString("animationStyle", "BOUNCE")
                                        ),
                                        accentColorHex = s.optString("accentColorHex", "#25D366")
                                    )
                                )
                            }
                        }
                        if (stickers.size >= 3) {
                            add(
                                DiscoveredTrendPack(
                                    packName = p.getString("packName"),
                                    category = p.optString("category", "Reels Viral"),
                                    description = p.optString("description", "Fresh viral social media meme drop."),
                                    trendSource = p.optString("trendSource", "Reels & Shorts"),
                                    heatScore = p.optInt("heatScore", 94).coerceIn(80, 99),
                                    stickers = stickers
                                )
                            )
                        }
                    }
                }
                if (parsed.isNotEmpty()) {
                    ResilientApiManager.recordSuccess(
                        providerId = providerId,
                        latencyMs = System.currentTimeMillis() - start,
                        isBackupFailover = idx > 0
                    )
                    return parsed
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Trend discovery model $modelName failed, switching failover: ${e.message}")
                ResilientApiManager.recordFailure(providerId, e.message ?: "Error")
                lastError = e
            }
        }
        throw lastError ?: IllegalStateException("Trend discovery failed across all AI models.")
    }
}
