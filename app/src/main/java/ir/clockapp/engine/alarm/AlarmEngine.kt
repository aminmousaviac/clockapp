package ir.clockapp.engine.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.SystemClock
import ir.clockapp.engine.tools.TimerMath
import ir.clockapp.MainActivity
import ir.clockapp.engine.music.MusicStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.time.ZoneId
import java.time.LocalDate
import java.time.Instant
import ir.clockapp.core.time.*
import ir.clockapp.engine.smartwake.*
import ir.clockapp.engine.challenge.*
import ir.clockapp.engine.ring.*

/** The only writer of scheduling state. Receivers, activities and service share one process. */
object AlarmEngine {
    private val revisionMutable = MutableStateFlow(0L)
    val revision = revisionMutable.asStateFlow()
    private fun storage(c: Context) = AlarmStorage(c)
    private var recoveringProfile = false
    private fun recoverProfile(c:Context):Boolean? {
        if(recoveringProfile || !ProfileTransaction.hasPending(c))return null
        recoveringProfile=true
        try {
            return ProfileTransaction.recover(c,applyJournal={change->
                val old=storage(c).read()
                val next=change.discardOldSlots(old)
                if(next!=old){
                    commit(c,next)
                    old.alarms.filter{a->next.alarms.none{it.id==a.id}}.forEach{cancelSlots(c,it)}
                }
            },reconcile={reconcile(c)})
        }finally{recoveringProfile=false}
    }
    @Synchronized fun state(c: Context): AlarmState {
        recoverProfile(c)
        return storage(c).read()
    }
    @Synchronized fun label(c: Context, id: Long): String {
        val item=state(c).alarms.firstOrNull { it.id==id }
        if(item?.timerDurationMs?.let{it>0}==true)return storage(c).label(id).ifBlank{"Timer"}
        val profile = item?.profileId
        return if (profile == null) storage(c).label(id) else WakeStore.profiles(c).firstOrNull { it.id == profile }?.title ?: "Wake-up"
    }
    @Synchronized fun playlist(c: Context, a: AlarmSpec): String? =
        if (a.profileId == null) MusicStore.alarmPlaylist(c, a.id) else WakeStore.profiles(c).firstOrNull { it.id == a.profileId }?.playlistId
    @Synchronized fun profiles(c: Context):List<WakeProfile> {
        recoverProfile(c)
        return WakeStore.profiles(c)
    }
    @Synchronized fun events(c: Context): List<AlarmEvent> = storage(c).events()
    fun canSchedule(c: Context): Boolean = Build.VERSION.SDK_INT < 31 ||
        c.getSystemService(AlarmManager::class.java).canScheduleExactAlarms()
    private fun commit(c: Context, state: AlarmState) {
        storage(c).write(state)
        revisionMutable.value++
        ir.clockapp.feature.widget.WidgetRefresh.request(c)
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
    private fun schedule(c: Context, o: Occurrence, spec:AlarmSpec?=null): Boolean {
        if (!canSchedule(c)) return false
        return runCatching {
            val show = PendingIntent.getActivity(c, 0, Intent(c, MainActivity::class.java), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            val actual = maxOf(o.at, System.currentTimeMillis() + 1000)
            val am=c.getSystemService(AlarmManager::class.java)
            val timer=spec?.takeIf{it.id==o.id&&it.timerDurationMs>0&&it.nextAt==o.at}
            val pi=pending(c,o,PendingIntent.FLAG_UPDATE_CURRENT)!!
            if(timer!=null&&timer.timerEndElapsed>0)
                am.setExactAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP,maxOf(timer.timerEndElapsed,SystemClock.elapsedRealtime()+100),pi)
            else am.setAlarmClock(AlarmManager.AlarmClockInfo(actual,show),pi)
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
        for (kind in AlarmKind.entries) occurrence(a, kind)?.let { if (!schedule(c, it,a)) ok = false }
        return ok
    }
    @Synchronized fun save(c: Context, spec: AlarmSpec, label: String,
        playlistId: String? = MusicStore.alarmPlaylist(c, spec.id),
        challenge:ChallengeConfig = ChallengeStore.config(c,"a_${spec.id}")): Boolean {
        val s = state(c)
        val old = s.alarms.firstOrNull { it.id == spec.id }
        require(spec.profileId == null && spec.timerDurationMs==0L && (spec.id == 0L || old?.profileId == null && old != null && old.timerDurationMs==0L))
        val id = old?.id ?: s.nextId
        val now = System.currentTimeMillis()
        val next = if (spec.enabled) AlarmTimes.next(spec, now, AppTime.localZone()) else 0
        val a = spec.copy(id = id, nextAt = next, snoozeAt = 0, test = false)
        val st = storage(c)
        st.setLabel(id, label)
        if (MusicStore.unlocked(c)) { MusicStore.bind(c, id, playlistId); ChallengeStore.save(c,"a_$id",challenge) }
        commit(c, s.copy(nextId = if (old == null) id + 1 else s.nextId,
            alarms = s.alarms.filterNot { it.id == id } + a, active = s.active.filterNot { it.id == id }))
        old?.let { cancelSlots(c, it) }
        return scheduleSlots(c, a)
    }
    @Synchronized fun importDisabledAlarm(c:Context,spec:AlarmSpec,label:String,playlist:String?,challenge:ChallengeConfig):Long{
        val id=state(c).nextId
        check(save(c,spec.copy(id=0,enabled=false),label,playlist,challenge))
        return id
    }
    @Synchronized fun delete(c: Context, id: Long) {
        val s = state(c)
        val old = s.alarms.firstOrNull { it.id == id } ?: return
        require(old.profileId == null && old.timerDurationMs==0L)
        commit(c, s.copy(alarms = s.alarms.filterNot { it.id == id }, active = s.active.filterNot { it.id == id }))
        cancelSlots(c, old)
        storage(c).deleteLabel(id)
        runCatching{ir.clockapp.engine.ring.RingAppearanceStore.removeOverride(c,ir.clockapp.engine.ring.RingAppearanceStore.alarm("legacy-"+id))}
        ChallengeStore.remove(c,"a_$id")
        if (MusicStore.unlocked(c)) runCatching { MusicStore.bind(c, id, null) }
    }
    @Synchronized fun test(c: Context,wakeCheck:Boolean=false): Boolean {
        if (!canSchedule(c)) return false
        val s = state(c)
        val prior = s.alarms.filter { it.test }
        val id = s.nextId
        val a = AlarmSpec(id = id, nextAt = System.currentTimeMillis() + 15_000, test = true,
            rampSeconds = 0, timeoutMinutes = 1, checkIndex=if(wakeCheck)1 else 0,checkResponseSeconds=if(wakeCheck)30 else 0)
        commit(c, s.copy(nextId = id + 1, alarms = s.alarms.filterNot { it.test } + a,
            active = s.active.filterNot { o -> prior.any { it.id == o.id } }))
        prior.forEach { cancelSlots(c, it) }
        return scheduleSlots(c, a)
    }
    /** Explicitly confirmed mode switch. Persist an idempotent civil-time conversion before reconciliation. */
    @Synchronized fun changeTimeMode(c:Context,mode:IranTimeMode):Boolean {
        val s=state(c)
        require(s.active.isEmpty()){"Stop the active alarm before changing time policy"}
        if(TimeModeStore.pending(c)!=null && !reconcile(c))return false
        if(AppTime.mode()==mode)return reconcile(c)
        val now=System.currentTimeMillis()
        val current=state(c)
        val device=ZoneId.systemDefault()
        val legacy=current.alarms.filter{it.profileId==null&&!it.test&&it.timerDurationMs==0L&&it.days==0&&it.enabled&&it.nextAt>now}.map{a->
            val date=Instant.ofEpochMilli(a.nextAt).atZone(AppTime.localZone(Instant.ofEpochMilli(a.nextAt))).toLocalDate()
            val target=date.atTime(a.hour,a.minute).atZone(IranTimePolicy.localZone(device,mode,date.year)).toInstant().toEpochMilli()
            LegacyTimeChange(a.id,a.nextAt,target)
        }
        TimeModeStore.begin(c,mode,PendingTimeChange(legacy))
        return reconcile(c)
    }

    /** Reconcile after reboot, permission restoration or clock changes. Boot never starts an FGS. */
    @Synchronized fun reconcile(c: Context, clockChanged: Boolean = false, reboot: Boolean = false): Boolean {
        val s = state(c)
        val now = System.currentTimeMillis()
        val zone = AppTime.localZone(Instant.ofEpochMilli(now))
        val pendingTime=TimeModeStore.pending(c)
        val civilChanged=clockChanged||pendingTime!=null
        val st = storage(c)
        val active = if (reboot) emptyList() else s.active.filter { now - it.claimedAt <= 3 * 60 * 60 * 1000L }
        val updated = s.alarms.mapNotNull { a ->
            if(a.timerDurationMs>0){
                if(a.nextAt<=0L){
                    if(reboot&&s.active.any{it.id==a.id&&!AlarmTimes.isMissed(it.at,now)})
                        return@mapNotNull a.copy(enabled=true,nextAt=now+1000,timerEndElapsed=SystemClock.elapsedRealtime()+1000,timerBoot=TimerMath.boot(c))
                    return@mapNotNull a
                }
                val same=!reboot&&(a.timerBoot==-1||a.timerBoot==TimerMath.boot(c))
                val elapsed=SystemClock.elapsedRealtime()
                val remaining=if(same)a.timerEndElapsed-elapsed else (a.nextAt-now).coerceAtMost(a.timerDurationMs)
                if(remaining < -AlarmTimes.GRACE_MS){
                    st.event(Occurrence(a.id,AlarmKind.REGULAR,a.nextAt),AlarmOutcome.MISSED,now,a)
                    return@mapNotNull a.copy(enabled=false,nextAt=0,timerRemainingMs=0,timerEndElapsed=0)
                }
                val end=if(same)a.timerEndElapsed else elapsed+maxOf(remaining,1000L)
                val wall=if(!same||clockChanged) now+maxOf(remaining,1000L) else a.nextAt
                return@mapNotNull a.copy(nextAt=wall,timerEndElapsed=end,timerBoot=TimerMath.boot(c))
            }
            if (a.test && (reboot || AlarmTimes.isMissed(a.nextAt, now))) return@mapNotNull null
            var regular = a.nextAt
            var enabled = a.enabled
            var snooze = a.snoozeAt
            var checkResponse=a.checkResponseSeconds
            // Match the exact old slot so a retry never shifts the same one-shot twice.
            if(a.profileId==null&&!a.test&&a.days==0&&enabled){
                pendingTime?.legacy?.firstOrNull{it.id==a.id&&it.oldAt==regular}?.let{change->
                    regular=change.newAt
                    if(regular<=now){st.event(Occurrence(a.id,AlarmKind.REGULAR,regular),AlarmOutcome.MISSED,now,a);regular=0;enabled=false}
                }
            }
            // If reboot interrupted a currently sounding alarm, recover only within grace.
            if (reboot) s.active.lastOrNull { it.id == a.id && !AlarmTimes.isMissed(it.at, now) }?.let {
                snooze = now + 2000
                if(a.checkIndex>0&&it.promptAt>0)checkResponse=((WakePromptPolicy.remainingMs(it.promptAt,a.checkResponseSeconds,now)+999)/1000).toInt()
            }
            if (AlarmTimes.isMissed(regular, now)) {
                st.event(Occurrence(a.id, AlarmKind.REGULAR, regular), AlarmOutcome.MISSED, now, a)
                regular = 0
                if (a.days == 0) enabled = false
            }
            if (AlarmTimes.isMissed(snooze, now)) {
                st.event(Occurrence(a.id, AlarmKind.SNOOZE, snooze), AlarmOutcome.MISSED, now, a)
                snooze = 0
            }
            if (a.profileId != null) {
                if (a.checkIndex == 0 && civilChanged && regular > now) {
                    val profile = WakeStore.profiles(c).firstOrNull { it.id == a.profileId }
                    val date = LocalDate.parse(requireNotNull(a.session).substringAfterLast('/'))
                    val plan = profile?.let { WakePlanner.occurrences(it,date,zone) }.orEmpty()
                    regular = plan.firstOrNull { it.offset == a.offsetMinutes }?.at?.takeIf { it > now } ?: 0L
                    enabled = regular > 0
                }
                // A consumed profile slot must never turn into a standalone repeating alarm.
                if (regular == 0L) enabled = false
                return@mapNotNull a.copy(enabled=enabled,nextAt=regular,snoozeAt=snooze,checkResponseSeconds=checkResponse)
            }
            if (!enabled) regular = 0
            else if (regular == 0L || (civilChanged && a.days != 0 && regular > now))
                regular = AlarmTimes.next(a, now, zone)
            a.copy(enabled = enabled, nextAt = regular, snoozeAt = snooze)
        }
        val migrated=WakeStore.profiles(c).mapNotNull{it.legacyAlarmId}.toSet()
        val retained=updated.filterNot{it.id in migrated && it.profileId==null}
        val planned = fillProfiles(c,s.copy(alarms=retained,active=active.filter { o -> retained.any { it.id==o.id } }),now,zone)
        val result = planned
        if (result != s) commit(c, result)
        s.alarms.forEach { old ->
            val new = result.alarms.firstOrNull { it.id == old.id }
            for (kind in AlarmKind.entries) {
                val before = occurrence(old, kind)
                if (before != null && before != new?.let { occurrence(it, kind) }) cancel(c, before)
            }
        }
        var ok = true
        result.alarms.forEach { if (!scheduleSlots(c, it)) ok = false }
        if(pendingTime!=null&&ok&&!TimeModeStore.complete(c))ok=false
        return ok
    }
    /** Duplicate, stale and cancelled PendingIntents cannot ring. */
    @Synchronized fun claim(c: Context, o: Occurrence): Boolean {
        val s = state(c)
        val a = s.alarms.firstOrNull { it.id == o.id } ?: return false
        if (occurrence(a, o.kind) != o.copy(claimedAt = 0,promptAt=0,promptElapsed=0,promptBoot=-1)) return false
        val now = System.currentTimeMillis()
        val timer=a.timerDurationMs>0
        val elapsed=SystemClock.elapsedRealtime()
        if (if(timer) a.timerEndElapsed>elapsed+100 else o.at > now + 2000) { schedule(c, o,a); return false }
        val late = if(timer)elapsed-a.timerEndElapsed>AlarmTimes.GRACE_MS else AlarmTimes.isMissed(o.at, now)
        val next = when (o.kind) {
            AlarmKind.REGULAR -> a.copy(enabled = a.days != 0 && a.enabled,
                nextAt = if (a.days != 0 && a.enabled) AlarmTimes.next(a, now, AppTime.localZone()) else 0)
            AlarmKind.SNOOZE -> a.copy(snoozeAt = 0)
        }
        val coalesced = s.active.any { current ->
            current.id == o.id || (a.session != null && a.checkIndex == 0 &&
                s.alarms.any { it.id == current.id && it.session == a.session })
        }
        val consumed=if(timer)next.copy(timerRemainingMs=0,timerEndElapsed=0)else next
        val active = if (late || coalesced) s.active else s.active + o.copy(claimedAt = now)
        commit(c, s.copy(alarms = s.alarms.map { if (it.id == a.id) consumed else it }, active = active))
        if (o.kind == AlarmKind.REGULAR) occurrence(next, AlarmKind.REGULAR)?.let { schedule(c, it) }
        storage(c).event(o, if (late) AlarmOutcome.MISSED else if (coalesced) AlarmOutcome.COALESCED else AlarmOutcome.FIRED, now, a)
        if (a.profileId != null) reconcile(c)
        return !late && !coalesced
    }
    @Synchronized fun finish(c: Context, token: String, outcome: AlarmOutcome,consumeSkip:Boolean=false): Boolean {
        val s = state(c)
        val o = s.active.firstOrNull() ?: return false
        if (o.token != token) return false
        val a = s.alarms.firstOrNull { it.id == o.id } ?: return false
        val now = System.currentTimeMillis()
        val next = if (outcome == AlarmOutcome.SNOOZED && !a.test && a.timerDurationMs==0L)
            a.copy(snoozeAt = now + a.snoozeMinutes * 60_000L) else a.copy(snoozeAt = 0)
        val snoozed = occurrence(next, AlarmKind.SNOOZE)
        // Do not silence the currently ringing alarm if snooze cannot be registered.
        if (snoozed != null && !schedule(c, snoozed)) return false
        val remove = a.test || (a.checkIndex > 0 && outcome != AlarmOutcome.SNOOZED)
        try {
            commit(c, s.copy(alarms = if (remove) s.alarms.filterNot { it.id == a.id } else s.alarms.map { if (it.id == a.id) next else it },
                active = s.active.drop(1),skips=if(consumeSkip)s.skips+(budgetKey(a,o) to ((s.skips[budgetKey(a,o)]?:0)+1))else s.skips))
        } catch (e: Exception) {
            snoozed?.let { cancel(c, it) }
            throw e
        }
        occurrence(a, AlarmKind.SNOOZE)?.takeIf { it != snoozed }?.let { cancel(c, it) }
        storage(c).event(o, outcome, now, a)
        if (a.profileId != null) reconcile(c)
        return true
    }
    /**
     * Materialize at most two eligible target dates per profile (plus an active old date).
     * Consumed slots remain until their target date has passed; deterministic offsets survive reboot.
     */
    private fun fillProfiles(c:Context,s:AlarmState,now:Long,zone:ZoneId):AlarmState {
        val today=Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
        val profiles=WakeStore.profiles(c).associateBy { it.id }
        val activeIds=s.active.map { it.id }.toSet()
        val keep=s.alarms.filter { a ->
            if(a.profileId==null) true
            else {
                val p=profiles[a.profileId]
                val date=LocalDate.parse(requireNotNull(a.session).substringAfterLast('/'))
                val localToday=Instant.ofEpochMilli(now).atZone(p?.scheduleZone(zone)?:zone).toLocalDate()
                p!=null && p.alarm.enabled && (p.alarm.days!=0 || a.session==p.onceDate?.let{p.session(it)}) && (a.id in activeIds || a.nextAt>0 || a.snoozeAt>0 || (a.checkIndex==0 && date>=localToday.minusDays(3))) &&
                    (a.checkIndex>0 || a.session !in s.closedSessions && !WakeStore.closed(c,requireNotNull(a.session)))
            }
        }.toMutableList()
        var id=s.nextId
        for(p in profiles.values) {
            if(!p.alarm.enabled)continue
            val localToday=Instant.ofEpochMilli(now).atZone(p.scheduleZone(zone)).toLocalDate()
            val start=if(p.alarm.days==0)(p.onceDate?:continue) else maxOf(localToday.minusDays(2),p.pausedUntil?.plusDays(1)?:localToday.minusDays(2))
            var found=0
            for(i in 0..(if(p.alarm.days==0)0 else 370)) {
                val date=start.plusDays(i.toLong())
                val session=p.session(date)
                if(session in s.closedSessions||WakeStore.closed(c,session))continue
                val slots=WakePlanner.occurrences(p,date,zone)
                if(slots.isEmpty()||slots.none{it.at>now})continue
                found++
                if(keep.none{it.session==session&&it.checkIndex==0}){
                    for(slot in slots) {
                        val local=Instant.ofEpochMilli(slot.at).atZone(zone)
                        val future=slot.at>now
                        keep+=p.alarm.copy(id=id++,hour=local.hour,minute=local.minute,days=0,
                            enabled=future,nextAt=if(future)slot.at else 0,snoozeAt=0,test=false,
                            profileId=p.id,session=session,offsetMinutes=slot.offset,checkIndex=0,checkResponseSeconds=0)
                    }
                }
                if(found>=2||p.alarm.days==0)break
            }
        }
        return s.copy(nextId=id,alarms=keep,active=s.active.filter { o -> keep.any { it.id==o.id } },skips=s.skips.filterKeys{k->runCatching{LocalDate.parse(k.substringAfterLast('/'))>=today.minusDays(14)}.getOrDefault(false)},closedSessions=s.closedSessions.filter{k->runCatching{LocalDate.parse(k.substringAfterLast('/'))>=today.minusDays(14)}.getOrDefault(false)}.toSet())
    }
    @Synchronized fun saveProfile(c:Context,p:WakeProfile,challenge:ChallengeConfig?=null,
        checkChallenge:ChallengeConfig?=null,rearmOnce:Boolean=false,fixedDate:LocalDate?=null):Boolean {
        val state=state(c)
        require(state.active.none{o->state.alarms.any{it.id==o.id&&(it.profileId==p.id||it.id==p.legacyAlarmId)}}){"Alarm is currently ringing"}
        val old=WakeStore.profiles(c).firstOrNull{it.id==p.id}
        val requested=fixedDate?:p.onceDate?.takeIf{p.dateLocked}
        val prepared=if(requested!=null){
            require(p.alarm.days==0)
            val changed=old==null||old.onceDate!=requested||old.alarm.hour!=p.alarm.hour||old.alarm.minute!=p.alarm.minute||old.window!=p.window||!old.alarm.enabled||rearmOnce
            if(p.alarm.enabled&&changed)require(requested.atTime(p.alarm.hour,p.alarm.minute).atZone(AppTime.localZone(requested.year)).toInstant().toEpochMilli()>System.currentTimeMillis()){"Dated alarm time has passed"}
            p.copy(onceDate=requested,dateLocked=true,generation=if(changed||p.generation.isBlank())java.util.UUID.randomUUID().toString()else p.generation)
        }else if(p.alarm.days==0 && p.alarm.enabled && (old==null||!old.alarm.enabled||p.onceDate==null||old.alarm.days!=0||old.dateLocked||old.alarm.hour!=p.alarm.hour||old.alarm.minute!=p.alarm.minute||rearmOnce)){
            val zone=AppTime.localZone()
            val date=Instant.ofEpochMilli(AlarmTimes.next(p.alarm,System.currentTimeMillis(),zone)).atZone(zone).toLocalDate()
            p.copy(onceDate=date,generation=java.util.UUID.randomUUID().toString())
        }else p
        require(WakePlanner.offsets(prepared,AppTime.localDate())!=null){"Invalid smart wake window"}
        val onlyMetadata=old!=null && old.copy(title=prepared.title,icon=prepared.icon,color=prepared.color,groupId=prepared.groupId,groupName=prepared.groupName)==prepared
        val replaceIds=if(onlyMetadata)emptySet() else state.alarms.filter{it.profileId==p.id}.map{it.id}.toSet()
        ProfileTransaction.stage(c,prepared,challenge?:ChallengeStore.config(c,"p_${p.id}"),
            checkChallenge?:ChallengeStore.config(c,"check_p_${p.id}"),replaceIds)
        return requireNotNull(recoverProfile(c))
    }
    @Synchronized fun duplicateProfile(c:Context,p:WakeProfile,title:String):Boolean{
        val copy=p.copy(id=java.util.UUID.randomUUID().toString(),title=title,alarm=p.alarm.copy(id=0,enabled=false,nextAt=0,snoozeAt=0),
            onceDate=p.onceDate?.takeIf{p.dateLocked},generation="",legacyAlarmId=null)
        val challenge=if(p.legacyAlarmId!=null&&profiles(c).none{it.id==p.id})ChallengeStore.config(c,"a_${p.legacyAlarmId}")else ChallengeStore.config(c,"p_${p.id}")
        val ok=saveProfile(c,copy,challenge,ChallengeStore.config(c,"check_p_${p.id}"))
        ir.clockapp.engine.ring.RingAppearanceStore.copyOverride(c,ir.clockapp.engine.ring.RingAppearanceStore.alarm(p.id),ir.clockapp.engine.ring.RingAppearanceStore.alarm(copy.id))
        return ok
    }
    @Synchronized fun isDefinitionEnabled(c:Context,p:WakeProfile):Boolean{
        if(!p.alarm.enabled)return false
        if(p.alarm.days!=0)return true
        val date=p.onceDate?:return false
        val s=state(c)
        return p.session(date) !in s.closedSessions && !WakeStore.closed(c,p.session(date)) && s.alarms.any{it.session==p.session(date)&&(it.nextAt>0||it.snoozeAt>0||s.active.any{o->o.id==it.id})}
    }
    private fun budgetKey(a:AlarmSpec,o:Occurrence)=a.session?:"legacy/${a.id}/"+Instant.ofEpochMilli(o.at).atZone(AppTime.localZone()).toLocalDate()
    @Synchronized fun remainingSkips(c:Context,a:AlarmSpec,o:Occurrence):Int{
        val p=WakeStore.profiles(c).firstOrNull{it.id==a.profileId}
        return ((p?.skipLimit?:3)-(state(c).skips[budgetKey(a,o)]?:0)).coerceAtLeast(0)
    }
    @Synchronized fun canSkip(c:Context,a:AlarmSpec,o:Occurrence,snooze:Boolean=false):Boolean{
        if(a.test||a.timerDurationMs>0)return false
        val s=state(c)
        val later=a.session!=null&&s.alarms.any{it.session==a.session&&it.id!=a.id&&it.checkIndex==0&&it.nextAt>0}
        val cfg=ChallengeStore.forAlarm(c,a)
        return (later||snooze)&&SkipPolicy.allowed(remainingSkips(c,a,o),0,later,cfg.enabled,a.checkIndex>0)
    }
    @Synchronized fun skip(c:Context,token:String,snooze:Boolean):Boolean{
        val s=state(c);val o=s.active.firstOrNull()?:return false
        if(o.token!=token)return false
        val a=s.alarms.firstOrNull{it.id==o.id}?:return false
        if(!canSkip(c,a,o,snooze))return false
        return finish(c,token,if(snooze)AlarmOutcome.SNOOZED else AlarmOutcome.SKIPPED,consumeSkip=true)
    }
    @Synchronized fun deleteProfile(c:Context,id:String){
        val p=WakeStore.profiles(c).firstOrNull{it.id==id}
        p?.legacyAlarmId?.let{legacy->if(state(c).alarms.any{it.id==legacy&&it.profileId==null})delete(c,legacy)}
        WakeStore.delete(c,id)
        runCatching{
            ir.clockapp.engine.ring.RingAppearanceStore.removeOverride(c,ir.clockapp.engine.ring.RingAppearanceStore.alarm(id))
            p?.groupId?.let{g->if(WakeStore.profiles(c).none{it.groupId==g})ir.clockapp.engine.ring.RingAppearanceStore.removeOverride(c,ir.clockapp.engine.ring.RingAppearanceStore.group(g))}
        }
        ChallengeStore.remove(c,"p_$id"); ChallengeStore.remove(c,"check_p_$id")
        clearProfileSlots(c,id)
        reconcile(c)
    }
    private fun clearProfileSlots(c:Context,id:String){
        val s=state(c);val removed=s.alarms.filter { it.profileId==id }
        val ids=removed.map { it.id }.toSet()
        commit(c,s.copy(alarms=s.alarms.filterNot { it.id in ids },active=s.active.filterNot { it.id in ids }))
        removed.forEach { cancelSlots(c,it) }
    }
    @Synchronized fun confirmAwake(c:Context,token:String):Boolean {
        val s=state(c);val o=s.active.firstOrNull()?:return false
        if(o.token!=token)return false
        val a=s.alarms.firstOrNull{it.id==o.id}?:return false
        val session=a.session?:return finish(c,token,AlarmOutcome.AWAKE_CONFIRMED).also{ok->if(ok)RingUiState.confirmed(RingReceipt(token,null,a.checkIndex,if(a.test&&a.checkIndex>0)1 else 0))}
        val p=WakeStore.profiles(c).firstOrNull{it.id==a.profileId}?:return false
        val now=System.currentTimeMillis()
        val removed=s.alarms.filter{it.session==session};val ids=removed.map{it.id}.toSet()
        val nextIndex=a.checkIndex+1
        val check=if(nextIndex<=p.checks.count) {
            val at=now+p.checks.delayMinutes*60_000L
            val local=Instant.ofEpochMilli(at).atZone(AppTime.localZone())
            p.alarm.copy(id=s.nextId,hour=local.hour,minute=local.minute,days=0,enabled=true,nextAt=at,snoozeAt=0,
                profileId=p.id,session=session,offsetMinutes=null,checkIndex=nextIndex,checkResponseSeconds=p.checks.responseSeconds)
        }else null
        // Do not silence the current alarm if its requested wake-check cannot be scheduled.
        if(check!=null&&!scheduleSlots(c,check))return false
        try{
            commit(c,s.copy(nextId=s.nextId+(if(check!=null)1 else 0),
                alarms=s.alarms.filterNot{it.id in ids}+listOfNotNull(check),active=s.active.filterNot{it.id in ids},closedSessions=s.closedSessions+session))
        }catch(e:Exception){check?.let{cancelSlots(c,it)};throw e}
        runCatching{WakeStore.close(c,session)}
        removed.forEach{cancelSlots(c,it)}
        RingUiState.confirmed(RingReceipt(token,check?.nextAt,a.checkIndex,p.checks.count))
        storage(c).event(o,AlarmOutcome.AWAKE_CONFIRMED,now,a)
        WakeStore.record(c,p,session,a.checkIndex,"CONFIRMED",now)
        reconcile(c)
        return true
    }
    @Synchronized fun beginPrompt(c:Context,token:String):Occurrence? {
        val s=state(c);val o=s.active.firstOrNull()?:return null
        if(o.token!=token)return null
        if(o.promptAt>0)return o
        val a=s.alarms.firstOrNull{it.id==o.id}?:return null
        if(a.checkIndex==0)return o
        val next=o.copy(promptAt=System.currentTimeMillis(),promptElapsed=SystemClock.elapsedRealtime(),promptBoot=TimerMath.boot(c))
        commit(c,s.copy(active=listOf(next)+s.active.drop(1)))
        return next
    }
    fun promptRemaining(c:Context,o:Occurrence,a:AlarmSpec):Long{
        if(a.checkIndex==0)return 0
        if(o.promptAt>0&&o.promptElapsed>0&&o.promptBoot>=0&&o.promptBoot==TimerMath.boot(c))
            return (o.promptElapsed+a.checkResponseSeconds*1000L-SystemClock.elapsedRealtime()).coerceIn(0L,a.checkResponseSeconds*1000L)
        return WakePromptPolicy.remainingMs(o.promptAt,a.checkResponseSeconds,System.currentTimeMillis())
    }
    @Synchronized fun checkMissed(c:Context,o:Occurrence){
        val a=state(c).alarms.firstOrNull{it.id==o.id}?:return
        val p=WakeStore.profiles(c).firstOrNull{it.id==a.profileId}?:return
        if(a.checkIndex>0)WakeStore.record(c,p,requireNotNull(a.session),a.checkIndex,"NO_RESPONSE",System.currentTimeMillis())
    }
    @Synchronized fun timers(c:Context)=state(c).alarms.filter{it.timerDurationMs>0}
    @Synchronized fun timer(c:Context):AlarmSpec?=timers(c).firstOrNull()
    @Synchronized fun startTimer(c:Context,duration:Long,remaining:Long=duration,id:Long?=null,label:String="",volume:Int=100,vibrate:Boolean=true):Boolean{
        require(duration in 1000..359_999_000L&&remaining in 1..duration&&volume in 1..100)
        if(!canSchedule(c))return false
        val s=state(c);val old=id?.let{key->s.alarms.firstOrNull{it.id==key&&it.timerDurationMs>0}?:return false}
        if(old==null&&s.alarms.count{it.timerDurationMs>0}>=20)return false
        if(old!=null&&s.active.any{it.id==old.id})return false
        val at=System.currentTimeMillis()+remaining
        val a=AlarmSpec(id=old?.id?:s.nextId,enabled=true,nextAt=at,rampSeconds=0,builtInTone=true,timeoutMinutes=5,
            volume=old?.volume?:volume,vibrate=old?.vibrate?:vibrate,timerDurationMs=duration,timerRemainingMs=remaining,
            timerEndElapsed=SystemClock.elapsedRealtime()+remaining,timerBoot=TimerMath.boot(c))
        // Register before replacing the old journal; a failed registration leaves it intact.
        if(!scheduleSlots(c,a))return false
        try{
            if(old==null)storage(c).setLabel(a.id,label)
            commit(c,s.copy(nextId=if(old==null)s.nextId+1 else s.nextId,alarms=s.alarms.filterNot{it.id==a.id}+a))
        }catch(e:Exception){cancelSlots(c,a);if(old==null)storage(c).deleteLabel(a.id);throw e}
        old?.let{previous->AlarmKind.entries.forEach{k->occurrence(previous,k)?.takeIf{it!=occurrence(a,k)}?.let{cancel(c,it)}}}
        return true
    }
    @Synchronized fun pauseTimer(c:Context,id:Long?=null):Boolean{
        val s=state(c);val a=s.alarms.firstOrNull{it.timerDurationMs>0&&(id==null||it.id==id)}?:return false
        if(a.nextAt<=0||s.active.any{it.id==a.id})return false
        val remaining=(a.timerEndElapsed-SystemClock.elapsedRealtime()).coerceIn(0L,a.timerDurationMs)
        if(remaining==0L)return false
        commit(c,s.copy(alarms=s.alarms.map{if(it.id==a.id)it.copy(enabled=false,nextAt=0,timerEndElapsed=0,timerRemainingMs=remaining)else it}))
        cancelSlots(c,a);return true
    }
    @Synchronized fun resetTimer(c:Context,id:Long?=null){
        val s=state(c);val old=s.alarms.filter{it.timerDurationMs>0&&(id==null||it.id==id)};val ids=old.map{it.id}.toSet()
        commit(c,s.copy(alarms=s.alarms.filterNot{it.id in ids},active=s.active.filterNot{it.id in ids}))
        old.forEach{cancelSlots(c,it);storage(c).deleteLabel(it.id)}
    }
    @Synchronized fun renameTimer(c:Context,id:Long,label:String){
        require(timers(c).any{it.id==id});storage(c).setLabel(id,label.trim());revisionMutable.value++
    }
    fun parse(uri: Uri?): Occurrence? = runCatching {
        val data = requireNotNull(uri)
        require(data.scheme == "clockapp" && data.host == "alarm")
        val parts = data.pathSegments
        require(parts.size == 3)
        Occurrence(parts[0].toLong(), AlarmKind.valueOf(parts[1]), parts[2].toLong())
    }.getOrNull()
}
