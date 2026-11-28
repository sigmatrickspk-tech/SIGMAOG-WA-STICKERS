package com.example.whatsapp

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.FileProvider
import com.example.BuildConfig
import com.example.data.PackWithStickers
import com.example.data.StickerEntity
import java.io.File

sealed interface WhatsAppExportResult {
    data class Launched(val packageName: String) : WhatsAppExportResult
    data class NeedMoreStickers(val currentCount: Int) : WhatsAppExportResult
    data class WhatsAppNotInstalled(val fallbackShared: Boolean) : WhatsAppExportResult
    data class Failed(val message: String) : WhatsAppExportResult
}

object WhatsAppExporter {
    private const val ACTION_ENABLE_STICKER_PACK = "com.whatsapp.intent.action.ENABLE_STICKER_PACK"
    private const val EXTRA_STICKER_PACK_ID = "sticker_pack_id"
    private const val EXTRA_STICKER_PACK_AUTHORITY = "sticker_pack_authority"
    private const val EXTRA_STICKER_PACK_NAME = "sticker_pack_name"

    private const val WHATSAPP_CONSUMER = "com.whatsapp"
    private const val WHATSAPP_BUSINESS = "com.whatsapp.w4b"

    fun buildAddToWhatsAppIntent(pack: PackWithStickers, targetPackage: String? = null): Intent {
        return Intent(ACTION_ENABLE_STICKER_PACK).apply {
            putExtra(EXTRA_STICKER_PACK_ID, pack.pack.id)
            putExtra(EXTRA_STICKER_PACK_AUTHORITY, StickerContentProvider.AUTHORITY)
            putExtra(EXTRA_STICKER_PACK_NAME, pack.pack.name)
            if (targetPackage != null) {
                setPackage(targetPackage)
            }
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    fun findInstalledWhatsAppPackage(context: Context): String? {
        val pm = context.packageManager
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
            if (installed) return pkg
        }
        return null
    }

    fun exportPackToWhatsApp(context: Context, pack: PackWithStickers): WhatsAppExportResult {
        if (pack.stickers.size < 3) {
            return WhatsAppExportResult.NeedMoreStickers(pack.stickers.size)
        }

        val installedPkg = findInstalledWhatsAppPackage(context)
        if (installedPkg != null) {
            return try {
                val intent = buildAddToWhatsAppIntent(pack, installedPkg)
                context.startActivity(intent)
                WhatsAppExportResult.Launched(installedPkg)
            } catch (e: ActivityNotFoundException) {
                WhatsAppExportResult.WhatsAppNotInstalled(fallbackShared = sharePackPreviewFallback(context, pack))
            } catch (e: Exception) {
                WhatsAppExportResult.Failed(e.localizedMessage ?: "Could not open WhatsApp.")
            }
        }

        // If WhatsApp isn't installed (e.g. emulator), still open the system share sheet for easy sharing
        val shared = sharePackPreviewFallback(context, pack)
        return WhatsAppExportResult.WhatsAppNotInstalled(fallbackShared = shared)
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
        resolvedFile: File? = null
    ): Boolean {
        val stickerFile = resolvedFile ?: File(sticker.imagePath)
        if (!stickerFile.exists() || stickerFile.length() == 0L) return false

        val authority = "${BuildConfig.APPLICATION_ID}.fileprovider"
        val (exportFile, mimeType) = prepareMessagingShareImage(context, stickerFile)
        val imageUri = FileProvider.getUriForFile(context, authority, exportFile)

        val voiceFile = if (includeVoiceClip && sticker.voiceAudioPath.isNotBlank()) {
            File(sticker.voiceAudioPath).takeIf { it.exists() && it.length() > 0L }
        } else null

        val stickerTitle = sticker.captionTop.ifBlank { "SigmaOG Sticker" }
        val captionText = buildString {
            append(sticker.captionTop)
            if (sticker.captionBottom.isNotBlank()) {
                append(" ")
                append(sticker.captionBottom)
            }
            if (sticker.voiceText.isNotBlank()) {
                append(" 🔊 \"")
                append(sticker.voiceText)
                append("\"")
            }
            append(" — SigmaOG WA Stickers")
        }.trim()

        val shareIntent = if (voiceFile != null) {
            val audioUri = FileProvider.getUriForFile(context, authority, voiceFile)
            Intent(Intent.ACTION_SEND_MULTIPLE).apply {
                type = "*/*"
                putParcelableArrayListExtra(Intent.EXTRA_STREAM, arrayListOf(imageUri, audioUri))
                putExtra(Intent.EXTRA_SUBJECT, stickerTitle)
                putExtra(Intent.EXTRA_TITLE, stickerTitle)
                putExtra(Intent.EXTRA_TEXT, captionText)
                clipData = ClipData.newUri(context.contentResolver, "SigmaOG Sticker", imageUri).apply {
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

    private fun sharePackPreviewFallback(context: Context, pack: PackWithStickers): Boolean {
        val firstSticker = pack.orderedStickers.firstOrNull { it.imagePath.isNotBlank() } ?: return false
        return shareSingleSticker(context, firstSticker)
    }
}
