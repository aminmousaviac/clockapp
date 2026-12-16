package ir.clockapp.engine.habits

import android.content.Context
import ir.clockapp.engine.activity.*
import ir.clockapp.core.database.*
import ir.clockapp.core.time.AppTime
import ir.clockapp.engine.planner.*
import ir.clockapp.engine.calendar.EventRepeat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.Instant

data class HabitSummary(val habit:Habit,val progress:HabitProgress,val today:HabitDay)
object HabitRepository{
    const val MAX_HABITS=1000
    const val MAX_ENTRIES=100000
    val revision=PlannerRepository.revision
    private suspend fun <T> access(c:Context,block:(ClockDatabase,HabitDao)->T):T=withContext(Dispatchers.IO){
        val db=PlannerRepository.database(c)
        PlannerRepository.tx(db){block(db,db.habits())}
    }
    internal fun days(dao:HabitDao,id:String,from:LocalDate,through:LocalDate):List<HabitDay>{
        require(through>=from&&java.time.temporal.ChronoUnit.DAYS.between(from,through)<=366)
        val totals=dao.totals(id,from.toEpochDay(),through.toEpochDay()).associate{it.day to it.amount}
        val rest=dao.rests(id,from.toEpochDay(),through.toEpochDay()).toSet()
        return generateSequence(from){it.plusDays(1)}.takeWhile{it<=through}.map{HabitDay(it,totals[it.toEpochDay()]?:0L,it.toEpochDay() in rest)}.toList()
    }
    internal fun summary(dao:HabitDao,h:Habit,date:LocalDate):HabitSummary{
        val (from,through)=HabitPolicy.bounds(h,date)
        val rows=days(dao,h.id,from,through)
        return HabitSummary(h,HabitPolicy.progress(h,date,rows),rows.first{it.date==date})
    }
    suspend fun page(c:Context,date:LocalDate,archived:Boolean=false,offset:Int=0):PlannerPage<HabitSummary> = access(c){_,dao->
        val total=dao.count(archived);val at=PlannerRepository.pageOffset(total,offset)
        PlannerPage(dao.page(archived,PlannerLimits.PAGE_SIZE,at).map{summary(dao,it.model(),date)},total,at)
    }
    suspend fun activeSummary(c:Context,date:LocalDate,limit:Int):List<HabitSummary> = access(c){_,dao->
        require(limit in 1..5);dao.activePreview(limit).map{summary(dao,it.model(),date)}
    }
    suspend fun get(c:Context,id:String,date:LocalDate):HabitSummary?=access(c){_,dao->dao.habit(id)?.model()?.let{summary(dao,it,date)}}
    suspend fun history(c:Context,id:String,through:LocalDate,count:Int=30):List<HabitDay> = access(c){_,dao->
        require(count in 1..366);days(dao,id,through.minusDays((count-1).toLong()),through)
    }
    suspend fun entries(c:Context,id:String,date:LocalDate,offset:Int=0):List<HabitEntry> = access(c){_,dao->
        require(offset>=0);dao.entries(id,date.toEpochDay(),50,offset).map{it.model()}
    }
    suspend fun manual(c:Context,id:String,date:LocalDate):Int=access(c){_,dao->dao.entry(id,HabitSource.MANUAL.name,HabitPolicy.manualId(date))?.amount?:0}
    suspend fun save(c:Context,h:Habit){access(c){_,dao->
        val old=dao.habit(h.id)
        require(old!=null||dao.count()<MAX_HABITS)
        require(old==null||old.unit==h.unit.name||dao.entryCount(h.id)==0){"Cannot reinterpret recorded units"}
        dao.save(HabitEntity.from(h))
    };PlannerRepository.notifyChange()}
    suspend fun delete(c:Context,id:String){access(c){db,dao->dao.delete(id);ActivityRepository.revokeSource(db,ActivityKind.HABIT,id)};PlannerRepository.notifyChange()}
    internal fun record(dao:HabitDao,h:Habit,e:HabitEntry,today:LocalDate){
        require(e.habitId==h.id)
        require(e.amount<=if(h.unit==HabitUnit.COUNT)100000 else 31*86400)
        require(e.source!=HabitSource.FOCUS||h.unit==HabitUnit.TIME||e.amount in 0..1)
        require(e.source!=HabitSource.TASK||h.unit==HabitUnit.COUNT&&e.amount in 0..1)
        val old=dao.entry(h.id,e.source.name,e.sourceId)
        if(old?.model()==e)return
        if(e.amount>0)require(HabitPolicy.canRecord(h,e.date,today,dao.rest(h.id,e.date.toEpochDay())))
        require(old!=null||dao.entryCount(h.id)<MAX_ENTRIES)
        dao.putEntry(HabitEntryEntity.from(e))
    }
    suspend fun setManual(c:Context,id:String,date:LocalDate,amount:Int){access(c){db,dao->
        val h=requireNotNull(dao.habit(id)).model()
        record(dao,h,HabitEntry(id,HabitSource.MANUAL,HabitPolicy.manualId(date),date,amount),AppTime.localDate())
        ActivityRepository.habit(db,id,date,amount,HabitPolicy.canRecord(h,date,AppTime.localDate(),dao.rest(id,date.toEpochDay())))
    };PlannerRepository.notifyChange()}
    suspend fun addManual(c:Context,id:String,date:LocalDate,delta:Int){access(c){db,dao->
        require(delta>0)
        val h=requireNotNull(dao.habit(id)).model()
        val key=HabitPolicy.manualId(date)
        val previous=dao.entry(id,HabitSource.MANUAL.name,key)?.amount?:0
        val amount=Math.addExact(previous,delta)
        record(dao,h,HabitEntry(id,HabitSource.MANUAL,key,date,amount),AppTime.localDate())
        ActivityRepository.habit(db,id,date,amount,HabitPolicy.canRecord(h,date,AppTime.localDate(),dao.rest(id,date.toEpochDay())))
    };PlannerRepository.notifyChange()}
    suspend fun rest(c:Context,id:String,date:LocalDate,on:Boolean){access(c){db,dao->
        val h=requireNotNull(dao.habit(id)).model()
        require(date<=AppTime.localDate()&&h.scheduled(date))
        if(on){dao.putRest(HabitRestEntity(id,date.toEpochDay()));ActivityRepository.revoke(db,ActivityKind.HABIT,id,date.toString())}
        else dao.removeRest(id,date.toEpochDay())
    };PlannerRepository.notifyChange()}
    /** Explicit selection of an already-completed task. Repeated imports replace the same key. */
    suspend fun recordTask(c:Context,habitId:String,taskId:String,occurrence:LocalDate?){access(c){db,dao->
        val h=requireNotNull(dao.habit(habitId)).model()
        val task=requireNotNull(PlannerRepository.details(db,taskId))
        val stamp=if(occurrence==null){
            require(task.recurrence.repeat==EventRepeat.NONE&&task.task.status==TaskStatus.COMPLETED)
            requireNotNull(task.task.completedAt)
        }else{
            val row=requireNotNull(db.plannerSchedule().occurrence(taskId,occurrence.toEpochDay()))
            require(row.status==TaskOccurrenceStatus.COMPLETED.name);row.changedAt
        }
        val instant=Instant.ofEpochMilli(stamp);val date=instant.atZone(AppTime.localZone(instant)).toLocalDate()
        val key=HabitPolicy.taskSourceId(taskId,occurrence)
        // Do not move an existing entry when the underlying completion timestamp changes.
        val old=dao.entry(habitId,HabitSource.TASK.name,key)
        if(old==null)record(dao,h,HabitEntry(habitId,HabitSource.TASK,key,date,1),AppTime.localDate())
    };PlannerRepository.notifyChange()}
    /** F02 must call only after an explicitly linked, persisted session; seconds exclude pauses/rest.
     * Same session ID replaces prior value, no additive replay. Zero tombstone blocks stale imports. */
    suspend fun recordFocus(c:Context,habitId:String,sessionId:String,date:LocalDate,seconds:Int){access(c){_,dao->
        val h=requireNotNull(dao.habit(habitId)).model()
        val old=dao.entry(habitId,HabitSource.FOCUS.name,sessionId)
        require(seconds>0)
        if(old?.amount!=0)record(dao,h,HabitEntry(habitId,HabitSource.FOCUS,sessionId,old?.let{LocalDate.ofEpochDay(it.day)}?:date,seconds),AppTime.localDate())
    };PlannerRepository.notifyChange()}
    suspend fun removeEntry(c:Context,e:HabitEntry){access(c){db,dao->
        val old=requireNotNull(dao.entry(e.habitId,e.source.name,e.sourceId))
        dao.putEntry(old.copy(amount=0))
        if(e.source==HabitSource.MANUAL)ActivityRepository.revoke(db,ActivityKind.HABIT,e.habitId,e.date.toString())
    };PlannerRepository.notifyChange()}
}
