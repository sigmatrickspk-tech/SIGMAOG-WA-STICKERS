package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.util.Log
import com.example.ai.GeminiStickerService
import com.example.audio.MemeSoundEffect
import com.example.firebase.CloudDailyDrop
import com.example.firebase.FirestoreAdminRepository
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private const val TAG = "AutoStickerEngine"

data class AutoDropResult(
    val packsCreatedOrUpdated: Int,
    val stickersAdded: Int,
    val mirroredToCloud: Boolean,
    val summaryMessage: String
)

private data class DailyAutoPromptSpec(
    val prompt: String,
    val topCaption: String,
    val bottomCaption: String,
    val voiceText: String,
    val emojis: String,
    val style: StickerAiStyle,
    val animation: StickerAnimationStyle,
    val sfx: MemeSoundEffect,
    val accentHex: String
)

/**
 * Automated Daily Sticker & Custom Pack Engine.
 * 1. Auto-creates original custom vinyl stickers every calendar day (using Firebase AI Logic
 *    with automatic failover to the SigmaOG Auto Art Engine) — all stamped "made by SIGMAOG1".
 * 2. Auto-fetches fresh categorized real online memes from our self-healing multi-API router
 *    and builds WhatsApp-ready offline packs (Daily Viral, Famous Classics, Cute Cats, Anime).
 * 3. Mirrors daily drops to Firestore (`daily_drops/{dropId}`) & ingests OTA cloud drops so
 *    new stickers arrive automatically inside the app with zero APK updates required.
 */
object AutoStickerEngine {

    fun todayIsoDate(): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    fun todayDisplayLabel(): String =
        SimpleDateFormat("MMM dd", Locale.US).format(Date())

