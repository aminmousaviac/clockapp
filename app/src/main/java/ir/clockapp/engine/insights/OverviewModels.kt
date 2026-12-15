package ir.clockapp.engine.insights

import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit

data class ReportWindow(val first:LocalDate,val last:LocalDate){
    init{require(last>=first&&ChronoUnit.DAYS.between(first,last)<90)}
    val days get()=ChronoUnit.DAYS.between(first,last)+1
    fun start(zone:ZoneId)=first.atStartOfDay(zone).toInstant().toEpochMilli()
    fun end(zone:ZoneId)=last.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
    fun previous()=ReportWindow(first.minusDays(days),first.minusDays(1))
    fun buckets():List<ReportWindow>{
        val width=if(days<=7)1L else 7L
        return generateSequence(first){it.plusDays(width)}.takeWhile{it<=last}
            .map{ReportWindow(it,minOf(last,it.plusDays(width-1)))}.toList()
    }
    companion object{
        fun ending(last:LocalDate,days:Int):ReportWindow{
            require(days in 1..90)
            return ReportWindow(last.minusDays(days.toLong()-1),last)
        }
    }
}
/** Count retained current completion records, not an immutable event history. */
data class TaskReport(val completed:Long,val recurring:Long)
data class FocusTotals(val sessions:Long,val completed:Long,val focusMs:Long,val restMs:Long)
data class HabitTotals(val practiceDays:Long,val habitDays:Long)
data class OverviewSlice(val window:ReportWindow,val wake:InsightReport?,val tasks:TaskReport?,
    val focus:FocusTotals?,val habits:HabitTotals?)
data class OverviewTrend(val window:ReportWindow,val tasks:Long,val focusMs:Long,val habitDays:Long)
data class OverviewReport(val current:OverviewSlice,val previous:OverviewSlice,val trend:List<OverviewTrend>?,val truncatedWake:Boolean)
object OverviewMath{
    /** No comparison when either period has no observations. Zero alone is not evidence of coverage. */
    fun change(current:Long?,previous:Long?):Long?=if(current==null||previous==null||previous<=0||current<=0)null else current-previous
    fun rate(numerator:Int,denominator:Int):Double?=if(denominator<=0)null else 100.0*numerator/denominator
    fun rateChange(a:InsightReport?,b:InsightReport?):Double?{
        if(a==null||b==null||a.knownTargets<5||b.knownTargets<5)return null
        return requireNotNull(rate(a.withinFive,a.knownTargets))-requireNotNull(rate(b.withinFive,b.knownTargets))
    }
    fun csv(report:OverviewReport):String=buildString{
        append("\uFEFFperiod,from_date,through_date,wake_known_targets,wake_within_five,wake_median_delay_min,task_completions,recurring_completions,focus_ms,focus_sessions,focus_completed,focus_rest_ms,habit_practice_days,habit_day_pairs\r\n")
        for((name,s) in listOf("current" to report.current,"previous" to report.previous)){
            append(listOf(name,s.window.first,s.window.last,s.wake?.knownTargets,s.wake?.withinFive,s.wake?.medianDelay,
                s.tasks?.completed,s.tasks?.recurring,s.focus?.focusMs,s.focus?.sessions,s.focus?.completed,s.focus?.restMs,
                s.habits?.practiceDays,s.habits?.habitDays).joinToString(","){it?.toString().orEmpty()});append("\r\n")
        }
        append("\r\n")
        append("from_date,through_date,task_completions,focus_ms,habit_day_pairs\r\n")
        report.trend.orEmpty().forEach{b->append("${b.window.first},${b.window.last},${b.tasks},${b.focusMs},${b.habitDays}\r\n")}
    }
}

enum class ReportSource { TASKS, FOCUS, HABITS }
data class TaskReportRow(val id:String,val title:String,val at:Long,val recurring:Boolean)
data class FocusReportRow(val id:String,val title:String,val at:Long,val focusMs:Long,val restMs:Long,val status:String,val project:String?)
data class HabitReportRow(val id:String,val title:String,val day:Long,val amount:Long,val unit:String)
data class ReportDetail(val title:String,val date:LocalDate,val source:ReportSource,val value:Long,val unit:String,
    val project:String?=null,val status:String?=null,val restMs:Long=0)
data class DetailPage(val rows:List<ReportDetail>,val hasMore:Boolean)
