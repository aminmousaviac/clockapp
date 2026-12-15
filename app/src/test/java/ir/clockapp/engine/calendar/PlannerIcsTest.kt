package ir.clockapp.engine.calendar

import ir.clockapp.engine.planner.*
import org.junit.Assert.*
import org.junit.Test
import java.time.*

class PlannerIcsTest{
    val d=LocalDate.of(2027,1,1)
    val now=Instant.parse("2026-12-15T00:00:00Z").toEpochMilli()
    val zone=ZoneOffset.ofHoursMinutes(3,30)
    private fun file(body:String)="BEGIN:VCALENDAR\r\nVERSION:2.0\r\n"+body.trimIndent().replace("\n","\r\n")+"\r\nEND:VCALENDAR\r\n"
    @Test fun foldedPersianAndTimedRecurrenceRoundTrip(){
        val e=PlannerEvent("event1","مطالعه، تمرین؛ "+ "زبان".repeat(18),d,540,600,"line1\nline2",
            repeat=EventRepeat.WEEKLY,basis=RepeatCalendar.GREGORIAN,shortMonth=ShortMonthRule.SKIP,
            until=d.plusDays(28),remindersEnabled=false,exceptions=setOf(d.plusWeeks(1)),interval=2)
        val out=PlannerIcs.export(listOf(e),emptyList(),now)
        assertEquals(1,out.events);assertTrue(out.text.contains("\r\n "))
        assertTrue(out.text.split("\r\n").all{it.toByteArray(Charsets.UTF_8).size<=75})
        val result=PlannerIcs.parse(out.text,zone,now)
        assertEquals(listOf(e),result.events)
    }
    @Test fun oneShotTaskRoundTrip(){
        val t=PlannerTask("task1","Task",notes="A;B,C",dueDate=d,priority=TaskPriority.HIGH,createdAt=now)
        val out=PlannerIcs.export(emptyList(),listOf(TaskDetails(t)),now)
        assertEquals(listOf(TaskDetails(t)),PlannerIcs.parse(out.text,zone,now).tasks)
    }
    @Test fun importsDisabledAndRejectsDuplicateUid(){
        val body="""
            BEGIN:VEVENT
            UID:foreign-id
            DTSTART;VALUE=DATE:20270101
            SUMMARY:Event
            BEGIN:VALARM
            ACTION:DISPLAY
            TRIGGER:-PT15M
            END:VALARM
            END:VEVENT
        """.trimIndent()
        val p=PlannerIcs.parse(file(body+"\n"+body),zone,now)
        assertEquals(1,p.events.size);assertFalse(p.events.single().remindersEnabled)
        assertTrue(p.issues.any{it.code=="duplicate UID"})
        assertTrue(p.issues.any{it.code=="alarms omitted and disabled"})
        assertEquals(p.events.single().id,PlannerIcs.parse(file(body),zone,now).events.single().id)
    }
    @Test fun utcConversionAndMultiDayRejection(){
        val p=PlannerIcs.parse(file("""
            BEGIN:VEVENT
            UID:a
            DTSTART:20270101T223000Z
            DTEND:20270101T233000Z
            SUMMARY:Converted
            END:VEVENT
            BEGIN:VEVENT
            UID:b
            DTSTART;VALUE=DATE:20270101
            DTEND;VALUE=DATE:20270105
            SUMMARY:Trip
            END:VEVENT
        """),zone,now)
        assertEquals(d.plusDays(1),p.events.single().date)
        assertEquals(120,p.events.single().startMinute)
        assertTrue(p.issues.any{it.code=="multi-day all-day event unsupported"})
    }
    @Test fun unsupportedRecurrenceAndSolarExportDoNotApproximate(){
        val p=PlannerIcs.parse(file("""
            BEGIN:VEVENT
            UID:a
            DTSTART;VALUE=DATE:20270101
            SUMMARY:Limited
            RRULE:FREQ=DAILY;COUNT=4
            END:VEVENT
        """),zone,now)
        assertTrue(p.events.isEmpty());assertTrue(p.issues.isNotEmpty())
        val e=PlannerEvent("e","Solar",d,repeat=EventRepeat.MONTHLY)
        val out=PlannerIcs.export(listOf(e),emptyList(),now)
        assertEquals(0,out.events);assertTrue(out.issues.isNotEmpty())
    }
    @Test fun rejectsMalformedAndCancelledCalendar(){
        assertThrows(IllegalArgumentException::class.java){PlannerIcs.parse("broken",zone,now)}
        assertThrows(IllegalArgumentException::class.java){PlannerIcs.parse(file("METHOD:CANCEL"),zone,now)}
        val invalid=PlannerIcs.parse(file("""
            BEGIN:VEVENT
            UID:bad
            DTSTART:20270230T100000
            SUMMARY:Bad
            END:VEVENT
        """),zone,now)
        assertTrue(invalid.events.isEmpty())
    }
}
