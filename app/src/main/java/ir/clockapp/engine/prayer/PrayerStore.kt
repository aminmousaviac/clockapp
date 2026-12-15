package ir.clockapp.engine.prayer

import android.content.Context
import org.json.JSONObject

object PrayerStore{
    private fun prefs(c:Context)=c.applicationContext.getSharedPreferences("prayer_settings_v1",Context.MODE_PRIVATE)
    fun encode(s:PrayerSettings)=JSONObject().put("place",JSONObject().put("id",s.place.id).put("en",s.place.en).put("fa",s.place.fa)
        .put("lat",s.place.latitude).put("lon",s.place.longitude).put("zone",s.place.zone))
        .put("method",s.method.name).put("asr",s.asr.name).put("high",s.highLatitude.name).put("polar",s.polar.name)
        .put("imsak",s.imsakMinutes).put("ramadan",s.makkahRamadan)
        .put("offsets",JSONObject().apply{s.offsets.forEach{(e,n)->put(e.name,n)}})
    fun decode(j:JSONObject):PrayerSettings{
        val p=j.getJSONObject("place");val offsets=j.optJSONObject("offsets")?:JSONObject()
        return PrayerSettings(PrayerPlace(p.getString("id"),p.getString("en"),p.getString("fa"),p.getDouble("lat"),p.getDouble("lon"),p.getString("zone")),
            PrayerMethod.valueOf(j.optString("method","TEHRAN")),AsrRule.valueOf(j.optString("asr","STANDARD")),
            HighLatitude.valueOf(j.optString("high","ANGLE")),PolarRule.valueOf(j.optString("polar","UNAVAILABLE")),
            PrayerEvent.entries.filter{offsets.has(it.name)}.associateWith{offsets.getInt(it.name)},j.optInt("imsak",10),j.optBoolean("ramadan",false))
    }
    fun read(c:Context)=runCatching{prefs(c).getString("settings",null)?.let{decode(JSONObject(it))}}.getOrNull()?:PrayerSettings()
    fun save(c:Context,s:PrayerSettings){
        val previous=read(c)
        val editor=prefs(c).edit().putString("settings",encode(s).toString()).putLong("planned",0)
        // Retain de-duplication for unchanged city/method; new city may have an earlier instant.
        if(previous!=s)prefs(c).all.keys.filter{it.startsWith("delivered_")}.forEach{editor.remove(it)}
        check(editor.commit())
    }
    fun encodeNotices(n:PrayerNoticeConfig)=JSONObject().put("estimated",n.allowEstimated)
        .put("lead",JSONObject().apply{n.lead.forEach{(e,m)->put(e.name,m)}})
        .put("atTime",org.json.JSONArray(n.atTime.map{it.name})).put("sounds",JSONObject().apply{n.sounds.forEach{(e,v)->put(e.name,v.name)}})
        .put("adhanUri",n.adhanUri?:JSONObject.NULL).put("adhanEvents",org.json.JSONArray(n.adhanEvents.map{it.name}))
        .put("adhanVolume",n.adhanVolume).put("adhanVibrate",n.adhanVibrate)
    fun decodeNotices(j:JSONObject):PrayerNoticeConfig{
        val lead=j.optJSONObject("lead")?:JSONObject()
        val times=j.optJSONArray("atTime")?:org.json.JSONArray()
        val sounds=j.optJSONObject("sounds")?:JSONObject()
        return PrayerNoticeConfig(PrayerEvent.entries.filter{lead.has(it.name)}.associateWith{lead.getInt(it.name)},j.optBoolean("estimated",false),
            (0 until times.length()).mapNotNull{i->PrayerEvent.entries.firstOrNull{it.name==times.optString(i)}}.toSet(),
            PrayerEvent.entries.filter{sounds.has(it.name)}.associateWith{PrayerNoticeSound.entries.firstOrNull{v->v.name==sounds.optString(it.name)}?:PrayerNoticeSound.DEFAULT},
            j.optString("adhanUri","").takeIf{it.startsWith("content://")},
            ADHAN_EVENTS.filter{e->val a=j.optJSONArray("adhanEvents");a!=null&&(0 until a.length()).any{a.optString(it)==e.name}}.toSet(),
            j.optInt("adhanVolume",60).coerceIn(0,100),j.optBoolean("adhanVibrate",false))
    }
    fun notices(c:Context)=runCatching{decodeNotices(JSONObject(prefs(c).getString("notices","{}")!!))}.getOrDefault(PrayerNoticeConfig())
    fun saveNotices(c:Context,n:PrayerNoticeConfig){
        val p=prefs(c);val old=notices(c)
        val editor=p.edit().putString("notices",encodeNotices(n).toString()).putLong("planned",0)
        // Migrate old single-lead high-water marks using the previous config, not the new lead.
        PrayerEvent.entries.forEach{e->
            val key="delivered_"+e.name
            val lead=old.lead[e]
            if(p.contains(key)&&lead!=null){
                val newKey=key+"_"+lead
                editor.putLong(newKey,maxOf(p.getLong(key,Long.MIN_VALUE),p.getLong(newKey,Long.MIN_VALUE)))
            }
            editor.remove(key)
        }
        check(editor.commit())
    }
    fun fa(c:Context)=prefs(c).getBoolean("display_fa",false)
    fun language(c:Context,fa:Boolean):Boolean{
        if(fa==this.fa(c))return false
        return prefs(c).edit().putBoolean("display_fa",fa).commit()
    }
    fun planned(c:Context)=prefs(c).getLong("planned",0)
    fun setPlanned(c:Context,at:Long){check(prefs(c).edit().putLong("planned",at).commit())}
    private fun deliveryKey(n:PrayerNotice)="delivered_"+n.event.name+"_"+n.leadMinutes
    fun delivered(c:Context,n:PrayerNotice):Boolean{
        val p=prefs(c)
        // The old single-lead record applies only to the previously configured lead.
        val legacy=if(notices(c).lead[n.event]==n.leadMinutes)p.getLong("delivered_"+n.event.name,Long.MIN_VALUE)else Long.MIN_VALUE
        return maxOf(p.getLong(deliveryKey(n),Long.MIN_VALUE),legacy)>=n.prayerAt.toEpochMilli()
    }
    fun markDelivered(c:Context,n:PrayerNotice)=prefs(c).edit().putLong(deliveryKey(n),n.prayerAt.toEpochMilli()).commit()
}
