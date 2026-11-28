package com.example.data

import android.content.Context
import android.graphics.Bitmap
import com.example.ai.DiscoveredTrendPack
import com.example.audio.MemeSoundEffect
import com.example.audio.MemeSoundboardEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

class StickerRepository(private val context: Context) {

    private val database = AppDatabase.getInstance(context)
    private val dao = database.stickerDao()
    private val bannerDao = database.adBannerDao()
    private val supportDao = database.supportTicketDao()
    val renderer = StickerAssetRenderer(context)
    private val soundboard = MemeSoundboardEngine(context)

    val allPacks: Flow<List<PackWithStickers>> = dao.observeAllPacks()
    val allBanners: Flow<List<AdBannerEntity>> = bannerDao.observeAllBanners()
    val activeBanners: Flow<List<AdBannerEntity>> = bannerDao.observeActiveBanners()
    val supportTickets: Flow<List<SupportTicketEntity>> = supportDao.observeAllTickets()

    fun observePack(packId: String): Flow<PackWithStickers?> = dao.observePackById(packId)

    suspend fun ensureSeeded() = withContext(Dispatchers.IO) {
        // Generate real offline WAV meme sound effects once
        soundboard.ensureAllSoundEffects()

        if (dao.getPackCount() == 0) {
            val seedData = SeedPacksCatalog.buildSeedPacks()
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
            // Self-heal any missing or evicted sticker WebP files so previews never render blank
            val existingPacks = dao.getAllPacksSync()
            for (packWithStickers in existingPacks) {
                val pack = packWithStickers.pack
                var firstValidFile: File? = null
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
                    } else if (firstValidFile == null) {
                        firstValidFile = currentFile
                    }
                }
                val trayFile = pack.trayIconPath.takeIf { it.isNotBlank() }?.let(::File)
                if (trayFile == null || !trayFile.exists() || trayFile.length() == 0L) {
                    val repairedTray = renderer.generateTrayIcon(
                        packId = pack.id,
                        sourceFile = firstValidFile,
                        fallbackDrawableName = pack.coverDrawableName
                    )
                    dao.markPackDownloaded(pack.id, pack.isDownloadedOffline, repairedTray.absolutePath)
                }
            }
        }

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
                renderer.renderMemeStickerToWebP(
                    sticker = sticker,
                    isVoiced = packWithStickers.pack.isVoiced,
                    isAnimated = packWithStickers.pack.isAnimated
                )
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
        publisher: String = "My SigmaOG Pack",
        description: String = "Custom AI & Photo voiced sticker pack",
        isVoiced: Boolean = true,
        isAnimated: Boolean = true,
        isUserCreated: Boolean = true,
        isPublished: Boolean = true,
        category: String = "My Studio"
    ): StickerPackEntity = withContext(Dispatchers.IO) {
        val packId = "pack_${UUID.randomUUID().toString().take(8)}"
        val pack = StickerPackEntity(
            id = packId,
            name = name.trim().ifBlank { "My Custom Pack" },
            publisher = publisher.trim().ifBlank { "SigmaOG Creator" },
            category = category.trim().ifBlank { "Real Memes" },
            description = description.trim().ifBlank { "Voiced & Animated Sticker Pack" },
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
                    name = "Live Internet Memes",
                    publisher = "SigmaOG Real Feed",
                    category = "Real Memes",
                    description = "Real trending internet meme photos saved offline with real meme audio & animations.",
                    isAnimated = true,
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
                    name = trend.packName.take(28),
                    publisher = "SigmaOG Trend Radar",
                    category = trend.category,
                    description = trend.description,
                    isAnimated = true,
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

    suspend fun submitSupportTicket(
        userName: String,
        category: String,
        subject: String,
        message: String
    ) = withContext(Dispatchers.IO) {
        supportDao.insertTicket(
            SupportTicketEntity(
                id = "tkt_${UUID.randomUUID().toString().take(8)}",
                userName = userName.trim().ifBlank { "SigmaOG User" },
                category = category.trim().ifBlank { "General" },
                subject = subject.trim(),
                message = message.trim(),
                status = TicketStatus.OPEN.name,
                createdAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun replyToSupportTicket(
        ticketId: String,
        reply: String,
        status: TicketStatus
    ) = withContext(Dispatchers.IO) {
        supportDao.replyToTicket(ticketId, reply.trim(), status.name)
    }

    suspend fun deleteSupportTicket(ticketId: String) = withContext(Dispatchers.IO) {
        supportDao.deleteTicketById(ticketId)
    }

    suspend fun calculateOfflineBytes(): Long = withContext(Dispatchers.IO) {
        val root = File(context.filesDir, "sticker_packs")
        if (!root.exists()) return@withContext 0L
        root.walkTopDown().filter { it.isFile }.sumOf { it.length() }
    }
}
