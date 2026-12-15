package ir.clockapp.feature.today

import ir.clockapp.engine.alarm.*
import org.junit.Assert.*
import org.junit.Test

class TodayPolicyTest {
    @Test fun excludesTimersTestsAndPastSlots(){
        val alarms=listOf(
            AlarmSpec(id=1,nextAt=500,test=true),
            AlarmSpec(id=2,nextAt=400,timerDurationMs=1000),
            AlarmSpec(id=3,nextAt=100),
            AlarmSpec(id=4,nextAt=900,snoozeAt=600),
            AlarmSpec(id=5,timerDurationMs=1000,timerRemainingMs=500))
        val s=TodayPolicy.alarms(AlarmState(6,alarms),emptySet(),200)
        assertEquals(4L,s.next?.alarm?.id)
        assertEquals(600L,s.next?.at)
        assertEquals(1,s.runningTimers);assertEquals(1,s.pausedTimers)
    }
    @Test fun hiddenSecondaryDoesNotBecomeVisibleTarget(){
        val a=AlarmSpec(id=1,profileId="p",session="p/2026-12-16",offsetMinutes=-5,nextAt=500)
        val b=a.copy(id=2,offsetMinutes=0,nextAt=900)
        val s=TodayPolicy.alarms(AlarmState(3,listOf(a,b)),setOf("p"),200)
        assertEquals(900L,s.next?.at);assertTrue(s.earlierHidden)
        val only=TodayPolicy.alarms(AlarmState(2,listOf(a)),setOf("p"),200)
        assertNull(only.next);assertTrue(only.earlierHidden)
    }
    @Test fun snoozeAndWakeCheckAreNotSilentlyLost(){
        val a=AlarmSpec(id=1,enabled=false,snoozeAt=500)
        val b=AlarmSpec(id=2,profileId="p",session="p/2026-12-16",checkIndex=1,nextAt=400)
        val s=TodayPolicy.alarms(AlarmState(3,listOf(a,b),listOf(Occurrence(1,AlarmKind.SNOOZE,300))),setOf("p"),200)
        assertEquals(400L,s.next?.at);assertEquals(1,s.activeCount)
        assertEquals(500L,TodayPolicy.alarms(AlarmState(2,listOf(a)),emptySet(),200).next?.at)
    }
}
