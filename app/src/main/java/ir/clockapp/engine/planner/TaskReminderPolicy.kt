package ir.clockapp.engine.planner

import ir.clockapp.engine.calendar.*
import java.time.*

enum class TaskOccurrenceStatus{SKIPPED,COMPLETED}
data class TaskOccurrence(val taskId:String,val date:LocalDate)
data class PlannedTaskNotice(val taskId:String,val reminderId:String,val occurrence:LocalDate,
    val at:Long,val mode:ReminderMode,val title:String){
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
    fun notice(d:TaskDetails,r:TaskReminder,date:LocalDate,zoneForYear:(Int)->ZoneId):PlannedTaskNotice?{
        if(!active(d)||!r.enabled||r.mode==ReminderMode.FULL_ALARM||!occurrence(d,date))return null
        val t=d.task;val a=anchor(d)?:return null
        val target=if(r.anchor==ReminderAnchor.START)t.startDate else t.dueDate
        val minute=if(r.anchor==ReminderAnchor.START)t.startMinute else t.dueMinute
        val day=target?.let{date.plusDays(java.time.temporal.ChronoUnit.DAYS.between(a,it))}?:return null
        if(day>PlannerDates.max)return null
        val at=day.atStartOfDay().plusMinutes((minute?:d.allDayMinute).toLong()).atZone(zoneForYear(day.year))
            .toInstant().minusSeconds(r.leadMinutes*60L).toEpochMilli()
        return PlannedTaskNotice(t.id,r.id,date,at,r.mode,t.title)
    }
    fun next(d:TaskDetails,r:TaskReminder,after:Long,zoneForYear:(Int)->ZoneId,
        excluded:Set<LocalDate> = emptySet(),already:(String)->Boolean={false}):PlannedTaskNotice?{
        if(!active(d)||!r.enabled||r.mode==ReminderMode.FULL_ALARM)return null
        val a=anchor(d)?:return null
        val target=(if(r.anchor==ReminderAnchor.START)d.task.startDate else d.task.dueDate)?:return null
        val delta=java.time.temporal.ChronoUnit.DAYS.between(a,target)
        val instant=Instant.ofEpochMilli(after).plusSeconds(r.leadMinutes*60L)
        val year=instant.atZone(ZoneOffset.UTC).year
        var from=instant.atZone(zoneForYear(year)).toLocalDate().minusDays(delta).minusDays(1)
        while(from<=PlannerDates.max){
            val date=RecurrencePolicy.next(a,d.recurrence,from,excluded)?:return null
            val n=notice(d,r,date,zoneForYear)
            if(n!=null&&n.at>after&&!already(n.key))return n
            from=date.plusDays(1)
        }
        return null
    }
}
