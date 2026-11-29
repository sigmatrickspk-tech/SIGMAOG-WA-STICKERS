package com.example.whatsapp

import android.content.ContentProvider
import android.content.ContentValues
import android.content.UriMatcher
import android.content.res.AssetFileDescriptor
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.util.Log
import com.example.BuildConfig
import com.example.data.AnimatedWebpEncoder
import com.example.data.AppDatabase
import com.example.data.AvatarStickerEngine
import com.example.data.PackWithStickers
import com.example.data.StickerAssetRenderer
import com.example.security.SecurityUtils
import java.io.File
import java.io.FileNotFoundException

/**
 * Official WhatsApp Third-Party Sticker Pack ContentProvider implementation.
 * Serves only published packs/stickers and strictly confines file resolution inside app sticker storage.
 */
class StickerContentProvider : ContentProvider() {

    companion object {
        private const val TAG = "StickerContentProvider"

        const val STICKER_PACK_IDENTIFIER_IN_QUERY = "sticker_pack_identifier"
        const val STICKER_PACK_NAME_IN_QUERY = "sticker_pack_name"
        const val STICKER_PACK_PUBLISHER_IN_QUERY = "sticker_pack_publisher"
        const val STICKER_PACK_ICON_IN_QUERY = "sticker_pack_icon"
        const val ANDROID_APP_DOWNLOAD_LINK_IN_QUERY = "android_play_store_link"
        const val IOS_APP_DOWNLOAD_LINK_IN_QUERY = "ios_app_download_link"
        const val PUBLISHER_EMAIL = "sticker_pack_publisher_email"
        const val PUBLISHER_WEBSITE = "sticker_pack_publisher_website"
        const val PRIVACY_POLICY_WEBSITE = "sticker_pack_privacy_policy_website"
        const val LICENSE_AGREEMENT_WEBSITE = "sticker_pack_license_agreement_website"
        const val IMAGE_DATA_VERSION = "image_data_version"
        const val AVOID_CACHE = "whatsapp_will_not_cache_stickers"
        const val ANIMATED_STICKER_PACK = "animated_sticker_pack"

        const val STICKER_FILE_NAME_IN_QUERY = "sticker_file_name"
        const val STICKER_FILE_EMOJI_IN_QUERY = "sticker_emoji"

        const val METADATA = "metadata"
        const val STICKERS = "stickers"
        const val STICKERS_ASSET = "stickers_asset"

        private const val METADATA_CODE = 1
        private const val METADATA_CODE_FOR_SINGLE_PACK = 2
        private const val STICKERS_CODE = 3
        private const val STICKERS_ASSET_CODE = 4

        val AUTHORITY: String
            get() = "${BuildConfig.APPLICATION_ID}.stickercontentprovider"
    }

    private val matcher = UriMatcher(UriMatcher.NO_MATCH)

    override fun onCreate(): Boolean {
        val authority = AUTHORITY
        matcher.addURI(authority, METADATA, METADATA_CODE)
        matcher.addURI(authority, "$METADATA/*", METADATA_CODE_FOR_SINGLE_PACK)
        matcher.addURI(authority, "$STICKERS/*", STICKERS_CODE)
        matcher.addURI(authority, "$STICKERS_ASSET/*/*", STICKERS_ASSET_CODE)
        return true
    }

    private fun parseVirtualVolume(rawPackId: String): Pair<String, Int?> {
        val marker = "__vol_"
        val idx = rawPackId.lastIndexOf(marker)
        if (idx <= 0) return rawPackId to null
        val vol = rawPackId.substring(idx + marker.length).toIntOrNull()
        if (vol == null || vol < 1) return rawPackId to null
        return rawPackId.substring(0, idx) to vol
    }

