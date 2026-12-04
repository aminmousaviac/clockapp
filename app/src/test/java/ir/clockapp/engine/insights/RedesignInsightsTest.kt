package ir.clockapp.engine.insights
import ir.clockapp.engine.alarm.*
import ir.clockapp.engine.smartwake.WakeEvent
import org.junit.Assert.*
import org.junit.Test
import java.time.ZoneId
class RedesignInsightsTest{
    @Test fun terminalAndDelay(){
        val at=1800000000000L
        val session="p/2027-01-15"
        val events=listOf(
            AlarmEvent(1,at,at,AlarmOutcome.FIRED,"p",session),
            AlarmEvent(1,at,at+1000,AlarmOutcome.SKIPPED,"p",session),
            AlarmEvent(2,at+2000,at+2000,AlarmOutcome.FIRED,"p",session),
            AlarmEvent(2,at+2000,at+3000,AlarmOutcome.EMERGENCY_STOPPED,"p",session))
        val r=InsightMath.report(events,emptyList(),emptyList(),emptyList(),0,null,ZoneId.of("UTC"))
        assertEquals(1,r.observedSessions);assertEquals(0,r.confirmedSessions)
        assertEquals(1,r.skipped);assertEquals(1,r.emergency);assertEquals(0,r.dismissed)
    }
}
