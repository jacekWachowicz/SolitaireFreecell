package com.solitaire.freecell.data

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.Collections
import java.util.concurrent.Executors
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

interface SoundManager {
    var enabled: Boolean

    fun playWin()
}

class NoOpSoundManager : SoundManager {
    override var enabled: Boolean = true

    override fun playWin() = Unit
}

class AndroidSoundManager(context: Context) : SoundManager {

    @Volatile
    override var enabled: Boolean = true

    private val appContext = context.applicationContext
    private val loadedIds: MutableSet<Int> = Collections.synchronizedSet(HashSet())
    private val loadExecutor = Executors.newSingleThreadExecutor()

    private val soundPool: SoundPool = SoundPool.Builder()
        .setMaxStreams(2)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build(),
        )
        .build()
        .apply {
            setOnLoadCompleteListener { _, sampleId, status ->
                if (status == 0) {
                    loadedIds.add(sampleId)
                }
            }
        }

    @Volatile private var winId: Int = 0

    init {
        loadExecutor.execute {
            runCatching {
                val sfxDir = File(appContext.cacheDir, "sfx_v1").apply { mkdirs() }
                val file = File(sfxDir, "win.wav")
                if (!file.exists() || file.length() < 64L) {
                    writeWavMono16(file, SAMPLE_RATE, synthesizeWin())
                }
                winId = soundPool.load(file.absolutePath, 1)
            }
        }
    }

    override fun playWin() {
        val id = winId
        if (!enabled || id == 0 || !loadedIds.contains(id)) return
        soundPool.play(id, 0.78f, 0.78f, 1, 0, 1f)
    }

    private fun synthesizeWin(): ShortArray {
        val notes = listOf(
            0.000 to 523.25, // C5
            0.090 to 659.25, // E5
            0.180 to 783.99, // G5
            0.270 to 1046.50, // C6
        )
        val n = (SAMPLE_RATE * 0.540).toInt()
        val out = ShortArray(n)
        for (i in 0 until n) {
            val t = i.toDouble() / SAMPLE_RATE
            var acc = 0.0
            for ((start, freq) in notes) {
                if (t >= start) {
                    val nt = t - start
                    val env = (1.0 - exp(-nt / 0.005)) * exp(-nt / 0.140)
                    val fundamental = sin(2.0 * PI * freq * nt) * 0.72
                    val harmonic = sin(2.0 * PI * (freq * 2.0) * nt) * 0.20 * exp(-nt / 0.060)
                    acc += (fundamental + harmonic) * env * 0.42
                }
            }
            out[i] = toPcm16(acc.coerceIn(-0.98, 0.98))
        }
        return out
    }

    private fun toPcm16(sample: Double): Short {
        return (sample.coerceIn(-1.0, 1.0) * 32767.0).toInt().toShort()
    }

    private fun writeWavMono16(file: File, sampleRate: Int, pcm: ShortArray) {
        val dataSize = pcm.size * 2
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray(Charsets.US_ASCII))
            putInt(36 + dataSize)
            put("WAVE".toByteArray(Charsets.US_ASCII))
            put("fmt ".toByteArray(Charsets.US_ASCII))
            putInt(16) // PCM chunk size
            putShort(1) // PCM format
            putShort(1) // Mono
            putInt(sampleRate)
            putInt(sampleRate * 2) // Byte rate
            putShort(2) // Block align
            putShort(16) // Bits per sample
            put("data".toByteArray(Charsets.US_ASCII))
            putInt(dataSize)
        }.array()

        val pcmBytes = ByteBuffer.allocate(dataSize).order(ByteOrder.LITTLE_ENDIAN)
        for (s in pcm) {
            pcmBytes.putShort(s)
        }

        FileOutputStream(file).use { fos ->
            fos.write(header)
            fos.write(pcmBytes.array())
        }
    }

    companion object {
        private const val SAMPLE_RATE = 44_100
    }
}
