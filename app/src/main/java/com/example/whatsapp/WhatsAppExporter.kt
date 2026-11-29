package com.example.whatsapp

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.core.content.FileProvider
import com.example.BuildConfig
import com.example.data.PackWithStickers
import com.example.data.StickerEntity
import java.io.File

sealed interface WhatsAppPreparedExport {
    data class Ready(val intent: Intent, val targetPackage: String?) : WhatsAppPreparedExport
    data class NeedMoreStickers(val currentCount: Int) : WhatsAppPreparedExport
    data object WhatsAppNotInstalled : WhatsAppPreparedExport
}

sealed interface WhatsAppExportResult {
    data class Launched(val packageName: String) : WhatsAppExportResult
    data class NeedMoreStickers(val currentCount: Int) : WhatsAppExportResult
    data class WhatsAppNotInstalled(val fallbackShared: Boolean) : WhatsAppExportResult
    data class Failed(val message: String) : WhatsAppExportResult
}

object WhatsAppExporter {
    const val ACTION_ENABLE_STICKER_PACK = "com.whatsapp.intent.action.ENABLE_STICKER_PACK"
    const val EXTRA_STICKER_PACK_ID = "sticker_pack_id"
    const val EXTRA_STICKER_PACK_AUTHORITY = "sticker_pack_authority"
    const val EXTRA_STICKER_PACK_NAME = "sticker_pack_name"
    const val EXTRA_VALIDATION_ERROR = "validation_error"

    const val WEB_BASE_URL = "https://sigmaog-wa-stickers.vercel.app"
    const val APP_PACK_SCHEME = "sigmaog"

    private const val WHATSAPP_CONSUMER = "com.whatsapp"
    private const val WHATSAPP_BUSINESS = "com.whatsapp.w4b"

    /**
     * Builds the canonical shareable online link for any SigmaOG WhatsApp sticker pack.
     * Opening this URL in a browser opens the pack preview on the live website, and opening it
     * on Android devices with SigmaOG installed can deep-link straight to the pack inside the app.
     */
    fun buildPackOnlineUrl(packId: String): String {
        val cleanId = packId.trim().ifBlank { "pack_real_desi_memes" }
        return "$WEB_BASE_URL/?pack=${Uri.encode(cleanId)}"
    }

    fun copyPackOnlineLink(context: Context, pack: PackWithStickers): String {
        val url = buildPackOnlineUrl(pack.pack.id)
        runCatching {
            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            cm?.setPrimaryClip(ClipData.newPlainText("${pack.pack.name} Sticker Pack Link", url))
        }
        return url
    }

