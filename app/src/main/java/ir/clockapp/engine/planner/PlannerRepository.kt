package ir.clockapp.engine.planner

import android.content.Context
import ir.clockapp.engine.activity.*
import android.os.Looper
import android.os.UserManager
import ir.clockapp.ClockApplication
import ir.clockapp.core.database.*
import ir.clockapp.engine.calendar.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.time.LocalDate
import java.util.concurrent.Callable

/** Credential-protected planner only; alarm journal and notification delivery keys stay independent. */
object PlannerRepository{
    internal const val LEGACY_MIGRATION="personal_calendar_v1"
    private val changes=MutableStateFlow(0)
    val revision=changes.asStateFlow()
    internal fun <T> tx(db:ClockDatabase,block:()->T):T=db.runInTransaction(Callable{block()})

    /** A marker and the verified event rows commit together. Never delete or rewrite the legacy JSON. */
    internal fun importLegacy(db:ClockDatabase,raw:()->String){
        tx(db){
            if(db.migrations().get(LEGACY_MIGRATION)==null){
                val old=PlannerCodec.decodeAll(JSONArray(raw()))
                val dao=db.planner()
                check(dao.eventCount()==0){"Events exist without migration marker"}
                dao.insertEvents(old.map(PlannerEventEntity::from))
                val actual=dao.events(PlannerCodec.LIMIT,0).map{it.model()}
                check(dao.eventCount()==old.size&&actual.associateBy{it.id}==old.associateBy{it.id}){"Legacy calendar verification failed"}
                db.migrations().insert(DataMigrationEntity(LEGACY_MIGRATION,old.size))
            }
        }
    }

