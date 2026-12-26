package ir.clockapp.engine.alarm

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.Context
import android.content.BroadcastReceiver
import android.content.IntentFilter
import android.os.SystemClock
import androidx.core.content.ContextCompat
import ir.clockapp.core.preferences.AlarmBehaviorStore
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
import ir.clockapp.engine.ring.*

class RingService : Service() {
    private val handler = Handler(Looper.getMainLooper())
    private lateinit var audio: AlarmAudio
    private val quietHandler=Handler(Looper.getMainLooper())
    private var quietKind:QuietKind?=null
    private var quietUntil=0L
    private val screenEvents=object:BroadcastReceiver(){
        override fun onReceive(c:Context?,intent:Intent?){
            when(intent?.action){
                Intent.ACTION_SCREEN_OFF->endQuiet()
                Intent.ACTION_SCREEN_ON->restoreScreen()
            }
        }
    }
    private var wakeLock: PowerManager.WakeLock? = null
    private var current: Occurrence? = null
    private var promoted = false
    private var notificationId=NOTIFICATION
    private var promptUntil = 0L
    private var audible = false
    private val manager by lazy { getSystemService(NotificationManager::class.java) }
    private val vibrator: Vibrator get() = if (Build.VERSION.SDK_INT >= 31)
        getSystemService(VibratorManager::class.java).defaultVibrator else getSystemService(Vibrator::class.java)
    override fun onBind(intent: Intent?): IBinder? = null
    override fun onCreate() {
        super.onCreate()
        audio = AlarmAudio(this)
        ensureChannels(this)
        ContextCompat.registerReceiver(this,screenEvents,IntentFilter().apply{addAction(Intent.ACTION_SCREEN_OFF);addAction(Intent.ACTION_SCREEN_ON)},ContextCompat.RECEIVER_NOT_EXPORTED)
    }
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        try {
            // Claim the persisted occurrence before building the full-screen notification.
            // Promote promptly even when a delivery is stale.
            when (intent?.action) {
                AlarmReceiver.FIRE -> AlarmEngine.parse(intent.data)?.let { AlarmEngine.claim(this, it) }
                QR_QUIET_BEGIN, VOLUME_MUTE -> AlarmEngine.parse(intent.data)?.let{o->beginQuiet(o,if(intent.action==QR_QUIET_BEGIN)QuietKind.QR else QuietKind.VOLUME)}
                QR_QUIET_END -> AlarmEngine.parse(intent.data)?.let{o->if(current?.token==o.token&&quietKind==QuietKind.QR)endQuiet()}
                VOLUME_NEXT, VOLUME_SNOOZE -> AlarmEngine.parse(intent.data)?.let{o->
                    val pref=AlarmBehaviorStore.read(this).volumeKeyAction
                    val snooze=intent.action==VOLUME_SNOOZE
                    val expected=if(snooze)ir.clockapp.core.model.VolumeKeyAction.SNOOZE else ir.clockapp.core.model.VolumeKeyAction.NEXT
                    if(audible&&current?.token==o.token&&pref==expected&&!AlarmEngine.skip(this,o.token,snooze))
                        android.widget.Toast.makeText(this,"This action is unavailable · این اقدام مجاز نیست",android.widget.Toast.LENGTH_SHORT).show()
                }
                EMERGENCY -> AlarmEngine.parse(intent.data)?.let { o ->
                    val state=AlarmEngine.state(this)
                    val a=state.alarms.firstOrNull{it.id==o.id}
                    if(state.active.firstOrNull()?.token==o.token && a!=null && !WakeGuard.locked(this,WakeGuard.key(a)) && ChallengeGate.consume(o.token,EMERGENCY)){
                        ChallengeStore.record(this,ChallengeEvent(o.token,a.profileId,null,"EMERGENCY_STOP",0,System.currentTimeMillis()))
                        AlarmEngine.finish(this,o.token,AlarmOutcome.EMERGENCY_STOPPED)
                    }
                }
                CONFIRM -> AlarmEngine.parse(intent.data)?.let { o ->
                    if (authorized(o,CONFIRM)) {
                        if(!AlarmEngine.confirmAwake(this,o.token)){
                            android.widget.Toast.makeText(this,"Unable to confirm or schedule next check · تنظیم بررسی بعدی ناموفق",android.widget.Toast.LENGTH_LONG).show()
                        }else{
                            val receipt=RingUiState.receipt.value?.takeIf{it.token==o.token}
                            receipt?.nextAt?.let{at->android.widget.Toast.makeText(this,"Next check · بررسی بعدی: "+ir.clockapp.feature.ring.ringTime(at),android.widget.Toast.LENGTH_LONG).show()}
                        }
                    }else if(AlarmEngine.state(this).active.firstOrNull()?.token==o.token){
                        android.widget.Toast.makeText(this,"Open the alarm to complete the challenge · چالش را انجام بده",android.widget.Toast.LENGTH_LONG).show()
                    }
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
                notificationId=notificationId(head,false)
                startForeground(notificationId, notification(head, spec, spec != null && spec.checkIndex > 0 && head != null && AlarmEngine.promptRemaining(this,head,spec)>0))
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
        val head=state.active.first()
        if(command==CONFIRM&&a.checkIndex>0&&head.promptAt>0&&AlarmEngine.promptRemaining(this,head,a)>0)return true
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
            val wait = AlarmEngine.promptRemaining(this,started,spec)
            val elapsed = android.os.SystemClock.elapsedRealtime()
            promptUntil = elapsed + wait
            val sinceClaim=(System.currentTimeMillis()-started.claimedAt).coerceAtLeast(0L)
            val sincePrompt=if(started.promptElapsed>0&&started.promptBoot>=0&&started.promptBoot==ir.clockapp.engine.tools.TimerMath.boot(this))
                (elapsed-started.promptElapsed).coerceAtLeast(0L)else (System.currentTimeMillis()-started.promptAt).coerceAtLeast(0L)
            expiresAt = if(spec.checkIndex>0)elapsed+(spec.checkResponseSeconds*1000L+timeout-sincePrompt).coerceAtLeast(1000L)
                else elapsed+(timeout-sinceClaim).coerceAtLeast(1000L)
            RingUiState.begin(started.token,promptUntil)
            wakeLock = getSystemService(PowerManager::class.java)
                .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "clockapp:ring").apply { acquire(wait+timeout+5000) }
            publish(started,spec,wait>0,false)
            runCatching { ir.clockapp.engine.prayer.AdhanPlaybackService.stopForAlarm(this) }
            ir.clockapp.engine.music.MusicPreviewGate.stop()
            runCatching { ir.clockapp.engine.focus.FocusAudio.stop() }
            runCatching { ir.clockapp.engine.focus.FocusScheduler.onAlarm(this) }.onFailure { Log.w("SepidehFocus", "Focus interruption unavailable", it) }
            if(wait>0 && spec.vibrate) runCatching {
                if(vibrator.hasVibrator()) vibrator.vibrate(VibrationEffect.createOneShot(250,VibrationEffect.DEFAULT_AMPLITUDE))
            }
        }
        if(!audible && android.os.SystemClock.elapsedRealtime() >= promptUntil) {
            audible=true
            RingUiState.audible(next.token)
            if(spec.checkIndex>0)AlarmEngine.checkMissed(this,next)
            publish(next,spec,false,spec.checkIndex>0)
            audio.start(spec,next.token)
            if(spec.vibrate)runCatching {
                if(vibrator.hasVibrator())vibrator.vibrate(VibrationEffect.createWaveform(longArrayOf(0,700,500,700,1200),0))
            }
        }
        if(quietKind!=null&&SystemClock.elapsedRealtime()>=quietUntil)endQuiet()
        if (android.os.SystemClock.elapsedRealtime() >= expiresAt) {
            // A locked alarm that nobody answers comes back instead of giving up.
            val again=WakeGuard.locked(this,WakeGuard.key(spec))&&!spec.test&&spec.timerDurationMs==0L&&
                AlarmEngine.finish(this, next.token, AlarmOutcome.SNOOZED)
            if(!again)AlarmEngine.finish(this, next.token, AlarmOutcome.TIMED_OUT)
            refresh()
        } else handler.postDelayed({
            runCatching { refresh() }.onFailure { Log.e("ClockApp", "Alarm refresh failed", it); stopSelf() }
        }, 500)
    }
    private var expiresAt = 0L
    private fun beginQuiet(o:Occurrence,kind:QuietKind){
        val state=AlarmEngine.state(this)
        val spec=state.alarms.firstOrNull{it.id==o.id}?:return
        if(current?.token!=o.token||state.active.firstOrNull()?.token!=o.token)return
        if(spec.test||spec.timerDurationMs>0)return
        if(kind==QuietKind.QR&&(!ChallengeStore.forAlarm(this,spec).kinds.contains(ChallengeKind.QR)||!vibrator.hasVibrator()))return
        val now=SystemClock.elapsedRealtime()
        val seconds=QuietPolicy.duration(kind,AlarmBehaviorStore.read(this))
        if(!QuietPolicy.eligible(audible,quietKind!=null,false,seconds,now,expiresAt))return
        if(!QuietBudgetStore.consume(this,o.token,kind))return
        quietKind=kind
        quietUntil=QuietPolicy.deadline(now,expiresAt,seconds)
        audio.setQuiet(true)
        if(kind==QuietKind.QR)runCatching{
            vibrator.vibrate(VibrationEffect.createWaveform(longArrayOf(0,700,500,700,1200),0))
        }
        RingUiState.quiet(o.token,quietUntil,kind.name)
        quietHandler.postDelayed({endQuiet()},(quietUntil-SystemClock.elapsedRealtime()).coerceAtLeast(0L))
    }
    private fun endQuiet(){
        val kind=quietKind?:return
        quietHandler.removeCallbacksAndMessages(null)
        quietKind=null;quietUntil=0L
        audio.setQuiet(false)
        val o=current?:return
        RingUiState.quiet(o.token,0,null)
        if(kind==QuietKind.QR){
            val spec=AlarmEngine.state(this).alarms.firstOrNull{it.id==o.id}
            if(spec?.vibrate!=true)runCatching{vibrator.cancel()}
        }
    }
    /** A screen-on event is a single best-effort attempt, not a power-button override.
     * Android may block background activity starts; the ongoing full-screen notification remains.
     */
    private fun restoreScreen(){
        if(!AlarmBehaviorStore.read(this).restoreLockScreen||RingUiState.activityVisible)return
        val o=current?:return
        val state=AlarmEngine.state(this)
        if(state.active.firstOrNull()?.token!=o.token)return
        val spec=state.alarms.firstOrNull{it.id==o.id}?:return
        runCatching{startActivity(screenIntent(o).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP))}
        runCatching{manager.notify(notificationId,notification(o,spec,!audible&&spec.checkIndex>0))}
    }
    private fun screenIntent(o:Occurrence)=Intent(this,RingActivity::class.java)
        .setData(Uri.parse("clockapp://alarm/"+o.token))
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)

    private fun stopPlayback() {
        quietHandler.removeCallbacksAndMessages(null)
        quietKind=null;quietUntil=0L
        current = null
        audible = false
        promptUntil = 0L
        RingUiState.reset()
        audio.stop()
        runCatching { vibrator.cancel() }
        wakeLock?.let { if (it.isHeld) it.release() }
        wakeLock = null
    }
    private fun action(o: Occurrence, command: String): PendingIntent = PendingIntent.getService(this, 0,
        Intent(this, RingService::class.java).setAction(command).setData(Uri.parse("clockapp://alarm/" + o.token)),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    private fun notificationId(o:Occurrence?,escalated:Boolean):Int=if(o==null)NOTIFICATION else 3000+(o.token.hashCode().and(0x1fffffff))*2+(if(escalated)1 else 0)
    private fun publish(o:Occurrence,spec:AlarmSpec,prompting:Boolean,escalated:Boolean){
        val nextId=notificationId(o,escalated)
        val old=notificationId
        startForeground(nextId,notification(o,spec,prompting))
        notificationId=nextId
        if(old!=nextId)manager.cancel(old)
    }
    private fun notification(o: Occurrence?, spec: AlarmSpec? = null, prompting:Boolean=false): Notification {
        val b = Notification.Builder(this, if(prompting)CHECK_CHANNEL else CHANNEL).setSmallIcon(R.drawable.ic_clock)
            .setContentTitle(if (o == null) "Clock App" else if((spec?.timerDurationMs?:0)>0) "Timer complete · پایان تایمر" else if(spec?.checkIndex?.let{it>0}==true) "Still awake? · هنوز بیداری؟" else "Alarm · بیدارباش")
            .setContentText(if (o == null) "Checking alarm" else if(prompting) "Confirm before the alarm sounds · قبل از زنگ تأیید کن" else "Alarm is ringing · زنگ فعال است")
            .setCategory(Notification.CATEGORY_ALARM).setOngoing(true)
            .setVisibility(Notification.VISIBILITY_PUBLIC)
        if (o != null) {
            val screen = PendingIntent.getActivity(this, 0, screenIntent(o),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            b.setContentIntent(screen).setFullScreenIntent(screen, true)
            val gated=!prompting&&spec!=null&&ChallengeStore.forAlarm(this,spec).enabled
            if(gated) b.addAction(Notification.Action.Builder(R.drawable.ic_clock,"Open challenge",screen).build())
            if (!gated && spec!=null && (!spec.test||spec.checkIndex>0) && spec.timerDurationMs==0L) b.addAction(Notification.Action.Builder(R.drawable.ic_clock, "I am awake", action(o, CONFIRM)).build())
            if (spec != null && AlarmEngine.canSkip(this,spec,o,true)) b.addAction(Notification.Action.Builder(R.drawable.ic_clock, "Snooze", action(o, SNOOZE)).build())
            if(!prompting&&spec!=null&&((spec.test&&spec.checkIndex==0)||spec.timerDurationMs>0||AlarmEngine.canSkip(this,spec,o))) b.addAction(Notification.Action.Builder(R.drawable.ic_clock, "Stop this alarm", action(o, DISMISS)).build())
        }
        return b.build()
    }
    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        runCatching{unregisterReceiver(screenEvents)}
        stopPlayback()
        super.onDestroy()
    }
    companion object {
        fun ensureChannels(c:Context){
            val manager=c.getSystemService(NotificationManager::class.java)
            val channel=NotificationChannel(CHANNEL,"Alarm ringing · زنگ بیدارباش",NotificationManager.IMPORTANCE_HIGH)
            channel.description="Active alarm controls"
            channel.setSound(null,null);channel.enableVibration(false)
            channel.lockscreenVisibility=Notification.VISIBILITY_PUBLIC
            manager.createNotificationChannel(channel)
            val checkChannel=NotificationChannel(CHECK_CHANNEL,"Wake-up checks · بررسی بیداری",NotificationManager.IMPORTANCE_HIGH)
            checkChannel.description="Silent confirmation prompt; audio starts only when unanswered"
            checkChannel.setSound(null,null);checkChannel.enableVibration(false)
            checkChannel.lockscreenVisibility=Notification.VISIBILITY_PUBLIC
            manager.createNotificationChannel(checkChannel)
        }
        const val CHANNEL = "ringing_alarm_v1"
        const val CHECK_CHANNEL = "wake_prompt_v1"
        const val NOTIFICATION = 2001
        const val DISMISS = "ir.clockapp.DISMISS_ALARM"
        const val EMERGENCY = "ir.clockapp.EMERGENCY_STOP"
        const val CONFIRM = "ir.clockapp.CONFIRM_AWAKE"
        const val SNOOZE = "ir.clockapp.SNOOZE_ALARM"
        const val QR_QUIET_BEGIN="ir.clockapp.QR_QUIET_BEGIN"
        const val QR_QUIET_END="ir.clockapp.QR_QUIET_END"
        const val VOLUME_MUTE="ir.clockapp.VOLUME_MUTE"
        const val VOLUME_NEXT="ir.clockapp.VOLUME_NEXT"
        const val VOLUME_SNOOZE="ir.clockapp.VOLUME_SNOOZE"
    }
}
