package ir.clockapp.engine.tools

import java.time.*
import java.util.UUID

data class EventCountdown(val id:String,val title:String,val date:LocalDate,val minute:Int){
    init{require(id.isNotBlank()&&id.length<=100);require(title.isNotBlank()&&title.length<=100);require(date.year in 1900..2200);require(minute in 0..1439)}
    fun target(zone:ZoneId)=date.atStartOfDay().plusMinutes(minute.toLong()).atZone(zone).toInstant()
    companion object{fun create(title:String,date:LocalDate,minute:Int)=EventCountdown(UUID.randomUUID().toString(),title.trim(),date,minute)}
}
data class CountdownRemaining(val days:Long,val hours:Long,val minutes:Long,val passed:Boolean)
data class BedtimeConfig(val enabled:Boolean=false,val minute:Int=22*60+30){
    init{require(minute in 0..1439)}
}
object ExtraTimePolicy{
    /** Upcoming first; among elapsed dates, show the most recent, not the oldest. */
    fun ordered(items:List<EventCountdown>,now:Instant,zone:ZoneId):List<EventCountdown>{
        val (past,future)=items.partition{it.target(zone)<=now}
        return future.sortedBy{it.target(zone)}+past.sortedByDescending{it.target(zone)}
    }
    fun remaining(now:Instant,target:Instant):CountdownRemaining{
        if(now>=target)return CountdownRemaining(0,0,0,true)
        val mins=(Duration.between(now,target).seconds+59)/60
        return CountdownRemaining(mins/1440,mins%1440/60,mins%60,false)
    }
    fun bedtime(date:LocalDate,minute:Int,zone:ZoneId):Instant=date.atStartOfDay().plusMinutes(minute.toLong()).atZone(zone).toInstant()
    fun nextBedtime(now:Instant,config:BedtimeConfig,zone:ZoneId,lastDate:String?):Instant?{
        if(!config.enabled)return null
        val today=now.atZone(zone).toLocalDate()
        return (0L..2L).map{today.plusDays(it)}.firstNotNullOfOrNull{d->
            bedtime(d,config.minute,zone).takeIf{it>now&&d.toString()!=lastDate}
        }
    }
    fun due(now:Instant,planned:Instant)=!now.isBefore(planned)&&Duration.between(planned,now).seconds<=600
}
