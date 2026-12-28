package com.example.game

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import java.util.concurrent.Executors
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/**
 * Lightweight procedural PCM synthesizer for crisp, tactile game SFX without bundled audio files.
 * All synthesis and playback run safely off the UI thread.
 */
class ProceduralAudio {

    @Volatile
    var enabled: Boolean = true

    private val executor = Executors.newSingleThreadExecutor()
    private val sampleRate = 22050
    private val rng = Random(99)

    enum class Sfx {
        BITE,
        FLAME,
        VENOM,
        ROAR,
        TAIL_WHIP,
        EAT,
        HURT,
        EVOLVE,
        BOSS_DOWN,
    }

    fun play(sfx: Sfx) {
        if (!enabled) return
        executor.execute {
            runCatching {
                val samples = when (sfx) {
                    Sfx.BITE -> synthBite()
                    Sfx.FLAME -> synthFlame()
                    Sfx.VENOM -> synthHiss()
                    Sfx.ROAR -> synthRoar()
                    Sfx.TAIL_WHIP -> synthWhip()
                    Sfx.EAT -> synthEat()
                    Sfx.HURT -> synthHurt()
                    Sfx.EVOLVE -> synthEvolve()
                    Sfx.BOSS_DOWN -> synthBossDown()
                }
                emitPcm(samples)
            }
        }
    }

    private fun emitPcm(samples: ShortArray) {
        val track = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(sampleRate)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
            )
            .setBufferSizeInBytes(samples.size * 2)
            .setTransferMode(AudioTrack.MODE_STATIC)
            .build()
        track.write(samples, 0, samples.size)
        track.play()
        // Auto-release after duration
        Thread.sleep((samples.size * 1000L / sampleRate) + 40L)
        track.release()
    }

    private fun synthBite(): ShortArray {
        val n = (sampleRate * 0.14f).toInt()
        return ShortArray(n) { i ->
            val t = i.toFloat() / sampleRate
            val env = exp(-t * 28f)
            val snap = sin(2.0 * PI * (180.0 - t * 650.0) * t)
            val crunch = (rng.nextFloat() * 2f - 1f) * 0.45f
            ((snap * 0.65 + crunch) * env * 18000).toInt().coerceIn(-32768, 32767).toShort()
        }
    }

    private fun synthFlame(): ShortArray {
        val n = (sampleRate * 0.24f).toInt()
        var low = 0f
        return ShortArray(n) { i ->
            val t = i.toFloat() / sampleRate
            val env = (t / 0.04f).coerceAtMost(1f) * exp(-t * 9f)
            val noise = rng.nextFloat() * 2f - 1f
            low = low * 0.82f + noise * 0.18f
            val rumble = sin(2.0 * PI * 95.0 * t).toFloat() * 0.25f
            ((low * 1.4f + rumble) * env * 16500).toInt().coerceIn(-32768, 32767).toShort()
        }
    }

    private fun synthHiss(): ShortArray {
        val n = (sampleRate * 0.20f).toInt()
        return ShortArray(n) { i ->
            val t = i.toFloat() / sampleRate
            val env = (t / 0.03f).coerceAtMost(1f) * exp(-t * 11f)
            val noise = rng.nextFloat() * 2f - 1f
            val sibilant = sin(2.0 * PI * 2400.0 * t).toFloat() * 0.25f
            ((noise * 0.7f + sibilant) * env * 12000).toInt().coerceIn(-32768, 32767).toShort()
        }
    }

    private fun synthRoar(): ShortArray {
        val n = (sampleRate * 0.36f).toInt()
        var low = 0f
        return ShortArray(n) { i ->
            val t = i.toFloat() / sampleRate
            val env = (t / 0.05f).coerceAtMost(1f) * exp(-t * 4.5f)
            val freq = 110.0 - t * 145.0
            val growl = sin(2.0 * PI * freq.coerceAtLeast(45.0) * t) +
                0.5 * sin(2.0 * PI * (freq.coerceAtLeast(45.0) * 1.5) * t)
            val noise = rng.nextFloat() * 2f - 1f
            low = low * 0.75f + noise * 0.25f
            ((growl * 0.55 + low * 0.5) * env * 19000).toInt().coerceIn(-32768, 32767).toShort()
        }
    }

    private fun synthWhip(): ShortArray {
        val n = (sampleRate * 0.16f).toInt()
        return ShortArray(n) { i ->
            val t = i.toFloat() / sampleRate
            val env = exp(-t * 20f)
            val whoosh = sin(2.0 * PI * (420.0 - t * 1900.0).coerceAtLeast(90.0) * t)
            val crack = if (t < 0.03f) (rng.nextFloat() * 2f - 1f) * 0.6f else 0f
            ((whoosh * 0.65 + crack) * env * 17000).toInt().coerceIn(-32768, 32767).toShort()
        }
    }

    private fun synthEat(): ShortArray {
        val n = (sampleRate * 0.12f).toInt()
        return ShortArray(n) { i ->
            val t = i.toFloat() / sampleRate
            val env = exp(-t * 22f)
            val pop = sin(2.0 * PI * (360.0 + t * 1800.0) * t)
            (pop * env * 13000).toInt().coerceIn(-32768, 32767).toShort()
        }
    }

    private fun synthHurt(): ShortArray {
        val n = (sampleRate * 0.14f).toInt()
        return ShortArray(n) { i ->
            val t = i.toFloat() / sampleRate
            val env = exp(-t * 24f)
            val thud = sin(2.0 * PI * (135.0 - t * 480.0).coerceAtLeast(50.0) * t)
            (thud * env * 16000).toInt().coerceIn(-32768, 32767).toShort()
        }
    }

    private fun synthEvolve(): ShortArray {
        val notes = listOf(440.0, 554.37, 659.25, 880.0)
        val seg = (sampleRate * 0.095f).toInt()
        return ShortArray(notes.size * seg) { idx ->
            val nIdx = idx / seg
            val local = (idx % seg).toFloat() / sampleRate
            val env = exp(-local * 7.5f)
            val tone = sin(2.0 * PI * notes[nIdx] * local) +
                0.35 * sin(2.0 * PI * notes[nIdx] * 2.0 * local)
            (tone * env * 11000).toInt().coerceIn(-32768, 32767).toShort()
        }
    }

    private fun synthBossDown(): ShortArray {
        val notes = listOf(261.63, 329.63, 392.0, 523.25)
        val seg = (sampleRate * 0.13f).toInt()
        return ShortArray(notes.size * seg) { idx ->
            val nIdx = idx / seg
            val local = (idx % seg).toFloat() / sampleRate
            val env = exp(-local * 5.0f)
            val tone = sin(2.0 * PI * notes[nIdx] * local) +
                0.4 * sin(2.0 * PI * (notes[nIdx] * 0.5) * local)
            (tone * env * 14000).toInt().coerceIn(-32768, 32767).toShort()
        }
    }

    fun release() {
        executor.shutdownNow()
    }
}
