package ir.clockapp.engine.planner

import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate

class PlannerModelTest{
    private val date=LocalDate.of(2026,12,16)
    private val task=PlannerTask("t","Study",startDate=date,startMinute=540,dueDate=date,dueMinute=600,createdAt=1)
    @Test fun optionalDatesAndInboxAreValid(){
        assertNull(PlannerTask("i","Inbox",createdAt=0).listId)
        assertNull(PlannerTask("i","Inbox",createdAt=0).dueDate)
        assertEquals(TaskStatus.OPEN,task.status)
    }
    @Test fun invalidDatesAndCompletionAreRejected(){
        assertThrows(IllegalArgumentException::class.java){task.copy(dueDate=date.minusDays(1))}
        assertThrows(IllegalArgumentException::class.java){task.copy(dueMinute=480)}
        assertThrows(IllegalArgumentException::class.java){task.copy(status=TaskStatus.COMPLETED)}
        assertThrows(IllegalArgumentException::class.java){task.copy(dueDate=null)}
        assertEquals(2L,task.copy(status=TaskStatus.COMPLETED,updatedAt=2,completedAt=2).completedAt)
    }
    @Test fun aggregateBoundsAndReminderAnchors(){
        val subs=List(100){PlannerSubtask("s$it","Step $it")}
        val reminders=List(20){TaskReminder("r$it",ReminderAnchor.DUE,it)}
        assertEquals(100,TaskDetails(task,subs,reminders=reminders).subtasks.size)
        assertThrows(IllegalArgumentException::class.java){TaskDetails(task,subs+PlannerSubtask("extra","Extra"))}
        assertThrows(IllegalArgumentException::class.java){TaskDetails(task,reminders=reminders+TaskReminder("extra",ReminderAnchor.DUE))}
        assertThrows(IllegalArgumentException::class.java){TaskDetails(PlannerTask("x","No date",createdAt=0),reminders=reminders)}
        assertThrows(IllegalArgumentException::class.java){TaskDetails(task,subtasks=listOf(subs[0],subs[0]))}
    }
    @Test fun paginationAndFilterBounds(){
        assertEquals(50,PlannerRepository.pageOffset(125,50))
        assertEquals(100,PlannerRepository.pageOffset(125,1000))
        assertEquals(0,PlannerRepository.pageOffset(0,50))
        assertTrue(PlannerPage(listOf(task),2,0).hasMore)
        assertThrows(IllegalArgumentException::class.java){TaskFilter(listId="list",inboxOnly=true)}
    }
}
