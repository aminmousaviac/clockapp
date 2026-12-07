package ir.clockapp.engine.calendar

import ir.clockapp.engine.prayer.*
import org.json.JSONObject
import org.json.JSONArray
import org.junit.Assert.*
import org.junit.Test
import java.time.*

class PrayerWidgetOptionsTest{
    @Test fun defaultsAndRoundTrip(){
        assertEquals(PrayerWidgetOptions(),PrayerWidgetCodec.decode(JSONObject()))
        val o=PrayerWidgetOptions(place=PrayerCities.all.first{it.id=="mashhad"},method=PrayerMethod.JAFARI,
            layout=PrayerWidgetLayout.CLOCK,language=WidgetLanguage.PERSIAN,events=setOf(PrayerEvent.FAJR),nextFromSelected=true,opacity=45,corner=22,textScale=115)
        assertEquals(o,PrayerWidgetCodec.decode(PrayerWidgetCodec.encode(o)))
        assertEquals(setOf(PrayerEvent.FAJR),o.nextEvents())
        assertTrue(o.fa(false));assertEquals(ClockDigits.PERSIAN,o.digitMode(false))
    }
    @Test fun independentCityAndOffsets(){
        val base=PrayerSettings(offsets=mapOf(PrayerEvent.FAJR to 7))
        assertEquals(base,PrayerWidgetOptions().settings(base))
        val s=PrayerWidgetOptions(place=PrayerCities.all.first{it.id=="mashhad"}).settings(base)
        assertNotEquals(base.place,s.place);assertTrue(s.offsets.isEmpty());assertEquals(7,base.offsets[PrayerEvent.FAJR])
    }
    @Test fun responsiveAndBoundaries(){
        val o=PrayerWidgetOptions()
        val small=PrayerWidgetSizing.calculate(110f,90f,o)
        val large=PrayerWidgetSizing.calculate(320f,250f,o)
        assertTrue(small.next);assertTrue(large.detailRows>=small.detailRows)
        assertEquals(3,large.detailRows)
        assertFalse(PrayerWidgetSizing.calculate(200f,180f,o.copy(layout=PrayerWidgetLayout.TABLE)).next)
        val now=Instant.parse("2026-12-07T10:00:00Z")
        val n=now.plusSeconds(60)
        assertEquals(n.plusSeconds(1),PrayerWidgetPolicy.refreshAt(now,PrayerSettings(),n))
        assertEquals(now.atZone(PrayerCities.tehran.zoneId).toLocalDate().plusDays(1).atStartOfDay(PrayerCities.tehran.zoneId).toInstant().plusSeconds(1),PrayerWidgetPolicy.refreshAt(now,PrayerSettings(),null))
    }
    @Test fun portableTemplates(){
        val a=WidgetTemplate("a","Clock",clock=ClockOptions())
        val b=WidgetTemplate("b","Prayer",prayer=PrayerWidgetOptions())
        assertEquals(listOf(a,b),WidgetTemplateCodec.decode(WidgetTemplateCodec.encode(listOf(a,b))))
        assertEquals(listOf(a,b),WidgetTemplateCodec.merge(listOf(a,b),listOf(a.copy(id="other"))))
        assertTrue(WidgetTemplateCodec.decode(JSONArray()).isEmpty())
    }
}
