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
}