    override fun query(
        uri: Uri,
        projection: Array<out String>?,
        selection: String?,
        selectionArgs: Array<out String>?,
        sortOrder: String?
    ): Cursor? {
        val ctx = context ?: return null
        val dao = AppDatabase.getInstance(ctx).stickerDao()
        return when (matcher.match(uri)) {
            METADATA_CODE -> buildPackCursor(ctx, dao.getPublishedPacksSync())
            METADATA_CODE_FOR_SINGLE_PACK -> {
                val requestedId = uri.lastPathSegment ?: return null
                val (baseId, volNum) = parseVirtualVolume(requestedId)
                val pack = dao.getPackByIdSync(baseId)?.takeIf { it.pack.isPublished }
                if (pack == null) {
                    buildPackCursor(ctx, emptyList())
                } else if (volNum != null) {
                    val slice = pack.publishedStickers.drop((volNum - 1) * 30).take(30)
                    if (slice.size < 3) {
                        buildPackCursor(ctx, emptyList())
                    } else {
                        val virtualPack = pack.copy(
                            pack = pack.pack.copy(
                                id = requestedId,
                                name = "${pack.pack.name} (Part $volNum)"
                            ),
                            stickers = slice
                        )
                        buildPackCursor(ctx, listOf(virtualPack))
                    }
                } else {
                    buildPackCursor(ctx, listOf(pack))
                }
            }
            STICKERS_CODE -> {
                val requestedId = uri.lastPathSegment ?: return null
                val (baseId, volNum) = parseVirtualVolume(requestedId)
                val allStickers = dao.getPublishedStickersForPackSync(baseId)
                val stickers = if (volNum != null) {
                    allStickers.drop((volNum - 1) * 30).take(30)
                } else {
                    allStickers.take(30)
                }
                val cursor = MatrixCursor(
                    arrayOf(STICKER_FILE_NAME_IN_QUERY, STICKER_FILE_EMOJI_IN_QUERY)
                )
                stickers.forEach { sticker ->
                    cursor.addRow(arrayOf<Any>(sticker.fileName, sanitizeEmojis(sticker.emojis)))
                }
                cursor
            }
            else -> throw IllegalArgumentException("Unknown WhatsApp sticker URI: $uri")
        }
    }

    override fun openAssetFile(uri: Uri, mode: String): AssetFileDescriptor? {
        val ctx = context ?: return null
        if (matcher.match(uri) != STICKERS_ASSET_CODE) return null

        val segments = uri.pathSegments
        if (segments.size < 3) throw FileNotFoundException("Invalid sticker asset path: $uri")
        val rawPackId = segments[1]
        val fileName = segments[2]

        // Reject any path traversal characters immediately
        if (rawPackId.contains("..") || rawPackId.contains("/") || fileName.contains("..") || fileName.contains("/")) {
            throw SecurityException("Invalid sticker asset path segment.")
        }

        val (packId, _) = parseVirtualVolume(rawPackId)
        val renderer = StickerAssetRenderer(ctx)
        val storageRoot = File(ctx.filesDir, "sticker_packs")
        val packDir = renderer.getPackDir(packId)
        var file = File(packDir, fileName)
        if (!SecurityUtils.isFileConfinedToDir(packDir, file)) {
            throw SecurityException("Sticker asset path escapes confined directory.")
        }

        if (!file.exists() || file.length() == 0L) {
            val dao = AppDatabase.getInstance(ctx).stickerDao()
            val packWithStickers = dao.getPackByIdSync(packId)
            if (packWithStickers != null && packWithStickers.pack.isPublished) {
                if (fileName == "tray_icon.png") {
                    val existingTray = packWithStickers.pack.trayIconPath.takeIf { it.isNotBlank() }?.let(::File)
                    if (existingTray != null && existingTray.exists() && existingTray.length() > 0L &&
                        SecurityUtils.isFileConfinedToDir(storageRoot, existingTray)
                    ) {
                        file = existingTray
                    } else {
                        val firstStickerFile = packWithStickers.publishedStickers.firstOrNull()?.let { s ->
                            val direct = s.imagePath.takeIf { it.isNotBlank() }?.let(::File)
                                ?.takeIf { it.exists() && it.length() > 0L && SecurityUtils.isFileConfinedToDir(storageRoot, it) }
                            direct ?: renderer.getStickerFile(packId, s.fileName).also { f ->
                                if (!f.exists() || f.length() == 0L) {
                                    renderer.renderMemeStickerToWebP(
                                        s,
                                        packWithStickers.pack.isVoiced,
                                        packWithStickers.pack.isAnimated
                                    )
                                }
                            }
                        }
                        file = renderer.generateTrayIcon(packId, firstStickerFile, packWithStickers.pack.coverDrawableName)
                    }
                } else {
                    val sticker = packWithStickers.publishedStickers.firstOrNull { it.fileName == fileName }
                    if (sticker != null) {
                        val directPathFile = sticker.imagePath.takeIf { it.isNotBlank() }?.let(::File)
                        if (directPathFile != null && directPathFile.exists() && directPathFile.length() > 0L &&
                            SecurityUtils.isFileConfinedToDir(storageRoot, directPathFile)
                        ) {
                            file = directPathFile
                        } else {
                            renderer.renderMemeStickerToWebP(
                                sticker,
                                packWithStickers.pack.isVoiced,
                                packWithStickers.pack.isAnimated
                            )
                        }
                    }
                }
            }
        }

        if (!file.exists() || file.length() == 0L) {
            Log.e(TAG, "Sticker asset file missing: ${file.name}")
            throw FileNotFoundException("Sticker file not found: $fileName")
        }

        val pfd = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
        return AssetFileDescriptor(pfd, 0, file.length())
    }

