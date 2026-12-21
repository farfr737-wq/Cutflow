package com.cutflow.app

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.opengl.EGLSurface
import android.view.Surface
import kotlinx.coroutines.asCoroutineDispatcher
import java.util.concurrent.Executors
import kotlin.concurrent.thread
import kotlin.math.max

/**
 * Предпросмотр: тот же GL-композитор, что и при экспорте, но кадр рисуется прямо в SurfaceView
 * (без glReadPixels и без Bitmap — это главный источник тормозов в прошлой версии).
 * Все методы вызываются только через dispatcher (один GL-поток).
 */
class PreviewEngine(private val ctx: Context) {
    private val exec = Executors.newSingleThreadExecutor { Thread(it, "cutflow-gl") }
    val dispatcher = exec.asCoroutineDispatcher()

    private var egl: EglCore? = null
    private var dummy: EGLSurface? = null
    private var window: EGLSurface? = null
    private var comp: Compositor? = null
    private var cache: SourceCache? = null
    private var w = 0
    private var h = 0

    private fun ensureCore() {
        if (egl == null) {
            egl = EglCore(recordable = false)
            dummy = egl!!.pbuffer(1, 1)
            egl!!.makeCurrent(dummy!!)
            comp = Compositor(ctx)
            cache = SourceCache(ctx)
        }
    }

    fun attach(surface: Surface, width: Int, height: Int) {
        ensureCore()
        detach()
        window = egl!!.windowSurface(surface)
        w = width; h = height
    }

    fun detach() {
        val e = egl ?: return
        window?.let {
            e.makeCurrent(dummy!!)
            e.destroySurface(it)
        }
        window = null
    }

    val hasSurface: Boolean get() = window != null

    fun draw(p: Project, tUs: Long) {
        val e = egl ?: return
        val win = window ?: return
        e.makeCurrent(win)
        comp!!.render(p, tUs, w, h, p.starts(), cache!!)
        e.swap(win)
    }

    fun shutdown() {
        exec.execute {
            runCatching { egl?.makeCurrent(dummy!!) }
            runCatching { cache?.releaseAll() }
            runCatching { comp?.release() }
            runCatching { window?.let { egl?.destroySurface(it) } }
            runCatching { egl?.release() }
        }
        exec.shutdown()
    }
}

/** Звук предпросмотра: стримим готовый кусок микса в AudioTrack. Стоп/старт — не на UI-потоке. */
class AudioPreview {
    private var track: AudioTrack? = null
    private var writer: Thread? = null
    @Volatile private var running = false
    private var auditionTrack: AudioTrack? = null

    @Synchronized
    fun start(pcm: ShortArray, startFrame: Int) {
        stopInternal()
        val first = startFrame.coerceIn(0, pcm.size / 2) * 2
        val minBuf = AudioTrack.getMinBufferSize(AudioMixer.SR, AudioFormat.CHANNEL_OUT_STEREO, AudioFormat.ENCODING_PCM_16BIT)
        val t = AudioTrack.Builder()
            .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_MOVIE).build())
            .setAudioFormat(AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_16BIT).setSampleRate(AudioMixer.SR).setChannelMask(AudioFormat.CHANNEL_OUT_STEREO).build())
            .setBufferSizeInBytes(max(minBuf, AudioMixer.SR * 4 / 4))
            .setTransferMode(AudioTrack.MODE_STREAM)
            .build()
        track = t
        running = true
        t.play()
        writer = thread(isDaemon = true, name = "cutflow-audio") {
            var pos = first
            while (running && pos < pcm.size) {
                val n = minOf(8192, pcm.size - pos)
                val wr = runCatching { t.write(pcm, pos, n) }.getOrDefault(-1)
                if (wr < 0) break
                pos += wr
            }
        }
    }

    @Synchronized
    private fun stopInternal() {
        running = false
        val t = track
        val th = writer
        track = null; writer = null
        if (t != null) {
            runCatching { t.pause(); t.flush() }
            thread(isDaemon = true) {
                runCatching { th?.join(500) }
                runCatching { t.release() }
            }
        }
    }

    fun stop() = stopInternal()

    /** Прослушать звуковой эффект (моно, 44.1k). */
    fun audition(samples: ShortArray) {
        auditionTrack?.let { runCatching { it.stop(); it.release() } }
        if (samples.isEmpty()) return
        val t = AudioTrack.Builder()
            .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).build())
            .setAudioFormat(AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_16BIT).setSampleRate(AudioMixer.SR).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
            .setBufferSizeInBytes(samples.size * 2)
            .setTransferMode(AudioTrack.MODE_STATIC)
            .build()
        t.write(samples, 0, samples.size)
        t.play()
        auditionTrack = t
    }
}
