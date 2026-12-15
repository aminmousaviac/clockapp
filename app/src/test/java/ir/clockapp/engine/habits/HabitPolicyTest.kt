package ir.clockapp.engine.habits

import ir.clockapp.engine.calendar.*
import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate

class HabitPolicyTest{
    val sat=LocalDate.of(2026,12,12)
    val h=Habit("h","Reading",HabitUnit.COUNT,5,GoalPeriod.WEEK,start=sat)
    @Test fun weekStartsSaturdayAndCountsActualDays(){
        val p=HabitPolicy.progress(h,sat.plusDays(2),listOf(HabitDay(sat,2,false),HabitDay(sat.plusDays(1),3,false),HabitDay(sat.plusDays(3),50,false)))
        assertEquals(sat,p.from);assertEquals(sat.plusDays(6),p.through)
        assertEquals(5L,p.recorded);assertTrue(p.reached);assertEquals(7,p.eligibleDays)
    }
    @Test fun restAndUnscheduledDaysDoNotCount(){
        val daily=h.copy(period=GoalPeriod.DAY)
        val p=HabitPolicy.progress(daily,sat,listOf(HabitDay(sat,10,true)))
        assertEquals(0L,p.target);assertEquals(0L,p.recorded);assertFalse(p.reached);assertTrue(p.restToday)
        assertFalse(HabitPolicy.canRecord(h,sat,sat,true))
        assertFalse(HabitPolicy.canRecord(h.copy(weekdays=1),sat,sat,false))
    }
    @Test fun futurePausedAndArchivedCannotRecord(){
        assertFalse(HabitPolicy.canRecord(h,sat.plusDays(1),sat,false))
        assertFalse(HabitPolicy.canRecord(h.copy(paused=true),sat,sat,false))
        assertFalse(HabitPolicy.canRecord(h.copy(archived=true),sat,sat,false))
        assertTrue(HabitPolicy.canRecord(h,sat,sat,false))
    }
    @Test fun monthCalendarAndStartAreRespected(){
        val d=PersianCalendar.toGregorian(PersianDate(1405,1,1))
        val solar=h.copy(period=GoalPeriod.MONTH,start=d.plusDays(5))
        val (from,to)=HabitPolicy.bounds(solar,d)
        assertEquals(d,from);assertEquals(d.plusDays(30),to)
        val p=HabitPolicy.progress(solar,d.plusDays(6),listOf(HabitDay(d,100,false),HabitDay(d.plusDays(5),1,false)))
        assertEquals(1L,p.recorded)
        val civil=HabitPolicy.bounds(solar.copy(solarMonth=false),LocalDate.of(2024,2,20))
        assertEquals(LocalDate.of(2024,2,29),civil.second)
    }
    @Test fun timeUsesSecondsAndRatioClamps(){
        val p=HabitPolicy.progress(h.copy(unit=HabitUnit.TIME,target=1800),sat,listOf(HabitDay(sat,2700,false)))
        assertEquals(2700L,p.recorded);assertEquals(1f,p.ratio,0f)
    }
    @Test fun distinctTaskIdentitiesAndValidation(){
        assertNotEquals(HabitPolicy.taskSourceId("t",null),HabitPolicy.taskSourceId("t",sat))
        assertNotEquals(HabitPolicy.taskSourceId("a/b",sat),HabitPolicy.taskSourceId("a",sat))
        assertThrows(IllegalArgumentException::class.java){h.copy(weekdays=0)}
        assertThrows(IllegalArgumentException::class.java){h.copy(target=0)}
    }
}
