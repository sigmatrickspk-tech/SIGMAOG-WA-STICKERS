package com.example.audio

import android.content.Context
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

private const val TAG = "VoiceStickerManager"

class VoiceStickerManager(private val context: Context) {

    private var tts: TextToSpeech? = null
    private var isTtsReady = false
    private var isTtsInitializing = false
    private var pendingUtteranceId: String? = null
    private var pendingVoiceText: String? = null
    private var mediaPlayer: MediaPlayer? = null
    private var mediaRecorder: MediaRecorder? = null
    private var currentRecordingFile: File? = null
    private val mainHandler = Handler(Looper.getMainLooper())
    private var trimStopRunnable: Runnable? = null

    val soundboard = MemeSoundboardEngine(context.applicationContext)
    val realAudioEngine = RealMemeAudioEngine(context.applicationContext)
    private val preloadedSfxFiles = ConcurrentHashMap<MemeSoundEffect, File>()
    private val cachedDurationsMs = ConcurrentHashMap<String, Int>()

    private val _playingStickerId = MutableStateFlow<String?>(null)
    val playingStickerId: StateFlow<String?> = _playingStickerId.asStateFlow()

    private val _isRecording = MutableStateFlow(false)
    val isRecording: StateFlow<Boolean> = _isRecording.asStateFlow()

    private val _recordedVoicePath = MutableStateFlow<String?>(null)
    val recordedVoicePath: StateFlow<String?> = _recordedVoicePath.asStateFlow()

    private val _preloadedEffectsCount = MutableStateFlow(0)
    val preloadedEffectsCount: StateFlow<Int> = _preloadedEffectsCount.asStateFlow()

    /**
     * Pre-loads both offline WAV fallback SFX and real original meme MP3 clips into local cache
     * on Dispatchers.IO so sticker tap previews play genuine meme audio immediately.
     */
    suspend fun preloadAllSoundEffects() = withContext(Dispatchers.IO) {
        soundboard.ensureAllSoundEffects()
        var loaded = 0
        for (effect in MemeSoundEffect.entries) {
            val file = runCatching { soundboard.ensureSoundEffectFile(effect) }.getOrNull()
            if (file != null && file.exists() && file.length() > 0L) {
                preloadedSfxFiles[effect] = file
                loaded++
            }
        }
        _preloadedEffectsCount.value = loaded
        runCatching { realAudioEngine.preloadAllOriginalAudios() }
    }

    suspend fun resolveRealAudioFile(
        soundEffectKey: String,
        customAudioPath: String = ""
    ): File? = withContext(Dispatchers.IO) {
        if (customAudioPath.isNotBlank()) {
            val custom = File(customAudioPath)
            if (custom.exists() && custom.length() > 0L) return@withContext custom
        }
        val key = soundEffectKey.ifBlank { MemeSoundEffect.VINE_BOOM.key }
        val originalMp3 = runCatching { realAudioEngine.ensureOriginalAudioFile(key) }.getOrNull()
        if (originalMp3 != null && originalMp3.exists() && originalMp3.length() > 256L) {
            return@withContext originalMp3
        }
        prepareSoundEffectFile(MemeSoundEffect.fromKey(key))
    }

    suspend fun prepareSoundEffectFile(effect: MemeSoundEffect): File? {
        val original = withContext(Dispatchers.IO) {
            runCatching { realAudioEngine.ensureOriginalAudioFile(effect.key) }.getOrNull()
        }
        if (original != null && original.exists() && original.length() > 256L) {
            return original
        }
        val cached = preloadedSfxFiles[effect]
        if (cached != null && cached.exists() && cached.length() > 0L) {
            return cached
        }
        return withContext(Dispatchers.IO) {
            runCatching { soundboard.ensureSoundEffectFile(effect) }.getOrNull()?.also { file ->
                if (file.exists() && file.length() > 0L) {
                    preloadedSfxFiles[effect] = file
                    _preloadedEffectsCount.value = preloadedSfxFiles.size
                }
            }
        }
    }

    fun getPreloadedSoundEffect(effect: MemeSoundEffect): File? {
        realAudioEngine.getCachedOriginalAudio(effect.key)?.let { return it }
        return preloadedSfxFiles[effect]?.takeIf { it.exists() && it.length() > 0L }
    }

