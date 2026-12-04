package ir.clockapp.engine.alarm

import android.content.Context
import android.os.UserManager
import org.json.JSONArray
import org.json.JSONObject

/**
 * Single authoritative scheduling journal in device-protected storage. No user labels or audio
 * paths here; those stay in credential-protected storage. All writes are serialized by AlarmEngine.
 */
internal class AlarmStorage(context: Context) {
    private val app = context.applicationContext
    private val dp = app.createDeviceProtectedStorageContext().getSharedPreferences("alarm_journal_v1", Context.MODE_PRIVATE)
    private fun unlocked() = app.getSystemService(UserManager::class.java).isUserUnlocked
    private fun privatePrefs() = app.getSharedPreferences("alarm_private_v1", Context.MODE_PRIVATE)
    fun read(): AlarmState {
        val raw = dp.getString("state", null) ?: return AlarmState()
        val obj = JSONObject(raw)
        val alarms = obj.getJSONArray("alarms")
        val active = obj.getJSONArray("active")
        return AlarmState(obj.getLong("nextId"),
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
    }
    fun write(state: AlarmState) {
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
        check(dp.edit().putString("state", JSONObject().put("nextId", state.nextId).put("alarms", alarms).put("active", active).put("skips",JSONObject(state.skips)).put("closedSessions",JSONArray(state.closedSessions.toList())).toString()).commit()) {
            "Alarm schedule could not be saved"
        }
    }
    fun label(id: Long): String = if (unlocked()) privatePrefs().getString("label_$id", "") ?: "" else ""
    fun setLabel(id: Long, label: String) {
        if (unlocked()) check(privatePrefs().edit().putString("label_$id", label.take(100)).commit())
    }
    fun deleteLabel(id: Long) {
        if (unlocked()) privatePrefs().edit().remove("label_$id").apply()
    }
    // Private event history is intentionally not written before first unlock.
    fun event(o: Occurrence, outcome: AlarmOutcome, now: Long, spec:AlarmSpec?=null) {
        if (!unlocked()) return
        runCatching {
            val prefs = privatePrefs()
            val old = JSONArray(prefs.getString("events", "[]"))
            val result = JSONArray()
            for (i in maxOf(0, old.length() - 1999) until old.length()) result.put(old.getJSONObject(i))
            result.put(JSONObject().put("id", o.id).put("scheduledAt", o.at).put("recordedAt", now).put("outcome", outcome.name).put("profile",spec?.profileId?:"").put("session",spec?.session?:"").put("checkIndex",spec?.checkIndex?:0).put("timer",(spec?.timerDurationMs?:0)>0).put("test",spec?.test?:false).put("kind",o.kind.name))
            prefs.edit().putString("events", result.toString()).apply()
            ir.clockapp.engine.insights.InsightUpdates.changed()
        }
    }
    fun events(): List<AlarmEvent> {
        if (!unlocked()) return emptyList()
        val a = JSONArray(privatePrefs().getString("events", "[]"))
        return List(a.length()) { i -> a.getJSONObject(i).let { j -> AlarmEvent(j.getLong("id"), j.getLong("scheduledAt"), j.getLong("recordedAt"), AlarmOutcome.valueOf(j.getString("outcome")),j.optString("profile").takeIf{it.isNotBlank()},j.optString("session").takeIf{it.isNotBlank()},j.optInt("checkIndex"),j.optBoolean("timer"),j.optBoolean("test"),j.optString("kind").takeIf{it.isNotBlank()}?.let{AlarmKind.valueOf(it)}) } }
    }
}
