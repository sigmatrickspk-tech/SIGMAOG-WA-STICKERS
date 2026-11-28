package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import com.example.ai.DiscoveredTrendPack
import com.example.audio.MemeSoundEffect
import com.example.audio.MemeSoundboardEngine
import com.example.firebase.CloudSupportTicket
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import java.util.zip.ZipInputStream

class StickerRepository(private val context: Context) {

    private val appContext = context.applicationContext
    private val database = AppDatabase.getInstance(context)
    private val dao = database.stickerDao()
    private val bannerDao = database.adBannerDao()
    private val supportDao = database.supportTicketDao()
    val renderer = StickerAssetRenderer(context)
    val avatarEngine = AvatarStickerEngine(context)
    private val soundboard = MemeSoundboardEngine(context)

    val allPacks: Flow<List<PackWithStickers>> = dao.observeAllPacks()
    val allBanners: Flow<List<AdBannerEntity>> = bannerDao.observeAllBanners()
    val activeBanners: Flow<List<AdBannerEntity>> = bannerDao.observeActiveBanners()
    val supportTickets: Flow<List<SupportTicketEntity>> = supportDao.observeAllTickets()

    fun observePack(packId: String): Flow<PackWithStickers?> = dao.observePackById(packId)

    suspend fun ensureSeeded(forceWatermarkRefresh: Boolean = false) = withContext(Dispatchers.IO) {
        // Generate real offline WAV meme sound effects once
        soundboard.ensureAllSoundEffects()

        val seedData = SeedPacksCatalog.buildSeedPacks()
        if (dao.getPackCount() == 0) {
            for ((pack, stickers) in seedData) {
                dao.insertPack(pack)
                val renderedStickers = stickers.map { sticker ->
                    val file = renderer.renderMemeStickerToWebP(
                        sticker = sticker,
                        isVoiced = pack.isVoiced,
                        isAnimated = pack.isAnimated
                    )
                    sticker.copy(imagePath = file.absolutePath)
                }
                dao.insertStickers(renderedStickers)
                val trayFile = renderer.generateTrayIcon(
                    packId = pack.id,
                    sourceFile = renderedStickers.firstOrNull()?.imagePath?.let { File(it) },
                    fallbackDrawableName = pack.coverDrawableName
                )
                val preOffline = pack.id == "pack_real_desi_memes" || pack.id == "pack_kya_bolti_public"
                dao.markPackDownloaded(pack.id, preOffline, trayFile.absolutePath)
            }
        } else {
            // Ensure every core website/app seed pack exists even on upgraded installs
            val existingIds = dao.getAllPacksSync().map { it.pack.id }.toSet()
            for ((pack, stickers) in seedData) {
                if (pack.id !in existingIds) {
                    dao.insertPack(pack)
                    val renderedStickers = stickers.map { sticker ->
                        val file = renderer.renderMemeStickerToWebP(
                            sticker = sticker,
                            isVoiced = pack.isVoiced,
                            isAnimated = pack.isAnimated
                        )
                        sticker.copy(imagePath = file.absolutePath)
                    }
                    dao.insertStickers(renderedStickers)
                    val trayFile = renderer.generateTrayIcon(
                        packId = pack.id,
                        sourceFile = renderedStickers.firstOrNull()?.imagePath?.let { File(it) },
                        fallbackDrawableName = pack.coverDrawableName
                    )
                    dao.markPackDownloaded(pack.id, true, trayFile.absolutePath)
                }
            }
            // Self-heal missing files AND stamp "made by SIGMAOG1" onto all existing stickers once when requested
            val existingPacks = dao.getAllPacksSync()
            for (packWithStickers in existingPacks) {
                val pack = packWithStickers.pack
                var firstValidFile: File? = null
                var packUpdated = false
                for (sticker in packWithStickers.orderedStickers) {
                    val currentFile = sticker.imagePath.takeIf { it.isNotBlank() }?.let(::File)
                    val isValid = currentFile != null && currentFile.exists() && currentFile.length() > 0L
                    if (!isValid) {
                        val repaired = renderer.renderMemeStickerToWebP(
                            sticker = sticker,
                            isVoiced = pack.isVoiced,
                            isAnimated = pack.isAnimated
                        )
                        dao.updateStickerImagePath(sticker.id, repaired.absolutePath)
                        if (firstValidFile == null) firstValidFile = repaired
                        packUpdated = true
                    } else if (forceWatermarkRefresh) {
                        if (pack.id == "pack_animated_emojis_greetings") {
                            val refreshed = renderer.renderAnimatedMemeStickerToWebP(
                                sticker = sticker,
                                isVoiced = pack.isVoiced
                            )
                            dao.updateStickerImagePath(sticker.id, refreshed.absolutePath)
                            if (firstValidFile == null) firstValidFile = refreshed
                        } else if (sticker.bgDrawableName.isNotBlank() || pack.id.startsWith("pack_daily_") || pack.id.startsWith("pack_all_emotions_")) {
                            val refreshed = renderer.renderMemeStickerToWebP(
                                sticker = sticker,
                                isVoiced = pack.isVoiced,
                                isAnimated = pack.isAnimated
                            )
                            dao.updateStickerImagePath(sticker.id, refreshed.absolutePath)
                            if (firstValidFile == null) firstValidFile = refreshed
                        } else {
                            renderer.stampWatermarkOnExistingStickerFile(currentFile)
                            if (firstValidFile == null) firstValidFile = currentFile
                        }
                        packUpdated = true
                    } else if (firstValidFile == null) {
                        firstValidFile = currentFile
                    }
                }
                val trayFile = pack.trayIconPath.takeIf { it.isNotBlank() }?.let(::File)
                if (packUpdated || trayFile == null || !trayFile.exists() || trayFile.length() == 0L) {
                    val repairedTray = renderer.generateTrayIcon(
                        packId = pack.id,
                        sourceFile = firstValidFile,
                        fallbackDrawableName = pack.coverDrawableName
                    )
                    dao.markPackDownloaded(pack.id, pack.isDownloadedOffline, repairedTray.absolutePath)
                    if (packUpdated) {
                        val nextVer = ((pack.imageDataVersion.toIntOrNull() ?: 1) + 1).toString()
                        dao.updatePackVersion(pack.id, nextVer)
                    }
                }
            }
        }

        // Ensure Daily Greetings & Chat, All Emotions Emoji Pack, and True Animated Emojis & Greetings exist
        ensureEssentialGreetingAndEmojiPacksSeeded(forceRefresh = forceWatermarkRefresh)

        // Ensure SIGMA OG 1 Creator Avatar Packs (Emotions & Actions + True Animated WebP Actions) exist
        ensureCreatorAvatarPacksSeeded(forceRefresh = forceWatermarkRefresh)

        // Remove legacy promo and deprecated website banners if present from earlier installs
        bannerDao.deleteBannerById("banner_promo_1")
        bannerDao.deleteBannerById("banner_official_website")
        bannerDao.clearBannerLinksMatching("%sigmaxgemini%")

        if (bannerDao.getBannerCount() == 0) {
            val now = System.currentTimeMillis()
            bannerDao.insertBanners(
                listOf(
                    AdBannerEntity(
                        id = "banner_adsense_2",
                        title = "Sponsor Spotlight • AdSense Ready",
                        subtitle = "Configure your Publisher & Ad Slot ID or direct HTTPS campaign link from Admin -> Banners.",
                        ctaText = "Open",
                        clickUrl = "",
                        networkType = BannerNetworkType.ADSENSE.name,
                        adUnitOrZoneId = "ca-pub-slot-ready",
                        accentColorHex = "#FFB300",
                        isActive = true,
                        sortOrder = 0,
                        createdAt = now
                    ),
                    AdBannerEntity(
                        id = "banner_monetag_3",
                        title = "Monetag Direct Campaign Banner",
                        subtitle = "Auto-sliding monetized slot — add your verified HTTPS direct link & Zone ID anytime.",
                        ctaText = "Visit Now",
                        clickUrl = "",
                        networkType = BannerNetworkType.MONETAG.name,
                        adUnitOrZoneId = "zone-monetag-ready",
                        accentColorHex = "#FF3B8D",
                        isActive = true,
                        sortOrder = 1,
                        createdAt = now - 100
                    )
                )
            )
        }
    }

