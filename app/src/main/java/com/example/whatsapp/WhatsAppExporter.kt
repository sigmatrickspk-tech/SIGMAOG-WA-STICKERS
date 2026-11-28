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

    fun shareSingleSticker(
        context: Context,
        sticker: StickerEntity,
        includeVoiceClip: Boolean = false,
        resolvedFile: File? = null
    ): Boolean {
        val stickerFile = resolvedFile ?: File(sticker.imagePath)
        if (!stickerFile.exists() || stickerFile.length() == 0L) return false

        val authority = "${BuildConfig.APPLICATION_ID}.fileprovider"
        val imageUri = FileProvider.getUriForFile(context, authority, stickerFile)

        val voiceFile = if (includeVoiceClip && sticker.voiceAudioPath.isNotBlank()) {
            File(sticker.voiceAudioPath).takeIf { it.exists() && it.length() > 0L }
        } else null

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
                putExtra(Intent.EXTRA_TEXT, captionText)
                clipData = ClipData.newRawUri("SigmaOG Sticker", imageUri).apply {
                    addItem(ClipData.Item(audioUri))
                }
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        } else {
            Intent(Intent.ACTION_SEND).apply {
                type = "image/webp"
                putExtra(Intent.EXTRA_STREAM, imageUri)
                putExtra(Intent.EXTRA_TEXT, captionText)
                clipData = ClipData.newRawUri("SigmaOG Sticker", imageUri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        }

        return runCatching {
            val chooser = Intent.createChooser(shareIntent, "Share Sticker via WhatsApp or Social Media").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(chooser)
            true
        }.getOrDefault(false)
    }

    fun shareStickerFile(
        context: Context,
        stickerFile: File,
        shareText: String = "Shared via SigmaOG WA Stickers"
    ): Boolean {
        if (!stickerFile.exists() || stickerFile.length() == 0L) return false
        val authority = "${BuildConfig.APPLICATION_ID}.fileprovider"
        val imageUri = FileProvider.getUriForFile(context, authority, stickerFile)

        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "image/webp"
            putExtra(Intent.EXTRA_STREAM, imageUri)
            putExtra(Intent.EXTRA_TEXT, shareText.trim())
            clipData = ClipData.newRawUri("SigmaOG Edited Sticker", imageUri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }

        return runCatching {
            val chooser = Intent.createChooser(shareIntent, "Share Edited Sticker via WhatsApp or Social Media").apply {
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
