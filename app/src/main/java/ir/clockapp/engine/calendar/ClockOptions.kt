package ir.clockapp.engine.calendar

import android.content.Context
import org.json.JSONObject

enum class ClockFaceStyle { FLIP, CLEAN, ANALOG }
enum class WidgetDigitalStyle { TILES, UNIFIED, MINIMAL }
enum class WidgetTextAlignment { CENTER, START, END }
enum class AnalogStyle { SEPIDEH, MINIMAL, CLASSIC, AMOLED }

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
    val opacity:Int=100,
    val face:ClockFaceStyle=ClockFaceStyle.FLIP,
    val gap:Int=6,val corner:Int=12,val margin:Int=6,val animationMs:Int=440,
    val analogStyle:AnalogStyle=AnalogStyle.SEPIDEH,
    val primaryZone:String?=null,val secondaryZone:String?=null,
    val widgetDigitalStyle:WidgetDigitalStyle=WidgetDigitalStyle.TILES,
    val widgetAlignment:WidgetTextAlignment=WidgetTextAlignment.CENTER,
    val widgetDigitScale:Int=100,val widgetDesign:WidgetDesign=WidgetDesign.CLASSIC,val widgetShowSettings:Boolean=true
){init{require(opacity in 0..100&&gap in 2..12&&corner in 0..24&&margin in 2..12&&animationMs in listOf(0,250,440,700)&&widgetDigitScale in 70..100)}}
object ClockOptionsStore{
    private fun prefs(c:Context)=c.applicationContext.getSharedPreferences("clock_display_v1",Context.MODE_PRIVATE)
    fun read(c:Context,key:String="clock"):ClockOptions=runCatching{decode(JSONObject(prefs(c).getString(key,"{}")))}.getOrDefault(ClockOptions())
    fun decode(j:JSONObject):ClockOptions =
        ClockOptions(CalendarMode.valueOf(j.optString("calendar","PERSIAN")),ClockDigits.valueOf(j.optString("digits","LATIN")),
            DateStyle.valueOf(j.optString("style","FULL")),j.optBoolean("twelve"),j.optBoolean("seconds"),j.optBoolean("date",true),
            j.optBoolean("nextAlarm"),j.optBoolean("fa",true),j.optInt("fg",0xFFFFFFFF.toInt()),j.optInt("panel",0xFF25252A.toInt()),
            j.optInt("bg",0xFF15151A.toInt()),j.optInt("opacity",100),
            runCatching{ClockFaceStyle.valueOf(j.optString("face","FLIP"))}.getOrDefault(ClockFaceStyle.FLIP),
            j.optInt("gap",6).coerceIn(2,12),j.optInt("corner",12).coerceIn(0,24),j.optInt("margin",6).coerceIn(2,12),
            j.optInt("animationMs",440).takeIf{it in listOf(0,250,440,700)}?:440,
            runCatching{AnalogStyle.valueOf(j.optString("analogStyle","SEPIDEH"))}.getOrDefault(AnalogStyle.SEPIDEH),
            WidgetZones.valid(j.optString("primaryZone").takeIf{it.isNotBlank()}),WidgetZones.valid(j.optString("secondaryZone").takeIf{it.isNotBlank()}),
            runCatching{WidgetDigitalStyle.valueOf(j.optString("widgetDigitalStyle","TILES"))}.getOrDefault(WidgetDigitalStyle.TILES),
            runCatching{WidgetTextAlignment.valueOf(j.optString("widgetAlignment","CENTER"))}.getOrDefault(WidgetTextAlignment.CENTER),
            j.optInt("widgetDigitScale",100).coerceIn(70,100),WidgetDesign.entries.firstOrNull{it.name==j.optString("widgetDesign")}?:WidgetDesign.CLASSIC,j.optBoolean("widgetShowSettings",true))
    fun encode(value:ClockOptions)=JSONObject().put("calendar",value.calendar.name).put("digits",value.digits.name).put("style",value.dateStyle.name)
            .put("twelve",value.twelve).put("seconds",value.seconds).put("date",value.date).put("nextAlarm",value.nextAlarm)
            .put("fa",value.fa).put("fg",value.foreground).put("panel",value.panel).put("bg",value.background).put("opacity",value.opacity)
            .put("face",value.face.name).put("gap",value.gap).put("corner",value.corner).put("margin",value.margin).put("animationMs",value.animationMs).put("analogStyle",value.analogStyle.name)
            .put("primaryZone",WidgetZones.valid(value.primaryZone)?:JSONObject.NULL).put("secondaryZone",WidgetZones.valid(value.secondaryZone)?:JSONObject.NULL)
            .put("widgetDigitalStyle",value.widgetDigitalStyle.name).put("widgetAlignment",value.widgetAlignment.name).put("widgetDigitScale",value.widgetDigitScale).put("widgetDesign",value.widgetDesign.name).put("widgetShowSettings",value.widgetShowSettings)
    fun save(c:Context,value:ClockOptions,key:String="clock"){
        check(prefs(c).edit().putString(key,encode(value).toString()).commit())
    }
    fun widgetTemplates(c:Context):List<ClockOptions> = runCatching{
        val a=org.json.JSONArray(prefs(c).getString("widget_templates","[]"))
        List(a.length().coerceAtMost(30)){decode(a.getJSONObject(it))}
    }.getOrDefault(emptyList())
    fun saveWidgetTemplates(c:Context,values:List<ClockOptions>){
        val a=org.json.JSONArray();values.distinct().take(30).forEach{a.put(encode(it))}
        check(prefs(c).edit().putString("widget_templates",a.toString()).commit())
    }
    @Synchronized fun restoreWidgetIds(c:Context,old:IntArray,new:IntArray){
        require(old.size==new.size&&old.all{it>0}&&new.all{it>0}&&new.distinct().size==new.size)
        val p=prefs(c);val snapshot=old.map{p.getString("widget_$it",null)}
        val editor=p.edit();new.forEachIndexed{i,id->snapshot[i]?.let{editor.putString("widget_$id",it)}}
        check(editor.commit())
    }
    fun delete(c:Context,key:String){prefs(c).edit().remove(key).apply()}
}