    suspend fun downloadPackOffline(
        packId: String,
        onProgress: (Float) -> Unit = {}
    ): PackWithStickers? = withContext(Dispatchers.IO) {
        val packWithStickers = dao.getPackByIdSync(packId) ?: return@withContext null
        val ordered = packWithStickers.orderedStickers
        val total = ordered.size.coerceAtLeast(1)

        var firstFile: File? = null
        ordered.forEachIndexed { index, sticker ->
            val targetFile = renderer.getStickerFile(packId, sticker.fileName)
            if (!targetFile.exists() || targetFile.length() == 0L) {
                if (packId == "pack_animated_emojis_greetings") {
                    renderer.renderAnimatedMemeStickerToWebP(
                        sticker = sticker,
                        isVoiced = packWithStickers.pack.isVoiced
                    )
                } else {
                    renderer.renderMemeStickerToWebP(
                        sticker = sticker,
                        isVoiced = packWithStickers.pack.isVoiced,
                        isAnimated = packWithStickers.pack.isAnimated
                    )
                }
            }
            if (index == 0) firstFile = targetFile
            if (sticker.imagePath != targetFile.absolutePath) {
                dao.updateStickerImagePath(sticker.id, targetFile.absolutePath)
            }
            onProgress((index + 1).toFloat() / total.toFloat())
        }

        val trayFile = renderer.generateTrayIcon(
            packId = packId,
            sourceFile = firstFile,
            fallbackDrawableName = packWithStickers.pack.coverDrawableName
        )
        dao.markPackDownloaded(packId, true, trayFile.absolutePath)
        dao.getPackByIdSync(packId)
    }

    suspend fun ensureStickerFileReady(sticker: StickerEntity): File = withContext(Dispatchers.IO) {
        val current = sticker.imagePath.takeIf { it.isNotBlank() }?.let(::File)
        if (current != null && current.exists() && current.length() > 0L) {
            return@withContext current
        }
        val pack = dao.getPackByIdSync(sticker.packId)?.pack
        val rendered = renderer.renderMemeStickerToWebP(
            sticker = sticker,
            isVoiced = pack?.isVoiced ?: true,
            isAnimated = pack?.isAnimated ?: true
        )
        dao.updateStickerImagePath(sticker.id, rendered.absolutePath)
        rendered
    }

    suspend fun renderEditedStickerForShare(
        sticker: StickerEntity,
        stickerScale: Float,
        overlayText: String,
        textColorHex: String,
        textSizePx: Float,
        textPosition: EditorTextPosition,
        templateStyle: MemeTemplateStyle = MemeTemplateStyle.NONE,
        secondaryText: String = ""
    ): File = withContext(Dispatchers.IO) {
        val sharedDir = File(context.cacheDir, "shared").apply { mkdirs() }
        val outFile = File(sharedDir, "edited_${sticker.id}_${System.currentTimeMillis()}.webp")
        renderer.renderEditedStickerToWebP(
            sticker = sticker,
            outFile = outFile,
            stickerScale = stickerScale,
            overlayText = overlayText,
            textColorHex = textColorHex,
            textSizePx = textSizePx,
            textPosition = textPosition,
            templateStyle = templateStyle,
            secondaryText = secondaryText
        )
    }

    suspend fun saveEditedStickerToPack(
        sourceSticker: StickerEntity,
        stickerScale: Float,
        overlayText: String,
        textColorHex: String,
        textSizePx: Float,
        textPosition: EditorTextPosition,
        templateStyle: MemeTemplateStyle = MemeTemplateStyle.NONE,
        secondaryText: String = ""
    ): Pair<PackWithStickers?, StickerEntity> = withContext(Dispatchers.IO) {
        val targetPackId = sourceSticker.packId
        val existingStickers = dao.getStickersForPackSync(targetPackId)
        val editedId = "edit_${UUID.randomUUID().toString().take(8)}"
        val fileName = "$editedId.webp"
        val outFile = renderer.getStickerFile(targetPackId, fileName)

        renderer.renderEditedStickerToWebP(
            sticker = sourceSticker,
            outFile = outFile,
            stickerScale = stickerScale,
            overlayText = overlayText,
            textColorHex = textColorHex,
            textSizePx = textSizePx,
            textPosition = textPosition,
            templateStyle = templateStyle,
            secondaryText = secondaryText
        )

        val cleanOverlay = overlayText.trim()
        val newEntity = sourceSticker.copy(
            id = editedId,
            fileName = fileName,
            imagePath = outFile.absolutePath,
            captionTop = cleanOverlay.ifBlank { sourceSticker.captionTop },
            captionBottom = secondaryText.trim().ifBlank { sourceSticker.captionBottom },
            orderIndex = existingStickers.size,
            isPublished = true
        )
        dao.insertSticker(newEntity)

        val currentPack = dao.getPackByIdSync(targetPackId)?.pack
        val trayFile = renderer.generateTrayIcon(targetPackId, outFile, currentPack?.coverDrawableName.orEmpty())
        dao.markPackDownloaded(targetPackId, true, trayFile.absolutePath)
        val nextVer = ((currentPack?.imageDataVersion?.toIntOrNull() ?: 1) + 1).toString()
        dao.updatePackVersion(targetPackId, nextVer)
        dao.getPackByIdSync(targetPackId) to newEntity
    }

    suspend fun markAddedToWhatsApp(packId: String) = withContext(Dispatchers.IO) {
        dao.markPackAddedToWhatsApp(packId, true)
    }

