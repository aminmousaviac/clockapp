package ir.clockapp.engine.planner

import java.time.LocalDate
import java.util.Locale

enum class PlannerSort { TITLE, DUE, PRIORITY, UPDATED }
enum class SearchScope { ACTIVE, DONE, ARCHIVE, ALL }
enum class BulkTaskAction { COMPLETE, REOPEN, ARCHIVE, RESTORE, MOVE_LIST, DELETE }
data class PlannerSearchFilter(val text:String="",val scope:SearchScope=SearchScope.ACTIVE,
    val priority:TaskPriority?=null,val listId:String?=null,val from:LocalDate?=null,
    val through:LocalDate?=null,val sort:PlannerSort=PlannerSort.DUE){
    init{require(text.length<=150);require(from==null||through==null||through>=from)}
}
object PlannerSearchPolicy{
    fun normalize(s:String)=s.lowercase(Locale.ROOT).replace('ي','ی').replace('ى','ی').replace('ك','ک')
        .replace("\u200c","").replace("\u0640","").trim()
    fun matches(query:String,vararg fields:String)=normalize(query).split(Regex("\\s+")).filter{it.isNotBlank()}
        .all{word->fields.any{normalize(it).contains(word)}}
    fun bulkValue(t:PlannerTask,action:BulkTaskAction,listId:String?,now:Long):PlannerTask{
        val at=maxOf(now,t.updatedAt)
        return when(action){
            BulkTaskAction.COMPLETE->t.copy(status=TaskStatus.COMPLETED,completedAt=t.completedAt?:at,updatedAt=at)
            BulkTaskAction.REOPEN->t.copy(status=TaskStatus.OPEN,completedAt=null,updatedAt=at)
            BulkTaskAction.ARCHIVE->t.copy(archivedAt=t.archivedAt?:at,updatedAt=at)
            BulkTaskAction.RESTORE->t.copy(archivedAt=null,updatedAt=at)
            BulkTaskAction.MOVE_LIST->t.copy(listId=listId,updatedAt=at)
            BulkTaskAction.DELETE->error("Delete requires explicit repository operation")
        }
    }
}
