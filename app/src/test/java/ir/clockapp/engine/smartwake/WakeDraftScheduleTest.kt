package ir.clockapp.engine.smartwake

import ir.clockapp.engine.alarm.AlarmSpec
import org.junit.Assert.*
import org.junit.Test
import java.time.*

class WakeDraftScheduleTest {
    private val zone=ZoneOffset.ofHoursMinutes(3,30)
    private val day=LocalDate.of(2026,12,16)
    private fun at(d:LocalDate,h:Int,m:Int)=d.atTime(h,m).atZone(zone).toInstant().toEpochMilli()
    private fun profile(w:WakeWindow,days:Int=0)=WakeProfile("id","Alarm",alarm=AlarmSpec(hour=7,minute=0,days=days),window=w,seed=13,groupId=null)
    @Test fun everyPresetFitsAndDeadlineNeverHasLaterInitialRings(){
        for(p in WakePreset.entries){
            val w=WakeGoals.window(WakeGoal.BY_TARGET,p)
            val plan=WakePlanner.offsets(profile(w),day)!!
            assertEquals(p.opportunities,plan.offsets.size)
            assertEquals(0,plan.offsets.last());assertEquals(-p.minutes,plan.offsets.first())
            assertEquals(p,WakeGoals.matchingPreset(w))
            val around=WakeGoals.window(WakeGoal.AROUND_TARGET,p)
            val ap=WakePlanner.offsets(profile(around),day)!!
            assertEquals(-p.minutes/2,ap.offsets.first());assertEquals(p.minutes/2,ap.offsets.last())
        }
    }
    @Test fun existingCustomWindowsAreClassifiedWithoutMutation(){
        val custom=WakeWindow(0,20,4,2,7,0,true,true)
        assertEquals(WakeGoal.CUSTOM,WakeGoals.goal(custom))
        assertNull(WakeGoals.matchingPreset(custom))
        val old=WakeWindow(15,15,7,2,5,null,true,true)
        assertEquals(WakeGoal.AROUND_TARGET,WakeGoals.goal(old))
        assertNull(WakeGoals.matchingPreset(old))
        assertTrue(old.hideSecondary);assertTrue(old.varyDaily)
    }
    @Test fun newOneShotPreviewUsesSameDateAndPlannerAsSave(){
        val p=profile(WakeGoals.window(WakeGoal.BY_TARGET))
        val now=at(day,6,47)
        val preview=WakeDraftSchedule.prepare(p,null,now,zone,{zone}){"preview"}
        val saved=WakeDraftSchedule.prepare(p,null,now,zone,{zone}){"saved"}
        assertEquals(day,preview.onceDate);assertEquals(saved.onceDate,preview.onceDate)
        val result=WakeDraftSchedule.next(preview,now,zone)!!
        assertEquals(WakePlanner.occurrences(saved,day,zone).filter{it.at>now},result.slots)
        assertEquals(2,result.elapsedCount)
        assertEquals(at(day,7,0),result.slots.last().at)
    }
    @Test fun repeatExceptionsAndClosedSessionsAreRespected(){
        val now=at(day,6,0)
        val p=profile(WakeGoals.window(WakeGoal.AROUND_TARGET),127).copy(
            exceptions=listOf(WakeOverride(day,true),WakeOverride(day.plusDays(2),false,8,15)))
        val result=WakeDraftSchedule.next(p,now,zone){it==p.session(day.plusDays(1))}!!
        assertEquals(day.plusDays(2),result.date);assertEquals(at(day.plusDays(2),8,15),result.center)
        assertEquals(WakePlanner.occurrences(p,result.date,zone),result.slots)
    }
    @Test fun datedAndDisabledBehavior(){
        val p=profile(WakeGoals.window(WakeGoal.SINGLE)).copy(onceDate=day,dateLocked=true)
        assertThrows(IllegalArgumentException::class.java){
            WakeDraftSchedule.prepare(p,null,at(day,8,0),zone,{zone}){"new"}
        }
        val disabled=p.copy(alarm=p.alarm.copy(enabled=false))
        val prepared=WakeDraftSchedule.prepare(disabled,null,at(day,8,0),zone,{zone}){"new"}
        assertEquals(day,prepared.onceDate);assertNull(WakeDraftSchedule.next(prepared,at(day,8,0),zone))
    }
    @Test fun oneShotRollsToNextDayAndCrossMidnightSlotsAreRealInstants(){
        val p=profile(WakeGoals.window(WakeGoal.BY_TARGET)).copy(alarm=AlarmSpec(hour=0,minute=5))
        val now=at(day,23,40)
        val prepared=WakeDraftSchedule.prepare(p,null,now,zone,{zone}){"new"}
        val result=WakeDraftSchedule.next(prepared,now,zone)!!
        assertEquals(day.plusDays(1),result.date)
        assertEquals(day,result.slots.first().let{Instant.ofEpochMilli(it.at).atZone(zone).toLocalDate()})
        assertEquals(at(day.plusDays(1),0,5),result.slots.last().at)
    }
}
