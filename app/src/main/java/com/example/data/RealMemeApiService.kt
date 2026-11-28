package com.example.data

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Log
import com.example.audio.MemeSoundEffect
import com.example.security.SecurityUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

private const val TAG = "RealMemeApiService"

data class RealInternetMeme(
    val id: String,
    val title: String,
    val imageUrl: String,
    val source: String,
    val isAnimatedFormat: Boolean,
    val suggestedSfx: MemeSoundEffect,
    val suggestedVinglish: String,
    val heatScore: Int = 92
)

/**
 * Fetches real live internet meme pictures & animated meme templates over HTTPS
 * (filtering NSFW and verifying strict HTTPS image URLs).
 */
class RealMemeApiService {

    suspend fun fetchLiveRealMemes(): List<RealInternetMeme> = withContext(Dispatchers.IO) {
        val collected = mutableListOf<RealInternetMeme>()

        // 1. Live Desi, Global & Viral Reddit Memes feed (meme-api.com public JSON)
        val endpoints = listOf(
            "https://meme-api.com/gimme/IndianDankMemes/10" to "Desi Reddit",
            "https://meme-api.com/gimme/memes/10" to "Global Memes",
            "https://meme-api.com/gimme/dankmemes/8" to "Viral Reddit"
        )
        for ((endpoint, sourceTag) in endpoints) {
            runCatching {
                val body = httpGetString(endpoint) ?: return@runCatching
                val json = JSONObject(body)
                val memesArr = json.optJSONArray("memes") ?: return@runCatching
                for (i in 0 until memesArr.length()) {
                    val item = memesArr.optJSONObject(i) ?: continue
                    if (item.optBoolean("nsfw", false)) continue
                    val rawUrl = item.optString("url", "")
                    val safeUrl = SecurityUtils.validateSafeHttpsUrl(rawUrl) ?: continue
                    if (safeUrl.isBlank()) continue
                    val lower = safeUrl.lowercase()
                    val isSupportedImage = lower.endsWith(".jpg") ||
                        lower.endsWith(".jpeg") ||
                        lower.endsWith(".png") ||
                        lower.endsWith(".webp") ||
                        lower.endsWith(".gif")
                    if (!isSupportedImage) continue

                    val title = item.optString("title", "Viral Meme").trim().ifBlank { "Viral Meme" }.take(48)
                    val ups = item.optInt("ups", 2500).coerceAtLeast(0)
                    val computedHeat = (75 + minOf(25, ups / 400)).coerceIn(75, 100)
                    val urlHex = (safeUrl.hashCode().toLong() and 0xFFFFFFFFL).toString(16)
                    val sfx = pickMemeSoundForIndex(collected.size)
                    collected.add(
                        RealInternetMeme(
                            id = "reddit_$urlHex",
                            title = title,
                            imageUrl = safeUrl,
                            source = sourceTag,
                            isAnimatedFormat = lower.endsWith(".gif") || lower.endsWith(".webp"),
                            suggestedSfx = sfx,
                            suggestedVinglish = pickVinglishPunchline(collected.size),
                            heatScore = computedHeat
                        )
                    )
                }
            }.onFailure {
                Log.w(TAG, "Meme feed $endpoint unavailable: ${it.message}")
            }
        }

        // 2. Iconic Real Meme Templates (Imgflip Public API — top 100 real internet memes)
        runCatching {
            val body = httpGetString("https://api.imgflip.com/get_memes") ?: return@runCatching
            val root = JSONObject(body)
            if (root.optBoolean("success", false)) {
                val memes = root.optJSONObject("data")?.optJSONArray("memes") ?: return@runCatching
                val limit = minOf(16, memes.length())
                for (i in 0 until limit) {
                    val item = memes.optJSONObject(i) ?: continue
                    val safeUrl = SecurityUtils.validateSafeHttpsUrl(item.optString("url", "")) ?: continue
                    if (safeUrl.isBlank()) continue
                    val name = item.optString("name", "Classic Meme").trim().ifBlank { "Classic Meme" }.take(44)
                    val sfx = pickMemeSoundForIndex(collected.size)
                    val templateId = item.optString("id", i.toString()).replace(Regex("[^a-zA-Z0-9_-]"), "")
                    val rankHeat = (98 - i).coerceIn(70, 98)
                    collected.add(
                        RealInternetMeme(
                            id = "imgflip_${templateId.ifBlank { i.toString() }}",
                            title = name,
                            imageUrl = safeUrl,
                            source = "Viral Classics",
                            isAnimatedFormat = false,
                            suggestedSfx = sfx,
                            suggestedVinglish = pickVinglishPunchline(collected.size),
                            heatScore = rankHeat
                        )
                    )
                }
            }
        }.onFailure {
            Log.w(TAG, "Imgflip templates unavailable: ${it.message}")
        }

        collected.distinctBy { it.imageUrl }
    }

    suspend fun downloadMemeBitmap(imageUrl: String): Bitmap? = withContext(Dispatchers.IO) {
        val safeUrl = SecurityUtils.validateSafeHttpsUrl(imageUrl) ?: return@withContext null
        if (safeUrl.isBlank()) return@withContext null
        runCatching {
            val conn = (URL(safeUrl).openConnection() as HttpURLConnection).apply {
                connectTimeout = 8_000
                readTimeout = 10_000
                instanceFollowRedirects = true
                setRequestProperty("User-Agent", "SigmaOGStickers/1.0")
            }
            try {
                if (conn.responseCode in 200..299) {
                    conn.inputStream.use { stream ->
                        BitmapFactory.decodeStream(stream)
                    }
                } else null
            } finally {
                conn.disconnect()
            }
        }.getOrNull()
    }

    private fun httpGetString(urlString: String): String? {
        val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 6_000
            readTimeout = 8_000
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", "SigmaOGStickers/1.0")
        }
        return try {
            if (conn.responseCode in 200..299) {
                conn.inputStream.bufferedReader().use { it.readText() }
            } else null
        } finally {
            conn.disconnect()
        }
    }

    private fun pickMemeSoundForIndex(idx: Int): MemeSoundEffect {
        val all = MemeSoundEffect.entries
        return all[idx % all.size]
    }

    private fun pickVinglishPunchline(idx: Int): String {
        val lines = listOf(
            "KYA SCENE HAI BRO!",
            "GAJAB BEIZZATTI 💀",
            "MOYE MOYE HO GAYA",
            "HEAVY DRIVER BHAI!",
            "SIGMA MODE ON 🗿",
            "PAISA BARBAAD 💸",
            "FULL POWER PUBLIC!",
            "CHAI PILO FRAANDS ☕"
        )
        return lines[idx % lines.size]
    }
}