    override fun getType(uri: Uri): String {
        val authority = AUTHORITY
        return when (matcher.match(uri)) {
            METADATA_CODE -> "vnd.android.cursor.dir/vnd.$authority.$METADATA"
            METADATA_CODE_FOR_SINGLE_PACK -> "vnd.android.cursor.item/vnd.$authority.$METADATA"
            STICKERS_CODE -> "vnd.android.cursor.dir/vnd.$authority.$STICKERS"
            STICKERS_ASSET_CODE -> {
                if (uri.lastPathSegment?.endsWith(".png", ignoreCase = true) == true) {
                    "image/png"
                } else {
                    "image/webp"
                }
            }
            else -> throw IllegalArgumentException("Unsupported URI: $uri")
        }
    }

    private fun buildPackCursor(ctx: android.content.Context, packs: List<PackWithStickers>): Cursor {
        val renderer = StickerAssetRenderer(ctx)
        val cursor = MatrixCursor(
            arrayOf(
                STICKER_PACK_IDENTIFIER_IN_QUERY,
                STICKER_PACK_NAME_IN_QUERY,
                STICKER_PACK_PUBLISHER_IN_QUERY,
                STICKER_PACK_ICON_IN_QUERY,
                ANDROID_APP_DOWNLOAD_LINK_IN_QUERY,
                IOS_APP_DOWNLOAD_LINK_IN_QUERY,
                PUBLISHER_EMAIL,
                PUBLISHER_WEBSITE,
                PRIVACY_POLICY_WEBSITE,
                LICENSE_AGREEMENT_WEBSITE,
                IMAGE_DATA_VERSION,
                AVOID_CACHE,
                ANIMATED_STICKER_PACK
            )
        )
        packs.filter { it.pack.isPublished && it.publishedStickers.size >= 3 }.forEach { pws ->
            val p = pws.pack
            val (baseId, _) = parseVirtualVolume(p.id)
            val hasTrueAnimatedWebp = p.isAnimated && pws.publishedStickers.firstOrNull()?.let { s ->
                val f = s.imagePath.takeIf { it.isNotBlank() }?.let(::File)
                    ?.takeIf { it.exists() }
                    ?: renderer.getStickerFile(baseId, s.fileName)
                f.exists() && AnimatedWebpEncoder.isAnimatedWebP(f)
            } == true
            val brandedPublisher = p.publisher.ifBlank { AvatarStickerEngine.PACK_PUBLISHER_BRAND }.let { pub ->
                if (pub.contains("SIGMA", ignoreCase = true) && pub.contains("SigmaOG", ignoreCase = true)) {
                    pub
                } else {
                    AvatarStickerEngine.PACK_PUBLISHER_BRAND
                }
            }
            cursor.addRow(
                arrayOf<Any>(
                    p.id,
                    p.name.ifBlank { "SigmaOG WA Stickers Pack" }.take(128),
                    brandedPublisher.take(128),
                    "tray_icon.png",
                    "",
                    "",
                    "",
                    "https://sigmaog-wa-stickers.vercel.app/",
                    "",
                    "",
                    p.imageDataVersion.ifBlank { "1" },
                    0,
                    if (hasTrueAnimatedWebp) 1 else 0
                )
            )
        }
        return cursor
    }

    private fun sanitizeEmojis(raw: String): String {
        val cleaned = raw.split(",")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .take(3)
        return if (cleaned.isEmpty()) "🔥,😎" else cleaned.joinToString(",")
    }

    override fun insert(uri: Uri, values: ContentValues?): Uri? = null
    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?): Int = 0
    override fun update(uri: Uri, values: ContentValues?, selection: String?, selectionArgs: Array<out String>?): Int = 0
}
