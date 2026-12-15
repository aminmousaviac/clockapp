package ir.clockapp.engine.focus

import ir.clockapp.engine.habits.HabitUnit
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import java.time.*

class FocusReportsTest{
    val day=LocalDate.of(2026,12,15)
    val at=day.atTime(10,0).toInstant(ZoneOffset.UTC).toEpochMilli()
    private fun session(id:String,title:String="Study",complete:Boolean=true):FocusSession{
        val preset=FocusPresets.deep(1)
        val start=FocusPolicy.start(id,title,preset,FocusLink(taskId="task",projectId="project",habitId="habit"),FocusClock(0,at,1,"p"))
        return FocusPolicy.finish(start,FocusClock(if(complete)60000 else 15000,at+(if(complete)60000 else 15000),1,"p"))
    }
    @Test fun creditUsesMeasuredTimeAndOnlyCompletedCount(){
        assertEquals(60,FocusReports.creditAmount(session("1"),HabitUnit.TIME))
        assertEquals(1,FocusReports.creditAmount(session("1"),HabitUnit.COUNT))
        assertEquals(15,FocusReports.creditAmount(session("2",complete=false),HabitUnit.TIME))
        assertEquals(0,FocusReports.creditAmount(session("2",complete=false),HabitUnit.COUNT))
    }
    @Test fun reportsGroupByFinishDayAndLinkedIds(){
        val b=FocusReportBuilder(day.minusDays(1),day){Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDateTime()}
        b.add(session("1"));b.add(session("2",complete=false))
        val r=b.build()
        assertEquals(75000L,r.totalMs);assertEquals(37500L,r.averageMs)
        assertEquals(1,r.completed);assertEquals(1,r.incomplete)
        assertEquals(75000L,r.days.getValue(day));assertEquals(0L,r.days.getValue(day.minusDays(1)))
        assertEquals(75000L,r.taskMs.getValue("task"));assertEquals(75000L,r.projectMs.getValue("project"))
        assertEquals(75000L,r.hours[10])
    }
    @Test fun csvEscapesQuotesAndFormulaPrefix(){
        val row=FocusReports.csvRow(session("s","=1+1,\"quoted\""))
        assertTrue(row.contains("\"'=1+1,\"\"quoted\"\"\""))
        assertTrue(row.endsWith("\r\n"))
    }
    @Test fun oldPresetDefaultsToSilentAndNewSoundRoundTrips(){
        val old=FocusCodec.preset(FocusPresets.deep()).apply{remove("sound")}
        assertEquals(FocusSound(),FocusCodec.preset(old).sound)
        val p=FocusPresets.deep().copy(sound=FocusSound("content://local/file",42,true,true))
        assertEquals(p,FocusCodec.preset(JSONObject(FocusCodec.preset(p).toString())))
    }
}
