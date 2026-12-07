package ir.clockapp.feature.prayer
import ir.clockapp.engine.calendar.PlannerDates
import java.time.LocalDate
import org.junit.Assert.*
import org.junit.Test
class PrayerDateSelectionTest{
    @Test fun explicitDateStaysFixedAtMidnight(){
        val d=LocalDate.of(2026,12,8)
        assertEquals(d,selectedPrayerDate(d.toString(),d.plusDays(1)))
        assertEquals(d.plusDays(1),selectedPrayerDate(null,d.plusDays(1)))
    }
    @Test fun navigationHonorsCalendarBounds(){
        assertEquals(PlannerDates.max.toString(),movedPrayerDate(PlannerDates.max.toString(),LocalDate.of(2026,12,8),1))
        assertEquals(PlannerDates.min.toString(),movedPrayerDate(PlannerDates.min.toString(),LocalDate.of(2026,12,8),-1))
    }
}
