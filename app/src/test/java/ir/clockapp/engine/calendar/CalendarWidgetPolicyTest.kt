package ir.clockapp.engine.calendar
import java.time.LocalDate
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
class CalendarWidgetPolicyTest{
    @Test fun adaptiveViews(){
        assertEquals(CalendarWidgetLayout.MONTH,CalendarWidgetPolicy.layout(CalendarWidgetLayout.AUTO,240f,210f))
        assertEquals(CalendarWidgetLayout.WEEK,CalendarWidgetPolicy.layout(CalendarWidgetLayout.MONTH,180f,105f))
        assertEquals(CalendarWidgetLayout.DATE,CalendarWidgetPolicy.layout(CalendarWidgetLayout.AUTO,110f,90f))
        assertEquals(CalendarWidgetLayout.DATE,CalendarWidgetPolicy.layout(CalendarWidgetLayout.DATE,300f,250f))
        assertEquals(CalendarWidgetLayout.DATE,CalendarWidgetPolicy.layout(CalendarWidgetLayout.AUTO,160f,160f,2f))
        assertEquals(CalendarWidgetLayout.AGENDA,CalendarWidgetPolicy.layout(CalendarWidgetLayout.AGENDA,300f,250f))
    }
    @Test fun weekAndMonthNavigation(){
        val d=LocalDate.of(2026,12,8)
        val week=CalendarWidgetPolicy.week(d)
        assertEquals(LocalDate.of(2026,12,5),week.first())
        assertEquals(LocalDate.of(2026,12,11),week.last())
        assertEquals(d.plusWeeks(1),CalendarWidgetPolicy.move(d,1,CalendarWidgetLayout.WEEK,true))
        assertEquals(PlannerDates.moveMonth(d,-1,true),CalendarWidgetPolicy.move(d,-1,CalendarWidgetLayout.MONTH,true))
        assertEquals(PlannerDates.max,CalendarWidgetPolicy.move(PlannerDates.max,1,CalendarWidgetLayout.WEEK,false))
    }
    @Test fun legacyAndNewLayoutsRoundTrip(){
        assertEquals(CalendarWidgetLayout.AUTO,CalendarWidgetCodec.decode(JSONObject()).layout)
        assertEquals(CalendarWidgetLayout.DATE,CalendarWidgetCodec.decode(JSONObject().put("layout","DATE")).layout)
        CalendarWidgetLayout.entries.forEach{
            val o=CalendarWidgetOptions(layout=it,showSecondary=true,showPersonal=true)
            assertEquals(o,CalendarWidgetCodec.decode(CalendarWidgetCodec.encode(o)))
        }
    }
}
