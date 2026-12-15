package ir.clockapp.engine.calendar

import java.time.*
import java.time.temporal.ChronoUnit
import kotlin.math.min

/** Civil recurrence. Week cycles start Monday; month/year cycles use the chosen calendar.
 * No generated future rows. Dates outside the supported calendar range are not returned. */
data class RecurrenceRule(val repeat:EventRepeat=EventRepeat.NONE,val interval:Int=1,
    val weekdaysMask:Int=0,val nthWeekday:Int?=null,val basis:RepeatCalendar=RepeatCalendar.SOLAR,
    val shortMonth:ShortMonthRule=ShortMonthRule.LAST_DAY,val until:LocalDate?=null){
    init{
        require(interval in 1..365&&weekdaysMask in 0..127)
        require(nthWeekday==null||nthWeekday in 1..5||nthWeekday == -1)
        require(until==null||until in PlannerDates.min..PlannerDates.max)
    }
}
object RecurrencePolicy{
    private fun weekStart(d:LocalDate)=d.minusDays((d.dayOfWeek.value-1).toLong())
    private data class Month(val year:Int,val month:Int,val day:Int)
    private fun parts(d:LocalDate,basis:RepeatCalendar)=if(basis==RepeatCalendar.SOLAR)
        PersianCalendar.fromGregorian(d).let{Month(it.year,it.month,it.day)}else Month(d.year,d.monthValue,d.dayOfMonth)
    private fun monthIndex(m:Month)=m.year.toLong()*12+m.month-1
    private fun first(index:Long,basis:RepeatCalendar):LocalDate{
        val y=Math.floorDiv(index,12L).toInt();val m=Math.floorMod(index,12L).toInt()+1
        return if(basis==RepeatCalendar.SOLAR)PersianCalendar.toGregorian(PersianDate(y,m,1))else LocalDate.of(y,m,1)
    }
    private fun monthCandidate(index:Long,a:Month,anchor:LocalDate,r:RecurrenceRule):LocalDate?{
        val f=first(index,r.basis)
        val len=ChronoUnit.DAYS.between(f,first(index+1,r.basis)).toInt()
        val n=r.nthWeekday
        if(n!=null){
            val offset=(anchor.dayOfWeek.value-f.dayOfWeek.value+7)%7
            val d=if(n==-1){val last=f.plusDays((len-1).toLong());len-(last.dayOfWeek.value-anchor.dayOfWeek.value+7)%7}
                else 1+offset+7*(n-1)
            return if(d in 1..len)f.plusDays((d-1).toLong())else null
        }
        if(a.day>len&&r.shortMonth==ShortMonthRule.SKIP)return null
        return f.plusDays((min(a.day,len)-1).toLong())
    }
    fun next(anchor:LocalDate,r:RecurrenceRule,from:LocalDate,excluded:Set<LocalDate> = emptySet()):LocalDate?{
        val limit=minOf(r.until?:PlannerDates.max,PlannerDates.max)
        var d=maxOf(anchor,from,PlannerDates.min)
        if(d>limit)return null
        if(r.repeat==EventRepeat.NONE)return anchor.takeIf{it>=d&&it<=limit&&it !in excluded}
        if(r.repeat==EventRepeat.DAILY){
            val elapsed=ChronoUnit.DAYS.between(anchor,d)
            val delta=(r.interval-elapsed%r.interval)%r.interval
            d=d.plusDays(delta)
            while(d<=limit){if(d !in excluded)return d;d=d.plusDays(r.interval.toLong())}
            return null
        }
        if(r.repeat==EventRepeat.WEEKLY){
            val base=weekStart(anchor)
            val mask=if(r.weekdaysMask==0)1 shl (anchor.dayOfWeek.value-1)else r.weekdaysMask
            var w=ChronoUnit.WEEKS.between(base,weekStart(d))
            w+=(r.interval-w%r.interval)%r.interval
            while(true){
                val start=base.plusWeeks(w);if(start>limit)return null
                for(i in 0..6){
                    val candidate=start.plusDays(i.toLong())
                    if(mask and (1 shl i)!=0&&candidate>=d&&candidate<=limit&&candidate !in excluded)return candidate
                }
                w+=r.interval
            }
        }
        val a=parts(anchor,r.basis)
        val base=monthIndex(a)
        val stride=r.interval.toLong()*if(r.repeat==EventRepeat.YEARLY)12 else 1
        var index=monthIndex(parts(d,r.basis))
        val delta=index-base
        index+=(stride-delta%stride)%stride
        while(index<=monthIndex(parts(limit,r.basis))){
            val candidate=monthCandidate(index,a,anchor,r)
            if(candidate!=null&&candidate>=d&&candidate<=limit&&candidate !in excluded)return candidate
            index+=stride
        }
        return null
    }
    fun occurs(anchor:LocalDate,r:RecurrenceRule,date:LocalDate,excluded:Set<LocalDate> = emptySet()):Boolean{
        if(date<anchor||date !in PlannerDates.min..PlannerDates.max||r.until!=null&&date>r.until||date in excluded)return false
        return when(r.repeat){
            EventRepeat.NONE->date==anchor
            EventRepeat.DAILY->ChronoUnit.DAYS.between(anchor,date)%r.interval==0L
            EventRepeat.WEEKLY->{
                val mask=if(r.weekdaysMask==0)1 shl (anchor.dayOfWeek.value-1)else r.weekdaysMask
                ChronoUnit.WEEKS.between(weekStart(anchor),weekStart(date))%r.interval==0L&&mask and (1 shl (date.dayOfWeek.value-1))!=0
            }
            EventRepeat.MONTHLY,EventRepeat.YEARLY->{
                val a=parts(anchor,r.basis);val index=monthIndex(parts(date,r.basis))
                val stride=r.interval.toLong()*if(r.repeat==EventRepeat.YEARLY)12 else 1
                (index-monthIndex(a))%stride==0L&&monthCandidate(index,a,anchor,r)==date
            }
        }
    }
}
