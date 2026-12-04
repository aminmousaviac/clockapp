package ir.clockapp.engine.alarm

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.media.ToneGenerator
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import android.os.UserManager
import android.util.Log
import ir.clockapp.engine.music.*
import java.io.File
import java.io.FileOutputStream
import kotlin.math.PI
import kotlin.math.sin

/** One audio owner; all methods called on the service's main thread. */
internal class AlarmAudio(private val context: Context) {
    private val handler = Handler(Looper.getMainLooper())
    private var player: MediaPlayer? = null
    private var tone: ToneGenerator? = null
    private var music: MusicPlayer? = null
    private var playlist: Playlist? = null
    private val failedTracks = mutableSetOf<String>()
    private var musicAttempt = 0
    private var consecutiveFailures = 0
    private var failureWindowStart = 0L
    private var occurrenceToken = ""
    private var focus: AudioFocusRequest? = null
    private val manager = context.getSystemService(AudioManager::class.java)
    private var generation = 0
    private var started = 0L
    private var spec: AlarmSpec? = null
    private val attributes = AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM)
        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build()

    fun start(value: AlarmSpec, token: String = "") {
        stop()
        spec = value
        occurrenceToken = token
        started = SystemClock.elapsedRealtime()
        val g = generation
        focus = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
            .setAudioAttributes(attributes).setOnAudioFocusChangeListener { }.build()
        runCatching { manager.requestAudioFocus(focus!!) }
        val unlocked = context.getSystemService(UserManager::class.java).isUserUnlocked
        if (unlocked && !value.test && value.timerDurationMs==0L && LocalMusic.allowed(context)) {
            playlist = runCatching {
                val id = AlarmEngine.playlist(context, value)
                MusicStore.playlists(context).firstOrNull { it.id == id && it.entries.isNotEmpty() }
            }.getOrNull()
            if (playlist != null) {
                playMusic(g)
                return
            }
        }
        systemOrFallback(g)
    }

    private fun systemOrFallback(g: Int) {
        if (g != generation) return
        handler.removeCallbacksAndMessages(null)
        musicAttempt++
        ir.clockapp.engine.ring.RingUiState.track(occurrenceToken,null)
        runCatching { music?.release() }; music = null; playlist = null
        val unlocked = context.getSystemService(UserManager::class.java).isUserUnlocked
        if (spec?.builtInTone != true && unlocked) {
            val uri = runCatching { RingtoneManager.getActualDefaultRingtoneUri(context, RingtoneManager.TYPE_ALARM) }.getOrNull()
            if (uri != null && open(g, false) { it.setDataSource(context, uri) }) return
        }
        fallback(g)
    }

    private fun playMusic(g: Int) {
        if (g != generation) return
        val list = playlist ?: return systemOrFallback(g)
        // Do not let an entirely unreadable library delay the emergency alarm indefinitely.
        if (consecutiveFailures >= 8 || (failureWindowStart > 0 && SystemClock.elapsedRealtime() - failureWindowStart >= 8000)) return systemOrFallback(g)
        if (failureWindowStart == 0L) failureWindowStart = SystemClock.elapsedRealtime()
        val entry = runCatching { MusicStore.select(context, list, failedTracks) }.getOrNull()
            ?: return systemOrFallback(g)
        val attempt = ++musicAttempt
        handler.removeCallbacksAndMessages(null)
        runCatching { music?.release() }; music = null
        fun fail() {
            if (g != generation || attempt != musicAttempt) return
            musicAttempt++
            failedTracks.add(entry.track.uri); consecutiveFailures++
            handler.post { playMusic(g) }
        }
        try {
            val clip = list.rule(entry).resolve(entry.track.durationMs)
            val p = MusicPlayer(context, true)
            music = p
            p.volume(level())
            val watchdog = Runnable { fail() }
            handler.postDelayed(watchdog, minOf(5000L, (8000L - (SystemClock.elapsedRealtime() - failureWindowStart)).coerceAtLeast(1L)))
            p.play(entry.track, clip, list.endBehavior == EndBehavior.REPEAT,
                onEnd = {
                    handler.post {
                        if (g == generation && attempt == musicAttempt) {
                            if (list.endBehavior == EndBehavior.NEXT) playMusic(g) else fail()
                        }
                    }
                },
                onError = { handler.post { fail() } },
                onReady = {
                    if (g == generation && attempt == musicAttempt) {
                        handler.removeCallbacks(watchdog)
                        consecutiveFailures = 0
                        failureWindowStart = 0
                        ir.clockapp.engine.ring.RingUiState.track(occurrenceToken,entry.track.title)
                        runCatching { MusicStore.recordReady(context, occurrenceToken, list.id, entry.track, clip) }
                    }
                })
            ramp(g)
        } catch (_: Exception) { fail() }
    }

    private fun level(): Float {
        val a = spec ?: return 0f
        val ratio = if (a.rampSeconds == 0) 1f else
            ((SystemClock.elapsedRealtime() - started) / (a.rampSeconds * 1000f)).coerceIn(0.08f, 1f)
        // Scale the alarm stream; never change the user's global volume or DND.
        return a.volume / 100f * ratio
    }

    private fun open(g: Int, fallback: Boolean, source: (MediaPlayer) -> Unit): Boolean {
        var p: MediaPlayer? = null
        return try {
            val m = MediaPlayer()
            p = m
            player = m
            m.setAudioAttributes(attributes)
            m.setWakeMode(context, PowerManager.PARTIAL_WAKE_LOCK)
            source(m)
            m.isLooping = true
            m.setOnPreparedListener {
                if (g == generation && player === it) {
                    try {
                        it.setVolume(level(), level()); it.start(); ramp(g)
                    } catch (e: Exception) { recover(g, fallback) }
                }
            }
            m.setOnErrorListener { _, _, _ -> recover(g, fallback); true }
            m.prepareAsync()
            true
        } catch (e: Exception) {
            runCatching { p?.release() }; if (player === p) player = null
            Log.w("ClockApp", "Alarm audio source failed", e)
            false
        }
    }

    private fun ramp(g: Int) {
        if (g != generation) return
        runCatching { player?.setVolume(level(), level()); music?.volume(level()) }
        if (spec != null) handler.postDelayed({ ramp(g) }, 500)
    }

    private fun recover(g: Int, alreadyFallback: Boolean) {
        if (g != generation) return
        runCatching { player?.release() }; player = null
        handler.removeCallbacksAndMessages(null)
        if (alreadyFallback) startTone(g) else fallback(g)
    }

    private fun fallback(g: Int) {
        if (g != generation) return
        val file = runCatching { fallbackWave() }.getOrNull()
        if (file != null && open(g, true) { it.setDataSource(file.absolutePath) }) return
        startTone(g)
    }

    // Final emergency audio path if MediaPlayer or storage is unavailable.
    private fun startTone(g: Int) {
        if (g != generation) return
        runCatching {
            tone?.release()
            tone = ToneGenerator(AudioManager.STREAM_ALARM, (level() * 100).toInt().coerceIn(1, 100))
            tone?.startTone(ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD, 800)
        }
        handler.postDelayed({ if (g == generation) startTone(g) }, 1200)
    }

    /** Generate a self-contained, copyright-free PCM alert for direct boot and fallback. */
    private fun fallbackWave(): File {
        val dir = context.createDeviceProtectedStorageContext().filesDir
        val file = File(dir, "clockapp_alarm_v1.wav")
        val rate = 22050
        val samples = rate * 2
        if (file.length() == 44L + samples * 2L) return file
        val temp = File(dir, "clockapp_alarm_v1.tmp")
        FileOutputStream(temp).buffered().use { out ->
            fun ascii(s: String) = out.write(s.toByteArray(Charsets.US_ASCII))
            fun le(value: Int, bytes: Int) { repeat(bytes) { out.write((value shr (8 * it)) and 255) } }
            ascii("RIFF"); le(36 + samples * 2, 4); ascii("WAVEfmt "); le(16, 4)
            le(1, 2); le(1, 2); le(rate, 4); le(rate * 2, 4); le(2, 2); le(16, 2)
            ascii("data"); le(samples * 2, 4)
            for (i in 0 until samples) {
                val t = i.toDouble() / rate
                val phase = t % 0.5
                val envelope = if (phase < 0.32) minOf(1.0, phase / 0.025, (0.32 - phase) / 0.025).coerceAtLeast(0.0) else 0.0
                val frequency = if (t < 1) 660.0 else 880.0
                le((sin(2 * PI * frequency * t) * envelope * 23000).toInt(), 2)
            }
        }
        check(temp.renameTo(file))
        return file
    }

    fun stop() {
        generation++
        handler.removeCallbacksAndMessages(null)
        musicAttempt++
        runCatching { music?.release() }; music = null; playlist = null; failedTracks.clear(); consecutiveFailures = 0; failureWindowStart = 0; occurrenceToken = ""
        runCatching { player?.release() }; player = null
        runCatching { tone?.release() }; tone = null
        focus?.let { runCatching { manager.abandonAudioFocusRequest(it) } }; focus = null
        spec = null
    }
}
