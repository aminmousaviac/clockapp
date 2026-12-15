package ir.clockapp.engine.activity

import android.Manifest
import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import ir.clockapp.ClockApplication
import ir.clockapp.MainActivity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.util.concurrent.Callable

/** Silent best-effort local alerts; never invoked from alarm execution or source writes. */
object AchievementAlerts{
    private const val CHANNEL="sepideh_achievements_v1"
    private const val NOTICE=26030
    private val lock=Mutex()
    private val markerLock=Any()
    private fun store(c:Context)=c.getSharedPreferences("sepideh_achievement_alerts",Context.MODE_PRIVATE)
    private fun seen(c:Context)=store(c).getStringSet("seen",emptySet()).orEmpty().toSet()
    private fun ids(s:AchievementSnapshot)=s.medals.filter{it.reached}.map{it.id}.toSet()
    /** Do not announce existing medals when the user explicitly enables alerts. */
    internal fun baseline(c:Context,s:AchievementSnapshot)=synchronized(markerLock){
        check(store(c).edit().putStringSet("seen",seen(c)+ids(s)).commit())
    }
    private fun claim(c:Context,s:AchievementSnapshot):Boolean=synchronized(markerLock){
        val old=seen(c);val fresh=ids(s)-old
        fresh.isNotEmpty()&&store(c).edit().putStringSet("seen",old+fresh).commit()
    }
    @SuppressLint("MissingPermission")
    suspend fun refresh(c:Context,fa:Boolean)=withContext(Dispatchers.IO){
        lock.withLock{
            val d=(c.applicationContext as ClockApplication).database
            val manager=c.getSystemService(NotificationManager::class.java)?:return@withLock
            if(d.activity().preferences()?.let{it.enabled&&it.notifications}!=true){manager.cancel(NOTICE);return@withLock}
            val s=d.runInTransaction(Callable{
                if(d.activity().preferences()?.let{it.enabled&&it.notifications}==true)AchievementRepository.calculate(d) else null
            })?:return@withLock
            val old=seen(c);val fresh=ids(s)-old
            if(fresh.isEmpty())return@withLock
            if(Build.VERSION.SDK_INT>=33&&c.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED)return@withLock
            if(!manager.areNotificationsEnabled())return@withLock
            manager.createNotificationChannel(NotificationChannel(CHANNEL,if(fa)"دستاوردهای سپیده" else "Sepideh achievements",NotificationManager.IMPORTANCE_LOW).apply{
                setSound(null,null);enableVibration(false);setShowBadge(false)
            })
            if(manager.getNotificationChannel(CHANNEL)?.importance==NotificationManager.IMPORTANCE_NONE)return@withLock
            // Commit before dispatch: may miss an alert after interruption, but never replay a seen ID.
            if(!claim(c,s))return@withLock
            if(d.activity().preferences()?.let{it.enabled&&it.notifications}!=true)return@withLock
            val intent=Intent(c,MainActivity::class.java).putExtra("open_today",true).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            val pending=PendingIntent.getActivity(c,NOTICE,intent,PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            manager.notify(NOTICE,Notification.Builder(c,CHANNEL)
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setContentTitle(if(fa)"دستاورد تازه در سپیده" else "New achievement in Sepideh")
                .setContentText(if(fa)"مسیر پیشرفتت را در بخش بیشتر ببین." else "See your progress in More.")
                .setContentIntent(pending).setAutoCancel(true).setOnlyAlertOnce(true)
                .setVisibility(Notification.VISIBILITY_PRIVATE).build())
        }
    }
}
