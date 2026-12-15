package ir.clockapp.engine.calendar

import org.json.JSONObject

enum class CalendarWidgetLayout { DATE, MONTH, AGENDA, WEEK, AUTO }
data class CalendarWidgetOptions(val layout:CalendarWidgetLayout=CalendarWidgetLayout.AUTO,val solar:Boolean=true,
    val language:WidgetLanguage=WidgetLanguage.FOLLOW_APP,val digits:ClockDigits?=null,
    val showOccasions:Boolean=true,val showPersonal:Boolean=false,val showLunar:Boolean=false,
    val background:Int=0xff0b1220.toInt(),val foreground:Int=0xfff1f5f9.toInt(),val accent:Int=0xff8bc5ff.toInt(),
    val opacity:Int=100,val corner:Int=18,val textScale:Int=100,val showSecondary:Boolean=false,val design:WidgetDesign=WidgetDesign.CLASSIC,val showSettings:Boolean=true){
    init{require(opacity in 0..100&&corner in 0..32&&textScale in 70..120)}
    fun fa(app:Boolean)=when(language){WidgetLanguage.FOLLOW_APP->app;WidgetLanguage.PERSIAN->true;WidgetLanguage.ENGLISH->false}
    fun digitMode(app:Boolean)=digits?:if(fa(app))ClockDigits.PERSIAN else ClockDigits.LATIN
}
object CalendarWidgetCodec{
    fun encode(o:CalendarWidgetOptions)=JSONObject().put("layout",o.layout.name).put("solar",o.solar).put("language",o.language.name)
        .put("digits",o.digits?.name?:JSONObject.NULL).put("occasions",o.showOccasions).put("personal",o.showPersonal)
        .put("lunar",o.showLunar).put("bg",o.background).put("fg",o.foreground).put("accent",o.accent)
        .put("opacity",o.opacity).put("corner",o.corner).put("scale",o.textScale).put("secondary",o.showSecondary).put("design",o.design.name).put("settings",o.showSettings)
    fun decode(j:JSONObject):CalendarWidgetOptions{
        val d=CalendarWidgetOptions()
        return CalendarWidgetOptions(CalendarWidgetLayout.entries.firstOrNull{it.name==j.optString("layout")}?:d.layout,j.optBoolean("solar",true),
            WidgetLanguage.entries.firstOrNull{it.name==j.optString("language")}?:d.language,ClockDigits.entries.firstOrNull{it.name==j.optString("digits")},
            j.optBoolean("occasions",true),j.optBoolean("personal"),j.optBoolean("lunar"),j.optInt("bg",d.background) or 0xff000000.toInt(),
            j.optInt("fg",d.foreground) or 0xff000000.toInt(),j.optInt("accent",d.accent) or 0xff000000.toInt(),
            j.optInt("opacity",100).coerceIn(0,100),j.optInt("corner",18).coerceIn(0,32),j.optInt("scale",100).coerceIn(70,120),j.optBoolean("secondary",false),WidgetDesign.entries.firstOrNull{it.name==j.optString("design")}?:WidgetDesign.CLASSIC,j.optBoolean("settings",true))
    }
}
