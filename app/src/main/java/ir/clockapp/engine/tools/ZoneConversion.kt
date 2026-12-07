package ir.clockapp.engine.tools
import java.time.*

enum class ZoneResolution{NORMAL,GAP,OVERLAP}
data class ZoneResult(val instant:Instant,val source:ZonedDateTime,val destination:ZonedDateTime,val resolution:ZoneResolution)
object ZoneConversion{
    fun convert(local:LocalDateTime,source:ZoneId,destination:ZoneId,later:Boolean=false):ZoneResult{
        val offsets=source.rules.getValidOffsets(local)
        val resolution=when(offsets.size){0->ZoneResolution.GAP;1->ZoneResolution.NORMAL;else->ZoneResolution.OVERLAP}
        val z=ZonedDateTime.ofLocal(local,source,if(later)offsets.lastOrNull()else offsets.firstOrNull())
        return ZoneResult(z.toInstant(),z,z.withZoneSameInstant(destination),resolution)
    }
}
