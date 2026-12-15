package ir.clockapp.engine.insights

import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class OverviewMathTest{
    @Test fun equalWindowsAndBuckets(){
        val p=ReportWindow.ending(LocalDate.of(2026,12,15),30)
        assertEquals(30L,p.days);assertEquals(30L,p.previous().days)
        assertEquals(p.first.minusDays(1),p.previous().last)
        assertEquals(30L,p.buckets().sumOf{it.days})
        assertEquals(2L,p.buckets().last().days)
    }
    @Test fun daylightSavingUsesCivilBoundaries(){
        val p=ReportWindow.ending(LocalDate.of(2026,3,29),1)
        val z=ZoneId.of("Europe/Berlin")
        assertEquals(23L*3600000,p.end(z)-p.start(z))
    }
    @Test fun missingIsNotZeroOrFakeRate(){
        assertNull(OverviewMath.rate(0,0))
        assertEquals(50.0,requireNotNull(OverviewMath.rate(2,4)),0.0)
        assertNull(OverviewMath.change(4,0));assertNull(OverviewMath.change(null,5))
        assertEquals(2L,OverviewMath.change(7,5))
        assertNull(OverviewMath.rateChange(null,null))
    }
    @Test fun csvRetainsMissingValuesAndActualCounts(){
        val p=ReportWindow.ending(LocalDate.of(2026,12,15),7)
        val a=OverviewSlice(p,null,TaskReport(4,1),FocusTotals(2,1,60000,0),HabitTotals(1,2))
        val b=OverviewSlice(p.previous(),null,null,null,null)
        val csv=OverviewMath.csv(OverviewReport(a,b,listOf(OverviewTrend(p,4,60000,2)),false))
        assertTrue(csv.contains("current,2026-12-09,2026-12-15,,,,4,1,60000,2,1,0,1,2"))
        assertTrue(csv.contains("previous,2026-12-02,2026-12-08,"))
        assertTrue(csv.contains("2026-12-09,2026-12-15,4,60000,2"))
    }
}
