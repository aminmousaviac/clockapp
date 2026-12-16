package ir.clockapp.engine.activity

import android.content.Context
import ir.clockapp.ClockApplication
import ir.clockapp.core.database.*
import ir.clockapp.core.time.AppTime
import ir.clockapp.engine.alarm.*
import ir.clockapp.engine.smartwake.WakeStore
import ir.clockapp.engine.challenge.ChallengeStore
import ir.clockapp.engine.planner.*
import ir.clockapp.engine.focus.FocusSession
import ir.clockapp.engine.prayer.PrayerReminderScheduler
import kotlinx.coroutines.*
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.time.Instant
import java.time.LocalDate
import java.util.concurrent.Callable

object ActivityRepository{
    const val MAX_EVENTS=500_000L
    private val changes=MutableStateFlow(0L)
    val revision=changes.asStateFlow()
    internal fun notifyRestored(){changes.update{it+1}}
    private val worker=CoroutineScope(SupervisorJob()+Dispatchers.IO)
    private val wakeRequests=Channel<Context>(Channel.CONFLATED)
    init{worker.launch{for(app in wakeRequests)reconcileWake(app)}}
    private fun db(c:Context)=(c.applicationContext as ClockApplication).database
    private fun prefs(dao:ActivityDao)=dao.preferences()?.model()?:ActivityPreferences()
    private fun day(at:Long)=Instant.ofEpochMilli(at).let{it.atZone(AppTime.localZone(it)).toLocalDate()}
    private fun changed(){changes.update{it+1}}
    suspend fun preferences(c:Context)=withContext(Dispatchers.IO){prefs(db(c).activity())}
    suspend fun configure(c:Context,enabled:Boolean,notifications:Boolean)=withContext(Dispatchers.IO){
        val d=db(c);d.runInTransaction(Callable{
            val dao=d.activity();val old=prefs(dao)
            if(enabled&&notifications&&!old.notifications)AchievementAlerts.baseline(c,AchievementRepository.calculate(d))
            dao.savePreferences(ActivityPreferencesEntity(enabled=enabled,notifications=enabled&&notifications,
                enabledSince=if(enabled&&!old.enabled)System.currentTimeMillis() else old.enabledSince))
        });changed()
    }
    /** Call inside the same Room transaction as source completion. Existing row retains its
     * first day and points when re-completed, not an additive transaction. */
    internal fun record(db:ClockDatabase,e:ActivityEvent):Boolean{
        val dao=db.activity();val p=prefs(dao)
        if(!p.enabled||e.at<p.enabledSince)return false
        val old=dao.event(e.id)
        if(old!=null){
            // Preserve first observed time/day; manual quantity edits change the activity value,
            // not the fixed per-day reward. Reopening/re-completion restores the same row.
            if(!old.active||e.kind==ActivityKind.HABIT&&e.value!=old.value){
                dao.putEvent(old.copy(active=true,value=if(e.kind==ActivityKind.HABIT)e.value else old.value));return true
            }
            return false
        }
        if(dao.count()>=MAX_EVENTS)return false
        dao.putEvent(ActivityEventEntity.from(e))
        dao.putLedger(XpLedgerEntity(e.id,ActivityCatalog.VERSION,ActivityCatalog.points(e)))
        MissionRepository.observe(db,e)
        return true
    }
    internal fun revoke(db:ClockDatabase,kind:ActivityKind,source:String,occurrence:String)=
        db.activity().revoke(ActivityEvent.key(kind,source,occurrence))
    internal fun revokeSource(db:ClockDatabase,kind:ActivityKind,source:String)=db.activity().revokeSource(kind.name,source)
    internal fun task(db:ClockDatabase,old:PlannerTask?,next:PlannerTask,recurring:Boolean){
        if(recurring||next.status!=TaskStatus.COMPLETED){revoke(db,ActivityKind.TASK,next.id,"single");return}
        if(old==null||old.status==TaskStatus.COMPLETED||next.archivedAt!=null)return // creation/import or title edit is not completion
        val at=requireNotNull(next.completedAt);val civil=day(at)
        if(civil.year !in 1900..2200)return
        record(db,ActivityEvent(ActivityKind.TASK,next.id,"single",at,civil))
    }
    internal fun occurrence(db:ClockDatabase,id:String,value:TaskOccurrenceOverride){
        val key=value.date.toString()
        if(value.status==TaskOccurrenceStatus.COMPLETED){
            val civil=day(value.changedAt)
            if(civil.year in 1900..2200)record(db,ActivityEvent(ActivityKind.TASK,id,key,value.changedAt,civil))
        }else revoke(db,ActivityKind.TASK,id,key)
    }
    internal fun focus(db:ClockDatabase,s:FocusSession){
        if(s.active||s.focusMs<=0)return
        val at=requireNotNull(s.finishedAt);val civil=day(at)
        if(civil.year in 1900..2200)record(db,ActivityEvent(ActivityKind.FOCUS,s.id,"session",at,civil,s.focusMs))
    }
    /** Linked task/focus contributions do not grant a second habit reward.
     * Only a positive manual entry on today's eligible date can earn it. */
    internal fun habit(db:ClockDatabase,id:String,date:LocalDate,amount:Int,eligible:Boolean,at:Long=System.currentTimeMillis()){
        if(amount<=0||!eligible){revoke(db,ActivityKind.HABIT,id,date.toString());return}
        val old=db.activity().event(ActivityEvent.key(ActivityKind.HABIT,id,date.toString()))
        if(old?.active==true){if(old.value!=amount.toLong())db.activity().putEvent(old.copy(value=amount.toLong()));return}
        if(date!=day(at))return
        record(db,ActivityEvent(ActivityKind.HABIT,id,date.toString(),at,date,amount.toLong()))
    }
    suspend fun summary(c:Context):ActivitySummary=withContext(Dispatchers.IO){
        val dao=db(c).activity();val today=AppTime.localDate().toEpochDay()
        val buckets=dao.buckets()
        fun xp(b:ActivityBucket)=ActivityCatalog.credited(ActivityKind.valueOf(b.kind),b.points)
        ActivitySummary(buckets.sumOf(::xp),dao.activeCount(),buckets.filter{it.day==today}.sumOf(::xp))
    }
    suspend fun events(c:Context,from:LocalDate,through:LocalDate,offset:Int=0)=withContext(Dispatchers.IO){
        require(through>=from&&offset>=0)
        db(c).activity().range(from.toEpochDay(),through.toEpochDay(),50,offset).map{it.model()}
    }
    /** Wake history remains separate from the alarm journal. Reconcile only the bounded retained
     * source history after opt-in. No Room calls on the ringing path; no retroactive XP. */
    fun requestWake(c:Context){wakeRequests.trySend(c.applicationContext)}
    private fun reconcileWake(app:Context){
            try{
                if(!PrayerReminderScheduler.unlocked(app))return
                val d=db(app);val p=prefs(d.activity());if(!p.enabled)return
                val alarms=AlarmEngine.events(app).filter{!it.timer&&!it.test&&it.checkIndex==0}
                val wakes=WakeStore.events(app).filter{it.checkIndex==0&&it.outcome=="CONFIRMED"&&it.at>=p.enabledSince}
                val solved=ChallengeStore.events(app).filter{it.outcome=="SOLVED"&&it.at>=p.enabledSince}
                val confirmed=alarms.filter{it.outcome==AlarmOutcome.AWAKE_CONFIRMED&&it.recordedAt>=p.enabledSince}.sortedBy{it.recordedAt}
                val fired=alarms.filter{it.outcome==AlarmOutcome.FIRED}.groupBy{Triple(it.id,it.scheduledAt,it.kind)}
                val solvedByToken=solved.groupBy{it.occurrence}
                val wakesBySession=wakes.groupBy{it.session}
                val dirty=d.runInTransaction(Callable{
                    var mutated=false
                    confirmed.forEach{a->
                        val civil=day(a.recordedAt)
                        if(civil.year !in 1900..2200||fired[Triple(a.id,a.scheduledAt,a.kind)].orEmpty().none{it.recordedAt<=a.recordedAt})return@forEach
                        val source=a.profileId?:"legacy:${a.id}"
                        val occurrence=a.session?:civil.toString()
                        val wake=a.session?.let{wakesBySession[it]}.orEmpty().firstOrNull{it.profileId==a.profileId&&it.at==a.recordedAt}
                        val target=wake?.targetAt?:0L
                        if(record(d,ActivityEvent(ActivityKind.WAKE,source,occurrence,a.recordedAt,civil,onTime=ActivityCatalog.onTime(a.recordedAt,target))))mutated=true
                        val token=a.kind?.let{"${a.id}/${it.name}/${a.scheduledAt}"}
                        if(token!=null&&solvedByToken[token].orEmpty().any{it.at<=a.recordedAt&&it.kind!=null}){
                            if(record(d,ActivityEvent(ActivityKind.CHALLENGE,source,occurrence,a.recordedAt,civil)))mutated=true
                        }
                    }
                    mutated
                });if(dirty)changed()
            }catch(e:CancellationException){throw e}
            catch(e:Exception){android.util.Log.w("SepidehActivity","Wake activity reconciliation unavailable",e)}
    }
}
