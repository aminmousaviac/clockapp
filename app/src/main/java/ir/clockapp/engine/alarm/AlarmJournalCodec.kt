package ir.clockapp.engine.alarm

import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

/** The v1 journal format is unchanged. Decode the whole snapshot before using any of it. */
internal object AlarmJournalCodec {
    fun decode(raw: String): AlarmState {
        val obj = JSONObject(raw)
        val alarms = obj.getJSONArray("alarms")
        val active = obj.getJSONArray("active")
        val state = AlarmState(obj.getLong("nextId"),
            List(alarms.length()) { i -> alarms.getJSONObject(i).let { j ->
                AlarmSpec(j.getLong("id"), j.getInt("hour"), j.getInt("minute"), j.getInt("days"),
                    j.getBoolean("enabled"), j.getInt("volume"), j.getInt("ramp"), j.getBoolean("vibrate"),
                    j.getInt("snooze"), j.getInt("timeout"), j.getBoolean("builtIn"),
                    j.getLong("next"), j.getLong("snoozeAt"), j.optBoolean("test"),
                    j.optString("profile").takeIf { it.isNotBlank() }, j.optString("session").takeIf { it.isNotBlank() },
                    if (j.isNull("offset")) null else j.getInt("offset"), j.optInt("checkIndex"), j.optInt("checkResponse"),j.optLong("timerDuration"),j.optLong("timerRemaining"),j.optLong("timerEndElapsed"),j.optInt("timerBoot",-1))
            } },
            List(active.length()) { i -> active.getJSONObject(i).let { j ->
                Occurrence(j.getLong("id"), AlarmKind.valueOf(j.getString("kind")), j.getLong("at"), j.getLong("claimed"),j.optLong("promptAt"),j.optLong("promptElapsed"),j.optInt("promptBoot",-1))
            } },obj.optJSONObject("skips")?.let{j->j.keys().asSequence().associateWith{j.getInt(it)}}?:emptyMap(),obj.optJSONArray("closedSessions")?.let{a->(0 until a.length()).map{a.getString(it)}.toSet()}?:emptySet())
        validate(state)
        return state
    }
    fun encode(state: AlarmState): String {
        validate(state)
        val alarms = JSONArray()
        state.alarms.forEach { a -> alarms.put(JSONObject().put("id", a.id).put("hour", a.hour).put("minute", a.minute)
            .put("days", a.days).put("enabled", a.enabled).put("volume", a.volume).put("ramp", a.rampSeconds)
            .put("vibrate", a.vibrate).put("snooze", a.snoozeMinutes).put("timeout", a.timeoutMinutes)
            .put("builtIn", a.builtInTone).put("next", a.nextAt).put("snoozeAt", a.snoozeAt).put("test", a.test)
            .put("profile", a.profileId ?: "").put("session", a.session ?: "").put("offset", a.offsetMinutes ?: JSONObject.NULL)
            .put("checkIndex", a.checkIndex).put("checkResponse", a.checkResponseSeconds)
            .put("timerDuration",a.timerDurationMs).put("timerRemaining",a.timerRemainingMs).put("timerEndElapsed",a.timerEndElapsed).put("timerBoot",a.timerBoot)) }
        val active = JSONArray()
        state.active.forEach { o -> active.put(JSONObject().put("id", o.id).put("kind", o.kind.name).put("at", o.at).put("claimed", o.claimedAt).put("promptAt",o.promptAt).put("promptElapsed",o.promptElapsed).put("promptBoot",o.promptBoot)) }
        return JSONObject().put("nextId", state.nextId).put("alarms", alarms).put("active", active).put("skips",JSONObject(state.skips)).put("closedSessions",JSONArray(state.closedSessions.toList())).toString()
    }

    private fun validate(state: AlarmState) {
        val ids = state.alarms.map { it.id }.toSet()
        require(state.nextId > 0 && state.alarms.all { it.id > 0 && it.id < state.nextId })
        require(ids.size == state.alarms.size) { "Duplicate alarm ID" }
        require(state.active.all { it.id in ids }) { "Active occurrence without alarm" }
        require(state.active.map { it.token }.distinct().size == state.active.size) { "Duplicate active occurrence" }
        require(state.skips.values.all { it >= 0 })
        state.alarms.filter { it.profileId != null }.forEach {
            LocalDate.parse(requireNotNull(it.session).substringAfterLast('/'))
        }
    }

    enum class Source { PRIMARY, MIRROR, EMPTY }
    data class Selection(val state: AlarmState, val raw: String?, val source: Source)

    private fun valid(raw: String?): AlarmState? = if (raw == null) null else try {
        decode(raw)
    } catch (_: Exception) {
        null
    }

    /** Do not recover a mirror invalidated before a write, or confuse corruption with first install. */
    fun recover(primary: String?, mirror: String?, mirrorReady: Boolean = true): Selection {
        valid(primary)?.let { return Selection(it, primary, Source.PRIMARY) }
        if (mirrorReady) valid(mirror)?.let { return Selection(it, mirror, Source.MIRROR) }
        if (primary == null && mirror == null && mirrorReady) return Selection(AlarmState(), null, Source.EMPTY)
        throw AlarmJournalUnavailableException()
    }
}

internal class AlarmJournalUnavailableException :
    IllegalStateException("Alarm journal is unreadable; stored snapshots were preserved")
