package ir.clockapp.engine.backup

import ir.clockapp.engine.alarm.*
import ir.clockapp.engine.smartwake.WakeEvent
import org.junit.Assert.*
import org.junit.Test

class HistoryMergeTest{
    @Test fun sameOriginPreservesOlderRowsWithoutDuplicateCounts(){
        val first=AlarmEvent(1,100,100,AlarmOutcome.FIRED)
        val next=AlarmEvent(1,200,200,AlarmOutcome.FIRED)
        val wake=WakeEvent("p","P","p/day",0,"CONFIRMED",200,200)
        val a=RecordedHistory(listOf(first,next),listOf(wake),emptyList(),emptyList())
        val b=RecordedHistory(listOf(next),listOf(wake),emptyList(),emptyList(),true)
        val result=HistoryArchive.mergeRecords(a,b)
        assertEquals(listOf(first,next),result.alarms)
        assertEquals(listOf(wake),result.wakes)
        assertTrue(result.liveCapped)
        assertEquals(result,HistoryArchive.mergeRecords(result,b))
    }
}