    suspend fun setPackPublished(packId: String, published: Boolean) = withContext(Dispatchers.IO) {
        dao.setPackPublished(packId, published)
    }

    suspend fun setStickerPublished(stickerId: String, published: Boolean) = withContext(Dispatchers.IO) {
        dao.setStickerPublished(stickerId, published)
    }

    suspend fun createCustomPack(
        name: String,
        publisher: String = AvatarStickerEngine.PACK_PUBLISHER_BRAND,
        description: String = "Custom AI, Avatar & Photo sticker pack — made by SIGMA OG 1 • SigmaOG WA Stickers",
        isVoiced: Boolean = true,
        isAnimated: Boolean = false,
        isUserCreated: Boolean = true,
        isPublished: Boolean = true,
        category: String = "My Studio"
    ): StickerPackEntity = withContext(Dispatchers.IO) {
        val packId = "pack_${UUID.randomUUID().toString().take(8)}"
        val pack = StickerPackEntity(
            id = packId,
            name = name.trim().ifBlank { "My SigmaOG Pack" }.take(44),
            publisher = publisher.trim().ifBlank { AvatarStickerEngine.PACK_PUBLISHER_BRAND }.take(64),
            category = category.trim().ifBlank { "Real Memes" },
            description = description.trim().ifBlank { "Original Meme Audio & Sticker Pack • SigmaOG WA Stickers" },
            isAnimated = isAnimated,
            isVoiced = isVoiced,
            isTrending = !isUserCreated,
            trendSource = if (isUserCreated) "Custom Studio" else "Admin Drop",
            trendHeatScore = 98,
            isDownloadedOffline = true,
            isUserCreated = isUserCreated,
            isPublished = isPublished,
            createdAt = System.currentTimeMillis()
        )
        dao.insertPack(pack)
        val trayFile = renderer.generateTrayIcon(packId, null, "")
        dao.markPackDownloaded(packId, true, trayFile.absolutePath)
        pack.copy(trayIconPath = trayFile.absolutePath)
    }

    /**
     * Automatically builds & keeps ready the creator's official SIGMA OG 1 Avatar Packs:
     * 1. "SIGMA OG 1 Avatar Emotions" (12 emotion & action stickers from the creator's avatar)
     * 2. "SIGMA OG 1 Animated Actions" (6 true Animated WebP action stickers ready for WhatsApp)
     */
    /**
     * Ensures Daily Greetings & Chat, All Emotions Emoji Pack, and True Animated Emojis & Greetings
     * exist and are pre-rendered to 512x512 WebP (including genuine multi-frame Animated WebP)
     * ready for instant 1-click Add to WhatsApp.
     */
    suspend fun ensureEssentialGreetingAndEmojiPacksSeeded(forceRefresh: Boolean = false): Int =
        withContext(Dispatchers.IO) {
            var updatedPacks = 0
            val essentialPacks = SeedPacksCatalog.buildEssentialGreetingAndEmojiPacks()
            for ((pack, stickers) in essentialPacks) {
                val existing = dao.getPackByIdSync(pack.id)
                val needsRender = existing == null || existing.stickers.size < stickers.size || forceRefresh
                if (!needsRender) {
                    val hasMissingFile = existing!!.orderedStickers.any {
                        val f = it.imagePath.takeIf { p -> p.isNotBlank() }?.let(::File)
                        f == null || !f.exists() || f.length() == 0L
                    }
                    if (!hasMissingFile) continue
                }

                val nextVer = ((existing?.pack?.imageDataVersion?.toIntOrNull() ?: 0) + 1).toString()
                dao.insertPack(pack.copy(imageDataVersion = nextVer))

                val rendered = stickers.map { sticker ->
                    val file = if (pack.isAnimated) {
                        renderer.renderAnimatedMemeStickerToWebP(
                            sticker = sticker,
                            isVoiced = pack.isVoiced
                        )
                    } else {
                        renderer.renderMemeStickerToWebP(
                            sticker = sticker,
                            isVoiced = pack.isVoiced,
                            isAnimated = false
                        )
                    }
                    sticker.copy(imagePath = file.absolutePath)
                }
                dao.insertStickers(rendered)
                val trayFile = renderer.generateTrayIcon(
                    packId = pack.id,
                    sourceFile = rendered.firstOrNull()?.imagePath?.let(::File),
                    fallbackDrawableName = pack.coverDrawableName
                )
                dao.markPackDownloaded(pack.id, true, trayFile.absolutePath)
                updatedPacks++
            }
            updatedPacks
        }

