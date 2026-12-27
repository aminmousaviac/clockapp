package ir.clockapp.feature.widget

import ir.clockapp.core.time.AppTime

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.*
import android.content.*
import android.os.Build
import android.os.SystemClock
import android.util.TypedValue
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
    override fun onRestored(c:Context,oldWidgetIds:IntArray,newWidgetIds:IntArray){
        if(!c.getSystemService(android.os.UserManager::class.java).isUserUnlocked)return
        runCatching{
            WidgetProfiles.restoreIds(c,oldWidgetIds,newWidgetIds,1)
        }.onFailure{android.util.Log.w("SepidehWidget","Widget ID restore unavailable",it)}
    }
    override fun onDeleted(c:Context,ids:IntArray){ids.forEach{WidgetProfiles.delete(c,it)};refreshAll(c,ids.toSet())}
    override fun onDisabled(c:Context){c.getSystemService(AlarmManager::class.java).cancel(refreshIntent(c))}
    override fun onReceive(c:Context,intent:Intent){
        super.onReceive(c,intent)
        if(intent.action==REFRESH)refreshAll(c)
    }
    companion object{
        private const val REFRESH="ir.clockapp.PRAYER_WIDGET_REFRESH"
        fun ids(c:Context)=AppWidgetManager.getInstance(c).getAppWidgetIds(ComponentName(c,PrayerWidgetProvider::class.java))
        private fun refreshIntent(c:Context)=PendingIntent.getBroadcast(c,712,Intent(c,PrayerWidgetProvider::class.java).setAction(REFRESH),PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        internal data class Frame(val settings:PrayerSettings,val date:LocalDate,val day:PrayerDay,val next:PrayerTime?)
        internal fun frame(now:Instant,s:PrayerSettings,events:Set<PrayerEvent>):Frame{
            val date=now.atZone(s.place.effectiveZone(now)).toLocalDate()
            return Frame(s,date,PrayerEngine.calculate(date,s),PrayerEngine.next(now,s,events))
        }
        @Synchronized fun refreshAll(c:Context,excluded:Set<Int> = emptySet()){
            if(!PrayerReminderScheduler.unlocked(c))return
            val manager=AppWidgetManager.getInstance(c);val ids=ids(c).filterNot{it in excluded}
            val alarm=c.getSystemService(AlarmManager::class.java);val pi=refreshIntent(c)
            if(ids.isEmpty()){alarm.cancel(pi);return}
            val base=PrayerStore.read(c);val fa=PrayerStore.fa(c);val now=Instant.now()
            val frames=mutableMapOf<Pair<PrayerSettings,Set<PrayerEvent>>,Frame>()
            val deadlines=mutableListOf<Instant>()
            ids.forEach{id->runCatching{
                val o=WidgetProfiles.prayer(c,id);val s=o.settings(base)
                val f=frames.getOrPut(s to o.nextEvents()){frame(now,s,o.nextEvents())}
                val sizes=WidgetBounds.reported(c,id)
                val v=when{
                    Build.VERSION.SDK_INT>=31&&sizes.isNotEmpty()->RemoteViews(sizes.associateWith{size->render(c,id,o,f,now,fa,size.width,size.height)})
                    sizes.size>=2->RemoteViews(render(c,id,o,f,now,fa,sizes[1].width,sizes[1].height),render(c,id,o,f,now,fa,sizes[0].width,sizes[0].height))
                    else->{val size=sizes.firstOrNull();render(c,id,o,f,now,fa,size?.width?:180f,size?.height?:110f)}
                }
                // Retry a failed host update at the next normal boundary as well.
                deadlines+=PrayerWidgetPolicy.refreshAt(now,s,if(o.layout==PrayerWidgetLayout.TABLE)null else f.next?.at)
                manager.updateAppWidget(id,v)
            }.onFailure{android.util.Log.w("SepidehWidget","Prayer widget update failed",it)}}
            alarm.cancel(pi)
            val refresh=deadlines.minOrNull()?.toEpochMilli()?:now.plusSeconds(1800).toEpochMilli()
            // Single non-wakeup boundary for all installed prayer widgets, never one alarm per second.
            if(PrayerReminderScheduler.exact(c)){
                try{alarm.setExact(AlarmManager.RTC,refresh,pi);return}catch(_:SecurityException){}
            }
            alarm.set(AlarmManager.RTC,refresh,pi)
        }
        internal fun render(c:Context,id:Int,o:PrayerWidgetOptions,f:Frame,now:Instant,appFa:Boolean,width:Float,height:Float,preview:Boolean=false):RemoteViews{
            val studio=o.design==WidgetDesign.STUDIO
            val v=RemoteViews(c.packageName,if(studio)R.layout.prayer_widget_studio else R.layout.prayer_widget)
            val fa=o.fa(appFa);val digits=o.digitMode(appFa);val s=f.settings
            val settings=WidgetDesignPolicy.settings(o.design,o.showSettings,width,height,c.resources.configuration.fontScale)
            val canCount=preview||PrayerReminderScheduler.exact(c)
            val g=PrayerWidgetSizing.calculate(width,height,if(studio&&!canCount)o.copy(countdown=false)else o,c.resources.configuration.fontScale)
            val fmt=DateTimeFormatter.ofPattern(if(o.twelve)"hh:mm a" else "HH:mm",Locale.ROOT)
            fun time(t:PrayerTime):String{
                val z=t.at?.let{it.atZone(s.place.effectiveZone(it))}?:return "—"
                val delta=z.toLocalDate().toEpochDay()-f.date.toEpochDay()
                return ClockFormat.digits(z.format(fmt),digits)+(if(delta!=0L)if(delta>0)" +1" else " −1" else "")+(if(t.quality==PrayerQuality.ESTIMATED)"*" else "")
            }
            fun show(id:Int,visible:Boolean){v.setViewVisibility(id,if(visible)View.VISIBLE else View.GONE)}
            fun text(id:Int,value:String,size:Float,color:Int){v.setTextViewText(id,value);v.setTextViewTextSize(id,TypedValue.COMPLEX_UNIT_SP,size);v.setTextColor(id,color)}
            val ink=ClockColors.safe(o.foreground,o.background);val accent=ClockColors.safe(o.accent,o.background)
            val bg=(o.background and 0xffffff) or ((o.opacity*255/100) shl 24)
            v.setImageViewBitmap(R.id.prayer_bg,FlipWidgetProvider.rounded(bg,o.corner.toFloat(),width,height,panel=true))
            val pad=(g.padding*c.resources.displayMetrics.density).toInt()
            v.setViewPadding(R.id.prayer_content,pad,pad,pad,pad)
            if(studio)v.setInt(R.id.prayer_content,"setLayoutDirection",if(fa)View.LAYOUT_DIRECTION_RTL else View.LAYOUT_DIRECTION_LTR)
            text(R.id.prayer_city,s.place.title(fa),g.headerSp,ink);show(R.id.prayer_city,g.city)
            text(R.id.prayer_date,ClockFormat.date(f.date,o.calendar,DateStyle.SHORT,digits,fa),g.headerSp,ink);show(R.id.prayer_date,g.date)
            v.setString(R.id.prayer_clock,"setTimeZone",AppTime.widgetZoneId(f.day.zone))
            val format=if(o.twelve)"hh:mm a" else "HH:mm"
            v.setCharSequence(R.id.prayer_clock,"setFormat12Hour",format);v.setCharSequence(R.id.prayer_clock,"setFormat24Hour",format)
            v.setTextColor(R.id.prayer_clock,ink);v.setTextViewTextSize(R.id.prayer_clock,TypedValue.COMPLEX_UNIT_SP,if(studio)g.nextSp else g.countdownSp);show(R.id.prayer_clock,g.clock)
            val next=f.next;val at=next?.at
            val nextLabel=if(next==null||at==null){if(fa)"وقت بعدی ناموجود" else "Next time unavailable"}else PrayerLabels.name(next.event,fa)
            text(R.id.prayer_next,if(studio||next==null||at==null)nextLabel else nextLabel+" · "+time(next),if(studio)g.headerSp else g.nextSp,accent)
            show(R.id.prayer_next,g.next)
            if(studio){
                text(R.id.prayer_next_time,if(next==null||at==null)"—" else time(next),g.nextSp,ink)
                show(R.id.prayer_next_time,g.next)
            }
            v.setTextColor(R.id.prayer_countdown,ink);v.setTextViewTextSize(R.id.prayer_countdown,TypedValue.COMPLEX_UNIT_SP,g.countdownSp)
            if(at!=null&&g.countdown){
                v.setChronometer(R.id.prayer_countdown,SystemClock.elapsedRealtime()+(at.toEpochMilli()-now.toEpochMilli()).coerceAtLeast(0L),null,true)
                v.setChronometerCountDown(R.id.prayer_countdown,true)
            }else v.setChronometer(R.id.prayer_countdown,SystemClock.elapsedRealtime(),null,false)
            show(R.id.prayer_countdown,g.countdown&&at!=null)
            val events=PrayerEvent.entries.filter{it in o.events}
            val shown=events.take(g.detailRows)
            val more=events.size-shown.size
            val lines=shown.map{e->PrayerLabels.name(e,fa)+"  "+time(f.day[e])}
            val detail=lines.mapIndexed{i,line->if(i==lines.lastIndex&&more>0)line+"  +"+ClockFormat.digits(more.toString(),digits)else line}.joinToString("\n")
            if(studio){
                val rows=intArrayOf(R.id.prayer_row_0,R.id.prayer_row_1,R.id.prayer_row_2,R.id.prayer_row_3,R.id.prayer_row_4,R.id.prayer_row_5,R.id.prayer_row_6,R.id.prayer_row_7,R.id.prayer_row_8)
                val labels=intArrayOf(R.id.prayer_label_0,R.id.prayer_label_1,R.id.prayer_label_2,R.id.prayer_label_3,R.id.prayer_label_4,R.id.prayer_label_5,R.id.prayer_label_6,R.id.prayer_label_7,R.id.prayer_label_8)
                val values=intArrayOf(R.id.prayer_value_0,R.id.prayer_value_1,R.id.prayer_value_2,R.id.prayer_value_3,R.id.prayer_value_4,R.id.prayer_value_5,R.id.prayer_value_6,R.id.prayer_value_7,R.id.prayer_value_8)
                show(R.id.prayer_table,shown.isNotEmpty())
                rows.forEachIndexed{i,row->
                    val e=shown.getOrNull(i)
                    show(row,e!=null)
                    if(e!=null){
                        val color=if(e==next?.event&&next.at==f.day[e].at)accent else ink
                        text(labels[i],PrayerLabels.name(e,fa),g.detailSp,color)
                        text(values[i],time(f.day[e])+(if(i==shown.lastIndex&&more>0)"  +" + ClockFormat.digits(more.toString(),digits) else ""),g.detailSp,color)
                    }
                }
                show(R.id.prayer_today,false)
            }else{
                text(R.id.prayer_today,detail,g.detailSp,ink);v.setInt(R.id.prayer_today,"setMaxLines",g.detailRows.coerceAtLeast(1));show(R.id.prayer_today,shown.isNotEmpty())
            }
            text(R.id.prayer_settings,if(studio)"⚙" else if(fa)"تنظیمات ⚙" else "Settings ⚙",if(studio)18f else 10f,ink)
            show(R.id.prayer_settings,settings)
            v.setContentDescription(R.id.prayer_settings,if(fa)"تنظیمات این ویجت" else "Settings for this widget")
            if(preview)return v
            val config=PendingIntent.getActivity(c,id,Intent(c,PrayerWidgetConfigActivity::class.java).putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,id),PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            val open=PendingIntent.getActivity(c,713,Intent(c,MainActivity::class.java).putExtra("open_prayer",true).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP),PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            v.setOnClickPendingIntent(R.id.prayer_root,open);v.setOnClickPendingIntent(R.id.prayer_settings,if(settings)config else null)
            return v
        }
    }
}
