package ir.clockapp.engine.focus

import android.content.Context
import android.os.SystemClock
import ir.clockapp.ClockApplication
import ir.clockapp.core.database.*
import ir.clockapp.engine.tools.TimerMath
import ir.clockapp.engine.prayer.PrayerReminderScheduler
import ir.clockapp.engine.alarm.AlarmEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import java.util.UUID
import java.time.Instant
import java.time.LocalDate
import ir.clockapp.core.time.AppTime
import ir.clockapp.engine.habits.*
import ir.clockapp.engine.planner.*
import java.util.concurrent.Callable

data class FocusPage<T>(val items:List<T>,val total:Int,val offset:Int)
object FocusRepository{
    const val MAX_PRESETS=200
    const val MAX_HISTORY=100_000
    private val process=UUID.randomUUID().toString()
    private val changes=MutableStateFlow(0)
    val revision=changes.asStateFlow()
    internal fun notifyRestored(){changes.update{it+1}}
    internal fun now(c:Context)=FocusClock(SystemClock.elapsedRealtime(),System.currentTimeMillis().coerceAtLeast(0),TimerMath.boot(c),process)
    private fun db(c:Context):ClockDatabase{
        check(PrayerReminderScheduler.unlocked(c)){"Focus storage is locked"}
        return (c.applicationContext as ClockApplication).database
    }
    internal fun <T> tx(db:ClockDatabase,block:()->T):T=db.runInTransaction(Callable{block()})
    internal fun persist(dao:FocusDao,s:FocusSession){
        if(s.active)dao.saveActive(FocusActiveEntity(payload=FocusCodec.encode(s)))
        else{
            dao.insertHistory(FocusHistoryEntity.from(s))
            dao.clearActive()
        }
    }
    /** Serialize database mutations AND scheduling on the same IO monitor.
     * Alarm callbacks never hold the wake engine monitor while entering Room. */
    @Synchronized private fun change(c:Context,block:(FocusDao,FocusClock,Boolean)->FocusSession?):FocusSession?{
        val clock=now(c)
        val alarmActive=runCatching{AlarmEngine.state(c).active.isNotEmpty()}.getOrDefault(true)
        val db=db(c)
        var flowReminder=false
        var mutated=false
        val result=tx(db){
            val dao=db.focus()
            val old=dao.active()?.model()
            val value=block(dao,clock,alarmActive)
            if(old!=null&&value!=null&&!value.active&&old.id==value.id){
                credit(db,value)
                ir.clockapp.engine.activity.ActivityRepository.focus(db,value)
            }
            flowReminder=old!=null&&value!=null&&old.id==value.id&&value.flowNotified>old.flowNotified
            mutated=old!=value
            value
        }
        // A no-session refresh still reconciles OS alarms/notifications but does not invalidate every screen and widget.
        if(mutated)changes.update{it+1}
        if(mutated&&result!=null&&!result.active)PlannerRepository.notifyChange()
        FocusScheduler.reconcile(c,result,flowReminder)
        return result
    }
    /** Credit a linked goal on the completion civil day. No goal eligibility failure blocks history.
     * Same Room transaction and stable session ID, so a replay cannot double count. */
    internal fun credit(db:ClockDatabase,s:FocusSession):Boolean{
        val id=s.link.habitId?:return false
        val dao=db.habits()
        val h=dao.habit(id)?.model()?:return false
        val old=dao.entry(id,HabitSource.FOCUS.name,s.id)
        if(old!=null)return old.amount>0
        val stamp=Instant.ofEpochMilli(requireNotNull(s.finishedAt))
        val date=stamp.atZone(AppTime.localZone(stamp)).toLocalDate()
        val amount=FocusReports.creditAmount(s,h.unit)
        if(amount<=0||!HabitPolicy.canRecord(h,date,AppTime.localDate(),dao.rest(id,date.toEpochDay()))||
            date.year !in 1900..2200||dao.entryCount(id)>=HabitRepository.MAX_ENTRIES)return false
        HabitRepository.record(dao,h,HabitEntry(id,HabitSource.FOCUS,s.id,date,amount),AppTime.localDate())
        return true
    }
    private fun observeLive(s:FocusSession,clock:FocusClock,alarm:Boolean):FocusSession=
        if(alarm&&s.preset.alarmPolicy==AlarmPolicy.PAUSE)FocusPolicy.pause(s,clock,PauseReason.ALARM)
        else FocusPolicy.advance(s,clock)
    /** Explicit checkpoint commits elapsed progress; F02 must project time in memory per frame. */
    internal fun refresh(c:Context):FocusSession?=change(c){dao,clock,alarm->
        val s=dao.active()?.model()?:return@change null
        val live=observeLive(s,clock,alarm)
        val next=FocusPolicy.acknowledgeFlow(live)
        if(next!=s)persist(dao,next)
        next
    }
    internal fun alarmStarted(c:Context,stamp:FocusClock){
        change(c){dao,clock,alarm->
            val s=dao.active()?.model()?:return@change null
            if(s.preset.alarmPolicy!=AlarmPolicy.PAUSE)return@change s
            // A delayed callback must never pause a session that started/resumed after the alarm.
            if(!s.clock.sameBoot(stamp))return@change s
            // A later checkpoint may already have counted some time. Do not rewind a committed phase.
            // If an alarm is still active, pause at the latest safe checkpoint rather than ignoring it.
            val next=if(stamp.elapsed<s.clock.elapsed){
                if(alarm)FocusPolicy.pause(s,clock,PauseReason.ALARM)else s
            }else FocusPolicy.pause(s,if(stamp.elapsed<=clock.elapsed)stamp else clock,PauseReason.ALARM)
            if(next!=s)persist(dao,next)
            next
        }
    }
    suspend fun snapshot(c:Context):FocusSession?=read(c){it.active()?.model()}
    suspend fun active(c:Context):FocusSession?=withContext(Dispatchers.IO){
        refresh(c)?.takeIf{it.active}
    }
    suspend fun start(c:Context,preset:FocusPreset,title:String=preset.title,link:FocusLink=FocusLink()):FocusSession=withContext(Dispatchers.IO){
        requireNotNull(change(c){dao,clock,alarm->
            require(dao.active()==null){"A focus session is already active"}
            require(dao.historyCount()<MAX_HISTORY){"Focus history capacity exceeded"}
            require(!alarm){"An alarm is active"}
            // Validate references against the same database before creating the active slot.
            val database=db(c)
            require(link.taskId==null||database.planner().task(link.taskId)!=null)
            require(link.projectId==null||database.planner().list(link.projectId)!=null)
            require(link.habitId==null||database.habits().habit(link.habitId)?.model()?.let{!it.archived&&!it.paused}==true)
            FocusPolicy.start(UUID.randomUUID().toString(),title,preset,link,clock).also{persist(dao,it)}
        })
    }
    private fun command(c:Context,id:String,expectedRevision:Long?,action:(FocusSession,FocusClock,Boolean)->FocusSession):FocusSession?=
        change(c){dao,clock,alarm->
            val s=dao.active()?.model()?:return@change null
            // Reconcile before checking a notification token so a late action cannot affect the next phase.
            val live=observeLive(s,clock,alarm)
            val next=if(!live.active||live.id!=id||expectedRevision!=null&&live.revision!=expectedRevision)live
                else action(live,clock,alarm)
            if(next!=s)persist(dao,next)
            next
        }
    internal fun pauseNow(c:Context,id:String,expectedRevision:Long?=null)=command(c,id,expectedRevision){s,clock,_->FocusPolicy.pause(s,clock)}
    internal fun resumeNow(c:Context,id:String,expectedRevision:Long?=null)=command(c,id,expectedRevision){s,clock,alarm->
        if(alarm||s.status!=FocusStatus.PAUSED)s else FocusPolicy.resume(s,clock)
    }
    internal fun finishNow(c:Context,id:String,expectedRevision:Long?=null,discard:Boolean=false)=command(c,id,expectedRevision){s,clock,_->FocusPolicy.finish(s,clock,discard)}
    suspend fun pause(c:Context,id:String)=withContext(Dispatchers.IO){pauseNow(c,id)}
    suspend fun resume(c:Context,id:String)=withContext(Dispatchers.IO){resumeNow(c,id)}
    suspend fun finish(c:Context,id:String,discard:Boolean=false)=withContext(Dispatchers.IO){finishNow(c,id,discard=discard)}
    suspend fun checkpoint(c:Context)=withContext(Dispatchers.IO){refresh(c)}
    private suspend fun <T> read(c:Context,block:(FocusDao)->T):T=withContext(Dispatchers.IO){
        val db=db(c);tx(db){block(db.focus())}
    }
    private fun pageOffset(total:Int,requested:Int):Int{
        require(requested>=0)
        return if(total==0)0 else requested.coerceAtMost(((total-1)/50)*50)
    }
    suspend fun presets(c:Context,offset:Int=0):FocusPage<FocusPreset> = read(c){dao->
        val total=dao.presetCount();val at=pageOffset(total,offset)
        FocusPage(dao.presets(50,at).map{it.model()},total,at)
    }
    suspend fun savePreset(c:Context,p:FocusPreset){read(c){dao->
        require(!p.id.startsWith("builtin-"))
        require(dao.preset(p.id)!=null||dao.presetCount()<MAX_PRESETS)
        dao.savePreset(FocusPresetEntity.from(p))
    };changes.update{it+1}}
    suspend fun duplicatePreset(c:Context,p:FocusPreset,title:String):FocusPreset=
        p.copy(id=UUID.randomUUID().toString(),title=title).also{savePreset(c,it)}
    suspend fun deletePreset(c:Context,id:String){read(c){it.deletePreset(id)};changes.update{it+1}}
    suspend fun history(c:Context,offset:Int=0):FocusPage<FocusSession> = read(c){dao->
        val total=dao.historyCount();val at=pageOffset(total,offset)
        FocusPage(dao.history(50,at).map{it.model()},total,at)
    }
    suspend fun historyItem(c:Context,id:String):FocusSession?=read(c){it.history(id)?.model()}
    suspend fun editHistory(c:Context,id:String,title:String,taskId:String?,projectId:String?,tags:Set<String>){
        withContext(Dispatchers.IO){
            val db=db(c);tx(db){
                val old=requireNotNull(db.focus().history(id)).model()
                require(taskId==null||taskId==old.link.taskId||db.planner().task(taskId)!=null)
                require(projectId==null||projectId==old.link.projectId||db.planner().list(projectId)!=null)
                db.focus().updateHistory(FocusHistoryEntity.from(old.copy(title=title.trim(),link=old.link.copy(taskId=taskId,projectId=projectId,tags=tags))))
            }
        };changes.update{it+1};PlannerRepository.notifyChange()
    }
    suspend fun deleteHistory(c:Context,id:String){
        withContext(Dispatchers.IO){
            val db=db(c);tx(db){
                val s=requireNotNull(db.focus().history(id)).model()
                s.link.habitId?.let{h->
                    db.habits().entry(h,HabitSource.FOCUS.name,id)?.let{db.habits().putEntry(it.copy(amount=0))}
                }
                db.focus().deleteHistory(id)
                ir.clockapp.engine.activity.ActivityRepository.revokeSource(db,ir.clockapp.engine.activity.ActivityKind.FOCUS,id)
            }
        };changes.update{it+1};PlannerRepository.notifyChange()
    }
    suspend fun goalCredited(c:Context,s:FocusSession):Boolean=withContext(Dispatchers.IO){
        val id=s.link.habitId?:return@withContext false
        (db(c).habits().entry(id,HabitSource.FOCUS.name,s.id)?.amount?:0)>0
    }
    suspend fun taskTime(c:Context,id:String):Long=read(c){it.taskTime(id)}
    suspend fun projectTime(c:Context,id:String):Long=read(c){it.projectTime(id)}
    suspend fun report(c:Context,from:LocalDate,through:LocalDate):FocusReport=read(c){dao->
        require(through>=from&&java.time.temporal.ChronoUnit.DAYS.between(from,through)<=366)
        val start=from.atStartOfDay(AppTime.localZone(from.year)).toInstant().toEpochMilli()
        val end=through.plusDays(1).let{it.atStartOfDay(AppTime.localZone(it.year)).toInstant().toEpochMilli()}
        val acc=FocusReportBuilder(from,through){stamp->Instant.ofEpochMilli(stamp).let{it.atZone(AppTime.localZone(it)).toLocalDateTime()}}
        var offset=0
        while(true){
            val batch=dao.range(start,end,200,offset)
            batch.forEach{acc.add(it.model())};offset+=batch.size;if(batch.size<200)break
        }
        acc.build()
    }
    /** Explicit CSV export is bounded; caller must report if history exceeds this limit. */
    suspend fun csv(c:Context):String=read(c){dao->
        require(dao.historyCount()<=10_000){"CSV limit 10000 sessions"}
        val out=StringBuilder(FocusReports.csvHeader)
        var offset=0
        while(true){
            val batch=dao.history(200,offset);batch.forEach{out.append(FocusReports.csvRow(it.model()))}
            offset+=batch.size;if(batch.size<200)break
        }
        out.toString()
    }
}
