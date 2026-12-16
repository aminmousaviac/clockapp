package ir.clockapp.engine.calendar

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/** Widget IDs belong to the launcher. Backups contain portable snapshots, not host IDs. */
data class WidgetTemplate(val id:String,val name:String,val clock:ClockOptions?=null,val prayer:PrayerWidgetOptions?=null,val calendar:CalendarWidgetOptions?=null,val dashboard:DashboardOptions?=null){
    init{require(id.isNotBlank()&&id.length<=200&&name.isNotBlank()&&name.length<=100);require(listOfNotNull(clock,prayer,calendar,dashboard).size==1)}
    /** Launcher templates must never carry source-device audio permissions into a backup. */
    fun portable()=copy(dashboard=dashboard?.let{o->o.copy(focusPreset=o.focusPreset.copy(sound=o.focusPreset.sound.copy(uri=null)))})
    val isPrayer get()=prayer!=null
    val kind get()=if(dashboard!=null)3 else if(calendar!=null)2 else if(prayer!=null)1 else 0
}
object WidgetTemplateCodec{
    const val LIMIT=60
    fun encode(items:List<WidgetTemplate>):JSONArray{
        require(items.size<=LIMIT&&items.map{it.id}.distinct().size==items.size)
        return JSONArray().apply{items.forEach{t->put(JSONObject().put("id",t.id).put("name",t.name)
            .put("clock",t.clock?.let(ClockOptionsStore::encode)?:JSONObject.NULL)
            .put("prayer",t.prayer?.let(PrayerWidgetCodec::encode)?:JSONObject.NULL).put("calendar",t.calendar?.let(CalendarWidgetCodec::encode)?:JSONObject.NULL).put("dashboard",t.dashboard?.let(DashboardCodec::encode)?:JSONObject.NULL))}}
    }
    fun decode(a:JSONArray):List<WidgetTemplate>{
        require(a.length()<=LIMIT)
        return List(a.length()){i->a.getJSONObject(i).let{j->WidgetTemplate(j.getString("id"),j.getString("name"),
            j.optJSONObject("clock")?.let(ClockOptionsStore::decode),j.optJSONObject("prayer")?.let(PrayerWidgetCodec::decode),j.optJSONObject("calendar")?.let(CalendarWidgetCodec::decode),j.optJSONObject("dashboard")?.let(DashboardCodec::decode))}}
            .also{require(it.map{p->p.id}.distinct().size==it.size)}
    }
    fun merge(old:List<WidgetTemplate>,incoming:List<WidgetTemplate>):List<WidgetTemplate>{
        val added=incoming.distinctBy{it.copy(id="compare")}.filter{n->old.none{it.copy(id="compare")==n.copy(id="compare")}}
        require(old.size+added.size<=LIMIT){"Widget template library full"}
        return old+added.map{it.copy(id=UUID.randomUUID().toString())}
    }
}
object WidgetProfiles{
    private fun prefs(c:Context)=c.applicationContext.getSharedPreferences("widget_profiles_v1",Context.MODE_PRIVATE)
    fun name(c:Context,id:Int)=prefs(c).getString("name_$id","").orEmpty()
    fun saveName(c:Context,id:Int,name:String){require(id>0&&name.length<=100);check(prefs(c).edit().putString("name_$id",name.trim()).commit())}
    fun prayer(c:Context,id:Int)=runCatching{PrayerWidgetCodec.decode(JSONObject(prefs(c).getString("prayer_$id","{}")!!))}.getOrDefault(PrayerWidgetOptions())
    fun savePrayer(c:Context,id:Int,name:String,o:PrayerWidgetOptions){
        require(id>0&&name.length<=100)
        check(prefs(c).edit().putString("name_$id",name.trim()).putString("prayer_$id",PrayerWidgetCodec.encode(o).toString()).commit())
    }
    fun calendar(c:Context,id:Int)=runCatching{CalendarWidgetCodec.decode(JSONObject(prefs(c).getString("calendar_$id","{}")!!))}.getOrDefault(CalendarWidgetOptions())
    fun saveCalendar(c:Context,id:Int,name:String,o:CalendarWidgetOptions){
        require(id>0&&name.length<=100)
        check(prefs(c).edit().putString("name_$id",name.trim()).putString("calendar_$id",CalendarWidgetCodec.encode(o).toString()).remove("calendar_anchor_$id").commit())
    }
    fun calendarAnchor(c:Context,id:Int):java.time.LocalDate?=prefs(c).getString("calendar_anchor_$id",null)?.let{runCatching{java.time.LocalDate.parse(it).coerceIn(PlannerDates.min,PlannerDates.max)}.getOrNull()}
    fun saveCalendarAnchor(c:Context,id:Int,date:java.time.LocalDate?){require(id>0);check(prefs(c).edit().putString("calendar_anchor_$id",date?.toString()).commit())}
    fun dashboard(c:Context,id:Int)=DashboardCodec.decode(JSONObject(prefs(c).getString("dashboard_$id","{}")!!))
    fun saveDashboard(c:Context,id:Int,name:String,o:DashboardOptions){require(id>0&&name.length<=100);check(prefs(c).edit().putString("name_$id",name.trim()).putString("dashboard_$id",DashboardCodec.encode(o).toString()).commit())}
    fun delete(c:Context,id:Int){prefs(c).edit().remove("name_$id").remove("prayer_$id").remove("calendar_$id").remove("calendar_anchor_$id").remove("dashboard_$id").apply()}
    /** Host-provided mapping only; snapshot before writing so overlapping IDs are safe.
     * Keep source keys: a different live host may still own one of those IDs. */
    @Synchronized fun restoreIds(c:Context,old:IntArray,new:IntArray,kind:Int){
        require(old.size==new.size&&old.all{it>0}&&new.all{it>0}&&new.distinct().size==new.size)
        val p=prefs(c)
        val prefixes=listOf("name_",when(kind){0->"name_";1->"prayer_";2->"calendar_";3->"dashboard_";else->error("kind")}).distinct()
        val snapshot=old.map{id->prefixes.associateWith{prefix->p.getString(prefix+id,null)}}
        val editor=p.edit()
        new.forEachIndexed{i,id->snapshot[i].forEach{(prefix,value)->if(value!=null)editor.putString(prefix+id,value)}}
        check(editor.commit())
    }
    fun templates(c:Context)=runCatching{WidgetTemplateCodec.decode(JSONArray(prefs(c).getString("templates","[]")!!))}.getOrDefault(emptyList())
    @Synchronized fun saveTemplate(c:Context,t:WidgetTemplate){
        val old=templates(c);val next=if(old.any{it.id==t.id})old.map{if(it.id==t.id)t else it}else old+t
        check(prefs(c).edit().putString("templates",WidgetTemplateCodec.encode(next).toString()).commit())
    }
    @Synchronized fun deleteTemplate(c:Context,id:String){check(prefs(c).edit().putString("templates",WidgetTemplateCodec.encode(templates(c).filterNot{it.id==id}).toString()).commit())}
    @Synchronized fun merge(c:Context,incoming:List<WidgetTemplate>){check(prefs(c).edit().putString("templates",WidgetTemplateCodec.encode(WidgetTemplateCodec.merge(templates(c),incoming)).toString()).commit())}
}
