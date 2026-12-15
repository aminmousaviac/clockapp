package ir.clockapp.engine.tools

import org.json.JSONArray
import org.junit.Assert.*
import org.junit.Test

class TimeToolCapacityTest {
    private fun preset(id:String,name:String="Timer")=TimerPreset(id,name,60000)
    private fun record(id:String,at:Long=1)=StopwatchRecord(id,"Session",at,2000,listOf(1000L))
    @Test fun previousCapsNoLongerBlockRoundTrip(){
        val p=List(51){preset("p$it")}
        val r=List(101){record("r$it",it+1L)}
        assertEquals(p,TimeToolCodec.presets(TimeToolCodec.presets(p)))
        assertEquals(r,TimeToolCodec.records(TimeToolCodec.records(r)))
    }
    @Test fun oldDuplicatesRemainAndRepeatedImportsAreIdempotent(){
        val old=listOf(preset("a"),preset("b"))
        val oldRecords=listOf(record("a"))
        var id=0
        val first=TimeToolMerge.plan(old,oldRecords,listOf(preset("x"),preset("y","New"),preset("z","New")),
            listOf(record("r"),record("s",2))){ "new-${++id}" }
        assertEquals(listOf("New"),first.presets.map{it.name})
        assertEquals(1,first.records.size)
        val again=TimeToolMerge.plan(old+first.presets,oldRecords+first.records,listOf(preset("y","New")),listOf(record("s",2)))
        assertTrue(again.presets.isEmpty());assertTrue(again.records.isEmpty())
        assertEquals(listOf("a","b"),old.map{it.id})
    }
    @Test fun limitsRejectWithoutSilentlyDroppingHistory(){
        val old=List(TimeToolCodec.PRESET_LIMIT){preset("p$it","Timer $it")}
        assertThrows(IllegalArgumentException::class.java){
            TimeToolMerge.plan(old,emptyList(),listOf(preset("new","Other")),emptyList())
        }
        assertEquals(TimeToolCodec.PRESET_LIMIT,old.size)
        assertThrows(IllegalArgumentException::class.java){
            TimeToolCodec.presets(old+preset("extra"))
        }
        assertThrows(Exception::class.java){TimeToolCodec.records(JSONArray("[{\"id\":\"r\"}]"))}
    }
    @Test fun legacyIdsNamesAndLapsPreserved(){
        val r=record("legacy",1234)
        assertEquals(r,TimeToolCodec.records(TimeToolCodec.records(listOf(r))).single())
        assertEquals(preset("legacy"),TimeToolCodec.presets(TimeToolCodec.presets(listOf(preset("legacy")))).single())
    }
}
