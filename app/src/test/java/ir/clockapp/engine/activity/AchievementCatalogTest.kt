package ir.clockapp.engine.activity

import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate

class AchievementCatalogTest{
    private val today=LocalDate.of(2026,12,16)
    private fun row(date:LocalDate,kind:ActivityKind=ActivityKind.TASK,n:Long=1,value:Long=n,onTime:Long=0,points:Long=5)=
        AchievementDay(date.toEpochDay(),kind.name,n,value,onTime,points)
    @Test fun levelBoundaries(){
        assertEquals(1,AchievementCatalog.level(0).level)
        assertEquals(1,AchievementCatalog.level(99).level)
        assertEquals(2,AchievementCatalog.level(100).level)
        assertEquals(3,AchievementCatalog.level(300).level)
        assertEquals(0f,AchievementCatalog.level(300).ratio,0f)
    }
    @Test fun realEvidenceAndDailyCap(){
        val s=AchievementCatalog.snapshot(listOf(row(today,n=9,points=45),row(today,ActivityKind.WAKE,n=2,onTime=0,points=10),
            row(today,ActivityKind.FOCUS,value=1_500_000,points=5)),today)
        assertEquals(45L,s.level.xp)
        assertFalse(s.medals.first{it.metric==AchievementMetric.WAKE_DAYS}.reached)
        assertTrue(s.medals.first{it.metric==AchievementMetric.TASKS}.reached)
        assertTrue(s.medals.first{it.metric==AchievementMetric.FOCUS_MINUTES}.reached)
        assertEquals(1L,s.records.activeDays)
    }
    @Test fun removalRecomputesWithoutExtraXp(){
        val first=AchievementCatalog.snapshot(listOf(row(today,n=5,points=25)),today)
        val corrected=AchievementCatalog.snapshot(listOf(row(today,n=4,points=20)),today)
        assertTrue(first.medals.first{it.metric==AchievementMetric.TASKS}.reached)
        assertFalse(corrected.medals.first{it.metric==AchievementMetric.TASKS}.reached)
        assertEquals(20L,corrected.level.xp)
    }
    @Test fun flexibleWeekAndGrace(){
        val sat=LocalDate.of(2026,12,5)
        val dates=listOf(0L,2L,5L,7L,8L,11L).map{row(sat.plusDays(it))}
        val current=AchievementCatalog.snapshot(dates,today)
        assertEquals(2,current.records.bestRun)
        assertEquals(2,current.records.currentRun)
        assertEquals(3,current.records.weekDays)
        assertEquals(2,AchievementCatalog.snapshot(dates,sat.plusDays(14)).records.currentRun)
        val later=AchievementCatalog.snapshot(dates,sat.plusDays(21))
        assertEquals(0,later.records.currentRun)
        assertEquals(2,later.records.bestRun)
    }
    @Test fun focusTotalsAndFrozenDays(){
        val s=AchievementCatalog.snapshot(listOf(row(today,ActivityKind.FOCUS,value=1_200_000),
            row(today.minusDays(1),ActivityKind.FOCUS,value=300_000),row(today,ActivityKind.HABIT,n=3)),today)
        assertTrue(s.medals.first{it.metric==AchievementMetric.FOCUS_MINUTES}.reached)
        assertEquals(20L,s.records.bestDailyFocusMinutes)
        assertEquals(1L,s.medals.first{it.metric==AchievementMetric.HABIT_DAYS}.value)
        assertEquals(18,s.medals.map{it.id}.distinct().size)
    }
}
