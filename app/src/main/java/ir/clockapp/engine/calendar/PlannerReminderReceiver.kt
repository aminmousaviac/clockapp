package ir.clockapp.engine.calendar

import ir.clockapp.core.time.AppTime

import android.app.*
import android.content.*
import androidx.core.app.NotificationCompat
import ir.clockapp.MainActivity
import ir.clockapp.engine.prayer.*
import ir.clockapp.feature.widget.CalendarWidgetProvider
import java.time.*

/** One scheduled notification boundary, with stale-intent and duplicate-delivery guards. */
object PlannerReminderScheduler{
    private const val ACTION="ir.clockapp.PLANNER_NOTICE"
    private const val CHANNEL="calendar_reminders"
    private fun pending(c:Context,at:Long)=PendingIntent.getBroadcast(c,741,Intent(c,PlannerReminderReceiver::class.java).setAction(ACTION).putExtra("at",at),PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    @Synchronized fun refresh(c:Context){
        if(!PrayerReminderScheduler.unlocked(c))return
        val am=c.getSystemService(AlarmManager::class.java)
        val now=Instant.now();val zone=AppTime.localZone()
        if(!PrayerReminderScheduler.canNotify(c)){am.cancel(pending(c,0));PlannerStore.plan(c,0);return}
        val events=PlannerStore.events(c)
        // Recover a due planned notification during resume/reboot if still within grace.
        val previous=PlannerStore.planned(c)
        if(previous>0&&previous<=now.toEpochMilli()&&now.toEpochMilli()-previous<=600000)deliver(c,previous,now,events,zone)
        // Clock rollback must not strand a recurring series behind an already delivered occurrence.
        val next=events.asSequence().filter{it.remindersEnabled}.flatMap{e->e.reminders.asSequence().mapNotNull{lead->
            var cursor=now
            var candidate:PlannerNotice?=null
            repeat(32){
                val n=PlannerPolicy.nextNotice(e,lead,cursor,zone)?:return@mapNotNull null
                if(!PlannerStore.delivered(c,n.key))return@mapNotNull n
                cursor=n.at;candidate=n
            }
            candidate?.let{PlannerPolicy.nextNotice(e,lead,it.at,zone)}?.takeUnless{PlannerStore.delivered(c,it.key)}
        }}.minByOrNull{it.at}
        val at=next?.at?.toEpochMilli()?:0L
        am.cancel(pending(c,0));PlannerStore.plan(c,at)
        if(at==0L)return
        val pi=pending(c,at)
        if(PrayerReminderScheduler.exact(c)){try{am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,at,pi);return}catch(_:SecurityException){}}
        am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,at,pi)
    }
    private fun deliver(c:Context,expected:Long,now:Instant,events:List<PlannerEvent>,zone:ZoneId){
        if(!PrayerReminderScheduler.canNotify(c)||now.toEpochMilli()-expected !in 0L..600000L)return
        val at=Instant.ofEpochMilli(expected)
        val items=PlannerPolicy.nextNotices(events,at.minusMillis(1),zone).filter{it.at==at}
        val nm=c.getSystemService(NotificationManager::class.java)
        val fa=PrayerStore.fa(c)
        nm.createNotificationChannel(NotificationChannel(CHANNEL,if(fa)"یادآوری تقویم" else "Calendar reminders",NotificationManager.IMPORTANCE_DEFAULT))
        items.forEach{n->
            val e=n.occurrence.event
            val open=PendingIntent.getActivity(c,n.key.hashCode(),Intent(c,MainActivity::class.java).putExtra("open_calendar",true).putExtra("calendar_date",n.occurrence.date.toString()).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP),PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            val note=NotificationCompat.Builder(c,CHANNEL).setSmallIcon(android.R.drawable.ic_lock_idle_alarm).setContentTitle(e.title)
                .setContentText(ClockFormat.date(n.occurrence.date,CalendarMode.PERSIAN,DateStyle.SHORT,if(fa)ClockDigits.PERSIAN else ClockDigits.LATIN,fa))
                .setContentIntent(open).setAutoCancel(true).setVisibility(NotificationCompat.VISIBILITY_PRIVATE).setCategory(NotificationCompat.CATEGORY_REMINDER).build()
            if(PlannerStore.mark(c,n.key,now.toEpochMilli()))try{nm.notify(n.key,n.key.hashCode(),note)}catch(_:SecurityException){}
        }
    }
    @Synchronized fun fire(c:Context,at:Long){
        if(!PrayerReminderScheduler.unlocked(c)||at<=0||PlannerStore.planned(c)!=at)return
        refresh(c)
    }
    fun changed(c:Context){refresh(c);CalendarWidgetProvider.refreshAll(c)}
}
class PlannerReminderReceiver:BroadcastReceiver(){
    override fun onReceive(c:Context,intent:Intent){
        if(!PrayerReminderScheduler.unlocked(c))return
        val result=goAsync()
        worker.execute{
            try{
                runCatching{if(intent.action=="ir.clockapp.PLANNER_NOTICE")PlannerReminderScheduler.fire(c,intent.getLongExtra("at",0))else PlannerReminderScheduler.refresh(c)}
                    .onFailure{android.util.Log.w("SepidehPlanner","Calendar reminder refresh failed",it)}
                runCatching{CalendarWidgetProvider.refreshAll(c)}
            }finally{result.finish()}
        }
    }
    companion object{private val worker=java.util.concurrent.Executors.newSingleThreadExecutor()}
}
