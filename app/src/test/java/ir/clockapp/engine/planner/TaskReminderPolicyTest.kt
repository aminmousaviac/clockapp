package ir.clockapp.engine.planner

import ir.clockapp.engine.calendar.*
import org.junit.Assert.*
import org.junit.Test
import java.time.*

class TaskReminderPolicyTest{
    private val date=LocalDate.of(2026,12,16)
    private val zone=ZoneOffset.ofHoursMinutes(3,30)
    private fun epoch(d:LocalDate,h:Int,m:Int)=d.atTime(h,m).toInstant(zone).toEpochMilli()
    private val task=PlannerTask("t","Task",startDate=date,startMinute=30,dueDate=date.plusDays(1),dueMinute=60,createdAt=0)
    private val start=TaskReminder("start",ReminderAnchor.START,60,enabled=true)
    private val due=TaskReminder("due",ReminderAnchor.DUE,120,enabled=true)
    private val detail=TaskDetails(task,reminders=listOf(start,due),recurrence=RecurrenceRule(EventRepeat.DAILY))
    @Test fun leadsCrossMidnightAndDueOffsetIsPreserved(){
        val n=TaskReminderPolicy.next(detail,start,epoch(date.minusDays(1),22,0),{zone})!!
        assertEquals(epoch(date.minusDays(1),23,30),n.at)
        assertEquals(epoch(date,23,0),TaskReminderPolicy.notice(detail,due,date,{zone})!!.at)
    }
    @Test fun skipCompleteAndMovedOccurrenceAreDistinct(){
        val overrides=listOf(TaskOccurrenceOverride(date,TaskOccurrenceStatus.COMPLETED,changedAt=1),
            TaskOccurrenceOverride(date.plusDays(1),TaskOccurrenceStatus.MOVED,date.plusDays(3),2),
            TaskOccurrenceOverride(date.plusDays(2),TaskOccurrenceStatus.SKIPPED,changedAt=3))
        val n=TaskReminderPolicy.next(detail,start,epoch(date,0,0),{zone},overrides)!!
        assertEquals(date.plusDays(1),n.occurrence)
        assertEquals(date.plusDays(3),n.actualDate)
        assertEquals(epoch(date.plusDays(2),23,30),n.at)
        val occurrences=TaskReminderPolicy.occurrences(detail,date,date.plusDays(3),overrides)
        assertEquals(2,occurrences.size)
        assertEquals(date.plusDays(1),occurrences.first().date)
        assertTrue(occurrences.all{it.actualDate==date.plusDays(3)})
    }
    @Test fun identityDoesNotChangeWithZoneAndAlreadyDeliveredIsSkipped(){
        val first=TaskReminderPolicy.notice(detail,start,date,{zone})!!
        val other=TaskReminderPolicy.notice(detail,start,date,{ZoneOffset.UTC})!!
        assertEquals(first.key,other.key)
        assertNotEquals(first.at,other.at)
        val next=TaskReminderPolicy.next(detail,start,first.at-1,{zone},already={it==first.key})!!
        assertEquals(date.plusDays(1),next.occurrence)
    }
    @Test fun inactiveOrUnapprovedModesNeverSchedule(){
        val closed=detail.copy(task=task.copy(status=TaskStatus.COMPLETED,completedAt=0))
        assertNull(TaskReminderPolicy.next(closed,start,0,{zone}))
        assertNull(TaskReminderPolicy.next(detail,start.copy(enabled=false),0,{zone}))
        assertNull(TaskReminderPolicy.next(detail,start.copy(mode=ReminderMode.FULL_ALARM),0,{zone}))
    }
    @Test fun defaultAllDayReferenceIsConfigurable(){
        val d=TaskDetails(PlannerTask("x","Task",dueDate=date,createdAt=0),allDayMinute=480)
        val r=TaskReminder("r",ReminderAnchor.DUE,enabled=true)
        assertEquals(epoch(date,8,0),TaskReminderPolicy.notice(d,r,date,{zone})!!.at)
    }
}
