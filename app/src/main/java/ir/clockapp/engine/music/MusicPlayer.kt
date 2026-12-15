package ir.clockapp.engine.music

import android.content.Context
import android.net.Uri
import android.os.Looper
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer

/** Shared clipped playback for preview and the foreground alarm service. Call on main thread. */
@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
internal class MusicPlayer(context: Context, alarm: Boolean) {
    private val player = ExoPlayer.Builder(context.applicationContext).setLooper(Looper.getMainLooper()).build()
    private val requirePlaying = alarm
    private var listener: Player.Listener? = null
    init {
        player.setAudioAttributes(AudioAttributes.Builder()
            .setUsage(if (alarm) C.USAGE_ALARM else C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC).build(), !alarm)
        if (alarm) player.setWakeMode(C.WAKE_MODE_LOCAL)
    }
    fun play(track: Track, clip: Clip, repeat: Boolean, onEnd: () -> Unit, onError: () -> Unit, onReady: () -> Unit = {}) {
        listener?.let { player.removeListener(it) }
        player.stop()
        val item = MediaItem.Builder().setUri(Uri.parse(track.uri))
            .setClippingConfiguration(MediaItem.ClippingConfiguration.Builder()
                .setStartPositionMs(clip.startMs).setEndPositionMs(clip.endMs).build()).build()
        var ready = false
        var terminal = false
        val l = object : Player.Listener {
            private fun reportReady() {
                if(!ready && !terminal && player.playbackState==Player.STATE_READY && (!requirePlaying || player.isPlaying)){
                    ready=true;onReady()
                }
            }
            override fun onPlaybackStateChanged(state: Int) {
                reportReady()
                if (state == Player.STATE_ENDED && !terminal) { terminal = true; onEnd() }
            }
            override fun onIsPlayingChanged(isPlaying:Boolean) { if(isPlaying)reportReady() }
            override fun onPlayerError(error: PlaybackException) {
                if (!terminal) { terminal = true; onError() }
            }
        }
        listener = l
        player.addListener(l)
        player.repeatMode = if (repeat) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF
        player.setMediaItem(item)
        player.prepare()
        player.playWhenReady = true
    }
    fun positionMs():Long=player.currentPosition.coerceAtLeast(0L)
    /** Position is relative to the Media3 clipped item, not the original file. */
    fun seekToMs(position:Long){player.seekTo(position.coerceAtLeast(0L))}
    fun volume(value: Float) { player.volume = value.coerceIn(0f, 1f) }
    fun release() { listener?.let { player.removeListener(it) }; listener = null; player.release() }
}

/** Preview is owned by the UI and interrupted by a real alarm or activity backgrounding. */
object MusicPreviewGate {
    private var stopAction: (() -> Unit)? = null
    fun register(action: () -> Unit) { stop(); stopAction = action }
    fun unregister(action: () -> Unit) { if (stopAction === action) stopAction = null }
    fun stop() { val action = stopAction; stopAction = null; action?.invoke() }
}
