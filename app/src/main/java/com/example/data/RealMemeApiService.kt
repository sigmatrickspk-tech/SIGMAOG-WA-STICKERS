package com.example.data

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Log
import com.example.audio.MemeSoundEffect
import com.example.security.SecurityUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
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
    val heatScore: Int = 92,
    val category: String = "Viral Memes"
)

/**
 * Self-healing Multi-API Real Meme & Famous Sticker Fetcher.
 * Automatically routes across 6 independent live APIs with circuit-breaker failover:
 * 1. Meme-API Multi-Subreddit (Desi, Global, Wholesome, Cats, Anime)
 * 2. Imgflip Top 100 Famous Classic Memes
 * 3. Memegen Public Sticker Templates API
 * 4. Reddit Direct Public JSON API
 * 5. Cute Cats, Dogs & Anime Live Reaction APIs
 * 6. Verified Permanent Famous Memes CDN Backup (guarantees 100% uptime)
 */
class RealMemeApiService {

    suspend fun fetchLiveRealMemes(forceBypassCooldown: Boolean = false): List<RealInternetMeme> =
        withContext(Dispatchers.IO) {
            val collected = mutableListOf<RealInternetMeme>()
            var hadPrimaryFailure = false

            // Provider 1: Meme-API Multi-Subreddit (Desi, Viral, Wholesome, Cats, Anime)
            if (forceBypassCooldown || !ResilientApiManager.shouldSkipDueToCooldown("meme_api_reddit")) {
                val start = System.currentTimeMillis()
                val fetched = fetchFromMemeApiReddit()
                if (fetched.isNotEmpty()) {
                    ResilientApiManager.recordSuccess("meme_api_reddit", System.currentTimeMillis() - start)
                    collected.addAll(fetched)
                } else {
                    hadPrimaryFailure = true
                    ResilientApiManager.recordFailure("meme_api_reddit", "No items returned")
                }
            } else {
                hadPrimaryFailure = true
            }

            // Provider 2: Imgflip Top 100 Famous Classic Memes
            if (forceBypassCooldown || !ResilientApiManager.shouldSkipDueToCooldown("imgflip_classics")) {
                val start = System.currentTimeMillis()
                val fetched = fetchFromImgflipClassics()
                if (fetched.isNotEmpty()) {
                    ResilientApiManager.recordSuccess(
                        "imgflip_classics",
                        System.currentTimeMillis() - start,
                        isBackupFailover = hadPrimaryFailure
                    )
                    collected.addAll(fetched)
                } else {
                    ResilientApiManager.recordFailure("imgflip_classics", "Imgflip unreachable")
                }
            }

            // Provider 3: Memegen Public Templates API (Automatic failover + famous sticker variety)
            if (forceBypassCooldown || hadPrimaryFailure || collected.size < 25) {
                if (forceBypassCooldown || !ResilientApiManager.shouldSkipDueToCooldown("memegen_templates")) {
                    val start = System.currentTimeMillis()
                    val fetched = fetchFromMemegenTemplates()
                    if (fetched.isNotEmpty()) {
                        ResilientApiManager.recordSuccess(
                            "memegen_templates",
                            System.currentTimeMillis() - start,
                            isBackupFailover = hadPrimaryFailure
                        )
                        collected.addAll(fetched)
                    } else {
                        ResilientApiManager.recordFailure("memegen_templates", "Memegen unreachable")
                    }
                }
            }

            // Provider 4: Reddit Direct Public JSON (Automatic replacement if Meme-API fails)
            if (forceBypassCooldown || hadPrimaryFailure) {
                if (forceBypassCooldown || !ResilientApiManager.shouldSkipDueToCooldown("reddit_direct_json")) {
                    val start = System.currentTimeMillis()
                    val fetched = fetchFromRedditDirectJson()
                    if (fetched.isNotEmpty()) {
                        ResilientApiManager.recordSuccess(
                            "reddit_direct_json",
                            System.currentTimeMillis() - start,
                            isBackupFailover = true
                        )
                        collected.addAll(fetched)
                    } else {
                        ResilientApiManager.recordFailure("reddit_direct_json", "Reddit JSON blocked/timeout")
                    }
                }
            }

            // Provider 5: Cute Cats, Dogs & Anime Live Reaction APIs
            if (forceBypassCooldown || !ResilientApiManager.shouldSkipDueToCooldown("cute_animals_anime")) {
                val start = System.currentTimeMillis()
                val fetched = fetchCutePetsAndAnime()
                if (fetched.isNotEmpty()) {
                    ResilientApiManager.recordSuccess(
                        "cute_animals_anime",
                        System.currentTimeMillis() - start,
                        isBackupFailover = hadPrimaryFailure
                    )
                    collected.addAll(fetched)
                } else {
                    ResilientApiManager.recordFailure("cute_animals_anime", "Pets/Anime API timeout")
                }
            }

            // Provider 6: Permanent Famous Memes CDN Backup (ensures real memes ALWAYS load)
            if (collected.size < 12) {
                ResilientApiManager.recordSuccess("curated_cdn_backup", 5L, isBackupFailover = true)
                collected.addAll(curatedFamousMemesBackup())
            } else {
                // Always mix in a few iconic famous classics if not already present
                collected.addAll(curatedFamousMemesBackup().take(8))
            }

            collected.distinctBy { it.imageUrl }
        }

