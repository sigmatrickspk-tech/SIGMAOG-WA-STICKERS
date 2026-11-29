package com.example.data

import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.util.Log
import com.example.audio.MemeSoundEffect
import com.example.security.SecurityUtils
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.zip.ZipInputStream

private const val TAG = "ExternalStickerSources"

data class ScrapedStickerPack(
    val sourceUrl: String,
    val packId: String,
    val title: String,
    val category: String,
    val sourceLabel: String,
    val stickerUrls: List<String>,
    val isAnimated: Boolean = false
)

data class InstalledAppStickerPack(
    val sourcePackage: String,
    val sourceAppName: String,
    val packId: String,
    val packName: String,
    val publisher: String,
    val isAnimated: Boolean,
    val stickerUris: List<Pair<Uri, String>> // (assetUri, emojis)
)

/**
 * Multi-Source WhatsApp Sticker Harvester:
 * 1. Scrapes real WhatsApp sticker packs directly from GetStickerPack (including hindi-pack-7,
 *    greetings, desi/funny, love, cute, memes) and any WhatsApp sticker share link
 *    (getstickerpack.com, sticker.ly, sigstick.com, whatsticker.online, combot.org, .wastickers).
 * 2. Scans installed third-party WhatsApp sticker apps on the user's device (Play-Policy compliant
 *    via explicit `<queries>` in AndroidManifest — no QUERY_ALL_PACKAGES) and imports accessible packs.
 * 3. Downloads stickers in parallel and returns clean transparent bitmaps with ZERO forced borders.
 */
object ExternalStickerSourcesEngine {

    private data class SeedRemotePackSource(
        val packId: String,
        val url: String,
        val fallbackTitle: String,
        val category: String,
        val sourceLabel: String
    )

    /**
     * Real public WhatsApp sticker pack catalogs across multiple categories
     * (starts with user-requested getstickerpack.com/stickers/hindi-pack-7 + greetings, desi, funny, cute, reactions).
     */
    private val curatedWebStickerPackSources: List<SeedRemotePackSource> = listOf(
        SeedRemotePackSource(
            packId = "ext_gsp_hindi_pack_7",
            url = "https://getstickerpack.com/stickers/hindi-pack-7",
            fallbackTitle = "Hindi & Desi Viral Pack",
            category = "Hindi & Desi",
            sourceLabel = "GetStickerPack"
        ),
        SeedRemotePackSource(
            packId = "ext_gsp_greetings_daily",
            url = "https://getstickerpack.com/stickers/greetings-pack",
            fallbackTitle = "General Greetings & Wishes",
            category = "Greetings",
            sourceLabel = "GetStickerPack"
        ),
        SeedRemotePackSource(
            packId = "ext_gsp_good_morning",
            url = "https://getstickerpack.com/stickers/good-morning-1",
            fallbackTitle = "Good Morning & Wishes",
            category = "Greetings",
            sourceLabel = "GetStickerPack"
        ),
        SeedRemotePackSource(
            packId = "ext_gsp_bollywood_memes",
            url = "https://getstickerpack.com/stickers/bollywood-memes",
            fallbackTitle = "Bollywood & Desi Memes",
            category = "Hindi & Desi",
            sourceLabel = "GetStickerPack"
        ),
        SeedRemotePackSource(
            packId = "ext_gsp_funny_memes",
            url = "https://getstickerpack.com/stickers/funny-memes",
            fallbackTitle = "Funny Memes Pack",
            category = "Funny Memes",
            sourceLabel = "GetStickerPack"
        ),
        SeedRemotePackSource(
            packId = "ext_gsp_cute_cats",
            url = "https://getstickerpack.com/stickers/cute-cats",
            fallbackTitle = "Cute Cats & Reactions",
            category = "Cute & Pets",
            sourceLabel = "GetStickerPack"
        ),
        SeedRemotePackSource(
            packId = "ext_gsp_love_hearts",
            url = "https://getstickerpack.com/stickers/love-stickers",
            fallbackTitle = "Love & Care Stickers",
            category = "Greetings",
            sourceLabel = "GetStickerPack"
        ),
        SeedRemotePackSource(
            packId = "ext_gsp_islamic_salam",
            url = "https://getstickerpack.com/stickers/islamic-stickers",
            fallbackTitle = "Salam & Dua Greetings",
            category = "Greetings",
            sourceLabel = "GetStickerPack"
        )
    )

