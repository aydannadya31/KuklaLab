package com.example.engine

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import java.util.concurrent.Executors
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

enum class SoundEffect {
    BOUNCE,
    IMPACT,
    POP,
    WHOOSH,
    SCORE,
    BEAT_TICK
}

/**
 * Lightweight zero-asset procedural PCM audio & haptics engine.
 * Synthesizes clean bounce, impact, pop, whoosh, score chime, and beat-sync percussion clips in memory.
 */
class StudioSoundEngine(context: Context) {

    private val appContext = context.applicationContext
    private val sampleRate = 22050
    private val executor = Executors.newSingleThreadExecutor()

    private val clips: Map<SoundEffect, ShortArray> by lazy {
        mapOf(
            SoundEffect.BOUNCE to synthSweep(180.0, 560.0, 0.16, 0.45),
            SoundEffect.IMPACT to synthThud(140.0, 48.0, 0.11, 0.55),
            SoundEffect.POP to synthSweep(420.0, 740.0, 0.06, 0.35),
            SoundEffect.WHOOSH to synthSweep(520.0, 120.0, 0.20, 0.40),
            SoundEffect.SCORE to synthChime(660.0, 990.0, 0.22, 0.42),
            SoundEffect.BEAT_TICK to synthThud(110.0, 55.0, 0.065, 0.30)
        )
    }

    private var lastPlayMs = 0L

    fun play(effect: SoundEffect, soundEnabled: Boolean) {
        if (!soundEnabled) return
        val now = System.currentTimeMillis()
        if (effect == SoundEffect.IMPACT && now - lastPlayMs < 110L) return
        lastPlayMs = now

        executor.execute {
            try {
                val pcm = clips[effect] ?: return@execute
                val minBuf = AudioTrack.getMinBufferSize(
                    sampleRate,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT
                )
                val bufBytes = maxOf(minBuf, pcm.size * 2)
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
                    .setBufferSizeInBytes(bufBytes)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()

                track.write(pcm, 0, pcm.size)
                track.play()
                val sleepMs = ((pcm.size * 1000L) / sampleRate) + 25L
                Thread.sleep(sleepMs)
                track.stop()
                track.release()
            } catch (_: Exception) {
                // Ignore audio hardware unavailability on headless/muted devices
            }
        }
    }

    fun vibrate(enabled: Boolean, strong: Boolean = false) {
        if (!enabled) return
        try {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = appContext.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                vm?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                appContext.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            } ?: return

            if (!vibrator.hasVibrator()) return
            val ms = if (strong) 34L else 16L
            val amp = if (strong) 170 else 95
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createOneShot(ms, amp))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(ms)
            }
        } catch (_: Exception) {
            // Safely ignore missing vibrator
        }
    }

    private fun synthSweep(startHz: Double, endHz: Double, durSec: Double, gain: Double): ShortArray {
        val count = (sampleRate * durSec).toInt().coerceAtLeast(1)
        val out = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / count
            val freq = startHz + (endHz - startHz) * t
            val env = sin(PI * t) * exp(-t * 2.2)
            phase += 2.0 * PI * freq / sampleRate
            out[i] = (sin(phase) * env * gain * Short.MAX_VALUE).toInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }

    private fun synthThud(startHz: Double, endHz: Double, durSec: Double, gain: Double): ShortArray {
        val count = (sampleRate * durSec).toInt().coerceAtLeast(1)
        val out = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / count
            val freq = startHz * exp(-t * 2.5) + endHz
            val env = exp(-t * 5.2)
            phase += 2.0 * PI * freq / sampleRate
            out[i] = (sin(phase) * env * gain * Short.MAX_VALUE).toInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }

    private fun synthChime(f1: Double, f2: Double, durSec: Double, gain: Double): ShortArray {
        val count = (sampleRate * durSec).toInt().coerceAtLeast(1)
        val out = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toDouble() / count
            val freq = if (t < 0.45) f1 else f2
            val env = exp(-t * 3.0)
            val s = sin(2.0 * PI * freq * (i.toDouble() / sampleRate)) +
                0.35 * sin(2.0 * PI * (freq * 1.5) * (i.toDouble() / sampleRate))
            out[i] = (s * env * gain * Short.MAX_VALUE * 0.7).toInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }
}
