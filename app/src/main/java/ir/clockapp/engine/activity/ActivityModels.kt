package ir.clockapp.engine.activity

import java.time.LocalDate

enum class ActivityKind { WAKE, CHALLENGE, TASK, FOCUS, HABIT }
/** No private titles or challenge answers. Day is frozen at first successful observation. */
data class ActivityEvent(val kind:ActivityKind,val sourceId:String,val occurrenceId:String,
    val at:Long,val day:LocalDate,val value:Long=1,val onTime:Boolean=false){
    init{
        require(sourceId.isNotBlank()&&sourceId.length<=500&&occurrenceId.isNotBlank()&&occurrenceId.length<=500)
        require(at>=0&&value>=0&&day.year in 1900..2200)
    }
    val id get()=key(kind,sourceId,occurrenceId)
    companion object{fun key(kind:ActivityKind,sourceId:String,occurrenceId:String)=
        "${kind.name}:${sourceId.length}:$sourceId:$occurrenceId"}
}
object ActivityCatalog{
    const val VERSION=1
    /** Modest provisional XP. No bonus for waking before the target, elapsed rest or test alarms. */
    fun points(e:ActivityEvent):Int=when(e.kind){
        ActivityKind.WAKE->if(e.onTime)10 else 5
        ActivityKind.CHALLENGE->3
        ActivityKind.TASK->5
        ActivityKind.FOCUS->(e.value/300_000L).coerceIn(0,12).toInt()
        ActivityKind.HABIT->if(e.value>0)3 else 0
    }
    fun dailyCap(kind:ActivityKind)=when(kind){
        ActivityKind.WAKE->10
        ActivityKind.CHALLENGE->3
        ActivityKind.TASK->30
        ActivityKind.FOCUS->24
        ActivityKind.HABIT->15
    }
    fun credited(kind:ActivityKind,nominal:Long)=nominal.coerceIn(0L,dailyCap(kind).toLong())
    fun onTime(at:Long,target:Long)=target>0&&at>=0&&kotlin.math.abs(at-target)<=300_000L
}
data class ActivityPreferences(val enabled:Boolean=false,val notifications:Boolean=false,val enabledSince:Long=0)
data class ActivitySummary(val totalXp:Long,val activeEvents:Long,val todayXp:Long)