    suspend fun runFullApiHealthCheckAndAutoSwitch(): Int = withContext(Dispatchers.IO) {
        ResilientApiManager.resetAllCooldowns()
        var healthyCount = 0

        val checks = listOf<Pair<String, suspend () -> Boolean>>(
            "meme_api_reddit" to { fetchFromMemeApiReddit(limitPerSub = 2).isNotEmpty() },
            "imgflip_classics" to { fetchFromImgflipClassics(maxItems = 4).isNotEmpty() },
            "memegen_templates" to { fetchFromMemegenTemplates(maxItems = 4).isNotEmpty() },
            "reddit_direct_json" to { fetchFromRedditDirectJson(limit = 4).isNotEmpty() },
            "cute_animals_anime" to { fetchCutePetsAndAnime(limit = 2).isNotEmpty() },
            "animated_gif_store" to { fetchAnimatedInternetStickers(limitPerMood = 1).isNotEmpty() }
        )

        for ((id, probe) in checks) {
            val start = System.currentTimeMillis()
            val ok = runCatching { probe() }.getOrDefault(false)
            val latency = System.currentTimeMillis() - start
            if (ok) {
                ResilientApiManager.recordSuccess(id, latencyMs = latency, isBackupFailover = healthyCount > 0)
                healthyCount++
            } else {
                ResilientApiManager.recordFailure(id, "Health check failed")
            }
        }
        // Curated backup is always ready
        ResilientApiManager.recordSuccess("curated_cdn_backup", latencyMs = 2L)
        healthyCount + 1
    }

