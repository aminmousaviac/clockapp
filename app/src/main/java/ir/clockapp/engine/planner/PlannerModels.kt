package ir.clockapp.engine.planner

import java.time.LocalDate
import ir.clockapp.engine.calendar.*

object PlannerLimits {
    const val ITEMS=100_000
    const val LISTS=1_000
    const val SUBTASKS=100
    const val REMINDERS=20
    const val TAGS=20
    const val OCCURRENCES=10_000
    const val PAGE_SIZE=50
    fun id(value:String){require(value.isNotBlank()&&value.length<=200)}
    fun date(value:LocalDate?){require(value==null||value.year in 1900..2200)}
}
enum class ListKind{LIST,PROJECT}
enum class TaskStatus{OPEN,IN_PROGRESS,COMPLETED,CANCELLED}
enum class TaskPriority{NONE,LOW,MEDIUM,HIGH}
enum class ReminderAnchor{START,DUE}
enum class ReminderMode{NOTIFICATION,IMPORTANT,FULL_ALARM}

data class PlannerList(val id:String,val title:String,val kind:ListKind=ListKind.LIST,
    val color:Int=0xff7861c7.toInt(),val archivedAt:Long?=null){
    init{PlannerLimits.id(id);require(title.isNotBlank()&&title.length<=150);require(archivedAt==null||archivedAt>=0)}
}
data class PlannerTask(val id:String,val title:String,val notes:String="",val listId:String?=null,
    val startDate:LocalDate?=null,val startMinute:Int?=null,val dueDate:LocalDate?=null,val dueMinute:Int?=null,
    val priority:TaskPriority=TaskPriority.NONE,val status:TaskStatus=TaskStatus.OPEN,
    val estimateMinutes:Int?=null,val createdAt:Long,val updatedAt:Long=createdAt,
    val completedAt:Long?=null,val archivedAt:Long?=null){
    init{
        PlannerLimits.id(id);listId?.let(PlannerLimits::id)
        require(title.isNotBlank()&&title.length<=150&&notes.length<=2000)
        PlannerLimits.date(startDate);PlannerLimits.date(dueDate)
        require(startMinute==null||startDate!=null&&startMinute in 0..1439)
        require(dueMinute==null||dueDate!=null&&dueMinute in 0..1439)
        require(startDate==null||dueDate==null||dueDate>=startDate)
        require(startDate!=dueDate||startMinute==null||dueMinute==null||dueMinute>=startMinute)
        require(estimateMinutes==null||estimateMinutes in 1..525600)
        require(createdAt>=0&&updatedAt>=createdAt)
        require((status==TaskStatus.COMPLETED)==(completedAt!=null))
        require(completedAt==null||completedAt in createdAt..updatedAt)
        require(archivedAt==null||archivedAt in createdAt..updatedAt)
    }
}
data class PlannerSubtask(val id:String,val title:String,val done:Boolean=false){
    init{PlannerLimits.id(id);require(title.isNotBlank()&&title.length<=150)}
}
/** Full-screen mode is reserved until safe alarm-journal integration; other modes are scheduled locally. */
data class TaskReminder(val id:String,val anchor:ReminderAnchor,val leadMinutes:Int=0,
    val mode:ReminderMode=ReminderMode.NOTIFICATION,val enabled:Boolean=false){
    init{PlannerLimits.id(id);require(leadMinutes in 0..10080)}
}
data class TaskDetails(val task:PlannerTask,val subtasks:List<PlannerSubtask> = emptyList(),
    val tags:Set<String> = emptySet(),val reminders:List<TaskReminder> = emptyList(),
    val recurrence:RecurrenceRule=RecurrenceRule(),val allDayMinute:Int=540){
    init{
        require(allDayMinute in 0..1439)
        val anchor=task.startDate?:task.dueDate
        require(recurrence.repeat==EventRepeat.NONE||anchor!=null)
        require(recurrence.until==null||anchor!=null&&recurrence.until>=anchor)
        require(subtasks.size<=PlannerLimits.SUBTASKS&&subtasks.map{it.id}.distinct().size==subtasks.size)
        require(tags.size<=PlannerLimits.TAGS&&tags.all{it.isNotBlank()&&it==it.trim()&&it.length<=50})
        require(reminders.size<=PlannerLimits.REMINDERS&&reminders.map{it.id}.distinct().size==reminders.size)
        require(reminders.all{if(it.anchor==ReminderAnchor.START)task.startDate!=null else task.dueDate!=null})
    }
}
data class PlannerPage<T>(val items:List<T>,val total:Int,val offset:Int){
    val hasMore get()=offset+items.size<total
}
data class TaskFilter(val listId:String?=null,val inboxOnly:Boolean=false,val status:TaskStatus?=null,
    val archived:Boolean=false,val dueFrom:LocalDate?=null,val dueThrough:LocalDate?=null){
    init{listId?.let(PlannerLimits::id);require(!inboxOnly||listId==null);PlannerLimits.date(dueFrom);PlannerLimits.date(dueThrough)
        require(dueFrom==null||dueThrough==null||dueFrom<=dueThrough)}
}
