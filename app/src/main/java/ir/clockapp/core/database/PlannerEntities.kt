package ir.clockapp.core.database

import androidx.room.*
import ir.clockapp.engine.calendar.*
import ir.clockapp.engine.planner.*
import org.json.JSONArray
import java.time.LocalDate

/** Scalar event fields stay queryable. Bounded legacy recurrence details round-trip without loss. */
@Entity(tableName="planner_events",indices=[Index(value=["day"]),Index(value=["repeat","untilDay"])])
data class PlannerEventEntity(@PrimaryKey val id:String,val title:String,val day:Long,
    val startMinute:Int?,val endMinute:Int?,val notes:String,val category:String,val color:Int,
    val repeat:String,val basis:String,val shortMonth:String,val untilDay:Long?,
    val remindersJson:String,val remindersEnabled:Boolean,val exceptionsJson:String,
    @ColumnInfo(defaultValue="1") val interval:Int=1,@ColumnInfo(defaultValue="0") val weekdaysMask:Int=0,
    val nthWeekday:Int?=null,@ColumnInfo(defaultValue="540") val allDayMinute:Int=540){
    fun model():PlannerEvent{
        val reminders=JSONArray(remindersJson);val exceptions=JSONArray(exceptionsJson)
        require(reminders.length()<=20&&exceptions.length()<=730)
        return PlannerEvent(id,title,LocalDate.ofEpochDay(day),startMinute,endMinute,notes,
            EventCategory.valueOf(category),color,EventRepeat.valueOf(repeat),RepeatCalendar.valueOf(basis),
            ShortMonthRule.valueOf(shortMonth),untilDay?.let(LocalDate::ofEpochDay),
            List(reminders.length()){reminders.getInt(it)}.toSet(),remindersEnabled,
            List(exceptions.length()){LocalDate.ofEpochDay(exceptions.getLong(it))}.toSet(),interval,weekdaysMask,nthWeekday,allDayMinute)
    }
    companion object{
        fun from(e:PlannerEvent)=PlannerEventEntity(e.id,e.title,e.date.toEpochDay(),e.startMinute,e.endMinute,e.notes,
            e.category.name,e.color,e.repeat.name,e.basis.name,e.shortMonth.name,e.until?.toEpochDay(),
            JSONArray(e.reminders.sorted()).toString(),e.remindersEnabled,JSONArray(e.exceptions.sorted().map{it.toEpochDay()}).toString(),e.interval,e.weekdaysMask,e.nthWeekday,e.allDayMinute)
    }
}
@Entity(tableName="planner_lists",indices=[Index(value=["archivedAt","title"])])
data class PlannerListEntity(@PrimaryKey val id:String,val title:String,val kind:String,val color:Int,val archivedAt:Long?){
    fun model()=PlannerList(id,title,ListKind.valueOf(kind),color,archivedAt)
    companion object{fun from(v:PlannerList)=PlannerListEntity(v.id,v.title,v.kind.name,v.color,v.archivedAt)}
}
@Entity(tableName="planner_tasks",
    foreignKeys=[ForeignKey(entity=PlannerListEntity::class,parentColumns=["id"],childColumns=["listId"],onDelete=ForeignKey.SET_NULL)],
    indices=[Index(value=["listId"]),Index(value=["archivedAt","status","dueDay"]),Index(value=["startDay"])])
data class PlannerTaskEntity(@PrimaryKey val id:String,val title:String,val notes:String,val listId:String?,
    val startDay:Long?,val startMinute:Int?,val dueDay:Long?,val dueMinute:Int?,
    val priority:Int,val status:String,val estimateMinutes:Int?,val createdAt:Long,val updatedAt:Long,
    val completedAt:Long?,val archivedAt:Long?){
    fun model()=PlannerTask(id,title,notes,listId,startDay?.let(LocalDate::ofEpochDay),startMinute,
        dueDay?.let(LocalDate::ofEpochDay),dueMinute,TaskPriority.entries[priority],TaskStatus.valueOf(status),
        estimateMinutes,createdAt,updatedAt,completedAt,archivedAt)
    companion object{fun from(t:PlannerTask)=PlannerTaskEntity(t.id,t.title,t.notes,t.listId,t.startDate?.toEpochDay(),
        t.startMinute,t.dueDate?.toEpochDay(),t.dueMinute,t.priority.ordinal,t.status.name,t.estimateMinutes,
        t.createdAt,t.updatedAt,t.completedAt,t.archivedAt)}
}
@Entity(tableName="planner_subtasks",primaryKeys=["taskId","id"],
    foreignKeys=[ForeignKey(entity=PlannerTaskEntity::class,parentColumns=["id"],childColumns=["taskId"],onDelete=ForeignKey.CASCADE)],
    indices=[Index(value=["taskId","position"])])
