package com.example.ai

import android.graphics.Bitmap
import android.util.Log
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

class GeminiStickerService {

    private val imageModel by lazy {
        val config = generationConfig {
            responseModalities = listOf(ResponseModality.IMAGE)
        }
        Firebase.ai.generativeModel(
            modelName = "gemini-nano-banana-2.1",
            generationConfig = config
        )
    }

    private val vinglishIdeasModel by lazy {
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
        val config = generationConfig {
            responseMimeType = "application/json"
            responseSchema = ideaSchema
        }
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash",
            generationConfig = config
        )
    }

    private val trendDiscoveryModel by lazy {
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
        val config = generationConfig {
            responseMimeType = "application/json"
            responseSchema = trendSchema
        }
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash",
            generationConfig = config
        )
    }

    suspend fun generateStickerImage(
        userPrompt: String,
        style: StickerAiStyle
    ): Bitmap {
        val fullPrompt = buildString {
            append("Create a single centered WhatsApp die-cut sticker illustration of: ")
            append(userPrompt.trim())
            append(". Art style: ")
            append(style.promptDirective)
            append(". Keep the subject crisp, expressive, bold colors, clean isolated sticker silhouette with a thick white sticker border on a dark solid background. Do not render messy small text.")
        }

        val response = withTimeout(60_000L) {
            imageModel.generateContent(fullPrompt)
        }
        val bitmap = response.candidates.firstOrNull()
            ?.content?.parts?.filterIsInstance<ImagePart>()
            ?.firstOrNull()?.image

        return bitmap ?: throw IllegalStateException("Gemini did not return an image. Try a clearer sticker prompt.")
    }

    suspend fun remixPhotoAsSticker(
        sourceBitmap: Bitmap,
        style: StickerAiStyle,
        extraInstruction: String
    ): Bitmap {
        val prompt = buildString {
            append("Transform this photo into a high-craft WhatsApp die-cut vinyl sticker. ")
            append("Apply style: ${style.promptDirective}. ")
            if (extraInstruction.isNotBlank()) {
                append("Extra detail: ${extraInstruction.trim()}. ")
            }
            append("Keep the main subject recognizable, expressive, vibrant, with a thick crisp white die-cut sticker outline.")
        }

        val response = withTimeout(60_000L) {
            imageModel.generateContent(
                content {
                    image(sourceBitmap)
                    text(prompt)
                }
            )
        }
        val bitmap = response.candidates.firstOrNull()
            ?.content?.parts?.filterIsInstance<ImagePart>()
            ?.firstOrNull()?.image

        return bitmap ?: throw IllegalStateException("Gemini could not remix this photo. Please try again.")
    }

    suspend fun generateVinglishCaptions(topic: String): List<VinglishCaptionIdea> {
        val prompt = """
            Generate 4 super funny, relatable Indian & Pakistani Vinglish (Roman Urdu / Hinglish + English slang like 'Kya bolti public', 'Scene kya hai', 'Full vibes', 'Bhai op') WhatsApp voiced sticker ideas about: "$topic".
            Keep captions ultra punchy for stickers and make voiceScript fun to hear aloud!
        """.trimIndent()

        val response = withTimeout(45_000L) {
            vinglishIdeasModel.generateContent(prompt)
        }
        val rawJson = response.text
            ?: throw IllegalStateException("Empty response from Gemini.")

        val root = JSONObject(rawJson)
        val ideasArr = root.getJSONArray("ideas")
        return buildList {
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

        try {
            val response = withTimeout(45_000L) {
                trendDiscoveryModel.generateContent(prompt)
            }
            val rawJson = response.text
                ?: throw IllegalStateException("Trend discovery returned empty data.")

            val root = JSONObject(rawJson)
            val packsArr = root.getJSONArray("packs")
            return buildList {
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
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Trend discovery failed", e)
            throw e
        }
    }
}
