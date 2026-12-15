package ir.clockapp.engine.tools

import android.app.*
import android.content.*
import androidx.core.app.NotificationCompat
import ir.clockapp.MainActivity
import ir.clockapp.core.time.AppTime
import ir.clockapp.engine.alarm.AlarmEngine
import ir.clockapp.engine.prayer.PrayerReminderScheduler
import ir.clockapp.engine.prayer.PrayerStore
import java.time.Instant

/** Gentle independent reminder. Inexact by design; no full-screen intent or alarm stream. */
object BedtimeScheduler{
    private const val FIRE="ir.clockapp.BEDTIME_NOTICE"
    private const val CHANNEL="bedtime_reminders_v1"
    private const val ID=752
    private fun pending(c:Context,at:Long)=PendingIntent.getBroadcast(c,ID,Intent(c,BedtimeReceiver::class.java).setAction(FIRE).putExtra("at",at),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    @Synchronized fun reschedule(c:Context,expected:Long?=null){
        if(!PrayerReminderScheduler.unlocked(c))return
        val manager=c.getSystemService(AlarmManager::class.java)
        val config=ExtraTimeStore.bedtime(c)
        val old=ExtraTimeStore.planned(c)
        if(expected!=null&&expected!=old)return
        if(!config.enabled||!PrayerReminderScheduler.canNotify(c)){
            manager.cancel(pending(c,0));ExtraTimeStore.setPlanned(c,0);return
        }
        val now=Instant.now();val zone=AppTime.localZone(now)
        val date=now.atZone(zone).toLocalDate()
        val planned=Instant.ofEpochMilli(old)
        if(old>0&&planned==ExtraTimePolicy.bedtime(date,config.minute,zone)&&ExtraTimePolicy.due(now,planned)&&ExtraTimeStore.deliveredDate(c)!=date.toString()){
            // Skip a conflicting wake-up rather than interrupt it or replay late.
            if(ExtraTimeStore.markDelivered(c,date.toString())&&runCatching{AlarmEngine.state(c).active.isEmpty()}.getOrDefault(false)){
                val fa=PrayerStore.fa(c)
                val n=c.getSystemService(NotificationManager::class.java)
                n.createNotificationChannel(NotificationChannel(CHANNEL,if(fa)"یادآوری خواب" else "Bedtime reminder",NotificationManager.IMPORTANCE_LOW).apply{setSound(null,null);enableVibration(false)})
                val open=PendingIntent.getActivity(c,ID,Intent(c,MainActivity::class.java).putExtra("open_today",true).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
                try{n.notify(ID,NotificationCompat.Builder(c,CHANNEL).setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
                    .setContentTitle(if(fa)"زمان آماده شدن برای خواب" else "Time to wind down")
                    .setContentText(if(fa)"اگر آماده‌ای، فعالیت‌ها را برای امروز تمام کن." else "If you're ready, wind down for today.")
                    .setContentIntent(open).setAutoCancel(true).setCategory(NotificationCompat.CATEGORY_REMINDER).build())}catch(_:SecurityException){}
            }
        }
        manager.cancel(pending(c,0))
        val next=ExtraTimePolicy.nextBedtime(now,config,zone,ExtraTimeStore.deliveredDate(c))?.toEpochMilli()?:0
        ExtraTimeStore.setPlanned(c,next)
        if(next>0)manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,next,pending(c,next))
    }
    fun expected(intent:Intent)=if(intent.action==FIRE)intent.getLongExtra("at",0)else null
}
class BedtimeReceiver:BroadcastReceiver(){
    override fun onReceive(c:Context,intent:Intent){runCatching{BedtimeScheduler.reschedule(c,BedtimeScheduler.expected(intent))}}
}
