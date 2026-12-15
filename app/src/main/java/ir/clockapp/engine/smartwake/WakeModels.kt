package ir.clockapp.engine.smartwake

import ir.clockapp.engine.alarm.AlarmSpec
import ir.clockapp.core.time.AppTime
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

data class WakeWindow(val before: Int = 15, val after: Int = 15, val count: Int = 7,
    val minGap: Int = 2, val maxGap: Int = 5, val manualBefore: Int? = null,
    val varyDaily: Boolean = true, val hideSecondary: Boolean = false) {
    init {
        require(before in 0..180 && after in 0..180 && count in 1..30)
        require(minGap in 1..60 && maxGap in minGap..60)
        require(manualBefore == null || manualBefore in 0 until count)
    }
}
data class WakeCheckConfig(val count: Int = 0, val delayMinutes: Int = 5, val responseSeconds: Int = 60) {
    init { require(count in 0..5 && delayMinutes in 1..60 && responseSeconds in 15..300) }
}
data class WakeOverride(val date: LocalDate, val skip: Boolean = false, val hour: Int? = null, val minute: Int? = null) {
    init { require((hour == null) == (minute == null)); require(hour == null || (hour in 0..23 && minute!! in 0..59)) }
}
data class WakeProfile(val id: String, val title: String, val icon: String = "work", val color: Int = 0xFF7861C7.toInt(),
    val alarm: AlarmSpec = AlarmSpec(days = 31), val window: WakeWindow = WakeWindow(),
    val checks: WakeCheckConfig = WakeCheckConfig(), val playlistId: String? = null,
    val pausedUntil: LocalDate? = null, val exceptions: List<WakeOverride> = emptyList(),
    val seed: Int = Random.nextInt(), val groupId:String?=id, val groupName:String=title,
    val onceDate:LocalDate?=null, val generation:String="", val skipLimit:Int=3, val legacyAlarmId:Long?=null,val dateLocked:Boolean=false,val holidayRule:HolidayRule=HolidayRule(),val prayerRule:PrayerWakeRule?=null,val greeting:ir.clockapp.engine.ring.RingGreeting?=null) {
    init {
        require(id.isNotBlank() && title.isNotBlank())
        require(alarm.days in 0..127 && skipLimit in 0..10)
        require(!dateLocked||(alarm.days==0&&onceDate!=null))
        require(prayerRule==null||alarm.days!=0)
        require(groupId==null || groupId.isNotBlank())
        require(exceptions.map { it.date }.distinct().size == exceptions.size)
    }
    fun session(date:LocalDate)=if(alarm.days==0) "$id/$generation/$date" else "$id/$date"
    fun scheduleZone(device:ZoneId,year:Int=LocalDate.now(device).year)=prayerRule?.settings?.place?.let{AppTime.namedZone(it.zoneId,year)}?:device
    /** Weekdays, exceptions and pauses use the schedule's local target date. */
    fun targetInstant(date:LocalDate,device:ZoneId):java.time.Instant?{
        if(alarm.days==0&&date!=onceDate)return null
        if(!alarm.enabled||pausedUntil?.let{date<=it}==true)return null
        val override=exceptions.firstOrNull{it.date==date}
        if(override?.skip==true)return null
        if(alarm.days!=0&&override==null&&(alarm.days and (1 shl(date.dayOfWeek.value-1)))==0)return null
        val zone=scheduleZone(device,date.year)
        if(override?.hour!=null)return date.atTime(override.hour,requireNotNull(override.minute)).atZone(zone).toInstant()
        if(override==null&&holidayRule.applies(date)){
            when(holidayRule.behavior){
                HolidayBehavior.SKIP->return null
                HolidayBehavior.ALTERNATE->return date.atTime(holidayRule.minuteOfDay/60,holidayRule.minuteOfDay%60).atZone(zone).toInstant()
                HolidayBehavior.NORMAL->Unit
            }
        }
        if(prayerRule!=null)return prayerRule.instant(date)
        return date.atTime(alarm.hour,alarm.minute).atZone(zone).toInstant()
    }
    fun target(date:LocalDate):LocalTime?=targetInstant(date,AppTime.localZone(date.year))?.atZone(scheduleZone(AppTime.localZone(date.year),date.year))?.toLocalTime()

}
data class WakePlan(val offsets: List<Int>, val beforeCount: Int, val afterCount: Int)
data class PlannedWake(val at: Long, val offset: Int)
object WakePlanner {
    /** Balance count proportionally, then maximize coverage subject to feasible gaps. */
    fun plan(w: WakeWindow, random: Random): WakePlan? {
        val n = w.count - 1
        val candidates = (0..n).filter { l ->
            val r = n - l
            l * w.minGap <= w.before && r * w.minGap <= w.after &&
                (w.manualBefore == null || l == w.manualBefore)
        }
        if (candidates.isEmpty()) return null
        val ideal = if (w.before + w.after == 0) 0.0 else n.toDouble() * w.before / (w.before + w.after)
        // Prefer coverage on both sides when feasible. Explicit split overrides this preference.
        val balanced = candidates.filter { l ->
            (w.before < w.minGap || l > 0) && (w.after < w.minGap || n-l > 0)
        }.ifEmpty { candidates }
        val l = balanced.minWithOrNull(compareBy<Int> { abs(it-ideal) }
            .thenByDescending { min(w.before,it*w.maxGap)+min(w.after,(n-it)*w.maxGap) })!!
        val r = n-l
        fun side(k:Int, limit:Int): List<Int> {
            if(k==0)return emptyList()
            val lower=k*w.minGap
            val upper=min(limit,k*w.maxGap)
            // Reach at least 85% of feasible span, with random slack and random gap order.
            val low=max(lower, (upper*85+99)/100)
            var remaining=if(low==upper)upper else random.nextInt(low,upper+1)
            var sum=0
            return List(k){ i ->
                val rest=k-i-1
                val a=max(w.minGap,remaining-rest*w.maxGap)
                val b=min(w.maxGap,remaining-rest*w.minGap)
                val gap=if(a==b)a else random.nextInt(a,b+1)
                remaining-=gap;sum+=gap;sum
            }
        }
        return WakePlan((side(l,w.before).map{-it}+0+side(r,w.after)).sorted(),l,r)
    }
    fun offsets(profile:WakeProfile,date:LocalDate):WakePlan? =
        plan(profile.window,Random(profile.seed.toLong() xor if(profile.window.varyDaily)date.toEpochDay() else 0L))
    fun occurrences(profile:WakeProfile,date:LocalDate,zone:ZoneId):List<PlannedWake> {
        val target=profile.targetInstant(date,zone)?:return emptyList()
        val offsets=offsets(profile,date)?.offsets?:return emptyList()
        val center=target.toEpochMilli()
        // Relative offsets use elapsed minutes, preserving gaps across DST and midnight.
        return offsets.map{PlannedWake(center+it*60_000L,it)}
    }
}

/** Confirmation is user-reported, not a medical measure of wakefulness. */
data class WakeEvent(val profileId:String,val title:String,val session:String,val checkIndex:Int,val outcome:String,val at:Long,val targetAt:Long)
