package ir.clockapp.engine.planner

import ir.clockapp.engine.calendar.*
import java.time.LocalDate
import java.time.temporal.ChronoUnit

enum class TaskView { ALL, TODAY, WEEK, UPCOMING, OVERDUE, INBOX, UNSCHEDULED, DONE, ARCHIVED }
data class TaskViewRow(val task:PlannerTask,val recurring:Boolean,val occurrence:LocalDate?=null,
    val actualDate:LocalDate?=null,val due:LocalDate?=task.dueDate)
data class TaskViewPage(val rows:List<TaskViewRow>,val nextCursor:String?)

/** One definition per row. Date views select the first relevant uncompleted occurrence.
 * This avoids materializing a series or pretending that an old series anchor is its next due date. */
object TaskViewPolicy {
    fun row(d:TaskDetails,overrides:List<TaskOccurrenceOverride>,view:TaskView,date:LocalDate):TaskViewRow?{
        val t=d.task
        val recurring=d.recurrence.repeat!=EventRepeat.NONE
        val plain=TaskViewRow(t,recurring)
        if(view==TaskView.ARCHIVED)return plain.takeIf{t.archivedAt!=null}
        if(t.archivedAt!=null)return null
        if(view==TaskView.DONE)return plain.takeIf{t.status in setOf(TaskStatus.COMPLETED,TaskStatus.CANCELLED)}
        if(!TaskReminderPolicy.active(d))return null
        if(view==TaskView.INBOX)return plain.takeIf{t.listId==null}
        if(view==TaskView.UNSCHEDULED)return plain.takeIf{t.startDate==null&&t.dueDate==null}
        val anchor=TaskReminderPolicy.anchor(d)?:return plain.takeIf{view==TaskView.ALL}
        if(view==TaskView.ALL)return plain
        val delta=ChronoUnit.DAYS.between(anchor,t.dueDate?:anchor)
        val from=when(view){
            TaskView.OVERDUE->minOf(anchor,overrides.mapNotNull{it.movedTo}.minOrNull()?:anchor)
            else->date.minusDays(delta)
        }
        val through=when(view){
            TaskView.TODAY->date
            TaskView.WEEK->date.plusDays(6)
            TaskView.UPCOMING->date.plusDays(30)
            TaskView.OVERDUE->date.minusDays(1+delta)
            else->date
        }.coerceAtMost(PlannerDates.max)
        if(view==TaskView.OVERDUE&&t.dueDate==null)return null
        if(from>through)return null
        val excluded=overrides.map{it.date}.toSet()
        val normal=RecurrencePolicy.next(anchor,d.recurrence,from,excluded)?.takeIf{it<=through}
            ?.let{it to it}
        val moved=overrides.asSequence().filter{it.status==TaskOccurrenceStatus.MOVED&&it.movedTo!=null&&
            it.movedTo in from..through&&RecurrencePolicy.occurs(anchor,d.recurrence,it.date)}
            .map{it.date to requireNotNull(it.movedTo)}.minWithOrNull(compareBy<Pair<LocalDate,LocalDate>>{it.second}.thenBy{it.first})
        val chosen=listOfNotNull(normal,moved).minWithOrNull(compareBy<Pair<LocalDate,LocalDate>>{it.second}.thenBy{it.first})?:return null
        return TaskViewRow(t,recurring,chosen.first,chosen.second,t.dueDate?.let{chosen.second.plusDays(delta)})
    }
}
