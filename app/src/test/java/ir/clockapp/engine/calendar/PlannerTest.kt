package ir.clockapp.engine.calendar

import org.junit.Assert.*
import org.junit.Test
import org.json.JSONObject
import java.time.*

class PlannerTest{
    @Test fun monthlyShortMonthAndLeapYear(){
        val e=PlannerEvent("a","Monthly",LocalDate.of(2024,1,31),repeat=EventRepeat.MONTHLY,basis=RepeatCalendar.GREGORIAN)
        assertTrue(e.occurs(LocalDate.of(2024,2,29)))
        assertTrue(e.occurs(LocalDate.of(2024,4,30)))
        assertFalse(e.occurs(LocalDate.of(2024,2,28)))
        assertFalse(e.copy(shortMonth=ShortMonthRule.SKIP).occurs(LocalDate.of(2024,2,29)))
        assertEquals(LocalDate.of(2024,3,31),PlannerPolicy.nextDate(e.copy(shortMonth=ShortMonthRule.SKIP),LocalDate.of(2024,2,1)))
        val leap=e.copy(date=LocalDate.of(2024,2,29),repeat=EventRepeat.YEARLY,shortMonth=ShortMonthRule.SKIP)
        assertEquals(LocalDate.of(2028,2,29),PlannerPolicy.nextDate(leap,LocalDate.of(2025,1,1)))
    }
    @Test fun solarRecurrence(){
        val date=PersianCalendar.toGregorian(PersianDate(1403,6,31))
        val e=PlannerEvent("b","Solar",date,repeat=EventRepeat.MONTHLY)
        val mehr=PersianCalendar.toGregorian(PersianDate(1403,7,30))
        assertTrue(e.occurs(mehr))
        assertEquals(mehr,PlannerPolicy.nextDate(e,date.plusDays(1)))
        val annual=e.copy(repeat=EventRepeat.YEARLY)
        assertEquals(PersianCalendar.toGregorian(PersianDate(1404,6,31)),PlannerPolicy.nextDate(annual,date.plusDays(1)))
    }
    @Test fun recurrenceExceptionsAndBounds(){
        val date=LocalDate.of(2026,12,7)
        val e=PlannerEvent("c","Weekly",date,repeat=EventRepeat.WEEKLY,exceptions=setOf(date.plusWeeks(1)),until=date.plusWeeks(2))
        assertEquals(date,PlannerPolicy.nextDate(e,date))
        assertEquals(date.plusWeeks(2),PlannerPolicy.nextDate(e,date.plusDays(1)))
        assertNull(PlannerPolicy.nextDate(e,date.plusWeeks(3)))
        assertEquals(listOf(date,date.plusWeeks(2)),PlannerPolicy.agenda(listOf(e),date,30).map{it.date})
    }
    @Test fun remindersBeforeOccurrenceAndAfterImport(){
        val zone=ZoneId.of("Asia/Tehran")
        val date=LocalDate.of(2027,1,1)
        val e=PlannerEvent("d","Birthday",date,reminders=setOf(0,1440,10080))
        val now=date.minusDays(8).atStartOfDay(zone).toInstant()
        val notices=PlannerPolicy.nextNotices(listOf(e),now,zone)
        assertEquals(3,notices.size)
        assertEquals(date.minusDays(7).atTime(9,0).atZone(zone).toInstant(),notices.first().at)
        val imported=PlannerCodec.merge(emptyList(),listOf(e)).single()
        assertFalse(imported.remindersEnabled)
        assertEquals(e.reminders,imported.reminders)
        assertTrue(PlannerPolicy.nextNotices(listOf(imported),now,zone).isEmpty())
        assertEquals(listOf(imported),PlannerCodec.merge(listOf(imported),listOf(e)))
    }
    @Test fun codecAndGrid(){
        val e=PlannerEvent("e","جلسه",LocalDate.of(2026,12,7),540,600,"یادداشت",EventCategory.MEETING,repeat=EventRepeat.DAILY,reminders=setOf(15),exceptions=setOf(LocalDate.of(2026,12,8)))
        assertEquals(e,PlannerCodec.decode(PlannerCodec.encode(e)))
        assertEquals(listOf(e),PlannerCodec.decodeAll(PlannerCodec.encodeAll(listOf(e))))
        for(solar in listOf(true,false)){
            val cells=PlannerDates.grid(e.date,solar)
            assertEquals(0,cells.size%7);assertTrue(cells.size<=42);assertTrue(e.date in cells)
        }
        assertEquals("1446/01/01",PlannerDates.lunar(LocalDate.of(2024,7,8)))
        val w=CalendarWidgetOptions(layout=CalendarWidgetLayout.AGENDA,showPersonal=true,opacity=45,showLunar=true)
        assertEquals(w,CalendarWidgetCodec.decode(CalendarWidgetCodec.encode(w)))
        assertFalse(CalendarWidgetCodec.decode(JSONObject()).showPersonal)
    }
    @Test fun historicalCoverage(){
        assertEquals((1400..1406).toSet(),IranHolidays.supportedYears)
        for(y in IranHolidays.supportedYears){
            assertTrue(IranHolidays.count(y)>=25)
            for(m in 1..12)for(d in 1..PersianCalendar.monthLength(y,m)){
                val p=PersianDate(y,m,d)
                if(IranHolidays.official(p)!=null)assertEquals(p,PersianCalendar.fromGregorian(PersianCalendar.toGregorian(p)))
            }
        }
        assertNotNull(IranHolidays.official(PersianDate(1404,3,16)))
        assertNull(IranHolidays.official(PersianDate(1404,3,17)))
        assertNull(IranHolidays.official(PersianDate(1407,1,1)))
    }
}