    /**
     * Popular third-party WhatsApp sticker app package names & known ContentProvider authorities
     * declared in AndroidManifest `<queries>` (Play Policy compliant).
     */
    private val knownWhatsAppStickerApps: List<Triple<String, String, List<String>>> = listOf(
        Triple(
            "com.snowcorp.stickerly.android",
            "Sticker.ly",
            listOf("com.snowcorp.stickerly.android.stickercontentprovider")
        ),
        Triple(
            "com.marsvard.stickermakerforwhatsapp",
            "Sticker Maker",
            listOf("com.marsvard.stickermakerforwhatsapp.stickercontentprovider")
        ),
        Triple(
            "com.picmax.wemoji",
            "Wemoji",
            listOf("com.picmax.wemoji.stickercontentprovider")
        ),
        Triple(
            "com.stickify.stickermaker",
            "Stickify",
            listOf("com.stickify.stickermaker.stickercontentprovider")
        ),
        Triple(
            "com.dstukalov.walocalstoragestickers",
            "Personal Stickers",
            listOf("com.dstukalov.walocalstoragestickers.stickercontentprovider")
        ),
        Triple(
            "com.getstickerpack.app",
            "GetStickerPack App",
            listOf("com.getstickerpack.app.stickercontentprovider")
        ),
        Triple(
            "com.wastickerapps.stickers",
            "WAStickerApps",
            listOf("com.wastickerapps.stickers.stickercontentprovider")
        ),
        Triple(
            "com.stickerstudio.app",
            "Sticker Studio",
            listOf("com.stickerstudio.app.stickercontentprovider")
        )
    )

