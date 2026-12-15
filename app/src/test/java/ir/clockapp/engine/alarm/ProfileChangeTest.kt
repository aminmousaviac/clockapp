package ir.clockapp.engine.alarm

import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

class ProfileChangeTest {
    private val change=ProfileChange("tx","p",JSONObject().put("id","p"),true,false,setOf(1L,2L))
    private fun slot(id:Long,profile:String)=AlarmSpec(id=id,profileId=profile,session="$profile/2026-12-16",nextAt=1000)
    @Test fun intentRoundTrip(){
        val restored=ProfileChange.decode(change.encode())
        assertEquals(change.token,restored.token);assertEquals(change.id,restored.id)
        assertEquals(change.replaceIds,restored.replaceIds);assertTrue(restored.mainEnabled);assertFalse(restored.checkEnabled)
    }
    @Test fun repeatedRecoveryDoesNotRemoveNewOrUnrelatedSlots(){
        val old=AlarmState(5,listOf(slot(1,"p"),slot(2,"other"),slot(3,"p")),listOf(Occurrence(1,AlarmKind.REGULAR,1000)),
            mapOf("p/2026-12-16" to 2),setOf("p/2026-12-15"))
        val first=change.discardOldSlots(old)
        assertEquals(listOf(2L,3L),first.alarms.map{it.id});assertTrue(first.active.isEmpty())
        val regenerated=first.copy(alarms=first.alarms+slot(4,"p"))
        assertEquals(regenerated,change.discardOldSlots(regenerated))
        assertEquals(old.skips,first.skips);assertEquals(old.closedSessions,first.closedSessions);assertEquals(old.nextId,first.nextId)
    }
    @Test fun invalidIntentIsRejected(){
        val bad=JSONObject(change.encode()).put("id","other")
        assertThrows(IllegalArgumentException::class.java){ProfileChange.decode(bad.toString())}
    }
}
