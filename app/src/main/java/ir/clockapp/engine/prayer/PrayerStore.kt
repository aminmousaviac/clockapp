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
    fun save(c:Context,s:PrayerSettings){check(prefs(c).edit().putString("settings",encode(s).toString()).commit())}
    fun encodeNotices(n:PrayerNoticeConfig)=JSONObject().put("estimated",n.allowEstimated)
        .put("lead",JSONObject().apply{n.lead.forEach{(e,m)->put(e.name,m)}})
    fun decodeNotices(j:JSONObject):PrayerNoticeConfig{
        val lead=j.optJSONObject("lead")?:JSONObject()
        return PrayerNoticeConfig(PrayerEvent.entries.filter{lead.has(it.name)}.associateWith{lead.getInt(it.name)},j.optBoolean("estimated",false))
    }
    fun notices(c:Context)=runCatching{decodeNotices(JSONObject(prefs(c).getString("notices","{}")!!))}.getOrDefault(PrayerNoticeConfig())
    fun saveNotices(c:Context,n:PrayerNoticeConfig){check(prefs(c).edit().putString("notices",encodeNotices(n).toString()).commit())}
    fun fa(c:Context)=prefs(c).getBoolean("display_fa",false)
    fun language(c:Context,fa:Boolean):Boolean{
        if(fa==this.fa(c))return false
        return prefs(c).edit().putBoolean("display_fa",fa).commit()
    }
    fun planned(c:Context)=prefs(c).getLong("planned",0)
    fun setPlanned(c:Context,at:Long){check(prefs(c).edit().putLong("planned",at).commit())}
    fun delivered(c:Context,n:PrayerNotice)=prefs(c).getLong("delivered_"+n.event.name,Long.MIN_VALUE)>=n.prayerAt.toEpochMilli()
    fun markDelivered(c:Context,n:PrayerNotice)=prefs(c).edit().putLong("delivered_"+n.event.name,n.prayerAt.toEpochMilli()).commit()
}
