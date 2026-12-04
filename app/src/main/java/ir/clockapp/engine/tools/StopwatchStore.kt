package ir.clockapp.engine.tools

import android.content.Context
import android.os.SystemClock
import org.json.JSONArray
import org.json.JSONObject

data class StopwatchState(val accumulated:Long=0,val started:Long=0,val running:Boolean=false,val boot:Int=-1,val laps:List<Long> = emptyList()){
    fun elapsed(now:Long)=accumulated+if(running)(now-started).coerceAtLeast(0)else 0L
}
object StopwatchStore{
    private fun prefs(c:Context)=c.applicationContext.getSharedPreferences("stopwatch_v1",Context.MODE_PRIVATE)
    fun read(c:Context):StopwatchState{
        val state=runCatching{
            val j=JSONObject(prefs(c).getString("state","{}"))
            val a=j.optJSONArray("laps")?:JSONArray()
            StopwatchState(j.optLong("accumulated"),j.optLong("started"),j.optBoolean("running"),j.optInt("boot",-1),List(a.length()){a.getLong(it)})
        }.getOrDefault(StopwatchState())
        val boot=TimerMath.boot(c)
        if(state.running&&((boot!=-1&&state.boot!=-1&&state.boot!=boot)||SystemClock.elapsedRealtime()<state.started)){
            val stopped=state.copy(running=false,started=0,boot=boot)
            save(c,stopped);return stopped
        }
        return state
    }
    fun save(c:Context,s:StopwatchState){
        val a=JSONArray();s.laps.forEach{a.put(it)}
        val j=JSONObject().put("accumulated",s.accumulated).put("started",s.started).put("running",s.running).put("boot",s.boot).put("laps",a)
        check(prefs(c).edit().putString("state",j.toString()).commit())
    }
    fun checkpoint(c:Context,s:StopwatchState,now:Long=SystemClock.elapsedRealtime())=
        if(s.running)s.copy(accumulated=s.elapsed(now),started=now,boot=TimerMath.boot(c))else s
}
