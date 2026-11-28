package com.example.audio

import android.content.Context
import android.util.Log
import com.example.data.ResilientApiManager
import com.example.security.SecurityUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.ConcurrentHashMap

private const val TAG = "RealMemeAudioEngine"

data class OriginalMemeAudioTrack(
    val key: String,
    val title: String,
    val shortBadge: String,
    val mirrorUrls: List<String>,
    val fallbackSfx: MemeSoundEffect
)

/**
 * Fetches, verifies, and permanently caches REAL original meme MP3 audio clips from public
 * soundboard CDNs (with multi-mirror automatic failover), so stickers play authentic viral
 * meme audios (Vine Boom, Bruh, Moye Moye, Emotional Damage, MLG Airhorn, Rizz, Huh Cat,
 * Anime Wow) instead of robotic AI text-to-speech.
 */
class RealMemeAudioEngine(private val context: Context) {

    companion object {
        val CATALOG: List<OriginalMemeAudioTrack> = listOf(
            OriginalMemeAudioTrack(
                key = MemeSoundEffect.VINE_BOOM.key,
                title = "Vine Boom (Original)",
                shortBadge = "Vine Boom",
                mirrorUrls = listOf(
                    "https://www.myinstants.com/media/sounds/vine-boom.mp3",
                    "https://www.myinstants.com/media/sounds/vine-boom-sound-effect_KT89XIq.mp3"
                ),
                fallbackSfx = MemeSoundEffect.VINE_BOOM
            ),
            OriginalMemeAudioTrack(
                key = MemeSoundEffect.BRUH_DROP.key,
                title = "Bruh Sound (Original)",
                shortBadge = "Bruh",
                mirrorUrls = listOf(
                    "https://www.myinstants.com/media/sounds/movie_1.mp3",
                    "https://www.myinstants.com/media/sounds/bruh-sound-effect-2.mp3"
                ),
                fallbackSfx = MemeSoundEffect.BRUH_DROP
            ),
            OriginalMemeAudioTrack(
                key = MemeSoundEffect.SAD_VIOLIN_MOYE.key,
                title = "Moye Moye / Sad Violin (Original)",
                shortBadge = "Moye Moye",
                mirrorUrls = listOf(
                    "https://www.myinstants.com/media/sounds/moye-moye.mp3",
                    "https://www.myinstants.com/media/sounds/tf_nemesis.mp3"
                ),
                fallbackSfx = MemeSoundEffect.SAD_VIOLIN_MOYE
            ),
            OriginalMemeAudioTrack(
                key = MemeSoundEffect.AIRHORN_HYPE.key,
                title = "MLG Airhorn (Original)",
                shortBadge = "MLG Horn",
                mirrorUrls = listOf(
                    "https://www.myinstants.com/media/sounds/mlg-airhorn.mp3",
                    "https://www.myinstants.com/media/sounds/airhorn-sonido.mp3"
                ),
                fallbackSfx = MemeSoundEffect.AIRHORN_HYPE
            ),
            OriginalMemeAudioTrack(
                key = MemeSoundEffect.SIGMA_PHONK.key,
                title = "Sigma Rizz Drop (Original)",
                shortBadge = "Sigma Rizz",
                mirrorUrls = listOf(
                    "https://www.myinstants.com/media/sounds/rizz-sound-effect.mp3",
                    "https://www.myinstants.com/media/sounds/gigachad-phonk-house.mp3"
                ),
                fallbackSfx = MemeSoundEffect.SIGMA_PHONK
            ),
            OriginalMemeAudioTrack(
                key = MemeSoundEffect.COMEDY_DRUM.key,
                title = "Emotional Damage / Rimshot (Original)",
                shortBadge = "Emotional Dmg",
                mirrorUrls = listOf(
                    "https://www.myinstants.com/media/sounds/emotional-damage-meme.mp3",
                    "https://www.myinstants.com/media/sounds/ba-dum-tss.mp3"
                ),
                fallbackSfx = MemeSoundEffect.COMEDY_DRUM
            ),
            OriginalMemeAudioTrack(
                key = MemeSoundEffect.CRICKET_ROAR.key,
                title = "Anime Wow / Crowd Yay (Original)",
                shortBadge = "Wow Cheer",
                mirrorUrls = listOf(
                    "https://www.myinstants.com/media/sounds/anime-wow-sound-effect.mp3",
                    "https://www.myinstants.com/media/sounds/kids-saying-yay-sound-effect_3.mp3"
                ),
                fallbackSfx = MemeSoundEffect.CRICKET_ROAR
            ),
            OriginalMemeAudioTrack(
                key = MemeSoundEffect.CHAI_CHIME.key,
                title = "Huh? Cat / Vibe Check (Original)",
                shortBadge = "Huh Cat",
                mirrorUrls = listOf(
                    "https://www.myinstants.com/media/sounds/huh-cat.mp3",
                    "https://www.myinstants.com/media/sounds/aughhhh.mp3"
                ),
                fallbackSfx = MemeSoundEffect.CHAI_CHIME
            )
        )

        fun trackForKey(key: String?): OriginalMemeAudioTrack {
            val clean = key?.trim().orEmpty()
            return CATALOG.firstOrNull { it.key.equals(clean, ignoreCase = true) }
                ?: CATALOG.first()
        }

        fun displayTitleForKey(key: String?): String = trackForKey(key).title
    }

