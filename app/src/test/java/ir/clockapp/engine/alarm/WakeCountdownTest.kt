package ir.clockapp.engine.alarm

import org.junit.Assert.*
import org.junit.Test
import java.time.*

class WakeCountdownTest{
    private val now=1_800_000_000_000L
    private fun slot(id:Long,mins:Long,offset:Int=0,profile:String="p",session:String="p/2027-01-15")=
        AlarmSpec(id=id,profileId=profile,session=session,offsetMinutes=offset,nextAt=now+mins*60_000)
    @Test fun smartFirstAndTarget(){
        val s=AlarmState(alarms=listOf(slot(1,420,-15),slot(2,435),slot(3,450,15)))
        val v=requireNotNull(WakeCountdown.from(s,"p",now))
        assertEquals(now+420*60_000,v.firstAt)
        assertEquals(now+435*60_000,v.targetAt)
        assertNull(v.otherEarlierAt)
    }
    @Test fun earlierOtherAndIgnoredTasks(){
        val s=AlarmState(alarms=listOf(slot(1,120),slot(2,40,profile="q",session="q/2027-01-15"),
            slot(3,1).copy(test=true),slot(4,2).copy(timerDurationMs=60_000),slot(5,3).copy(checkIndex=1),slot(6,-1)))
        val v=requireNotNull(WakeCountdown.from(s,"p",now))
        assertEquals(now+120*60_000,v.firstAt)
        assertEquals(now+40*60_000,v.otherEarlierAt)
    }
    @Test fun disabledClosedAndPastHaveNoNotice(){
        val s=AlarmState(alarms=listOf(slot(1,20),slot(2,-1,session="p/2027-01-14")),closedSessions=setOf("p/2027-01-15"))
        assertNull(WakeCountdown.from(s,"p",now))
        assertNull(WakeCountdown.from(AlarmState(),"p",now))
    }
    @Test fun legacyAndSnoozeOnly(){
        val legacy=AlarmSpec(id=7,nextAt=now+61_000)
        assertEquals(legacy.nextAt,WakeCountdown.from(AlarmState(alarms=listOf(legacy)),"legacy-7",now,7)?.firstAt)
        val a=slot(1,30,-15).copy(nextAt=0,snoozeAt=now+10*60_000)
        val v=requireNotNull(WakeCountdown.from(AlarmState(alarms=listOf(a)),"p",now))
        assertEquals(a.snoozeAt,v.firstAt)
        assertNull(v.targetAt)
    }
    @Test fun elapsedMinutesAcrossDstAndRounding(){
        val zone=ZoneId.of("Europe/Berlin")
        val start=LocalDateTime.of(2027,3,28,1,30).atZone(zone).toInstant().toEpochMilli()
        val end=LocalDateTime.of(2027,3,28,3,30).atZone(zone).toInstant().toEpochMilli()
        assertEquals(60L,WakeCountdown.minutesUntil(end,start))
        assertEquals(1L,WakeCountdown.minutesUntil(now+119_999,now))
        assertEquals(0L,WakeCountdown.minutesUntil(now-1,now))
    }
}
