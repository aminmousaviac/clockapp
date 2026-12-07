package ir.clockapp.feature.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.*
import android.content.*
import android.os.SystemClock
import android.view.View
import android.widget.RemoteViews
import ir.clockapp.MainActivity
import ir.clockapp.R
import ir.clockapp.engine.prayer.*
import ir.clockapp.engine.calendar.*
import java.time.*
import java.time.format.DateTimeFormatter
import java.util.Locale

class PrayerWidgetProvider:AppWidgetProvider(){
    override fun onUpdate(c:Context,m:AppWidgetManager,ids:IntArray){refreshAll(c)}
    override fun onAppWidgetOptionsChanged(c:Context,m:AppWidgetManager,id:Int,options:android.os.Bundle){refreshAll(c)}
    override fun onDisabled(c:Context){c.getSystemService(AlarmManager::class.java).cancel(refreshIntent(c))}
    override fun onReceive(c:Context,intent:Intent){
        super.onReceive(c,intent)
        if(intent.action==REFRESH)refreshAll(c)
    }
    companion object{
        private const val REFRESH="ir.clockapp.PRAYER_WIDGET_REFRESH"
        fun ids(c:Context)=AppWidgetManager.getInstance(c).getAppWidgetIds(ComponentName(c,PrayerWidgetProvider::class.java))
        private fun refreshIntent(c:Context)=PendingIntent.getBroadcast(c,712,Intent(c,PrayerWidgetProvider::class.java).setAction(REFRESH),PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        fun refreshAll(c:Context){
            if(!PrayerReminderScheduler.unlocked(c))return
            val manager=AppWidgetManager.getInstance(c);val ids=ids(c)
            val alarm=c.getSystemService(AlarmManager::class.java);val pi=refreshIntent(c);alarm.cancel(pi)
            if(ids.isEmpty())return
            val s=PrayerStore.read(c);val fa=PrayerStore.fa(c);val now=Instant.now()
            val date=now.atZone(s.place.zoneId).toLocalDate()
            val next=PrayerEngine.next(now,s)
            val day=PrayerEngine.calculate(date,s)
            val fmt=DateTimeFormatter.ofPattern("HH:mm",Locale.ROOT)
            val open=PendingIntent.getActivity(c,713,Intent(c,MainActivity::class.java).putExtra("open_prayer",true).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP),PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            ids.forEach{id->
                val v=RemoteViews(c.packageName,R.layout.prayer_widget)
                v.setTextViewText(R.id.prayer_city,s.place.title(fa))
                v.setTextViewText(R.id.prayer_date,ClockFormat.date(date,CalendarMode.PERSIAN,DateStyle.SHORT,if(fa)ClockDigits.PERSIAN else ClockDigits.LATIN,fa))
                val at=next?.at
                if(at!=null&&next!=null){
                    val label=PrayerLabels.name(next.event,fa)+(if(next.quality==PrayerQuality.ESTIMATED)if(fa)" · تخمینی" else " · est." else "")
                    v.setTextViewText(R.id.prayer_next,label+"  "+at.atZone(s.place.zoneId).format(fmt))
                    v.setViewVisibility(R.id.prayer_countdown,View.VISIBLE)
                    v.setChronometer(R.id.prayer_countdown,SystemClock.elapsedRealtime()+(at.toEpochMilli()-now.toEpochMilli()).coerceAtLeast(0L),null,true)
                    v.setChronometerCountDown(R.id.prayer_countdown,true)
                }else{
                    v.setTextViewText(R.id.prayer_next,if(fa)"وقت بعدی ناموجود" else "Next time unavailable")
                    v.setViewVisibility(R.id.prayer_countdown,View.GONE)
                }
                val detail=listOf(PrayerEvent.FAJR,PrayerEvent.DHUHR,PrayerEvent.MAGHRIB).joinToString("  ·  "){e->
                    val t=day[e];PrayerLabels.name(e,fa)+" "+(t.at?.atZone(s.place.zoneId)?.format(fmt)?: "—")+(if(t.quality==PrayerQuality.ESTIMATED)"*" else "")
                }
                v.setTextViewText(R.id.prayer_today,detail)
                val height=manager.getAppWidgetOptions(id).getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT,110)
                v.setViewVisibility(R.id.prayer_today,if(height>=110)View.VISIBLE else View.GONE)
                v.setOnClickPendingIntent(R.id.prayer_root,open);manager.updateAppWidget(id,v)
            }
            val midnight=date.plusDays(1).atStartOfDay(s.place.zoneId).toInstant()
            val refresh=minOf(next?.at?:midnight,midnight).toEpochMilli()+1000
            // No wakeup or per-second alarm: launcher Chronometer drives the display.
            if(PrayerReminderScheduler.exact(c)){
                try{alarm.setExact(AlarmManager.RTC,refresh,pi);return}catch(_:SecurityException){}
            }
            alarm.set(AlarmManager.RTC,refresh,pi)
        }
    }
}
