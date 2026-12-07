package ir.clockapp.engine.insights
import ir.clockapp.engine.alarm.*
import ir.clockapp.engine.smartwake.WakeEvent
import java.time.*
import org.junit.Assert.*
import org.junit.Test
class InsightTimelineTest{
    @Test fun excludesTimersAndCountsUniqueConfirmedSessions(){
        val zone=ZoneId.of("UTC")
        val date=LocalDate.of(2026,12,7)
        val target=date.atTime(7,0).atZone(zone).toInstant().toEpochMilli()
        val a=listOf(AlarmEvent(1,target,target,AlarmOutcome.FIRED,"p","s"),AlarmEvent(2,target,target,AlarmOutcome.FIRED,timer=true))
        val w=listOf(WakeEvent("p","Study","s",0,"CONFIRMED",target+60000,target),WakeEvent("p","Study","s",0,"CONFIRMED",target+120000,target))
        val r=InsightMath.report(a,w,emptyList(),emptyList(),0,null,zone)
        val rows=InsightTimeline.rows(a,w,0,null,mapOf("p" to "Study"))
        assertEquals(3,rows.size)
        val d=InsightTimeline.days(rows,r,zone).single()
        assertEquals(1,d.confirmed);assertEquals(1,d.fired)
        assertEquals(1,InsightTimeline.streak(listOf(d),date))
        assertEquals(0,InsightTimeline.streak(listOf(d),date.plusDays(2)))
        assertEquals(1,InsightTimeline.weekdays(r,zone).first{it.weekday==DayOfWeek.MONDAY}.withinFive)
    }
}
