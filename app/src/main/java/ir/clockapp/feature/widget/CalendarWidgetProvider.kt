package ir.clockapp.feature.widget

import android.app.*
import android.appwidget.*
import android.content.*
import android.os.Build
import android.util.TypedValue
import android.view.View
import android.widget.RemoteViews
import ir.clockapp.MainActivity
import ir.clockapp.R
import ir.clockapp.engine.calendar.*
import ir.clockapp.engine.prayer.*
import java.time.*
import kotlin.math.min

class CalendarWidgetProvider:AppWidgetProvider(){
    override fun onUpdate(c:Context,m:AppWidgetManager,ids:IntArray){refreshAll(c)}
    override fun onAppWidgetOptionsChanged(c:Context,m:AppWidgetManager,id:Int,options:android.os.Bundle){refreshAll(c)}
    override fun onDeleted(c:Context,ids:IntArray){ids.forEach{WidgetProfiles.delete(c,it)};refreshAll(c,ids.toSet())}
    override fun onDisabled(c:Context){c.getSystemService(AlarmManager::class.java).cancel(pending(c))}
    override fun onReceive(c:Context,intent:Intent){super.onReceive(c,intent);if(intent.action==REFRESH)refreshAll(c)}
    companion object{
        private const val REFRESH="ir.clockapp.CALENDAR_WIDGET_REFRESH"
        fun ids(c:Context)=AppWidgetManager.getInstance(c).getAppWidgetIds(ComponentName(c,CalendarWidgetProvider::class.java))
        private fun pending(c:Context)=PendingIntent.getBroadcast(c,742,Intent(c,CalendarWidgetProvider::class.java).setAction(REFRESH),PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        @Synchronized fun refreshAll(c:Context,excluded:Set<Int> = emptySet()){
            if(!PrayerReminderScheduler.unlocked(c))return
            val m=AppWidgetManager.getInstance(c);val ids=ids(c).filterNot{it in excluded}
            val am=c.getSystemService(AlarmManager::class.java);val pi=pending(c)
            if(ids.isEmpty()){am.cancel(pi);return}
            val today=LocalDate.now();val fa=PrayerStore.fa(c)
            val events=runCatching{PlannerStore.events(c)}.getOrDefault(emptyList())
            ids.forEach{id->runCatching{
                val o=WidgetProfiles.calendar(c,id);val sizes=WidgetBounds.reported(c,id)
                val v=when{
                    Build.VERSION.SDK_INT>=31&&sizes.isNotEmpty()->RemoteViews(sizes.associateWith{size->render(c,id,o,today,fa,events,size.width,size.height)})
                    sizes.size>=2->RemoteViews(render(c,id,o,today,fa,events,sizes[1].width,sizes[1].height),render(c,id,o,today,fa,events,sizes[0].width,sizes[0].height))
                    else->{val size=sizes.firstOrNull();render(c,id,o,today,fa,events,size?.width?:180f,size?.height?:110f)}
                }
                m.updateAppWidget(id,v)
            }.onFailure{android.util.Log.w("SepidehWidget","Calendar widget update failed",it)}}
            am.cancel(pi)
            val at=today.plusDays(1).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()+1000
            if(PrayerReminderScheduler.exact(c)){try{am.setExact(AlarmManager.RTC,at,pi);return}catch(_:SecurityException){}}
            am.set(AlarmManager.RTC,at,pi)
        }
        internal fun render(c:Context,id:Int,o:CalendarWidgetOptions,date:LocalDate,appFa:Boolean,events:List<PlannerEvent>,w:Float,h:Float,preview:Boolean=false):RemoteViews{
            val v=RemoteViews(c.packageName,R.layout.calendar_widget)
            val fa=o.fa(appFa);val digits=o.digitMode(appFa);val mode=if(o.solar)CalendarMode.PERSIAN else CalendarMode.GREGORIAN
            val ink=ClockColors.safe(o.foreground,o.background);val accent=ClockColors.safe(o.accent,o.background)
            val bg=(o.background and 0xffffff) or ((o.opacity*255/100) shl 24)
            v.setImageViewBitmap(R.id.calendar_bg,FlipWidgetProvider.rounded(bg,o.corner.toFloat(),w,h))
            fun text(id:Int,value:String,size:Float,color:Int){
                v.setTextViewText(id,value);v.setTextColor(id,color);v.setTextViewTextSize(id,TypedValue.COMPLEX_UNIT_SP,size)
                v.setViewVisibility(id,if(value.isBlank())View.GONE else View.VISIBLE)
            }
            val scale=o.textScale/100f
            val month=ir.clockapp.feature.calendar.monthTitle(date,o.solar,fa)
            val day=ClockFormat.date(date,mode,DateStyle.SHORT,digits,fa)
            val p=PersianCalendar.fromGregorian(date)
            val detail=mutableListOf<String>()
            val personal=if(o.showPersonal)PlannerPolicy.day(events,date)else emptyList()
            if(o.showLunar)detail+=(if(fa)"قمری تقریبی "else "Hijri est. ")+ClockFormat.digits(PlannerDates.lunar(date),digits)
            if(o.showOccasions)detail+=IranHolidays.occasions(p).map{it.title(fa)}
            detail+=personal.map{it.title}
            val fs=c.resources.configuration.fontScale.coerceAtLeast(1f)
            val bodySize=min(14f*scale,((w-16)/20f)/fs).coerceAtLeast(8f)
            v.setViewVisibility(R.id.calendar_month_grid,View.GONE)
            when(o.layout){
                CalendarWidgetLayout.DATE->{
                    text(R.id.calendar_title,date.dayOfWeek.getDisplayName(java.time.format.TextStyle.FULL,if(fa)java.util.Locale.forLanguageTag("fa")else java.util.Locale.ENGLISH),12f*scale,ink)
                    text(R.id.calendar_day,day,min(22f*scale,(w-16)/6.5f/fs).coerceAtLeast(11f),accent)
                    val n=((h-76)/(bodySize*1.5f*fs)).toInt().coerceIn(0,5)
                    text(R.id.calendar_body,detail.take(n).joinToString("\n"),bodySize,ink)
                }
                CalendarWidgetLayout.MONTH->{
                    text(R.id.calendar_title,month,12f*scale,accent)
                    text(R.id.calendar_day,"",12f,ink)
                    if(w<140f||h<125f){
                        text(R.id.calendar_day,day,14f*scale,ink)
                        text(R.id.calendar_body,if(fa)"برای نمایش ماه، ویجت را بزرگ‌تر کن"else "Resize for month view",bodySize,ink)
                    }else{
                        val grid=PlannerDates.grid(date,o.solar)
                        val names=if(fa)listOf("ش","ی","د","س","چ","پ","ج")else listOf("Sa","Su","Mo","Tu","We","Th","Fr")
                        val headers=intArrayOf(R.id.calendar_head_0,R.id.calendar_head_1,R.id.calendar_head_2,R.id.calendar_head_3,R.id.calendar_head_4,R.id.calendar_head_5,R.id.calendar_head_6)
                        val cells=intArrayOf(R.id.calendar_cell_0,R.id.calendar_cell_1,R.id.calendar_cell_2,R.id.calendar_cell_3,R.id.calendar_cell_4,R.id.calendar_cell_5,R.id.calendar_cell_6,R.id.calendar_cell_7,R.id.calendar_cell_8,R.id.calendar_cell_9,R.id.calendar_cell_10,R.id.calendar_cell_11,R.id.calendar_cell_12,R.id.calendar_cell_13,R.id.calendar_cell_14,R.id.calendar_cell_15,R.id.calendar_cell_16,R.id.calendar_cell_17,R.id.calendar_cell_18,R.id.calendar_cell_19,R.id.calendar_cell_20,R.id.calendar_cell_21,R.id.calendar_cell_22,R.id.calendar_cell_23,R.id.calendar_cell_24,R.id.calendar_cell_25,R.id.calendar_cell_26,R.id.calendar_cell_27,R.id.calendar_cell_28,R.id.calendar_cell_29,R.id.calendar_cell_30,R.id.calendar_cell_31,R.id.calendar_cell_32,R.id.calendar_cell_33,R.id.calendar_cell_34,R.id.calendar_cell_35,R.id.calendar_cell_36,R.id.calendar_cell_37,R.id.calendar_cell_38,R.id.calendar_cell_39,R.id.calendar_cell_40,R.id.calendar_cell_41)
                        val rows=intArrayOf(R.id.calendar_row_1,R.id.calendar_row_2,R.id.calendar_row_3,R.id.calendar_row_4,R.id.calendar_row_5,R.id.calendar_row_6)
                        val font=minOf(15f*scale,(w-12)/7f/2.5f/fs,(h-48)/(grid.size/7+1)/1.35f/fs).coerceAtLeast(8f)
                        text(R.id.calendar_body,"",font,ink)
                        v.setViewVisibility(R.id.calendar_month_grid,View.VISIBLE)
                        headers.forEachIndexed{i,view->text(view,names[if(fa)6-i else i],font,accent)}
                        rows.forEachIndexed{i,view->v.setViewVisibility(view,if(i<grid.size/7)View.VISIBLE else View.GONE)}
                        cells.forEachIndexed{i,view->
                            val slot=(i/7)*7+(if(fa)6-i%7 else i%7)
                            val d=grid.getOrNull(slot)
                            if(d==null){
                                // Empty cells must retain layout weight.
                                v.setTextViewText(view," ");v.setViewVisibility(view,View.VISIBLE)
                                if(!preview)v.setOnClickPendingIntent(view,null)
                            }else{
                                val pd=PersianCalendar.fromGregorian(d)
                                val n=if(o.solar)pd.day else d.dayOfMonth
                                val holiday=d.dayOfWeek==DayOfWeek.FRIDAY||o.showOccasions&&IranHolidays.official(pd)!=null
                                val marked=o.showPersonal&&events.any{it.occurs(d)}
                                val marker=if(d==date)"*" else if(marked)"•" else ""
                                val color=if(d==date)accent else if(holiday)ClockColors.safe(0xffe45b61.toInt(),o.background)else ink
                                text(view,ClockFormat.digits(n.toString(),digits)+marker,font,color)
                                if(!preview){
                                    val intent=Intent(c,MainActivity::class.java).setData(android.net.Uri.parse("sepideh://calendar/"+id+"/"+d)).putExtra("open_calendar",true).putExtra("calendar_date",d.toString()).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                                    val tap=PendingIntent.getActivity(c,id,intent,PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
                                    v.setOnClickPendingIntent(view,tap)
                                }
                            }
                        }
                    }
                }
                CalendarWidgetLayout.AGENDA->{
                    text(R.id.calendar_title,if(fa)"برنامه‌های پیش رو"else "Upcoming",14f*scale,accent)
                    text(R.id.calendar_day,day,12f*scale,ink)
                    val lines=if(!o.showPersonal)listOf(if(fa)"نمایش رویداد شخصی خاموش است"else "Personal event display is off")else
                        PlannerPolicy.agenda(events,date,7).map{item->ClockFormat.date(item.date,mode,DateStyle.SHORT,digits,fa)+" · "+(item.event.startMinute?.let{ir.clockapp.feature.calendar.eventTime(it)}?:"")+" "+item.event.title}
                    val n=((h-68)/(bodySize*1.5f*fs)).toInt().coerceIn(1,8)
                    text(R.id.calendar_body,lines.take(n).ifEmpty{listOf(if(fa)"بدون رویداد"else "No events")}.joinToString("\n"),bodySize,ink)
                }
            }
            text(R.id.calendar_settings,if(fa)"تنظیمات ⚙"else"Settings ⚙",10f,ink)
            if(!preview){
                val open=PendingIntent.getActivity(c,id,Intent(c,MainActivity::class.java).putExtra("open_calendar",true).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP),PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
                val config=PendingIntent.getActivity(c,id,Intent(c,CalendarWidgetConfigActivity::class.java).putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,id),PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
                v.setOnClickPendingIntent(R.id.calendar_root,open);v.setOnClickPendingIntent(R.id.calendar_settings,config)
            }
            return v
        }
    }
}
