package ir.clockapp.engine.tools

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

data class TimerPreset(val id:String,val name:String,val duration:Long,val volume:Int=100,val vibrate:Boolean=true){
    init{require(id.isNotBlank()&&id.length<=200&&name.isNotBlank()&&name.length<=100&&duration in 1000..359_999_000L&&volume in 1..100)}
}
data class StopwatchRecord(val id:String,val title:String,val at:Long,val duration:Long,val laps:List<Long>){
    init{require(id.isNotBlank()&&id.length<=200&&title.isNotBlank()&&title.length<=100&&at>0&&duration>=0&&laps.size<=500&&laps.all{it in 0..duration}&&laps.zipWithNext().all{it.first<=it.second})}
}
object TimeToolCodec{
    fun presets(items:List<TimerPreset>)=JSONArray().apply{require(items.size<=50&&items.distinctBy{it.id}.size==items.size);items.forEach{put(JSONObject().put("id",it.id).put("name",it.name).put("duration",it.duration).put("volume",it.volume).put("vibrate",it.vibrate))}}
    fun presets(a:JSONArray):List<TimerPreset>{require(a.length()<=50);return List(a.length()){i->a.getJSONObject(i).let{TimerPreset(it.getString("id"),it.getString("name"),it.getLong("duration"),it.optInt("volume",100),it.optBoolean("vibrate",true))}}.also{require(it.distinctBy{p->p.id}.size==it.size)}}
    fun records(items:List<StopwatchRecord>)=JSONArray().apply{require(items.size<=100&&items.distinctBy{it.id}.size==items.size);items.forEach{put(JSONObject().put("id",it.id).put("title",it.title).put("at",it.at).put("duration",it.duration).put("laps",JSONArray(it.laps))) }}
    fun records(a:JSONArray):List<StopwatchRecord>{require(a.length()<=100);return List(a.length()){i->a.getJSONObject(i).let{j->val l=j.getJSONArray("laps");require(l.length()<=500);StopwatchRecord(j.getString("id"),j.getString("title"),j.getLong("at"),j.getLong("duration"),List(l.length()){l.getLong(it)})}}.also{require(it.distinctBy{r->r.id}.size==it.size)}}
}
object TimeToolLibrary{
    private fun prefs(c:Context)=c.applicationContext.getSharedPreferences("time_tool_library_v1",Context.MODE_PRIVATE)
    fun presets(c:Context)=runCatching{TimeToolCodec.presets(JSONArray(prefs(c).getString("presets","[]")!!))}.getOrDefault(emptyList())
    fun records(c:Context)=runCatching{TimeToolCodec.records(JSONArray(prefs(c).getString("records","[]")!!))}.getOrDefault(emptyList())
    @Synchronized fun save(c:Context,p:TimerPreset){check(prefs(c).edit().putString("presets",TimeToolCodec.presets(presets(c).filterNot{it.id==p.id}+p).toString()).commit())}
    @Synchronized fun deletePreset(c:Context,id:String){check(prefs(c).edit().putString("presets",TimeToolCodec.presets(presets(c).filterNot{it.id==id}).toString()).commit())}
    @Synchronized fun save(c:Context,r:StopwatchRecord){check(prefs(c).edit().putString("records",TimeToolCodec.records(records(c).filterNot{it.id==r.id}+r).toString()).commit())}
    @Synchronized fun deleteRecord(c:Context,id:String){check(prefs(c).edit().putString("records",TimeToolCodec.records(records(c).filterNot{it.id==id}).toString()).commit())}
    @Synchronized fun merge(c:Context,p:List<TimerPreset>,r:List<StopwatchRecord>){
        val ps=(presets(c)+p.map{it.copy(id=UUID.randomUUID().toString())}).distinctBy{it.copy(id="compare")}
        val rs=(records(c)+r.map{it.copy(id=UUID.randomUUID().toString())}).distinctBy{it.copy(id="compare")}
        check(prefs(c).edit().putString("presets",TimeToolCodec.presets(ps).toString()).putString("records",TimeToolCodec.records(rs).toString()).commit())
    }
}