data class PlannerSubtaskEntity(val taskId:String,val id:String,val title:String,val done:Boolean,val position:Int){
    fun model()=PlannerSubtask(id,title,done)
}
@Entity(tableName="planner_tags",primaryKeys=["taskId","label"],
    foreignKeys=[ForeignKey(entity=PlannerTaskEntity::class,parentColumns=["id"],childColumns=["taskId"],onDelete=ForeignKey.CASCADE)],
    indices=[Index(value=["label"])])
data class PlannerTagEntity(val taskId:String,val label:String)
@Entity(tableName="planner_task_reminders",primaryKeys=["taskId","id"],
    foreignKeys=[ForeignKey(entity=PlannerTaskEntity::class,parentColumns=["id"],childColumns=["taskId"],onDelete=ForeignKey.CASCADE)],
    indices=[Index(value=["enabled"])])
data class PlannerTaskReminderEntity(val taskId:String,val id:String,val anchor:String,val leadMinutes:Int,val mode:String,val enabled:Boolean){
    fun model()=TaskReminder(id,ReminderAnchor.valueOf(anchor),leadMinutes,ReminderMode.valueOf(mode),enabled)
}

@Dao interface PlannerDao{
    @Query("SELECT COUNT(*) FROM planner_tasks t WHERE t.status='COMPLETED' AND t.completedAt>=:from AND t.completedAt<:until AND NOT EXISTS(SELECT 1 FROM planner_task_rules r WHERE r.taskId=t.id AND r.repeat!='NONE')")
    fun reportSingleCompletions(from:Long,until:Long):Long
    @Query("SELECT t.id AS id,t.title AS title,t.completedAt AS at,0 AS recurring FROM planner_tasks t WHERE t.status='COMPLETED' AND t.completedAt>=:from AND t.completedAt<:until AND instr(lower(t.title),lower(:search))>0 AND NOT EXISTS(SELECT 1 FROM planner_task_rules r WHERE r.taskId=t.id AND r.repeat!='NONE') UNION ALL SELECT t.id AS id,t.title AS title,o.changedAt AS at,1 AS recurring FROM planner_occurrences o JOIN planner_tasks t ON t.id=o.taskId WHERE o.status='COMPLETED' AND o.changedAt>=:from AND o.changedAt<:until AND instr(lower(t.title),lower(:search))>0 ORDER BY at DESC,id,recurring LIMIT :limit OFFSET :offset")
    fun reportDetails(from:Long,until:Long,search:String,limit:Int,offset:Int):List<ir.clockapp.engine.insights.TaskReportRow>
    @Query("SELECT * FROM planner_tasks WHERE (:scope='ALL' OR (:scope='ACTIVE' AND archivedAt IS NULL AND status IN ('OPEN','IN_PROGRESS')) OR (:scope='DONE' AND archivedAt IS NULL AND status IN ('COMPLETED','CANCELLED')) OR (:scope='ARCHIVE' AND archivedAt IS NOT NULL)) AND (:priority IS NULL OR priority=:priority) AND (:listId IS NULL OR listId=:listId) AND (:from IS NULL OR dueDay>=:from) AND (:through IS NULL OR dueDay<=:through) ORDER BY CASE WHEN :sort='TITLE' THEN title END COLLATE NOCASE, CASE WHEN :sort='DUE' THEN dueDay IS NULL END, CASE WHEN :sort='DUE' THEN dueDay END, CASE WHEN :sort='DUE' THEN dueMinute IS NULL END, CASE WHEN :sort='DUE' THEN dueMinute END, CASE WHEN :sort='PRIORITY' THEN priority END DESC, CASE WHEN :sort='UPDATED' THEN updatedAt END DESC,id LIMIT :limit OFFSET :offset")
    fun searchBatch(scope:String,priority:Int?,listId:String?,from:Long?,through:Long?,sort:String,limit:Int,offset:Int):List<PlannerTaskEntity>

