package com.okanm.folio.focus

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

private const val Rate = 44_100

/**
 * Ortam sesleri — ses dosyası olmadan, gerçek zamanlı üretilir (prototipteki WebAudio karşılığı).
 * Yağmur: yüksek geçiren pembe gürültü · Kafe: alçak geçiren kahverengi gürültü ·
 * Orman: bant geçiren pembe gürültü · Beyaz gürültü: süzgeçsiz.
 */
@Singleton
class AmbientPlayer @Inject constructor() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var job: Job? = null
    private var track: AudioTrack? = null
    private var current: Ambient? = null
    @Volatile private var target = 0f

    fun play(type: Ambient, volume: Float) {
        target = volume
        if (current == type && job?.isActive == true) return
        stop()
        current = type
        val buf = AudioTrack.getMinBufferSize(Rate, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_FLOAT)
        val t = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build(),
            )
            .setAudioFormat(
                AudioFormat.Builder().setSampleRate(Rate).setEncoding(AudioFormat.ENCODING_PCM_FLOAT)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build(),
            )
            .setBufferSizeInBytes(buf * 4)
            .setTransferMode(AudioTrack.MODE_STREAM)
            .build()
        track = t
        t.play()
        job = scope.launch {
            val gen = Generator(type)
            val chunk = FloatArray(2048)
            var gain = 0f
            while (isActive) {
                for (i in chunk.indices) {
                    gain += (target - gain) * 0.00005f // yumuşak açılış ve ses değişimi
                    chunk[i] = gen.next() * gain
                }
                t.write(chunk, 0, chunk.size, AudioTrack.WRITE_BLOCKING)
            }
        }
    }

    fun setVolume(volume: Float) {
        target = volume
    }

    fun stop() {
        val j = job
        val t = track
        job = null
        track = null
        current = null
        if (j == null || t == null) return
        // Kısa bir sönümleme ile kapat; tıklama sesi olmasın.
        target = 0f
        scope.launch {
            delay(250)
            j.cancel()
            runCatching {
                t.pause()
                t.flush()
                t.release()
            }
        }
    }

    /** Gürültü üreteci + ikinci dereceden süzgeç (biquad). */
    private class Generator(private val type: Ambient) {
        private val rnd = Random(System.nanoTime())
        private var b0 = 0f; private var b1 = 0f; private var b2 = 0f; private var b3 = 0f
        private var b4 = 0f; private var b5 = 0f; private var b6 = 0f; private var brown = 0f
        private var x1 = 0f; private var x2 = 0f; private var y1 = 0f; private var y2 = 0f
        private val k: FloatArray = when (type) {
            Ambient.Rain -> biquad("hp", 450.0, 0.707)
            Ambient.Cafe -> biquad("lp", 900.0, 0.707)
            Ambient.Forest -> biquad("bp", 2200.0, 0.5)
            Ambient.Noise -> floatArrayOf(1f, 0f, 0f, 0f, 0f)
        }

        fun next(): Float {
            val w = rnd.nextFloat() * 2 - 1
            val x = when (type) {
                Ambient.Noise -> w * 0.4f
                Ambient.Cafe -> {
                    brown = (brown + 0.02f * w) / 1.02f
                    brown * 3.5f
                }
                else -> {
                    // Pembe gürültü (Paul Kellet)
                    b0 = 0.99886f * b0 + w * 0.0555179f
                    b1 = 0.99332f * b1 + w * 0.0750759f
                    b2 = 0.969f * b2 + w * 0.153852f
                    b3 = 0.8665f * b3 + w * 0.3104856f
                    b4 = 0.55f * b4 + w * 0.5329522f
                    b5 = -0.7616f * b5 - w * 0.016898f
                    val p = (b0 + b1 + b2 + b3 + b4 + b5 + b6 + w * 0.5362f) * 0.11f
                    b6 = w * 0.115926f
                    p
                }
            }
            val y = k[0] * x + k[1] * x1 + k[2] * x2 - k[3] * y1 - k[4] * y2
            x2 = x1; x1 = x; y2 = y1; y1 = y
            return y.coerceIn(-1f, 1f)
        }

        /** RBJ ses kitabı katsayıları: [b0, b1, b2, a1, a2] (a0'a bölünmüş). */
        private fun biquad(kind: String, f: Double, q: Double): FloatArray {
            val w0 = 2 * PI * f / Rate
            val alpha = sin(w0) / (2 * q)
            val c = cos(w0)
            val (b0, b1, b2) = when (kind) {
                "hp" -> Triple((1 + c) / 2, -(1 + c), (1 + c) / 2)
                "lp" -> Triple((1 - c) / 2, 1 - c, (1 - c) / 2)
                else -> Triple(alpha, 0.0, -alpha)
            }
            val a0 = 1 + alpha
            return floatArrayOf((b0 / a0).toFloat(), (b1 / a0).toFloat(), (b2 / a0).toFloat(), (-2 * c / a0).toFloat(), ((1 - alpha) / a0).toFloat())
        }
    }
}

/** Oturum sonu iki notalı zil (660 Hz + 880 Hz). */
object Chime {
    fun play() {
        val len = (Rate * 1.3).toInt()
        val data = FloatArray(len)
        listOf(660.0 to 0.0, 880.0 to 0.18).forEach { (freq, startSec) ->
            val s0 = (startSec * Rate).toInt()
            for (i in 0 until (Rate * 1.0).toInt()) {
                val t = i / Rate.toDouble()
                val env = if (t < 0.02) t / 0.02 else exp(-(t - 0.02) * 6.5)
                val idx = s0 + i
                if (idx < len) data[idx] += (sin(2 * PI * freq * t) * env * 0.18).toFloat()
            }
        }
        runCatching {
            val t = AudioTrack.Builder()
                .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_NOTIFICATION_EVENT).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build())
                .setAudioFormat(AudioFormat.Builder().setSampleRate(Rate).setEncoding(AudioFormat.ENCODING_PCM_FLOAT).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
                .setBufferSizeInBytes(len * 4)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()
            t.write(data, 0, len, AudioTrack.WRITE_BLOCKING)
            t.play()
            CoroutineScope(Dispatchers.Default).launch {
                delay(1600)
                t.release()
            }
        }
    }
}
