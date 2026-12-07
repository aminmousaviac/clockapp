package ir.clockapp.engine.calendar

import java.time.*
import java.time.temporal.ChronoUnit
import kotlin.math.*

enum class EventCategory{EVENT,BIRTHDAY,ANNIVERSARY,MEETING,NOTE}
enum class EventRepeat{NONE,DAILY,WEEKLY,MONTHLY,YEARLY}
enum class RepeatCalendar{SOLAR,GREGORIAN}
enum class ShortMonthRule{LAST_DAY,SKIP}
data class PlannerEvent(
    val id:String,val title:String,val date:LocalDate,val startMinute:Int?=null,val endMinute:Int?=null,
    val notes:String="",val category:EventCategory=EventCategory.EVENT,val color:Int=0xff7861c7.toInt(),
    val repeat:EventRepeat=EventRepeat.NONE,val basis:RepeatCalendar=RepeatCalendar.SOLAR,
    val shortMonth:ShortMonthRule=ShortMonthRule.LAST_DAY,val until:LocalDate?=null,
    val reminders:Set<Int> = emptySet(),val remindersEnabled:Boolean=true,
    val exceptions:Set<LocalDate> = emptySet()
){
    init{
        require(id.isNotBlank()&&id.length<=200&&title.isNotBlank()&&title.length<=150&&notes.length<=2000)
        require(date.year in 1900..2200&& (until==null||until>=date&&until.year<=2200))
        require(startMinute==null||startMinute in 0..1439)
        require(endMinute==null||startMinute!=null&&endMinute in (startMinute+1)..1440)
        require(reminders.size<=5&&reminders.all{it in 0..10080})
        require(exceptions.size<=730&&exceptions.all{it>=date&&it.year<=2200})
    }
    fun occurs(on:LocalDate):Boolean{
        if(on<date||until!=null&&on>until||on in exceptions)return false
        if(repeat==EventRepeat.NONE)return on==date
        if(repeat==EventRepeat.DAILY)return true
        if(repeat==EventRepeat.WEEKLY)return on.dayOfWeek==date.dayOfWeek
        if(basis==RepeatCalendar.SOLAR){
            val a=PersianCalendar.fromGregorian(date);val b=PersianCalendar.fromGregorian(on)
            if(repeat==EventRepeat.YEARLY&&a.month!=b.month)return false
            val len=PersianCalendar.monthLength(b.year,b.month)
            return b.day==if(shortMonth==ShortMonthRule.LAST_DAY)min(a.day,len)else a.day
        }
        if(repeat==EventRepeat.YEARLY&&date.month!=on.month)return false
        return on.dayOfMonth==if(shortMonth==ShortMonthRule.LAST_DAY)min(date.dayOfMonth,on.lengthOfMonth())else date.dayOfMonth
    }
    fun start(on:LocalDate,zone:ZoneId)=on.atStartOfDay().plusMinutes((startMinute?:540).toLong()).atZone(zone).toInstant()
}
data class PlannerOccurrence(val event:PlannerEvent,val date:LocalDate)
data class PlannerNotice(val occurrence:PlannerOccurrence,val lead:Int,val at:Instant){
    val key get()=occurrence.event.id+"/"+occurrence.date+"/"+lead+"/"+at.toEpochMilli()
}
object PlannerPolicy{
    fun day(events:List<PlannerEvent>,date:LocalDate)=events.filter{it.occurs(date)}.sortedWith(compareBy<PlannerEvent>{it.startMinute?:-1}.thenBy{it.title})
    fun agenda(events:List<PlannerEvent>,from:LocalDate,days:Int=30):List<PlannerOccurrence>{
        require(days in 1..366)
        return (0 until days).flatMap{n->val d=from.plusDays(n.toLong());day(events,d).map{PlannerOccurrence(it,d)}}
    }
    // Compute next occurrence without scanning years for a distant yearly or one-time event.
    fun nextDate(e:PlannerEvent,from:LocalDate):LocalDate?{
        var d=maxOf(e.date,from)
        val max=minOf(e.until?:LocalDate.of(2200,12,31),LocalDate.of(2200,12,31))
        if(e.repeat==EventRepeat.NONE)return e.date.takeIf{it>=d&&it<=max&&e.occurs(it)}
        // A leap-day event can skip up to eight years (Gregorian century); exceptions are bounded.
        while(d<=max){
            val candidate=when(e.repeat){
                EventRepeat.DAILY->d
                EventRepeat.WEEKLY->d.plusDays(((e.date.dayOfWeek.value-d.dayOfWeek.value+7)%7).toLong())
                EventRepeat.MONTHLY,EventRepeat.YEARLY->{
                    if(e.basis==RepeatCalendar.SOLAR){
                        val a=PersianCalendar.fromGregorian(e.date);val p=PersianCalendar.fromGregorian(d)
                        val month=if(e.repeat==EventRepeat.YEARLY)a.month else p.month
                        val year=if(e.repeat==EventRepeat.YEARLY&&month<p.month)p.year+1 else p.year
                        val length=PersianCalendar.monthLength(year,month)
                        if(a.day>length&&e.shortMonth==ShortMonthRule.SKIP)null else PersianCalendar.toGregorian(PersianDate(year,month,min(a.day,length)))
                    }else{
                        val month=if(e.repeat==EventRepeat.YEARLY)e.date.monthValue else d.monthValue
                        val year=if(e.repeat==EventRepeat.YEARLY&&month<d.monthValue)d.year+1 else d.year
                        val ym=YearMonth.of(year,month)
                        if(e.date.dayOfMonth>ym.lengthOfMonth()&&e.shortMonth==ShortMonthRule.SKIP)null else ym.atDay(min(e.date.dayOfMonth,ym.lengthOfMonth()))
                    }
                }
                else->null
            }
            if(candidate!=null&&candidate>=d&&candidate<=max&&e.occurs(candidate))return candidate
            d=when(e.repeat){
                EventRepeat.DAILY->d.plusDays(1)
                EventRepeat.WEEKLY->(candidate?:d).plusDays(1)
                else->{
                    if(e.basis==RepeatCalendar.SOLAR){
                        val p=PersianCalendar.fromGregorian(d)
                        val shifted=IranHolidays.shiftMonth(p.year,p.month,1)
                        PersianCalendar.toGregorian(shifted)
                    }else d.withDayOfMonth(1).plusMonths(1)
                }
            }
        }
        return null
    }
    fun nextNotice(e:PlannerEvent,lead:Int,after:Instant,zone:ZoneId):PlannerNotice?{
        if(!e.remindersEnabled||lead !in e.reminders)return null
        // Search in occurrence time, not delivery date, because lead can cross midnight/week.
        var from=after.plusSeconds(lead*60L).atZone(zone).toLocalDate()
        while(from.year<=2200){
            val date=nextDate(e,from)?:return null
            val at=e.start(date,zone).minusSeconds(lead*60L)
            if(at>after)return PlannerNotice(PlannerOccurrence(e,date),lead,at)
            from=date.plusDays(1)
        }
        return null
    }
    fun nextNotices(events:List<PlannerEvent>,after:Instant,zone:ZoneId)=events.flatMap{e->e.reminders.mapNotNull{nextNotice(e,it,after,zone)}}.sortedBy{it.at}
}
/** Calendar selection is civil; lunar dates shown are tabular estimates only. */
object PlannerDates{
    val min=LocalDate.of(1900,1,1);val max=LocalDate.of(2200,12,31)
    fun monthStart(date:LocalDate,solar:Boolean)=if(solar)PersianCalendar.toGregorian(PersianCalendar.fromGregorian(date).copy(day=1))else date.withDayOfMonth(1)
    fun moveMonth(date:LocalDate,delta:Int,solar:Boolean):LocalDate{
        val d=if(solar){val p=PersianCalendar.fromGregorian(date);PersianCalendar.toGregorian(IranHolidays.shiftMonth(p.year,p.month,delta))}else date.withDayOfMonth(1).plusMonths(delta.toLong())
        return d.coerceIn(min,max)
    }
    fun grid(date:LocalDate,solar:Boolean):List<LocalDate?>{
        val first=monthStart(date,solar)
        val n=if(solar)PersianCalendar.fromGregorian(first).let{PersianCalendar.monthLength(it.year,it.month)}else first.lengthOfMonth()
        val leading=(first.dayOfWeek.value+1)%7
        val cells=List<LocalDate?>(leading){null}+(0 until n).map{first.plusDays(it.toLong())}
        return cells+List((7-cells.size%7)%7){null}
    }
    fun lunar(date:LocalDate):String{
        // Civil/tabular Hijri epoch (1948439.5 Julian day). No moon sighting claim.
        val days=date.toEpochDay()+2440588L-1948440L
        val y=Math.floorDiv(30L*days+10646L,10631L).toInt()
        fun start(year:Int,month:Int)=(year-1)*354L+Math.floorDiv(3L+11L*year,30L)+kotlin.math.ceil(29.5*(month-1)).toLong()
        var m=1
        while(m<12&&start(y,m+1)<=days)m++
        val d=days-start(y,m)+1
        return "%04d/%02d/%02d".format(java.util.Locale.ROOT,y,m,d)
    }
}
