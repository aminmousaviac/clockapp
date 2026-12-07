package ir.clockapp.engine.tools
import org.junit.Assert.*
import org.junit.Test
import java.time.*
class TimeToolLibraryTest{
    @Test fun codecs(){
        val p=listOf(TimerPreset("p","Study",1500000L,65,false))
        val r=listOf(StopwatchRecord("r","Run",1234,10000,listOf(3000,6000)))
        assertEquals(p,TimeToolCodec.presets(TimeToolCodec.presets(p)))
        assertEquals(r,TimeToolCodec.records(TimeToolCodec.records(r)))
    }
    @Test fun daylightSavingGapAndOverlap(){
        val berlin=ZoneId.of("Europe/Berlin");val utc=ZoneId.of("UTC")
        val gap=ZoneConversion.convert(LocalDateTime.of(2026,3,29,2,30),berlin,utc)
        assertEquals(ZoneResolution.GAP,gap.resolution);assertEquals(3,gap.source.hour)
        val time=LocalDateTime.of(2026,10,25,2,30)
        val earlier=ZoneConversion.convert(time,berlin,utc)
        val later=ZoneConversion.convert(time,berlin,utc,true)
        assertEquals(ZoneResolution.OVERLAP,earlier.resolution)
        assertEquals(3600L,Duration.between(earlier.instant,later.instant).seconds)
    }
}
