package ir.clockapp.engine.activity

import android.content.Context
import ir.clockapp.ClockApplication
import ir.clockapp.core.database.*
import ir.clockapp.core.time.AppTime
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import java.time.*
import java.util.concurrent.Callable

data class MissionBoard(val enabled:Boolean,val definitions:List<MissionDefinition>,val current:List<MissionProgress>,val capacityReached:Boolean)
object MissionRepository{
    const val MAX_PERIODS=50_000
    private val changes=MutableStateFlow(0L)
    val revision=changes.asStateFlow()
    internal fun notifyRestored(){changes.update{it+1}}
    private fun db(c:Context)=(c.applicationContext as ClockApplication).database
    private fun enabled(db:ClockDatabase)=db.activity().preferences()?.enabled==true
    private fun definitions(dao:MissionDao):List<MissionDefinition>{
        val saved=dao.definitions().associateBy{it.metric}
        return MissionMetric.entries.map{saved[it.name]?.model()?:MissionCatalog.defaults(it)}
    }
    private fun current(db:ClockDatabase,now:Long,zone:ZoneId,defs:List<MissionDefinition>,renewFromBoundary:Boolean=true):List<MissionPeriod>{
        val dao=db.missions()
        return defs.filter{it.enabled}.mapNotNull{d->
            val last=dao.latest(d.metric.name)?.model()
            if(last!=null&&now<last.endAt)last
            else MissionPolicy.open(d,now,zone,last)?.takeIf{dao.count()<MAX_PERIODS}?.let{p->
                // A previously selected category renews at its next civil boundary, even
                // if the app opens later. Explicit first activation/config change starts now.
                val since=db.activity().preferences()?.enabledSince?:now
                val accepted=if(last!=null&&renewFromBoundary)maxOf(p.startAt,since).coerceAtMost(now)else now
                p.copy(acceptedAt=accepted).also{dao.insert(MissionPeriodEntity.from(it))}
            }
        }
    }
    /** Materialize the current selected category on a new activity even without opening its UI.
     * No backfill of inactive/missed periods. Caller already owns the source transaction. */
    internal fun observe(db:ClockDatabase,event:ActivityEvent){
        if(!enabled(db))return
        val defs=definitions(db.missions()).filter{it.enabled&&it.metric.activity==event.kind}
        if(defs.isEmpty())return
        val now=System.currentTimeMillis()
        current(db,now,AppTime.localZone(Instant.ofEpochMilli(now)),defs)
    }
    internal fun progress(db:ClockDatabase,p:MissionPeriod,now:Long):MissionProgress{
        val rest=db.missions().rests(p.id).map(LocalDate::ofEpochDay).toSet()
        val days=MissionPolicy.days(p,rest)
        val activity=db.activity();val metric=p.definition.metric
        val values=days.filter{it<=p.date(now)}.associateWith{date->
            val from=maxOf(date.atStartOfDay(p.zone).toInstant().toEpochMilli(),p.acceptedAt)
            val until=minOf(date.plusDays(1).atStartOfDay(p.zone).toInstant().toEpochMilli(),p.endAt,now+1,p.declinedAt?:Long.MAX_VALUE)
            if(until<=from)0L else if(metric==MissionMetric.FOCUS_MINUTES)activity.missionFocus(from,until)
            else{
                val count=activity.missionCount(metric.activity.name,from,until,p.definition.sourceId,metric==MissionMetric.WAKE_DAYS)
                if(metric.isDays)minOf(1L,count)else count
            }
        }
        return MissionPolicy.progress(p,now,rest,values)
    }
    suspend fun board(c:Context):MissionBoard=withContext(Dispatchers.IO){
        val d=db(c);val now=System.currentTimeMillis();val zone=AppTime.localZone(Instant.ofEpochMilli(now))
        d.runInTransaction(Callable{
            val defs=definitions(d.missions())
            if(!enabled(d))MissionBoard(false,defs,emptyList(),false)
            else MissionBoard(true,defs,current(d,now,zone,defs).map{progress(d,it,now)},d.missions().count()>=MAX_PERIODS)
        })
    }
    suspend fun save(c:Context,definition:MissionDefinition)=withContext(Dispatchers.IO){
        // Read alarm definitions before entering Room; never acquire the alarm-side lock in a DB transaction.
        if(definition.enabled&&definition.metric==MissionMetric.WAKE_DAYS&&definition.sourceId!=null)
            require(ir.clockapp.engine.smartwake.WakeStore.profiles(c).any{it.id==definition.sourceId})
        val d=db(c);val now=System.currentTimeMillis()
        d.runInTransaction(Callable{
            require(enabled(d))
            val dao=d.missions()
            if(definition.sourceId!=null&&definition.metric==MissionMetric.HABIT_PERCENT&&definition.enabled)require(d.habits().habit(definition.sourceId)?.archived==false)
            dao.saveDefinition(MissionDefinitionEntity.from(definition))
            // Disabling also declines an existing active period; re-enabling waits for next cycle.
            if(!definition.enabled)dao.latest(definition.metric.name)?.takeIf{now in it.acceptedAt until it.endAt}?.let{dao.decline(it.id,now)}
            // First opt-in creates a period immediately, so later activity counts even before opening the screen.
            if(definition.enabled)current(d,now,AppTime.localZone(Instant.ofEpochMilli(now)),listOf(definition),renewFromBoundary=false)
        });changes.update{it+1}
    }
    suspend fun decline(c:Context,id:String)=withContext(Dispatchers.IO){
        val d=db(c);d.runInTransaction(Callable{
            require(enabled(d))
            val row=requireNotNull(d.missions().period(id));val now=System.currentTimeMillis();require(now in row.acceptedAt until row.endAt)
            d.missions().decline(id,now)
        });changes.update{it+1}
    }
    suspend fun rest(c:Context,id:String,date:LocalDate,on:Boolean)=withContext(Dispatchers.IO){
        val d=db(c);val now=System.currentTimeMillis()
        d.runInTransaction(Callable{
            require(enabled(d))
            val p=requireNotNull(d.missions().period(id)).model()
            require(now in p.acceptedAt until p.endAt&&p.decision==MissionDecision.ACTIVE)
            require(date in p.date(now)..p.last&&date>=p.date(p.acceptedAt))
            if(on)d.missions().rest(MissionRestEntity(id,date.toEpochDay()))else d.missions().unRest(id,date.toEpochDay())
        });changes.update{it+1}
    }
    suspend fun history(c:Context,offset:Int=0):List<MissionProgress> = withContext(Dispatchers.IO){
        require(offset>=0)
        val d=db(c);val now=System.currentTimeMillis()
        d.runInTransaction(Callable{
            if(!enabled(d))emptyList()else d.missions().history(now,20,offset).map{progress(d,it.model(),now)}
        })
    }
}
