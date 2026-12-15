package ir.clockapp.engine.prayer

import android.app.*
import android.content.*
import android.media.*
import android.net.Uri
import android.os.*
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import ir.clockapp.MainActivity
import ir.clockapp.engine.alarm.AlarmEngine

/** Optional one-shot audio. No alarm claims, stream volume changes, repeat or restart. */
class AdhanPlaybackService:Service(){
    companion object{
        private const val CHANNEL="adhan_playback_v1"
        private const val ID=738
        private const val STOP="ir.clockapp.ADHAN_STOP"
        private var owner:AdhanPlaybackService?=null
        private fun safe(c:Context):Boolean=runCatching{
            PrayerReminderScheduler.unlocked(c)&&PrayerReminderScheduler.canNotify(c)&&
                AlarmEngine.state(c).active.isEmpty()&&
                c.getSystemService(AudioManager::class.java).ringerMode==AudioManager.RINGER_MODE_NORMAL&&
                c.getSystemService(NotificationManager::class.java).currentInterruptionFilter==NotificationManager.INTERRUPTION_FILTER_ALL
        }.getOrDefault(false)
        fun request(c:Context,event:PrayerEvent,config:PrayerNoticeConfig,at:Long){
            if(!config.fullAudio(event,0)||!safe(c))return
            runCatching{ContextCompat.startForegroundService(c,Intent(c,AdhanPlaybackService::class.java)
                .putExtra("event",event.name).putExtra("at",at))}
        }
        // RingService invokes this on the main thread; release audio before normal alarm playback.
        fun stopForAlarm(c:Context){
            owner?.finish()
            runCatching{c.stopService(Intent(c,AdhanPlaybackService::class.java))}
        }
    }
    private val handler=Handler(Looper.getMainLooper())
    private var player:MediaPlayer?=null
    private var request:AudioFocusRequest?=null
    private var generation=0
    private var played=false
    private var event:PrayerEvent?=null
    override fun onBind(intent:Intent?):IBinder?=null
    override fun onCreate(){super.onCreate();owner=this}
    private fun release(){
        generation++;handler.removeCallbacksAndMessages(null)
        runCatching{player?.release()};player=null
        request?.let{runCatching{getSystemService(AudioManager::class.java).abandonAudioFocusRequest(it)}}
        request=null
    }
    private fun finish(){release();stopForeground(STOP_FOREGROUND_REMOVE);stopSelf()}
    override fun onDestroy(){release();if(owner===this)owner=null;super.onDestroy()}
    override fun onStartCommand(intent:Intent?,flags:Int,startId:Int):Int{
        if(intent?.action==STOP){finish();return START_NOT_STICKY}
        // A foreground request must be promoted promptly even if rejected as stale.
        val fa=PrayerStore.fa(this)
        val manager=getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(NotificationChannel(CHANNEL,if(fa)"پخش اذان" else "Adhan playback",NotificationManager.IMPORTANCE_LOW).apply{setSound(null,null);enableVibration(false)})
        val e=intent?.getStringExtra("event")?.let{raw->PrayerEvent.entries.firstOrNull{it.name==raw}}
        val title=e?.let{PrayerLabels.name(it,fa)}?:if(fa)"اذان" else "Adhan"
        val stop=PendingIntent.getService(this,739,Intent(this,AdhanPlaybackService::class.java).setAction(STOP),PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val open=PendingIntent.getActivity(this,738,Intent(this,MainActivity::class.java).putExtra("open_prayer",true).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP),PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        try{
            startForeground(ID,NotificationCompat.Builder(this,CHANNEL).setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
                .setContentTitle(title).setContentText(if(fa)"پخش فایل محلی اذان" else "Local adhan audio")
                .setContentIntent(open).setOngoing(true).addAction(0,if(fa)"توقف" else "Stop",stop).build())
        }catch(_:Exception){finish();return START_NOT_STICKY}
        if(played){return START_NOT_STICKY} // Do not restart or overlap on coincident notices.
        val config=PrayerStore.notices(this)
        val at=intent?.getLongExtra("at",0)?:0
        if(e==null||!config.fullAudio(e,0)||System.currentTimeMillis()-at !in 0L..600000L||!safe(this)){finish();return START_NOT_STICKY}
        event=e;played=true
        val g=++generation
        try{
            val audio=getSystemService(AudioManager::class.java)
            val attrs=AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build()
            val focus=AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT).setAudioAttributes(attrs)
                .setOnAudioFocusChangeListener({change->if(change<0&&generation==g)finish()},handler).build()
            request=focus
            if(audio.requestAudioFocus(focus)!=AudioManager.AUDIOFOCUS_REQUEST_GRANTED){finish();return START_NOT_STICKY}
            val p=MediaPlayer();player=p
            p.setAudioAttributes(attrs);p.setDataSource(this,Uri.parse(requireNotNull(config.adhanUri)))
            p.setWakeMode(this,PowerManager.PARTIAL_WAKE_LOCK)
            val volume=config.adhanVolume/100f;p.setVolume(volume,volume);p.isLooping=false
            p.setOnPreparedListener{ready->
                if(generation==g&&player===ready&&safe(this)){
                    try{
                        ready.start()
                        if(config.adhanVibrate)runCatching{
                            val v=getSystemService(Vibrator::class.java)
                            if(v.hasVibrator())v.vibrate(VibrationEffect.createOneShot(250,VibrationEffect.DEFAULT_AMPLITUDE))
                        }
                    }catch(_:Exception){finish()}
                }else if(generation==g)finish()
            }
            p.setOnCompletionListener{if(generation==g)finish()}
            p.setOnErrorListener{_,_,_->if(generation==g)finish();true}
            p.prepareAsync()
            // Bound preparation and playback independently of file metadata. No indefinite service.
            handler.postDelayed({if(generation==g)finish()},15*60*1000L)
            fun monitor(){
                if(generation!=g)return
                if(!safe(this)){finish();return}
                handler.postDelayed({monitor()},1000)
            }
            handler.postDelayed({monitor()},1000)
        }catch(_:Exception){finish()}
        return START_NOT_STICKY
    }
}
