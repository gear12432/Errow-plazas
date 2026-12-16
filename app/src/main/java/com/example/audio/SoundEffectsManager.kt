package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

class SoundEffectsManager(context: Context) {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var soundPool: SoundPool? = null

    @Volatile
    private var enabled: Boolean = true

    @Volatile
    private var isReleased: Boolean = false

    private var clickId = 0
    private var launchId = 0
    private var blockedId = 0
    private var hintId = 0
    private var layerClearId = 0
    private var coinId = 0
    private var winId = 0
    private var gameOverId = 0

    init {
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_GAME)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        val pool = SoundPool.Builder()
            .setMaxStreams(6)
            .setAudioAttributes(attrs)
            .build()
        soundPool = pool

        scope.launch {
            runCatching {
                val dir = File(appContext.cacheDir, "errow_sfx_v2").apply { mkdirs() }
                clickId = loadWav(pool, File(dir, "sfx_click.wav"), synthesizeClick())
                launchId = loadWav(pool, File(dir, "sfx_launch.wav"), synthesizeLaunch())
                blockedId = loadWav(pool, File(dir, "sfx_blocked.wav"), synthesizeBlocked())
                hintId = loadWav(pool, File(dir, "sfx_hint.wav"), synthesizeHint())
                layerClearId = loadWav(pool, File(dir, "sfx_layer.wav"), synthesizeLayerClear())
                coinId = loadWav(pool, File(dir, "sfx_coin.wav"), synthesizeCoin())
                winId = loadWav(pool, File(dir, "sfx_win.wav"), synthesizeWin())
                gameOverId = loadWav(pool, File(dir, "sfx_gameover.wav"), synthesizeGameOver())
            }
        }
    }

    fun setEnabled(isEnabled: Boolean) {
        enabled = isEnabled
    }

    fun playClick() = play(clickId, volume = 0.72f, rate = 1.0f)

    fun playArrowLaunch(combo: Int) {
        val rate = (1.0f + (combo.coerceAtMost(9) * 0.05f)).coerceAtMost(1.45f)
        play(launchId, volume = 0.80f, rate = rate)
    }

    fun playBlocked() = play(blockedId, volume = 0.88f, rate = 1.0f)

    fun playHint() = play(hintId, volume = 0.75f, rate = 1.0f)

    fun playLayerClear() = play(layerClearId, volume = 0.84f, rate = 1.0f)

    fun playCoinCredit() = play(coinId, volume = 0.80f, rate = 1.0f)

    fun playLevelWin() = play(winId, volume = 0.90f, rate = 1.0f)

    fun playGameOver() = play(gameOverId, volume = 0.84f, rate = 1.0f)

    fun release() {
        isReleased = true
        scope.cancel()
        soundPool?.release()
        soundPool = null
    }

    private fun play(soundId: Int, volume: Float, rate: Float) {
        if (!enabled || isReleased || soundId == 0) return
        soundPool?.play(soundId, volume, volume, 1, 0, rate)
    }

    private fun loadWav(pool: SoundPool, file: File, samples: ShortArray): Int {
        if (isReleased) return 0
        writeWavFile(file, samples)
        return pool.load(file.absolutePath, 1)
    }

    private fun synthesizeClick(): ShortArray {
        val durationSec = 0.048
        val count = (SAMPLE_RATE * durationSec).toInt()
        return ShortArray(count) { i ->
            val t = i.toDouble() / SAMPLE_RATE
            val env = exp(-t * 72.0)
            val freq = 940.0 - 480.0 * (t / durationSec)
            val wave = sin(2.0 * PI * freq * t) + 0.3 * sin(2.0 * PI * freq * 2.1 * t)
            (wave * env * 23000.0).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
    }

    private fun synthesizeLaunch(): ShortArray {
        val durationSec = 0.145
        val count = (SAMPLE_RATE * durationSec).toInt()
        return ShortArray(count) { i ->
            val t = i.toDouble() / SAMPLE_RATE
            val env = sin(PI * (t / durationSec).coerceIn(0.0, 1.0)) * exp(-t * 11.5)
            val freq = 460.0 + 720.0 * (t / durationSec)
            val wave = sin(2.0 * PI * freq * t) + 0.22 * sin(2.0 * PI * (freq * 1.5) * t)
            (wave * env * 24000.0).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
    }

    private fun synthesizeBlocked(): ShortArray {
        val durationSec = 0.17
        val count = (SAMPLE_RATE * durationSec).toInt()
        return ShortArray(count) { i ->
            val t = i.toDouble() / SAMPLE_RATE
            val env = exp(-t * 20.0)
            val freq = 175.0 - 70.0 * (t / durationSec)
            val wave = sin(2.0 * PI * freq * t) + 0.45 * sin(2.0 * PI * (freq * 1.46) * t)
            (wave * env * 27000.0).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
    }

    private fun synthesizeHint(): ShortArray =
        synthesizeArpeggio(doubleArrayOf(783.99, 1046.50), noteSec = 0.08)

    private fun synthesizeLayerClear(): ShortArray =
        synthesizeArpeggio(doubleArrayOf(523.25, 659.25, 783.99), noteSec = 0.09)

    private fun synthesizeCoin(): ShortArray =
        synthesizeArpeggio(doubleArrayOf(987.77, 1318.51), noteSec = 0.105)

    private fun synthesizeWin(): ShortArray =
        synthesizeArpeggio(doubleArrayOf(523.25, 659.25, 783.99, 1046.50), noteSec = 0.11)

    private fun synthesizeGameOver(): ShortArray =
        synthesizeArpeggio(doubleArrayOf(392.00, 329.63, 261.63), noteSec = 0.145)

    private fun synthesizeArpeggio(notes: DoubleArray, noteSec: Double): ShortArray {
        val tailSec = 0.14
        val totalSec = notes.size * noteSec + tailSec
        val count = (SAMPLE_RATE * totalSec).toInt()
        val buffer = DoubleArray(count)

        notes.forEachIndexed { idx, freq ->
            val startSample = (idx * noteSec * SAMPLE_RATE).toInt()
            val noteLength = ((noteSec + tailSec) * SAMPLE_RATE).toInt()
            for (j in 0 until noteLength) {
                val pos = startSample + j
                if (pos >= count) break
                val t = j.toDouble() / SAMPLE_RATE
                val attack = (t / 0.008).coerceAtMost(1.0)
                val decay = exp(-t * 10.0)
                val sample = (sin(2.0 * PI * freq * t) + 0.28 * sin(2.0 * PI * freq * 2.0 * t)) * attack * decay
                buffer[pos] += sample
            }
        }

        return ShortArray(count) { i ->
            (buffer[i] * 17500.0).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
    }

    private fun writeWavFile(file: File, samples: ShortArray) {
        val dataSize = samples.size * 2
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray(Charsets.US_ASCII))
            putInt(36 + dataSize)
            put("WAVE".toByteArray(Charsets.US_ASCII))
            put("fmt ".toByteArray(Charsets.US_ASCII))
            putInt(16)
            putShort(1)
            putShort(1)
            putInt(SAMPLE_RATE)
            putInt(SAMPLE_RATE * 2)
            putShort(2)
            putShort(16)
            put("data".toByteArray(Charsets.US_ASCII))
            putInt(dataSize)
        }

        val pcmBytes = ByteBuffer.allocate(dataSize).order(ByteOrder.LITTLE_ENDIAN)
        for (sample in samples) {
            pcmBytes.putShort(sample)
        }

        FileOutputStream(file).use { fos ->
            fos.write(header.array())
            fos.write(pcmBytes.array())
        }
    }

    companion object {
        private const val SAMPLE_RATE = 22050
    }
}
