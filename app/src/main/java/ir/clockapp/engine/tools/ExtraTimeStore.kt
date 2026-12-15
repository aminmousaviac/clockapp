package ir.clockapp.engine.tools

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

object ExtraTimeStore{
    const val MAX_COUNTDOWNS=20
    private fun prefs(c:Context)=c.applicationContext.getSharedPreferences("sepideh_extras_v1",Context.MODE_PRIVATE)
    fun countdowns(c:Context):List<EventCountdown>{
        val a=JSONArray(prefs(c).getString("countdowns","[]"))
        require(a.length()<=MAX_COUNTDOWNS)
        return List(a.length()){i->a.getJSONObject(i).let{EventCountdown(it.getString("id"),it.getString("title"),LocalDate.parse(it.getString("date")),it.getInt("minute"))}}
            .also{require(it.map{v->v.id}.distinct().size==it.size)}
    }
    @Synchronized fun saveCountdowns(c:Context,items:List<EventCountdown>){
        require(items.size<=MAX_COUNTDOWNS&&items.map{it.id}.distinct().size==items.size)
        val a=JSONArray();items.forEach{a.put(JSONObject().put("id",it.id).put("title",it.title).put("date",it.date.toString()).put("minute",it.minute))}
        check(prefs(c).edit().putString("countdowns",a.toString()).commit())
    }
    fun hasBedtime(c:Context)=prefs(c).contains("bedtime_enabled")
    fun bedtime(c:Context)=BedtimeConfig(prefs(c).getBoolean("bedtime_enabled",false),prefs(c).getInt("bedtime_minute",1350))
    fun saveBedtime(c:Context,value:BedtimeConfig){
        check(prefs(c).edit().putBoolean("bedtime_enabled",value.enabled).putInt("bedtime_minute",value.minute).putLong("bedtime_planned",0).commit())
    }
    fun planned(c:Context)=prefs(c).getLong("bedtime_planned",0)
    fun setPlanned(c:Context,at:Long){check(prefs(c).edit().putLong("bedtime_planned",at).commit())}
    fun deliveredDate(c:Context)=prefs(c).getString("bedtime_last_date",null)
    fun markDelivered(c:Context,date:String)=prefs(c).edit().putString("bedtime_last_date",date).commit()
}
