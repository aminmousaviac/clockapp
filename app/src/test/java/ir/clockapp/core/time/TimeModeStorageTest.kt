package ir.clockapp.core.time

import org.junit.Assert.*
import org.junit.Test
import java.time.ZoneId
import java.time.ZoneOffset

class TimeModeStorageTest {
    @Test fun legacyConversionIntentRoundTrip(){
        val change=PendingTimeChange(listOf(LegacyTimeChange(2,1000,2000),LegacyTimeChange(3,3000,4000)))
        assertEquals(change,PendingTimeChange.decode(change.encode()))
        assertEquals(PendingTimeChange(emptyList()),PendingTimeChange.decode("[]"))
    }
    @Test fun duplicateLegacyIdIsRejected(){
        assertThrows(IllegalArgumentException::class.java){
            PendingTimeChange.decode(PendingTimeChange(listOf(LegacyTimeChange(2,1000,2000),LegacyTimeChange(2,2000,3000))).encode())
        }
    }
    @Test fun remoteViewsUseValidFixedOffsetId(){
        assertEquals("GMT+03:30",AppTime.widgetZoneId(ZoneOffset.ofHoursMinutes(3,30)))
        assertEquals("GMT+00:00",AppTime.widgetZoneId(ZoneOffset.UTC))
        assertEquals("Europe/Berlin",AppTime.widgetZoneId(ZoneId.of("Europe/Berlin")))
        assertEquals(12600000,java.util.TimeZone.getTimeZone("GMT+03:30").rawOffset)
    }
}
