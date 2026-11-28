package com.example.audio

import android.content.Context
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.net.Uri
import android.os.Build
import android.os.Bundle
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
    val soundboard = MemeSoundboardEngine(context.applicationContext)

    private val _playingStickerId = MutableStateFlow<String?>(null)
    val playingStickerId: StateFlow<String?> = _playingStickerId.asStateFlow()

    private val _isRecording = MutableStateFlow(false)
    val isRecording: StateFlow<Boolean> = _isRecording.asStateFlow()

    private val _recordedVoicePath = MutableStateFlow<String?>(null)
    val recordedVoicePath: StateFlow<String?> = _recordedVoicePath.asStateFlow()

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

    suspend fun prepareSoundEffectFile(effect: MemeSoundEffect): File? = withContext(Dispatchers.IO) {
        runCatching { soundboard.ensureSoundEffectFile(effect) }.getOrNull()
    }

    /**
     * Plays real audio for a sticker:
     * 1) If user recorded or imported a real MP3/WAV/M4A audio clip, plays that clip directly.
     * 2) Otherwise plays the sticker's real WAV Meme Soundboard SFX (Airhorn, Vine Boom, Sad Violin,
     *    Sigma Phonk, Ba-Dum-Tss, Record Scratch, Cricket Roar, Chai Chime), then follows with
     *    the Vinglish voice punchline if present.
     */
    fun playStickerVoice(
        stickerId: String,
        voiceText: String,
        voiceAudioPath: String = "",
        soundEffectKey: String = "",
        preparedSfxFile: File? = null
    ) {
        stopPlayback()

        val customFile = if (voiceAudioPath.isNotBlank()) File(voiceAudioPath) else null
        if (customFile != null && customFile.exists() && customFile.length() > 0L) {
            playAudioFile(
                stickerId = stickerId,
                audioFile = customFile,
                onComplete = {
                    if (_playingStickerId.value == stickerId) {
                        _playingStickerId.value = null
                    }
                },
                onErrorFallback = { speakVinglishLine(stickerId, voiceText) }
            )
            return
        }

        // Play real meme sound effect WAV first, then deliver Vinglish voice drop!
        if (soundEffectKey.isNotBlank()) {
            val sfxFile = preparedSfxFile ?: runCatching {
                soundboard.ensureSoundEffectFile(MemeSoundEffect.fromKey(soundEffectKey))
            }.getOrNull()

            if (sfxFile != null && sfxFile.exists() && sfxFile.length() > 0L) {
                playAudioFile(
                    stickerId = stickerId,
                    audioFile = sfxFile,
                    onComplete = {
                        if (voiceText.isNotBlank()) {
                            speakVinglishLine(stickerId, voiceText)
                        } else if (_playingStickerId.value == stickerId) {
                            _playingStickerId.value = null
                        }
                    },
                    onErrorFallback = { speakVinglishLine(stickerId, voiceText) }
                )
                return
            }
        }

        speakVinglishLine(stickerId, voiceText)
    }

    fun playMemeSoundEffectPreview(effect: MemeSoundEffect, preparedSfxFile: File? = null) {
        stopPlayback()
        val sfxFile = preparedSfxFile
            ?: runCatching { soundboard.ensureSoundEffectFile(effect) }.getOrNull()
            ?: return
        if (!sfxFile.exists() || sfxFile.length() == 0L) return
        playAudioFile(
            stickerId = "sfx_preview_${effect.key}",
            audioFile = sfxFile,
            onComplete = {
                if (_playingStickerId.value == "sfx_preview_${effect.key}") {
                    _playingStickerId.value = null
                }
            },
            onErrorFallback = {
                if (_playingStickerId.value == "sfx_preview_${effect.key}") {
                    _playingStickerId.value = null
                }
            }
        )
    }

    private fun playAudioFile(
        stickerId: String,
        audioFile: File,
        onComplete: () -> Unit,
        onErrorFallback: () -> Unit
    ) {
        try {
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
                    runCatching { mp.start() }.onFailure {
                        runCatching { mp.release() }
                        if (mediaPlayer === mp) mediaPlayer = null
                        onErrorFallback()
                    }
                }
                setOnCompletionListener { mp ->
                    runCatching { mp.release() }
                    if (mediaPlayer === mp) mediaPlayer = null
                    onComplete()
                }
                setOnErrorListener { mp, _, _ ->
                    runCatching { mp.release() }
                    if (mediaPlayer === mp) mediaPlayer = null
                    onErrorFallback()
                    true
                }
                prepareAsync()
            }
        } catch (e: Exception) {
            Log.e(TAG, "Audio playback failed for ${audioFile.name}", e)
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
