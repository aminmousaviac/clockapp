package ir.clockapp.engine.smartwake

import ir.clockapp.engine.alarm.AlarmSpec
import ir.clockapp.engine.prayer.*
import ir.clockapp.engine.calendar.*
import java.time.*
import org.junit.Assert.*
import org.junit.Test

class WakeSchedulingTest{
    private val zone=ZoneId.of("Asia/Tehran")
    private val base=WakeProfile("id","Alarm",alarm=AlarmSpec(hour=7,minute=0,days=127,enabled=true),window=WakeWindow(0,0,1))
    @Test fun holidayPriorityAndUnknownYear(){
        val d=PersianCalendar.toGregorian(PersianDate(1405,1,1))
        val skipped=base.copy(holidayRule=HolidayRule(HolidayBehavior.SKIP))
        assertNull(skipped.targetInstant(d,zone))
        assertEquals(d.atTime(8,30).atZone(zone).toInstant(),base.copy(holidayRule=HolidayRule(HolidayBehavior.ALTERNATE,510)).targetInstant(d,zone))
        assertEquals(d.atTime(6,0).atZone(zone).toInstant(),skipped.copy(exceptions=listOf(WakeOverride(d,false,6,0))).targetInstant(d,zone))
        val unknown=PersianCalendar.toGregorian(PersianDate(1407,1,1))
        assertNotNull(skipped.targetInstant(unknown,zone))
        assertNull(base.copy(pausedUntil=d).targetInstant(d,zone))
    }
    @Test fun prayerSnapshotAndElapsedOffsets(){
        val d=LocalDate.of(2026,12,7)
        val rule=PrayerWakeRule(PrayerSettings(),PrayerEvent.FAJR,-20)
        val p=base.copy(prayerRule=rule)
        val expected=PrayerEngine.calculate(d,rule.settings)[rule.event].at!!.minusSeconds(1200)
        assertEquals(expected,p.targetInstant(d,ZoneId.of("America/New_York")))
        assertEquals(expected.toEpochMilli(),WakePlanner.occurrences(p,d,zone).single().at)
        assertEquals(rule,WakeScheduleCodec.prayer(WakeScheduleCodec.prayer(rule)))
        assertEquals(HolidayRule(),WakeScheduleCodec.holiday(null))
    }
    @Test fun differentSessionsOfSameDefinitionCanOverlap(){
        val d=LocalDate.of(2026,12,7)
        val at=d.atTime(23,59).atZone(zone).toInstant().toEpochMilli()
        val a=WakeScheduleRow("id","Alarm",d,at,listOf(PlannedWake(at,0),PlannedWake(at+120000,2)))
        val b=WakeScheduleRow("id","Alarm",d.plusDays(1),at+60000,listOf(PlannedWake(at+60000,0)))
        val conflict=WakeSchedule.conflicts(listOf(a,b)).single()
        assertTrue(conflict.windowsOverlap);assertEquals(1L,conflict.closestMinutes)
        assertTrue(WakeSchedule.conflicts(listOf(a,a.copy())).isEmpty())
    }
    @Test fun adjacentOverrideDatesInOneDefinitionAreReported(){
        val d=LocalDate.of(2026,12,7)
        val p=base.copy(window=WakeWindow(10,10,3,2,5,1,false),
            exceptions=listOf(WakeOverride(d,false,23,59),WakeOverride(d.plusDays(1),false,0,1)))
        val rows=WakeSchedule.rows(listOf(p),d.atStartOfDay(zone).toInstant(),zone,2)
        assertTrue(WakeSchedule.conflicts(rows).any{it.first.profileId==it.second.profileId&&it.first.date!=it.second.date})
    }
    @Test fun overlapsAndShift(){
        val d=LocalDate.of(2026,12,7)
        val now=d.atStartOfDay(zone).toInstant()
        val p=base.copy(id="other",alarm=base.alarm.copy(minute=3))
        val rows=WakeSchedule.rows(listOf(base,p),now,zone,1)
        assertEquals(2,rows.size)
        assertEquals(3L,WakeSchedule.conflicts(rows).single().closestMinutes)
        assertEquals(15,WakeSchedule.shift(base,15).alarm.minute)
        assertThrows(IllegalArgumentException::class.java){WakeSchedule.shift(base.copy(alarm=base.alarm.copy(hour=0)), -15)}
    }
}
