package ir.clockapp.engine.calendar
import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate
class IranHolidaysTest{
    @Test fun publishedAnnualDates(){
        assertEquals(26,IranHolidays.count(1405));assertEquals(27,IranHolidays.count(1406))
        assertEquals(0,IranHolidays.count(1407))
        assertNotNull(IranHolidays.official(PersianDate(1406,5,12)))
        assertNull(IranHolidays.official(PersianDate(1406,5,13)))
        assertEquals(LocalDate.of(2027,3,21),PersianCalendar.toGregorian(PersianDate(1406,1,1)))
    }
    @Test fun explicitSchedulingCoverage(){
        assertEquals(IranHolidays.Coverage.SCHEDULING,IranHolidays.coverage(1405))
        assertEquals(IranHolidays.Coverage.SCHEDULING,IranHolidays.coverage(1406))
        assertEquals(IranHolidays.Coverage.HISTORICAL_DISPLAY_ONLY,IranHolidays.coverage(1404))
        assertEquals(IranHolidays.Coverage.UNKNOWN,IranHolidays.coverage(1407))
        assertNotNull(IranHolidays.official(PersianDate(1404,1,1)))
        assertNull(IranHolidays.schedulingHoliday(PersianDate(1404,1,1)))
        assertNotNull(IranHolidays.schedulingHoliday(PersianDate(1405,1,1)))
        assertNull(IranHolidays.schedulingHoliday(PersianDate(1407,1,1)))
    }
    @Test fun monthGrid(){
        val a=IranHolidays.monthGrid(1405,1)
        assertEquals(PersianDate(1405,1,1),a.first())
        assertEquals(0,a.size%7)
        assertEquals(31,a.filterNotNull().size)
        val b=IranHolidays.monthGrid(1406,1)
        assertNull(b.first());assertEquals(PersianDate(1406,1,1),b[1])
        assertEquals(PersianDate(1406,1,1),IranHolidays.shiftMonth(1405,12,1))
    }
}