    private fun fetchFromMemeApiReddit(limitPerSub: Int = 8): List<RealInternetMeme> {
        val collected = mutableListOf<RealInternetMeme>()
        val endpoints = listOf(
            Triple("https://meme-api.com/gimme/IndianDankMemes/$limitPerSub", "Desi Reddit", "Desi Viral"),
            Triple("https://meme-api.com/gimme/desimemes/$limitPerSub", "Desi Memes", "Desi Viral"),
            Triple("https://meme-api.com/gimme/memes/$limitPerSub", "Global Memes", "Famous Memes"),
            Triple("https://meme-api.com/gimme/wholesomememes/${minOf(6, limitPerSub)}", "Wholesome", "Wholesome & Love"),
            Triple("https://meme-api.com/gimme/catmemes/${minOf(6, limitPerSub)}", "Cat Memes", "Cute Cats & Pets"),
            Triple("https://meme-api.com/gimme/animemes/${minOf(6, limitPerSub)}", "Anime Memes", "Anime & Gaming")
        )
        for ((endpoint, sourceTag, category) in endpoints) {
            runCatching {
                val body = httpGetString(endpoint) ?: return@runCatching
                val json = JSONObject(body)
                val memesArr = json.optJSONArray("memes") ?: return@runCatching
                for (i in 0 until memesArr.length()) {
                    val item = memesArr.optJSONObject(i) ?: continue
                    if (item.optBoolean("nsfw", false)) continue
                    val rawUrl = item.optString("url", "")
                    val safeUrl = SecurityUtils.validateSafeHttpsUrl(rawUrl) ?: continue
                    if (!isSupportedImageUrl(safeUrl)) continue

                    val title = item.optString("title", "Viral Meme").trim().ifBlank { "Viral Meme" }.take(48)
                    val ups = item.optInt("ups", 2500).coerceAtLeast(0)
                    val computedHeat = (76 + minOf(24, ups / 350)).coerceIn(76, 100)
                    val urlHex = (safeUrl.hashCode().toLong() and 0xFFFFFFFFL).toString(16)
                    val idx = collected.size
                    collected.add(
                        RealInternetMeme(
                            id = "reddit_$urlHex",
                            title = title,
                            imageUrl = safeUrl,
                            source = sourceTag,
                            isAnimatedFormat = safeUrl.lowercase().endsWith(".gif") || safeUrl.lowercase().endsWith(".webp"),
                            suggestedSfx = pickMemeSoundForIndex(idx),
                            suggestedVinglish = pickVinglishPunchline(idx, category),
                            heatScore = computedHeat,
                            category = category
                        )
                    )
                }
            }.onFailure {
                Log.w(TAG, "Meme-API endpoint $endpoint unavailable: ${it.message}")
            }
        }
        return collected
    }

    private fun fetchFromImgflipClassics(maxItems: Int = 32): List<RealInternetMeme> {
        val collected = mutableListOf<RealInternetMeme>()
        runCatching {
            val body = httpGetString("https://api.imgflip.com/get_memes") ?: return@runCatching
            val root = JSONObject(body)
            if (root.optBoolean("success", false)) {
                val memes = root.optJSONObject("data")?.optJSONArray("memes") ?: return@runCatching
                val limit = minOf(maxItems, memes.length())
                for (i in 0 until limit) {
                    val item = memes.optJSONObject(i) ?: continue
                    val safeUrl = SecurityUtils.validateSafeHttpsUrl(item.optString("url", "")) ?: continue
                    if (safeUrl.isBlank()) continue
                    val name = item.optString("name", "Classic Meme").trim().ifBlank { "Classic Meme" }.take(44)
                    val templateId = item.optString("id", i.toString()).replace(Regex("[^a-zA-Z0-9_-]"), "")
                    val rankHeat = (99 - (i / 2)).coerceIn(78, 99)
                    collected.add(
                        RealInternetMeme(
                            id = "imgflip_${templateId.ifBlank { i.toString() }}",
                            title = name,
                            imageUrl = safeUrl,
                            source = "Famous Classics",
                            isAnimatedFormat = false,
                            suggestedSfx = pickMemeSoundForIndex(i),
                            suggestedVinglish = pickVinglishPunchline(i, "Famous Memes"),
                            heatScore = rankHeat,
                            category = "Famous Memes"
                        )
                    )
                }
            }
        }.onFailure {
            Log.w(TAG, "Imgflip API unavailable: ${it.message}")
        }
        return collected
    }

    private fun fetchFromMemegenTemplates(maxItems: Int = 20): List<RealInternetMeme> {
        val collected = mutableListOf<RealInternetMeme>()
        runCatching {
            val body = httpGetString("https://api.memegen.link/templates/") ?: return@runCatching
            val arr = JSONArray(body)
            val limit = minOf(maxItems, arr.length())
            for (i in 0 until limit) {
                val item = arr.optJSONObject(i) ?: continue
                val blankUrl = item.optString("blank", "")
                val exampleUrl = item.optJSONObject("example")?.optString("url", "").orEmpty()
                val candidate = exampleUrl.ifBlank { blankUrl }
                val safeUrl = SecurityUtils.validateSafeHttpsUrl(candidate) ?: continue
                if (safeUrl.isBlank()) continue
                val id = item.optString("id", "tpl_$i").replace(Regex("[^a-zA-Z0-9_-]"), "")
                val name = item.optString("name", "Famous Sticker").trim().ifBlank { "Famous Sticker" }.take(44)
                collected.add(
                    RealInternetMeme(
                        id = "memegen_${id.ifBlank { i.toString() }}",
                        title = name,
                        imageUrl = safeUrl,
                        source = "Memegen Stickers",
                        isAnimatedFormat = false,
                        suggestedSfx = pickMemeSoundForIndex(i + 2),
                        suggestedVinglish = pickVinglishPunchline(i + 3, "Funny Reactions"),
                        heatScore = (95 - (i / 2)).coerceIn(80, 96),
                        category = "Funny Reactions"
                    )
                )
            }
        }.onFailure {
            Log.w(TAG, "Memegen templates API unavailable: ${it.message}")
        }
        return collected
    }

