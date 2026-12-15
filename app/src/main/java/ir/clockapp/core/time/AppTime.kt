package ir.clockapp.core.time

import android.content.Context
import android.util.Log
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset
import org.json.JSONArray
import org.json.JSONObject

/** Process-wide civil-time policy, initialized from device-protected storage in Application.onCreate.
 * No global JVM/system timezone change. Absolute epoch and elapsed clocks remain unmodified. */
internal object AppTime {
    @Volatile private var selected = IranTimeMode.FOLLOW_DEVICE
    fun mode(): IranTimeMode = selected
    fun initialize(c:Context) {
        selected=runCatching{TimeModeStore.read(c)}.onFailure{
            Log.e("SepidehTime","Cannot read civil-time policy",it)
        }.getOrDefault(IranTimeMode.FOLLOW_DEVICE)
    }
    fun activate(mode:IranTimeMode){selected=mode}
    fun localZone(at:Instant=Instant.now()):ZoneId {
        val device=ZoneId.systemDefault()
        return IranTimePolicy.localZone(device,selected,at.atZone(device).year)
    }
    fun localZone(year:Int):ZoneId=IranTimePolicy.localZone(ZoneId.systemDefault(),selected,year)
    fun localDate():LocalDate {val now=Instant.now();return now.atZone(localZone(now)).toLocalDate()}
    fun localTime():LocalTime {val now=Instant.now();return now.atZone(localZone(now)).toLocalTime()}
    fun namedZone(zone:ZoneId,year:Int):ZoneId=IranTimePolicy.namedZone(zone,selected,year)
    fun namedZone(zone:ZoneId,at:Instant=Instant.now()):ZoneId=namedZone(zone,at.atZone(zone).year)
    fun preview(mode:IranTimeMode)=IranTimePolicy.preview(Instant.now(),ZoneId.systemDefault(),mode)
    /** Android TextClock expects a java.util.TimeZone ID, not a bare ZoneOffset ID. */
    fun widgetZoneId(zone:ZoneId):String=if(zone is ZoneOffset) "GMT"+if(zone==ZoneOffset.UTC)"+00:00" else zone.id else zone.id
}

internal data class LegacyTimeChange(val id:Long,val oldAt:Long,val newAt:Long)
internal data class PendingTimeChange(val legacy:List<LegacyTimeChange>) {
    fun encode():String=JSONArray().apply{legacy.forEach{
        put(JSONObject().put("id",it.id).put("old",it.oldAt).put("new",it.newAt))
    }}.toString()
    companion object {
        fun decode(raw:String):PendingTimeChange {
            val a=JSONArray(raw)
            val list=List(a.length()){i->a.getJSONObject(i).let{LegacyTimeChange(it.getLong("id"),it.getLong("old"),it.getLong("new"))}}
            require(list.all{it.id>0&&it.oldAt>0&&it.newAt>0}&&list.map{it.id}.distinct().size==list.size)
            return PendingTimeChange(list)
        }
    }
}

/** Mode plus pending legacy conversion are saved together before touching the alarm journal.
 * Reconciliation may be retried after process death or before first unlock. */
internal object TimeModeStore {
    private fun prefs(c:Context)=c.applicationContext.createDeviceProtectedStorageContext()
        .getSharedPreferences("sepideh_time_policy_v1",Context.MODE_PRIVATE)
    fun read(c:Context)=IranTimeMode.valueOf(prefs(c).getString("mode",IranTimeMode.FOLLOW_DEVICE.name)!!)
    fun pending(c:Context)=prefs(c).getString("pending",null)?.let(PendingTimeChange::decode)
    fun begin(c:Context,mode:IranTimeMode,change:PendingTimeChange){
        check(prefs(c).edit().putString("mode",mode.name).putString("pending",change.encode()).commit()){"Time policy could not be saved"}
        AppTime.activate(mode)
    }
    fun complete(c:Context):Boolean=prefs(c).edit().remove("pending").commit()
}
