package ir.clockapp.engine.alarm

import android.content.Context
import android.os.UserManager
import android.content.SharedPreferences
import android.util.Log
import org.json.JSONArray
import org.json.JSONObject

/**
 * Single authoritative scheduling journal in device-protected storage. No user labels or audio
 * paths here; those stay in credential-protected storage. All writes are serialized by AlarmEngine.
 */
internal class AlarmStorage(context: Context) {
    private val app = context.applicationContext
    private val dp = app.createDeviceProtectedStorageContext().getSharedPreferences("alarm_journal_v1", Context.MODE_PRIVATE)
    // Separate device-protected file, with an explicit validity marker.
    private val mirror = app.createDeviceProtectedStorageContext().getSharedPreferences("alarm_journal_mirror_v1", Context.MODE_PRIVATE)
    private fun unlocked() = app.getSystemService(UserManager::class.java).isUserUnlocked
    private fun privatePrefs() = app.getSharedPreferences("alarm_private_v1", Context.MODE_PRIVATE)
    private fun raw(prefs: SharedPreferences): String? =
        try { prefs.getString("state", null) } catch (_: ClassCastException) { "" }

    private fun mirrorReady(backup: String?): Boolean =
        if (!mirror.contains("ready") && backup == null) true
        else try { mirror.getBoolean("ready", false) } catch (_: ClassCastException) { false }

    private fun persist(prefs: SharedPreferences, value: String): Boolean =
        prefs.edit().putString("state", value).commit()

    private fun refreshMirror(value: String) {
        if (!mirror.edit().putString("state", value).putBoolean("ready", true).commit()) {
            // A failed commit may still have changed SharedPreferences' in-memory map.
            mirror.edit().putBoolean("ready", false).commit()
            Log.w("AlarmJournal", "Mirror refresh failed")
        }
    }

    fun read(): AlarmState = readInternal(false)

    private fun readInternal(requireDurablePrimary:Boolean):AlarmState {
        val primary = raw(dp)
        val backup = raw(mirror)
        val ready = mirrorReady(backup)
        val selected = try {
            AlarmJournalCodec.recover(primary, backup, ready)
        } catch (e: AlarmJournalUnavailableException) {
            Log.e("AlarmJournal", "No readable current alarm snapshot; refusing empty replacement")
            throw e
        }
        when (selected.source) {
            AlarmJournalCodec.Source.PRIMARY -> {
                val value = requireNotNull(selected.raw)
                if (!ready || backup != value) refreshMirror(value)
            }
            AlarmJournalCodec.Source.MIRROR -> {
                Log.w("AlarmJournal", "Recovering alarm journal from validated mirror")
                if (!persist(dp, requireNotNull(selected.raw))) {
                    Log.e("AlarmJournal", "Primary repair failed; mirror retained")
                    if(requireDurablePrimary)throw AlarmJournalUnavailableException()
                }
            }
            AlarmJournalCodec.Source.EMPTY -> Unit
        }
        return selected.state
    }

    fun write(state: AlarmState) {
        val value = AlarmJournalCodec.encode(state)
        // Do not overwrite an unreadable journal even if a caller supplies a new state.
        readInternal(true)
        val previous = raw(dp)
        // Invalidate the mirror durably BEFORE changing primary. An interrupted write must
        // not let an older mirror replay a previously consumed/deleted occurrence.
        check(mirror.edit().putBoolean("ready", false).commit()) {
            "Alarm mirror could not be invalidated; primary not changed"
        }
        if (!persist(dp, value)) {
            // SharedPreferences can change its in-memory map before a failed disk commit.
            // Best-effort restore the previous primary; keep the mirror invalid.
            val editor = dp.edit()
            if (previous == null) editor.remove("state") else editor.putString("state", previous)
            if (!editor.commit()) Log.e("AlarmJournal", "Primary rollback could not be persisted")
            error("Alarm schedule could not be saved")
        }
        // Primary is committed. A failed redundant write must not cause callers to cancel
        // a committed alarm; the mirror remains invalid until a successful refresh.
        refreshMirror(value)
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
