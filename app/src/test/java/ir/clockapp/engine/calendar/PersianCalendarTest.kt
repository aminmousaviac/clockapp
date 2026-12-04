package ir.clockapp.engine.calendar
import java.time.LocalDate
import org.junit.Assert.*
import org.junit.Test
class PersianCalendarTest{
    @Test fun anchors(){
        assertEquals(LocalDate.of(2021,3,21),PersianCalendar.newYear(1400))
        assertEquals(LocalDate.of(2024,3,20),PersianCalendar.newYear(1403))
        assertEquals(LocalDate.of(2025,3,21),PersianCalendar.newYear(1404))
        assertEquals(PersianDate(1405,9,13),PersianCalendar.fromGregorian(LocalDate.of(2026,12,4)))
        assertTrue(PersianCalendar.leap(1399));assertTrue(PersianCalendar.leap(1403));assertFalse(PersianCalendar.leap(1404))
    }
    @Test fun fiftyYearsRoundTrip(){
        var d=LocalDate.of(2026,1,1);val end=d.plusYears(51)
        while(d<end){assertEquals(d,PersianCalendar.toGregorian(PersianCalendar.fromGregorian(d)));d=d.plusDays(1)}
    }
    @Test fun monthBoundaries(){
        for(y in 1405..1456){assertEquals(if(PersianCalendar.leap(y))366 else 365,(1..12).sumOf{PersianCalendar.monthLength(y,it)})
            assertEquals(PersianDate(y+1,1,1),PersianCalendar.fromGregorian(PersianCalendar.newYear(y+1)))}
    }
    @Test fun formats(){assertEquals("۰۶",ClockFormat.two(6,ClockDigits.PERSIAN));assertEquals("123",ClockFormat.digits("۱٢۳",ClockDigits.LATIN));assertEquals("Friday, 13 Azar 1405",ClockFormat.date(LocalDate.of(2026,12,4),CalendarMode.PERSIAN,DateStyle.FULL,ClockDigits.LATIN,false));assertEquals(12,ClockFormat.hour(0,true));assertEquals(12,ClockFormat.hour(12,true));assertEquals(6,ClockFormat.hour(18,true))}
}
