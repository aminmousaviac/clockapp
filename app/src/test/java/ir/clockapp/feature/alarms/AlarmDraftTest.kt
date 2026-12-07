package ir.clockapp.feature.alarms

import ir.clockapp.engine.smartwake.WakeOverride
import java.time.LocalDate
import org.junit.Assert.*
import org.junit.Test

class AlarmDraftTest{
    @Test fun optionalNameHasLocalizedFallback(){
        assertEquals("زنگ",alarmDraftName("   ",true))
        assertEquals("Alarm",alarmDraftName("",false))
        assertEquals("University",alarmDraftName(" University ",false))
    }
    @Test fun exceptionsSurviveUiStateRecreation(){
        val d=LocalDate.of(2026,12,8)
        val items=listOf(WakeOverride(d,true),WakeOverride(d.plusDays(1),false,0,0),WakeOverride(d.plusDays(2),false,23,59))
        assertEquals(items,decodeDraftExceptions(encodeDraftExceptions(items)))
        assertTrue(decodeDraftExceptions("").isEmpty())
    }
}
