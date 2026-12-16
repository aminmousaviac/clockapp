package ir.clockapp.engine.insights
import ir.clockapp.engine.alarm.*
import ir.clockapp.engine.smartwake.WakeEvent
import ir.clockapp.engine.music.MusicPlaybackEvent
import ir.clockapp.engine.challenge.*
import org.junit.Assert.*
import org.junit.Test
import java.time.*
class InsightMathTest{
    private val t=Instant.parse("2026-12-04T06:30:00Z").toEpochMilli()
    private val zone=ZoneId.of("UTC")
    @Test fun noFalseWakeConfirmation(){
        val a=listOf(AlarmEvent(1,t,t,AlarmOutcome.FIRED),AlarmEvent(1,t,t+1000,AlarmOutcome.DISMISSED),
            AlarmEvent(2,t,t,AlarmOutcome.FIRED,timer=true),AlarmEvent(3,t,t,AlarmOutcome.FIRED,test=true))
        val r=InsightMath.report(a,emptyList(),emptyList(),emptyList(),0,null,zone)
        assertEquals(1,r.fired);assertEquals(1,r.dismissed);assertEquals(0,r.confirmedSessions);assertNull(r.averageDelay)
    }
    @Test fun dedupAndDelay(){
        val w=listOf(WakeEvent("p","Work","p/2026-12-04",0,"CONFIRMED",t+120000,t),
            WakeEvent("p","Work","p/2026-12-04",0,"CONFIRMED",t+240000,t),
            WakeEvent("p","Work","p/2026-12-04",1,"CONFIRMED",t+600000,t))
        val r=InsightMath.report(emptyList(),w,emptyList(),emptyList(),0,"p",zone)
        assertEquals(1,r.confirmedSessions);assertEquals(1,r.observedSessions);assertEquals(1,r.onTime)
        assertEquals(2.0,r.averageDelay!!,0.001);assertEquals(1,r.checksConfirmed)
    }
    @Test fun circularMidnight(){
        val w=listOf(WakeEvent("p","P","p/1",0,"CONFIRMED",Instant.parse("2026-12-04T23:59:00Z").toEpochMilli(),0),
            WakeEvent("p","P","p/2",0,"CONFIRMED",Instant.parse("2026-12-05T00:01:00Z").toEpochMilli(),0))
        val r=InsightMath.report(emptyList(),w,emptyList(),emptyList(),0,null,zone)
        assertEquals(0,r.averageClockMinute);assertEquals(0,r.knownTargets);assertNull(r.averageDelay)
    }
    @Test fun trackLastBeforeConfirm(){
        val a=listOf(AlarmEvent(1,t,t,AlarmOutcome.FIRED,kind=AlarmKind.REGULAR),AlarmEvent(1,t,t+10000,AlarmOutcome.AWAKE_CONFIRMED,kind=AlarmKind.REGULAR))
        val m=listOf(MusicPlaybackEvent("1/REGULAR/$t","p","a","A",0,1000,t+1000),
            MusicPlaybackEvent("1/REGULAR/$t","p","b","B",0,1000,t+2000),
            MusicPlaybackEvent("1/SNOOZE/$t","p","c","C",0,1000,t+3000))
        val r=InsightMath.report(a,emptyList(),m,emptyList(),0,null,zone)
        assertEquals("B",r.tracks.single().title);assertEquals(1,r.tracks.single().confirmed);assertEquals(8.0,r.tracks.single().medianSeconds!!,0.01)
    }
    @Test fun csvEscapesFormula(){
        val csv=InsightExport.csv(emptyList(),listOf(WakeEvent("p","=1+1","session",0,"CONFIRMED",t,t)),0,null)
        assertTrue(csv.contains("\"'=1+1\""))
    }

    @Test fun indexedSessionCountsRetainDuplicatesAndExcludeLateRings(){
        val sessions=(1..2000).map{i->"p/$i"}
        val a=sessions.flatMapIndexed{i,id->listOf(
            AlarmEvent(i.toLong()+1,t,t,AlarmOutcome.FIRED,"p",id),
            AlarmEvent(i.toLong()+1,t,t,AlarmOutcome.FIRED,"p",id),
            AlarmEvent(i.toLong()+1,t,t+1000,AlarmOutcome.FIRED,"p",id,checkIndex=1),
            AlarmEvent(i.toLong()+1,t,t+3000,AlarmOutcome.FIRED,"p",id))}
        val w=sessions.map{id->WakeEvent("p","P",id,0,"CONFIRMED",t+2000,t)}
        val report=InsightMath.report(a,w,emptyList(),emptyList(),0,null,zone)
        assertEquals(2000,report.confirmedSessions)
        assertTrue(report.days.all{it.alarms==2})
    }
    @Test fun streamedCsvEqualsExistingExport(){
        val a=listOf(AlarmEvent(1,t,t,AlarmOutcome.FIRED))
        val w=listOf(WakeEvent("p","=1+1","session",0,"CONFIRMED",t,t))
        val out=StringBuilder()
        InsightExport.write(out,a,w,0,null)
        assertEquals(InsightExport.csv(a,w,0,null),out.toString())
        assertTrue(out.toString().contains("'=1+1"))
    }
}
