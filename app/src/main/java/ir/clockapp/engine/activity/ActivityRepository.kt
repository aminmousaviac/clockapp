package ir.clockapp.engine.activity

import android.content.Context
import ir.clockapp.ClockApplication
import ir.clockapp.core.database.*
import ir.clockapp.core.time.AppTime
import ir.clockapp.engine.alarm.*
import ir.clockapp.engine.smartwake.WakeStore
import ir.clockapp.engine.challenge.ChallengeStore
import ir.clockapp.engine.planner.*
import ir.clockapp.engine.calendar.EventRepeat
import ir.clockapp.engine.focus.FocusSession
import ir.clockapp.engine.habits.*
import ir.clockapp.engine.prayer.PrayerReminderScheduler
import kotlinx.coroutines.*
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
    private val worker=CoroutineScope(SupervisorJob()+Dispatchers.IO)
    private fun db(c:Context)=(c.applicationContext as ClockApplication).database
    private fun prefs(dao:ActivityDao)=dao.preferences()?.model()?:ActivityPreferences()
    private fun day(at:Long)=Instant.ofEpochMilli(at).let{it.atZone(AppTime.localZone(it)).toLocalDate()}
    private fun changed(){changes.update{it+1}}
    suspend fun preferences(c:Context)=withContext(Dispatchers.IO){prefs(db(c).activity())}
    suspend fun configure(c:Context,enabled:Boolean,notifications:Boolean)=withContext(Dispatchers.IO){
        val d=db(c);d.runInTransaction(Callable{
            val dao=d.activity();val old=prefs(dao)
            dao.savePreferences(ActivityPreferencesEntity(enabled=enabled,notifications=enabled&&notifications,
                enabledSince=if(enabled&&!old.enabled)System.currentTimeMillis() else old.enabledSince))
        });changed()
    }
    /** Call inside the same Room transaction as source completion. Existing row retains its
     * first day and points when re-completed, not an additive transaction. */
    internal fun record(db:ClockDatabase,e:ActivityEvent){
        val dao=db.activity();val p=prefs(dao)
        if(!p.enabled||e.at<p.enabledSince)return
        val old=dao.event(e.id)
        if(old!=null){
            if(!old.active)dao.putEvent(old.copy(active=true))
            return
        }
        if(dao.count()>=MAX_EVENTS)return
        dao.putEvent(ActivityEventEntity.from(e))
        dao.putLedger(XpLedgerEntity(e.id,ActivityCatalog.VERSION,ActivityCatalog.points(e)))
    }
    internal fun revoke(db:ClockDatabase,kind:ActivityKind,source:String,occurrence:String)=
        db.activity().revoke(ActivityEvent.key(kind,source,occurrence))
    internal fun revokeSource(db:ClockDatabase,kind:ActivityKind,source:String)=db.activity().revokeSource(kind.name,source)
    internal fun task(db:ClockDatabase,old:PlannerTask?,next:PlannerTask,recurring:Boolean){
        if(recurring||next.status!=TaskStatus.COMPLETED){revoke(db,ActivityKind.TASK,next.id,"single");return}
        if(old==null||old.status==TaskStatus.COMPLETED)return // creation/import or title edit is not completion
        val at=requireNotNull(next.completedAt)
        record(db,ActivityEvent(ActivityKind.TASK,next.id,"single",at,day(at)))
    }
    internal fun occurrence(db:ClockDatabase,id:String,value:TaskOccurrenceOverride){
        val key=value.date.toString()
        if(value.status==TaskOccurrenceStatus.COMPLETED){
            record(db,ActivityEvent(ActivityKind.TASK,id,key,value.changedAt,day(value.changedAt)))
        }else revoke(db,ActivityKind.TASK,id,key)
    }
    internal fun focus(db:ClockDatabase,s:FocusSession){
        if(s.active||s.focusMs<=0)return
        val at=requireNotNull(s.finishedAt)
        record(db,ActivityEvent(ActivityKind.FOCUS,s.id,"session",at,day(at),s.focusMs))
    }
    /** Linked task/focus contributions do not grant a second habit reward.
     * Only a positive manual entry on today's eligible date can earn it. */
    internal fun habit(db:ClockDatabase,id:String,date:LocalDate,amount:Int,eligible:Boolean,at:Long=System.currentTimeMillis()){
        if(amount<=0||!eligible){revoke(db,ActivityKind.HABIT,id,date.toString());return}
        if(date!=day(at))return
        record(db,ActivityEvent(ActivityKind.HABIT,id,date.toString(),at,date,amount.toLong()))
    }
    suspend fun summary(c:Context):ActivitySummary=withContext(Dispatchers.IO){
        val dao=db(c).activity();val today=AppTime.localDate().toEpochDay()
        val buckets=dao.buckets()
        fun xp(b:ActivityBucket)=minOf(b.points,ActivityCatalog.dailyCap(ActivityKind.valueOf(b.kind)).toLong())
        ActivitySummary(buckets.sumOf(::xp),dao.activeCount(),buckets.filter{it.day==today}.sumOf(::xp))
    }
    suspend fun events(c:Context,from:LocalDate,through:LocalDate,offset:Int=0)=withContext(Dispatchers.IO){
        require(through>=from&&offset>=0)
        db(c).activity().range(from.toEpochDay(),through.toEpochDay(),50,offset).map{it.model()}
    }
    /** Wake history remains separate from the alarm journal. Reconcile only the bounded retained
     * source history after opt-in. No Room calls on the ringing path; no retroactive XP. */
    fun requestWake(c:Context){
        val app=c.applicationContext
        worker.launch{
            try{
                if(!PrayerReminderScheduler.unlocked(app))return@launch
                val d=db(app);val p=prefs(d.activity());if(!p.enabled)return@launch
                val alarms=AlarmEngine.events(app).filter{!it.timer&&!it.test&&it.checkIndex==0}
                val wakes=WakeStore.events(app).filter{it.checkIndex==0&&it.outcome=="CONFIRMED"&&it.at>=p.enabledSince}
                val solved=ChallengeStore.events(app).filter{it.outcome=="SOLVED"&&it.at>=p.enabledSince}
                val confirmed=alarms.filter{it.outcome==AlarmOutcome.AWAKE_CONFIRMED&&it.recordedAt>=p.enabledSince}
                d.runInTransaction(Callable{
                    confirmed.forEach{a->
                        val civil=day(a.recordedAt)
                        val source=a.profileId?:"legacy:${a.id}"
                        val occurrence=a.session?:civil.toString()
                        val wake=wakes.filter{it.session==a.session&&it.profileId==a.profileId&&it.at==a.recordedAt}.firstOrNull()
                        val target=wake?.targetAt?:0L
                        record(d,ActivityEvent(ActivityKind.WAKE,source,occurrence,a.recordedAt,civil,onTime=ActivityCatalog.onTime(a.recordedAt,target)))
                        val token=a.kind?.let{"${a.id}/${it.name}/${a.scheduledAt}"}
                        if(token!=null&&solved.any{it.occurrence==token&&it.at<=a.recordedAt&&it.kind!=null}&&alarms.any{
                            it.id==a.id&&it.scheduledAt==a.scheduledAt&&it.kind==a.kind&&it.outcome==AlarmOutcome.FIRED&&it.recordedAt<=a.recordedAt
                        })record(d,ActivityEvent(ActivityKind.CHALLENGE,source,occurrence,a.recordedAt,civil))
                    }
                });changed()
            }catch(e:CancellationException){throw e}
            catch(e:Exception){android.util.Log.w("SepidehActivity","Wake activity reconciliation unavailable",e)}
        }
    }
}
