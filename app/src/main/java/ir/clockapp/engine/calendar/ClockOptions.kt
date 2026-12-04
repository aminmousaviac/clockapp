package ir.clockapp.engine.calendar

import android.content.Context
import org.json.JSONObject

data class ClockOptions(
    val calendar:CalendarMode=CalendarMode.PERSIAN,
    val digits:ClockDigits=ClockDigits.LATIN,
    val dateStyle:DateStyle=DateStyle.FULL,
    val twelve:Boolean=false,
    val seconds:Boolean=false,
    val date:Boolean=true,
    val nextAlarm:Boolean=false,
    val fa:Boolean=true,
    val foreground:Int=0xFFFFFFFF.toInt(),
    val panel:Int=0xFF25252A.toInt(),
    val background:Int=0xFF15151A.toInt(),
    val opacity:Int=100
){init{require(opacity in 0..100)}}
object ClockOptionsStore{
    private fun prefs(c:Context)=c.applicationContext.getSharedPreferences("clock_display_v1",Context.MODE_PRIVATE)
    fun read(c:Context,key:String="clock"):ClockOptions=runCatching{
        val j=JSONObject(prefs(c).getString(key,"{}"))
        ClockOptions(CalendarMode.valueOf(j.optString("calendar","PERSIAN")),ClockDigits.valueOf(j.optString("digits","LATIN")),
            DateStyle.valueOf(j.optString("style","FULL")),j.optBoolean("twelve"),j.optBoolean("seconds"),j.optBoolean("date",true),
            j.optBoolean("nextAlarm"),j.optBoolean("fa",true),j.optInt("fg",0xFFFFFFFF.toInt()),j.optInt("panel",0xFF25252A.toInt()),
            j.optInt("bg",0xFF15151A.toInt()),j.optInt("opacity",100))
    }.getOrDefault(ClockOptions())
    fun save(c:Context,value:ClockOptions,key:String="clock"){
        val j=JSONObject().put("calendar",value.calendar.name).put("digits",value.digits.name).put("style",value.dateStyle.name)
            .put("twelve",value.twelve).put("seconds",value.seconds).put("date",value.date).put("nextAlarm",value.nextAlarm)
            .put("fa",value.fa).put("fg",value.foreground).put("panel",value.panel).put("bg",value.background).put("opacity",value.opacity)
        check(prefs(c).edit().putString(key,j.toString()).commit())
    }
    fun delete(c:Context,key:String){prefs(c).edit().remove(key).apply()}
}
