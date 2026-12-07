package ir.clockapp.engine.insights

import ir.clockapp.engine.alarm.*
import ir.clockapp.engine.smartwake.WakeEvent
import java.time.*
import kotlin.math.abs

data class DayInsight(val date:LocalDate,val fired:Int,val confirmed:Int,val missed:Int,val snoozed:Int,val averageDelay:Double?)
data class WeekdayInsight(val weekday:DayOfWeek,val samples:Int,val withinFive:Int,val meanDelay:Double?)
data class TimelineItem(val at:Long,val profile:String?,val title:String,val kind:String,val outcome:String,val scheduledAt:Long,val session:String?,val check:Int)
object InsightTimeline{
    fun rows(a:List<AlarmEvent>,w:List<WakeEvent>,since:Long,profile:String?,names:Map<String,String>):List<TimelineItem>{
        val alarmRows=a.filter{!it.timer&&!it.test&&it.recordedAt>=since&&(profile==null||it.profileId==profile)}.map{
            TimelineItem(it.recordedAt,it.profileId,it.profileId?.let{key->names[key]}?:("Alarm #"+it.id),"ALARM",it.outcome.name,it.scheduledAt,it.session,it.checkIndex)
        }
        val wakeRows=w.filter{it.at>=since&&(profile==null||it.profileId==profile)}.map{
            TimelineItem(it.at,it.profileId,it.title,"WAKE",it.outcome,it.targetAt,it.session,it.checkIndex)
        }
        return (alarmRows+wakeRows).sortedByDescending{it.at}
    }
    fun days(rows:List<TimelineItem>,report:InsightReport,zone:ZoneId):List<DayInsight>{
        fun date(at:Long)=Instant.ofEpochMilli(at).atZone(zone).toLocalDate()
        val byDay=rows.groupBy{date(it.at)}
        val delays=report.days.groupBy{date(it.confirmed)}
        return (byDay.keys+delays.keys).sorted().map{d->
            val items=byDay[d].orEmpty();val confirmed=items.filter{it.kind=="WAKE"&&it.check==0&&it.outcome=="CONFIRMED"}.distinctBy{it.session}.size
            DayInsight(d,items.count{it.kind=="ALARM"&&it.outcome=="FIRED"},confirmed,items.count{it.kind=="ALARM"&&it.outcome=="MISSED"},items.count{it.kind=="ALARM"&&it.outcome=="SNOOZED"},delays[d]?.map{it.delayMinutes}?.average())
        }
    }
    fun weekdays(report:InsightReport,zone:ZoneId):List<WeekdayInsight>{
        val groups=report.days.groupBy{Instant.ofEpochMilli(it.target).atZone(zone).dayOfWeek}
        return listOf(DayOfWeek.SATURDAY,DayOfWeek.SUNDAY,DayOfWeek.MONDAY,DayOfWeek.TUESDAY,DayOfWeek.WEDNESDAY,DayOfWeek.THURSDAY,DayOfWeek.FRIDAY).map{day->
            val samples=groups[day].orEmpty()
            WeekdayInsight(day,samples.size,samples.count{abs(it.delayMinutes)<=5},samples.takeIf{it.isNotEmpty()}?.map{it.delayMinutes}?.average())
        }
    }
    fun streak(days:List<DayInsight>,today:LocalDate):Int{
        val confirmed=days.filter{it.confirmed>0}.map{it.date}.toSet()
        var d=if(today in confirmed)today else today.minusDays(1);var n=0
        while(d in confirmed){n++;d=d.minusDays(1)}
        return n
    }
}
