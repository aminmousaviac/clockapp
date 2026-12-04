package ir.clockapp.feature.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.os.Bundle
import android.os.UserManager
import android.view.View
import android.widget.RemoteViews
import ir.clockapp.MainActivity
import ir.clockapp.R
import ir.clockapp.engine.calendar.*
import ir.clockapp.feature.clock.nextVisibleAlarm
import java.time.*
import java.time.format.DateTimeFormatter
import kotlin.math.min

class FlipWidgetProvider:AppWidgetProvider(){
    override fun onUpdate(c:Context,m:AppWidgetManager,ids:IntArray){ids.forEach{update(c,it)};scheduleDate(c)}
    override fun onAppWidgetOptionsChanged(c:Context,m:AppWidgetManager,id:Int,options:Bundle){update(c,id)}
    override fun onDeleted(c:Context,ids:IntArray){ids.forEach{ClockOptionsStore.delete(c,key(it))}}
    override fun onDisabled(c:Context){c.getSystemService(AlarmManager::class.java).cancel(dateIntent(c))}
    override fun onReceive(c:Context,intent:Intent){
        super.onReceive(c,intent)
        if(intent.action in listOf(DATE_REFRESH,Intent.ACTION_DATE_CHANGED,Intent.ACTION_TIME_CHANGED,Intent.ACTION_TIMEZONE_CHANGED,
                Intent.ACTION_BOOT_COMPLETED,Intent.ACTION_MY_PACKAGE_REPLACED,AlarmManager.ACTION_NEXT_ALARM_CLOCK_CHANGED)){
            refreshAll(c)
            if(intent.action!=AlarmManager.ACTION_NEXT_ALARM_CLOCK_CHANGED)scheduleDate(c)
        }
    }
    companion object{
        private const val DATE_REFRESH="ir.clockapp.WIDGET_DATE_REFRESH"
        fun key(id:Int)="widget_$id"
        fun ids(c:Context)=AppWidgetManager.getInstance(c).getAppWidgetIds(ComponentName(c,FlipWidgetProvider::class.java))
        fun refreshAll(c:Context){
            if(!c.getSystemService(UserManager::class.java).isUserUnlocked)return
            ids(c).forEach{runCatching{update(c,it)}}
        }
        private fun dateIntent(c:Context)=PendingIntent.getBroadcast(c,0,Intent(c,FlipWidgetProvider::class.java).setAction(DATE_REFRESH),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        fun scheduleDate(c:Context){
            if(ids(c).isEmpty())return
            // No per-minute alarms. TextClock is maintained by the host. Date refresh is best effort.
            val next=LocalDate.now().plusDays(1).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
            runCatching{c.getSystemService(AlarmManager::class.java).setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,next,dateIntent(c))}
        }
        private fun rounded(color:Int,radius:Float):Bitmap=Bitmap.createBitmap(64,64,Bitmap.Config.ARGB_8888).also{b->
            Canvas(b).drawRoundRect(RectF(0f,0f,64f,64f),radius,radius,Paint(Paint.ANTI_ALIAS_FLAG).apply{this.color=color})
        }
        fun update(c:Context,id:Int){
            val m=AppWidgetManager.getInstance(c)
            if(id !in ids(c))return
            val o=ClockOptionsStore.read(c,key(id))
            val v=RemoteViews(c.packageName,R.layout.flip_widget)
            val bounds=m.getAppWidgetOptions(id)
            val width=bounds.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH,180).coerceAtLeast(90)
            val height=bounds.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT,110).coerceAtLeast(70)
            val extra=24f+(if(o.date)28f else 0f)+(if(o.twelve)14f else 0f)
            val size=min((width-18f)/(if(o.seconds)3 else 2)*.75f,(height-extra)*.8f).coerceIn(14f,96f)
            val bg=(o.background and 0xffffff) or ((o.opacity*255/100) shl 24)
            v.setImageViewBitmap(R.id.widget_bg,rounded(bg,8f))
            val panel=rounded(o.panel,7f)
            val clockIds=listOf(R.id.widget_hour,R.id.widget_minute,R.id.widget_second)
            listOf(R.id.widget_hour_bg,R.id.widget_minute_bg,R.id.widget_second_bg).forEach{v.setImageViewBitmap(it,panel)}
            listOf(R.id.widget_hour_seam,R.id.widget_minute_seam,R.id.widget_second_seam).forEach{v.setInt(it,"setBackgroundColor",o.background)}
            clockIds.zip(listOf(if(o.twelve)"hh" else "HH","mm",if(o.seconds)"ss"else "mm")).forEach{(view,format)->
                v.setCharSequence(view,"setFormat12Hour",format);v.setCharSequence(view,"setFormat24Hour",format)
                v.setTextColor(view,o.foreground);v.setTextViewTextSize(view,android.util.TypedValue.COMPLEX_UNIT_SP,size)
            }
            v.setViewVisibility(R.id.widget_second_panel,if(o.seconds)View.VISIBLE else View.GONE)
            v.setViewVisibility(R.id.widget_ampm,if(o.twelve)View.VISIBLE else View.GONE)
            v.setTextColor(R.id.widget_ampm,o.foreground)
            v.setTextColor(R.id.widget_settings,o.foreground)
            v.setTextColor(R.id.widget_date,o.foreground)
            v.setTextColor(R.id.widget_next,o.foreground)
            val date=runCatching{ClockFormat.date(LocalDate.now(),o.calendar,o.dateStyle,o.digits,o.fa)}.getOrDefault(LocalDate.now().toString())
            v.setTextViewText(R.id.widget_date,date)
            v.setViewVisibility(R.id.widget_date,if(o.date)View.VISIBLE else View.GONE)
            val next=if(o.nextAlarm)nextVisibleAlarm(c)else null
            v.setViewVisibility(R.id.widget_next,if(next!=null)View.VISIBLE else View.INVISIBLE)
            if(next!=null)v.setTextViewText(R.id.widget_next,(if(o.fa)"زنگ بعدی: "else "Next: ")+ClockFormat.digits(Instant.ofEpochMilli(next).atZone(ZoneId.systemDefault()).let{z->ir.clockapp.engine.calendar.WeekdayOrder.full(z.dayOfWeek.value-1,o.fa)+" "+z.format(DateTimeFormatter.ofPattern("HH:mm"))},o.digits))
            val config=PendingIntent.getActivity(c,id,Intent(c,WidgetConfigActivity::class.java).putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,id),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            v.setOnClickPendingIntent(R.id.widget_settings,config);v.setOnClickPendingIntent(R.id.widget_date,config)
            v.setOnClickPendingIntent(R.id.widget_time,PendingIntent.getActivity(c,0,Intent(c,MainActivity::class.java).putExtra("open_clock",true),PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE))
            m.updateAppWidget(id,v)
        }
    }
}
