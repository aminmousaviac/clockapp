package ir.clockapp.engine.challenge

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import ir.clockapp.engine.alarm.AlarmSpec
import ir.clockapp.engine.alarm.WakeGuard
import ir.clockapp.engine.music.MusicStore
import java.util.UUID

object ChallengeStore {
    private fun cp(c:Context)=c.applicationContext.getSharedPreferences("challenges_v1",Context.MODE_PRIVATE)
    private fun dp(c:Context)=c.applicationContext.createDeviceProtectedStorageContext().getSharedPreferences("challenge_flags_v1",Context.MODE_PRIVATE)
    private fun key(a:AlarmSpec)=a.profileId?.let{if(a.checkIndex>0)"check_p_$it" else "p_$it"}?:"a_${a.id}"
    private fun strings(a:JSONArray)=List(a.length()){a.getString(it)}
    private fun array(s:List<String>)=JSONArray().apply{s.forEach{put(it)}}
    internal fun encode(v:ChallengeConfig)=ChallengeOverrides.write(JSONObject().put("kinds",array(v.kinds.map{it.name})).put("mode",v.mode.name)
        .put("difficulty",v.difficulty).put("rounds",v.rounds).put("steps",v.steps).put("qrIds",array(v.qrIds)).put("qrMode",v.qrMode.name),v)
    internal fun decode(j:JSONObject)=ChallengeOverrides.read(j,ChallengeConfig(strings(j.getJSONArray("kinds")).map{ChallengeKind.valueOf(it)},ChallengeMode.valueOf(j.getString("mode")),
        j.getInt("difficulty"),j.getInt("rounds"),j.getInt("steps"),strings(j.getJSONArray("qrIds")),QrMode.valueOf(j.getString("qrMode"))))
    @Synchronized fun playlists(c:Context):List<ChallengePlaylist>{
        if(!MusicStore.unlocked(c))return emptyList()
        val a=JSONArray(cp(c).getString("challenge_playlists","[]"))
        return List(a.length()){i->a.getJSONObject(i).let{j->
            ChallengePlaylist(j.getString("id"),j.getString("name"),decode(j.getJSONObject("config")).copy(sourcePlaylistId=null))
        }}
    }
    private fun writePlaylists(c:Context,list:List<ChallengePlaylist>){
        check(MusicStore.unlocked(c))
        require(list.size<=200&&list.map{it.id}.distinct().size==list.size)
        val a=JSONArray()
        list.forEach{a.put(JSONObject().put("id",it.id).put("name",it.name).put("config",encode(it.config)))}
        check(cp(c).edit().putString("challenge_playlists",a.toString()).commit())
    }
    @Synchronized fun savePlaylist(c:Context,p:ChallengePlaylist){
        val old=playlists(c)
        writePlaylists(c,if(old.any{it.id==p.id})old.map{if(it.id==p.id)p else it}else old+p)
    }
    @Synchronized fun deletePlaylist(c:Context,id:String){writePlaylists(c,playlists(c).filterNot{it.id==id})}
    /** References are informational; existing alarm snapshots are never mutated by library edits. */
    @Synchronized fun playlistUsage(c:Context,id:String):Int{
        if(!MusicStore.unlocked(c))return 0
        return cp(c).all.keys.filter{it.startsWith("a_")||it.startsWith("p_")||it.startsWith("check_p_")}
            .count{config(c,it).sourcePlaylistId==id}
    }
    @Synchronized fun config(c:Context,key:String):ChallengeConfig {
        if(!MusicStore.unlocked(c))return if(dp(c).getBoolean(key,false))ChallengeConfig(listOf(ChallengeKind.MATH))else ChallengeConfig()
        return runCatching { cp(c).getString(key,null)?.let{decode(JSONObject(it))}?:if(dp(c).getBoolean(key,false))ChallengeConfig(listOf(ChallengeKind.MATH))else ChallengeConfig() }
            .getOrElse { if(dp(c).getBoolean(key,false))ChallengeConfig(listOf(ChallengeKind.MATH))else ChallengeConfig() }
    }
    fun forAlarm(c:Context,a:AlarmSpec):ChallengeConfig{
        if(a.test||a.timerDurationMs>0)return ChallengeConfig()
        val own=config(c,key(a))
        val chosen=if(a.checkIndex>0&&!own.enabled&&a.profileId!=null)config(c,"p_${a.profileId}")else own
        // Wake lock without a challenge would be a plain button, so it falls back to three math problems.
        return if(!chosen.enabled&&WakeGuard.locked(c,WakeGuard.key(a)))ChallengeConfig(kinds=listOf(ChallengeKind.MATH),rounds=3)else chosen
    }
    @Synchronized internal fun installProfilePrivate(c:Context,id:String,main:JSONObject,checkConfig:JSONObject){
        check(MusicStore.unlocked(c))
        // Validate both snapshots before changing either.
        decode(main);decode(checkConfig)
        check(cp(c).edit().putString("p_$id",main.toString()).putString("check_p_$id",checkConfig.toString()).commit())
    }
    @Synchronized internal fun installProfileFlags(c:Context,id:String,main:Boolean,checkEnabled:Boolean){
        check(dp(c).edit().putBoolean("p_$id",main).putBoolean("check_p_$id",checkEnabled).commit())
    }
    @Synchronized fun save(c:Context,key:String,v:ChallengeConfig){
        check(MusicStore.unlocked(c))
        check(cp(c).edit().putString(key,encode(v).toString()).commit())
        check(dp(c).edit().putBoolean(key,v.enabled).commit())
    }
    @Synchronized fun remove(c:Context,key:String){
        if(MusicStore.unlocked(c))cp(c).edit().remove(key).apply()
        dp(c).edit().remove(key).apply()
    }
    @Synchronized fun targets(c:Context):List<QrTarget>{
        if(!MusicStore.unlocked(c))return emptyList()
        val a=JSONArray(cp(c).getString("qr","[]"))
        return List(a.length()){i->a.getJSONObject(i).let{QrTarget(it.getString("id"),it.getString("name"),it.getString("token"),it.getBoolean("active"))}}
    }
    private fun writeTargets(c:Context,list:List<QrTarget>){
        val a=JSONArray()
        list.forEach{a.put(JSONObject().put("id",it.id).put("name",it.name).put("token",it.token).put("active",it.active))}
        check(cp(c).edit().putString("qr",a.toString()).commit())
    }
    @Synchronized fun importTarget(c:Context,target:QrTarget){
        require(MusicStore.unlocked(c)&&!target.active&&target.name.isNotBlank())
        val old=targets(c);require(old.none{it.id==target.id})
        writeTargets(c,old+target)
    }
    @Synchronized fun create(c:Context,name:String):QrTarget{
        require(name.isNotBlank())
        val target=QrTarget(UUID.randomUUID().toString(),name.trim().take(100),"clockapp:qr:v1:"+UUID.randomUUID())
        writeTargets(c,targets(c)+target);return target
    }
    @Synchronized fun activate(c:Context,id:String,scanned:String):Boolean{
        val list=targets(c);val target=list.firstOrNull{it.id==id}?:return false
        if(scanned!=target.token)return false
        writeTargets(c,list.map{if(it.id==id)it.copy(active=true)else it});return true
    }
    @Synchronized fun rename(c:Context,id:String,name:String){
        require(name.isNotBlank());val old=targets(c);require(old.any{it.id==id})
        writeTargets(c,old.map{if(it.id==id)it.copy(name=name.trim().take(100))else it})
    }
    @Synchronized fun delete(c:Context,id:String){writeTargets(c,targets(c).filterNot{it.id==id})}
    @Synchronized fun record(c:Context,event:ChallengeEvent){
        if(!MusicStore.unlocked(c))return
        runCatching{
            val p=cp(c);val old=JSONArray(p.getString("events","[]"));val next=JSONArray()
            for(i in maxOf(0,old.length()-1999) until old.length())next.put(old.getJSONObject(i))
            next.put(JSONObject().put("occurrence",event.occurrence).put("profile",event.profileId?:"").put("kind",event.kind?.name?:"")
                .put("outcome",event.outcome).put("duration",event.durationMs).put("at",event.at))
            p.edit().putString("events",next.toString()).apply()
            ir.clockapp.engine.insights.InsightUpdates.changed()
        }
    }
    @Synchronized fun events(c:Context):List<ChallengeEvent>{
        if(!MusicStore.unlocked(c))return emptyList()
        val a=JSONArray(cp(c).getString("events","[]"))
        return List(a.length()){i->a.getJSONObject(i).let{j->ChallengeEvent(j.getString("occurrence"),j.optString("profile").takeIf{it.isNotBlank()},
            j.optString("kind").takeIf{it.isNotBlank()}?.let{ChallengeKind.valueOf(it)},j.getString("outcome"),j.getLong("duration"),j.getLong("at"))}}
    }
}
/** In-process one-shot authorization, scoped to the current occurrence and requested action. */
object ChallengeGate {
    private var permit:Pair<String,String>?=null
    @Synchronized fun grant(token:String,action:String){permit=token to action}
    @Synchronized fun consume(token:String,action:String):Boolean{
        if(permit!=(token to action))return false
        permit=null;return true
    }
}
