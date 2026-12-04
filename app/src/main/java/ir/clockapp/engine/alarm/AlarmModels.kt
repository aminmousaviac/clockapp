package ir.clockapp.engine.alarm

import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZonedDateTime

data class AlarmSpec(
    val id: Long = 0,
    val hour: Int = 6,
    val minute: Int = 30,
    val days: Int = 0, // Monday=bit 0, Sunday=bit 6; zero is one-shot
    val enabled: Boolean = true,
    val volume: Int = 100,
    val rampSeconds: Int = 30,
    val vibrate: Boolean = true,
    val snoozeMinutes: Int = 5,
    val timeoutMinutes: Int = 15,
    val builtInTone: Boolean = false,
    val nextAt: Long = 0,
    val snoozeAt: Long = 0,
    val test: Boolean = false,
    val profileId: String? = null,
    val session: String? = null,
    val offsetMinutes: Int? = null,
    val checkIndex: Int = 0,
    val checkResponseSeconds: Int = 0,
    val timerDurationMs: Long = 0,
    val timerRemainingMs: Long = 0,
    val timerEndElapsed: Long = 0,
    val timerBoot: Int = -1
) {
    init {
        require(hour in 0..23 && minute in 0..59 && days in 0..127)
        require(volume in 1..100 && rampSeconds in 0..120)
        require(timerDurationMs in 0..359_999_000L && timerRemainingMs in 0..timerDurationMs)
        require(snoozeMinutes in 1..30 && timeoutMinutes in 1..120)
    }
}
enum class AlarmKind { REGULAR, SNOOZE }
data class Occurrence(val id: Long, val kind: AlarmKind, val at: Long, val claimedAt: Long = 0, val promptAt: Long = 0, val promptElapsed:Long=0, val promptBoot:Int=-1) {
    val token get() = "$id/${kind.name}/$at"
}
data class AlarmState(val nextId: Long = 1, val alarms: List<AlarmSpec> = emptyList(), val active: List<Occurrence> = emptyList(), val skips:Map<String,Int> = emptyMap(), val closedSessions:Set<String> = emptySet())
enum class AlarmOutcome { FIRED, DISMISSED, SNOOZED, MISSED, TIMED_OUT, CANCELLED, COALESCED, AWAKE_CONFIRMED, CHECK_MISSED, SKIPPED, EMERGENCY_STOPPED }
data class AlarmEvent(val id: Long, val scheduledAt: Long, val recordedAt: Long, val outcome: AlarmOutcome,
    val profileId:String?=null,val session:String?=null,val checkIndex:Int=0,val timer:Boolean=false,val test:Boolean=false,val kind:AlarmKind?=null)
object AlarmTimes {
    const val GRACE_MS = 10 * 60 * 1000L
    fun next(spec: AlarmSpec, now: Long, zone: ZoneId): Long {
        val date = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
        for (offset in 0..7) {
            val day = date.plusDays(offset.toLong())
            if (spec.days != 0 && (spec.days and (1 shl (day.dayOfWeek.value - 1))) == 0) continue
            // A gap moves forward by the DST gap. An overlap uses the earlier offset once.
            val time = LocalDateTime.of(day, java.time.LocalTime.of(spec.hour, spec.minute))
            val candidate = ZonedDateTime.ofLocal(time, zone, null).toInstant().toEpochMilli()
            if (candidate > now) return candidate
        }
        error("No next occurrence")
    }
    fun isMissed(at: Long, now: Long) = at > 0 && now - at > GRACE_MS
}