    suspend fun ensureCreatorAvatarPacksSeeded(forceRefresh: Boolean = false): Int = withContext(Dispatchers.IO) {
        val avatarHead = avatarEngine.loadCreatorAvatarHead() ?: return@withContext 0
        var packsBuilt = 0
        try {
            // Pack 1: Full 12 Emotions & Actions static sticker pack
            val emotionsPackId = AvatarStickerEngine.CREATOR_AVATAR_PACK_ID
            val existingEmotions = dao.getPackByIdSync(emotionsPackId)
            val needsEmotions = forceRefresh || existingEmotions == null || existingEmotions.stickers.size < 12 ||
                existingEmotions.stickers.any { it.imagePath.isBlank() || !File(it.imagePath).exists() }

            if (needsEmotions) {
                val nextVer = ((existingEmotions?.pack?.imageDataVersion?.toIntOrNull() ?: 0) + 1).toString()
                dao.insertPack(
                    StickerPackEntity(
                        id = emotionsPackId,
                        name = "SIGMA OG 1 Avatar • Emotions",
                        publisher = AvatarStickerEngine.PACK_PUBLISHER_BRAND,
                        category = "Avatar",
                        description = "Official SIGMA OG 1 Avatar Pack with 12 funny, sad, angry, sigma & action stickers + real meme audios in SigmaOG WA Stickers.",
                        isAnimated = false,
                        isVoiced = true,
                        isTrending = true,
                        trendSource = "SIGMA OG 1 Auto Avatar",
                        trendHeatScore = 100,
                        isDownloadedOffline = true,
                        isUserCreated = false,
                        isPublished = true,
                        imageDataVersion = nextVer,
                        createdAt = System.currentTimeMillis() + 5000L
                    )
                )
                val stickers = AvatarEmotionTemplate.entries.mapIndexed { idx, tpl ->
                    val sId = "sig_av_${tpl.id}"
                    val fileName = "$sId.webp"
                    val outFile = renderer.getStickerFile(emotionsPackId, fileName)
                    avatarEngine.renderTemplateToStickerFile(
                        avatarHead = avatarHead,
                        template = tpl,
                        outFile = outFile,
                        animatedWebp = false,
                        renderer = renderer
                    )
                    StickerEntity(
                        id = sId,
                        packId = emotionsPackId,
                        fileName = fileName,
                        imagePath = outFile.absolutePath,
                        captionTop = tpl.captionTop,
                        captionBottom = tpl.captionBottom,
                        voiceText = "${tpl.captionTop} ${tpl.captionBottom}",
                        soundEffectKey = tpl.soundEffect.key,
                        emojis = tpl.emojis,
                        animationStyle = tpl.animationStyle.name,
                        accentColorHex = tpl.accentHex,
                        isPublished = true,
                        orderIndex = idx
                    )
                }
                dao.insertStickers(stickers)
                val trayFile = renderer.generateTrayIcon(
                    packId = emotionsPackId,
                    sourceFile = stickers.firstOrNull()?.imagePath?.let(::File),
                    fallbackDrawableName = ""
                )
                dao.markPackDownloaded(emotionsPackId, true, trayFile.absolutePath)
                packsBuilt++
            }

            // Pack 2: Genuine 6-frame Animated WebP Action Pack
            val animPackId = AvatarStickerEngine.CREATOR_AVATAR_ANIMATED_PACK_ID
            val existingAnim = dao.getPackByIdSync(animPackId)
            val needsAnim = forceRefresh || existingAnim == null || existingAnim.stickers.size < 6 ||
                existingAnim.stickers.firstOrNull()?.imagePath?.let { path ->
                    val f = File(path)
                    !f.exists() || !AnimatedWebpEncoder.isAnimatedWebP(f)
                } != false

            if (needsAnim) {
                val animTemplates = listOf(
                    AvatarEmotionTemplate.FUNNY_ROFL,
                    AvatarEmotionTemplate.SAD_MOYE,
                    AvatarEmotionTemplate.PARTY_DANCE,
                    AvatarEmotionTemplate.SIGMA_BOSS,
                    AvatarEmotionTemplate.THUMBS_UP,
                    AvatarEmotionTemplate.ANGRY_ROAST
                )
                val nextVer = ((existingAnim?.pack?.imageDataVersion?.toIntOrNull() ?: 0) + 1).toString()
                dao.insertPack(
                    StickerPackEntity(
                        id = animPackId,
                        name = "SIGMA OG 1 Animated Actions",
                        publisher = AvatarStickerEngine.PACK_PUBLISHER_BRAND,
                        category = "Animated",
                        description = "True Animated WebP action stickers starring SIGMA OG 1 — made by SIGMA OG 1 • SigmaOG WA Stickers.",
                        isAnimated = true,
                        isVoiced = true,
                        isTrending = true,
                        trendSource = "Animated Avatar Engine",
                        trendHeatScore = 100,
                        isDownloadedOffline = true,
                        isUserCreated = false,
                        isPublished = true,
                        imageDataVersion = nextVer,
                        createdAt = System.currentTimeMillis() + 4500L
                    )
                )
                val animStickers = animTemplates.mapIndexed { idx, tpl ->
                    val sId = "sig_anim_${tpl.id}"
                    val fileName = "$sId.webp"
                    val outFile = renderer.getStickerFile(animPackId, fileName)
                    avatarEngine.renderTemplateToStickerFile(
                        avatarHead = avatarHead,
                        template = tpl,
                        outFile = outFile,
                        animatedWebp = true,
                        renderer = renderer
                    )
                    StickerEntity(
                        id = sId,
                        packId = animPackId,
                        fileName = fileName,
                        imagePath = outFile.absolutePath,
                        captionTop = tpl.captionTop,
                        captionBottom = tpl.captionBottom,
                        voiceText = "${tpl.captionTop} ${tpl.captionBottom}",
                        soundEffectKey = tpl.soundEffect.key,
                        emojis = tpl.emojis,
                        animationStyle = tpl.animationStyle.name,
                        accentColorHex = tpl.accentHex,
                        isPublished = true,
                        orderIndex = idx
                    )
                }
                dao.insertStickers(animStickers)
                val trayFile = renderer.generateTrayIcon(
                    packId = animPackId,
                    sourceFile = animStickers.firstOrNull()?.imagePath?.let(::File),
                    fallbackDrawableName = ""
                )
                dao.markPackDownloaded(animPackId, true, trayFile.absolutePath)
                packsBuilt++
            }
        } finally {
            runCatching { avatarHead.recycle() }
        }
        packsBuilt
    }

    /**
     * Builds a full custom WhatsApp Sticker Pack from a user's confirmed face avatar bitmap
     * across their chosen Emotion & Action templates (zero messy cutout edges, stamped "made by SIGMAOG1").
     */
    suspend fun buildUserAvatarStickerPack(
        avatarHead: Bitmap,
        packName: String,
        templates: List<AvatarEmotionTemplate>,
        animatedWebp: Boolean = false
    ): PackWithStickers? = withContext(Dispatchers.IO) {
        val chosen = templates.ifEmpty { AvatarEmotionTemplate.entries.take(6) }.let { list ->
            if (list.size >= 3) list else (list + AvatarEmotionTemplate.entries).distinct().take(3)
        }
        val cleanHead = avatarEngine.extractCleanAvatarHead(avatarHead)
        val packId = "user_avatar_${UUID.randomUUID().toString().take(8)}"
        val displayTitle = packName.trim().ifBlank { "My Avatar • SigmaOG WA Stickers" }.take(44)
        try {
            dao.insertPack(
                StickerPackEntity(
                    id = packId,
                    name = displayTitle,
                    publisher = AvatarStickerEngine.PACK_PUBLISHER_BRAND,
                    category = if (animatedWebp) "Animated" else "Avatar",
                    description = "Custom Face Avatar Sticker Pack (${chosen.size} emotions & actions) — made by SIGMA OG 1 • SigmaOG WA Stickers.",
                    isAnimated = animatedWebp,
                    isVoiced = true,
                    isTrending = false,
                    trendSource = "User Avatar Studio",
                    trendHeatScore = 99,
                    isDownloadedOffline = true,
                    isUserCreated = true,
                    isPublished = true,
                    imageDataVersion = "1",
                    createdAt = System.currentTimeMillis()
                )
            )

            val savedStickers = chosen.mapIndexed { idx, tpl ->
                val sId = "${packId}_${tpl.id}"
                val fileName = "$sId.webp"
                val outFile = renderer.getStickerFile(packId, fileName)
                avatarEngine.renderTemplateToStickerFile(
                    avatarHead = cleanHead,
                    template = tpl,
                    outFile = outFile,
                    animatedWebp = animatedWebp,
                    renderer = renderer
                )
                StickerEntity(
                    id = sId,
                    packId = packId,
                    fileName = fileName,
                    imagePath = outFile.absolutePath,
                    captionTop = tpl.captionTop,
                    captionBottom = tpl.captionBottom,
                    voiceText = "${tpl.captionTop} ${tpl.captionBottom}",
                    soundEffectKey = tpl.soundEffect.key,
                    emojis = tpl.emojis,
                    animationStyle = tpl.animationStyle.name,
                    accentColorHex = tpl.accentHex,
                    isPublished = true,
                    orderIndex = idx
                )
            }
            dao.insertStickers(savedStickers)
            val trayFile = renderer.generateTrayIcon(
                packId = packId,
                sourceFile = savedStickers.firstOrNull()?.imagePath?.let(::File),
                fallbackDrawableName = ""
            )
            dao.markPackDownloaded(packId, true, trayFile.absolutePath)
            dao.getPackByIdSync(packId)
        } finally {
            if (cleanHead !== avatarHead) runCatching { cleanHead.recycle() }
        }
    }