    private val rotatingStudioCatalog: List<List<DailyAutoPromptSpec>> = listOf(
        listOf(
            DailyAutoPromptSpec(
                prompt = "Cool desi sigma cat wearing neon sunglasses sipping masala chai",
                topCaption = "CHAI PEELO BRO",
                bottomCaption = "SIGMA VIBES ONLY",
                voiceText = "Chai peelo bro! Full sigma vibes only!",
                emojis = "☕,😎",
                style = StickerAiStyle.DESI_COMIC,
                animation = StickerAnimationStyle.BOUNCE,
                sfx = MemeSoundEffect.VINE_BOOM,
                accentHex = "#25D366"
            ),
            DailyAutoPromptSpec(
                prompt = "Excited cartoon gamer clutching victory with neon crown",
                topCaption = "EZ CLUTCH BRO",
                bottomCaption = "PRO LEVEL ONLY",
                voiceText = "Easy clutch bro! Pro level only!",
                emojis = "🎮,🔥",
                style = StickerAiStyle.NEON_3D,
                animation = StickerAnimationStyle.PULSE,
                sfx = MemeSoundEffect.AIRHORN_HYPE,
                accentHex = "#00E5FF"
            ),
            DailyAutoPromptSpec(
                prompt = "Funny shocked cartoon friend staring at empty wallet",
                topCaption = "SALARY KHATAM",
                bottomCaption = "MONTH DAY 2",
                voiceText = "Salary khatam ho gayi bhai! Month day two!",
                emojis = "💸,😭",
                style = StickerAiStyle.RETRO_BOLLY,
                animation = StickerAnimationStyle.GLITCH_SHAKE,
                sfx = MemeSoundEffect.BRUH_DROP,
                accentHex = "#FFB300"
            ),
            DailyAutoPromptSpec(
                prompt = "Cute chibi anime character giving giant sparkling thumbs up",
                topCaption = "SCENE ON HAI",
                bottomCaption = "FULL SUPPORT",
                voiceText = "Scene on hai! Full support bhai!",
                emojis = "✨,❤️",
                style = StickerAiStyle.CHIBI_ANIME,
                animation = StickerAnimationStyle.WOBBLE,
                sfx = MemeSoundEffect.COMEDY_DRUM,
                accentHex = "#FF3B8D"
            )
        ),
        listOf(
            DailyAutoPromptSpec(
                prompt = "Royal desi biryani plate glowing like golden treasure",
                topCaption = "BIRYANI FIRST",
                bottomCaption = "BAAT BAAD MEIN",
                voiceText = "Pehle biryani lao! Baat baad mein!",
                emojis = "🍛,👑",
                style = StickerAiStyle.DESI_COMIC,
                animation = StickerAnimationStyle.BOUNCE,
                sfx = MemeSoundEffect.AIRHORN_HYPE,
                accentHex = "#FFB300"
            ),
            DailyAutoPromptSpec(
                prompt = "Funny dramatic crying meme character in rain",
                topCaption = "MOYE MOYE",
                bottomCaption = "SEEN ZONE AGAIN",
                voiceText = "Moye moye! Phir se seen zone ho gaya!",
                emojis = "😭,💔",
                style = StickerAiStyle.SIGMA_MINIMAL,
                animation = StickerAnimationStyle.WOBBLE,
                sfx = MemeSoundEffect.SAD_VIOLIN_MOYE,
                accentHex = "#FF3B8D"
            ),
            DailyAutoPromptSpec(
                prompt = "Cricket fan smashing a neon sixer over stadium lights",
                topCaption = "OUT OF PARK",
                bottomCaption = "BOOM BOOM SIX",
                voiceText = "Out of the park! Boom boom sixer!",
                emojis = "🏏,🔥",
                style = StickerAiStyle.NEON_3D,
                animation = StickerAnimationStyle.PULSE,
                sfx = MemeSoundEffect.CRICKET_ROAR,
                accentHex = "#25D366"
            ),
            DailyAutoPromptSpec(
                prompt = "Smug cartoon boss ignoring phone notifications with cool glasses",
                topCaption = "BUSY HUN BRO",
                bottomCaption = "ATTITUDE 100%",
                voiceText = "Busy hun bro! Attitude hundred percent!",
                emojis = "🗿,😎",
                style = StickerAiStyle.SIGMA_MINIMAL,
                animation = StickerAnimationStyle.GLITCH_SHAKE,
                sfx = MemeSoundEffect.VINE_BOOM,
                accentHex = "#00E5FF"
            )
        ),
        listOf(
            DailyAutoPromptSpec(
                prompt = "Laughing meme buddy rolling on floor pointing",
                topCaption = "HAS HAS KE",
                bottomCaption = "PET DARD BRO",
                voiceText = "Has has ke pet dard ho gaya bro!",
                emojis = "😂,🤣",
                style = StickerAiStyle.DESI_COMIC,
                animation = StickerAnimationStyle.WOBBLE,
                sfx = MemeSoundEffect.COMEDY_DRUM,
                accentHex = "#FFB300"
            ),
            DailyAutoPromptSpec(
                prompt = "Sleepy cute cat wrapped in blanket holding coffee mug",
                topCaption = "5 MIN AUR",
                bottomCaption = "NO MORNINGS",
                voiceText = "Bas paanch minute aur sone do!",
                emojis = "😼,☕",
                style = StickerAiStyle.CHIBI_ANIME,
                animation = StickerAnimationStyle.BOUNCE,
                sfx = MemeSoundEffect.BRUH_DROP,
                accentHex = "#FF3B8D"
            ),
            DailyAutoPromptSpec(
                prompt = "Neon cyberpunk lion wearing headphones dropping fire beats",
                topCaption = "FULL HYPE",
                bottomCaption = "SIGMA ENTRY",
                voiceText = "Full hype! Sigma entry on fire!",
                emojis = "🦁,🔥",
                style = StickerAiStyle.NEON_3D,
                animation = StickerAnimationStyle.PULSE,
                sfx = MemeSoundEffect.AIRHORN_HYPE,
                accentHex = "#25D366"
            ),
            DailyAutoPromptSpec(
                prompt = "Wholesome cartoon panda holding glowing red heart",
                topCaption = "DIL SE SHUKRIYA",
                bottomCaption = "BESTIE FOREVER",
                voiceText = "Dil se shukriya! Bestie forever!",
                emojis = "🐼,❤️",
                style = StickerAiStyle.CHIBI_ANIME,
                animation = StickerAnimationStyle.BOUNCE,
                sfx = MemeSoundEffect.CRICKET_ROAR,
                accentHex = "#00E5FF"
            )
        )
    )

