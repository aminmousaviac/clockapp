package ir.clockapp.engine.focus

import android.content.Context
import android.media.*
import android.net.Uri
import android.os.*
import ir.clockapp.engine.alarm.AlarmEngine

/** Main-thread, foreground-only audio. RingService stops this owner synchronously before ringing.
 * No global volume changes, no foreground media service, no auto restart on focus loss. */
object FocusAudio{
    private var player:MediaPlayer?=null
    private var focus:AudioFocusRequest?=null
    private var manager:AudioManager?=null
    private var tone:ToneGenerator?=null
    private val handler=Handler(Looper.getMainLooper())
    private var generation=0
    private fun safe(c:Context)=runCatching{AlarmEngine.state(c).active.isEmpty()}.getOrDefault(false)
    fun stop(){
        generation++
        handler.removeCallbacksAndMessages(null)
        runCatching{player?.release()};player=null
        runCatching{tone?.release()};tone=null
        focus?.let{runCatching{manager?.abandonAudioFocusRequest(it)}};focus=null;manager=null
    }
    fun play(c:Context,sound:FocusSound,onError:()->Unit){
        stop()
        val raw=sound.uri?:return
        if(sound.volume==0||!safe(c))return
        val g=generation
        try{
            val m=c.getSystemService(AudioManager::class.java);manager=m
            val attrs=AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build()
            val request=AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN).setAudioAttributes(attrs)
                .setOnAudioFocusChangeListener({change->if(change<0&&g==generation)stop()},handler).build()
            focus=request
            if(m.requestAudioFocus(request)!=AudioManager.AUDIOFOCUS_REQUEST_GRANTED){stop();onError();return}
            val p=MediaPlayer();player=p
            p.setAudioAttributes(attrs);p.setDataSource(c,Uri.parse(raw));p.isLooping=true
            val v=sound.volume/100f;p.setVolume(v,v)
            p.setOnPreparedListener{ready->
                if(g==generation&&player===ready&&safe(c))runCatching{ready.start()}.onFailure{stop();onError()}
                else if(g==generation)stop()
            }
            p.setOnErrorListener{_,_,_->if(g==generation){stop();onError()};true}
            p.prepareAsync()
        }catch(_:Exception){stop();onError()}
    }
    fun cue(c:Context,sound:FocusSound){
        if(!safe(c))return
        if(sound.vibrate)runCatching{
            val v=c.getSystemService(Vibrator::class.java)
            if(v.hasVibrator())v.vibrate(VibrationEffect.createOneShot(180,VibrationEffect.DEFAULT_AMPLITUDE))
        }
        // Short foreground cue; does not change alarm/media stream volume.
        if(sound.cue&&sound.volume>0)runCatching{
            tone?.release()
            val t=ToneGenerator(AudioManager.STREAM_MUSIC,sound.volume);tone=t
            t.startTone(ToneGenerator.TONE_PROP_BEEP,180)
            handler.postDelayed({if(tone===t){runCatching{t.release()};tone=null}},300)
        }
    }
}
