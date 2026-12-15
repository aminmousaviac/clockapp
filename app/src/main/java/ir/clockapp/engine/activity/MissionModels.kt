package ir.clockapp.engine.activity

import ir.clockapp.engine.calendar.PersianCalendar
import ir.clockapp.engine.calendar.PersianDate
import java.time.*

enum class MissionCycle { DAY, WEEK, MONTH }
enum class MissionMetric(val activity:ActivityKind,val isDays:Boolean){
    WAKE_DAYS(ActivityKind.WAKE,true), CHALLENGE_DAYS(ActivityKind.CHALLENGE,true),
    TASKS(ActivityKind.TASK,false), FOCUS_MINUTES(ActivityKind.FOCUS,false), HABIT_PERCENT(ActivityKind.HABIT,true)
}
data class MissionDefinition(val metric:MissionMetric,val cycle:MissionCycle,val target:Int,
    val weekdays:Int=127,val solarMonth:Boolean=true,val enabled:Boolean=false,val sourceId:String?=null){
    init{
        require(weekdays in 1..127)
        require(target in 1..MissionCatalog.max(metric,cycle))
        require(sourceId==null||metric in setOf(MissionMetric.HABIT_PERCENT,MissionMetric.WAKE_DAYS)&&sourceId.isNotBlank()&&sourceId.length<=200)
    }
}
object MissionCatalog{
    const val VERSION=1
    fun max(metric:MissionMetric,cycle:MissionCycle):Int=when(metric){
        MissionMetric.WAKE_DAYS,MissionMetric.CHALLENGE_DAYS->when(cycle){MissionCycle.DAY->1;MissionCycle.WEEK->7;MissionCycle.MONTH->31}
        MissionMetric.TASKS->when(cycle){MissionCycle.DAY->20;MissionCycle.WEEK->100;MissionCycle.MONTH->400}
        MissionMetric.FOCUS_MINUTES->when(cycle){MissionCycle.DAY->240;MissionCycle.WEEK->1680;MissionCycle.MONTH->7440}
        MissionMetric.HABIT_PERCENT->100
    }
    fun defaults(metric:MissionMetric)=when(metric){
        MissionMetric.WAKE_DAYS->MissionDefinition(metric,MissionCycle.WEEK,5)
        MissionMetric.CHALLENGE_DAYS->MissionDefinition(metric,MissionCycle.WEEK,3)
        MissionMetric.TASKS->MissionDefinition(metric,MissionCycle.DAY,3)
        MissionMetric.FOCUS_MINUTES->MissionDefinition(metric,MissionCycle.DAY,25)
        MissionMetric.HABIT_PERCENT->MissionDefinition(metric,MissionCycle.MONTH,80)
    }
}
enum class MissionDecision { ACTIVE, DECLINED }
data class MissionPeriod(val id:String,val definition:MissionDefinition,val catalogVersion:Int,
    val zoneId:String,val first:LocalDate,val last:LocalDate,val startAt:Long,val endAt:Long,
    val acceptedAt:Long,val decision:MissionDecision=MissionDecision.ACTIVE,val declinedAt:Long?=null){
    init{
        require(id.isNotBlank()&&catalogVersion>0&&last>=first&&last.toEpochDay()-first.toEpochDay()<=30)
        require(startAt<endAt&&acceptedAt in startAt until endAt)
        require((decision==MissionDecision.DECLINED)==(declinedAt!=null))
        require(declinedAt==null||declinedAt in acceptedAt until endAt)
        ZoneId.of(zoneId)
    }
    val zone get()=ZoneId.of(zoneId)
    fun date(at:Long)=Instant.ofEpochMilli(at).atZone(zone).toLocalDate()
}
enum class MissionState { IN_PROGRESS, REACHED, REST, DECLINED, ENDED, NOT_STARTED }
data class MissionProgress(val period:MissionPeriod,val value:Long,val target:Long,
    val eligibleDays:Int,val restDays:Set<LocalDate>,val state:MissionState){
    val ratio get()=if(target<=0)0f else (value.toDouble()/target).coerceIn(0.0,1.0).toFloat()
}
object MissionPolicy{
    fun bounds(date:LocalDate,cycle:MissionCycle,solar:Boolean):Pair<LocalDate,LocalDate> = when(cycle){
        MissionCycle.DAY->date to date
        MissionCycle.WEEK->date.minusDays(((date.dayOfWeek.value+1)%7).toLong()).let{it to it.plusDays(6)}
        MissionCycle.MONTH->if(solar){
            val p=PersianCalendar.fromGregorian(date)
            val first=PersianCalendar.toGregorian(PersianDate(p.year,p.month,1))
            first to first.plusDays((PersianCalendar.monthLength(p.year,p.month)-1).toLong())
        }else date.withDayOfMonth(1) to date.withDayOfMonth(date.lengthOfMonth())
    }
    /** A period never overlaps the last stored period. Do not generate missed periods or rewind. */
    fun open(d:MissionDefinition,now:Long,zone:ZoneId,previous:MissionPeriod?):MissionPeriod?{
        if(!d.enabled||previous!=null&&now<previous.endAt)return null
        val date=Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
        if(date.year !in 1900..2200)return null
        val (first,last)=bounds(date,d.cycle,d.solarMonth)
        val start=maxOf(first.atStartOfDay(zone).toInstant().toEpochMilli(),previous?.endAt?:Long.MIN_VALUE)
        val end=last.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
        if(now !in start until end)return null
        return MissionPeriod("${d.metric.name}:$start",d,MissionCatalog.VERSION,zone.id,first,last,start,end,now)
    }
    fun days(p:MissionPeriod,rest:Set<LocalDate>):List<LocalDate>{
        val first=maxOf(p.first,p.date(p.acceptedAt))
        return generateSequence(first){it.plusDays(1)}.takeWhile{it<=p.last}.filter{
            p.definition.weekdays and (1 shl(it.dayOfWeek.value-1))!=0&&it !in rest
        }.toList()
    }
    /** Values are already sourced from active ledger entries, clipped to day/acceptance/end.
     * Focus uses total measured milliseconds, so splitting sessions does not lose minutes. */
    fun progress(p:MissionPeriod,now:Long,rest:Set<LocalDate>,values:Map<LocalDate,Long>):MissionProgress{
        val days=days(p,rest)
        val eligible=days.size
        val sum=days.filter{it<=p.date(minOf(now,p.declinedAt?:now))}.sumOf{date->val n=values[date]?.coerceAtLeast(0)?:0L;if(p.definition.metric.isDays)minOf(n,1L)else n}
        val value=if(p.definition.metric==MissionMetric.FOCUS_MINUTES)sum/60_000L else sum
        val target=when(p.definition.metric){
            MissionMetric.HABIT_PERCENT->(eligible*p.definition.target+99)/100
            MissionMetric.WAKE_DAYS,MissionMetric.CHALLENGE_DAYS->minOf(p.definition.target,eligible)
            else->if(eligible==0)0 else p.definition.target
        }.toLong()
        val state=when{
            p.decision==MissionDecision.DECLINED->MissionState.DECLINED
            now<p.acceptedAt->MissionState.NOT_STARTED
            target==0L->MissionState.REST
            value>=target->MissionState.REACHED
            now>=p.endAt->MissionState.ENDED
            p.date(now) !in days->MissionState.REST
            else->MissionState.IN_PROGRESS
        }
        return MissionProgress(p,value,target,eligible,rest,state)
    }
}
