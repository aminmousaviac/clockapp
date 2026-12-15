package ir.clockapp.engine.tools

import org.json.JSONArray
import org.json.JSONObject

data class TimerPreset(val id:String,val name:String,val duration:Long,val volume:Int=100,val vibrate:Boolean=true){
    init{require(id.isNotBlank()&&id.length<=200&&name.isNotBlank()&&name.length<=100&&duration in 1000..359_999_000L&&volume in 1..100)}
}
data class StopwatchRecord(val id:String,val title:String,val at:Long,val duration:Long,val laps:List<Long>){
    init{require(id.isNotBlank()&&id.length<=200&&title.isNotBlank()&&title.length<=100&&at>0&&duration>=0&&laps.size<=500&&laps.all{it in 0..duration}&&laps.zipWithNext().all{it.first<=it.second})}
}
object TimeToolCodec{
    const val PRESET_LIMIT=1000
    const val RECORD_LIMIT=10000
    fun presets(items:List<TimerPreset>)=JSONArray().apply{require(items.size<=PRESET_LIMIT&&items.distinctBy{it.id}.size==items.size);items.forEach{put(JSONObject().put("id",it.id).put("name",it.name).put("duration",it.duration).put("volume",it.volume).put("vibrate",it.vibrate))}}
    fun presets(a:JSONArray):List<TimerPreset>{require(a.length()<=PRESET_LIMIT);return List(a.length()){i->a.getJSONObject(i).let{TimerPreset(it.getString("id"),it.getString("name"),it.getLong("duration"),it.optInt("volume",100),it.optBoolean("vibrate",true))}}.also{require(it.distinctBy{p->p.id}.size==it.size)}}
    fun records(items:List<StopwatchRecord>)=JSONArray().apply{require(items.size<=RECORD_LIMIT&&items.distinctBy{it.id}.size==items.size);items.forEach{put(JSONObject().put("id",it.id).put("title",it.title).put("at",it.at).put("duration",it.duration).put("laps",JSONArray(it.laps))) }}
    fun records(a:JSONArray):List<StopwatchRecord>{require(a.length()<=RECORD_LIMIT);return List(a.length()){i->a.getJSONObject(i).let{j->val l=j.getJSONArray("laps");require(l.length()<=500);StopwatchRecord(j.getString("id"),j.getString("title"),j.getLong("at"),j.getLong("duration"),List(l.length()){l.getLong(it)})}}.also{require(it.distinctBy{r->r.id}.size==it.size)}}
}
