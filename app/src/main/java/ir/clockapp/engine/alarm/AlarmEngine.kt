package ir.clockapp.engine.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import ir.clockapp.MainActivity
import ir.clockapp.engine.music.MusicStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.time.ZoneId

/** The only writer of scheduling state. Receivers, activities and service share one process. */
object AlarmEngine {
    private val revisionMutable = MutableStateFlow(0L)
    val revision = revisionMutable.asStateFlow()
    private fun storage(c: Context) = AlarmStorage(c)
    @Synchronized fun state(c: Context): AlarmState = storage(c).read()
    @Synchronized fun label(c: Context, id: Long): String = storage(c).label(id)
    @Synchronized fun events(c: Context): List<AlarmEvent> = storage(c).events()
    fun canSchedule(c: Context): Boolean = Build.VERSION.SDK_INT < 31 ||
        c.getSystemService(AlarmManager::class.java).canScheduleExactAlarms()
    private fun commit(c: Context, state: AlarmState) {
        storage(c).write(state)
        revisionMutable.value++
    }
    private fun occurrence(a: AlarmSpec, kind: AlarmKind): Occurrence? {
        val at = if (kind == AlarmKind.REGULAR) a.nextAt else a.snoozeAt
        return if (at > 0) Occurrence(a.id, kind, at) else null
    }
    private fun pending(c: Context, o: Occurrence, flags: Int): PendingIntent? =
        PendingIntent.getBroadcast(c, 0,
            Intent(c, AlarmReceiver::class.java).setAction(AlarmReceiver.FIRE)
                .setData(Uri.parse("clockapp://alarm/" + o.token)),
            flags or PendingIntent.FLAG_IMMUTABLE)
    private fun schedule(c: Context, o: Occurrence): Boolean {
        if (!canSchedule(c)) return false
        return runCatching {
            val show = PendingIntent.getActivity(c, 0, Intent(c, MainActivity::class.java), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            val actual = maxOf(o.at, System.currentTimeMillis() + 1000)
            c.getSystemService(AlarmManager::class.java).setAlarmClock(
                AlarmManager.AlarmClockInfo(actual, show), pending(c, o, PendingIntent.FLAG_UPDATE_CURRENT)!!)
        }.isSuccess
    }
    private fun cancel(c: Context, o: Occurrence) {
        pending(c, o, PendingIntent.FLAG_NO_CREATE)?.let {
            c.getSystemService(AlarmManager::class.java).cancel(it); it.cancel()
        }
    }
    private fun cancelSlots(c: Context, a: AlarmSpec) = AlarmKind.entries.forEach { k -> occurrence(a, k)?.let { cancel(c, it) } }
    private fun scheduleSlots(c: Context, a: AlarmSpec): Boolean {
        var ok = true
        for (kind in AlarmKind.entries) occurrence(a, kind)?.let { if (!schedule(c, it)) ok = false }
        return ok
    }
    @Synchronized fun save(c: Context, spec: AlarmSpec, label: String,
        playlistId: String? = MusicStore.alarmPlaylist(c, spec.id)): Boolean {
        val s = state(c)
        val old = s.alarms.firstOrNull { it.id == spec.id }
        require(spec.id == 0L || old != null)
        val id = old?.id ?: s.nextId
        val now = System.currentTimeMillis()
        val next = if (spec.enabled) AlarmTimes.next(spec, now, ZoneId.systemDefault()) else 0
        val a = spec.copy(id = id, nextAt = next, snoozeAt = 0, test = false)
        val st = storage(c)
        st.setLabel(id, label)
        if (MusicStore.unlocked(c)) MusicStore.bind(c, id, playlistId)
        commit(c, s.copy(nextId = if (old == null) id + 1 else s.nextId,
            alarms = s.alarms.filterNot { it.id == id } + a, active = s.active.filterNot { it.id == id }))
        old?.let { cancelSlots(c, it) }
        return scheduleSlots(c, a)
    }
    @Synchronized fun delete(c: Context, id: Long) {
        val s = state(c)
        val old = s.alarms.firstOrNull { it.id == id } ?: return
        commit(c, s.copy(alarms = s.alarms.filterNot { it.id == id }, active = s.active.filterNot { it.id == id }))
        cancelSlots(c, old)
        storage(c).deleteLabel(id)
        if (MusicStore.unlocked(c)) runCatching { MusicStore.bind(c, id, null) }
    }
    @Synchronized fun test(c: Context): Boolean {
        if (!canSchedule(c)) return false
        val s = state(c)
        val prior = s.alarms.filter { it.test }
        val id = s.nextId
        val a = AlarmSpec(id = id, nextAt = System.currentTimeMillis() + 15_000, test = true,
            rampSeconds = 0, timeoutMinutes = 1)
        commit(c, s.copy(nextId = id + 1, alarms = s.alarms.filterNot { it.test } + a,
            active = s.active.filterNot { o -> prior.any { it.id == o.id } }))
        prior.forEach { cancelSlots(c, it) }
        return scheduleSlots(c, a)
    }
    /** Reconcile after reboot, permission restoration or clock changes. Boot never starts an FGS. */
    @Synchronized fun reconcile(c: Context, clockChanged: Boolean = false, reboot: Boolean = false): Boolean {
        val s = state(c)
        val now = System.currentTimeMillis()
        val zone = ZoneId.systemDefault()
        val st = storage(c)
        val active = if (reboot) emptyList() else s.active.filter { now - it.claimedAt <= 2 * 60 * 60 * 1000L }
        val updated = s.alarms.mapNotNull { a ->
            if (a.test && (reboot || AlarmTimes.isMissed(a.nextAt, now))) return@mapNotNull null
            var regular = a.nextAt
            var enabled = a.enabled
            var snooze = a.snoozeAt
            // If reboot interrupted a currently sounding alarm, recover only within grace.
            if (reboot) s.active.lastOrNull { it.id == a.id && !AlarmTimes.isMissed(it.at, now) }?.let {
                snooze = now + 2000
            }
            if (AlarmTimes.isMissed(regular, now)) {
                st.event(Occurrence(a.id, AlarmKind.REGULAR, regular), AlarmOutcome.MISSED, now)
                regular = 0
                if (a.days == 0) enabled = false
            }
            if (AlarmTimes.isMissed(snooze, now)) {
                st.event(Occurrence(a.id, AlarmKind.SNOOZE, snooze), AlarmOutcome.MISSED, now)
                snooze = 0
            }
            if (!enabled) regular = 0
            else if (regular == 0L || (clockChanged && a.days != 0 && regular > now))
                regular = AlarmTimes.next(a, now, zone)
            a.copy(enabled = enabled, nextAt = regular, snoozeAt = snooze)
        }
        val result = s.copy(alarms = updated, active = active.filter { o -> updated.any { it.id == o.id } })
        if (result != s) commit(c, result)
        s.alarms.forEach { old ->
            val new = updated.firstOrNull { it.id == old.id }
            for (kind in AlarmKind.entries) {
                val before = occurrence(old, kind)
                if (before != null && before != new?.let { occurrence(it, kind) }) cancel(c, before)
            }
        }
        var ok = true
        updated.forEach { if (!scheduleSlots(c, it)) ok = false }
        return ok
    }
    /** Duplicate, stale and cancelled PendingIntents cannot ring. */
    @Synchronized fun claim(c: Context, o: Occurrence): Boolean {
        val s = state(c)
        val a = s.alarms.firstOrNull { it.id == o.id } ?: return false
        if (occurrence(a, o.kind) != o.copy(claimedAt = 0)) return false
        val now = System.currentTimeMillis()
        if (o.at > now + 2000) { schedule(c, o); return false }
        val late = AlarmTimes.isMissed(o.at, now)
        val next = when (o.kind) {
            AlarmKind.REGULAR -> a.copy(enabled = a.days != 0 && a.enabled,
                nextAt = if (a.days != 0 && a.enabled) AlarmTimes.next(a, now, ZoneId.systemDefault()) else 0)
            AlarmKind.SNOOZE -> a.copy(snoozeAt = 0)
        }
        val active = if (late || s.active.any { it.id == o.id }) s.active else s.active + o.copy(claimedAt = now)
        commit(c, s.copy(alarms = s.alarms.map { if (it.id == a.id) next else it }, active = active))
        if (o.kind == AlarmKind.REGULAR) occurrence(next, AlarmKind.REGULAR)?.let { schedule(c, it) }
        storage(c).event(o, if (late) AlarmOutcome.MISSED else AlarmOutcome.FIRED, now)
        return !late
    }
    @Synchronized fun finish(c: Context, token: String, outcome: AlarmOutcome): Boolean {
        val s = state(c)
        val o = s.active.firstOrNull() ?: return false
        if (o.token != token) return false
        val a = s.alarms.firstOrNull { it.id == o.id } ?: return false
        val now = System.currentTimeMillis()
        val next = if (outcome == AlarmOutcome.SNOOZED && !a.test)
            a.copy(snoozeAt = now + a.snoozeMinutes * 60_000L) else a.copy(snoozeAt = 0)
        val snoozed = occurrence(next, AlarmKind.SNOOZE)
        // Do not silence the currently ringing alarm if snooze cannot be registered.
        if (snoozed != null && !schedule(c, snoozed)) return false
        val remove = a.test
        try {
            commit(c, s.copy(alarms = if (remove) s.alarms.filterNot { it.id == a.id } else s.alarms.map { if (it.id == a.id) next else it },
                active = s.active.drop(1)))
        } catch (e: Exception) {
            snoozed?.let { cancel(c, it) }
            throw e
        }
        occurrence(a, AlarmKind.SNOOZE)?.takeIf { it != snoozed }?.let { cancel(c, it) }
        storage(c).event(o, outcome, now)
        return true
    }
    fun parse(uri: Uri?): Occurrence? = runCatching {
        val data = requireNotNull(uri)
        require(data.scheme == "clockapp" && data.host == "alarm")
        val parts = data.pathSegments
        require(parts.size == 3)
        Occurrence(parts[0].toLong(), AlarmKind.valueOf(parts[1]), parts[2].toLong())
    }.getOrNull()
}