    /** Existing calendar/scheduler adapter is bounded to the legacy event limit.
     * Its synchronous entry points must be invoked on a worker; no Room main-thread access. */
    internal fun database(c:Context):ClockDatabase{
        check(Looper.myLooper()!=Looper.getMainLooper()){"Planner access must run off the UI thread"}
        val app=c.applicationContext
        check(app.getSystemService(UserManager::class.java).isUserUnlocked){"Planner is locked"}
        val db=(app as ClockApplication).database
        importLegacy(db){app.getSharedPreferences(LEGACY_MIGRATION,Context.MODE_PRIVATE).getString("events","[]")!!}
        return db
    }
    private suspend fun <T> access(c:Context,block:(ClockDatabase,PlannerDao)->T):T=withContext(Dispatchers.IO){
        val db=database(c);block(db,db.planner())
    }
    internal fun notifyChange(){changes.update{it+1}}
    internal fun pageOffset(total:Int,requested:Int):Int{
        require(requested>=0)
        return if(total==0)0 else requested.coerceAtMost(((total-1)/PlannerLimits.PAGE_SIZE)*PlannerLimits.PAGE_SIZE)
    }
    suspend fun listPage(c:Context,offset:Int=0):PlannerPage<PlannerList> = access(c){db,dao->tx(db){
        val total=dao.listCount();val at=pageOffset(total,offset)
        PlannerPage(dao.lists(PlannerLimits.PAGE_SIZE,at).map{it.model()},total,at)
    }}
    suspend fun list(c:Context,id:String):PlannerList? = access(c){_,dao->dao.list(id)?.model()}
    suspend fun saveList(c:Context,list:PlannerList){access(c){db,dao->tx(db){
        require(dao.list(list.id)!=null||dao.listCount()<PlannerLimits.LISTS){"Planner list capacity exceeded"}
        dao.saveList(PlannerListEntity.from(list))
    }};notifyChange()}
    /** Removing a list moves its tasks to the inbox (foreign key SET NULL); tasks remain intact. */
    suspend fun deleteList(c:Context,id:String){access(c){db,dao->tx(db){dao.deleteList(id)}};notifyChange()}
    suspend fun taskPage(c:Context,filter:TaskFilter=TaskFilter(),offset:Int=0):PlannerPage<PlannerTask> = access(c){db,dao->tx(db){
        val from=filter.dueFrom?.toEpochDay();val through=filter.dueThrough?.toEpochDay()
        val total=dao.filteredCount(filter.listId,filter.inboxOnly,filter.status?.name,filter.archived,from,through)
        val at=pageOffset(total,offset)
        val rows=dao.tasks(filter.listId,filter.inboxOnly,filter.status?.name,filter.archived,from,through,PlannerLimits.PAGE_SIZE,at)
        PlannerPage(rows.map{it.model()},total,at)
    }}
    suspend fun browse(c:Context,view:TaskView,date:LocalDate,listId:String?=null,after:String="",limit:Int=30):TaskViewPage=access(c){db,dao->tx(db){
        require(limit in 1..50)
        val rows=mutableListOf<TaskViewRow>()
        var cursor=after
        while(rows.size<=limit){
            val batch=dao.browseTasks(cursor,listId,view.name,100)
            if(batch.isEmpty())break
            for(entity in batch){
                val task=entity.model()
                val rule=db.plannerSchedule().rule(task.id)
                val d=TaskDetails(task,recurrence=rule?.rule()?:RecurrenceRule(),allDayMinute=rule?.allDayMinute?:540)
                val overrides=if(d.recurrence.repeat!=EventRepeat.NONE&&view in setOf(TaskView.TODAY,TaskView.WEEK,TaskView.UPCOMING,TaskView.OVERDUE))
                    db.plannerSchedule().occurrences(task.id).map{it.model()}else emptyList()
                TaskViewPolicy.row(d,overrides,view,date)?.let{rows+=it}
                if(rows.size>limit)break
            }
            cursor=batch.last().id
            if(batch.size<100)break
        }
        TaskViewPage(rows.take(limit),if(rows.size>limit)rows[limit-1].task.id else null)
    }}
    /** Widget broadcasts have a short lifetime. Bound the definition scan and mark partial results,
     * rather than claim an exact count or run an unbounded query in a receiver. */
    suspend fun widgetToday(c:Context,date:LocalDate,listId:String?,limit:Int):TaskViewPage=access(c){db,dao->tx(db){
        require(limit in 1..5)
        val rows=mutableListOf<TaskViewRow>()
        var cursor=""
        var more=false
        for(batchIndex in 0 until 5){
            val batch=dao.browseTasks(cursor,listId,TaskView.TODAY.name,100)
            if(batch.isEmpty())break
            for(entity in batch){
                val task=entity.model()
                val rule=db.plannerSchedule().rule(task.id)
                val d=TaskDetails(task,recurrence=rule?.rule()?:RecurrenceRule(),allDayMinute=rule?.allDayMinute?:540)
                val overrides=if(d.recurrence.repeat!=EventRepeat.NONE)db.plannerSchedule().occurrences(task.id).map{it.model()}else emptyList()
                TaskViewPolicy.row(d,overrides,TaskView.TODAY,date)?.let{rows+=it}
                if(rows.size>limit)break
            }
            cursor=batch.last().id
            if(rows.size>limit){more=true;break}
            if(batch.size<100)break
            if(batchIndex==4)more=true
        }
        TaskViewPage(rows.take(limit),if(more)cursor else null)
    }}
    /** Page after all filters; order is global, not merely sorting the current UI page. */
    suspend fun search(c:Context,filter:PlannerSearchFilter,offset:Int=0):PlannerPage<PlannerTask> = access(c){db,dao->tx(db){
        require(offset>=0)
        var scanned=0;var total=0
        val page=mutableListOf<PlannerTask>()
        val tail=ArrayDeque<PlannerTask>()
        while(true){
            val batch=dao.searchBatch(filter.scope.name,filter.priority?.ordinal,filter.listId,filter.from?.toEpochDay(),
                filter.through?.toEpochDay(),filter.sort.name,200,scanned)
            for(row in batch){
                val matches=filter.text.isBlank()||PlannerSearchPolicy.matches(filter.text,row.title,row.notes,
                    dao.tags(row.id).joinToString(" "){it.label},dao.subtasks(row.id).joinToString(" "){it.title},
                    row.listId?.let{dao.list(it)?.title}.orEmpty())
                if(matches){
                    val task=row.model()
                    if(total>=offset&&page.size<PlannerLimits.PAGE_SIZE)page+=task
                    tail.addLast(task);if(tail.size>PlannerLimits.PAGE_SIZE)tail.removeFirst()
                    total++
                }
            }
            scanned+=batch.size
            if(batch.size<200)break
        }
        val at=pageOffset(total,offset)
        PlannerPage(if(at==offset)page else tail.toList().takeLast(total-at),total,at)
    }}
    suspend fun bulkTasks(c:Context,ids:Set<String>,action:BulkTaskAction,listId:String?=null){
        require(ids.isNotEmpty()&&ids.size<=100)
        access(c){db,dao->tx(db){
            require(action!=BulkTaskAction.MOVE_LIST||listId==null||dao.list(listId)?.archivedAt==null&&dao.list(listId)!=null)
            val rows=ids.map{requireNotNull(dao.task(it)).model()}
            val now=System.currentTimeMillis()
            rows.forEach{t->
                if(action==BulkTaskAction.DELETE){
                    dao.deleteTask(t.id);ActivityRepository.revokeSource(db,ActivityKind.TASK,t.id)
                }else{
                    val next=PlannerSearchPolicy.bulkValue(t,action,listId,now)
                    dao.saveTask(PlannerTaskEntity.from(next))
                    val recurring=db.plannerSchedule().rule(t.id)?.rule()?.repeat?.let{it!=EventRepeat.NONE}?:false
                    ActivityRepository.task(db,t,next,recurring)
                }
            }
        }};taskChanged(c)
    }
    suspend fun searchEvents(c:Context,query:String,from:LocalDate?,through:LocalDate?):List<PlannerEvent> = access(c){_,dao->
        eventRows(dao).filter{e->PlannerSearchPolicy.matches(query,e.title,e.notes)&&
            (from==null&&through==null||PlannerPolicy.nextDate(e,from?:PlannerDates.min)?.let{through==null||it<=through}==true)}
            .sortedWith(compareBy<PlannerEvent>{it.date}.thenBy{it.id})
    }
    data class IcsImportResult(val events:Int,val tasks:Int,val duplicates:Int)
    suspend fun importIcs(c:Context,preview:PlannerIcs.Preview):IcsImportResult {
        val result=access(c){db,dao->tx(db){
            var ec=0;var tc=0;var duplicates=0
            preview.events.forEach{e->
                val safe=e.copy(remindersEnabled=false)
                if(dao.event(e.id)!=null)duplicates++
                else{putEvent(dao,safe);ec++}
            }
            preview.tasks.forEach{d->
                if(dao.task(d.task.id)!=null)duplicates++
                else{saveDetails(db,d.copy(reminders=d.reminders.map{it.copy(enabled=false)}));tc++}
            }
            IcsImportResult(ec,tc,duplicates)
        }}
        taskChanged(c)
        // No imported event reminder is enabled; existing event schedule is unchanged.
        return result
    }
    suspend fun exportIcs(c:Context,includeTasks:Boolean):PlannerIcs.Export=access(c){db,dao->tx(db){
        val events=eventRows(dao)
        val tasks=if(includeTasks){
            require(dao.taskCount()+events.size<=PlannerIcs.MAX_ITEMS){"ICS item limit exceeded"}
            val out=mutableListOf<TaskDetails>()
            var offset=0
            while(true){
                val batch=dao.searchBatch("ALL",null,null,null,null,"TITLE",200,offset)
                batch.forEach{out+=requireNotNull(details(db,it.id))}
                offset+=batch.size;if(batch.size<200)break
            }
            out
        }else emptyList()
        PlannerIcs.export(events,tasks,System.currentTimeMillis())
    }}
    suspend fun setSubtaskDone(c:Context,id:String,subtaskId:String,done:Boolean){
        access(c){db,_->tx(db){
            val d=requireNotNull(details(db,id))
            require(d.subtasks.any{it.id==subtaskId})
            saveDetails(db,d.copy(subtasks=d.subtasks.map{if(it.id==subtaskId)it.copy(done=done)else it}))
        }};taskChanged(c)
    }
    internal fun details(db:ClockDatabase,id:String):TaskDetails?{
        val dao=db.planner()
        val task=dao.task(id)?.model()?:return null
        val rule=db.plannerSchedule().rule(id)
        return TaskDetails(task,dao.subtasks(id).map{it.model()},dao.tags(id).map{it.label}.toSet(),dao.reminders(id).map{it.model()},
            rule?.rule()?:RecurrenceRule(),rule?.allDayMinute?:540)
    }
    suspend fun task(c:Context,id:String):TaskDetails? = access(c){db,_->tx(db){details(db,id)}}
    internal fun saveDetails(db:ClockDatabase,value:TaskDetails){
        tx(db){
            val dao=db.planner();val t=value.task
            val old=dao.task(t.id)?.model()
            require(dao.task(t.id)!=null||dao.taskCount()+dao.eventCount()<PlannerLimits.ITEMS){"Planner capacity exceeded"}
            require(t.listId==null||dao.list(t.listId)!=null){"Unknown planner list"}
            require(value.reminders.none{it.enabled&&it.mode==ReminderMode.FULL_ALARM}){"Full-screen task alarms are not supported yet"}
            // Preserve occurrence history; invalid old dates are ignored by recurrence policy.
            // A changed recurrence does not silently delete completed/skipped history.
            dao.saveTask(PlannerTaskEntity.from(t))
            db.plannerSchedule().saveRule(TaskRuleEntity.from(value))
            ActivityRepository.task(db,old,t,value.recurrence.repeat!=EventRepeat.NONE)
            dao.deleteSubtasks(t.id);dao.deleteTags(t.id);dao.deleteReminders(t.id)
            dao.insertSubtasks(value.subtasks.mapIndexed{i,s->PlannerSubtaskEntity(t.id,s.id,s.title,s.done,i)})
            dao.insertTags(value.tags.sorted().map{PlannerTagEntity(t.id,it)})
            dao.insertReminders(value.reminders.map{PlannerTaskReminderEntity(t.id,it.id,it.anchor.name,it.leadMinutes,it.mode.name,it.enabled)})
        }
    }
    private fun taskChanged(c:Context){notifyChange();TaskReminderScheduler.request(c)}
    suspend fun saveTask(c:Context,value:TaskDetails){access(c){db,_->saveDetails(db,value)};taskChanged(c)}
    suspend fun deleteTask(c:Context,id:String){access(c){db,dao->tx(db){dao.deleteTask(id);ActivityRepository.revokeSource(db,ActivityKind.TASK,id)}};taskChanged(c)}
    suspend fun setStatus(c:Context,id:String,status:TaskStatus,now:Long=System.currentTimeMillis()){
        access(c){db,dao->tx(db){
            val old=requireNotNull(dao.task(id)).model()
            val at=maxOf(now,old.updatedAt)
            val completed=if(status==TaskStatus.COMPLETED)old.completedAt?:at else null
            val next=old.copy(status=status,completedAt=completed,updatedAt=at)
            dao.saveTask(PlannerTaskEntity.from(next))
            ActivityRepository.task(db,old,next,db.plannerSchedule().rule(id)?.rule()?.repeat?.let{it!=EventRepeat.NONE}?:false)
        }};taskChanged(c)
    }
    suspend fun setArchived(c:Context,id:String,archived:Boolean,now:Long=System.currentTimeMillis()){
        access(c){db,dao->tx(db){
            val old=requireNotNull(dao.task(id)).model()
            val at=maxOf(now,old.updatedAt)
            dao.saveTask(PlannerTaskEntity.from(old.copy(archivedAt=if(archived)old.archivedAt?:at else null,updatedAt=at)))
        }};taskChanged(c)
    }
    suspend fun occurrences(c:Context,id:String):List<TaskOccurrenceOverride> = access(c){db,_->db.plannerSchedule().occurrences(id).map{it.model()}}
    suspend fun occurrenceRange(c:Context,id:String,from:LocalDate,through:LocalDate):List<TaskOccurrence> = access(c){db,_->tx(db){
        details(db,id)?.let{TaskReminderPolicy.occurrences(it,from,through,db.plannerSchedule().occurrences(id).map{row->row.model()})}.orEmpty()
    }}
    internal fun saveOccurrence(db:ClockDatabase,id:String,value:TaskOccurrenceOverride){
        val d=requireNotNull(details(db,id));val anchor=requireNotNull(TaskReminderPolicy.anchor(d))
        require(d.recurrence.repeat!=EventRepeat.NONE&&RecurrencePolicy.occurs(anchor,d.recurrence,value.date)){"Not a recurring occurrence"}
        val dao=db.plannerSchedule()
        require(dao.occurrence(id,value.date.toEpochDay())!=null||dao.occurrences(id).size<PlannerLimits.OCCURRENCES){"Occurrence history capacity exceeded"}
        val old=dao.occurrence(id,value.date.toEpochDay())
        dao.saveOccurrence(TaskOccurrenceEntity.from(id,value))
        if(old?.status!=TaskOccurrenceStatus.COMPLETED.name||value.status!=TaskOccurrenceStatus.COMPLETED)ActivityRepository.occurrence(db,id,value)
    }
    suspend fun setOccurrence(c:Context,id:String,value:TaskOccurrenceOverride){
        access(c){db,_->tx(db){saveOccurrence(db,id,value)}};taskChanged(c)
    }
    suspend fun clearOccurrence(c:Context,id:String,date:LocalDate){
        access(c){db,_->tx(db){db.plannerSchedule().removeOccurrence(id,date.toEpochDay());ActivityRepository.revoke(db,ActivityKind.TASK,id,date.toString())}};taskChanged(c)
    }