    private fun ensureTtsInitialized() {
        if (tts != null || isTtsInitializing) return
        isTtsInitializing = true
        tts = TextToSpeech(context.applicationContext) { status ->
            isTtsInitializing = false
            if (status == TextToSpeech.SUCCESS) {
                isTtsReady = true
                val preferredLocales = listOf(
                    Locale("hi", "IN"),
                    Locale("en", "IN"),
                    Locale("ur", "PK"),
                    Locale.US
                )
                for (locale in preferredLocales) {
                    val result = tts?.setLanguage(locale)
                    if (result != TextToSpeech.LANG_MISSING_DATA &&
                        result != TextToSpeech.LANG_NOT_SUPPORTED
                    ) {
                        break
                    }
                }
                tts?.setSpeechRate(1.06f)
                tts?.setPitch(1.04f)
                tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) = Unit
                    override fun onDone(utteranceId: String?) {
                        if (_playingStickerId.value == utteranceId) {
                            _playingStickerId.value = null
                        }
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        if (_playingStickerId.value == utteranceId) {
                            _playingStickerId.value = null
                        }
                    }
                })
                val queuedId = pendingUtteranceId
                val queuedText = pendingVoiceText
                pendingUtteranceId = null
                pendingVoiceText = null
                if (!queuedId.isNullOrBlank() && !queuedText.isNullOrBlank()) {
                    speakVinglishLine(queuedId, queuedText)
                }
            } else {
                Log.w(TAG, "TextToSpeech init failed with status $status")
                pendingUtteranceId = null
                pendingVoiceText = null
                _playingStickerId.value = null
            }
        }
    }

    /**
     * Plays genuine original meme audio for a sticker (NEVER chains robotic AI TTS after meme SFX):
     * 1) If user recorded or imported a real MP3/WAV/M4A clip, plays that trimmed clip directly.
     * 2) Otherwise plays the real original meme MP3 cached by [RealMemeAudioEngine] (with offline WAV SFX fallback).
     * 3) Only falls back to spoken TTS if a sticker has no audio clip and no meme sound effect key.
     */
    fun playStickerVoice(
        stickerId: String,
        voiceText: String,
        voiceAudioPath: String = "",
        soundEffectKey: String = "",
        preparedSfxFile: File? = null,
        trimStartFraction: Float = 0f,
        trimEndFraction: Float = 1f,
        sfxOnly: Boolean = false
    ) {
        stopPlayback()

        val safeStart = trimStartFraction.coerceIn(0f, 0.90f)
        val safeEnd = trimEndFraction.coerceIn((safeStart + 0.08f).coerceAtMost(1f), 1f)

        val customFile = if (voiceAudioPath.isNotBlank()) File(voiceAudioPath) else null
        if (customFile != null && customFile.exists() && customFile.length() > 0L) {
            playAudioFile(
                stickerId = stickerId,
                audioFile = customFile,
                trimStartFraction = safeStart,
                trimEndFraction = safeEnd,
                onComplete = {
                    if (_playingStickerId.value == stickerId) {
                        _playingStickerId.value = null
                    }
                },
                onErrorFallback = {
                    if (_playingStickerId.value == stickerId) _playingStickerId.value = null
                }
            )
            return
        }

        val effectiveKey = soundEffectKey.ifBlank { MemeSoundEffect.VINE_BOOM.key }
        val effect = MemeSoundEffect.fromKey(effectiveKey)
        val realAudioFile = preparedSfxFile?.takeIf { it.exists() && it.length() > 0L }
            ?: realAudioEngine.getCachedOriginalAudio(effectiveKey)
            ?: preloadedSfxFiles[effect]?.takeIf { it.exists() && it.length() > 0L }
            ?: runCatching { soundboard.ensureSoundEffectFile(effect) }.getOrNull()

        if (realAudioFile != null && realAudioFile.exists() && realAudioFile.length() > 0L) {
            playAudioFile(
                stickerId = stickerId,
                audioFile = realAudioFile,
                trimStartFraction = safeStart,
                trimEndFraction = safeEnd,
                onComplete = {
                    if (_playingStickerId.value == stickerId) {
                        _playingStickerId.value = null
                    }
                },
                onErrorFallback = {
                    val wavFallback = preloadedSfxFiles[effect]
                        ?: runCatching { soundboard.ensureSoundEffectFile(effect) }.getOrNull()
                    if (wavFallback != null && wavFallback.absolutePath != realAudioFile.absolutePath) {
                        playAudioFile(
                            stickerId = stickerId,
                            audioFile = wavFallback,
                            trimStartFraction = safeStart,
                            trimEndFraction = safeEnd,
                            onComplete = {
                                if (_playingStickerId.value == stickerId) _playingStickerId.value = null
                            },
                            onErrorFallback = {
                                if (_playingStickerId.value == stickerId) _playingStickerId.value = null
                            }
                        )
                    } else if (_playingStickerId.value == stickerId) {
                        _playingStickerId.value = null
                    }
                }
            )
            return
        }

        if (!sfxOnly && soundEffectKey.isBlank()) {
            speakVinglishLine(stickerId, voiceText)
        }
    }

    fun playMemeSoundEffectPreview(
        effect: MemeSoundEffect,
        preparedSfxFile: File? = null,
        trimStartFraction: Float = 0f,
        trimEndFraction: Float = 1f
    ) {
        stopPlayback()
        val sfxFile = preparedSfxFile?.takeIf { it.exists() && it.length() > 0L }
            ?: realAudioEngine.getCachedOriginalAudio(effect.key)
            ?: preloadedSfxFiles[effect]?.takeIf { it.exists() && it.length() > 0L }
            ?: runCatching { soundboard.ensureSoundEffectFile(effect) }.getOrNull()
            ?: return
        playAudioFile(
            stickerId = "sfx_preview_${effect.key}",
            audioFile = sfxFile,
            trimStartFraction = trimStartFraction.coerceIn(0f, 0.90f),
            trimEndFraction = trimEndFraction.coerceIn(0.08f, 1f),
            onComplete = {
                if (_playingStickerId.value == "sfx_preview_${effect.key}") {
                    _playingStickerId.value = null
                }
            },
            onErrorFallback = {
                val wavFallback = preloadedSfxFiles[effect]
                    ?: runCatching { soundboard.ensureSoundEffectFile(effect) }.getOrNull()
                if (wavFallback != null && wavFallback.absolutePath != sfxFile.absolutePath) {
                    playAudioFile(
                        stickerId = "sfx_preview_${effect.key}",
                        audioFile = wavFallback,
                        trimStartFraction = trimStartFraction.coerceIn(0f, 0.90f),
                        trimEndFraction = trimEndFraction.coerceIn(0.08f, 1f),
                        onComplete = {
                            if (_playingStickerId.value == "sfx_preview_${effect.key}") _playingStickerId.value = null
                        },
                        onErrorFallback = {
                            if (_playingStickerId.value == "sfx_preview_${effect.key}") _playingStickerId.value = null
                        }
                    )
                } else if (_playingStickerId.value == "sfx_preview_${effect.key}") {
                    _playingStickerId.value = null
                }
            }
        )
    }

    fun getCachedAudioDurationMs(audioPathOrEffectKey: String): Int {
        return cachedDurationsMs[audioPathOrEffectKey] ?: 1200
    }

    private fun cancelScheduledTrimStop() {
        trimStopRunnable?.let { mainHandler.removeCallbacks(it) }
        trimStopRunnable = null
    }

    private fun playAudioFile(
        stickerId: String,
        audioFile: File,
        trimStartFraction: Float = 0f,
        trimEndFraction: Float = 1f,
        onComplete: () -> Unit,
        onErrorFallback: () -> Unit
    ) {
        try {
            cancelScheduledTrimStop()
            _playingStickerId.value = stickerId
            val player = MediaPlayer()
            mediaPlayer = player
            player.apply {
                setDataSource(audioFile.absolutePath)
                setOnPreparedListener { mp ->
                    if (mediaPlayer !== mp) {
                        runCatching { mp.release() }
                        return@setOnPreparedListener
                    }
                    runCatching {
                        val totalDurationMs = mp.duration.coerceAtLeast(250)
                        cachedDurationsMs[audioFile.absolutePath] = totalDurationMs
                        val startMs = (totalDurationMs * trimStartFraction).toInt()
                            .coerceIn(0, (totalDurationMs - 120).coerceAtLeast(0))
                        val endMs = (totalDurationMs * trimEndFraction).toInt()
                            .coerceIn((startMs + 120).coerceAtMost(totalDurationMs), totalDurationMs)

                        if (startMs > 0) {
                            mp.seekTo(startMs)
                        }
                        mp.start()

                        if (trimEndFraction < 0.99f && endMs < totalDurationMs) {
                            val playDurationMs = (endMs - startMs).coerceAtLeast(120).toLong()
                            val stopTask = Runnable {
                                if (mediaPlayer === mp) {
                                    runCatching {
                                        if (mp.isPlaying) mp.stop()
                                        mp.release()
                                    }
                                    mediaPlayer = null
                                    onComplete()
                                }
                            }
                            trimStopRunnable = stopTask
                            mainHandler.postDelayed(stopTask, playDurationMs)
                        }
                    }.onFailure {
                        runCatching { mp.release() }
                        if (mediaPlayer === mp) mediaPlayer = null
                        onErrorFallback()
                    }
                }
                setOnCompletionListener { mp ->
                    cancelScheduledTrimStop()
                    runCatching { mp.release() }
                    if (mediaPlayer === mp) mediaPlayer = null
                    onComplete()
                }
                setOnErrorListener { mp, _, _ ->
                    cancelScheduledTrimStop()
                    runCatching { mp.release() }
                    if (mediaPlayer === mp) mediaPlayer = null
                    onErrorFallback()
                    true
                }
                prepareAsync()
            }
        } catch (e: Exception) {
            Log.e(TAG, "Audio playback failed for ${audioFile.name}", e)
            cancelScheduledTrimStop()
            runCatching { mediaPlayer?.release() }
            mediaPlayer = null
            onErrorFallback()
        }
    }

    private fun speakVinglishLine(stickerId: String, voiceText: String) {
        if (voiceText.isBlank()) {
            _playingStickerId.value = null
            return
        }
        if (isTtsReady) {
            _playingStickerId.value = stickerId
            val params = Bundle().apply {
                putString(TextToSpeech.Engine.KEY_PARAM_UTTERANCE_ID, stickerId)
            }
            tts?.speak(voiceText, TextToSpeech.QUEUE_FLUSH, params, stickerId)
        } else {
            _playingStickerId.value = stickerId
            pendingUtteranceId = stickerId
            pendingVoiceText = voiceText
            ensureTtsInitialized()
        }
    }

    /**
     * Copies any user-selected real audio file (MP3, WAV, M4A, OGG) from the system document picker
     * into private app storage (zero storage permissions required).
     */
    suspend fun importAudioUri(uri: Uri): String? = withContext(Dispatchers.IO) {
        runCatching {
            val dir = File(context.filesDir, "voice_clips").apply { mkdirs() }
            val mime = context.contentResolver.getType(uri).orEmpty().lowercase()
            val ext = when {
                mime.contains("mpeg") || mime.contains("mp3") -> "mp3"
                mime.contains("wav") -> "wav"
                mime.contains("ogg") -> "ogg"
                else -> "m4a"
            }
            val dest = File(dir, "imported_${UUID.randomUUID().toString().take(8)}.$ext")
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(dest).use { output ->
                    val buffer = ByteArray(8192)
                    var total = 0L
                    val maxBytes = 8L * 1024 * 1024 // 8 MB cap for safety
                    while (true) {
                        val read = input.read(buffer)
                        if (read <= 0) break
                        total += read
                        if (total > maxBytes) {
                            dest.delete()
                            return@withContext null
                        }
                        output.write(buffer, 0, read)
                    }
                }
            }
            if (dest.exists() && dest.length() > 0L) {
                _recordedVoicePath.value = dest.absolutePath
                dest.absolutePath
            } else {
                null
            }
        }.onFailure {
            Log.e(TAG, "Failed importing real audio clip", it)
        }.getOrNull()
    }

    fun stopPlayback() {
        cancelScheduledTrimStop()
        pendingUtteranceId = null
        pendingVoiceText = null
        runCatching { tts?.stop() }
        runCatching {
            mediaPlayer?.stop()
            mediaPlayer?.release()
        }
        mediaPlayer = null
        _playingStickerId.value = null
    }

    fun startRecording(): Boolean {
        stopPlayback()
        stopRecording()
        return try {
            val dir = File(context.filesDir, "voice_clips").apply { mkdirs() }
            val outFile = File(dir, "voice_${UUID.randomUUID().toString().take(8)}.m4a")
            val recorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }
            recorder.apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setAudioEncodingBitRate(96_000)
                setAudioSamplingRate(44_100)
                setOutputFile(outFile.absolutePath)
                prepare()
                start()
            }
            mediaRecorder = recorder
            currentRecordingFile = outFile
            _isRecording.value = true
            true
        } catch (e: Exception) {
            Log.e(TAG, "Failed to start voice recording", e)
            _isRecording.value = false
            false
        }
    }

    fun stopRecording(): String? {
        if (!_isRecording.value) return _recordedVoicePath.value
        val file = currentRecordingFile
        return try {
            mediaRecorder?.stop()
            mediaRecorder?.release()
            mediaRecorder = null
            _isRecording.value = false
            if (file != null && file.exists() && file.length() > 0L) {
                _recordedVoicePath.value = file.absolutePath
                file.absolutePath
            } else {
                null
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error stopping voice recording", e)
            runCatching { mediaRecorder?.release() }
            mediaRecorder = null
            _isRecording.value = false
            null
        }
    }

    fun clearRecordedVoice() {
        _recordedVoicePath.value = null
    }

    fun release() {
        stopPlayback()
        stopRecording()
        runCatching { tts?.shutdown() }
        tts = null
    }
}
