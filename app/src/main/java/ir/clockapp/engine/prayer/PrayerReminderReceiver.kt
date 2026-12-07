package ir.clockapp.engine.prayer

import android.Manifest
import android.app.*
import android.content.*
import android.content.pm.PackageManager
import android.os.Build
import android.os.UserManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import ir.clockapp.MainActivity
import ir.clockapp.R
import ir.clockapp.feature.widget.PrayerWidgetProvider
import java.time.*
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Separate notification-only scheduler, no RingService or AlarmEngine interaction. */
object PrayerReminderScheduler{
    const val FIRE="ir.clockapp.PRAYER_NOTICE"
    const val CHANNEL="prayer_reminders"
    fun exact(c:Context)=Build.VERSION.SDK_INT<31||c.getSystemService(AlarmManager::class.java).canScheduleExactAlarms()
    fun canNotify(c:Context)=NotificationManagerCompat.from(c).areNotificationsEnabled()&&
        (Build.VERSION.SDK_INT<33||ContextCompat.checkSelfPermission(c,Manifest.permission.POST_NOTIFICATIONS)==PackageManager.PERMISSION_GRANTED)
    fun unlocked(c:Context)=c.getSystemService(UserManager::class.java).isUserUnlocked
    private fun pending(c:Context,at:Long)=PendingIntent.getBroadcast(c,710,Intent(c,PrayerReminderReceiver::class.java).setAction(FIRE).putExtra("at",at),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    @Synchronized fun reschedule(c:Context){
        if(!unlocked(c))return
        val manager=c.getSystemService(AlarmManager::class.java)
        manager.cancel(pending(c,0))
        val n=PrayerStore.notices(c)
        if(n.lead.isEmpty()||!canNotify(c)){PrayerStore.setPlanned(c,0);return}
        val s=PrayerStore.read(c);val now=Instant.now()
        val at=PrayerNoticePolicy.next(now,s,n).firstOrNull{!PrayerStore.delivered(c,it)}?.deliverAt
            ?:now.atZone(s.place.zoneId).toLocalDate().plusDays(1).atStartOfDay(s.place.zoneId).toInstant()
        val millis=at.toEpochMilli()
        PrayerStore.setPlanned(c,millis)
        val pi=pending(c,millis)
        if(exact(c)){
            try{manager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,millis,pi);return}catch(_:SecurityException){}
        }
        manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,millis,pi)
    }
    @Synchronized fun fire(c:Context,expected:Long){
        if(!unlocked(c)||expected<=0||PrayerStore.planned(c)!=expected)return
        val now=Instant.now();val planned=Instant.ofEpochMilli(expected)
        val s=PrayerStore.read(c);val n=PrayerStore.notices(c)
        if(canNotify(c)){
            val fa=PrayerStore.fa(c)
            val manager=c.getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(NotificationChannel(CHANNEL,if(fa)"یادآوری اوقات شرعی" else "Prayer reminders",NotificationManager.IMPORTANCE_DEFAULT))
            PrayerNoticePolicy.due(now,planned,PrayerNoticePolicy.upcoming(now,s,n)).filter{!PrayerStore.delivered(c,it)}.forEach{notice->
                val time=notice.prayerAt.atZone(s.place.zoneId).format(DateTimeFormatter.ofPattern("HH:mm",Locale.ROOT))
                val title=PrayerLabels.name(notice.event,fa)+" · "+s.place.title(fa)
                val detail=time+(if(notice.estimated)if(fa)" · تخمینی" else " · estimated" else "")
                val open=PendingIntent.getActivity(c,711,Intent(c,MainActivity::class.java).putExtra("open_prayer",true).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
                val notification=NotificationCompat.Builder(c,CHANNEL).setSmallIcon(android.R.drawable.ic_lock_idle_alarm).setContentTitle(title).setContentText(detail)
                    .setContentIntent(open).setAutoCancel(true).setCategory(NotificationCompat.CATEGORY_REMINDER).build()
                if(PrayerStore.markDelivered(c,notice))try{manager.notify(720+notice.event.ordinal,notification)}catch(_:SecurityException){}
            }
        }
        reschedule(c)
    }
}
class PrayerReminderReceiver:BroadcastReceiver(){
    override fun onReceive(c:Context,intent:Intent){
        if(!PrayerReminderScheduler.unlocked(c))return
        runCatching{
            if(intent.action==PrayerReminderScheduler.FIRE)PrayerReminderScheduler.fire(c,intent.getLongExtra("at",0))
            else PrayerReminderScheduler.reschedule(c)
        }
        runCatching{PrayerWidgetProvider.refreshAll(c)}
    }
}
