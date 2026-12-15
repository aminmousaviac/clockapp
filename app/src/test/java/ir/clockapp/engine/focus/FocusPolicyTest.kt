package ir.clockapp.engine.focus

import org.junit.Assert.*
import org.junit.Test

class FocusPolicyTest{
    private fun clock(ms:Long,wall:Long=1_000_000L+ms,boot:Int=1,process:String="p")=FocusClock(ms,wall,boot,process)
    private fun start(p:FocusPreset=FocusPresets.deep(45))=FocusPolicy.start("session","Study",p,FocusLink(),clock(0))
    @Test fun classicPresetHasFourWorkRoundsAndLongBreak(){
        val p=FocusPresets.pomodoro()
        assertEquals(8,p.phases.size)
        assertEquals(4,p.phases.count{it.kind==PhaseKind.WORK})
        assertEquals(PhaseKind.LONG_BREAK,p.phases.last().kind)
        assertEquals(900_000L,p.phases.last().durationMs)
        assertEquals(5,FocusPresets.defaults().size)
    }
    @Test fun wallClockChangesDoNotChangeElapsed(){
        val s=FocusPolicy.advance(start(),clock(30_000,wall=100))
        assertEquals(30_000L,s.focusMs)
        assertEquals(45*60_000L,FocusPolicy.nextBoundary(s))
    }
    @Test fun pauseResumeExcludesPausedTime(){
        val s=FocusPolicy.pause(start(),clock(60_000))
        assertEquals(FocusStatus.PAUSED,s.status)
        val r=FocusPolicy.resume(s,clock(600_000))
        val next=FocusPolicy.advance(r,clock(630_000))
        assertEquals(90_000L,next.focusMs)
        assertEquals(1,next.interruptions.single().count)
    }
    @Test fun manualAdvanceStopsAtBoundaryDespiteLateDelivery(){
        val s=FocusPolicy.advance(start(FocusPresets.pomodoro()),clock(40*60_000L))
        assertEquals(FocusStatus.PAUSED,s.status)
        assertEquals(PauseReason.NEXT_PHASE,s.pauseReason)
        assertEquals(1,s.phase);assertEquals(25*60_000L,s.focusMs);assertEquals(0L,s.restMs)
    }
    @Test fun autoAdvanceCountsOnlyPlannedPhases(){
        val p=FocusPresets.custom("p","Custom",listOf(FocusPhase(PhaseKind.WORK,1000),FocusPhase(PhaseKind.SHORT_BREAK,1000)),2,true)
        val s=FocusPolicy.advance(start(p),clock(10_000))
        assertEquals(FocusStatus.COMPLETED,s.status)
        assertEquals(2000L,s.focusMs);assertEquals(2000L,s.restMs);assertEquals(2,s.completedWorkPhases)
        assertEquals(s,FocusPolicy.advance(s,clock(20_000)))
    }
    @Test fun rebootDoesNotInventTimeAndSameBootProcessDeathRecovers(){
        val saved=FocusPolicy.advance(start(),clock(60_000))
        val same=FocusPolicy.advance(saved,clock(120_000,process="other"))
        assertEquals(120_000L,same.focusMs)
        val reboot=FocusPolicy.advance(saved,clock(120_000,boot=2,process="new"))
        assertEquals(PauseReason.REBOOT,reboot.pauseReason);assertEquals(60_000L,reboot.focusMs)
        val resumed=FocusPolicy.resume(reboot,clock(180_000,boot=2,process="new"))
        assertEquals(61_000L,FocusPolicy.advance(resumed,clock(181_000,boot=2,process="new")).focusMs)
    }
    @Test fun unknownBootCanRecoverOnlyWithinSameProcess(){
        val p=FocusPresets.flow()
        val s=FocusPolicy.start("s","Flow",p,FocusLink(),clock(0,boot=-1))
        assertEquals(1000L,FocusPolicy.advance(s,clock(1000,boot=-1)).focusMs)
        assertEquals(PauseReason.REBOOT,FocusPolicy.advance(s,clock(1000,boot=-1,process="other")).pauseReason)
    }
    @Test fun flowRemindersAndEarlyFinish(){
        val s=start(FocusPresets.flow(remindMinutes=5))
        val live=FocusPolicy.advance(s,clock(12*60_000L))
        val acknowledged=FocusPolicy.acknowledgeFlow(live)
        assertEquals(2L,acknowledged.flowNotified)
        assertEquals(15*60_000L,FocusPolicy.nextBoundary(acknowledged))
        assertEquals(FocusStatus.COMPLETED,FocusPolicy.finish(acknowledged,clock(13*60_000L)).status)
        assertEquals(FocusStatus.ABANDONED,FocusPolicy.finish(start(),clock(5000)).status)
    }
    @Test fun alarmPauseIsIdempotentAndDoesNotAutoResume(){
        val s=FocusPolicy.pause(start(),clock(1000),PauseReason.ALARM)
        val again=FocusPolicy.pause(s,clock(2000),PauseReason.ALARM)
        assertEquals(s,again);assertEquals(1000L,again.focusMs)
        assertEquals(PauseReason.ALARM,again.interruptions.single().reason)
    }
    @Test fun snapshotRoundTripAndInvalidStateRejected(){
        val s=FocusPolicy.pause(start(),clock(1000))
        assertEquals(s,FocusCodec.decode(FocusCodec.encode(s)))
        assertThrows(IllegalArgumentException::class.java){s.copy(segments=emptyList())}
        assertThrows(IllegalArgumentException::class.java){FocusPresets.pomodoro(rounds=61)}
    }
}
