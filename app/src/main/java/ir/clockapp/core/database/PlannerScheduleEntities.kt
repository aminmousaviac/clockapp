package ir.clockapp.core.database

import androidx.room.*
import ir.clockapp.engine.calendar.*
import ir.clockapp.engine.planner.*
import java.time.LocalDate

@Entity(tableName="planner_task_rules",
    foreignKeys=[ForeignKey(entity=PlannerTaskEntity::class,parentColumns=["id"],childColumns=["taskId"],onDelete=ForeignKey.CASCADE)])
data class TaskRuleEntity(@PrimaryKey val taskId:String,val repeat:String,val interval:Int,val weekdaysMask:Int,
    val nthWeekday:Int?,val basis:String,val shortMonth:String,val untilDay:Long?,val allDayMinute:Int){
    fun rule()=RecurrenceRule(EventRepeat.valueOf(repeat),interval,weekdaysMask,nthWeekday,RepeatCalendar.valueOf(basis),
        ShortMonthRule.valueOf(shortMonth),untilDay?.let(LocalDate::ofEpochDay))
    companion object{
        fun from(d:TaskDetails)=d.recurrence.let{r->TaskRuleEntity(d.task.id,r.repeat.name,r.interval,r.weekdaysMask,r.nthWeekday,
            r.basis.name,r.shortMonth.name,r.until?.toEpochDay(),d.allDayMinute)}
    }
}
@Entity(tableName="planner_occurrences",primaryKeys=["taskId","day"],
    foreignKeys=[ForeignKey(entity=PlannerTaskEntity::class,parentColumns=["id"],childColumns=["taskId"],onDelete=ForeignKey.CASCADE)],
    indices=[Index(value=["taskId","movedDay"])])
data class TaskOccurrenceEntity(val taskId:String,val day:Long,val status:String,val movedDay:Long?,val changedAt:Long){
    fun model()=TaskOccurrenceOverride(LocalDate.ofEpochDay(day),TaskOccurrenceStatus.valueOf(status),
        movedDay?.let(LocalDate::ofEpochDay),changedAt)
    companion object{fun from(id:String,v:TaskOccurrenceOverride)=TaskOccurrenceEntity(id,v.date.toEpochDay(),v.status.name,v.movedTo?.toEpochDay(),v.changedAt)}
}
@Entity(tableName="planner_deliveries",
    foreignKeys=[ForeignKey(entity=PlannerTaskEntity::class,parentColumns=["id"],childColumns=["taskId"],onDelete=ForeignKey.CASCADE)],
    indices=[Index(value=["taskId"]),Index(value=["firedAt","actioned","dueAt"])])
data class TaskDeliveryEntity(@PrimaryKey val key:String,val taskId:String,val reminderId:String,val occurrenceDay:Long,
    val originalAt:Long,val dueAt:Long,val firedAt:Long?,val actioned:Boolean=false)

@Dao interface PlannerScheduleDao{
    @Query("SELECT COUNT(*) FROM planner_occurrences WHERE status='COMPLETED' AND changedAt>=:from AND changedAt<:until")
    fun reportRecurringCompletions(from:Long,until:Long):Long
    @Query("SELECT * FROM planner_task_rules WHERE taskId=:id") fun rule(id:String):TaskRuleEntity?
    @Upsert fun saveRule(row:TaskRuleEntity)
    @Query("SELECT * FROM planner_occurrences WHERE taskId=:id ORDER BY day") fun occurrences(id:String):List<TaskOccurrenceEntity>
    @Query("SELECT * FROM planner_occurrences WHERE taskId=:id AND day=:day") fun occurrence(id:String,day:Long):TaskOccurrenceEntity?
    @Upsert fun saveOccurrence(row:TaskOccurrenceEntity)
    @Query("DELETE FROM planner_occurrences WHERE taskId=:id AND day=:day") fun removeOccurrence(id:String,day:Long)
    @Query("DELETE FROM planner_occurrences WHERE taskId=:id") fun removeOccurrences(id:String)
    @Query("SELECT id FROM planner_tasks WHERE id>:afterId AND archivedAt IS NULL AND status IN ('OPEN','IN_PROGRESS') AND EXISTS(SELECT 1 FROM planner_task_reminders r WHERE r.taskId=planner_tasks.id AND r.enabled=1 AND r.mode!='FULL_ALARM') ORDER BY id LIMIT :limit")
    fun scheduledTaskIds(afterId:String,limit:Int):List<String>
    @Query("SELECT * FROM planner_deliveries WHERE `key`=:key") fun delivery(key:String):TaskDeliveryEntity?
    @Insert(onConflict=OnConflictStrategy.ABORT) fun insertDelivery(row:TaskDeliveryEntity)
    @Update fun updateDelivery(row:TaskDeliveryEntity)
    @Query("SELECT * FROM planner_deliveries WHERE firedAt=:stamp AND actioned=0 ORDER BY `key` LIMIT :limit OFFSET :offset")
    fun claimed(stamp:Long,limit:Int,offset:Int):List<TaskDeliveryEntity>
    @Query("SELECT * FROM planner_deliveries WHERE firedAt IS NULL AND actioned=0 AND dueAt>=:after ORDER BY dueAt,`key` LIMIT :limit OFFSET :offset")
    fun snoozed(after:Long,limit:Int,offset:Int):List<TaskDeliveryEntity>
    @Query("SELECT * FROM planner_deliveries WHERE firedAt IS NULL AND actioned=0 AND dueAt<:before ORDER BY dueAt,`key` LIMIT :limit")
    fun expiredSnoozes(before:Long,limit:Int):List<TaskDeliveryEntity>
}
