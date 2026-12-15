package ir.clockapp.engine.smartwake

import android.content.Context
import ir.clockapp.core.time.AppTime
import org.json.JSONArray
import org.json.JSONObject
import ir.clockapp.engine.alarm.AlarmSpec
import ir.clockapp.engine.music.MusicStore
import java.time.LocalDate

/** Operational profile fields are direct-boot readable; names and playlist IDs are private. */
object WakeStore {
    private fun dp(c:Context)=c.applicationContext.createDeviceProtectedStorageContext().getSharedPreferences("wake_profiles_v1",Context.MODE_PRIVATE)
    private fun cp(c:Context)=c.applicationContext.getSharedPreferences("wake_private_v1",Context.MODE_PRIVATE)
    private fun date(s:String)=s.takeIf{it.isNotBlank()}?.let(LocalDate::parse)
    @Synchronized fun profiles(c:Context):List<WakeProfile>{
        val a=JSONArray(dp(c).getString("profiles","[]"))
        val unlocked=MusicStore.unlocked(c)
        return List(a.length()){i->
            val p=a.getJSONObject(i);val id=p.getString("id")
            val w=p.getJSONObject("window");val k=p.getJSONObject("checks");val e=p.getJSONArray("exceptions")
            val meta=if(unlocked)JSONObject(cp(c).getString("p_$id","{}"))else JSONObject()
            WakeProfile(id,meta.optString("title","Wake-up"),meta.optString("icon","work"),meta.optInt("color",0xFF7861C7.toInt()),
                AlarmSpec(hour=p.getInt("hour"),minute=p.getInt("minute"),days=p.getInt("days"),enabled=p.getBoolean("enabled"),
                    volume=p.getInt("volume"),rampSeconds=p.getInt("ramp"),vibrate=p.getBoolean("vibrate"),
                    snoozeMinutes=p.getInt("snooze"),timeoutMinutes=p.getInt("timeout"),builtInTone=p.getBoolean("builtIn")),
                WakeWindow(w.getInt("before"),w.getInt("after"),w.getInt("count"),w.getInt("min"),w.getInt("max"),
                    if(w.isNull("split"))null else w.getInt("split"),w.getBoolean("vary"),w.getBoolean("hide")),
                WakeCheckConfig(k.getInt("count"),k.getInt("delay"),k.getInt("response")),
                meta.optString("playlist").takeIf{it.isNotBlank()},date(p.optString("paused")),
                List(e.length()){j->e.getJSONObject(j).let{v->WakeOverride(LocalDate.parse(v.getString("date")),v.getBoolean("skip"),
                    if(v.isNull("hour"))null else v.getInt("hour"),if(v.isNull("minute"))null else v.getInt("minute"))}},
                p.getInt("seed"),if(p.has("groupId"))p.optString("groupId").takeIf{it.isNotBlank()}else id,
                meta.optString("groupName",meta.optString("title","Wake-up")),date(p.optString("onceDate")),p.optString("generation"),p.optInt("skipLimit",3),p.optLong("legacyId").takeIf{it>0},p.optBoolean("dateLocked",false),WakeScheduleCodec.holiday(p.optJSONObject("holidayRule")),WakeScheduleCodec.prayer(p.optJSONObject("prayerRule")),meta.optJSONObject("greeting")?.let{ir.clockapp.engine.ring.RingAppearanceStore.decodeGreeting(it)})
        }
    }
    internal fun encodeOperational(p:WakeProfile):JSONObject{
        val v=p.alarm;val w=p.window;val k=p.checks;val e=JSONArray()
        p.exceptions.forEach{x->e.put(JSONObject().put("date",x.date.toString()).put("skip",x.skip)
            .put("hour",x.hour?:JSONObject.NULL).put("minute",x.minute?:JSONObject.NULL))}
        return JSONObject().put("id",p.id).put("hour",v.hour).put("minute",v.minute).put("days",v.days)
            .put("enabled",v.enabled).put("volume",v.volume).put("ramp",v.rampSeconds).put("vibrate",v.vibrate)
            .put("snooze",v.snoozeMinutes).put("timeout",v.timeoutMinutes).put("builtIn",v.builtInTone)
            .put("groupId",p.groupId?:"").put("onceDate",p.onceDate?.toString()?:"").put("generation",p.generation).put("skipLimit",p.skipLimit).put("legacyId",p.legacyAlarmId?:0L).put("dateLocked",p.dateLocked).put("holidayRule",WakeScheduleCodec.holiday(p.holidayRule)).put("prayerRule",p.prayerRule?.let(WakeScheduleCodec::prayer)?:JSONObject.NULL)
            .put("seed",p.seed).put("paused",p.pausedUntil?.toString()?:"").put("exceptions",e)
            .put("window",JSONObject().put("before",w.before).put("after",w.after).put("count",w.count)
                .put("min",w.minGap).put("max",w.maxGap).put("split",w.manualBefore?:JSONObject.NULL)
                .put("vary",w.varyDaily).put("hide",w.hideSecondary))
            .put("checks",JSONObject().put("count",k.count).put("delay",k.delayMinutes).put("response",k.responseSeconds))
    }
    internal fun encodePrivate(p:WakeProfile):JSONObject=JSONObject().put("title",p.title).put("icon",p.icon)
        .put("color",p.color).put("groupName",p.groupName).put("playlist",p.playlistId?:"").put("greeting",p.greeting?.let(ir.clockapp.engine.ring.RingAppearanceStore::encodeGreeting)?:JSONObject.NULL)
    @Synchronized internal fun installOperational(c:Context, id:String, value:JSONObject){
        require(value.getString("id")==id)
        val old=JSONArray(dp(c).getString("profiles","[]"))
        val next=JSONArray()
        for(i in 0 until old.length()){val item=old.getJSONObject(i);if(item.getString("id")!=id)next.put(item)}
        next.put(value)
        check(dp(c).edit().putString("profiles",next.toString()).commit())
    }
    @Synchronized internal fun installPrivate(c:Context,id:String,value:JSONObject){
        check(MusicStore.unlocked(c))
        check(cp(c).edit().putString("p_$id",value.toString()).commit())
    }
    private fun write(c:Context,profiles:List<WakeProfile>){
        val a=JSONArray()
        profiles.forEach{a.put(encodeOperational(it))}
        check(dp(c).edit().putString("profiles",a.toString()).commit())
    }
    @Synchronized fun save(c:Context,p:WakeProfile){
        check(MusicStore.unlocked(c));require(WakePlanner.offsets(p,AppTime.localDate())!=null)
        installPrivate(c,p.id,encodePrivate(p))
        installOperational(c,p.id,encodeOperational(p))
    }
    @Synchronized fun delete(c:Context,id:String){
        write(c,profiles(c).filterNot{it.id==id})
        if(MusicStore.unlocked(c))cp(c).edit().remove("p_$id").apply()
    }
    @Synchronized fun record(c:Context,p:WakeProfile,session:String,index:Int,outcome:String,at:Long){
        if(!MusicStore.unlocked(c))return
        runCatching {
            val prefs=cp(c);val old=JSONArray(prefs.getString("events","[]"))
            // A restarted service must not log the same unanswered check twice.
            if(outcome=="NO_RESPONSE"&&(0 until old.length()).any { i ->
                val j=old.getJSONObject(i);j.optString("session")==session&&j.optInt("check")==index&&j.optString("outcome")==outcome
            })return
            val date=LocalDate.parse(session.substringAfterLast('/'))
            val target=p.targetInstant(date,AppTime.localZone(date.year))?.toEpochMilli()
            val next=JSONArray()
            for(i in maxOf(0,old.length()-1999) until old.length())next.put(old.getJSONObject(i))
            next.put(JSONObject().put("profile",p.id).put("title",p.title).put("session",session)
                .put("check",index).put("outcome",outcome).put("at",at).put("target",target?:0L))
            prefs.edit().putString("events",next.toString()).apply()
            ir.clockapp.engine.insights.InsightUpdates.changed()
        }
    }
    @Synchronized fun events(c:Context):List<WakeEvent>{
        if(!MusicStore.unlocked(c))return emptyList()
        val a=JSONArray(cp(c).getString("events","[]"))
        return List(a.length()){i->a.getJSONObject(i).let{j->WakeEvent(j.getString("profile"),j.getString("title"),
            j.getString("session"),j.getInt("check"),j.getString("outcome"),j.getLong("at"),j.optLong("target"))}}
    }
    // A session remains closed for its local target date even when the clock changes or app reopens.
    @Synchronized fun closed(c:Context,session:String)=dp(c).getStringSet("closed",emptySet())!!.contains(session)
    @Synchronized fun close(c:Context,session:String){
        val old=dp(c).getStringSet("closed",emptySet())!!.toMutableSet()
        old.add(session)
        val cutoff=AppTime.localDate().minusDays(14)
        val keep=old.filter{runCatching{LocalDate.parse(it.substringAfterLast('/'))>=cutoff}.getOrDefault(false)}.toSet()
        check(dp(c).edit().putStringSet("closed",keep).commit())
    }
}