    fun sharePackOnlineLink(context: Context, pack: PackWithStickers): Boolean {
        val url = buildPackOnlineUrl(pack.pack.id)
        val count = pack.publishedStickers.size.coerceAtLeast(pack.stickers.size)
        val shareText = "Get the '${pack.pack.name}' WhatsApp Sticker Pack ($count stickers) online on SigmaOG WA Stickers:\n$url"
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "${pack.pack.name} — WhatsApp Sticker Pack")
            putExtra(Intent.EXTRA_TEXT, shareText)
        }
        return runCatching {
            val chooser = Intent.createChooser(intent, "Share WhatsApp Sticker Pack Link").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
            true
        }.getOrDefault(false)
    }

    /**
     * Builds the official WhatsApp ENABLE_STICKER_PACK Intent.
     * IMPORTANT: Do NOT attach FLAG_ACTIVITY_NEW_TASK here — WhatsApp's AddThirdPartyStickerPackActivity
     * verifies getCallingPackage() via startActivityForResult() from the foreground Activity and silently
     * closes without showing any UI if launched with FLAG_ACTIVITY_NEW_TASK.
     */
    fun buildAddToWhatsAppIntent(pack: PackWithStickers, targetPackage: String? = null): Intent {
        return Intent(ACTION_ENABLE_STICKER_PACK).apply {
            putExtra(EXTRA_STICKER_PACK_ID, pack.pack.id)
            putExtra(EXTRA_STICKER_PACK_AUTHORITY, StickerContentProvider.AUTHORITY)
            putExtra(EXTRA_STICKER_PACK_NAME, pack.pack.name)
            if (!targetPackage.isNullOrBlank()) {
                setPackage(targetPackage)
            }
        }
    }

    fun findInstalledWhatsAppPackages(context: Context): List<String> {
        val pm = context.packageManager
        val matched = linkedSetOf<String>()

        // 1. Query activities that explicitly handle ENABLE_STICKER_PACK
        runCatching {
            val probe = Intent(ACTION_ENABLE_STICKER_PACK)
            val activities = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.queryIntentActivities(
                    probe,
                    PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_DEFAULT_ONLY.toLong())
                )
            } else {
                @Suppress("DEPRECATION")
                pm.queryIntentActivities(probe, PackageManager.MATCH_DEFAULT_ONLY)
            }
            activities.forEach { info ->
                val pkg = info.activityInfo?.packageName
                if (!pkg.isNullOrBlank()) matched.add(pkg)
            }
        }

        // 2. Also verify consumer & business WhatsApp packages directly via PackageManager
        for (pkg in listOf(WHATSAPP_CONSUMER, WHATSAPP_BUSINESS)) {
            val installed = runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    pm.getPackageInfo(pkg, PackageManager.PackageInfoFlags.of(0))
                } else {
                    @Suppress("DEPRECATION")
                    pm.getPackageInfo(pkg, 0)
                }
                true
            }.getOrDefault(false)
            if (installed) matched.add(pkg)
        }
        return matched.toList()
    }

    fun findInstalledWhatsAppPackage(context: Context): String? {
        val packages = findInstalledWhatsAppPackages(context)
        return when {
            WHATSAPP_CONSUMER in packages -> WHATSAPP_CONSUMER
            WHATSAPP_BUSINESS in packages -> WHATSAPP_BUSINESS
            else -> packages.firstOrNull()
        }
    }

    /**
     * Prepares the official WhatsApp startActivityForResult Intent for the foreground Activity.
     * When both WhatsApp and WhatsApp Business are installed (or on devices with dual/cloned WhatsApp
     * where package queries may be restricted), leaves targetPackage null so Android dispatches directly
     * to any installed WhatsApp sticker importer without ever falling back to photo-sharing.
     */
    fun preparePackExport(context: Context, pack: PackWithStickers): WhatsAppPreparedExport {
        val validStickers = pack.publishedStickers
        if (validStickers.size < 3) {
            return WhatsAppPreparedExport.NeedMoreStickers(validStickers.size)
        }

        val packages = findInstalledWhatsAppPackages(context)
        val targetPkg = if (packages.size == 1) packages.first() else null
        val intent = buildAddToWhatsAppIntent(pack, targetPkg)
        return WhatsAppPreparedExport.Ready(intent = intent, targetPackage = targetPkg)
    }

    /**
     * Prepares a 30-sticker WhatsApp export volume (1-indexed) for large packs such as
     * All Stickers Mega Pack (`pack_all_stickers_master__vol_1`, `__vol_2`, ...).
     */
    fun prepareMasterPackVolumeExport(
        context: Context,
        pack: PackWithStickers,
        volumeIndex: Int
    ): WhatsAppPreparedExport {
        val safeVol = volumeIndex.coerceAtLeast(1)
        val slice = pack.publishedStickers.drop((safeVol - 1) * 30).take(30)
        if (slice.size < 3) {
            return WhatsAppPreparedExport.NeedMoreStickers(slice.size)
        }
        val packages = findInstalledWhatsAppPackages(context)
        val targetPkg = if (packages.size == 1) packages.first() else null
        val intent = Intent(ACTION_ENABLE_STICKER_PACK).apply {
            putExtra(EXTRA_STICKER_PACK_ID, "${pack.pack.id}__vol_$safeVol")
            putExtra(EXTRA_STICKER_PACK_AUTHORITY, StickerContentProvider.AUTHORITY)
            putExtra(EXTRA_STICKER_PACK_NAME, "${pack.pack.name} (Part $safeVol)")
            if (!targetPkg.isNullOrBlank()) {
                setPackage(targetPkg)
            }
        }
        return WhatsAppPreparedExport.Ready(intent = intent, targetPackage = targetPkg)
    }

    fun exportPackToWhatsApp(context: Context, pack: PackWithStickers): WhatsAppExportResult {
        return when (val prepared = preparePackExport(context, pack)) {
            is WhatsAppPreparedExport.NeedMoreStickers ->
                WhatsAppExportResult.NeedMoreStickers(prepared.currentCount)
            is WhatsAppPreparedExport.WhatsAppNotInstalled ->
                WhatsAppExportResult.WhatsAppNotInstalled(fallbackShared = false)
            is WhatsAppPreparedExport.Ready -> {
                try {
                    val launchIntent = Intent(prepared.intent)
                    if (context !is android.app.Activity) {
                        launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    context.startActivity(launchIntent)
                    WhatsAppExportResult.Launched(prepared.targetPackage ?: WHATSAPP_CONSUMER)
                } catch (e: ActivityNotFoundException) {
                    WhatsAppExportResult.WhatsAppNotInstalled(fallbackShared = false)
                } catch (e: Exception) {
                    WhatsAppExportResult.Failed(e.localizedMessage ?: "Could not open WhatsApp.")
                }
            }
        }
    }

    /**
     * Converts a WebP sticker into a crisp transparent PNG in the FileProvider cache directory
     * so messaging apps that prefer PNG (Instagram, Messenger, Snapchat, SMS/MMS, Discord) can
     * import the sticker image directly via Android's native Share Sheet.
     */
    private fun prepareMessagingShareImage(context: Context, sourceFile: File): Pair<File, String> {
        val ext = sourceFile.extension.lowercase()
        if (ext == "png") return sourceFile to "image/png"
        if (ext == "jpg" || ext == "jpeg") return sourceFile to "image/jpeg"
        if (ext == "gif") return sourceFile to "image/gif"

        val converted = runCatching {
            val bitmap = android.graphics.BitmapFactory.decodeFile(sourceFile.absolutePath) ?: return@runCatching null
            val shareDir = File(context.cacheDir, "shared").apply { mkdirs() }
            val safeName = sourceFile.nameWithoutExtension.replace(Regex("[^A-Za-z0-9_-]"), "_").take(40)
            val pngOut = File(shareDir, "${safeName}_share.png")
            java.io.FileOutputStream(pngOut).use { fos ->
                bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, fos)
            }
            bitmap.recycle()
            if (pngOut.exists() && pngOut.length() > 0L) pngOut else null
        }.getOrNull()

        return if (converted != null) {
            converted to "image/png"
        } else {
            sourceFile to "image/webp"
        }
    }

    private fun grantUriPermissionToShareTargets(context: Context, intent: Intent, uri: android.net.Uri) {
        runCatching {
            val pm = context.packageManager
            val resolveInfos = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_DEFAULT_ONLY.toLong()))
            } else {
                @Suppress("DEPRECATION")
                pm.queryIntentActivities(intent, PackageManager.MATCH_DEFAULT_ONLY)
            }
            for (info in resolveInfos) {
                val pkg = info.activityInfo?.packageName ?: continue
                context.grantUriPermission(pkg, uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        }
    }

    fun shareSingleSticker(
        context: Context,
        sticker: StickerEntity,
        includeVoiceClip: Boolean = false,
        resolvedFile: File? = null,
        resolvedAudioFile: File? = null
    ): Boolean {
        val stickerFile = resolvedFile ?: File(sticker.imagePath)
        if (!stickerFile.exists() || stickerFile.length() == 0L) return false

        val authority = "${BuildConfig.APPLICATION_ID}.fileprovider"
        val (exportFile, mimeType) = prepareMessagingShareImage(context, stickerFile)
        val imageUri = FileProvider.getUriForFile(context, authority, exportFile)

        val voiceFile = if (includeVoiceClip) {
            resolvedAudioFile?.takeIf { it.exists() && it.length() > 0L }
                ?: sticker.voiceAudioPath.takeIf { it.isNotBlank() }?.let(::File)
                    ?.takeIf { it.exists() && it.length() > 0L }
        } else null

        val stickerTitle = sticker.captionTop.ifBlank { "SigmaOG Sticker" }
        val captionText = buildString {
            append(sticker.captionTop)
            if (sticker.captionBottom.isNotBlank()) {
                append(" ")
                append(sticker.captionBottom)
            }
            append(" — made by SIGMA OG 1 • SigmaOG WA Stickers")
        }.trim()

        val shareIntent = if (voiceFile != null) {
            val audioUri = FileProvider.getUriForFile(context, authority, voiceFile)
            Intent(Intent.ACTION_SEND_MULTIPLE).apply {
                type = "*/*"
                putParcelableArrayListExtra(Intent.EXTRA_STREAM, arrayListOf(imageUri, audioUri))
                putExtra(Intent.EXTRA_SUBJECT, stickerTitle)
                putExtra(Intent.EXTRA_TITLE, stickerTitle)
                putExtra(Intent.EXTRA_TEXT, captionText)
                clipData = ClipData.newUri(context.contentResolver, "SigmaOG Audio Sticker", imageUri).apply {
                    addItem(ClipData.Item(audioUri))
                }
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }.also {
                grantUriPermissionToShareTargets(context, it, imageUri)
                grantUriPermissionToShareTargets(context, it, audioUri)
            }
        } else {
            Intent(Intent.ACTION_SEND).apply {
                type = mimeType
                putExtra(Intent.EXTRA_STREAM, imageUri)
                putExtra(Intent.EXTRA_SUBJECT, stickerTitle)
                putExtra(Intent.EXTRA_TITLE, stickerTitle)
                putExtra(Intent.EXTRA_TEXT, captionText)
                clipData = ClipData.newUri(context.contentResolver, "SigmaOG Sticker", imageUri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }.also {
                grantUriPermissionToShareTargets(context, it, imageUri)
            }
        }

        return runCatching {
            val chooser = Intent.createChooser(shareIntent, "Export Sticker to Messaging Apps").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(chooser)
            true
        }.getOrDefault(false)
    }

    /**
     * Shares a sticker together with its original real meme audio clip directly into WhatsApp
     * (or falls back to the native messaging chooser if WhatsApp is not installed).
     */
    fun shareAudioStickerToWhatsApp(
        context: Context,
        sticker: StickerEntity,
        resolvedStickerFile: File,
        resolvedAudioFile: File?
    ): Boolean {
        if (!resolvedStickerFile.exists() || resolvedStickerFile.length() == 0L) return false
        val authority = "${BuildConfig.APPLICATION_ID}.fileprovider"
        val (exportFile, mimeType) = prepareMessagingShareImage(context, resolvedStickerFile)
        val imageUri = FileProvider.getUriForFile(context, authority, exportFile)
        val waPackage = findInstalledWhatsAppPackage(context)
        val caption = "${sticker.captionTop} ${sticker.captionBottom} — made by SIGMA OG 1 • SigmaOG WA Stickers".trim()

        val validAudio = resolvedAudioFile?.takeIf { it.exists() && it.length() > 0L }
        val intent = if (validAudio != null) {
            val audioUri = FileProvider.getUriForFile(context, authority, validAudio)
            Intent(Intent.ACTION_SEND_MULTIPLE).apply {
                type = "*/*"
                putParcelableArrayListExtra(Intent.EXTRA_STREAM, arrayListOf(imageUri, audioUri))
                putExtra(Intent.EXTRA_TEXT, caption)
                clipData = ClipData.newUri(context.contentResolver, "SigmaOG Audio Sticker", imageUri).apply {
                    addItem(ClipData.Item(audioUri))
                }
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                if (!waPackage.isNullOrBlank()) setPackage(waPackage)
            }.also {
                grantUriPermissionToShareTargets(context, it, imageUri)
                grantUriPermissionToShareTargets(context, it, audioUri)
            }
        } else {
            Intent(Intent.ACTION_SEND).apply {
                type = mimeType
                putExtra(Intent.EXTRA_STREAM, imageUri)
                putExtra(Intent.EXTRA_TEXT, caption)
                clipData = ClipData.newUri(context.contentResolver, "SigmaOG Sticker", imageUri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                if (!waPackage.isNullOrBlank()) setPackage(waPackage)
            }.also {
                grantUriPermissionToShareTargets(context, it, imageUri)
            }
        }

        return runCatching {
            val launchIntent = if (!waPackage.isNullOrBlank()) {
                intent.apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
            } else {
                Intent.createChooser(intent, "Send Audio Sticker to WhatsApp").apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
            }
            context.startActivity(launchIntent)
            true
        }.recoverCatching {
            intent.setPackage(null)
            val chooser = Intent.createChooser(intent, "Send Audio Sticker").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(chooser)
            true
        }.getOrDefault(false)
    }

    fun shareStickerFile(
        context: Context,
        stickerFile: File,
        shareText: String = "Shared via SigmaOG WA Stickers",
        chooserTitle: String = "Export Sticker to Messaging Apps",
        targetPackage: String? = null
    ): Boolean {
        if (!stickerFile.exists() || stickerFile.length() == 0L) return false
        val authority = "${BuildConfig.APPLICATION_ID}.fileprovider"
        val (exportFile, mimeType) = prepareMessagingShareImage(context, stickerFile)
        val imageUri = FileProvider.getUriForFile(context, authority, exportFile)

        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, imageUri)
            putExtra(Intent.EXTRA_SUBJECT, "SigmaOG Sticker")
            putExtra(Intent.EXTRA_TITLE, shareText.trim().take(60))
            putExtra(Intent.EXTRA_TEXT, shareText.trim())
            clipData = ClipData.newUri(context.contentResolver, "SigmaOG Sticker", imageUri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            if (!targetPackage.isNullOrBlank()) {
                setPackage(targetPackage)
            }
        }
        grantUriPermissionToShareTargets(context, shareIntent, imageUri)

        return runCatching {
            val launchIntent = if (!targetPackage.isNullOrBlank()) {
                shareIntent.apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
            } else {
                Intent.createChooser(shareIntent, chooserTitle).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
            }
            context.startActivity(launchIntent)
            true
        }.recoverCatching {
            // Fallback to generic native chooser if targeted app package isn't installed
            val fallback = Intent(Intent.ACTION_SEND).apply {
                type = mimeType
                putExtra(Intent.EXTRA_STREAM, imageUri)
                putExtra(Intent.EXTRA_SUBJECT, "SigmaOG Sticker")
                putExtra(Intent.EXTRA_TITLE, shareText.trim().take(60))
                putExtra(Intent.EXTRA_TEXT, shareText.trim())
                clipData = ClipData.newUri(context.contentResolver, "SigmaOG Sticker", imageUri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            grantUriPermissionToShareTargets(context, fallback, imageUri)
            val chooser = Intent.createChooser(fallback, chooserTitle).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(chooser)
            true
        }.getOrDefault(false)
    }

    fun sharePackPreviewFallback(context: Context, pack: PackWithStickers): Boolean {
        val firstSticker = pack.orderedStickers.firstOrNull { it.imagePath.isNotBlank() } ?: return false
        return shareSingleSticker(context, firstSticker)
    }
}