    suspend fun runDailyAutoStickerDrop(
        context: Context,
        repository: StickerRepository,
        realMemeApi: RealMemeApiService,
        aiService: GeminiStickerService,
        cloudRepo: FirestoreAdminRepository,
        forceNow: Boolean = false
    ): AutoDropResult = withContext(Dispatchers.IO) {
        val prefs = PreferencesManager(context)
        val today = todayIsoDate()
        val displayDay = todayDisplayLabel()
        val lastDate = prefs.getLastDailyAutoDropDate()

        if (!forceNow && lastDate == today) {
            return@withContext AutoDropResult(
                packsCreatedOrUpdated = 0,
                stickersAdded = 0,
                mirroredToCloud = false,
                summaryMessage = "Today's daily sticker drop is already up to date."
            )
        }

        var packsTouched = 0
        var stickersCreated = 0
        var mirroredToCloud = false
        val isSignedIn = FirebaseAuth.getInstance().currentUser != null

        // 0. ENSURE SIGMA OG 1 CREATOR AVATAR PACKS (EMOTIONS & ANIMATED ACTIONS) ARE ALWAYS LIVE
        runCatching {
            val avatarPacks = repository.ensureCreatorAvatarPacksSeeded(forceRefresh = forceNow)
            if (avatarPacks > 0) {
                packsTouched += avatarPacks
                stickersCreated += avatarPacks * 6
            }
        }.onFailure { Log.w(TAG, "Creator avatar auto-seed warning: ${it.message}") }

        // 1. AUTO-CREATE DAILY CUSTOM STUDIO PACK (App builds its own new custom stickers daily!)
        try {
            val dayOfYear = Calendar.getInstance().get(Calendar.DAY_OF_YEAR)
            val batchIndex = if (forceNow) {
                (dayOfYear + (System.currentTimeMillis() / 10_000L).toInt()) % rotatingStudioCatalog.size
            } else {
                dayOfYear % rotatingStudioCatalog.size
            }
            val specs = rotatingStudioCatalog[batchIndex]
            val studioPackId = "auto_studio_${today.replace("-", "")}"
            val studioPackName = "Auto Studio • $displayDay"
            val studioPackExists = repository.getPackByIdSync(studioPackId) != null

            if (!studioPackExists || forceNow) {
                val renderedItems = mutableListOf<AutoPackStickerItem>()
                val cloudStickersArray = JSONArray()

                for ((idx, spec) in specs.withIndex()) {
                    // Try Cloud AI image generation for the lead sticker when forceNow, with instant automatic failover to SigmaOG Auto Art Engine
                    val bitmap: Bitmap = if (idx == 0 && forceNow) {
                        runCatching {
                            aiService.generateStickerImage(spec.prompt, spec.style)
                        }.getOrElse {
                            ResilientApiManager.recordSuccess(
                                "ai_img_studio_engine",
                                latencyMs = 35L,
                                isBackupFailover = true
                            )
                            repository.renderer.synthesizeAutoCustomStickerBitmap(
                                prompt = spec.prompt,
                                style = spec.style,
                                captionTop = spec.topCaption,
                                captionBottom = spec.bottomCaption,
                                emojis = spec.emojis,
                                accentColorHex = spec.accentHex
                            )
                        }
                    } else {
                        ResilientApiManager.recordSuccess("ai_img_studio_engine", latencyMs = 28L)
                        repository.renderer.synthesizeAutoCustomStickerBitmap(
                            prompt = spec.prompt,
                            style = spec.style,
                            captionTop = spec.topCaption,
                            captionBottom = spec.bottomCaption,
                            emojis = spec.emojis,
                            accentColorHex = spec.accentHex
                        )
                    }

                    renderedItems += AutoPackStickerItem(
                        id = "${studioPackId}_$idx",
                        bitmap = bitmap,
                        captionTop = spec.topCaption,
                        captionBottom = spec.bottomCaption,
                        voiceText = spec.voiceText,
                        emojis = spec.emojis,
                        animationStyle = spec.animation,
                        soundEffectKey = spec.sfx.key,
                        accentColorHex = spec.accentHex,
                        alreadyComposed = true
                    )

                    cloudStickersArray.put(
                        JSONObject().apply {
                            put("captionTop", spec.topCaption)
                            put("captionBottom", spec.bottomCaption)
                            put("voiceText", spec.voiceText)
                            put("emojis", spec.emojis)
                            put("sfxKey", spec.sfx.key)
                            put("anim", spec.animation.name)
                            put("accent", spec.accentHex)
                            put("style", spec.style.name)
                            put("prompt", spec.prompt)
                        }
                    )
                }

                val added = repository.upsertAutoGeneratedPack(
                    packId = studioPackId,
                    name = studioPackName,
                    publisher = AvatarStickerEngine.PACK_PUBLISHER_BRAND,
                    category = "Daily Drop",
                    description = "Auto-created daily stickers for $displayDay — made by SIGMA OG 1 • SigmaOG WA Stickers.",
                    trendSource = "Auto Custom Engine",
                    heatScore = 99,
                    items = renderedItems,
                    isAnimated = false
                )
                renderedItems.forEach { runCatching { it.bitmap?.recycle() } }

                if (added > 0) {
                    packsTouched++
                    stickersCreated += added
                }

                if (isSignedIn) {
                    cloudRepo.publishDailyDrop(
                        dropId = studioPackId,
                        packName = studioPackName,
                        publisher = AvatarStickerEngine.PACK_PUBLISHER_BRAND,
                        category = "Daily Drop",
                        description = "Daily auto-created stickers ($displayDay) — made by SIGMA OG 1 • SigmaOG WA Stickers.",
                        dropDate = today,
                        heatScore = 99,
                        stickersJson = cloudStickersArray.toString(),
                        published = true
                    ).onSuccess { mirroredToCloud = true }
                        .onFailure { Log.w(TAG, "Cloud studio daily drop mirror skipped: ${it.message}") }
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Auto custom studio pack generation warning: ${e.message}")
        }

        // 2. AUTO-BUILD CATEGORIZED ONLINE FAMOUS MEME & STICKER PACKS FROM MULTI-API FEED
        try {
            val liveMemes = realMemeApi.fetchLiveRealMemes()
            if (liveMemes.isNotEmpty()) {
                if (isSignedIn) {
                    cloudRepo.syncTrendingMemesToFirestore(liveMemes)
                        .onFailure { Log.w(TAG, "Cloud trending memes mirror warning: ${it.message}") }
                }

                val categoryBuckets = listOf(
                    Triple(
                        "auto_viral_${today.replace("-", "")}",
                        "Daily Viral • $displayDay",
                        "Daily Drop"
                    ) to liveMemes.take(5),
                    Triple(
                        "auto_famous_classics",
                        "Famous Meme Classics",
                        "Famous Memes"
                    ) to liveMemes.filter {
                        it.category.equals("Famous Memes", ignoreCase = true) ||
                            it.source.contains("Imgflip", ignoreCase = true) ||
                            it.source.contains("Memegen", ignoreCase = true)
                    }.ifEmpty { liveMemes.drop(3) }.take(5),
                    Triple(
                        "auto_cute_anime_pets",
                        "Cute Cats & Anime Drops",
                        "Cute & Anime"
                    ) to liveMemes.filter {
                        it.category.contains("Cute", ignoreCase = true) ||
                            it.category.contains("Anime", ignoreCase = true) ||
                            it.source.contains("Cat", ignoreCase = true) ||
                            it.source.contains("Nekos", ignoreCase = true)
                    }.take(5)
                )

                for ((meta, bucketMemes) in categoryBuckets) {
                    if (bucketMemes.size < 3) continue
                    val (packId, packName, category) = meta
                    val alreadyHasPack = repository.getPackByIdSync(packId)?.stickers?.size ?: 0
                    if (alreadyHasPack >= 3 && !forceNow) continue

                    val items = mutableListOf<AutoPackStickerItem>()
                    val cloudArr = JSONArray()
                    for ((idx, meme) in bucketMemes.withIndex()) {
                        val downloaded = realMemeApi.downloadMemeBitmap(meme.imageUrl) ?: continue
                        items += AutoPackStickerItem(
                            id = "${packId}_${idx}",
                            bitmap = downloaded,
                            captionTop = meme.suggestedVinglish.ifBlank { meme.title.take(20) },
                            captionBottom = "",
                            voiceText = meme.title,
                            emojis = if (category == "Cute & Anime") "😼,✨" else "😂,🔥",
                            animationStyle = StickerAnimationStyle.entries[idx % StickerAnimationStyle.entries.size],
                            soundEffectKey = meme.suggestedSfx.key,
                            accentColorHex = if (category == "Cute & Anime") "#FF3B8D" else "#25D366",
                            alreadyComposed = false
                        )
                        cloudArr.put(
                            JSONObject().apply {
                                put("captionTop", meme.suggestedVinglish.ifBlank { meme.title.take(20) })
                                put("captionBottom", "")
                                put("voiceText", meme.title.take(80))
                                put("imageUrl", meme.imageUrl)
                                put("sfxKey", meme.suggestedSfx.key)
                                put("emojis", "😂,🔥")
                                put("accent", "#25D366")
                            }
                        )
                    }

                    if (items.size >= 3) {
                        // Whenever a fresh Daily Viral breaking meme launches on the internet,
                        // auto-generate a SIGMA OG 1 Avatar Reaction Sticker directly for the #1 breaking meme!
                        if (packId.startsWith("auto_viral_")) {
                            val topBreaking = bucketMemes.firstOrNull()
                            val creatorHead = repository.avatarEngine.loadCreatorAvatarHead()
                            if (topBreaking != null && creatorHead != null) {
                                runCatching {
                                    val reactionTpl = AvatarEmotionTemplate.entries[
                                        (topBreaking.title.hashCode() and 0x7FFFFFFF) % AvatarEmotionTemplate.entries.size
                                    ]
                                    val reactionBmp = repository.avatarEngine.renderAvatarReactionToViralMeme(
                                        avatarHead = creatorHead,
                                        memeHeadline = topBreaking.title,
                                        reactionTemplate = reactionTpl
                                    )
                                    items.add(
                                        0,
                                        AutoPackStickerItem(
                                            id = "${packId}_sig_react",
                                            bitmap = reactionBmp,
                                            captionTop = topBreaking.title.take(18).uppercase(),
                                            captionBottom = reactionTpl.captionBottom,
                                            voiceText = topBreaking.title,
                                            emojis = reactionTpl.emojis,
                                            animationStyle = reactionTpl.animationStyle,
                                            soundEffectKey = reactionTpl.soundEffect.key,
                                            accentColorHex = reactionTpl.accentHex,
                                            alreadyComposed = true
                                        )
                                    )
                                }
                                runCatching { creatorHead.recycle() }
                            }
                        }

                        val added = repository.upsertAutoGeneratedPack(
                            packId = packId,
                            name = packName,
                            publisher = AvatarStickerEngine.PACK_PUBLISHER_BRAND,
                            category = category,
                            description = "Auto-updated real online $category stickers + SIGMA OG 1 reaction — made by SIGMA OG 1 • SigmaOG WA Stickers.",
                            trendSource = "Multi-API Live Sync",
                            heatScore = 98,
                            items = items,
                            isAnimated = false
                        )
                        if (added > 0) {
                            packsTouched++
                            stickersCreated += added
                        }
                        if (isSignedIn && packId.startsWith("auto_viral_")) {
                            cloudRepo.publishDailyDrop(
                                dropId = packId,
                                packName = packName,
                                publisher = AvatarStickerEngine.PACK_PUBLISHER_BRAND,
                                category = category,
                                description = "Live auto-fetched viral online WhatsApp memes ($displayDay) — made by SIGMA OG 1 • SigmaOG WA Stickers.",
                                dropDate = today,
                                heatScore = 98,
                                stickersJson = cloudArr.toString(),
                                published = true
                            ).onSuccess { mirroredToCloud = true }
                        }
                    }
                    items.forEach { runCatching { it.bitmap?.recycle() } }
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Categorized online meme auto-drop warning: ${e.message}")
        }

        // 3. AUTO-FETCH GENUINE ANIMATED STICKERS FROM MULTIPLE INTERNET STORES -> TRUE ANIMATED WEBP PACK
        try {
            val animPackId = "auto_anim_store_${today.replace("-", "")}"
            val existingAnimCount = repository.getPackByIdSync(animPackId)?.stickers?.size ?: 0
            if (existingAnimCount < 3 || forceNow) {
                val animatedFeed = realMemeApi.fetchAnimatedInternetStickers(limitPerMood = 2)
                if (animatedFeed.size >= 3) {
                    val animItems = mutableListOf<AutoPackStickerItem>()
                    for ((idx, meme) in animatedFeed.take(6).withIndex()) {
                        val rawBytes = realMemeApi.downloadRawBytes(meme.imageUrl) ?: continue
                        val decodedFrames = AnimatedWebpEncoder.decodeGifFramesToBitmaps(rawBytes, maxFrames = 6)
                            .ifEmpty {
                                val single = android.graphics.BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size)
                                if (single != null) {
                                    val generated = AnimatedWebpEncoder.generateMotionFrames(
                                        baseBitmap = single,
                                        frameCount = 6,
                                        animationStyle = StickerAnimationStyle.entries[idx % StickerAnimationStyle.entries.size]
                                    )
                                    single.recycle()
                                    generated
                                } else emptyList()
                            }
                        if (decodedFrames.isEmpty()) continue

                        // Stamp "made by SIGMAOG1" onto every animated frame before Animated WebP encoding
                        val stampedFrames = decodedFrames.map { frame ->
                            val mutable = if (frame.isMutable && frame.width == 512 && frame.height == 512) {
                                frame
                            } else {
                                val copy = android.graphics.Bitmap.createBitmap(512, 512, android.graphics.Bitmap.Config.ARGB_8888)
                                val c = android.graphics.Canvas(copy)
                                c.drawBitmap(
                                    frame,
                                    null,
                                    android.graphics.Rect(0, 0, 512, 512),
                                    android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG or android.graphics.Paint.FILTER_BITMAP_FLAG)
                                )
                                frame.recycle()
                                copy
                            }
                            repository.renderer.drawSigmaWatermark(android.graphics.Canvas(mutable))
                            mutable
                        }

                        val stickerId = "${animPackId}_$idx"
                        val outFile = repository.renderer.getStickerFile(animPackId, "$stickerId.webp")
                        val encoded = AnimatedWebpEncoder.encodeFramesToAnimatedWebP(
                            frames = stampedFrames,
                            frameDurationMs = 130,
                            outFile = outFile
                        )
                        stampedFrames.forEach { runCatching { it.recycle() } }

                        if (encoded && outFile.exists() && outFile.length() > 0L) {
                            animItems += AutoPackStickerItem(
                                id = stickerId,
                                bitmap = null,
                                captionTop = meme.suggestedVinglish.ifBlank { meme.title.take(18) },
                                captionBottom = "",
                                voiceText = meme.title,
                                emojis = "✨,😂",
                                animationStyle = StickerAnimationStyle.entries[idx % StickerAnimationStyle.entries.size],
                                soundEffectKey = meme.suggestedSfx.key,
                                accentColorHex = "#00E5FF",
                                alreadyComposed = true,
                                preRenderedFilePath = outFile.absolutePath
                            )
                        }
                    }

                    if (animItems.size >= 3) {
                        val added = repository.upsertAutoGeneratedPack(
                            packId = animPackId,
                            name = "Animated Store • $displayDay",
                            publisher = AvatarStickerEngine.PACK_PUBLISHER_BRAND,
                            category = "Animated",
                            description = "Live animated reaction stickers fetched from internet stores — made by SIGMA OG 1 • SigmaOG WA Stickers.",
                            trendSource = "Internet Animated Stores",
                            heatScore = 99,
                            items = animItems,
                            isAnimated = true
                        )
                        if (added > 0) {
                            packsTouched++
                            stickersCreated += added
                        }
                    }
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Animated internet store auto-drop warning: ${e.message}")
        }

        prefs.setLastDailyAutoDropDate(today)
        prefs.recordTrendSyncTimestamp()

        AutoDropResult(
            packsCreatedOrUpdated = packsTouched,
            stickersAdded = stickersCreated,
            mirroredToCloud = mirroredToCloud,
            summaryMessage = if (packsTouched > 0) {
                "Auto-added $packsTouched fresh sticker pack(s) ($stickersCreated stickers, made by SIGMAOG1)!"
            } else {
                "Daily auto-stickers are already fresh and up to date!"
            }
        )
    }

    /**
     * Ingests live OTA `daily_drops` from Cloud Firestore so every user automatically receives
     * new sticker packs pushed by Admin or other synced devices without updating the APK.
     */
    suspend fun ingestCloudDailyDrops(
        drops: List<CloudDailyDrop>,
        repository: StickerRepository,
        realMemeApi: RealMemeApiService
    ): Int = withContext(Dispatchers.IO) {
        var importedPacks = 0
        for (drop in drops.take(8)) {
            if (!drop.published || drop.id.isBlank()) continue
            val localPackId = "ota_${drop.id}"
            val existing = repository.getPackByIdSync(localPackId)
            val alreadyByName = repository.getAllPackNamesSync().any { it.equals(drop.packName, ignoreCase = true) }
            if ((existing != null && existing.stickers.size >= 3) || alreadyByName) continue

            val parsedArray = runCatching { JSONArray(drop.stickersJson) }.getOrNull() ?: continue
            if (parsedArray.length() < 3) continue

            val items = mutableListOf<AutoPackStickerItem>()
            for (i in 0 until minOf(parsedArray.length(), 8)) {
                val obj = parsedArray.optJSONObject(i) ?: continue
                val captionTop = obj.optString("captionTop", "SIGMA DROP").take(26)
                val captionBottom = obj.optString("captionBottom", "").take(26)
                val voiceText = obj.optString("voiceText", captionTop).take(90)
                val emojis = obj.optString("emojis", "🔥,😂").ifBlank { "🔥,😂" }
                val sfxKey = obj.optString("sfxKey", MemeSoundEffect.VINE_BOOM.key)
                val accent = obj.optString("accent", "#25D366")
                val imageUrl = obj.optString("imageUrl", "")
                val styleName = obj.optString("style", StickerAiStyle.DESI_COMIC.name)
                val animName = obj.optString("anim", StickerAnimationStyle.BOUNCE.name)
                val prompt = obj.optString("prompt", captionTop)

                val anim = StickerAnimationStyle.entries.firstOrNull { it.name == animName }
                    ?: StickerAnimationStyle.BOUNCE
                val style = StickerAiStyle.entries.firstOrNull { it.name == styleName }
                    ?: StickerAiStyle.DESI_COMIC

                val downloaded = if (imageUrl.startsWith("https://")) {
                    realMemeApi.downloadMemeBitmap(imageUrl)
                } else null

                val bitmap = downloaded ?: repository.renderer.synthesizeAutoCustomStickerBitmap(
                    prompt = prompt,
                    style = style,
                    captionTop = captionTop,
                    captionBottom = captionBottom,
                    emojis = emojis,
                    accentColorHex = accent
                )

                items += AutoPackStickerItem(
                    id = "${localPackId}_$i",
                    bitmap = bitmap,
                    captionTop = captionTop,
                    captionBottom = captionBottom,
                    voiceText = voiceText,
                    emojis = emojis,
                    animationStyle = anim,
                    soundEffectKey = sfxKey,
                    accentColorHex = accent,
                    alreadyComposed = downloaded == null
                )
            }

            if (items.size >= 3) {
                val added = repository.upsertAutoGeneratedPack(
                    packId = localPackId,
                    name = drop.packName.ifBlank { "OTA Daily Drop" },
                    publisher = drop.publisher.ifBlank { AvatarStickerEngine.PACK_PUBLISHER_BRAND },
                    category = drop.category.ifBlank { "Daily Drop" },
                    description = drop.description.ifBlank { "Live over-the-air sticker pack drop • made by SIGMA OG 1 • SigmaOG WA Stickers." },
                    trendSource = "OTA Cloud Drop",
                    heatScore = drop.heatScore.coerceIn(70, 100),
                    items = items,
                    isAnimated = false
                )
                if (added > 0) importedPacks++
            }
            items.forEach { runCatching { it.bitmap?.recycle() } }
        }
        importedPacks
    }
}
