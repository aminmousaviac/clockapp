package ir.clockapp.engine.planner

import ir.clockapp.engine.calendar.*
import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate

class TaskViewPolicyTest{
    val day=LocalDate.of(2026,12,16)
    val task=PlannerTask("t","Task",dueDate=day,createdAt=0)
    @Test fun inboxAndUnscheduledAreDifferent(){
        val d=TaskDetails(task)
        assertNotNull(TaskViewPolicy.row(d,emptyList(),TaskView.INBOX,day))
        assertNull(TaskViewPolicy.row(d,emptyList(),TaskView.UNSCHEDULED,day))
        assertNotNull(TaskViewPolicy.row(d.copy(task=task.copy(dueDate=null)),emptyList(),TaskView.UNSCHEDULED,day))
    }
    @Test fun dateViewsUseActualOccurrenceNotSeriesAnchor(){
        val d=TaskDetails(task.copy(dueDate=day.minusDays(4)),recurrence=RecurrenceRule(EventRepeat.DAILY,2))
        val row=TaskViewPolicy.row(d,emptyList(),TaskView.TODAY,day)!!
        assertEquals(day,row.occurrence);assertEquals(day,row.due)
        assertNull(TaskViewPolicy.row(d,listOf(TaskOccurrenceOverride(day,TaskOccurrenceStatus.COMPLETED,changedAt=1)),TaskView.TODAY,day))
    }
    @Test fun movedOccurrenceAndOverdue(){
        val d=TaskDetails(task,recurrence=RecurrenceRule(EventRepeat.DAILY))
        val moved=TaskOccurrenceOverride(day,TaskOccurrenceStatus.MOVED,day.plusDays(2),1)
        assertNull(TaskViewPolicy.row(d,listOf(moved),TaskView.OVERDUE,day.plusDays(1)))
        assertEquals(day,TaskViewPolicy.row(d,listOf(moved),TaskView.TODAY,day.plusDays(2))!!.occurrence)
    }
    @Test fun multidayAndCompletion(){
        val d=TaskDetails(task.copy(startDate=day.minusDays(3)))
        assertNotNull(TaskViewPolicy.row(d,emptyList(),TaskView.TODAY,day.minusDays(1)))
        assertNull(TaskViewPolicy.row(d,emptyList(),TaskView.OVERDUE,day))
        assertNotNull(TaskViewPolicy.row(d,emptyList(),TaskView.OVERDUE,day.plusDays(1)))
        val closed=d.copy(task=d.task.copy(status=TaskStatus.COMPLETED,completedAt=0))
        assertNull(TaskViewPolicy.row(closed,emptyList(),TaskView.TODAY,day))
        assertNotNull(TaskViewPolicy.row(closed,emptyList(),TaskView.DONE,day))
    }
}
