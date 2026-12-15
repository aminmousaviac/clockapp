package ir.clockapp.engine.activity

import org.junit.Assert.*
import org.junit.Test
import java.time.*

class MissionPolicyTest{
    private val zone=ZoneId.of("Asia/Tehran")
    private val date=LocalDate.of(2026,12,16)
    private fun at(d:LocalDate,hour:Int=10,z:ZoneId=zone)=d.atTime(hour,0).atZone(z).toInstant().toEpochMilli()
    private fun open(metric:MissionMetric,day:LocalDate=date)=requireNotNull(MissionPolicy.open(MissionCatalog.defaults(metric).copy(enabled=true),at(day),zone,null))
    @Test fun weeksStartSaturdayAndSolarMonthsMatchCalendar(){
        assertEquals(LocalDate.of(2026,12,12) to LocalDate.of(2026,12,18),MissionPolicy.bounds(date,MissionCycle.WEEK,true))
        val (first,last)=MissionPolicy.bounds(date,MissionCycle.MONTH,true)
        assertEquals(LocalDate.of(2026,11,22),first)
        assertEquals(LocalDate.of(2026,12,21),last)
        assertEquals(date.withDayOfMonth(1) to LocalDate.of(2026,12,31),MissionPolicy.bounds(date,MissionCycle.MONTH,false))
    }
    @Test fun zoneTravelAndClockRollbackNeverOverlapExistingPeriod(){
        val p=open(MissionMetric.WAKE_DAYS)
        val d=p.definition
        assertNull(MissionPolicy.open(d,p.startAt-1000,ZoneId.of("Europe/Berlin"),p))
        assertNull(MissionPolicy.open(d,p.endAt-1,ZoneId.of("Pacific/Auckland"),p))
        val next=requireNotNull(MissionPolicy.open(d,p.endAt,ZoneId.of("Pacific/Auckland"),p))
        assertTrue(next.startAt>=p.endAt);assertNotEquals(p.id,next.id)
        assertEquals(zone.id,p.zoneId)
    }
    @Test fun dstDayUsesActualCivilBoundaries(){
        val z=ZoneId.of("Europe/Berlin")
        val d=LocalDate.of(2026,3,29)
        val p=requireNotNull(MissionPolicy.open(MissionCatalog.defaults(MissionMetric.TASKS).copy(enabled=true),at(d,10,z),z,null))
        assertEquals(23*3600000L,p.endAt-p.startAt)
    }
    @Test fun partialWeekAndRestReduceDayTargetWithoutDuplicateWakeDays(){
        val p=open(MissionMetric.WAKE_DAYS)
        val result=MissionPolicy.progress(p,at(date.plusDays(2)),setOf(date.plusDays(1)),mapOf(date to 4L,date.plusDays(1) to 8L))
        assertEquals(2L,result.target);assertEquals(1L,result.value)
        assertEquals(2,result.eligibleDays)
        val allRest=MissionPolicy.progress(p,at(date),setOf(date,date.plusDays(1),date.plusDays(2)),emptyMap())
        assertEquals(MissionState.REST,allRest.state);assertEquals(0L,allRest.target)
    }
    @Test fun focusAggregatesMillisecondsAndDeclineHasNoFailureState(){
        val p=open(MissionMetric.FOCUS_MINUTES)
        val result=MissionPolicy.progress(p,at(date,12),emptySet(),mapOf(date to 25*60_000L+999))
        assertEquals(25L,result.value);assertEquals(MissionState.REACHED,result.state)
        val declined=p.copy(decision=MissionDecision.DECLINED,declinedAt=at(date,11))
        assertEquals(MissionState.DECLINED,MissionPolicy.progress(declined,at(date,12),emptySet(),emptyMap()).state)
    }
    @Test fun percentTargetRoundsUpAndMissedPeriodsAreNotInvented(){
        val p=open(MissionMetric.HABIT_PERCENT)
        val eligible=MissionPolicy.days(p,emptySet()).size
        assertEquals(((eligible*80+99)/100).toLong(),MissionPolicy.progress(p,at(date),emptySet(),emptyMap()).target)
        val next=requireNotNull(MissionPolicy.open(p.definition,at(date.plusMonths(3)),zone,p))
        assertTrue(next.first>p.last.plusDays(1))
        assertNull(MissionPolicy.open(p.definition.copy(enabled=false),at(date.plusMonths(3)),zone,p))
    }
}