    @Query("SELECT * FROM planner_tasks WHERE id>:afterId AND (:listId IS NULL OR listId=:listId) AND ((:scope='ARCHIVED' AND archivedAt IS NOT NULL) OR (:scope='DONE' AND archivedAt IS NULL AND status IN ('COMPLETED','CANCELLED')) OR (:scope NOT IN ('ARCHIVED','DONE') AND archivedAt IS NULL AND status IN ('OPEN','IN_PROGRESS'))) AND (:scope!='INBOX' OR listId IS NULL) AND (:scope!='UNSCHEDULED' OR (startDay IS NULL AND dueDay IS NULL)) ORDER BY id LIMIT :limit")
    fun browseTasks(afterId:String,listId:String?,scope:String,limit:Int):List<PlannerTaskEntity>
    @Query("SELECT COUNT(*) FROM planner_events") fun eventCount():Int
    @Query("SELECT COUNT(*) FROM planner_tasks") fun taskCount():Int
    @Query("SELECT COUNT(*) FROM planner_lists") fun listCount():Int
    @Query("SELECT * FROM planner_events ORDER BY day,id LIMIT :limit OFFSET :offset") fun events(limit:Int,offset:Int):List<PlannerEventEntity>
    @Query("SELECT * FROM planner_events WHERE id=:id") fun event(id:String):PlannerEventEntity?
    @Insert(onConflict=OnConflictStrategy.ABORT) fun insertEvents(rows:List<PlannerEventEntity>)
    @Upsert fun saveEvent(row:PlannerEventEntity)
    @Query("DELETE FROM planner_events WHERE id=:id") fun deleteEvent(id:String)
    @Query("SELECT * FROM planner_lists ORDER BY title,id LIMIT :limit OFFSET :offset") fun lists(limit:Int,offset:Int):List<PlannerListEntity>
    @Query("SELECT * FROM planner_lists WHERE id=:id") fun list(id:String):PlannerListEntity?
    @Upsert fun saveList(row:PlannerListEntity)
    @Query("DELETE FROM planner_lists WHERE id=:id") fun deleteList(id:String)
    @Query("SELECT * FROM planner_tasks WHERE id=:id") fun task(id:String):PlannerTaskEntity?
    @Upsert fun saveTask(row:PlannerTaskEntity)
    @Query("DELETE FROM planner_tasks WHERE id=:id") fun deleteTask(id:String)
    @Query("SELECT * FROM planner_subtasks WHERE taskId=:id ORDER BY position,id") fun subtasks(id:String):List<PlannerSubtaskEntity>
    @Query("SELECT * FROM planner_tags WHERE taskId=:id ORDER BY label") fun tags(id:String):List<PlannerTagEntity>
    @Query("SELECT * FROM planner_task_reminders WHERE taskId=:id ORDER BY id") fun reminders(id:String):List<PlannerTaskReminderEntity>
    @Query("DELETE FROM planner_subtasks WHERE taskId=:id") fun deleteSubtasks(id:String)
    @Query("DELETE FROM planner_tags WHERE taskId=:id") fun deleteTags(id:String)
    @Query("DELETE FROM planner_task_reminders WHERE taskId=:id") fun deleteReminders(id:String)
    @Insert(onConflict=OnConflictStrategy.ABORT) fun insertSubtasks(rows:List<PlannerSubtaskEntity>)
    @Insert(onConflict=OnConflictStrategy.ABORT) fun insertTags(rows:List<PlannerTagEntity>)
    @Insert(onConflict=OnConflictStrategy.ABORT) fun insertReminders(rows:List<PlannerTaskReminderEntity>)
    @Query("SELECT COUNT(*) FROM planner_tasks WHERE (:listId IS NULL OR listId=:listId) AND (:inboxOnly=0 OR listId IS NULL) AND (:status IS NULL OR status=:status) AND ((:archived=1 AND archivedAt IS NOT NULL) OR (:archived=0 AND archivedAt IS NULL)) AND (:dueFrom IS NULL OR dueDay>=:dueFrom) AND (:dueThrough IS NULL OR dueDay<=:dueThrough)")
    fun filteredCount(listId:String?,inboxOnly:Boolean,status:String?,archived:Boolean,dueFrom:Long?,dueThrough:Long?):Int
    @Query("SELECT * FROM planner_tasks WHERE (:listId IS NULL OR listId=:listId) AND (:inboxOnly=0 OR listId IS NULL) AND (:status IS NULL OR status=:status) AND ((:archived=1 AND archivedAt IS NOT NULL) OR (:archived=0 AND archivedAt IS NULL)) AND (:dueFrom IS NULL OR dueDay>=:dueFrom) AND (:dueThrough IS NULL OR dueDay<=:dueThrough) ORDER BY dueDay IS NULL,dueDay,dueMinute IS NULL,dueMinute,priority DESC,id LIMIT :limit OFFSET :offset")
    fun tasks(listId:String?,inboxOnly:Boolean,status:String?,archived:Boolean,dueFrom:Long?,dueThrough:Long?,limit:Int,offset:Int):List<PlannerTaskEntity>
}
