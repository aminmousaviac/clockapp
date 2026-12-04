package ir.clockapp.engine.smartwake

import android.content.Context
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
            val private=if(unlocked)JSONObject(cp(c).getString("p_$id","{}"))else JSONObject()
            WakeProfile(id,private.optString("title","Wake-up"),private.optString("icon","work"),private.optInt("color",0xFF7861C7.toInt()),
                AlarmSpec(hour=p.getInt("hour"),minute=p.getInt("minute"),days=p.getInt("days"),enabled=p.getBoolean("enabled"),
                    volume=p.getInt("volume"),rampSeconds=p.getInt("ramp"),vibrate=p.getBoolean("vibrate"),
                    snoozeMinutes=p.getInt("snooze"),timeoutMinutes=p.getInt("timeout"),builtInTone=p.getBoolean("builtIn")),
                WakeWindow(w.getInt("before"),w.getInt("after"),w.getInt("count"),w.getInt("min"),w.getInt("max"),
                    if(w.isNull("split"))null else w.getInt("split"),w.getBoolean("vary"),w.getBoolean("hide")),
                WakeCheckConfig(k.getInt("count"),k.getInt("delay"),k.getInt("response")),
                private.optString("playlist").takeIf{it.isNotBlank()},date(p.optString("paused")),
                List(e.length()){j->e.getJSONObject(j).let{v->WakeOverride(LocalDate.parse(v.getString("date")),v.getBoolean("skip"),
                    if(v.isNull("hour"))null else v.getInt("hour"),if(v.isNull("minute"))null else v.getInt("minute"))}},
                p.getInt("seed"))
        }
    }
    private fun write(c:Context,profiles:List<WakeProfile>){
        val a=JSONArray()
        profiles.forEach{p->
            val v=p.alarm;val w=p.window;val k=p.checks;val e=JSONArray()
            p.exceptions.forEach{x->e.put(JSONObject().put("date",x.date.toString()).put("skip",x.skip)
                .put("hour",x.hour?:JSONObject.NULL).put("minute",x.minute?:JSONObject.NULL))}
            a.put(JSONObject().put("id",p.id).put("hour",v.hour).put("minute",v.minute).put("days",v.days)
                .put("enabled",v.enabled).put("volume",v.volume).put("ramp",v.rampSeconds).put("vibrate",v.vibrate)
                .put("snooze",v.snoozeMinutes).put("timeout",v.timeoutMinutes).put("builtIn",v.builtInTone)
                .put("seed",p.seed).put("paused",p.pausedUntil?.toString()?:"").put("exceptions",e)
                .put("window",JSONObject().put("before",w.before).put("after",w.after).put("count",w.count)
                    .put("min",w.minGap).put("max",w.maxGap).put("split",w.manualBefore?:JSONObject.NULL)
                    .put("vary",w.varyDaily).put("hide",w.hideSecondary))
                .put("checks",JSONObject().put("count",k.count).put("delay",k.delayMinutes).put("response",k.responseSeconds)))
        }
        check(dp(c).edit().putString("profiles",a.toString()).commit())
    }
    @Synchronized fun save(c:Context,p:WakeProfile){
        check(MusicStore.unlocked(c));require(WakePlanner.offsets(p,LocalDate.now())!=null)
        val old=profiles(c)
        check(cp(c).edit().putString("p_${p.id}",JSONObject().put("title",p.title).put("icon",p.icon)
            .put("color",p.color).put("playlist",p.playlistId?:"").toString()).commit())
        write(c,old.filterNot{it.id==p.id}+p)
    }
    @Synchronized fun delete(c:Context,id:String){
        write(c,profiles(c).filterNot{it.id==id})
        if(MusicStore.unlocked(c))cp(c).edit().remove("p_$id").apply()
    }
    // A session remains closed for its local target date even when the clock changes or app reopens.
    @Synchronized fun closed(c:Context,session:String)=dp(c).getStringSet("closed",emptySet())!!.contains(session)
    @Synchronized fun close(c:Context,session:String){
        val old=dp(c).getStringSet("closed",emptySet())!!.toMutableSet()
        old.add(session)
        val cutoff=LocalDate.now().minusDays(14)
        val keep=old.filter{runCatching{LocalDate.parse(it.substringAfterLast('/'))>=cutoff}.getOrDefault(false)}.toSet()
        check(dp(c).edit().putStringSet("closed",keep).commit())
    }
}