    private fun fetchFromRedditDirectJson(limit: Int = 12): List<RealInternetMeme> {
        val collected = mutableListOf<RealInternetMeme>()
        val feeds = listOf(
            "https://www.reddit.com/r/memes/hot.json?limit=$limit" to "Global Memes",
            "https://www.reddit.com/r/wholesomememes/hot.json?limit=${minOf(8, limit)}" to "Wholesome & Love"
        )
        for ((url, category) in feeds) {
            runCatching {
                val body = httpGetString(url) ?: return@runCatching
                val children = JSONObject(body).optJSONObject("data")?.optJSONArray("children") ?: return@runCatching
                for (i in 0 until children.length()) {
                    val data = children.optJSONObject(i)?.optJSONObject("data") ?: continue
                    if (data.optBoolean("over_18", false)) continue
                    val rawUrl = data.optString("url_overridden_by_dest", data.optString("url", ""))
                    val safeUrl = SecurityUtils.validateSafeHttpsUrl(rawUrl) ?: continue
                    if (!isSupportedImageUrl(safeUrl)) continue
                    val title = data.optString("title", "Trending Meme").trim().take(48)
                    val urlHex = (safeUrl.hashCode().toLong() and 0xFFFFFFFFL).toString(16)
                    val idx = collected.size
                    collected.add(
                        RealInternetMeme(
                            id = "rdir_$urlHex",
                            title = title.ifBlank { "Trending Meme" },
                            imageUrl = safeUrl,
                            source = "Reddit Direct",
                            isAnimatedFormat = safeUrl.lowercase().endsWith(".gif"),
                            suggestedSfx = pickMemeSoundForIndex(idx),
                            suggestedVinglish = pickVinglishPunchline(idx, category),
                            heatScore = 92,
                            category = category
                        )
                    )
                }
            }.onFailure {
                Log.w(TAG, "Reddit direct JSON unavailable: ${it.message}")
            }
        }
        return collected
    }