    /**
     * Scrapes ANY WhatsApp sticker sharing URL (GetStickerPack, Sticker.ly, SigStick,
     * WhatSticker, Combot, direct .wastickers or webpage with .webp/.png stickers)
     * and returns all discovered sticker URLs + pack title for live Admin preview or auto-import.
     */
    suspend fun fetchStickerPackFromShareUrl(
        rawUrl: String,
        overrideCategory: String = "Online Pack",
        overridePackId: String? = null
    ): Result<ScrapedStickerPack> = withContext(Dispatchers.IO) {
        val safeUrl = SecurityUtils.validateSafeHttpsUrl(rawUrl.trim())
            ?: return@withContext Result.failure(IllegalArgumentException("Enter a valid HTTPS WhatsApp sticker pack link."))

        try {
            val host = URL(safeUrl).host.lowercase()
            val sourceLabel = when {
                "getstickerpack" in host -> "GetStickerPack"
                "sticker.ly" in host -> "Sticker.ly"
                "sigstick" in host -> "SigStick"
                "whatsticker" in host -> "WhatSticker"
                "combot" in host -> "Combot"
                "t.me" in host -> "Telegram Stickers"
                else -> host.removePrefix("www.").take(24)
            }

            // If direct .wastickers zip URL, handle separately via zip extractor
            if (safeUrl.substringBefore("?").lowercase().endsWith(".wastickers")) {
                val slug = safeUrl.substringAfterLast("/").substringBefore(".").replace(Regex("[^a-zA-Z0-9_-]"), "_")
                return@withContext Result.success(
                    ScrapedStickerPack(
                        sourceUrl = safeUrl,
                        packId = overridePackId ?: "ext_zip_${slug.take(28)}",
                        title = slug.replace("_", " ").replace("-", " ").trim().ifBlank { "Imported WA Pack" },
                        category = overrideCategory,
                        sourceLabel = sourceLabel,
                        stickerUrls = listOf(safeUrl),
                        isAnimated = false
                    )
                )
            }

            // If direct image URL, return as single-item preview
            val cleanPath = safeUrl.substringBefore("?").lowercase()
            if (cleanPath.endsWith(".webp") || cleanPath.endsWith(".png") || cleanPath.endsWith(".jpg") || cleanPath.endsWith(".jpeg")) {
                return@withContext Result.success(
                    ScrapedStickerPack(
                        sourceUrl = safeUrl,
                        packId = overridePackId ?: "ext_img_${(safeUrl.hashCode().toLong() and 0xFFFFFFL).toString(16)}",
                        title = "Online Sticker Pack",
                        category = overrideCategory,
                        sourceLabel = sourceLabel,
                        stickerUrls = listOf(safeUrl)
                    )
                )
            }

            val html = httpGetText(safeUrl, connectMs = 7_000, readMs = 10_000)
                ?: return@withContext Result.failure(IllegalStateException("Could not load page from $sourceLabel. Check the link and try again."))

            val pageTitle = extractHtmlTitle(html, safeUrl)
            val discoveredUrls = extractStickerImageUrlsFromHtml(html, safeUrl)

            if (discoveredUrls.isEmpty()) {
                return@withContext Result.failure(
                    IllegalStateException("No sticker images found on that page. Try a GetStickerPack, Sticker.ly, SigStick, or direct sticker link.")
                )
            }

            val slugId = (safeUrl.hashCode().toLong() and 0xFFFFFFFFL).toString(16)
            val packId = overridePackId ?: "ext_link_$slugId"

            Result.success(
                ScrapedStickerPack(
                    sourceUrl = safeUrl,
                    packId = packId,
                    title = pageTitle,
                    category = overrideCategory,
                    sourceLabel = sourceLabel,
                    stickerUrls = discoveredUrls.take(30),
                    isAnimated = discoveredUrls.any { it.lowercase().endsWith(".gif") }
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Failed scraping sticker link $safeUrl: ${e.message}")
            Result.failure(e)
        }
    }

    /**
     * Dynamically scrapes curated GetStickerPack + public WhatsApp sticker catalogs (including
     * https://getstickerpack.com/stickers/hindi-pack-7 and trending pages discovered from
     * getstickerpack.com/stickers) in parallel and auto-imports them cleanly with ZERO border box!
     */
    suspend fun syncCuratedAndTrendingWebStickerPacks(
        repository: StickerRepository,
        maxPacksToImport: Int = 8,
        forceRefresh: Boolean = false
    ): Pair<Int, Int> = withContext(Dispatchers.IO) {
        var packsAdded = 0
        var stickersAdded = 0

        // Discover extra trending sticker pack links directly from GetStickerPack's live listing page
        val dynamicSources = mutableListOf<SeedRemotePackSource>()
        dynamicSources.addAll(curatedWebStickerPackSources)

        runCatching {
            val listingHtml = httpGetText("https://getstickerpack.com/stickers", connectMs = 5_000, readMs = 7_000)
            if (!listingHtml.isNullOrBlank()) {
                val packLinkRegex = Regex("""href=["'](https://getstickerpack\.com/stickers/[a-zA-Z0-9_-]{3,60})["']""")
                val existingUrls = dynamicSources.map { it.url.lowercase() }.toMutableSet()
                packLinkRegex.findAll(listingHtml)
                    .map { it.groupValues[1] }
                    .distinct()
                    .filter { url ->
                        val low = url.lowercase()
                        low !in existingUrls &&
                            !low.endsWith("/stickers") &&
                            !low.contains("page=") &&
                            !low.contains("category")
                    }
                    .take(6)
                    .forEach { discoveredUrl ->
                        existingUrls.add(discoveredUrl.lowercase())
                        val slug = discoveredUrl.substringAfterLast("/").take(32)
                        val niceTitle = slug.split("-", "_")
                            .filter { it.isNotBlank() }
                            .joinToString(" ") { w -> w.replaceFirstChar { it.uppercase() } }
                            .take(36)
                        val inferredCategory = inferCategoryFromText(niceTitle)
                        dynamicSources.add(
                            SeedRemotePackSource(
                                packId = "ext_gsp_${slug.replace("-", "_").take(28)}",
                                url = discoveredUrl,
                                fallbackTitle = niceTitle.ifBlank { "Trending WA Pack" },
                                category = inferredCategory,
                                sourceLabel = "GetStickerPack Live"
                            )
                        )
                    }
            }
        }.onFailure {
            Log.w(TAG, "GetStickerPack live directory discovery skipped: ${it.message}")
        }

        // Scrape pack pages in parallel (bounded concurrency = 4)
        val gate = Semaphore(4)
        val scrapedPacks = coroutineScope {
            dynamicSources.take(maxPacksToImport + 4).map { src ->
                async(Dispatchers.IO) {
                    gate.withPermit {
                        val existing = repository.getPackByIdSync(src.packId)
                        if (!forceRefresh && existing != null && existing.stickers.size >= 3) {
                            return@withPermit null
                        }
                        val scraped = fetchStickerPackFromShareUrl(
                            rawUrl = src.url,
                            overrideCategory = src.category,
                            overridePackId = src.packId
                        ).getOrNull() ?: return@withPermit null
                        if (scraped.stickerUrls.size < 3) return@withPermit null
                        scraped.copy(
                            title = scraped.title.ifBlank { src.fallbackTitle },
                            category = src.category,
                            sourceLabel = src.sourceLabel
                        )
                    }
                }
            }.awaitAll().filterNotNull()
        }

        for (pack in scrapedPacks.take(maxPacksToImport)) {
            val importedCount = importScrapedPackIntoRepository(pack, repository)
            if (importedCount >= 3) {
                packsAdded++
                stickersAdded += importedCount
            }
        }

        // Guarantee a real online Greetings pack exists even if GetStickerPack greetings URL changed
        val hasGreetingsPack = repository.getAllPacksSync().any {
            it.pack.category.equals("Greetings", ignoreCase = true) && it.stickers.size >= 3
        }
        if (!hasGreetingsPack) {
            val fallbackGreetings = buildOnlineGreetingsFallbackPack(repository)
            if (fallbackGreetings >= 3) {
                packsAdded++
                stickersAdded += fallbackGreetings
            }
        }

        packsAdded to stickersAdded
    }

    /**
     * Downloads all stickers from a [ScrapedStickerPack] in parallel and saves them cleanly
     * into Room with ZERO boundary/box borders, preserving native sticker transparency.
     */
    suspend fun importScrapedPackIntoRepository(
        pack: ScrapedStickerPack,
        repository: StickerRepository,
        maxStickers: Int = 24
    ): Int = withContext(Dispatchers.IO) {
        // Handle .wastickers zip URL directly if present
        val firstUrl = pack.stickerUrls.firstOrNull().orEmpty()
        if (firstUrl.substringBefore("?").lowercase().endsWith(".wastickers")) {
            return@withContext importRemoteWastickersZip(
                zipUrl = firstUrl,
                packId = pack.packId,
                packName = pack.title,
                category = pack.category,
                sourceLabel = pack.sourceLabel,
                repository = repository
            )
        }

        val gate = Semaphore(10)
        val downloadedBitmaps = coroutineScope {
            pack.stickerUrls.take(maxStickers).mapIndexed { idx, imgUrl ->
                async(Dispatchers.IO) {
                    gate.withPermit {
                        val bmp = downloadImageBitmap(imgUrl)
                        if (bmp != null) Triple(idx, imgUrl, bmp) else null
                    }
                }
            }.awaitAll().filterNotNull().sortedBy { it.first }
        }

        if (downloadedBitmaps.size < 3) {
            downloadedBitmaps.forEach { runCatching { it.third.recycle() } }
            return@withContext 0
        }

        val emojisForCat = when {
            pack.category.contains("Greeting", ignoreCase = true) -> "👋,✨"
            pack.category.contains("Hindi", ignoreCase = true) || pack.category.contains("Desi", ignoreCase = true) -> "😂,🔥"
            pack.category.contains("Cute", ignoreCase = true) -> "😼,❤️"
            pack.category.contains("Love", ignoreCase = true) -> "❤️,🥰"
            else -> "😂,🔥"
        }

        val items = downloadedBitmaps.mapIndexed { idx, (_, _, bmp) ->
            AutoPackStickerItem(
                id = "${pack.packId}_$idx",
                bitmap = bmp,
                captionTop = "",
                captionBottom = "",
                voiceText = "",
                emojis = emojisForCat,
                animationStyle = StickerAnimationStyle.entries[idx % StickerAnimationStyle.entries.size],
                soundEffectKey = MemeSoundEffect.entries[idx % MemeSoundEffect.entries.size].key,
                accentColorHex = "#25D366",
                alreadyComposed = false,
                cleanBorderless = true
            )
        }

        val saved = repository.upsertAutoGeneratedPack(
            packId = pack.packId,
            name = pack.title.take(44),
            publisher = AvatarStickerEngine.PACK_PUBLISHER_BRAND,
            category = pack.category,
            description = "Sourced online from ${pack.sourceLabel} (${items.size} real WhatsApp stickers) — ready for 1-click Add to WhatsApp.",
            trendSource = pack.sourceLabel,
            heatScore = 98,
            items = items,
            isAnimated = false
        )
        items.forEach { runCatching { it.bitmap?.recycle() } }
        saved
    }

    /**
     * Scans other installed WhatsApp sticker apps on the user's Android device
     * (Sticker.ly, Sticker Maker, Wemoji, Stickify, Personal Stickers, GetStickerPack, etc.)
     * using Play-Policy-compliant `<queries>` declarations and auto-imports any accessible packs!
     */
    suspend fun syncFromInstalledWhatsAppStickerApps(
        context: Context,
        repository: StickerRepository,
        maxPacksPerApp: Int = 3
    ): Pair<Int, Int> = withContext(Dispatchers.IO) {
        val discovered = discoverInstalledAppStickerPacks(context, maxPacksPerApp)
        if (discovered.isEmpty()) return@withContext 0 to 0

        var packsImported = 0
        var stickersImported = 0

        for (extPack in discovered) {
            val localPackId = "ext_app_${(extPack.sourcePackage + "_" + extPack.packId).hashCode().toLong().and(0xFFFFFFFFL).toString(16)}"
            val existing = repository.getPackByIdSync(localPackId)
            if (existing != null && existing.stickers.size >= 3) continue

            val items = mutableListOf<AutoPackStickerItem>()
            for ((idx, pair) in extPack.stickerUris.take(24).withIndex()) {
                val (assetUri, emojis) = pair
                val bmp = runCatching {
                    context.contentResolver.openInputStream(assetUri)?.use { input ->
                        BitmapFactory.decodeStream(input)
                    }
                }.getOrNull() ?: continue

                items += AutoPackStickerItem(
                    id = "${localPackId}_$idx",
                    bitmap = bmp,
                    captionTop = "",
                    captionBottom = "",
                    voiceText = "",
                    emojis = emojis.ifBlank { "😂,🔥" },
                    animationStyle = StickerAnimationStyle.BOUNCE,
                    soundEffectKey = MemeSoundEffect.VINE_BOOM.key,
                    accentColorHex = "#25D366",
                    alreadyComposed = false,
                    cleanBorderless = true
                )
            }

            if (items.size >= 3) {
                val saved = repository.upsertAutoGeneratedPack(
                    packId = localPackId,
                    name = extPack.packName.take(44),
                    publisher = AvatarStickerEngine.PACK_PUBLISHER_BRAND,
                    category = "Other WA Apps",
                    description = "Auto-sourced from ${extPack.sourceAppName} (${items.size} stickers) — ready for WhatsApp.",
                    trendSource = extPack.sourceAppName,
                    heatScore = 97,
                    items = items,
                    isAnimated = false
                )
                if (saved >= 3) {
                    packsImported++
                    stickersImported += saved
                }
            }
            items.forEach { runCatching { it.bitmap?.recycle() } }
        }

        packsImported to stickersImported
    }

    private fun discoverInstalledAppStickerPacks(
        context: Context,
        maxPacksPerApp: Int
    ): List<InstalledAppStickerPack> {
        val pm = context.packageManager
        val results = mutableListOf<InstalledAppStickerPack>()

        for ((pkg, appName, authorities) in knownWhatsAppStickerApps) {
            val installed = runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    pm.getPackageInfo(pkg, PackageManager.PackageInfoFlags.of(0))
                } else {
                    @Suppress("DEPRECATION")
                    pm.getPackageInfo(pkg, 0)
                }
                true
            }.getOrDefault(false)
            if (!installed) continue

            // Discover any exported sticker provider authority for this installed app
            val resolvedAuthorities = mutableSetOf<String>()
            resolvedAuthorities.addAll(authorities)
            runCatching {
                val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    pm.getPackageInfo(pkg, PackageManager.PackageInfoFlags.of(PackageManager.GET_PROVIDERS.toLong()))
                } else {
                    @Suppress("DEPRECATION")
                    pm.getPackageInfo(pkg, PackageManager.GET_PROVIDERS)
                }
                info.providers?.forEach { provider ->
                    val auth = provider.authority.orEmpty()
                    if (auth.contains("sticker", ignoreCase = true) && provider.exported) {
                        resolvedAuthorities.add(auth)
                    }
                }
            }

            for (authority in resolvedAuthorities) {
                runCatching {
                    val metadataUri = Uri.parse("content://$authority/metadata")
                    context.contentResolver.query(metadataUri, null, null, null, null)?.use { cursor ->
                        val idCol = cursor.getColumnIndex("sticker_pack_identifier")
                        val nameCol = cursor.getColumnIndex("sticker_pack_name")
                        val pubCol = cursor.getColumnIndex("sticker_pack_publisher")
                        val animCol = cursor.getColumnIndex("animated_sticker_pack")
                        var taken = 0
                        while (cursor.moveToNext() && taken < maxPacksPerApp) {
                            if (idCol < 0 || nameCol < 0) continue
                            val pId = cursor.getString(idCol)?.trim().orEmpty()
                            val pName = cursor.getString(nameCol)?.trim().orEmpty()
                            if (pId.isBlank() || pName.isBlank()) continue
                            val pub = if (pubCol >= 0) cursor.getString(pubCol).orEmpty() else appName
                            val isAnim = animCol >= 0 && cursor.getInt(animCol) == 1

                            val stickersUri = Uri.parse("content://$authority/stickers/$pId")
                            val assets = mutableListOf<Pair<Uri, String>>()
                            context.contentResolver.query(stickersUri, null, null, null, null)?.use { sc ->
                                val fileCol = sc.getColumnIndex("sticker_file_name")
                                val emojiCol = sc.getColumnIndex("sticker_emoji")
                                while (sc.moveToNext() && assets.size < 24) {
                                    if (fileCol < 0) continue
                                    val fileName = sc.getString(fileCol)?.trim().orEmpty()
                                    if (fileName.isBlank()) continue
                                    val emojis = if (emojiCol >= 0) sc.getString(emojiCol).orEmpty() else "😂,🔥"
                                    val assetUri = Uri.parse("content://$authority/stickers_asset/$pId/$fileName")
                                    assets.add(assetUri to emojis)
                                }
                            }
                            if (assets.size >= 3) {
                                results.add(
                                    InstalledAppStickerPack(
                                        sourcePackage = pkg,
                                        sourceAppName = appName,
                                        packId = pId,
                                        packName = pName,
                                        publisher = pub,
                                        isAnimated = isAnim,
                                        stickerUris = assets
                                    )
                                )
                                taken++
                            }
                        }
                    }
                }.onFailure { err ->
                    // Providers guarded by WhatsApp-only signature permission will throw SecurityException — skip quietly
                    Log.d(TAG, "Provider $authority on $pkg not externally readable: ${err.message}")
                }
            }
        }
        return results
    }

    private suspend fun importRemoteWastickersZip(
        zipUrl: String,
        packId: String,
        packName: String,
        category: String,
        sourceLabel: String,
        repository: StickerRepository
    ): Int {
        val bytes = downloadRawBytes(zipUrl, maxBytes = 12 * 1024 * 1024) ?: return 0
        val items = mutableListOf<AutoPackStickerItem>()
        var discoveredTitle = packName
        runCatching {
            ZipInputStream(ByteArrayInputStream(bytes)).use { zis ->
                var entry = zis.nextEntry
                var idx = 0
                while (entry != null && items.size < 30) {
                    val name = entry.name.substringAfterLast("/").lowercase()
                    if (!entry.isDirectory) {
                        if (name == "title.txt") {
                            val txt = zis.readBytes().toString(Charsets.UTF_8).trim()
                            if (txt.isNotBlank()) discoveredTitle = txt.take(44)
                        } else if ((name.endsWith(".webp") || name.endsWith(".png") || name.endsWith(".jpg")) && !name.contains("tray")) {
                            val imgBytes = zis.readBytes()
                            val bmp = BitmapFactory.decodeByteArray(imgBytes, 0, imgBytes.size)
                            if (bmp != null) {
                                items += AutoPackStickerItem(
                                    id = "${packId}_$idx",
                                    bitmap = bmp,
                                    captionTop = "",
                                    captionBottom = "",
                                    voiceText = "",
                                    emojis = "🔥,😂",
                                    animationStyle = StickerAnimationStyle.BOUNCE,
                                    soundEffectKey = MemeSoundEffect.VINE_BOOM.key,
                                    accentColorHex = "#25D366",
                                    alreadyComposed = false,
                                    cleanBorderless = true
                                )
                                idx++
                            }
                        }
                    }
                    zis.closeEntry()
                    entry = zis.nextEntry
                }
            }
        }
        if (items.size < 3) {
            items.forEach { runCatching { it.bitmap?.recycle() } }
            return 0
        }
        val saved = repository.upsertAutoGeneratedPack(
            packId = packId,
            name = discoveredTitle.take(44),
            publisher = AvatarStickerEngine.PACK_PUBLISHER_BRAND,
            category = category,
            description = "Imported .wastickers pack from $sourceLabel (${items.size} stickers) — ready for WhatsApp.",
            trendSource = sourceLabel,
            heatScore = 98,
            items = items,
            isAnimated = false
        )
        items.forEach { runCatching { it.bitmap?.recycle() } }
        return saved
    }

    /**
     * Real online Greetings fallback using Memegen / Nekos live greeting images if GetStickerPack
     * greetings endpoints are temporarily unreachable, so the top Greetings pack is ALWAYS real online art.
     */
    private suspend fun buildOnlineGreetingsFallbackPack(repository: StickerRepository): Int {
        val greetingSpecs = listOf(
            Triple("https://api.memegen.link/images/wholesome/ASSALAMUALAIKUM/JUMMA_MUBARAK.png", "ASSALAMUALAIKUM", "🤲,✨"),
            Triple("https://api.memegen.link/images/nice/GOOD_MORNING/HAVE_A_BLESSED_DAY.png", "GOOD MORNING", "☀️,😊"),
            Triple("https://api.memegen.link/images/drake/BAD_VIBES/GOOD_NIGHT_SWEET_DREAMS.png", "GOOD NIGHT", "🌙,✨"),
            Triple("https://api.memegen.link/images/doge/THANK_YOU/JAZAKALLAH_BRO.png", "THANK YOU", "🙏,❤️"),
            Triple("https://api.memegen.link/images/success/HAPPY_BIRTHDAY/PARTY_HARD.png", "HAPPY BIRTHDAY", "🎂,🎉"),
            Triple("https://api.memegen.link/images/kermit/WALAIKUM_ASSALAM/KAISE_HO_BRO.png", "WALAIKUM ASSALAM", "👋,❤️")
        )
        val gate = Semaphore(4)
        val bitmaps = coroutineScope {
            greetingSpecs.mapIndexed { idx, (url, caption, emojis) ->
                async(Dispatchers.IO) {
                    gate.withPermit {
                        val bmp = downloadImageBitmap(url)
                        if (bmp != null) Triple(idx, emojis, bmp) else null
                    }
                }
            }.awaitAll().filterNotNull().sortedBy { it.first }
        }
        if (bitmaps.size < 3) {
            bitmaps.forEach { runCatching { it.third.recycle() } }
            return 0
        }
        val packId = "ext_online_greetings_top"
        val items = bitmaps.mapIndexed { idx, (_, emojis, bmp) ->
            AutoPackStickerItem(
                id = "${packId}_$idx",
                bitmap = bmp,
                captionTop = "",
                captionBottom = "",
                voiceText = "",
                emojis = emojis,
                animationStyle = StickerAnimationStyle.BOUNCE,
                soundEffectKey = MemeSoundEffect.CHAI_CHIME.key,
                accentColorHex = "#25D366",
                alreadyComposed = false,
                cleanBorderless = true
            )
        }
        val saved = repository.upsertAutoGeneratedPack(
            packId = packId,
            name = "General Greetings & Wishes",
            publisher = AvatarStickerEngine.PACK_PUBLISHER_BRAND,
            category = "Greetings",
            description = "Online General Greetings, Salam, Good Morning, Good Night & Wishes stickers — ready for WhatsApp.",
            trendSource = "Online Greetings Source",
            heatScore = 100,
            items = items,
            isAnimated = false
        )
        items.forEach { runCatching { it.bitmap?.recycle() } }
        return saved
    }

    private fun extractHtmlTitle(html: String, fallbackUrl: String): String {
        val h1Match = Regex("""<h1[^>]*>(.*?)</h1>""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
            .find(html)?.groupValues?.getOrNull(1)
            ?.replace(Regex("<[^>]+>"), "")
            ?.replace("&amp;", "&")
            ?.replace("&#039;", "'")
            ?.replace("&quot;", "\"")
            ?.trim()
            .orEmpty()

        val titleMatch = Regex("""<title[^>]*>(.*?)</title>""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
            .find(html)?.groupValues?.getOrNull(1)
            ?.replace("&amp;", "&")
            ?.replace("&#039;", "'")
            ?.substringBefore("|")
            ?.substringBefore(" - GetStickerPack")
            ?.substringBefore(" - Sticker.ly")
            ?.trim()
            .orEmpty()

        val slugFallback = fallbackUrl.substringAfterLast("/")
            .substringBefore("?")
            .split("-", "_")
            .filter { it.isNotBlank() }
            .joinToString(" ") { w -> w.replaceFirstChar { it.uppercase() } }

        return listOf(h1Match, titleMatch, slugFallback, "WhatsApp Sticker Pack")
            .first { it.isNotBlank() && !it.equals("getstickerpack", ignoreCase = true) }
            .take(44)
    }

    private fun extractStickerImageUrlsFromHtml(html: String, baseUrl: String): List<String> {
        val found = LinkedHashSet<String>()

        // 1. Prioritize GetStickerPack & CDN direct sticker URLs (data-src-large, data-src, src)
        val attrPatterns = listOf(
            Regex("""data-src-large=["']([^"']+)["']""", RegexOption.IGNORE_CASE),
            Regex("""data-src=["']([^"']+)["']""", RegexOption.IGNORE_CASE),
            Regex("""src=["']([^"']+\.(?:webp|png|jpg|jpeg|gif)(?:\?[^"']*)?)["']""", RegexOption.IGNORE_CASE),
            Regex("""https://cdn\.getstickerpack\.com/storage/uploads/sticker-pack/[^\s"'<>]+""", RegexOption.IGNORE_CASE),
            Regex("""https://stickerly\.pstatic\.net/sticker_pack/[^\s"'<>]+\.(?:webp|png|gif)""", RegexOption.IGNORE_CASE),
            Regex("""https://[^\s"'<>]+\.webp(?:\?[^\s"'<>]*)?""", RegexOption.IGNORE_CASE)
        )

        val base = runCatching { URL(baseUrl) }.getOrNull()
        for (pattern in attrPatterns) {
            pattern.findAll(html).forEach { match ->
                val raw = (match.groupValues.getOrNull(1)?.takeIf { it.isNotBlank() } ?: match.value)
                    .replace("&amp;", "&")
                    .trim()
                val resolved = resolveUrl(raw, base) ?: return@forEach
                val safe = SecurityUtils.validateSafeHttpsUrl(resolved) ?: return@forEach
                if (isLikelyStickerImageUrl(safe)) {
                    found.add(safe)
                }
            }
        }

        // Prefer GetStickerPack CDN stickers if present (filters out site logos/icons automatically)
        val gspStickers = found.filter {
            it.contains("sticker-pack/", ignoreCase = true) && !it.contains("tray", ignoreCase = true)
        }
        if (gspStickers.size >= 3) {
            return gspStickers
        }

        val stickerlyStickers = found.filter {
            it.contains("stickerly.pstatic.net/sticker_pack", ignoreCase = true)
        }
        if (stickerlyStickers.size >= 3) {
            return stickerlyStickers
        }

        return found.toList()
    }

    private fun resolveUrl(raw: String, base: URL?): String? {
        if (raw.isBlank() || raw.startsWith("data:", ignoreCase = true)) return null
        return when {
            raw.startsWith("https://", ignoreCase = true) -> raw
            raw.startsWith("http://", ignoreCase = true) -> "https://" + raw.removePrefix("http://")
            raw.startsWith("//") -> "https:$raw"
            raw.startsWith("/") && base != null -> "https://${base.host}$raw"
            else -> null
        }
    }

    private fun isLikelyStickerImageUrl(url: String): Boolean {
        val low = url.lowercase()
        val path = low.substringBefore("?")
        val isImg = path.endsWith(".webp") || path.endsWith(".png") || path.endsWith(".jpg") || path.endsWith(".jpeg") || path.endsWith(".gif")
        if (!isImg) return false
        val junkKeywords = listOf(
            "favicon", "logo", "apple-touch", "avatar-default", "google-play", "app-store",
            "badge", "banner-ad", "icon-192", "icon-512", "placeholder", "spinner", "loading",
            "facebook", "twitter", "instagram", "whatsapp-icon", "/assets/images/logo", "tray_"
        )
        return junkKeywords.none { it in low }
    }

    private fun inferCategoryFromText(text: String): String {
        val t = text.lowercase()
        return when {
            "greet" in t || "morning" in t || "night" in t || "salam" in t || "eid" in t || "wish" in t || "love" in t -> "Greetings"
            "hindi" in t || "desi" in t || "bolly" in t || "urdu" in t || "pak" in t || "indian" in t -> "Hindi & Desi"
            "cat" in t || "dog" in t || "cute" in t || "pet" in t || "panda" in t -> "Cute & Pets"
            "anime" in t || "chibi" in t || "naruto" in t || "goku" in t -> "Anime & Gaming"
            else -> "Funny Memes"
        }
    }

    suspend fun downloadImageBitmap(imageUrl: String): Bitmap? = withContext(Dispatchers.IO) {
        val bytes = downloadRawBytes(imageUrl, maxBytes = 4 * 1024 * 1024) ?: return@withContext null
        runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
            var sampleSize = 1
            val maxDim = maxOf(bounds.outWidth, bounds.outHeight)
            while (maxDim > 0 && maxDim / sampleSize > 768) {
                sampleSize *= 2
            }
            val opts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
        }.getOrNull()
    }

    private fun downloadRawBytes(imageUrl: String, maxBytes: Int): ByteArray? {
        val safeUrl = SecurityUtils.validateSafeHttpsUrl(imageUrl) ?: return null
        val startMs = System.currentTimeMillis()
        var statusCode = 0
        var failReason: String? = null
        val result = runCatching {
            val conn = (URL(safeUrl).openConnection() as HttpURLConnection).apply {
                connectTimeout = 3_500
                readTimeout = 5_000
                instanceFollowRedirects = true
                setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/128.0.0.0 Mobile Safari/537.36")
                setRequestProperty("Accept", "image/webp,image/png,image/*,*/*;q=0.8")
            }
            try {
                statusCode = conn.responseCode
                if (statusCode in 200..299) {
                    val out = ByteArrayOutputStream()
                    val buf = ByteArray(16384)
                    var total = 0
                    conn.inputStream.use { input ->
                        while (true) {
                            val r = input.read(buf)
                            if (r <= 0) break
                            total += r
                            if (total > maxBytes) {
                                failReason = "Exceeded max size"
                                return@runCatching null
                            }
                            out.write(buf, 0, r)
                        }
                    }
                    out.toByteArray().takeIf { it.isNotEmpty() }
                } else {
                    failReason = "HTTP $statusCode"
                    null
                }
            } finally {
                conn.disconnect()
            }
        }.onFailure { err ->
            failReason = err.localizedMessage ?: err.javaClass.simpleName
        }.getOrNull()

        DownloadPerformanceMonitor.recordAttempt(
            sourceTag = "Web Pack Sticker",
            url = safeUrl,
            latencyMs = System.currentTimeMillis() - startMs,
            succeeded = result != null,
            httpCode = statusCode,
            bytes = result?.size?.toLong() ?: 0L,
            errorMessage = if (result != null) null else failReason
        )
        return result
    }

    private fun httpGetText(urlString: String, connectMs: Int = 4_500, readMs: Int = 6_000): String? {
        val safeUrl = SecurityUtils.validateSafeHttpsUrl(urlString) ?: return null
        val startMs = System.currentTimeMillis()
        var statusCode = 0
        val conn = (URL(safeUrl).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = connectMs
            readTimeout = readMs
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/128.0.0.0 Mobile Safari/537.36")
            setRequestProperty("Accept", "text/html,application/xhtml+xml,application/json,*/*;q=0.8")
            setRequestProperty("Accept-Language", "en-US,en;q=0.9")
        }
        return try {
            statusCode = conn.responseCode
            val text = if (statusCode in 200..299) {
                val sb = StringBuilder()
                conn.inputStream.bufferedReader(Charsets.UTF_8).use { reader ->
                    val buf = CharArray(4096)
                    var total = 0
                    while (true) {
                        val n = reader.read(buf)
                        if (n <= 0) break
                        total += n
                        if (total > 750_000) break
                        sb.append(buf, 0, n)
                    }
                }
                sb.toString()
            } else null
            DownloadPerformanceMonitor.recordAttempt(
                sourceTag = "Pack Directory Scrape",
                url = safeUrl,
                latencyMs = System.currentTimeMillis() - startMs,
                succeeded = text != null,
                httpCode = statusCode,
                bytes = text?.length?.toLong() ?: 0L,
                errorMessage = if (text != null) null else "HTTP $statusCode"
            )
            text
        } catch (e: Exception) {
            DownloadPerformanceMonitor.recordAttempt(
                sourceTag = "Pack Directory Scrape",
                url = safeUrl,
                latencyMs = System.currentTimeMillis() - startMs,
                succeeded = false,
                httpCode = statusCode,
                errorMessage = e.localizedMessage ?: e.javaClass.simpleName
            )
            throw e
        } finally {
            conn.disconnect()
        }
    }
}
