package com.solitaire.freecell.data

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import androidx.compose.runtime.staticCompositionLocalOf
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.Collections
import java.util.concurrent.Executors
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

interface SoundManager {
    var enabled: Boolean

    fun playCardMove()
    fun playSmartMove()
    fun playShuffleTick()
    fun playFoundation()
    fun playUndo()
    fun playWin()
    fun playInvalid()
}

val LocalSolitaireSound = staticCompositionLocalOf<SoundManager?> { null }

class NoOpSoundManager : SoundManager {
    override var enabled: Boolean = true

    override fun playCardMove() = Unit
    override fun playSmartMove() = Unit
    override fun playShuffleTick() = Unit
    override fun playFoundation() = Unit
    override fun playUndo() = Unit
    override fun playWin() = Unit
    override fun playInvalid() = Unit
}

class AndroidSoundManager(context: Context) : SoundManager {

    @Volatile
    override var enabled: Boolean = true

    private val appContext = context.applicationContext
    private val loadedIds: MutableSet<Int> = Collections.synchronizedSet(HashSet())
    private val loadExecutor = Executors.newSingleThreadExecutor()

    private val soundPool: SoundPool = SoundPool.Builder()
        .setMaxStreams(6)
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

    @Volatile private var cardMoveId: Int = 0
    @Volatile private var smartMoveId: Int = 0
    @Volatile private var shuffleTickId: Int = 0
    @Volatile private var foundationId: Int = 0
    @Volatile private var undoId: Int = 0
    @Volatile private var invalidId: Int = 0
    @Volatile private var winId: Int = 0

    init {
        loadExecutor.execute {
            runCatching {
                val sfxDir = File(appContext.cacheDir, "sfx_v1").apply { mkdirs() }
                cardMoveId = loadSynth(sfxDir, "card_move.wav", 0.052) { synthesizeCardMove() }
                smartMoveId = loadSynth(sfxDir, "smart_move.wav", 0.095) { synthesizeSmartMove() }
                shuffleTickId = loadSynth(sfxDir, "shuffle_tick.wav", 0.028) { synthesizeShuffleTick() }
                foundationId = loadSynth(sfxDir, "foundation.wav", 0.145) { synthesizeFoundation() }
                undoId = loadSynth(sfxDir, "undo.wav", 0.058) { synthesizeUndo() }
                invalidId = loadSynth(sfxDir, "invalid.wav", 0.072) { synthesizeInvalid() }
                winId = loadSynth(sfxDir, "win.wav", 0.540) { synthesizeWin() }
            }
        }
    }

    override fun playCardMove() = play(cardMoveId, volume = 0.58f, rate = randomPitch(0.96f, 1.04f))

    override fun playSmartMove() = play(smartMoveId, volume = 0.72f, rate = randomPitch(0.98f, 1.04f))

    override fun playShuffleTick() = play(shuffleTickId, volume = 0.46f, rate = randomPitch(0.92f, 1.09f))

    override fun playFoundation() = play(foundationId, volume = 0.68f, rate = 1f)

    override fun playUndo() = play(undoId, volume = 0.52f, rate = 1f)

    override fun playWin() = play(winId, volume = 0.78f, rate = 1f)

    override fun playInvalid() = play(invalidId, volume = 0.44f, rate = 1f)

    private fun play(soundId: Int, volume: Float, rate: Float) {
        if (!enabled || soundId == 0 || !loadedIds.contains(soundId)) return
        soundPool.play(soundId, volume, volume, 1, 0, rate)
    }

    private fun randomPitch(min: Float, max: Float): Float {
        return min + Random.nextFloat() * (max - min)
    }

    private inline fun loadSynth(
        dir: File,
        fileName: String,
        @Suppress("UNUSED_PARAMETER") durationSec: Double,
        generator: () -> ShortArray,
    ): Int {
        val file = File(dir, fileName)
        if (!file.exists() || file.length() < 64L) {
            writeWavMono16(file, SAMPLE_RATE, generator())
        }
        return soundPool.load(file.absolutePath, 1)
    }

    private fun synthesizeCardMove(): ShortArray {
        val rng = Random(101)
        val n = (SAMPLE_RATE * 0.052).toInt()
        val out = ShortArray(n)
        var lp = 0.0
        for (i in 0 until n) {
            val t = i.toDouble() / SAMPLE_RATE
            val env = (1.0 - exp(-t / 0.0025)) * exp(-t / 0.012)
            val noise = rng.nextDouble(-1.0, 1.0)
            lp += 0.24 * (noise - lp)
            val body = sin(2.0 * PI * 185.0 * t) * exp(-t / 0.011) * 0.36
            val sample = (lp * 0.55 + body) * env
            out[i] = toPcm16(sample * 0.85)
        }
        return out
    }

