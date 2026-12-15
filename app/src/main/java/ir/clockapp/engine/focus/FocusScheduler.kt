package ir.clockapp.engine.focus

import android.app.*
import android.content.*
import android.os.SystemClock
import android.util.Log
import android.net.Uri
import androidx.core.app.NotificationCompat
import ir.clockapp.MainActivity
import ir.clockapp.engine.prayer.PrayerReminderScheduler
import ir.clockapp.engine.prayer.PrayerStore
import java.util.concurrent.Executors

/** One elapsed-time boundary, no persistent service and no audio competing with wake alarms. */
object FocusScheduler{
    private const val ACTION="ir.clockapp.FOCUS_BOUNDARY"
    private const val PAUSE="ir.clockapp.FOCUS_PAUSE"
    private const val RESUME="ir.clockapp.FOCUS_RESUME"
    private const val FINISH="ir.clockapp.FOCUS_FINISH"
    private const val CHANNEL="sepideh_focus_silent"
    private const val NOTIFICATION=1831
    private val worker=Executors.newSingleThreadExecutor()
    private fun boundary(c:Context)=PendingIntent.getBroadcast(c,1831,
        Intent(c,FocusReceiver::class.java).setAction(ACTION),PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
    private fun control(c:Context,s:FocusSession,command:String)=PendingIntent.getBroadcast(c,0,
        Intent(c,FocusReceiver::class.java).setAction(command).setData(Uri.Builder().scheme("sepideh").authority("focus-control")
            .appendPath(s.id).appendPath(s.revision.toString()).appendPath(command).build())
            .putExtra("id",s.id).putExtra("revision",s.revision),PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
    private fun submit(c:Context,block:(Context)->Unit,done:()->Unit={}){
        val app=c.applicationContext
        worker.execute{
            try{if(PrayerReminderScheduler.unlocked(app))block(app)}
            catch(e:Exception){Log.w("SepidehFocus","Focus reconciliation failed",e)}
            finally{done()}
        }
    }
    fun request(c:Context)=submit(c,{FocusRepository.refresh(it)})
    /** Capture elapsed time before handing off; do not block or jeopardize the ringing path. */
    fun onAlarm(c:Context){
        if(!PrayerReminderScheduler.unlocked(c))return
        val stamp=FocusRepository.now(c)
        submit(c,{FocusRepository.alarmStarted(it,stamp)})
    }
    internal fun receive(c:Context,i:Intent,done:()->Unit)=submit(c,{app->
        val id=i.getStringExtra("id")
        val revision=i.getLongExtra("revision",-1)
        when(i.action){
            PAUSE,RESUME,FINISH->if(id!=null&&revision>=0){
                when(i.action){
                    PAUSE->FocusRepository.pauseNow(app,id,revision)
                    RESUME->FocusRepository.resumeNow(app,id,revision)
                    else->FocusRepository.finishNow(app,id,revision)
                }
            }
            else->FocusRepository.refresh(app)
        }
    },done)
    /** Call only after a committed transaction. Any scheduling failure leaves the stored session recoverable. */
    internal fun reconcile(c:Context,s:FocusSession?,flowReminder:Boolean=false){
        runCatching{
            val am=c.getSystemService(AlarmManager::class.java)
            val pi=boundary(c)
            am.cancel(pi)
            s?.takeIf{it.active}?.let{FocusPolicy.nextBoundary(it)}?.let{deadline->
                val at=maxOf(deadline,SystemClock.elapsedRealtime()+100)
                if(PrayerReminderScheduler.exact(c)){
                    try{am.setExactAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP,at,pi)}
                    catch(_:SecurityException){am.setAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP,at,pi)}
                }else am.setAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP,at,pi)
            }
        }.onFailure{Log.w("SepidehFocus","Focus boundary not scheduled; recover on next entry",it)}
        runCatching{publish(c,s,flowReminder)}.onFailure{Log.w("SepidehFocus","Focus status notification unavailable",it)}
    }
    private fun publish(c:Context,s:FocusSession?,flowReminder:Boolean){
        val nm=c.getSystemService(NotificationManager::class.java)
        if(s==null||!PrayerReminderScheduler.canNotify(c)){nm.cancel(NOTIFICATION);return}
        val fa=PrayerStore.fa(c)
        val channel=NotificationChannel(CHANNEL,if(fa)"تمرکز سپیده" else "Sepideh focus",NotificationManager.IMPORTANCE_LOW)
        channel.setSound(null,null);channel.enableVibration(false);nm.createNotificationChannel(channel)
        val phase=when(s.current.kind){PhaseKind.WORK->if(fa)"تمرکز" else "Focus";PhaseKind.SHORT_BREAK->if(fa)"استراحت کوتاه" else "Short break";PhaseKind.LONG_BREAK->if(fa)"استراحت بلند" else "Long break"}
        val status=if(flowReminder&&s.status==FocusStatus.RUNNING){if(fa)"زمان استراحت اختیاری" else "Optional break reminder"}else when(s.status){
            FocusStatus.RUNNING->phase
            FocusStatus.PAUSED->when(s.pauseReason){
                PauseReason.NEXT_PHASE->if(fa)"مرحله بعد آماده است" else "Next phase ready"
                PauseReason.REBOOT->if(fa)"پس از راه‌اندازی مجدد متوقف شد" else "Paused after reboot"
                PauseReason.ALARM->if(fa)"به دلیل زنگ متوقف شد" else "Paused for alarm"
                else->if(fa)"مکث" else "Paused"
            }
            FocusStatus.COMPLETED->if(fa)"جلسه کامل شد" else "Session completed"
            FocusStatus.ABANDONED->if(fa)"جلسه پایان یافت" else "Session ended early"
        }
        // Open the real Focus destination, including when a session has completed.
        val open=PendingIntent.getActivity(c,1831,Intent(c,MainActivity::class.java).putExtra("open_focus",true).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val b=NotificationCompat.Builder(c,CHANNEL).setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle(s.title).setContentText(status+" · "+(s.phase+1)+"/"+s.preset.phases.size)
            .setContentIntent(open).setOngoing(s.active).setAutoCancel(!s.active).setOnlyAlertOnce(true)
            .setSilent(true).setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
        if(s.status==FocusStatus.RUNNING){
            val elapsedSince=(SystemClock.elapsedRealtime()-s.clock.elapsed).coerceAtLeast(0L)
            val projected=s.phaseMs+elapsedSince
            val remaining=s.current.durationMs?.minus(projected)?.coerceAtLeast(0L)
            val base=System.currentTimeMillis()+(remaining?:-projected)
            b.setWhen(base).setUsesChronometer(true).setChronometerCountDown(remaining!=null)
            b.addAction(0,if(fa)"مکث" else "Pause",control(c,s,PAUSE))
        }else if(s.status==FocusStatus.PAUSED)b.addAction(0,if(fa)"ادامه" else "Resume",control(c,s,RESUME))
        if(s.active)b.addAction(0,if(fa)"پایان" else "Finish",control(c,s,FINISH))
        nm.notify(NOTIFICATION,b.build())
    }
}
class FocusReceiver:BroadcastReceiver(){
    override fun onReceive(c:Context,intent:Intent){
        if(!PrayerReminderScheduler.unlocked(c))return
        val result=goAsync()
        FocusScheduler.receive(c,intent){result.finish()}
    }
}