    suspend fun adminAddMemeStickerToPack(
        packId: String,
        captionTop: String,
        captionBottom: String,
        voiceText: String,
        emojis: String,
        accentColorHex: String,
        animationStyle: StickerAnimationStyle,
        isPublished: Boolean,
        soundEffectKey: String = MemeSoundEffect.VINE_BOOM.key,
        bgDrawableName: String = SeedPacksCatalog.DRAWABLE_SHOCKED_BRO
    ): StickerEntity = withContext(Dispatchers.IO) {
        val existing = dao.getStickersForPackSync(packId)
        val stickerId = "adm_${UUID.randomUUID().toString().take(8)}"
        val fileName = "$stickerId.webp"
        val base = StickerEntity(
            id = stickerId,
            packId = packId,
            fileName = fileName,
            captionTop = captionTop.trim().ifBlank { "SIGMA DROP" },
            captionBottom = captionBottom.trim(),
            voiceText = voiceText.trim().ifBlank { captionTop.trim() },
            soundEffectKey = soundEffectKey,
            emojis = emojis.trim().ifBlank { "🔥,😎" },
            animationStyle = animationStyle.name,
            accentColorHex = accentColorHex,
            bgDrawableName = bgDrawableName,
            isPublished = isPublished,
            orderIndex = existing.size
        )
        val pack = dao.getPackByIdSync(packId)?.pack
        val file = renderer.renderMemeStickerToWebP(
            sticker = base,
            isVoiced = pack?.isVoiced ?: true,
            isAnimated = pack?.isAnimated ?: true
        )
        val saved = base.copy(imagePath = file.absolutePath)
        dao.insertSticker(saved)
        val trayFile = renderer.generateTrayIcon(packId, file, pack?.coverDrawableName.orEmpty())
        dao.markPackDownloaded(packId, true, trayFile.absolutePath)
        val nextVer = ((pack?.imageDataVersion?.toIntOrNull() ?: 1) + 1).toString()
        dao.updatePackVersion(packId, nextVer)
        saved
    }

    suspend fun saveCustomStickerToPack(
        packId: String,
        sourceBitmap: Bitmap,
        shape: StickerCutoutShape,
        captionTop: String,
        captionBottom: String,
        textColorHex: String,
        borderColorHex: String,
        voiceText: String,
        voiceAudioPath: String,
        emojis: String,
        animationStyle: StickerAnimationStyle,
        soundEffectKey: String = MemeSoundEffect.VINE_BOOM.key
    ): StickerEntity = withContext(Dispatchers.IO) {
        val existingStickers = dao.getStickersForPackSync(packId)
        val stickerId = "stk_${UUID.randomUUID().toString().take(8)}"
        val fileName = "$stickerId.webp"

        val webpFile = renderer.renderBitmapStickerToWebP(
            sourceBitmap = sourceBitmap,
            packId = packId,
            fileName = fileName,
            shape = shape,
            topCaption = captionTop,
            bottomCaption = captionBottom,
            textColorHex = textColorHex,
            borderColorHex = borderColorHex
        )

        val entity = StickerEntity(
            id = stickerId,
            packId = packId,
            fileName = fileName,
            imagePath = webpFile.absolutePath,
            captionTop = captionTop.ifBlank { "SIGMA STICKER" },
            captionBottom = captionBottom,
            voiceText = voiceText.ifBlank { captionTop.ifBlank { "SigmaOG Sticker!" } },
            voiceAudioPath = voiceAudioPath,
            soundEffectKey = soundEffectKey,
            emojis = emojis.ifBlank { "🔥,😎" },
            animationStyle = animationStyle.name,
            accentColorHex = borderColorHex,
            isPublished = true,
            orderIndex = existingStickers.size
        )
        dao.insertSticker(entity)

        val trayFile = renderer.generateTrayIcon(packId, webpFile, "")
        dao.markPackDownloaded(packId, true, trayFile.absolutePath)
        val currentPack = dao.getPackByIdSync(packId)?.pack
        val nextVer = ((currentPack?.imageDataVersion?.toIntOrNull() ?: 1) + 1).toString()
        dao.updatePackVersion(packId, nextVer)
        entity
    }

    /**
     * Converts a live real internet meme bitmap into a saved offline WhatsApp sticker inside
     * the "Real Internet Memes" pack, complete with die-cut border, meme SFX audio, and animation.
     */
    suspend fun saveRealInternetMemeAsSticker(
        meme: RealInternetMeme,
        bitmap: Bitmap
    ): Pair<String, StickerEntity> = withContext(Dispatchers.IO) {
        val packId = "pack_internet_real_memes"
        if (dao.getPackByIdSync(packId) == null) {
            dao.insertPack(
                StickerPackEntity(
                    id = packId,
                    name = "Live Internet Memes • SigmaOG",
                    publisher = AvatarStickerEngine.PACK_PUBLISHER_BRAND,
                    category = "Real Memes",
                    description = "Real trending internet meme photos saved offline with real meme audio — made by SIGMA OG 1 • SigmaOG WA Stickers.",
                    isAnimated = false,
                    isVoiced = true,
                    isTrending = true,
                    trendSource = meme.source,
                    trendHeatScore = 99,
                    isDownloadedOffline = true,
                    isUserCreated = true,
                    isPublished = true,
                    createdAt = System.currentTimeMillis()
                )
            )
        }
        val sticker = saveCustomStickerToPack(
            packId = packId,
            sourceBitmap = bitmap,
            shape = StickerCutoutShape.ROUNDED_BADGE,
            captionTop = meme.suggestedVinglish,
            captionBottom = "",
            textColorHex = "#FFFFFF",
            borderColorHex = "#25D366",
            voiceText = meme.title,
            voiceAudioPath = "",
            emojis = "😂,🔥",
            animationStyle = StickerAnimationStyle.GLITCH_SHAKE,
            soundEffectKey = meme.suggestedSfx.key
        )
        packId to sticker
    }

