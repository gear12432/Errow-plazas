package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * Gentle procedural background music loop synthesized cleanly with zero asset bloat.
 */
class BackgroundMusicManager {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var playJob: Job? = null

    @Volatile
    private var enabled: Boolean = true

    @Volatile
    private var inGame: Boolean = false

    @Volatile
    private var isReleased: Boolean = false

    fun setEnabled(isEnabled: Boolean) {
        enabled = isEnabled
        refreshPlayback()
    }

    fun setInGame(active: Boolean) {
        inGame = active
        refreshPlayback()
    }

    private fun refreshPlayback() {
        if (!isReleased && enabled && inGame) {
            if (playJob?.isActive != true) {
                playJob = scope.launch { runLoop() }
            }
        } else {
            playJob?.cancel()
            playJob = null
        }
    }

    private fun runLoop() {
        val sampleRate = 22050
        val loopSamples = buildAmbientLoop(sampleRate)
        val minBuf = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(4096)

        val track = runCatching {
            AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .build()
                )
                .setTransferMode(AudioTrack.MODE_STREAM)
                .setBufferSizeInBytes(maxOf(minBuf, sampleRate))
                .build()
        }.getOrNull() ?: return

        try {
            track.setVolume(0.20f)
            track.play()
            while (scope.isActive && enabled && inGame && !isReleased) {
                val written = track.write(loopSamples, 0, loopSamples.size)
                if (written < 0) break
            }
        } catch (_: Throwable) {
            // Audio device unavailable on headless test/emulator environments
        } finally {
            runCatching {
                track.pause()
                track.flush()
                track.release()
            }
        }
    }

    private fun buildAmbientLoop(sampleRate: Int): ShortArray {
        val bpmSec = 0.72
        // Soft pentatonic C major calm puzzle chord progression
        val chords = listOf(
            doubleArrayOf(261.63, 329.63, 392.00),
            doubleArrayOf(220.00, 261.63, 329.63),
            doubleArrayOf(174.61, 220.00, 261.63),
            doubleArrayOf(196.00, 246.94, 293.66)
        )
        val chordSamples = (sampleRate * bpmSec * 2.0).toInt()
        val total = chordSamples * chords.size
        val out = ShortArray(total)

        chords.forEachIndexed { cIdx, freqs ->
            val start = cIdx * chordSamples
            for (i in 0 until chordSamples) {
                val t = i.toDouble() / sampleRate
                val fadeIn = (t / 0.14).coerceAtMost(1.0)
                val fadeOut = exp(-t * 1.15)
                var sum = 0.0
                freqs.forEach { f ->
                    sum += sin(2.0 * PI * f * t) * 0.28 + sin(2.0 * PI * (f * 2.0) * t) * 0.06
                }
                val sample = (sum * fadeIn * fadeOut * 6500.0)
                    .toInt()
                    .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                out[start + i] = sample.toShort()
            }
        }
        return out
    }

    fun release() {
        isReleased = true
        playJob?.cancel()
        playJob = null
        scope.cancel()
    }
}

class HapticFeedbackHelper(context: Context) {
    private val appContext = context.applicationContext

    @Volatile
    private var enabled: Boolean = true

    fun setEnabled(isEnabled: Boolean) {
        enabled = isEnabled
    }

    fun tapLight() = vibrate(durationMs = 16L, amplitude = 90)
    fun errorBump() = vibrate(durationMs = 45L, amplitude = 170)
    fun successPulse() = vibrate(durationMs = 65L, amplitude = 210)

    private fun vibrate(durationMs: Long, amplitude: Int) {
        if (!enabled) return
        runCatching {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                appContext.getSystemService(VibratorManager::class.java)?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                appContext.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            } ?: return
            if (!vibrator.hasVibrator()) return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createOneShot(durationMs, amplitude.coerceIn(1, 255)))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(durationMs)
            }
        }
    }
}