    private fun synthesizeSmartMove(): ShortArray {
        val rng = Random(202)
        val n = (SAMPLE_RATE * 0.095).toInt()
        val out = ShortArray(n)
        var lp = 0.0
        var prevLp = 0.0
        for (i in 0 until n) {
            val t = i.toDouble() / SAMPLE_RATE
            val progress = i.toDouble() / n
            // Crisp whoosh followed by a soft card landing snap around t = 62ms
            val slideEnv = sin(PI * (progress / 0.78).coerceIn(0.0, 1.0)) * 0.65
            val snapT = (t - 0.060).coerceAtLeast(0.0)
            val snapEnv = if (t >= 0.060) (1.0 - exp(-snapT / 0.0018)) * exp(-snapT / 0.009) else 0.0
            val noise = rng.nextDouble(-1.0, 1.0)
            val cutoff = 0.14 + 0.30 * progress
            lp += cutoff * (noise - lp)
            val hp = noise - prevLp
            prevLp += 0.32 * (noise - prevLp)
            val tonalSlide = sin(2.0 * PI * (310.0 + 360.0 * progress) * t) * 0.20 * slideEnv
            val snapBody = sin(2.0 * PI * 240.0 * snapT) * snapEnv * 0.55
            val sample = (lp * 0.52 + hp * 0.14) * slideEnv + (hp * 0.42 + snapBody) * snapEnv + tonalSlide
            out[i] = toPcm16(sample * 0.88)
        }
        return out
    }

    private fun synthesizeShuffleTick(): ShortArray {
        val rng = Random(303)
        val n = (SAMPLE_RATE * 0.028).toInt()
        val out = ShortArray(n)
        var lp = 0.0
        for (i in 0 until n) {
            val t = i.toDouble() / SAMPLE_RATE
            val env = (1.0 - exp(-t / 0.0012)) * exp(-t / 0.0055)
            val noise = rng.nextDouble(-1.0, 1.0)
            lp += 0.38 * (noise - lp)
            val flick = sin(2.0 * PI * 520.0 * t) * 0.25
            val sample = (lp * 0.72 + flick) * env
            out[i] = toPcm16(sample * 0.82)
        }
        return out
    }

    private fun synthesizeFoundation(): ShortArray {
        val rng = Random(404)
        val n = (SAMPLE_RATE * 0.145).toInt()
        val out = ShortArray(n)
        var lp = 0.0
        for (i in 0 until n) {
            val t = i.toDouble() / SAMPLE_RATE
            val clickEnv = (1.0 - exp(-t / 0.0015)) * exp(-t / 0.008)
            val toneEnv = (1.0 - exp(-t / 0.004)) * exp(-t / 0.048)
            val noise = rng.nextDouble(-1.0, 1.0)
            lp += 0.28 * (noise - lp)
            val note1 = sin(2.0 * PI * 659.25 * t) * 0.45
            val note2 = if (t >= 0.032) {
                val t2 = t - 0.032
                sin(2.0 * PI * 880.0 * t2) * exp(-t2 / 0.050) * 0.45
            } else {
                0.0
            }
            val sample = lp * clickEnv * 0.35 + note1 * toneEnv + note2
            out[i] = toPcm16(sample * 0.78)
        }
        return out
    }

    private fun synthesizeUndo(): ShortArray {
        val rng = Random(505)
        val n = (SAMPLE_RATE * 0.058).toInt()
        val out = ShortArray(n)
        var lp = 0.0
        for (i in 0 until n) {
            val t = i.toDouble() / SAMPLE_RATE
            val env = (1.0 - exp(-t / 0.0025)) * exp(-t / 0.015)
            val freq = 340.0 - 150.0 * (i.toDouble() / n)
            val noise = rng.nextDouble(-1.0, 1.0)
            lp += 0.20 * (noise - lp)
            val tone = sin(2.0 * PI * freq * t) * 0.38
            out[i] = toPcm16((lp * 0.45 + tone) * env * 0.80)
        }
        return out
    }

    private fun synthesizeInvalid(): ShortArray {
        val n = (SAMPLE_RATE * 0.072).toInt()
        val out = ShortArray(n)
        for (i in 0 until n) {
            val t = i.toDouble() / SAMPLE_RATE
            val env = (1.0 - exp(-t / 0.003)) * exp(-t / 0.022)
            val thud = sin(2.0 * PI * 135.0 * t) * 0.7 + sin(2.0 * PI * 92.0 * t) * 0.3
            out[i] = toPcm16(thud * env * 0.65)
        }
        return out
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