    suspend fun ingestDiscoveredTrends(discoveredPacks: List<DiscoveredTrendPack>): Int =
        withContext(Dispatchers.IO) {
            var addedCount = 0
            val existingNames = dao.getAllPacksSync().map { it.pack.name.lowercase() }.toSet()
            val realDrawables = listOf(
                SeedPacksCatalog.DRAWABLE_SHOCKED_BRO,
                SeedPacksCatalog.DRAWABLE_SMUG_SIGMA,
                SeedPacksCatalog.DRAWABLE_LAUGHING_ROAST,
                SeedPacksCatalog.DRAWABLE_SAD_MOYE,
                SeedPacksCatalog.DRAWABLE_CHAI_UNCLE,
                SeedPacksCatalog.DRAWABLE_CRICKET_HYPE,
                SeedPacksCatalog.DRAWABLE_BIRYANI_BOSS,
                SeedPacksCatalog.DRAWABLE_PAISA_BARBAAD
            )
            val sfxPool = MemeSoundEffect.entries

            for (trend in discoveredPacks) {
                if (trend.packName.lowercase() in existingNames) continue
                val packId = "trend_${UUID.randomUUID().toString().take(8)}"
                val packEntity = StickerPackEntity(
                    id = packId,
                    name = trend.packName.take(36),
                    publisher = AvatarStickerEngine.PACK_PUBLISHER_BRAND,
                    category = trend.category,
                    description = "${trend.description} • SigmaOG WA Stickers",
                    isAnimated = false,
                    isVoiced = true,
                    isTrending = true,
                    trendSource = trend.trendSource,
                    trendHeatScore = trend.heatScore,
                    isDownloadedOffline = true,
                    isUserCreated = false,
                    isPublished = true,
                    coverDrawableName = realDrawables[addedCount % realDrawables.size],
                    createdAt = System.currentTimeMillis() + addedCount
                )
                dao.insertPack(packEntity)

                val stickerEntities = trend.stickers.mapIndexed { idx, s ->
                    val sId = "${packId}_$idx"
                    val base = StickerEntity(
                        id = sId,
                        packId = packId,
                        fileName = "$sId.webp",
                        captionTop = s.captionTop,
                        captionBottom = s.captionBottom,
                        voiceText = s.voiceScript,
                        soundEffectKey = sfxPool[(addedCount + idx) % sfxPool.size].key,
                        emojis = s.emojis,
                        animationStyle = s.animationStyle.name,
                        accentColorHex = s.accentColorHex,
                        bgDrawableName = realDrawables[(addedCount + idx) % realDrawables.size],
                        isPublished = true,
                        orderIndex = idx
                    )
                    val file = renderer.renderMemeStickerToWebP(base, isVoiced = true, isAnimated = true)
                    base.copy(imagePath = file.absolutePath)
                }
                dao.insertStickers(stickerEntities)
                val trayFile = renderer.generateTrayIcon(
                    packId = packId,
                    sourceFile = stickerEntities.firstOrNull()?.imagePath?.let { File(it) },
                    fallbackDrawableName = packEntity.coverDrawableName
                )
                dao.markPackDownloaded(packId, true, trayFile.absolutePath)
                addedCount++
            }
            addedCount
        }

    suspend fun deletePack(packId: String) = withContext(Dispatchers.IO) {
        dao.deletePackById(packId)
        runCatching { renderer.getPackDir(packId).deleteRecursively() }
    }

    suspend fun deleteSticker(stickerId: String, imagePath: String) = withContext(Dispatchers.IO) {
        dao.deleteStickerById(stickerId)
        if (imagePath.isNotBlank()) runCatching { File(imagePath).delete() }
    }

    suspend fun saveAdBanner(banner: AdBannerEntity) = withContext(Dispatchers.IO) {
        bannerDao.insertBanner(banner)
    }

    suspend fun setBannerActive(bannerId: String, active: Boolean) = withContext(Dispatchers.IO) {
        bannerDao.setBannerActive(bannerId, active)
    }

    suspend fun deleteAdBanner(bannerId: String) = withContext(Dispatchers.IO) {
        bannerDao.deleteBannerById(bannerId)
    }

