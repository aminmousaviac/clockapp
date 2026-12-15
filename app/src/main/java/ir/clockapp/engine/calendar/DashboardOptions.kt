package ir.clockapp.engine.calendar

import ir.clockapp.engine.focus.*
import org.json.JSONObject
import java.time.LocalDate
import java.time.temporal.ChronoUnit

enum class DashboardKind { TODAY, TASKS, HABITS, FOCUS, COUNTDOWN }
data class DashboardOptions(val kind:DashboardKind=DashboardKind.TODAY,
    val theme:WidgetTheme=WidgetTheme.MIDNIGHT,val showPrivate:Boolean=false,val showSettings:Boolean=true,
    val language:WidgetLanguage=WidgetLanguage.FOLLOW_APP,val rows:Int=3,
    val countdownDate:LocalDate?=null,val countdownName:String="",val focusPreset:FocusPreset=FocusPresets.pomodoro(),
    val habitId:String?=null,val listId:String?=null){
    init{require(rows in 1..5&&countdownName.length<=100);require(countdownDate==null||countdownDate in PlannerDates.min..PlannerDates.max)
        require(listOfNotNull(habitId,listId).all{it.isNotBlank()&&it.length<=200})}
    fun fa(app:Boolean)=when(language){WidgetLanguage.FOLLOW_APP->app;WidgetLanguage.PERSIAN->true;WidgetLanguage.ENGLISH->false}
}
object DashboardCodec{
    fun encode(o:DashboardOptions)=JSONObject().put("v",1).put("kind",o.kind.name).put("theme",o.theme.name)
        .put("private",o.showPrivate).put("settings",o.showSettings).put("language",o.language.name).put("rows",o.rows)
        .put("date",o.countdownDate?.toString()?:JSONObject.NULL).put("title",o.countdownName)
        .put("preset",FocusCodec.preset(o.focusPreset)).put("habit",o.habitId?:JSONObject.NULL).put("list",o.listId?:JSONObject.NULL)
    fun decode(j:JSONObject):DashboardOptions{
        require(j.optInt("v",1)==1)
        return DashboardOptions(DashboardKind.entries.firstOrNull{it.name==j.optString("kind")}?:DashboardKind.TODAY,
            WidgetTheme.entries.firstOrNull{it.name==j.optString("theme")}?:WidgetTheme.MIDNIGHT,
            j.optBoolean("private"),j.optBoolean("settings",true),WidgetLanguage.entries.firstOrNull{it.name==j.optString("language")}?:WidgetLanguage.FOLLOW_APP,
            j.optInt("rows",3).coerceIn(1,5),if(j.isNull("date"))null else LocalDate.parse(j.getString("date")),
            j.optString("title",""),j.optJSONObject("preset")?.let(FocusCodec::preset)?:FocusPresets.pomodoro(),
            if(j.isNull("habit"))null else j.getString("habit"),if(j.isNull("list"))null else j.getString("list"))
    }
}
object DashboardPolicy{
    fun days(today:LocalDate,target:LocalDate)=ChronoUnit.DAYS.between(today,target)
    fun rowCount(o:DashboardOptions,w:Float,h:Float,font:Float,controls:Boolean):Int{
        val scale=font.coerceAtLeast(1f)
        val room=h-16-26*scale-(if(controls)40 else 0)
        return (room/(22*scale)).toInt().coerceIn(0,if(w<140)1 else o.rows)
    }
    fun canControl(w:Float,h:Float,font:Float)=w>=170f*font.coerceAtLeast(1f)&&h>=120f*font.coerceAtLeast(1f)
}
