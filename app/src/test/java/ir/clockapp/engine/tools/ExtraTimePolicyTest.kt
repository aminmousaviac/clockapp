package ir.clockapp.engine.tools

import org.junit.Assert.*
import org.junit.Test
import java.time.*

class ExtraTimePolicyTest{
    @Test fun countdownRoundsUpAndNeverNegative(){
        val at=Instant.parse("2026-12-16T10:00:00Z")
        assertEquals(CountdownRemaining(1,1,1,false),ExtraTimePolicy.remaining(at,at.plusSeconds(90001)))
        assertTrue(ExtraTimePolicy.remaining(at,at.minusSeconds(1)).passed)
    }
    @Test fun bedtimeNextAndDedup(){
        val z=ZoneId.of("Asia/Tehran")
        val d=LocalDate.of(2026,12,16)
        val now=ExtraTimePolicy.bedtime(d,22*60,z).minusSeconds(1)
        val config=BedtimeConfig(true,22*60)
        assertEquals(now.plusSeconds(1),ExtraTimePolicy.nextBedtime(now,config,z,null))
        assertEquals(ExtraTimePolicy.bedtime(d.plusDays(1),22*60,z),ExtraTimePolicy.nextBedtime(now,config,z,d.toString()))
        assertNull(ExtraTimePolicy.nextBedtime(now,config.copy(enabled=false),z,null))
    }
    @Test fun lateAndEarlyNoticesSkipped(){
        val planned=Instant.EPOCH
        assertTrue(ExtraTimePolicy.due(planned.plusSeconds(600),planned))
        assertFalse(ExtraTimePolicy.due(planned.plusSeconds(601),planned))
        assertFalse(ExtraTimePolicy.due(planned.minusSeconds(1),planned))
    }
    @Test fun springGapResolvesWithCivilZone(){
        val z=ZoneId.of("Europe/Berlin")
        val d=LocalDate.of(2026,3,29)
        assertEquals(3,ExtraTimePolicy.bedtime(d,150,z).atZone(z).hour)
    }
}
