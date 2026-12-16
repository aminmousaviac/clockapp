package ir.clockapp.engine.insights
import ir.clockapp.engine.alarm.AlarmEvent
import ir.clockapp.engine.smartwake.WakeEvent
object InsightExport{
    // Quote all fields and neutralize spreadsheet formula prefixes in user labels.
    private fun cell(s:String):String{
        val safe=if(s.trimStart().firstOrNull() in listOf('=','+','-','@','\t','\r','\n'))"'"+s else s
        return "\""+safe.replace("\"","\"\"")+"\""
    }
    fun csv(a:List<AlarmEvent>,w:List<WakeEvent>,since:Long,profile:String?):String=buildString{write(this,a,w,since,profile)}
    fun write(out:Appendable,a:List<AlarmEvent>,w:List<WakeEvent>,since:Long,profile:String?){
        with(out){
        append("\uFEFFsource,alarm_id,profile,session,check,outcome,scheduled_epoch_ms,event_epoch_ms\r\n")
        fun row(values:List<String>){append(values.joinToString(","){cell(it)});append("\r\n")}
        a.filter{!it.test&&!it.timer&&it.recordedAt>=since&&(profile==null||it.profileId==profile)}.forEach{
            row(listOf("alarm",it.id.toString(),it.profileId.orEmpty(),it.session.orEmpty(),it.checkIndex.toString(),it.outcome.name,it.scheduledAt.toString(),it.recordedAt.toString()))
        }
        w.filter{it.at>=since&&(profile==null||it.profileId==profile)}.forEach{
            row(listOf("wake","",it.title,it.session,it.checkIndex.toString(),it.outcome,it.targetAt.toString(),it.at.toString()))
        }
        }
    }
}