    private val audioCacheDir: File
        get() = File(context.filesDir, "real_meme_audio").apply { if (!exists()) mkdirs() }

    private val memoryCache = ConcurrentHashMap<String, File>()

    fun getCachedOriginalAudio(key: String): File? {
        val track = trackForKey(key)
        memoryCache[track.key]?.takeIf { it.exists() && it.length() > 2048L }?.let { return it }
        val file = File(audioCacheDir, "orig_${track.key.lowercase()}.mp3")
        return if (file.exists() && file.length() > 2048L) {
            memoryCache[track.key] = file
            file
        } else {
            null
        }
    }

    /**
     * Downloads and verifies the real original MP3 meme audio clip from public CDN mirrors.
     * Returns the cached local MP3 file or null if offline/unreachable.
     */
    suspend fun ensureOriginalAudioFile(key: String): File? = withContext(Dispatchers.IO) {
        val track = trackForKey(key)
        getCachedOriginalAudio(track.key)?.let { return@withContext it }

        val targetFile = File(audioCacheDir, "orig_${track.key.lowercase()}.mp3")
        for ((idx, rawUrl) in track.mirrorUrls.withIndex()) {
            val safeUrl = SecurityUtils.validateSafeHttpsUrl(rawUrl) ?: continue
            val start = System.currentTimeMillis()
            val downloaded = downloadVerifiedMp3(safeUrl, targetFile)
            if (downloaded != null) {
                memoryCache[track.key] = downloaded
                ResilientApiManager.recordSuccess(
                    providerId = "real_meme_audio_cdn",
                    latencyMs = System.currentTimeMillis() - start,
                    isBackupFailover = idx > 0
                )
                return@withContext downloaded
            }
        }
        ResilientApiManager.recordFailure("real_meme_audio_cdn", "Mirror unreachable for ${track.key}")
        null
    }

    /**
     * Background warm-up that caches all original meme audio clips for instant offline playback
     * and 1-tap WhatsApp audio-sticker sharing.
     */
    suspend fun preloadAllOriginalAudios(): Int = withContext(Dispatchers.IO) {
        var ready = 0
        for (track in CATALOG) {
            val file = ensureOriginalAudioFile(track.key)
            if (file != null && file.exists() && file.length() > 2048L) {
                ready++
            }
        }
        ready
    }

    private fun downloadVerifiedMp3(urlString: String, destFile: File): File? {
        val tempFile = File(destFile.parentFile, "${destFile.name}.tmp")
        return runCatching {
            val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 6_000
                readTimeout = 8_000
                instanceFollowRedirects = true
                setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 14) SigmaOGStickers/1.1.2")
                setRequestProperty("Accept", "audio/mpeg, audio/*;q=0.9, */*;q=0.5")
            }
            try {
                if (conn.responseCode !in 200..299) return@runCatching null
                val contentType = conn.contentType.orEmpty().lowercase()
                if (contentType.contains("text/html")) return@runCatching null

                conn.inputStream.use { input ->
                    FileOutputStream(tempFile).use { output ->
                        val buffer = ByteArray(8192)
                        var total = 0L
                        val maxBytes = 2L * 1024 * 1024 // 2 MB cap per meme SFX
                        while (true) {
                            val read = input.read(buffer)
                            if (read <= 0) break
                            total += read
                            if (total > maxBytes) {
                                tempFile.delete()
                                return@runCatching null
                            }
                            output.write(buffer, 0, read)
                        }
                    }
                }
                if (tempFile.exists() && tempFile.length() > 2048L && looksLikeAudioHeader(tempFile)) {
                    if (destFile.exists()) destFile.delete()
                    tempFile.renameTo(destFile)
                    destFile
                } else {
                    tempFile.delete()
                    null
                }
            } finally {
                conn.disconnect()
            }
        }.onFailure {
            tempFile.delete()
            Log.w(TAG, "Real meme audio mirror skipped ($urlString): ${it.message}")
        }.getOrNull()
    }

    private fun looksLikeAudioHeader(file: File): Boolean {
        return runCatching {
            val header = ByteArray(12)
            val count = file.inputStream().use { it.read(header) }
            if (count < 4) return@runCatching false
            val b0 = header[0].toInt() and 0xFF
            val b1 = header[1].toInt() and 0xFF
            val b2 = header[2].toInt() and 0xFF
            val isId3 = b0 == 'I'.code && b1 == 'D'.code && b2 == '3'.code
            val isMp3Frame = b0 == 0xFF && (b1 and 0xE0) == 0xE0
            val isOgg = b0 == 'O'.code && b1 == 'g'.code && b2 == 'g'.code
            val isRiff = b0 == 'R'.code && b1 == 'I'.code && b2 == 'F'.code
            val isMp4 = count >= 8 && header[4].toInt() == 'f'.code && header[5].toInt() == 't'.code
            isId3 || isMp3Frame || isOgg || isRiff || isMp4
        }.getOrDefault(false)
    }
}
