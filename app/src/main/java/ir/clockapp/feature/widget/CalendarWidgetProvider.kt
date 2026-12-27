package ir.clockapp.feature.widget

import ir.clockapp.core.time.AppTime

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
    override fun onRestored(c:Context,oldWidgetIds:IntArray,newWidgetIds:IntArray){
        if(!c.getSystemService(android.os.UserManager::class.java).isUserUnlocked)return
        runCatching{
            WidgetProfiles.restoreIds(c,oldWidgetIds,newWidgetIds,2)
        }.onFailure{android.util.Log.w("SepidehWidget","Widget ID restore unavailable",it)}
    }
    override fun onDeleted(c:Context,ids:IntArray){ids.forEach{WidgetProfiles.delete(c,it)};refreshAll(c,ids.toSet())}
    override fun onDisabled(c:Context){c.getSystemService(AlarmManager::class.java).cancel(pending(c))}
    override fun onReceive(c:Context,intent:Intent){
        super.onReceive(c,intent)
        if(intent.action==REFRESH)refreshAll(c)
        if(intent.action==NAVIGATE){
            val id=intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,-1)
            if(id !in ids(c)||!PrayerReminderScheduler.unlocked(c))return
            runCatching{
                val date=intent.getStringExtra("date")?.let{LocalDate.parse(it).coerceIn(PlannerDates.min,PlannerDates.max)}
                WidgetProfiles.saveCalendarAnchor(c,id,date)
                refreshAll(c)
            }.onFailure{android.util.Log.w("SepidehWidget","Calendar navigation failed",it)}
        }
    }
    companion object{
        private const val REFRESH="ir.clockapp.CALENDAR_WIDGET_REFRESH"
        private const val NAVIGATE="ir.clockapp.CALENDAR_WIDGET_NAVIGATE"
        fun ids(c:Context)=AppWidgetManager.getInstance(c).getAppWidgetIds(ComponentName(c,CalendarWidgetProvider::class.java))
        private fun pending(c:Context)=PendingIntent.getBroadcast(c,742,Intent(c,CalendarWidgetProvider::class.java).setAction(REFRESH),PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        @Synchronized fun refreshAll(c:Context,excluded:Set<Int> = emptySet()){
            if(!PrayerReminderScheduler.unlocked(c))return
            val m=AppWidgetManager.getInstance(c);val ids=ids(c).filterNot{it in excluded}
            val am=c.getSystemService(AlarmManager::class.java);val pi=pending(c)
            if(ids.isEmpty()){am.cancel(pi);return}
            val today=AppTime.localDate();val fa=PrayerStore.fa(c)
            val events=runCatching{PlannerStore.events(c)}.getOrElse{
                android.util.Log.w("SepidehWidget","Calendar data unavailable; retaining previous render",it)
                return
            }
            ids.forEach{id->runCatching{
                val o=WidgetProfiles.calendar(c,id);val sizes=WidgetBounds.reported(c,id)
                val date=WidgetProfiles.calendarAnchor(c,id)?:today
                val v=when{
                    Build.VERSION.SDK_INT>=31&&sizes.isNotEmpty()->RemoteViews(sizes.associateWith{size->render(c,id,o,date,fa,events,size.width,size.height)})
                    sizes.size>=2->RemoteViews(render(c,id,o,date,fa,events,sizes[1].width,sizes[1].height),render(c,id,o,date,fa,events,sizes[0].width,sizes[0].height))
                    else->{val size=sizes.firstOrNull();render(c,id,o,date,fa,events,size?.width?:180f,size?.height?:110f)}
                }
                m.updateAppWidget(id,v)
            }.onFailure{android.util.Log.w("SepidehWidget","Calendar widget update failed",it)}}
            am.cancel(pi)
            val at=today.plusDays(1).atStartOfDay(AppTime.localZone()).toInstant().toEpochMilli()+1000
            if(PrayerReminderScheduler.exact(c)){try{am.setExact(AlarmManager.RTC,at,pi);return}catch(_:SecurityException){}}
            am.set(AlarmManager.RTC,at,pi)
        }
        internal fun render(c:Context,id:Int,o:CalendarWidgetOptions,anchor:LocalDate,appFa:Boolean,events:List<PlannerEvent>,w:Float,h:Float,preview:Boolean=false):RemoteViews{
            val studio=o.design==WidgetDesign.STUDIO
            val v=RemoteViews(c.packageName,if(studio)R.layout.calendar_widget_studio else R.layout.calendar_widget)
            val fa=o.fa(appFa);val digits=o.digitMode(appFa);val mode=if(o.solar)CalendarMode.PERSIAN else CalendarMode.GREGORIAN
            val ink=ClockColors.safe(o.foreground,o.background);val accent=ClockColors.safe(o.accent,o.background)
            val bg=(o.background and 0xffffff) or ((o.opacity*255/100) shl 24)
            v.setImageViewBitmap(R.id.calendar_bg,FlipWidgetProvider.rounded(bg,o.corner.toFloat(),w,h,panel=true))
            fun text(id:Int,value:String,size:Float,color:Int){
                v.setTextViewText(id,value);v.setTextColor(id,color);v.setTextViewTextSize(id,TypedValue.COMPLEX_UNIT_SP,size)
                v.setViewVisibility(id,if(value.isBlank())View.GONE else View.VISIBLE)
            }
            val today=AppTime.localDate()
            val fs=c.resources.configuration.fontScale.coerceAtLeast(1f)
            val layout=CalendarWidgetPolicy.layout(o.layout,w,h,fs)
            val gridMode=layout==CalendarWidgetLayout.MONTH||layout==CalendarWidgetLayout.WEEK
            val navigation=gridMode&&(!studio||WidgetDesignPolicy.calendarNavigation(layout,w,h,fs))
            val settings=WidgetDesignPolicy.calendarSettings(layout,o,w,h,fs)
            val footer=if(studio)WidgetDesignPolicy.footer(settings,navigation)else 24
            val date=if(studio&&!navigation)today else anchor
            val scale=o.textScale/100f
            val month=ir.clockapp.feature.calendar.monthTitle(date,o.solar,fa)
            val day=ClockFormat.date(date,mode,DateStyle.SHORT,digits,fa)
            val other=ClockFormat.date(date,if(o.solar)CalendarMode.GREGORIAN else CalendarMode.PERSIAN,DateStyle.SHORT,digits,fa)
            val p=PersianCalendar.fromGregorian(date)
            val detail=mutableListOf<String>()
            val personal=if(o.showPersonal)PlannerPolicy.day(events,date)else emptyList()
            if(o.showSecondary&&!gridMode)detail+=other
            if(o.showLunar)detail+=(if(fa)"قمری تقریبی "else "Hijri est. ")+ClockFormat.digits(PlannerDates.lunar(date),digits)
            if(o.showOccasions)detail+=IranHolidays.occasions(p).map{it.title(fa)}
            detail+=personal.map{it.title}
            val bodySize=min(14f*scale,((w-16)/20f)/fs).coerceAtLeast(8f)
            v.setViewVisibility(R.id.calendar_month_grid,View.GONE)
            if(studio)v.setViewVisibility(R.id.calendar_date_caption,View.GONE)
            when(layout){
                CalendarWidgetLayout.DATE->{
                    val weekday=date.dayOfWeek.getDisplayName(java.time.format.TextStyle.FULL,if(fa)java.util.Locale.forLanguageTag("fa")else java.util.Locale.ENGLISH)
                    text(R.id.calendar_title,if(studio)month else weekday,minOf(12f*scale,(w-16)/9f/fs).coerceAtLeast(8f),ink)
                    val primary=if(studio)ClockFormat.digits((if(o.solar)p.day else date.dayOfMonth).toString(),digits)else day
                    val primarySize=if(studio)minOf(42f*scale,(w-16)/2.1f/fs,(h-footer-43)/1.5f/fs).coerceAtLeast(12f)else min(22f*scale,(w-16)/6.5f/fs).coerceAtLeast(11f)
                    text(R.id.calendar_day,primary,primarySize,accent)
                    if(studio)text(R.id.calendar_date_caption,weekday,10f*scale,ink)
                    val n=((if(studio)h-footer-43-primarySize*1.4f*fs else h-76)/(bodySize*1.5f*fs)).toInt().coerceIn(0,5)
                    text(R.id.calendar_body,detail.take(n).joinToString("\n"),bodySize,ink)
                }
                CalendarWidgetLayout.MONTH,CalendarWidgetLayout.WEEK->{
                    val title=if(layout==CalendarWidgetLayout.WEEK){
                        val week=CalendarWidgetPolicy.week(date);val first=ir.clockapp.feature.calendar.monthTitle(week.first(),o.solar,fa);val last=ir.clockapp.feature.calendar.monthTitle(week.last(),o.solar,fa)
                        if(first==last)first else first+" / "+last
                    }else month
                    text(R.id.calendar_title,title,min(12f*scale,(w-(if(!studio)66 else if(navigation)80 else 16))/12f/fs).coerceAtLeast(9f),accent)
                    text(R.id.calendar_day,if(o.showSecondary&&h>=190f)other else "",10f*scale,ink)
                    val grid=if(layout==CalendarWidgetLayout.WEEK)CalendarWidgetPolicy.week(date)else PlannerDates.grid(date,o.solar)
                    run{
                        val names=if(fa)listOf("ش","ی","د","س","چ","پ","ج")else listOf("Sa","Su","Mo","Tu","We","Th","Fr")
                        val headers=intArrayOf(R.id.calendar_head_0,R.id.calendar_head_1,R.id.calendar_head_2,R.id.calendar_head_3,R.id.calendar_head_4,R.id.calendar_head_5,R.id.calendar_head_6)
                        val cells=intArrayOf(R.id.calendar_cell_0,R.id.calendar_cell_1,R.id.calendar_cell_2,R.id.calendar_cell_3,R.id.calendar_cell_4,R.id.calendar_cell_5,R.id.calendar_cell_6,R.id.calendar_cell_7,R.id.calendar_cell_8,R.id.calendar_cell_9,R.id.calendar_cell_10,R.id.calendar_cell_11,R.id.calendar_cell_12,R.id.calendar_cell_13,R.id.calendar_cell_14,R.id.calendar_cell_15,R.id.calendar_cell_16,R.id.calendar_cell_17,R.id.calendar_cell_18,R.id.calendar_cell_19,R.id.calendar_cell_20,R.id.calendar_cell_21,R.id.calendar_cell_22,R.id.calendar_cell_23,R.id.calendar_cell_24,R.id.calendar_cell_25,R.id.calendar_cell_26,R.id.calendar_cell_27,R.id.calendar_cell_28,R.id.calendar_cell_29,R.id.calendar_cell_30,R.id.calendar_cell_31,R.id.calendar_cell_32,R.id.calendar_cell_33,R.id.calendar_cell_34,R.id.calendar_cell_35,R.id.calendar_cell_36,R.id.calendar_cell_37,R.id.calendar_cell_38,R.id.calendar_cell_39,R.id.calendar_cell_40,R.id.calendar_cell_41)
                        val rows=intArrayOf(R.id.calendar_row_1,R.id.calendar_row_2,R.id.calendar_row_3,R.id.calendar_row_4,R.id.calendar_row_5,R.id.calendar_row_6)
                        val reserved=if(studio)footer+(if(navigation)32 else 18)+(if(o.showSecondary&&h>=190f)18 else 0)+18 else if(o.showSecondary&&h>=190f)82 else 60
                        val font=minOf(15f*scale,(w-(if(studio)26 else 12))/7f/(if(studio)3.0f else 2.5f)/fs,(h-reserved-(if(h>=240f)2 else if(h>=210f)1 else 0)*bodySize*1.5f*fs)/(grid.size/7+1)/1.5f/fs).coerceAtLeast(8f)
                        val extra=detail.take(if(h>=240f)2 else if(h>=210f)1 else 0)
                        text(R.id.calendar_body,extra.joinToString("\n"),bodySize,ink)
                        v.setViewVisibility(R.id.calendar_month_grid,View.VISIBLE)
                        headers.forEachIndexed{i,view->text(view,names[if(fa)6-i else i],font,accent)}
                        rows.forEachIndexed{i,view->v.setViewVisibility(view,if(i<grid.size/7)View.VISIBLE else View.GONE)}
                        cells.forEachIndexed{i,view->
                            val slot=(i/7)*7+(if(fa)6-i%7 else i%7)
                            val d=grid.getOrNull(slot)
                            v.setInt(view,"setBackgroundColor",android.graphics.Color.TRANSPARENT)
                            if(d==null||d<PlannerDates.min||d>PlannerDates.max){
                                // Empty cells must retain layout weight.
                                v.setTextViewText(view," ");v.setContentDescription(view,"");v.setViewVisibility(view,View.VISIBLE)
                                if(!preview)v.setOnClickPendingIntent(view,null)
                            }else{
                                val pd=PersianCalendar.fromGregorian(d)
                                val n=if(o.solar)pd.day else d.dayOfMonth
                                val holiday=d.dayOfWeek==DayOfWeek.FRIDAY||IranHolidays.official(pd)!=null
                                val marked=o.showPersonal&&events.any{it.occurs(d)}
                                val adjacent=layout==CalendarWidgetLayout.MONTH&&(if(o.solar)pd.month!=p.month||pd.year!=p.year else d.month!=date.month||d.year!=date.year)
                                val selected=studio&&d==date&&d!=today
                                val marker=if(studio)(if(holiday)"*" else "")+(if(marked)"•" else "")+(if(selected)"◦" else "")else if(marked)"•" else ""
                                val color=if(d==today)ClockColors.safe(o.background,accent) else if(holiday)ClockColors.safe(0xffe45b61.toInt(),o.background)else if(studio&&adjacent)WidgetDesignPolicy.muted(ink,o.background)else ink
                                if(d==today)v.setInt(view,"setBackgroundColor",accent)
                                v.setContentDescription(view,ClockFormat.date(d,mode,DateStyle.SHORT,digits,fa)+(if(d==today)if(fa)"، امروز"else", today"else "")+(if(marked)if(fa)"، دارای رویداد"else", has event"else "")+(if(studio&&holiday)if(fa)"، تعطیل" else ", holiday" else "")+(if(selected)if(fa)"، انتخاب‌شده" else ", selected" else ""))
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
                CalendarWidgetLayout.AUTO->error("AUTO must resolve before rendering")
                CalendarWidgetLayout.AGENDA->{
                    text(R.id.calendar_title,if(fa)"برنامه‌های پیش رو"else "Upcoming",14f*scale,accent)
                    text(R.id.calendar_day,day+(if(o.showSecondary&&w>=240f)" · "+other else ""),12f*scale,ink)
                    val lines=if(!o.showPersonal)listOf(if(fa)"نمایش رویداد شخصی خاموش است"else "Personal event display is off")else
                        PlannerPolicy.agenda(events,date,7).map{item->ClockFormat.date(item.date,mode,DateStyle.SHORT,digits,fa)+" · "+(item.event.startMinute?.let{ir.clockapp.feature.calendar.eventTime(it)}?:"")+" "+item.event.title}
                    val n=((h-68)/(bodySize*1.5f*fs)).toInt().coerceIn(1,8)
                    text(R.id.calendar_body,lines.take(n).ifEmpty{listOf(if(fa)"بدون رویداد"else "No events")}.joinToString("\n"),bodySize,ink)
                }
            }
            val prev=if(fa)R.id.calendar_next else R.id.calendar_prev
            val next=if(fa)R.id.calendar_prev else R.id.calendar_next
            text(prev,if(navigation)if(fa)"›"else"‹"else "",16f,accent)
            text(next,if(navigation)if(fa)"‹"else"›"else "",16f,accent)
            text(R.id.calendar_today,if(navigation)if(fa)"امروز"else"Today"else "",11f,accent)
            text(R.id.calendar_settings,if(!settings)"" else if(studio)"⚙" else if(fa)"تنظیمات ⚙"else"Settings ⚙",if(studio)18f else 10f,ink)
            v.setContentDescription(R.id.calendar_settings,if(fa)"تنظیمات این ویجت" else "Settings for this widget")
            if(navigation){
                v.setContentDescription(prev,if(fa)"قبلی"else"Previous")
                v.setContentDescription(next,if(fa)"بعدی"else"Next")
                if(!preview){
                    fun nav(action:String,target:LocalDate?):PendingIntent{
                        val i=Intent(c,CalendarWidgetProvider::class.java).setAction(NAVIGATE)
                            .setData(android.net.Uri.parse("sepideh://calendar-nav/$id/${layout.name}/$action"))
                            .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,id).putExtra("date",target?.toString())
                        return PendingIntent.getBroadcast(c,id,i,PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
                    }
                    v.setOnClickPendingIntent(prev,nav("prev",CalendarWidgetPolicy.move(date,-1,layout,o.solar)))
                    v.setOnClickPendingIntent(next,nav("next",CalendarWidgetPolicy.move(date,1,layout,o.solar)))
                    v.setOnClickPendingIntent(R.id.calendar_today,nav("today",null))
                }
            }
            if(!preview){
                val open=PendingIntent.getActivity(c,id,Intent(c,MainActivity::class.java).setData(android.net.Uri.parse("sepideh://calendar/$id/open")).putExtra("open_calendar",true).putExtra("calendar_date",date.toString()).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP),PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
                val config=PendingIntent.getActivity(c,id,Intent(c,CalendarWidgetConfigActivity::class.java).putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,id),PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
                v.setOnClickPendingIntent(R.id.calendar_root,open);v.setOnClickPendingIntent(R.id.calendar_settings,if(settings)config else null)
            }
            return v
        }
    }
}
