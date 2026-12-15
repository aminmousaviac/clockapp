package ir.clockapp.engine.calendar

import ir.clockapp.engine.focus.*
import ir.clockapp.engine.prayer.*
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate

class DashboardPolicyTest{
    @Test fun daysAcrossLeapDayAndPast(){
        val d=LocalDate.of(2028,2,28)
        assertEquals(2L,DashboardPolicy.days(d,LocalDate.of(2028,3,1)))
        assertEquals(0L,DashboardPolicy.days(d,d))
        assertEquals(-1L,DashboardPolicy.days(d,d.minusDays(1)))
    }
    @Test fun optionsAndPortableTemplateRoundTrip(){
        val o=DashboardOptions(DashboardKind.FOCUS,WidgetTheme.JADE,focusPreset=FocusPresets.deep(90),showSettings=false)
        assertEquals(o,DashboardCodec.decode(DashboardCodec.encode(o)))
        val t=WidgetTemplate("d","Focus",dashboard=o)
        assertEquals(3,t.kind)
        assertEquals(listOf(t),WidgetTemplateCodec.decode(WidgetTemplateCodec.encode(listOf(t))))
        assertFalse(DashboardCodec.decode(JSONObject()).showPrivate)
    }
    @Test fun controlBudgetRespectsFontScale(){
        assertFalse(DashboardPolicy.canControl(150f,100f,1f))
        assertTrue(DashboardPolicy.canControl(240f,150f,1f))
        assertFalse(DashboardPolicy.canControl(240f,150f,2f))
        val o=DashboardOptions(rows=5)
        assertTrue(DashboardPolicy.rowCount(o,300f,230f,1f,true)>DashboardPolicy.rowCount(o,150f,110f,1f,true))
    }
    @Test fun independentPrayerIsFullSnapshotAndLegacyStillInherits(){
        val base=PrayerSettings(offsets=mapOf(PrayerEvent.FAJR to 7))
        val custom=base.copy(place=PrayerCities.all.first{it.id=="mashhad"},method=PrayerMethod.JAFARI,asr=AsrRule.HANAFI,highLatitude=HighLatitude.SEVENTH,
            polar=PolarRule.NEAREST_LATITUDE,imsakMinutes=20,offsets=mapOf(PrayerEvent.DHUHR to -5))
        val o=PrayerWidgetOptions(independent=custom)
        assertEquals(o,PrayerWidgetCodec.decode(PrayerWidgetCodec.encode(o)))
        assertEquals(custom,o.settings(PrayerSettings()))
        assertEquals(base,PrayerWidgetCodec.decode(JSONObject()).settings(base))
        assertEquals(emptyMap<PrayerEvent,Int>(),PrayerWidgetOptions(method=PrayerMethod.JAFARI).settings(base).offsets)
    }
}
