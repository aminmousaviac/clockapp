package ir.clockapp.engine.calendar

import org.junit.Assert.*
import org.junit.Test
import java.time.*

class RecurrencePolicyTest{
    @Test fun everyThreeDaysAndExceptions(){
        val d=LocalDate.of(2026,12,1)
        val rule=RecurrenceRule(EventRepeat.DAILY,3)
        assertEquals(d.plusDays(6),RecurrencePolicy.next(d,rule,d.plusDays(2),setOf(d.plusDays(3))))
        assertTrue(RecurrencePolicy.occurs(d,rule,d.plusDays(9)))
        assertFalse(RecurrencePolicy.occurs(d,rule,d.plusDays(8)))
    }
    @Test fun selectedWeekdaysEveryOtherWeek(){
        val d=LocalDate.of(2026,12,7) // Monday
        val rule=RecurrenceRule(EventRepeat.WEEKLY,2,weekdaysMask=(1 shl 0) or (1 shl 4))
        assertEquals(d.plusDays(4),RecurrencePolicy.next(d,rule,d.plusDays(1)))
        assertEquals(d.plusDays(14),RecurrencePolicy.next(d,rule,d.plusDays(5)))
        assertFalse(RecurrencePolicy.occurs(d,rule,d.plusDays(7)))
    }
    @Test fun monthEndSkipClampAndNthWeekday(){
        val d=LocalDate.of(2026,1,31)
        val rule=RecurrenceRule(EventRepeat.MONTHLY,basis=RepeatCalendar.GREGORIAN)
        assertEquals(LocalDate.of(2026,2,28),RecurrencePolicy.next(d,rule,d.plusDays(1)))
        assertEquals(LocalDate.of(2026,3,31),RecurrencePolicy.next(d,rule.copy(shortMonth=ShortMonthRule.SKIP),d.plusDays(1)))
        val monday=LocalDate.of(2026,1,12)
        assertEquals(LocalDate.of(2026,2,9),RecurrencePolicy.next(monday,rule.copy(nthWeekday=2),monday.plusDays(1)))
        assertEquals(LocalDate.of(2026,2,23),RecurrencePolicy.next(monday,rule.copy(nthWeekday=-1),LocalDate.of(2026,2,1)))
    }
    @Test fun solarYearlyAndInclusiveEnd(){
        val d=PersianCalendar.toGregorian(PersianDate(1405,1,1))
        val next=PersianCalendar.toGregorian(PersianDate(1407,1,1))
        val r=RecurrenceRule(EventRepeat.YEARLY,2,basis=RepeatCalendar.SOLAR,until=next)
        assertEquals(next,RecurrencePolicy.next(d,r,d.plusDays(1)))
        assertNull(RecurrencePolicy.next(d,r,next.plusDays(1)))
    }
    @Test fun allDayReferenceAndAdvancedCodec(){
        val date=LocalDate.of(2027,1,1)
        val e=PlannerEvent("e","Event",date,repeat=EventRepeat.WEEKLY,interval=2,weekdaysMask=17,
            allDayMinute=450,reminders=(0..19).toSet())
        assertEquals(e,PlannerCodec.decode(PlannerCodec.encode(e)))
        assertEquals(date.atTime(7,30).toInstant(ZoneOffset.UTC),e.start(date,ZoneOffset.UTC))
        val legacy=org.json.JSONObject(PlannerCodec.encode(e).toString()).apply{
            remove("interval");remove("weekdaysMask");remove("nthWeekday");remove("allDayMinute")
        }
        val restored=PlannerCodec.decode(legacy)
        assertEquals(1,restored.interval);assertEquals(540,restored.allDayMinute)
    }
}
