package ir.clockapp.engine.smartwake
import org.junit.Assert.*
import org.junit.Test
import kotlin.random.Random
import java.time.LocalDate
import java.time.ZoneId
import ir.clockapp.engine.alarm.AlarmSpec

class WakePlannerTest {
    @Test fun balancedAndBounded(){
        repeat(500){seed->
            val p=WakePlanner.plan(WakeWindow(),Random(seed))!!
            assertEquals(7,p.offsets.size);assertEquals(3,p.beforeCount);assertEquals(3,p.afterCount)
            assertTrue(0 in p.offsets);assertTrue(p.offsets.first()>=-15);assertTrue(p.offsets.last()<=15)
            assertTrue(p.offsets.zipWithNext().all{(a,b)->b-a in 2..5})
        }
    }
    @Test fun asymmetricAndManual(){
        val p=WakePlanner.plan(WakeWindow(5,20,7,1,5),Random(1))!!
        assertEquals(1,p.beforeCount);assertEquals(5,p.afterCount)
        assertEquals(2,WakePlanner.plan(WakeWindow(manualBefore=2),Random(3))!!.beforeCount)
    }
    @Test fun impossible(){assertNull(WakePlanner.plan(WakeWindow(2,2,7,2,5),Random(1)))}
    @Test fun oneAndFixedGap(){
        assertEquals(listOf(0),WakePlanner.plan(WakeWindow(count=1),Random(1))!!.offsets)
        assertEquals(listOf(-3,-2,-1,0,1,2,3),WakePlanner.plan(WakeWindow(3,3,7,1,1),Random(1))!!.offsets)
    }
    @Test fun stableForDayAndAcrossMidnight(){
        val p=WakeProfile("id","Night",alarm=AlarmSpec(hour=0,minute=2,days=127),seed=9)
        val d=LocalDate.of(2026,12,4);val z=ZoneId.of("Europe/Berlin")
        val times=WakePlanner.occurrences(p,d,z)
        assertEquals(times,WakePlanner.occurrences(p,d,z))
        assertTrue(times.zipWithNext().all{(a,b)->(b.at-a.at)/60000 in 2..5})
        assertTrue(times.first().at<d.atStartOfDay(z).toInstant().toEpochMilli())
    }
    @Test fun exceptionAndPause(){
        val d=LocalDate.of(2026,12,4)
        val p=WakeProfile("id","Work",alarm=AlarmSpec(days=31))
        assertNull(p.copy(exceptions=listOf(WakeOverride(d,true))).target(d))
        assertNull(p.copy(pausedUntil=d).target(d))
        assertEquals(java.time.LocalTime.of(9,0),p.copy(exceptions=listOf(WakeOverride(d,false,9,0))).target(d))
    }
}
