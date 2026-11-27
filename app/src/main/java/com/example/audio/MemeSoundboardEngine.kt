package com.example.audio

import android.content.Context
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

/**
 * Generates real 44.1kHz 16-bit PCM WAV meme sound-effect clips on device so every sticker
 * plays punchy real meme audio (Airhorn, Vine Boom, Sad Violin, Sigma Phonk, Comedy Drum,
 * Bruh Drop, Cricket Roar, Chai Chime) offline with zero external audio copyright risk.
 */
enum class MemeSoundEffect(
    val key: String,
    val displayName: String,
    val badge: String
) {
    AIRHORN_HYPE("AIRHORN_HYPE", "DJ Airhorn Hype", "Airhorn"),
    VINE_BOOM("VINE_BOOM", "Vine Bass Boom", "Boom"),
    SAD_VIOLIN_MOYE("SAD_VIOLIN_MOYE", "Moye Sad Violin", "Violin"),
    SIGMA_PHONK("SIGMA_PHONK", "Sigma Phonk Beat", "Phonk"),
    COMEDY_DRUM("COMEDY_DRUM", "Ba-Dum-Tss Sting", "Rimshot"),
    BRUH_DROP("BRUH_DROP", "Record Scratch Drop", "Scratch"),
    CRICKET_ROAR("CRICKET_ROAR", "Stadium Sixer Roar", "Sixer"),
    CHAI_CHIME("CHAI_CHIME", "Chai Tapri Ding", "Chime");

    companion object {
        fun fromKey(key: String?): MemeSoundEffect =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: VINE_BOOM
    }
}

class MemeSoundboardEngine(private val context: Context) {

    companion object {
        private const val SAMPLE_RATE = 44_100
    }

    private val audioDir: File
        get() = File(context.filesDir, "meme_audio").apply { if (!exists()) mkdirs() }

    fun ensureSoundEffectFile(effect: MemeSoundEffect): File {
        val file = File(audioDir, "sfx_${effect.key.lowercase()}.wav")
        if (file.exists() && file.length() > 1024L) return file
        val samples = synthesize(effect)
        writeWavFile(file, samples)
        return file
    }

    fun ensureAllSoundEffects() {
        MemeSoundEffect.entries.forEach { ensureSoundEffectFile(it) }
    }

    private fun synthesize(effect: MemeSoundEffect): ShortArray {
        return when (effect) {
            MemeSoundEffect.AIRHORN_HYPE -> renderAirhornHype()
            MemeSoundEffect.VINE_BOOM -> renderVineBoom()
            MemeSoundEffect.SAD_VIOLIN_MOYE -> renderSadViolin()
            MemeSoundEffect.SIGMA_PHONK -> renderSigmaPhonk()
            MemeSoundEffect.COMEDY_DRUM -> renderComedyDrum()
            MemeSoundEffect.BRUH_DROP -> renderRecordScratchDrop()
            MemeSoundEffect.CRICKET_ROAR -> renderCricketRoar()
            MemeSoundEffect.CHAI_CHIME -> renderChaiChime()
        }
    }

    private fun renderAirhornHype(): ShortArray {
        val durationSec = 1.45
        val count = (SAMPLE_RATE * durationSec).toInt()
        val out = ShortArray(count)
        // Triple MLG hype airhorn bursts: short-short-long
        val bursts = listOf(0.0 to 0.20, 0.25 to 0.45, 0.52 to 1.38)
        for (i in 0 until count) {
            val t = i.toDouble() / SAMPLE_RATE
            val activeBurst = bursts.firstOrNull { t >= it.first && t <= it.second }
            if (activeBurst == null) {
                out[i] = 0
                continue
            }
            val localT = t - activeBurst.first
            val len = activeBurst.second - activeBurst.first
            val env = min(1.0, localT / 0.015) * min(1.0, (len - localT) / 0.04)
            // Detuned brass sawtooth cluster (~466Hz + 587Hz + 740Hz)
            val s1 = saw(466.0 * t) + 0.7 * saw(471.5 * t)
            val s2 = 0.65 * saw(587.3 * t) + 0.45 * saw(740.0 * t)
            val sample = (s1 + s2) * 0.26 * env
            out[i] = clampToShort(sample)
        }
        return out
    }

