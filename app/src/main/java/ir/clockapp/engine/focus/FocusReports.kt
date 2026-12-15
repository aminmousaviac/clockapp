package ir.clockapp.engine.focus

import ir.clockapp.engine.habits.HabitUnit
import java.time.LocalDate
import java.time.LocalDateTime

data class FocusReport(val totalMs:Long,val restMs:Long,val completed:Int,val incomplete:Int,val interruptions:Long,
    val days:Map<LocalDate,Long>,val taskMs:Map<String,Long>,val projectMs:Map<String,Long>,val hours:List<Long>){
    val sessions get()=completed+incomplete
    val averageMs get()=if(sessions==0)0 else totalMs/sessions
}
class FocusReportBuilder(from:LocalDate,through:LocalDate,private val civil:(Long)->LocalDateTime){
    private val days=generateSequence(from){it.plusDays(1)}.takeWhile{it<=through}.associateWith{0L}.toMutableMap()
    private val tasks=mutableMapOf<String,Long>();private val projects=mutableMapOf<String,Long>()
    private val hours=MutableList(24){0L}
    private var total=0L;private var rest=0L;private var complete=0;private var incomplete=0;private var interruptions=0L
    fun add(s:FocusSession){
        require(!s.active)
        val dt=civil(requireNotNull(s.finishedAt))
        if(dt.toLocalDate() !in days)return
        total+=s.focusMs;rest+=s.restMs;interruptions+=s.interruptions.sumOf{it.count.toLong()}
        if(s.status==FocusStatus.COMPLETED)complete++ else incomplete++
        val day=dt.toLocalDate();days[day]=days.getValue(day)+s.focusMs
        hours[dt.hour]+=s.focusMs
        s.link.taskId?.let{tasks[it]=(tasks[it]?:0)+s.focusMs}
        s.link.projectId?.let{projects[it]=(projects[it]?:0)+s.focusMs}
    }
    fun build()=FocusReport(total,rest,complete,incomplete,interruptions,days.toMap(),tasks.toMap(),projects.toMap(),hours.toList())
}
object FocusReports{
    fun creditAmount(s:FocusSession,unit:HabitUnit):Int=if(s.active||s.focusMs<=0)0 else when(unit){
        HabitUnit.COUNT->if(s.status==FocusStatus.COMPLETED)1 else 0
        HabitUnit.TIME->(s.focusMs/1000).coerceAtMost(31L*86400).toInt()
    }
    const val csvHeader="id,title,started_epoch_ms,finished_epoch_ms,focus_ms,rest_ms,status,task_id,project_id,habit_id,tags\r\n"
    // Neutralize spreadsheet formulas in user-supplied values, then quote RFC4180 fields.
    private fun cell(s:String):String{
        val safe=if(s.trimStart().firstOrNull() in listOf('=','+','-','@')||s.startsWith('\t')||s.startsWith('\r'))"'"+s else s
        return "\""+safe.replace("\"","\"\"")+"\""
    }
    fun csvRow(s:FocusSession)=listOf(s.id,s.title,s.startedAt.toString(),s.finishedAt.toString(),s.focusMs.toString(),s.restMs.toString(),
        s.status.name,s.link.taskId.orEmpty(),s.link.projectId.orEmpty(),s.link.habitId.orEmpty(),s.link.tags.sorted().joinToString("|"))
        .joinToString(",",transform=::cell)+"\r\n"
}