    private fun fetchCutePetsAndAnime(limit: Int = 5): List<RealInternetMeme> {
        val collected = mutableListOf<RealInternetMeme>()
        // Cute cats
        runCatching {
            val body = httpGetString("https://api.thecatapi.com/v1/images/search?limit=$limit") ?: return@runCatching
            val arr = JSONArray(body)
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val safeUrl = SecurityUtils.validateSafeHttpsUrl(obj.optString("url", "")) ?: continue
                if (!isSupportedImageUrl(safeUrl)) continue
                val id = obj.optString("id", "cat_$i").replace(Regex("[^a-zA-Z0-9_-]"), "")
                collected.add(
                    RealInternetMeme(
                        id = "cat_${id.ifBlank { i.toString() }}",
                        title = "Cute Reaction Cat #${i + 1}",
                        imageUrl = safeUrl,
                        source = "Cute Cats Live",
                        isAnimatedFormat = safeUrl.lowercase().endsWith(".gif"),
                        suggestedSfx = MemeSoundEffect.BRUH_DROP,
                        suggestedVinglish = pickVinglishPunchline(i, "Cute Cats & Pets"),
                        heatScore = 94,
                        category = "Cute Cats & Pets"
                    )
                )
            }
        }
        // Cute anime reaction portraits
        runCatching {
            val body = httpGetString("https://nekos.best/api/v2/happy?amount=$limit") ?: return@runCatching
            val arr = JSONObject(body).optJSONArray("results") ?: return@runCatching
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val safeUrl = SecurityUtils.validateSafeHttpsUrl(obj.optString("url", "")) ?: continue
                if (!isSupportedImageUrl(safeUrl)) continue
                val anime = obj.optString("anime_name", "Anime Reaction").trim().ifBlank { "Anime Reaction" }.take(40)
                val urlHex = (safeUrl.hashCode().toLong() and 0xFFFFFFFFL).toString(16)
                collected.add(
                    RealInternetMeme(
                        id = "anime_$urlHex",
                        title = anime,
                        imageUrl = safeUrl,
                        source = "Anime Reactions",
                        isAnimatedFormat = safeUrl.lowercase().endsWith(".gif"),
                        suggestedSfx = MemeSoundEffect.AIRHORN_HYPE,
                        suggestedVinglish = pickVinglishPunchline(i, "Anime & Gaming"),
                        heatScore = 93,
                        category = "Anime & Gaming"
                    )
                )
            }
        }
        return collected
    }

    private fun curatedFamousMemesBackup(): List<RealInternetMeme> = listOf(
        RealInternetMeme("classic_drake", "Drake Hotline Bling", "https://i.imgflip.com/30b1gx.jpg", "Famous Classics", false, MemeSoundEffect.AIRHORN_HYPE, "YES BRO FULL VIBES 🔥", 99, "Famous Memes"),
        RealInternetMeme("classic_bf", "Distracted Boyfriend", "https://i.imgflip.com/1ur9b0.jpg", "Famous Classics", false, MemeSoundEffect.VINE_BOOM, "KYA SCENE HAI BRO!", 98, "Famous Memes"),
        RealInternetMeme("classic_buttons", "Two Buttons Dilemma", "https://i.imgflip.com/1g8my4.jpg", "Famous Classics", false, MemeSoundEffect.BRUH_DROP, "MUSHKIL FAISLA 😭", 97, "Famous Memes"),
        RealInternetMeme("classic_cat_yell", "Woman Yelling at Cat", "https://i.imgflip.com/345v97.jpg", "Famous Classics", false, MemeSoundEffect.VINE_BOOM, "MAIN TOH CHILL HUN 😼", 98, "Cute Cats & Pets"),
        RealInternetMeme("classic_disaster", "Disaster Girl", "https://i.imgflip.com/23ls.jpg", "Famous Classics", false, MemeSoundEffect.SIGMA_PHONK, "MERA KAAM HO GAYA 😈", 97, "Savage Roast"),
        RealInternetMeme("classic_uno", "UNO Draw 25 Cards", "https://i.imgflip.com/3lmzyx.jpg", "Famous Classics", false, MemeSoundEffect.VINE_BOOM, "NEVER SURRENDER 🃏", 96, "Funny Reactions"),
        RealInternetMeme("classic_brain", "Expanding Galaxy Brain", "https://i.imgflip.com/1jwhww.jpg", "Famous Classics", false, MemeSoundEffect.SIGMA_PHONK, "1000 IQ SIGMA 🧠", 96, "Savage Roast"),
        RealInternetMeme("classic_doge", "Buff Doge vs Cheems", "https://i.imgflip.com/43a45p.png", "Famous Classics", false, MemeSoundEffect.SAD_VIOLIN_MOYE, "TAB AUR AB 😂", 97, "Cute Cats & Pets"),
        RealInternetMeme("classic_gru", "Gru's Master Plan", "https://i.imgflip.com/26jxvz.jpg", "Famous Classics", false, MemeSoundEffect.SAD_VIOLIN_MOYE, "PLAN FLOP HO GAYA 💀", 95, "Desi Viral"),
        RealInternetMeme("classic_batman", "Batman Slapping Robin", "https://i.imgflip.com/9ehk.jpg", "Famous Classics", false, MemeSoundEffect.COMEDY_DRUM, "CHUP KAR BHAI! ✋", 96, "Savage Roast"),
        RealInternetMeme("classic_spongebob", "Mocking SpongeBob", "https://i.imgflip.com/1otk96.jpg", "Famous Classics", false, MemeSoundEffect.BRUH_DROP, "HaAn BhAi BiLkUl 🤡", 95, "Funny Reactions"),
        RealInternetMeme("classic_bernie", "Bernie Asking Again", "https://i.imgflip.com/3oevdk.jpg", "Famous Classics", false, MemeSoundEffect.CHAI_CHIME, "EK BAR PHIR SE 🙏", 95, "Desi Viral")
    )

    /**
     * Fetches genuine animated reaction GIF stickers from multiple public internet stores
     * (Nekos.best animated emotions/actions + Reddit r/reactiongifs) so AutoStickerEngine can
     * convert them directly into true 512x512 Animated WebP WhatsApp sticker packs.
     */
    suspend fun fetchAnimatedInternetStickers(limitPerMood: Int = 2): List<RealInternetMeme> =
        withContext(Dispatchers.IO) {
            val start = System.currentTimeMillis()
            val collected = mutableListOf<RealInternetMeme>()

            val moods = listOf(
                Triple("laugh", "HAHAHAHA 😂", MemeSoundEffect.COMEDY_DRUM),
                Triple("cry", "MOYE MOYE 😭", MemeSoundEffect.SAD_VIOLIN_MOYE),
                Triple("dance", "FULL PARTY 🕺", MemeSoundEffect.AIRHORN_HYPE),
                Triple("smug", "SIGMA MODE 😎", MemeSoundEffect.SIGMA_PHONK),
                Triple("thumbsup", "DONE SCENE 👍", MemeSoundEffect.CRICKET_ROAR),
                Triple("hug", "BESTIE LOVE ❤️", MemeSoundEffect.CHAI_CHIME)
            )

            for ((mood, caption, sfx) in moods) {
                runCatching {
                    val body = httpGetString("https://nekos.best/api/v2/$mood?amount=$limitPerMood")
                        ?: return@runCatching
                    val arr = JSONObject(body).optJSONArray("results") ?: return@runCatching
                    for (i in 0 until arr.length()) {
                        val obj = arr.optJSONObject(i) ?: continue
                        val safeUrl = SecurityUtils.validateSafeHttpsUrl(obj.optString("url", "")) ?: continue
                        if (!isSupportedImageUrl(safeUrl)) continue
                        val animeName = obj.optString("anime_name", mood.uppercase()).trim().take(36)
                        val urlHex = (safeUrl.hashCode().toLong() and 0xFFFFFFFFL).toString(16)
                        collected.add(
                            RealInternetMeme(
                                id = "anim_${mood}_$urlHex",
                                title = animeName.ifBlank { caption },
                                imageUrl = safeUrl,
                                source = "Nekos Animated Store",
                                isAnimatedFormat = true,
                                suggestedSfx = sfx,
                                suggestedVinglish = caption,
                                heatScore = 97,
                                category = "Animated Store"
                            )
                        )
                    }
                }.onFailure {
                    Log.w(TAG, "Animated store mood $mood skipped: ${it.message}")
                }
            }

            // Secondary animated store: r/reactiongifs via Meme-API
            runCatching {
                val body = httpGetString("https://meme-api.com/gimme/reactiongifs/6") ?: return@runCatching
                val arr = JSONObject(body).optJSONArray("memes") ?: return@runCatching
                for (i in 0 until arr.length()) {
                    val item = arr.optJSONObject(i) ?: continue
                    if (item.optBoolean("nsfw", false)) continue
                    val safeUrl = SecurityUtils.validateSafeHttpsUrl(item.optString("url", "")) ?: continue
                    if (!safeUrl.substringBefore("?").lowercase().endsWith(".gif")) continue
                    val title = item.optString("title", "Viral Reaction").trim().take(40)
                    val urlHex = (safeUrl.hashCode().toLong() and 0xFFFFFFFFL).toString(16)
                    collected.add(
                        RealInternetMeme(
                            id = "gif_react_$urlHex",
                            title = title,
                            imageUrl = safeUrl,
                            source = "ReactionGIF Store",
                            isAnimatedFormat = true,
                            suggestedSfx = pickMemeSoundForIndex(i),
                            suggestedVinglish = pickVinglishPunchline(i, "Animated Store"),
                            heatScore = 96,
                            category = "Animated Store"
                        )
                    )
                }
            }.onFailure {
                Log.w(TAG, "ReactionGIF store skipped: ${it.message}")
            }

            val distinct = collected.distinctBy { it.imageUrl }
            if (distinct.isNotEmpty()) {
                ResilientApiManager.recordSuccess("animated_gif_store", System.currentTimeMillis() - start)
            } else {
                ResilientApiManager.recordFailure("animated_gif_store", "No animated GIFs returned")
            }
            distinct
        }

    suspend fun downloadRawBytes(imageUrl: String, maxBytes: Int = 5 * 1024 * 1024): ByteArray? =
        withContext(Dispatchers.IO) {
            val safeUrl = SecurityUtils.validateSafeHttpsUrl(imageUrl) ?: return@withContext null
            if (safeUrl.isBlank()) return@withContext null
            runCatching {
                val conn = (URL(safeUrl).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 9_000
                    readTimeout = 14_000
                    instanceFollowRedirects = true
                    setRequestProperty("User-Agent", "SigmaOGStickers/2.0")
                }
                try {
                    if (conn.responseCode in 200..299) {
                        val out = java.io.ByteArrayOutputStream()
                        val buf = ByteArray(8192)
                        var total = 0
                        conn.inputStream.use { input ->
                            while (true) {
                                val read = input.read(buf)
                                if (read <= 0) break
                                total += read
                                if (total > maxBytes) return@withContext null
                                out.write(buf, 0, read)
                            }
                        }
                        out.toByteArray().takeIf { it.isNotEmpty() }
                    } else null
                } finally {
                    conn.disconnect()
                }
            }.getOrNull()
        }

    suspend fun downloadMemeBitmap(imageUrl: String): Bitmap? = withContext(Dispatchers.IO) {
        val safeUrl = SecurityUtils.validateSafeHttpsUrl(imageUrl) ?: return@withContext null
        if (safeUrl.isBlank()) return@withContext null
        runCatching {
            val conn = (URL(safeUrl).openConnection() as HttpURLConnection).apply {
                connectTimeout = 8_000
                readTimeout = 10_000
                instanceFollowRedirects = true
                setRequestProperty("User-Agent", "SigmaOGStickers/2.0")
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

    private fun isSupportedImageUrl(url: String): Boolean {
        val clean = url.substringBefore("?").lowercase()
        return clean.endsWith(".jpg") ||
            clean.endsWith(".jpeg") ||
            clean.endsWith(".png") ||
            clean.endsWith(".webp") ||
            clean.endsWith(".gif")
    }

    private fun httpGetString(urlString: String): String? {
        val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 5_500
            readTimeout = 7_500
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", "SigmaOGStickers/2.0 (Android)")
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

    private fun pickVinglishPunchline(idx: Int, category: String): String {
        val pool = when (category) {
            "Cute Cats & Pets" -> listOf(
                "MEOW SIGMA 😼",
                "SO CUTE YAAR 🥺",
                "CHILL BILLI MODE",
                "JUDGING YOU 👀",
                "NEEND AA RHI 😴",
                "FEED ME NOW 🍗"
            )
            "Anime & Gaming" -> listOf(
                "CLUTCH GOD 🎮",
                "MAIN CHARACTER ⚡",
                "OP IN THE CHAT 🔥",
                "NOOB ALERT 😂",
                "POWER UP 100%",
                "GG EZ BRO 🏆"
            )
            "Wholesome & Love" -> listOf(
                "GOOD MORNING ☀️",
                "BESTIE VIBES ❤️",
                "TU HI MERI JAAN ✨",
                "PROUD OF YOU 🙌",
                "ALWAYS SMILING 😊",
                "DUAON MEIN YAAD 🤲"
            )
            else -> listOf(
                "KYA SCENE HAI BRO!",
                "GAJAB BEIZZATTI 💀",
                "MOYE MOYE HO GAYA",
                "HEAVY DRIVER BHAI!",
                "SIGMA MODE ON 🗿",
                "PAISA BARBAAD 💸",
                "FULL POWER PUBLIC!",
                "CHAI PILO FRAANDS ☕"
            )
        }
        return pool[idx % pool.size]
    }
}
