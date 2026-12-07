package ir.clockapp.engine.calendar

import org.junit.Assert.*
import org.junit.Test
import org.json.JSONObject
import java.time.*

class WidgetZonesTest{
    @Test fun legacyDefaultsAndRoundTrip(){
        val legacy=ClockOptionsStore.decode(JSONObject("{}"))
        assertNull(legacy.primaryZone)
        assertNull(legacy.secondaryZone)
        val o=legacy.copy(primaryZone="Asia/Tehran",secondaryZone="America/New_York")
        assertEquals(o,ClockOptionsStore.decode(ClockOptionsStore.encode(o)))
        assertNull(ClockOptionsStore.decode(JSONObject().put("primaryZone","INVALID")).primaryZone)
    }
    @Test fun primaryDatesAndDst(){
        val at=Instant.parse("2026-12-07T21:00:00Z").toEpochMilli()
        assertEquals(LocalDate.of(2026,12,8),WidgetZones.date(at,ZoneId.of("Asia/Tehran")))
        assertEquals(LocalDate.of(2026,12,7),WidgetZones.date(at,ZoneId.of("America/New_York")))
        val summer=Instant.parse("2026-07-01T12:00:00Z").atZone(ZoneId.of("Europe/London"))
        val winter=Instant.parse("2026-12-01T12:00:00Z").atZone(ZoneId.of("Europe/London"))
        assertEquals(13,summer.hour)
        assertEquals(12,winter.hour)
    }
    @Test fun earliestMidnightAndCompactLayout(){
        val at=Instant.parse("2026-12-07T20:00:00Z").toEpochMilli()
        assertEquals(Instant.parse("2026-12-07T20:30:00Z").toEpochMilli(),WidgetZones.nextMidnight(at,listOf(ZoneId.of("Asia/Tehran"),ZoneId.of("UTC"))))
        val o=ClockOptions(primaryZone="Asia/Tehran",secondaryZone="Europe/London")
        assertFalse(WidgetZones.analogAvailable(o,30))
        assertTrue(WidgetZones.analogAvailable(o,31))
        assertFalse(WidgetSizing.calculate(90f,70f,o).showSecondary)
        assertTrue(WidgetSizing.calculate(240f,160f,o).showSecondary)
        assertNull(WidgetZones.secondary(o.copy(secondaryZone="Asia/Tehran")))
    }
}
