package ir.clockapp.engine.calendar
import org.junit.Assert.*
import org.junit.Test
class WeekdayOrderTest{
    @Test fun persianOrder(){assertEquals(listOf(5,6,0,1,2,3,4),WeekdayOrder.ordered(true).map{it.bit});assertEquals(listOf("شنبه","یکشنبه","دوشنبه","سه‌شنبه","چهارشنبه","پنجشنبه","جمعه"),WeekdayOrder.ordered(true).map{it.full})}
    @Test fun preserveMask(){for(bit in 0..6){assertEquals(bit,WeekdayOrder.selected(1 shl bit,true).single().bit);assertEquals(bit,WeekdayOrder.selected(1 shl bit,false).single().bit)}}
    @Test fun summaryOrder(){assertEquals(listOf(5,0,4),WeekdayOrder.selected(49,true).map{it.bit})}
}
