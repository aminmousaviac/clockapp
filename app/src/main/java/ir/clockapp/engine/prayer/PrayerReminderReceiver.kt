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
    const val SILENT_CHANNEL="prayer_reminders_silent"
    const val CUSTOM_CHANNEL="prayer_reminders_custom"
    fun ensureChannels(c:Context,fa:Boolean){
        val m=c.getSystemService(NotificationManager::class.java)
        m.createNotificationChannel(NotificationChannel(CHANNEL,if(fa)"یادآوری اوقات شرعی" else "Prayer reminders",NotificationManager.IMPORTANCE_DEFAULT))
        m.createNotificationChannel(NotificationChannel(SILENT_CHANNEL,if(fa)"یادآوری بی‌صدا" else "Silent prayer reminders",NotificationManager.IMPORTANCE_LOW).apply{setSound(null,null);enableVibration(false)})
        m.createNotificationChannel(NotificationChannel(CUSTOM_CHANNEL,if(fa)"صدای انتخابی اذان" else "Custom prayer sound",NotificationManager.IMPORTANCE_DEFAULT))
    }
    fun channel(sound:PrayerNoticeSound)=when(sound){PrayerNoticeSound.DEFAULT->CHANNEL;PrayerNoticeSound.SILENT->SILENT_CHANNEL;PrayerNoticeSound.CUSTOM->CUSTOM_CHANNEL}
    fun exact(c:Context)=Build.VERSION.SDK_INT<31||c.getSystemService(AlarmManager::class.java).canScheduleExactAlarms()
    fun canNotify(c:Context)=NotificationManagerCompat.from(c).areNotificationsEnabled()&&
        (Build.VERSION.SDK_INT<33||ContextCompat.checkSelfPermission(c,Manifest.permission.POST_NOTIFICATIONS)==PackageManager.PERMISSION_GRANTED)
    fun unlocked(c:Context)=c.getSystemService(UserManager::class.java).isUserUnlocked
    private fun pending(c:Context,at:Long)=PendingIntent.getBroadcast(c,710,Intent(c,PrayerReminderReceiver::class.java).setAction(FIRE).putExtra("at",at),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    @Synchronized fun reschedule(c:Context){
        if(!unlocked(c))return
        val manager=c.getSystemService(AlarmManager::class.java)
        val n=PrayerStore.notices(c)
        if(!n.enabled||!canNotify(c)){manager.cancel(pending(c,0));PrayerStore.setPlanned(c,0);return}
        val s=PrayerStore.read(c);val now=Instant.now()
        // Resume/reboot may race a due broadcast. Deliver a still-valid planned notice first.
        val previous=PrayerStore.planned(c)
        if(previous>0&&previous<=now.toEpochMilli()&&now.toEpochMilli()-previous<=600000)deliver(c,previous,now,s,n)
        manager.cancel(pending(c,0))
        val at=PrayerNoticePolicy.next(now,s,n).firstOrNull{!PrayerStore.delivered(c,it)}?.deliverAt
            ?:now.atZone(s.place.effectiveZone(now)).toLocalDate().plusDays(1).atStartOfDay(s.place.effectiveZone(now)).toInstant()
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
        reschedule(c)
    }
    private fun deliver(c:Context,expected:Long,now:Instant,s:PrayerSettings,n:PrayerNoticeConfig){
        val planned=Instant.ofEpochMilli(expected)
        if(canNotify(c)){
            val fa=PrayerStore.fa(c)
            val manager=c.getSystemService(NotificationManager::class.java)
            ensureChannels(c,fa)
            PrayerNoticePolicy.due(now,planned,PrayerNoticePolicy.upcoming(now,s,n)).filter{!PrayerStore.delivered(c,it)}.forEach{notice->
                val time=notice.prayerAt.atZone(s.place.effectiveZone(notice.prayerAt)).format(DateTimeFormatter.ofPattern("HH:mm",Locale.ROOT))
                val title=PrayerLabels.name(notice.event,fa)+" · "+s.place.title(fa)
                val detail=time+(if(notice.leadMinutes>0)if(fa)" · "+notice.leadMinutes+" دقیقه مانده" else " · "+notice.leadMinutes+" min before" else "")+(if(notice.estimated)if(fa)" · تخمینی" else " · estimated" else "")
                val open=PendingIntent.getActivity(c,711,Intent(c,MainActivity::class.java).putExtra("open_prayer",true).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
                val notification=NotificationCompat.Builder(c,channel(n.sounds[notice.event]?:PrayerNoticeSound.DEFAULT)).setSmallIcon(android.R.drawable.ic_lock_idle_alarm).setContentTitle(title).setContentText(detail)
                    .setContentIntent(open).setAutoCancel(true).setCategory(NotificationCompat.CATEGORY_REMINDER).build()
                if(PrayerStore.markDelivered(c,notice)){
                    // Keep the existing ordinary notification as fallback even if Android denies full playback.
                    try{manager.notify(notice.event.name+"/"+notice.leadMinutes,720+notice.event.ordinal,notification)}catch(_:SecurityException){}
                    if(notice.leadMinutes==0)AdhanPlaybackService.request(c,notice.event,n,notice.deliverAt.toEpochMilli())
                }
            }
        }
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