    private fun renderVineBoom(): ShortArray {
        val durationSec = 1.25
        val count = (SAMPLE_RATE * durationSec).toInt()
        val out = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / SAMPLE_RATE
            val freq = 110.0 * exp(-t * 5.2) + 36.0
            phase += 2.0 * PI * freq / SAMPLE_RATE
            val sub = sin(phase)
            val punch = sin(2.0 * PI * 180.0 * t) * exp(-t * 32.0) * 0.65
            val env = min(1.0, t / 0.005) * exp(-t * 2.8)
            val saturated = kotlin.math.tanh((sub * 1.65 + punch) * env)
            out[i] = clampToShort(saturated * 0.92)
        }
        return out
    }

    private fun renderSadViolin(): ShortArray {
        val durationSec = 1.85
        val count = (SAMPLE_RATE * durationSec).toInt()
        val out = ShortArray(count)
        // Dramatic descending minor melody (A4 -> G4 -> F4 -> E4) with warm vibrato
        val notes = listOf(
            Triple(0.0, 0.48, 440.0),
            Triple(0.48, 0.92, 392.0),
            Triple(0.92, 1.36, 349.23),
            Triple(1.36, 1.84, 329.63)
        )
        var phase = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / SAMPLE_RATE
            val note = notes.firstOrNull { t >= it.first && t < it.second } ?: notes.last()
            val localT = t - note.first
            val len = note.second - note.first
            val vibrato = 1.0 + 0.012 * sin(2.0 * PI * 5.6 * t)
            val freq = note.third * vibrato
            phase += 2.0 * PI * freq / SAMPLE_RATE
            val env = min(1.0, localT / 0.05) * min(1.0, (len - localT) / 0.07)
            val bowed = sin(phase) * 0.55 + sin(2 * phase) * 0.28 + sin(3 * phase) * 0.14
            out[i] = clampToShort(bowed * env * 0.85)
        }
        return out
    }

    private fun renderSigmaPhonk(): ShortArray {
        val durationSec = 1.55
        val count = (SAMPLE_RATE * durationSec).toInt()
        val out = ShortArray(count)
        // Iconic 808 cowbell melody + distorted bass hits
        val hits = listOf(
            0.00 to 560.0,
            0.22 to 560.0,
            0.44 to 660.0,
            0.66 to 560.0,
            0.88 to 740.0,
            1.10 to 660.0
        )
        for (i in 0 until count) {
            val t = i.toDouble() / SAMPLE_RATE
            var mix = 0.0
            for ((start, f) in hits) {
                val dt = t - start
                if (dt in 0.0..0.24) {
                    val env = exp(-dt * 14.0)
                    // Classic TR-808 dual-square cowbell timbre
                    val sq1 = if (sin(2 * PI * f * dt) >= 0) 1.0 else -1.0
                    val sq2 = if (sin(2 * PI * (f * 1.48) * dt) >= 0) 1.0 else -1.0
                    mix += (sq1 * 0.5 + sq2 * 0.5) * env * 0.38
                }
            }
            // Deep bass pulse on beats 0.0, 0.44, 0.88
            for (beatStart in listOf(0.0, 0.44, 0.88)) {
                val dt = t - beatStart
                if (dt in 0.0..0.38) {
                    val bassEnv = exp(-dt * 7.0)
                    mix += sin(2 * PI * 54.0 * dt) * bassEnv * 0.65
                }
            }
            out[i] = clampToShort(kotlin.math.tanh(mix * 1.35) * 0.88)
        }
        return out
    }

    private fun renderComedyDrum(): ShortArray {
        val durationSec = 1.35
        val count = (SAMPLE_RATE * durationSec).toInt()
        val out = ShortArray(count)
        val rng = Random(42)
        for (i in 0 until count) {
            val t = i.toDouble() / SAMPLE_RATE
            var sample = 0.0
            // Ba (tom 1)
            if (t in 0.0..0.18) {
                val env = exp(-t * 18.0)
                sample += sin(2 * PI * (150.0 - t * 220.0) * t) * env * 0.8
            }
            // Dum (tom 2)
            if (t in 0.22..0.44) {
                val dt = t - 0.22
                val env = exp(-dt * 16.0)
                sample += sin(2 * PI * (115.0 - dt * 150.0) * dt) * env * 0.85
            }
            // Tss! (bright splash cymbal)
            if (t >= 0.48) {
                val dt = t - 0.48
                val env = exp(-dt * 4.2)
                val noise = (rng.nextDouble() * 2.0 - 1.0)
                val metallic = sin(2 * PI * 4120.0 * dt) * 0.25 + sin(2 * PI * 6290.0 * dt) * 0.2
                sample += (noise * 0.6 + metallic) * env * 0.65
            }
            out[i] = clampToShort(sample)
        }
        return out
    }

    private fun renderRecordScratchDrop(): ShortArray {
        val durationSec = 1.25
        val count = (SAMPLE_RATE * durationSec).toInt()
        val out = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / SAMPLE_RATE
            val sample = if (t < 0.45) {
                // Fast vinyl zip scratch
                val freq = 260.0 + 980.0 * sin(2 * PI * 9.5 * t) * sin(2 * PI * 9.5 * t)
                phase += 2 * PI * freq / SAMPLE_RATE
                saw(phase / (2 * PI)) * min(1.0, t / 0.02) * 0.55
            } else {
                // Low "bruh" descending drop
                val dt = t - 0.45
                val freq = 145.0 * exp(-dt * 2.4) + 52.0
                phase += 2 * PI * freq / SAMPLE_RATE
                val env = min(1.0, dt / 0.01) * exp(-dt * 3.1)
                (sin(phase) * 0.7 + sin(2 * phase) * 0.25) * env * 0.9
            }
            out[i] = clampToShort(sample)
        }
        return out
    }

    private fun renderCricketRoar(): ShortArray {
        val durationSec = 1.55
        val count = (SAMPLE_RATE * durationSec).toInt()
        val out = ShortArray(count)
        val rng = Random(99)
        var lp = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / SAMPLE_RATE
            val env = min(1.0, t / 0.12) * min(1.0, (durationSec - t) / 0.35)
            // Warm crowd cheer noise + celebratory stadium trumpet chord (C5-E5-G5)
            val white = rng.nextDouble() * 2.0 - 1.0
            lp = lp * 0.86 + white * 0.14
            val fanfareEnv = if (t > 0.15) exp(-(t - 0.15) * 1.6) else 0.0
            val horn = (saw(523.25 * t) + saw(659.25 * t) + saw(783.99 * t)) * 0.16 * fanfareEnv
            out[i] = clampToShort((lp * 0.65 + horn) * env)
        }
        return out
    }

    private fun renderChaiChime(): ShortArray {
        val durationSec = 1.2
        val count = (SAMPLE_RATE * durationSec).toInt()
        val out = ShortArray(count)
        val notes = listOf(0.0 to 523.25, 0.14 to 659.25, 0.28 to 783.99, 0.44 to 1046.5)
        for (i in 0 until count) {
            val t = i.toDouble() / SAMPLE_RATE
            var mix = 0.0
            for ((start, freq) in notes) {
                val dt = t - start
                if (dt >= 0.0) {
                    val env = exp(-dt * 5.2)
                    mix += (sin(2 * PI * freq * dt) * 0.6 + sin(2 * PI * freq * 2.0 * dt) * 0.2) * env * 0.4
                }
            }
            out[i] = clampToShort(mix)
        }
        return out
    }

    private fun saw(cycles: Double): Double {
        val frac = cycles - kotlin.math.floor(cycles)
        return 2.0 * frac - 1.0
    }

    private fun clampToShort(sample: Double): Short {
        val clamped = sample.coerceIn(-0.98, 0.98)
        return (clamped * Short.MAX_VALUE).toInt().toShort()
    }

    private fun writeWavFile(file: File, samples: ShortArray) {
        val dataSize = samples.size * 2
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray(Charsets.US_ASCII))
            putInt(36 + dataSize)
            put("WAVE".toByteArray(Charsets.US_ASCII))
            put("fmt ".toByteArray(Charsets.US_ASCII))
            putInt(16) // PCM chunk size
            putShort(1) // PCM format
            putShort(1) // Mono
            putInt(SAMPLE_RATE)
            putInt(SAMPLE_RATE * 2) // Byte rate
            putShort(2) // Block align
            putShort(16) // Bits per sample
            put("data".toByteArray(Charsets.US_ASCII))
            putInt(dataSize)
        }

        val pcmBuffer = ByteBuffer.allocate(dataSize).order(ByteOrder.LITTLE_ENDIAN)
        for (s in samples) pcmBuffer.putShort(s)

        file.parentFile?.mkdirs()
        FileOutputStream(file).use { fos ->
            fos.write(header.array())
            fos.write(pcmBuffer.array())
        }
    }
}
