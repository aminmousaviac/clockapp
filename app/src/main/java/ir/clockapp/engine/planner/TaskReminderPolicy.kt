package ir.clockapp.engine.planner

import ir.clockapp.engine.calendar.*
import java.time.*
import java.time.temporal.ChronoUnit

enum class TaskOccurrenceStatus{SKIPPED,COMPLETED,MOVED}
data class TaskOccurrenceOverride(val date:LocalDate,val status:TaskOccurrenceStatus,
    val movedTo:LocalDate?=null,val changedAt:Long){
    init{
        PlannerLimits.date(date);PlannerLimits.date(movedTo);require(changedAt>=0)
        require((status==TaskOccurrenceStatus.MOVED)==(movedTo!=null))
        require(movedTo==null||movedTo!=date)
    }
}
data class TaskOccurrence(val taskId:String,val date:LocalDate,val actualDate:LocalDate=date)
data class PlannedTaskNotice(val taskId:String,val reminderId:String,val occurrence:LocalDate,
    val actualDate:LocalDate,val at:Long,val mode:ReminderMode,val title:String){
    // Collision-free length-prefixed identity; original civil occurrence is stable through timezone changes.
    val key get()="${taskId.length}:$taskId${reminderId.length}:$reminderId/$occurrence"
}
object TaskReminderPolicy{
    fun anchor(d:TaskDetails)=d.task.startDate?:d.task.dueDate
    fun active(d:TaskDetails)=d.task.archivedAt==null&&d.task.status in setOf(TaskStatus.OPEN,TaskStatus.IN_PROGRESS)
    fun occurrence(d:TaskDetails,date:LocalDate,excluded:Set<LocalDate> = emptySet()):Boolean{
        val a=anchor(d)?:return false
        return active(d)&&RecurrencePolicy.occurs(a,d.recurrence,date,excluded)
    }
    fun occurrences(d:TaskDetails,from:LocalDate,through:LocalDate,overrides:List<TaskOccurrenceOverride> = emptyList()):List<TaskOccurrence>{
        require(!through.isBefore(from)&&ChronoUnit.DAYS.between(from,through)<=366)
        val a=anchor(d)?:return emptyList()
        if(!active(d))return emptyList()
        val excluded=overrides.map{it.date}.toSet()
        val result=mutableListOf<TaskOccurrence>()
        var cursor=from
        while(cursor<=through){
            val date=RecurrencePolicy.next(a,d.recurrence,cursor,excluded)?:break
            if(date>through)break
            result+=TaskOccurrence(d.task.id,date)
            cursor=date.plusDays(1)
        }
        overrides.filter{it.status==TaskOccurrenceStatus.MOVED&&it.movedTo!=null&&it.movedTo in from..through&&
            RecurrencePolicy.occurs(a,d.recurrence,it.date)}.forEach{
            result+=TaskOccurrence(d.task.id,it.date,requireNotNull(it.movedTo))
        }
        return result.sortedWith(compareBy<TaskOccurrence>{it.actualDate}.thenBy{it.date})
    }
    fun notice(d:TaskDetails,r:TaskReminder,date:LocalDate,zoneForYear:(Int)->ZoneId,
        override:TaskOccurrenceOverride?=null):PlannedTaskNotice?{
        if(!active(d)||!r.enabled||r.mode==ReminderMode.FULL_ALARM||!occurrence(d,date))return null
        if(override!=null&&(override.date!=date||override.status!=TaskOccurrenceStatus.MOVED))return null
        val actual=override?.movedTo?:date
        val t=d.task;val a=anchor(d)?:return null
        val target=if(r.anchor==ReminderAnchor.START)t.startDate else t.dueDate
        val minute=if(r.anchor==ReminderAnchor.START)t.startMinute else t.dueMinute
        val day=target?.let{actual.plusDays(ChronoUnit.DAYS.between(a,it))}?:return null
        if(day !in PlannerDates.min..PlannerDates.max)return null
        val at=day.atStartOfDay().plusMinutes((minute?:d.allDayMinute).toLong()).atZone(zoneForYear(day.year))
            .toInstant().minusSeconds(r.leadMinutes*60L).toEpochMilli()
        return PlannedTaskNotice(t.id,r.id,date,actual,at,r.mode,t.title)
    }
    fun next(d:TaskDetails,r:TaskReminder,after:Long,zoneForYear:(Int)->ZoneId,
        overrides:List<TaskOccurrenceOverride> = emptyList(),already:(String)->Boolean={false}):PlannedTaskNotice?{
        if(!active(d)||!r.enabled||r.mode==ReminderMode.FULL_ALARM)return null
        val a=anchor(d)?:return null
        val target=(if(r.anchor==ReminderAnchor.START)d.task.startDate else d.task.dueDate)?:return null
        val delta=ChronoUnit.DAYS.between(a,target)
        val instant=Instant.ofEpochMilli(after).plusSeconds(r.leadMinutes*60L)
        val year=instant.atZone(ZoneOffset.UTC).year
        var from=instant.atZone(zoneForYear(year)).toLocalDate().minusDays(delta).minusDays(1)
        val excluded=overrides.map{it.date}.toSet()
        val moved=overrides.asSequence().filter{it.status==TaskOccurrenceStatus.MOVED}
            .mapNotNull{notice(d,r,it.date,zoneForYear,it)}.filter{it.at>after&&!already(it.key)}
            .minByOrNull{it.at}
        while(from<=PlannerDates.max){
            val date=RecurrencePolicy.next(a,d.recurrence,from,excluded)?:break
            val n=notice(d,r,date,zoneForYear)
            if(n!=null&&n.at>after&&!already(n.key))return if(moved!=null&&moved.at<=n.at)moved else n
            from=date.plusDays(1)
        }
        return moved
    }
}