    // Existing event screen and backup retain their old 500-event compatibility limit until C02/C03/E02.
    internal fun eventRows(dao:PlannerDao):List<PlannerEvent>{
        check(dao.eventCount()<=PlannerCodec.LIMIT){"Legacy calendar read exceeds compatibility limit"}
        return dao.events(PlannerCodec.LIMIT,0).map{it.model()}
    }
    internal fun events(c:Context):List<PlannerEvent>{
        val db=database(c);return tx(db){eventRows(db.planner())}
    }
    internal fun putEvent(dao:PlannerDao,event:PlannerEvent){
        require(dao.event(event.id)!=null||(dao.eventCount()<PlannerCodec.LIMIT&&dao.eventCount()+dao.taskCount()<PlannerLimits.ITEMS)){"Calendar capacity exceeded"}
        dao.saveEvent(PlannerEventEntity.from(event))
    }
    internal fun saveEvent(c:Context,event:PlannerEvent){val db=database(c);tx(db){putEvent(db.planner(),event)};notifyChange()}
    internal fun deleteEvent(c:Context,id:String){val db=database(c);tx(db){db.planner().deleteEvent(id)};notifyChange()}
    internal fun replaceOccurrence(c:Context,id:String,date:LocalDate,replacement:PlannerEvent?){
        val db=database(c)
        tx(db){
            val dao=db.planner()
            val old=requireNotNull(dao.event(id)).model()
            require(old.repeat!=EventRepeat.NONE&&old.occurs(date))
            require(replacement==null||replacement.id!=id&&replacement.repeat==EventRepeat.NONE&&dao.event(replacement.id)==null)
            putEvent(dao,old.copy(exceptions=old.exceptions+date))
            replacement?.let{putEvent(dao,it)}
        };notifyChange()
    }
    internal fun mergeEvents(c:Context,items:List<PlannerEvent>){
        val db=database(c);tx(db){
            val dao=db.planner();val old=eventRows(dao)
            val merged=PlannerCodec.merge(old,items)
            val added=merged.drop(old.size)
            require(dao.taskCount()+merged.size<=PlannerLimits.ITEMS)
            dao.insertEvents(added.map(PlannerEventEntity::from))
        };notifyChange()
    }
}
