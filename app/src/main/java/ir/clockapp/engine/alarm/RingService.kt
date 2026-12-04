package ir.clockapp.engine.alarm

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.Log
import ir.clockapp.R
import ir.clockapp.engine.challenge.*

class RingService : Service() {
    private val handler = Handler(Looper.getMainLooper())
    private lateinit var audio: AlarmAudio
    private var wakeLock: PowerManager.WakeLock? = null
    private var current: Occurrence? = null
    private var promoted = false
    private var promptUntil = 0L
    private var audible = false
    private val manager by lazy { getSystemService(NotificationManager::class.java) }
    private val vibrator: Vibrator get() = if (Build.VERSION.SDK_INT >= 31)
        getSystemService(VibratorManager::class.java).defaultVibrator else getSystemService(Vibrator::class.java)
    override fun onBind(intent: Intent?): IBinder? = null
    override fun onCreate() {
        super.onCreate()
        audio = AlarmAudio(this)
        val channel = NotificationChannel(CHANNEL, "Alarm ringing", NotificationManager.IMPORTANCE_HIGH)
        channel.description = "Active alarm controls"
        channel.setSound(null, null)
        channel.enableVibration(false)
        channel.lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        manager.createNotificationChannel(channel)
    }
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        try {
            // Claim the persisted occurrence before building the full-screen notification.
            // Promote promptly even when a delivery is stale.
            when (intent?.action) {
                AlarmReceiver.FIRE -> AlarmEngine.parse(intent.data)?.let { AlarmEngine.claim(this, it) }
                EMERGENCY -> AlarmEngine.parse(intent.data)?.let { o ->
                    val state=AlarmEngine.state(this)
                    val a=state.alarms.firstOrNull{it.id==o.id}
                    if(state.active.firstOrNull()?.token==o.token && a!=null && ChallengeGate.consume(o.token,EMERGENCY)){
                        ChallengeStore.record(this,ChallengeEvent(o.token,a.profileId,null,"EMERGENCY_STOP",0,System.currentTimeMillis()))
                        AlarmEngine.finish(this,o.token,AlarmOutcome.DISMISSED)
                    }
                }
                CONFIRM -> AlarmEngine.parse(intent.data)?.let { o ->
                    if (authorized(o,CONFIRM) && !AlarmEngine.confirmAwake(this,o.token)) android.widget.Toast.makeText(this,"Unable to confirm or schedule next check",android.widget.Toast.LENGTH_LONG).show()
                }
                DISMISS, SNOOZE -> intent.data?.let { uri ->
                    AlarmEngine.parse(uri)?.let { o ->
                        val command = if(intent.action==SNOOZE) SNOOZE else DISMISS
                        val state=AlarmEngine.state(this)
                        val spec=state.alarms.firstOrNull{it.id==o.id}
                        val done=when {
                            spec==null->false
                            command==SNOOZE->AlarmEngine.skip(this,o.token,true)
                            spec.test||spec.timerDurationMs>0->AlarmEngine.finish(this,o.token,AlarmOutcome.DISMISSED)
                            else->AlarmEngine.skip(this,o.token,false)
                        }
                        if (!done && intent.action == SNOOZE && AlarmEngine.state(this).active.firstOrNull()?.token == o.token) {
                            android.widget.Toast.makeText(this, "Snooze could not be scheduled. Stop or check exact alarm permission.", android.widget.Toast.LENGTH_LONG).show()
                        }
                    }
                }
            }
            if (!promoted) {
                val state = AlarmEngine.state(this)
                val head = state.active.firstOrNull()
                val spec = state.alarms.firstOrNull { it.id == head?.id }
                startForeground(NOTIFICATION, notification(head, spec, spec != null && spec.checkIndex > 0 && head != null && (head.promptAt==0L || System.currentTimeMillis() < head.promptAt + spec.checkResponseSeconds * 1000L)))
                promoted = true
            }
            refresh()
        } catch (e: Exception) {
            Log.e("ClockApp", "Alarm service failed", e)
            stopSelf()
        }
        return START_STICKY
    }
    private fun authorized(o:Occurrence,command:String):Boolean{
        val state=AlarmEngine.state(this)
        if(state.active.firstOrNull()?.token!=o.token)return false
        val a=state.alarms.firstOrNull{it.id==o.id}?:return false
        return !ChallengeStore.forAlarm(this,a).enabled || ChallengeGate.consume(o.token,command)
    }
    private fun refresh() {
        handler.removeCallbacksAndMessages(null)
        val state = AlarmEngine.state(this)
        val next = state.active.firstOrNull()
        val spec = state.alarms.firstOrNull { it.id == next?.id }
        if (next == null || spec == null) {
            stopPlayback()
            stopForeground(STOP_FOREGROUND_REMOVE)
            promoted = false
            stopSelf()
            return
        }
        if (current?.token != next.token) {
            stopPlayback()
            val started = if(spec.checkIndex>0) AlarmEngine.beginPrompt(this,next.token) ?: next else next
            current = started
            val timeout = spec.timeoutMinutes * 60_000L
            val wait = if (spec.checkIndex > 0) (started.promptAt + spec.checkResponseSeconds * 1000L - System.currentTimeMillis()).coerceIn(0L,spec.checkResponseSeconds*1000L) else 0L
            val elapsed = android.os.SystemClock.elapsedRealtime()
            promptUntil = elapsed + wait
            expiresAt = promptUntil + timeout
            wakeLock = getSystemService(PowerManager::class.java)
                .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "clockapp:ring").apply { acquire(wait+timeout+5000) }
            manager.notify(NOTIFICATION, notification(started, spec, wait>0))
            ir.clockapp.engine.music.MusicPreviewGate.stop()
            if(wait>0 && spec.vibrate) runCatching {
                if(vibrator.hasVibrator()) vibrator.vibrate(VibrationEffect.createOneShot(250,VibrationEffect.DEFAULT_AMPLITUDE))
            }
        }
        if(!audible && android.os.SystemClock.elapsedRealtime() >= promptUntil) {
            audible=true
            if(spec.checkIndex>0)AlarmEngine.checkMissed(this,next)
            manager.notify(NOTIFICATION,notification(next,spec,false))
            audio.start(spec,next.token)
            if(spec.vibrate)runCatching {
                if(vibrator.hasVibrator())vibrator.vibrate(VibrationEffect.createWaveform(longArrayOf(0,700,500,700,1200),0))
            }
        }
        if (android.os.SystemClock.elapsedRealtime() >= expiresAt) {
            AlarmEngine.finish(this, next.token, AlarmOutcome.TIMED_OUT)
            refresh()
        } else handler.postDelayed({
            runCatching { refresh() }.onFailure { Log.e("ClockApp", "Alarm refresh failed", it); stopSelf() }
        }, 500)
    }
    private var expiresAt = 0L
    private fun stopPlayback() {
        current = null
        audible = false
        promptUntil = 0L
        audio.stop()
        runCatching { vibrator.cancel() }
        wakeLock?.let { if (it.isHeld) it.release() }
        wakeLock = null
    }
    private fun action(o: Occurrence, command: String): PendingIntent = PendingIntent.getService(this, 0,
        Intent(this, RingService::class.java).setAction(command).setData(Uri.parse("clockapp://alarm/" + o.token)),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    private fun notification(o: Occurrence?, spec: AlarmSpec? = null, prompting:Boolean=false): Notification {
        val b = Notification.Builder(this, CHANNEL).setSmallIcon(R.drawable.ic_clock)
            .setContentTitle(if (o == null) "Clock App" else if((spec?.timerDurationMs?:0)>0) "Timer complete" else if(spec?.checkIndex?.let{it>0}==true) "Wake-up check" else "Alarm")
            .setContentText(if (o == null) "Checking alarm" else if(prompting) "Are you still awake? Confirm before the alarm sounds." else "Alarm is ringing")
            .setCategory(Notification.CATEGORY_ALARM).setOngoing(true)
            .setVisibility(Notification.VISIBILITY_PUBLIC)
        if (o != null) {
            val screen = PendingIntent.getActivity(this, 0, Intent(this, RingActivity::class.java)
                .setData(Uri.parse("clockapp://alarm/" + o.token))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            b.setContentIntent(screen).setFullScreenIntent(screen, true)
            val gated=spec!=null&&ChallengeStore.forAlarm(this,spec).enabled
            if(gated) b.addAction(Notification.Action.Builder(R.drawable.ic_clock,"Open challenge",screen).build())
            if (!gated && spec!=null && !spec.test && spec.timerDurationMs==0L) b.addAction(Notification.Action.Builder(R.drawable.ic_clock, "I am awake", action(o, CONFIRM)).build())
            if (spec != null && AlarmEngine.canSkip(this,spec,o,true)) b.addAction(Notification.Action.Builder(R.drawable.ic_clock, "Snooze", action(o, SNOOZE)).build())
            if(spec!=null&&(spec.test||spec.timerDurationMs>0||AlarmEngine.canSkip(this,spec,o))) b.addAction(Notification.Action.Builder(R.drawable.ic_clock, "Stop this alarm", action(o, DISMISS)).build())
        }
        return b.build()
    }
    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        stopPlayback()
        super.onDestroy()
    }
    companion object {
        const val CHANNEL = "ringing_alarm_v1"
        const val NOTIFICATION = 2001
        const val DISMISS = "ir.clockapp.DISMISS_ALARM"
        const val EMERGENCY = "ir.clockapp.EMERGENCY_STOP"
        const val CONFIRM = "ir.clockapp.CONFIRM_AWAKE"
        const val SNOOZE = "ir.clockapp.SNOOZE_ALARM"
    }
}