    suspend fun prepareTicketScreenshot(uri: Uri, ticketId: String): Pair<String, String> =
        withContext(Dispatchers.IO) {
            runCatching {
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                appContext.contentResolver.openInputStream(uri)?.use {
                    BitmapFactory.decodeStream(it, null, bounds)
                }
                val maxDim = maxOf(bounds.outWidth, bounds.outHeight).coerceAtLeast(1)
                var sample = 1
                while (maxDim / sample > 840) sample *= 2

                val decoded = appContext.contentResolver.openInputStream(uri)?.use {
                    BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply {
                        inSampleSize = sample
                        inPreferredConfig = Bitmap.Config.RGB_565
                    })
                } ?: return@runCatching "" to ""

                val scale = minOf(480f / decoded.width.coerceAtLeast(1), 480f / decoded.height.coerceAtLeast(1), 1f)
                val targetW = (decoded.width * scale).toInt().coerceAtLeast(1)
                val targetH = (decoded.height * scale).toInt().coerceAtLeast(1)
                val resized = if (scale < 0.99f) {
                    Bitmap.createScaledBitmap(decoded, targetW, targetH, true).also {
                        if (it !== decoded) decoded.recycle()
                    }
                } else {
                    decoded
                }

                val dir = File(appContext.filesDir, "ticket_attachments").apply { mkdirs() }
                val outFile = File(dir, "${ticketId}.jpg")

                var jpegBytes = ByteArray(0)
                for (q in listOf(76, 62, 48, 36)) {
                    val baos = ByteArrayOutputStream()
                    resized.compress(Bitmap.CompressFormat.JPEG, q, baos)
                    val candidate = baos.toByteArray()
                    jpegBytes = candidate
                    if (candidate.size <= 46_000) break
                }
                resized.recycle()

                FileOutputStream(outFile).use { it.write(jpegBytes) }
                val b64 = Base64.encodeToString(jpegBytes, Base64.NO_WRAP)
                outFile.absolutePath to b64
            }.getOrDefault("" to "")
        }

    suspend fun submitSupportTicket(
        ticketId: String = "tkt_${UUID.randomUUID().toString().take(8)}",
        userName: String,
        userEmail: String = "",
        category: String,
        subject: String,
        message: String,
        attachmentPath: String = "",
        attachmentBase64: String = ""
    ): String = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        supportDao.insertTicket(
            SupportTicketEntity(
                id = ticketId,
                userName = userName.trim().ifBlank { "SigmaOG User" },
                userEmail = userEmail.trim(),
                category = category.trim().ifBlank { "General" },
                subject = subject.trim(),
                message = message.trim(),
                attachmentPath = attachmentPath,
                attachmentBase64 = attachmentBase64,
                status = TicketStatus.OPEN.name,
                createdAt = now,
                updatedAt = now
            )
        )
        ticketId
    }

    suspend fun syncCloudTicketsToLocal(cloudTickets: List<CloudSupportTicket>) = withContext(Dispatchers.IO) {
        if (cloudTickets.isEmpty()) return@withContext
        val merged = cloudTickets.mapNotNull { ct ->
            if (ct.id.isBlank()) return@mapNotNull null
            val existing = supportDao.getTicketByIdSync(ct.id)
            val createdMs = ct.createdAt?.toDate()?.time ?: existing?.createdAt ?: System.currentTimeMillis()
            val updatedMs = ct.updatedAt?.toDate()?.time ?: System.currentTimeMillis()
            SupportTicketEntity(
                id = ct.id,
                userName = ct.userName.ifBlank { existing?.userName ?: "SigmaOG User" },
                userEmail = ct.userEmail.ifBlank { existing?.userEmail.orEmpty() },
                category = ct.category.ifBlank { existing?.category ?: "General" },
                subject = ct.subject.ifBlank { existing?.subject.orEmpty() },
                message = ct.message.ifBlank { existing?.message.orEmpty() },
                attachmentPath = existing?.attachmentPath.orEmpty(),
                attachmentBase64 = ct.attachmentBase64.ifBlank { existing?.attachmentBase64.orEmpty() },
                adminReply = ct.adminReply,
                status = TicketStatus.fromString(ct.status).name,
                createdAt = createdMs,
                updatedAt = updatedMs
            )
        }
        if (merged.isNotEmpty()) {
            supportDao.insertTickets(merged)
        }
    }

    suspend fun replyToSupportTicket(
        ticketId: String,
        reply: String,
        status: TicketStatus
    ) = withContext(Dispatchers.IO) {
        supportDao.replyToTicket(
            ticketId = ticketId,
            reply = reply.trim(),
            status = status.name,
            updatedAt = System.currentTimeMillis()
        )
    }

    suspend fun deleteSupportTicket(ticketId: String) = withContext(Dispatchers.IO) {
        supportDao.deleteTicketById(ticketId)
    }

    suspend fun getPackByIdSync(packId: String): PackWithStickers? = withContext(Dispatchers.IO) {
        dao.getPackByIdSync(packId)
    }

    suspend fun getAllPackNamesSync(): List<String> = withContext(Dispatchers.IO) {
        dao.getAllPacksSync().map { it.pack.name }
    }

    suspend fun upsertAutoGeneratedPack(
        packId: String,
        name: String,
        publisher: String = AvatarStickerEngine.PACK_PUBLISHER_BRAND,
        category: String,
        description: String,
        trendSource: String,
        heatScore: Int,
        items: List<AutoPackStickerItem>,
        isAnimated: Boolean = false,
        appendToExisting: Boolean = false
    ): Int = withContext(Dispatchers.IO) {
        if (items.isEmpty()) return@withContext 0
        val existing = dao.getPackByIdSync(packId)
        val existingCount = if (appendToExisting) existing?.stickers?.size ?: 0 else 0
        val nextVer = ((existing?.pack?.imageDataVersion?.toIntOrNull() ?: 0) + 1).toString()

        dao.insertPack(
            StickerPackEntity(
                id = packId,
                name = (if (appendToExisting && existing != null) existing.pack.name else name).take(44),
                publisher = publisher.ifBlank { AvatarStickerEngine.PACK_PUBLISHER_BRAND }.take(64),
                category = category.take(28),
                description = description.take(220),
                isAnimated = isAnimated,
                isVoiced = true,
                isTrending = true,
                trendSource = trendSource,
                trendHeatScore = heatScore.coerceIn(70, 100),
                isDownloadedOffline = true,
                isUserCreated = false,
                isPublished = true,
                imageDataVersion = nextVer,
                createdAt = System.currentTimeMillis()
            )
        )

        val savedStickers = mutableListOf<StickerEntity>()
        items.forEachIndexed { idx, item ->
            val fileName = "${item.id}.webp"
            val preFile = item.preRenderedFilePath?.takeIf { it.isNotBlank() }?.let(::File)
                ?.takeIf { it.exists() && it.length() > 0L }
            val outFile = if (preFile != null) {
                val target = renderer.getStickerFile(packId, fileName)
                if (preFile.absolutePath != target.absolutePath) {
                    preFile.copyTo(target, overwrite = true)
                }
                target
            } else if (item.alreadyComposed && item.bitmap != null) {
                val target = renderer.getStickerFile(packId, fileName)
                renderer.writeWhatsAppWebP(item.bitmap, target)
                target
            } else if (item.bitmap != null) {
                renderer.renderBitmapStickerToWebP(
                    sourceBitmap = item.bitmap,
                    packId = packId,
                    fileName = fileName,
                    shape = StickerCutoutShape.ROUNDED_BADGE,
                    topCaption = item.captionTop,
                    bottomCaption = item.captionBottom,
                    textColorHex = "#FFFFFF",
                    borderColorHex = item.accentColorHex
                )
            } else {
                return@forEachIndexed
            }

            savedStickers += StickerEntity(
                id = item.id,
                packId = packId,
                fileName = fileName,
                imagePath = outFile.absolutePath,
                captionTop = item.captionTop.ifBlank { "SIGMA DROP" },
                captionBottom = item.captionBottom,
                voiceText = item.voiceText.ifBlank { item.captionTop },
                soundEffectKey = item.soundEffectKey,
                emojis = item.emojis.ifBlank { "🔥,😂" },
                animationStyle = item.animationStyle.name,
                accentColorHex = item.accentColorHex,
                isPublished = true,
                orderIndex = existingCount + idx
            )
        }

        dao.insertStickers(savedStickers)
        val firstExistingFile = existing?.stickers?.firstOrNull()?.imagePath?.let(::File)?.takeIf { it.exists() }
        val trayFile = renderer.generateTrayIcon(
            packId = packId,
            sourceFile = firstExistingFile ?: savedStickers.firstOrNull()?.imagePath?.let(::File),
            fallbackDrawableName = ""
        )
        dao.markPackDownloaded(packId, true, trayFile.absolutePath)
        savedStickers.size
    }

    suspend fun getPackByIdNow(packId: String): PackWithStickers? = withContext(Dispatchers.IO) {
        val trimmed = packId.trim()
        if (trimmed.isBlank()) return@withContext null
        dao.getPackByIdSync(trimmed)
            ?: dao.getAllPacksSync().firstOrNull { it.pack.id.equals(trimmed, ignoreCase = true) }
    }

    /**
     * Imports a real .wastickers ZIP archive (for example downloaded from the SigmaOG companion website)
     * into Room + 512x512 WhatsApp WebP disk storage so WhatsApp can immediately add the pack via ContentProvider.
     */
    suspend fun importWastickersArchive(uri: Uri): PackWithStickers? = withContext(Dispatchers.IO) {
        val rawTitle: String
        val rawAuthor: String
        val rawPackId: String
        var trayBytes: ByteArray? = null
        val imageEntries = mutableListOf<Pair<String, ByteArray>>()

        val titleBuf = StringBuilder()
        val authorBuf = StringBuilder()
        val packIdBuf = StringBuilder()

        val opened = runCatching {
            appContext.contentResolver.openInputStream(uri)?.use { input ->
                ZipInputStream(input).use { zis ->
                    var count = 0
                    while (count < 45) {
                        val entry = zis.nextEntry ?: break
                        count++
                        if (entry.isDirectory) {
                            zis.closeEntry()
                            continue
                        }
                        // Strip path traversal segments safely
                        val safeName = entry.name.substringAfterLast('/').substringAfterLast('\\').trim()
                        if (safeName.isBlank() || safeName.startsWith(".")) {
                            zis.closeEntry()
                            continue
                        }

                        // Guard against oversized entries (max 4MB per entry)
                        val baos = ByteArrayOutputStream()
                        val buf = ByteArray(8192)
                        var total = 0
                        while (true) {
                            val read = zis.read(buf)
                            if (read <= 0) break
                            total += read
                            if (total > 4 * 1024 * 1024) break
                            baos.write(buf, 0, read)
                        }
                        zis.closeEntry()
                        if (total > 4 * 1024 * 1024 || baos.size() == 0) continue

                        val bytes = baos.toByteArray()
                        val lower = safeName.lowercase()
                        when {
                            lower == "title.txt" -> titleBuf.append(bytes.toString(Charsets.UTF_8).trim())
                            lower == "author.txt" -> authorBuf.append(bytes.toString(Charsets.UTF_8).trim())
                            lower == "pack_id.txt" -> packIdBuf.append(bytes.toString(Charsets.UTF_8).trim())
                            lower == "tray.png" || lower == "tray_icon.png" || lower.startsWith("tray.") -> {
                                trayBytes = bytes
                            }
                            lower.endsWith(".webp") || lower.endsWith(".png") || lower.endsWith(".jpg") || lower.endsWith(".jpeg") -> {
                                if (imageEntries.size < 30) {
                                    imageEntries += safeName to bytes
                                }
                            }
                        }
                    }
                }
            }
        }.isSuccess

        if (!opened) return@withContext null

        rawPackId = packIdBuf.toString().trim().replace(Regex("[^a-zA-Z0-9_-]"), "").take(64)
        // If this .wastickers came from one of our built-in synced packs, open that exact pack directly!
        if (rawPackId.isNotBlank()) {
            val existingSynced = getPackByIdNow(rawPackId)
            if (existingSynced != null && existingSynced.publishedStickers.size >= 3) {
                return@withContext downloadPackOffline(existingSynced.pack.id) ?: existingSynced
            }
        }

        if (imageEntries.size < 3) return@withContext null

        rawTitle = titleBuf.toString().trim().ifBlank { "SigmaOG Web Sticker Pack" }.take(64)
        rawAuthor = authorBuf.toString().trim().ifBlank { AvatarStickerEngine.PACK_PUBLISHER_BRAND }.take(80)
        val packId = rawPackId.ifBlank {
            val slug = rawTitle.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_').take(28)
            "pack_web_${slug.ifBlank { UUID.randomUUID().toString().take(8) }}"
        }

        val existing = dao.getPackByIdSync(packId)
        val nextVer = ((existing?.pack?.imageDataVersion?.toIntOrNull() ?: 0) + 1).toString()

        val sortedImages = imageEntries.sortedBy { (name, _) ->
            name.substringBeforeLast('.').toIntOrNull() ?: Int.MAX_VALUE
        }

        val savedStickers = mutableListOf<StickerEntity>()
        sortedImages.forEachIndexed { idx, (_, bytes) ->
            val decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return@forEachIndexed
            val scaled = if (decoded.width == StickerAssetRenderer.STICKER_SIZE &&
                decoded.height == StickerAssetRenderer.STICKER_SIZE
            ) {
                decoded
            } else {
                Bitmap.createScaledBitmap(
                    decoded,
                    StickerAssetRenderer.STICKER_SIZE,
                    StickerAssetRenderer.STICKER_SIZE,
                    true
                ).also { if (it !== decoded) decoded.recycle() }
            }
            val fileName = "web_${idx + 1}.webp"
            val outFile = renderer.getStickerFile(packId, fileName)
            renderer.writeWhatsAppWebP(scaled, outFile)
            scaled.recycle()

            if (outFile.exists() && outFile.length() > 0L) {
                savedStickers += StickerEntity(
                    id = "${packId}_${idx + 1}",
                    packId = packId,
                    fileName = fileName,
                    imagePath = outFile.absolutePath,
                    captionTop = "$rawTitle #${idx + 1}",
                    captionBottom = "SigmaOG Web Import",
                    voiceText = rawTitle,
                    soundEffectKey = MemeSoundEffect.VINE_BOOM.key,
                    emojis = "🔥,😂",
                    animationStyle = StickerAnimationStyle.BOUNCE.name,
                    accentColorHex = "#25D366",
                    isPublished = true,
                    orderIndex = idx
                )
            }
        }

        if (savedStickers.size < 3) return@withContext null

        val traySourceFile = trayBytes?.let { tb ->
            runCatching {
                val tmp = File(appContext.cacheDir, "tray_import_${packId}.png")
                FileOutputStream(tmp).use { it.write(tb) }
                tmp
            }.getOrNull()
        } ?: savedStickers.firstOrNull()?.imagePath?.let(::File)

        val trayFile = renderer.generateTrayIcon(
            packId = packId,
            sourceFile = traySourceFile,
            fallbackDrawableName = ""
        )

        dao.insertPack(
            StickerPackEntity(
                id = packId,
                name = rawTitle,
                publisher = rawAuthor,
                category = "Web Import",
                description = "Imported directly from SigmaOG WA Stickers website (.wastickers pack).",
                isAnimated = false,
                isVoiced = false,
                isTrending = false,
                trendSource = "Website Import",
                trendHeatScore = 90,
                isDownloadedOffline = true,
                isUserCreated = true,
                isPublished = true,
                trayIconPath = trayFile.absolutePath,
                imageDataVersion = nextVer,
                createdAt = System.currentTimeMillis()
            )
        )
        dao.insertStickers(savedStickers)
        dao.markPackDownloaded(packId, true, trayFile.absolutePath)
        dao.getPackByIdSync(packId)
    }

    suspend fun calculateOfflineBytes(): Long = withContext(Dispatchers.IO) {
        val root = File(context.filesDir, "sticker_packs")
        if (!root.exists()) return@withContext 0L
        root.walkTopDown().filter { it.isFile }.sumOf { it.length() }
    }
}

data class AutoPackStickerItem(
    val id: String,
    val bitmap: Bitmap? = null,
    val captionTop: String,
    val captionBottom: String,
    val voiceText: String,
    val emojis: String,
    val animationStyle: StickerAnimationStyle,
    val soundEffectKey: String,
    val accentColorHex: String,
    val alreadyComposed: Boolean = false,
    val preRenderedFilePath: String? = null
)
