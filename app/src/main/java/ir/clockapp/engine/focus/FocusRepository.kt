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
import java.util.concurrent.Callable

data class FocusPage<T>(val items:List<T>,val total:Int,val offset:Int)
object FocusRepository{
    const val MAX_PRESETS=200
    const val MAX_HISTORY=100_000
    private val process=UUID.randomUUID().toString()
    private val changes=MutableStateFlow(0)
    val revision=changes.asStateFlow()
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
        val alarmActive=AlarmEngine.state(c).active.isNotEmpty()
        val db=db(c)
        var flowReminder=false
        val result=tx(db){
            val dao=db.focus()
            val old=dao.active()?.model()
            val value=block(dao,clock,alarmActive)
            flowReminder=old!=null&&value!=null&&old.id==value.id&&value.flowNotified>old.flowNotified
            value
        }
        changes.update{it+1}
        FocusScheduler.reconcile(c,result,flowReminder)
        return result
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
    suspend fun active(c:Context):FocusSession?=withContext(Dispatchers.IO){
        refresh(c)?.takeIf{it.active}
    }
    suspend fun start(c:Context,preset:FocusPreset,title:String=preset.title,link:FocusLink=FocusLink()):FocusSession=withContext(Dispatchers.IO){
        requireNotNull(change(c){dao,clock,alarm->
            require(dao.active()==null){"A focus session is already active"}
            require(dao.historyCount()<MAX_HISTORY){"Focus history capacity exceeded"}
            require(!alarm){"An alarm is active"}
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
}
