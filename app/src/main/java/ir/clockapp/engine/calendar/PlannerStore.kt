package ir.clockapp.engine.calendar

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.util.UUID
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

object PlannerCodec{
    const val LIMIT=500
    fun encode(e:PlannerEvent)=JSONObject().put("id",e.id).put("title",e.title).put("date",e.date.toString())
        .put("start",e.startMinute?:JSONObject.NULL).put("end",e.endMinute?:JSONObject.NULL).put("notes",e.notes)
        .put("category",e.category.name).put("color",e.color).put("repeat",e.repeat.name).put("basis",e.basis.name)
        .put("shortMonth",e.shortMonth.name).put("until",e.until?.toString()?:JSONObject.NULL)
        .put("reminders",JSONArray(e.reminders.sorted())).put("enabled",e.remindersEnabled)
        .put("exceptions",JSONArray(e.exceptions.sorted().map{it.toString()}))
    fun decode(j:JSONObject):PlannerEvent{
        fun int(k:String)=if(j.isNull(k))null else j.getInt(k)
        val a=j.optJSONArray("reminders")?:JSONArray();require(a.length()<=5)
        val x=j.optJSONArray("exceptions")?:JSONArray();require(x.length()<=730)
        return PlannerEvent(j.getString("id"),j.getString("title"),LocalDate.parse(j.getString("date")),int("start"),int("end"),
            j.optString("notes"),EventCategory.valueOf(j.optString("category","EVENT")),j.optInt("color",0xff7861c7.toInt()),
            EventRepeat.valueOf(j.optString("repeat","NONE")),RepeatCalendar.valueOf(j.optString("basis","SOLAR")),
            ShortMonthRule.valueOf(j.optString("shortMonth","LAST_DAY")),if(j.isNull("until"))null else LocalDate.parse(j.getString("until")),
            (0 until a.length()).map{a.getInt(it)}.toSet(),j.optBoolean("enabled",true),(0 until x.length()).map{LocalDate.parse(x.getString(it))}.toSet())
    }
    fun encodeAll(items:List<PlannerEvent>):JSONArray{
        require(items.size<=LIMIT&&items.map{it.id}.distinct().size==items.size)
        return JSONArray().apply{items.forEach{put(encode(it))}}
    }
    fun decodeAll(a:JSONArray):List<PlannerEvent>{
        require(a.length()<=LIMIT)
        return List(a.length()){decode(a.getJSONObject(it))}.also{require(it.map{e->e.id}.distinct().size==it.size)}
    }
    fun merge(old:List<PlannerEvent>,incoming:List<PlannerEvent>):List<PlannerEvent>{
        val copy=incoming.map{it.copy(remindersEnabled=false)}
        fun content(e:PlannerEvent)=e.copy(id="compare",remindersEnabled=false)
        val existing=old.map(::content).toSet()
        val added=copy.distinctBy(::content).filter{content(it) !in existing}.map{it.copy(id=UUID.randomUUID().toString())}
        require(old.size+added.size<=LIMIT)
        return old+added
    }
}
object PlannerStore{
    private fun prefs(c:Context)=c.applicationContext.getSharedPreferences("personal_calendar_v1",Context.MODE_PRIVATE)
    private val changes=MutableStateFlow(0)
    val revision=changes.asStateFlow()
    @Synchronized fun events(c:Context)=PlannerCodec.decodeAll(JSONArray(prefs(c).getString("events","[]")!!))
    private fun write(c:Context,events:List<PlannerEvent>){
        check(prefs(c).edit().putString("events",PlannerCodec.encodeAll(events).toString()).commit());changes.value++
    }
    @Synchronized fun save(c:Context,e:PlannerEvent){write(c,events(c).filterNot{it.id==e.id}+e)}
    @Synchronized fun delete(c:Context,id:String){write(c,events(c).filterNot{it.id==id})}
    @Synchronized fun exception(c:Context,id:String,date:LocalDate,replacement:PlannerEvent?){
        val old=events(c);val e=old.first{it.id==id};require(e.repeat!=EventRepeat.NONE&&e.occurs(date))
        require(replacement==null||replacement.id!=id&&replacement.repeat==EventRepeat.NONE)
        write(c,old.map{if(it.id==id)it.copy(exceptions=it.exceptions+date)else it}+listOfNotNull(replacement))
    }
    @Synchronized fun merge(c:Context,items:List<PlannerEvent>){write(c,PlannerCodec.merge(events(c),items))}
    fun planned(c:Context)=prefs(c).getLong("planned",0)
    fun plan(c:Context,at:Long){check(prefs(c).edit().putLong("planned",at).commit())}
    fun delivered(c:Context,key:String)=key in prefs(c).getStringSet("delivered",emptySet()).orEmpty()
    @Synchronized fun mark(c:Context,key:String,now:Long):Boolean{
        val old=prefs(c).getStringSet("delivered",emptySet()).orEmpty()
        if(key in old)return false
        val keep=old.filter{(it.substringAfterLast('/').toLongOrNull()?:0)>now-14*86400000L}.toSet()+key
        return prefs(c).edit().putStringSet("delivered",keep).commit()
    }
}
