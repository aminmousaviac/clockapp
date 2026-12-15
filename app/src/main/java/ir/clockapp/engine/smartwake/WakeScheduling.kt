package ir.clockapp.engine.smartwake

import ir.clockapp.engine.prayer.*
import ir.clockapp.engine.calendar.*
import java.time.*
import org.json.JSONObject

enum class HolidayBehavior { NORMAL, SKIP, ALTERNATE }
data class HolidayRule(val behavior:HolidayBehavior=HolidayBehavior.NORMAL,val minuteOfDay:Int=480,val includeFriday:Boolean=false){
    init{require(minuteOfDay in 0..1439)}
    // Only the two retained annual published datasets are used for automatic suppression.
    // Secondary historical data and unknown future dates must not silence an alarm.
    fun applies(date:LocalDate):Boolean{
        if(includeFriday&&date.dayOfWeek==DayOfWeek.FRIDAY)return true
        val p=runCatching{PersianCalendar.fromGregorian(date)}.getOrNull()?:return false
        return p.year in 1405..1406&&IranHolidays.official(p)!=null
    }
}
data class PrayerWakeRule(val settings:PrayerSettings,val event:PrayerEvent=PrayerEvent.FAJR,val offsetMinutes:Int=-20,val allowEstimated:Boolean=false){
    init{require(offsetMinutes in -180..180)}
    fun instant(date:LocalDate):Instant?{
        val value=PrayerEngine.calculate(date,settings)[event]
        if(value.quality==PrayerQuality.ESTIMATED&&!allowEstimated)return null
        return value.at?.plusSeconds(offsetMinutes*60L)
    }
}
object WakeScheduleCodec{
    fun holiday(v:HolidayRule)=JSONObject().put("mode",v.behavior.name).put("minute",v.minuteOfDay).put("friday",v.includeFriday)
    fun holiday(j:JSONObject?)=if(j==null)HolidayRule()else HolidayRule(HolidayBehavior.valueOf(j.optString("mode","NORMAL")),j.optInt("minute",480),j.optBoolean("friday"))
    fun prayer(v:PrayerWakeRule)=JSONObject().put("settings",PrayerStore.encode(v.settings)).put("event",v.event.name).put("offset",v.offsetMinutes).put("estimated",v.allowEstimated)
    fun prayer(j:JSONObject?)=j?.let{PrayerWakeRule(PrayerStore.decode(it.getJSONObject("settings")),PrayerEvent.valueOf(it.getString("event")),it.getInt("offset"),it.optBoolean("estimated"))}
}
data class WakeScheduleRow(val profileId:String,val title:String,val date:LocalDate,val center:Long,val slots:List<PlannedWake>){
    val start get()=slots.minOf{it.at}
    val end get()=slots.maxOf{it.at}
}
data class WakeConflict(val first:WakeScheduleRow,val second:WakeScheduleRow,val closestMinutes:Long,val windowsOverlap:Boolean)
object WakeSchedule{
    fun rows(profiles:List<WakeProfile>,now:Instant,zone:ZoneId,days:Int=7,closed:(WakeProfile,LocalDate)->Boolean={_,_->false}):List<WakeScheduleRow>{
        require(days in 1..31)
        val until=now.atZone(zone).toLocalDate().plusDays(days.toLong()).atStartOfDay(zone).toInstant().toEpochMilli()
        val after=now.toEpochMilli()
        return profiles.flatMap{p->
            val first=now.atZone(p.scheduleZone(zone)).toLocalDate().minusDays(2)
            (0..days+3).mapNotNull{n->
                val date=first.plusDays(n.toLong())
                if(closed(p,date))return@mapNotNull null
                val slots=WakePlanner.occurrences(p,date,zone).filter{it.at>after&&it.at<until}
                val center=slots.firstOrNull{it.offset==0}?.at?:slots.firstOrNull()?.let{it.at-it.offset*60000L}?:return@mapNotNull null
                if(slots.isEmpty())null else WakeScheduleRow(p.id,p.title,date,center,slots)
            }
        }.sortedBy{it.start}
    }
    fun conflicts(rows:List<WakeScheduleRow>,thresholdMinutes:Int=5):List<WakeConflict>{
        require(thresholdMinutes in 0..60)
        val gap=thresholdMinutes*60000L
        val sorted=rows.sortedBy{it.start}
        return buildList{
            for(i in sorted.indices){
                val a=sorted[i]
                for(j in i+1 until sorted.size){
                    val b=sorted[j]
                    if(b.start>a.end+gap)break
                    // Only duplicate rows for the SAME target date are excluded. Distinct dates can overlap.
                    if(a.profileId==b.profileId&&a.date==b.date)continue
                    val overlap=a.start<=b.end&&b.start<=a.end
                    val closest=a.slots.minOf{x->b.slots.minOf{y->kotlin.math.abs(x.at-y.at)}}
                    if(overlap||closest<=gap)add(WakeConflict(a,b,closest/60000L,overlap))
                    if(size>=100)return@buildList
                }
            }
        }
    }
    fun shift(p:WakeProfile,minutes:Int):WakeProfile{
        require(minutes in -180..180)
        // Do not silently rotate weekdays or dates when moving a fixed alarm across midnight.
        val next=p.alarm.hour*60+p.alarm.minute+minutes
        val rule=p.prayerRule
        if(rule!=null){require(rule.offsetMinutes+minutes in -180..180);return p.copy(prayerRule=rule.copy(offsetMinutes=rule.offsetMinutes+minutes))}
        require(next in 0..1439){"Time crosses midnight"}
        return p.copy(alarm=p.alarm.copy(hour=next/60,minute=next%60))
    }
}
