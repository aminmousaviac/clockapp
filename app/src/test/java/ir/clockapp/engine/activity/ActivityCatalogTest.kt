package ir.clockapp.engine.activity

import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate

class ActivityCatalogTest{
    private val date=LocalDate.of(2026,12,16)
    private fun e(k:ActivityKind,value:Long=1,onTime:Boolean=false)=ActivityEvent(k,"source","occurrence",1000,date,value,onTime)
    @Test fun stableKeyIsScopedAndUnambiguous(){
        assertNotEquals(ActivityEvent.key(ActivityKind.TASK,"a:b","c"),ActivityEvent.key(ActivityKind.TASK,"a","b:c"))
        assertNotEquals(e(ActivityKind.TASK).id,e(ActivityKind.HABIT).id)
        assertEquals(e(ActivityKind.TASK).id,e(ActivityKind.TASK).copy(day=date.plusDays(1),at=2000).id)
    }
    @Test fun wakeToleranceSymmetricAndNoAbsoluteEarlyHourBonus(){
        val target=1_000_000L
        assertTrue(ActivityCatalog.onTime(target-300_000,target))
        assertTrue(ActivityCatalog.onTime(target+300_000,target))
        assertFalse(ActivityCatalog.onTime(target-300_001,target))
        assertFalse(ActivityCatalog.onTime(target,0))
        assertEquals(10,ActivityCatalog.points(e(ActivityKind.WAKE,onTime=true)))
        assertEquals(5,ActivityCatalog.points(e(ActivityKind.WAKE)))
    }
    @Test fun focusUsesFiveMinuteUnitsAndCaps(){
        assertEquals(0,ActivityCatalog.points(e(ActivityKind.FOCUS,299999)))
        assertEquals(1,ActivityCatalog.points(e(ActivityKind.FOCUS,300000)))
        assertEquals(5,ActivityCatalog.points(e(ActivityKind.FOCUS,25*60000L)))
        assertEquals(12,ActivityCatalog.points(e(ActivityKind.FOCUS,8*3600000L)))
    }
    @Test fun dailyCapsAndNoNegativePoints(){
        assertEquals(30L,ActivityCatalog.credited(ActivityKind.TASK,100))
        assertEquals(3L,ActivityCatalog.credited(ActivityKind.CHALLENGE,99))
        assertEquals(0L,ActivityCatalog.credited(ActivityKind.HABIT,-1))
        assertEquals(0,ActivityCatalog.points(e(ActivityKind.HABIT,0)))
    }
}
