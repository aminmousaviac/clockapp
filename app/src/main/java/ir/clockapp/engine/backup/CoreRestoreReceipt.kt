package ir.clockapp.engine.backup

import android.content.Context
import org.json.JSONObject
import java.security.MessageDigest

/** Cross-store legacy restore is not atomic. A durable receipt prevents replaying the same
 * logical core after interruption; it deliberately does not pretend a partial restore succeeded. */
internal object CoreRestoreReceipt{
    data class Receipt(val complete:Boolean,val alarms:Map<String,String>,val groups:Map<String,String>)
    private fun prefs(c:Context)=c.getSharedPreferences("sepideh_core_restore_receipts_v1",Context.MODE_PRIVATE)
    fun key(d:BackupData):String{
        val j=JSONObject(BackupCodec.encode(d))
        val core=JSONObject()
        listOf("alarms","profiles","playlists","qr","challengePlaylists").forEach{core.put(it,j.getJSONArray(it))}
        val hash=MessageDigest.getInstance("SHA-256").digest(core.toString().toByteArray(Charsets.UTF_8))
        return hash.joinToString(""){String.format(java.util.Locale.ROOT,"%02x",it.toInt() and 255)}
    }
    fun get(c:Context,key:String):Receipt?=prefs(c).getString(key,null)?.let{raw->
        val j=JSONObject(raw)
        fun map(name:String):Map<String,String>{val v=j.optJSONObject(name)?:JSONObject();return v.keys().asSequence().associateWith{v.getString(it)}}
        Receipt(j.getBoolean("complete"),map("alarms"),map("groups"))
    }
    fun begin(c:Context,key:String){
        require(get(c,key)==null)
        require(prefs(c).all.size<1000){"Restore receipt capacity"}
        check(prefs(c).edit().putString(key,JSONObject().put("complete",false).toString()).commit())
    }
    fun finish(c:Context,key:String,complete:Boolean,alarms:Map<String,String>,groups:Map<String,String>){
        check(prefs(c).edit().putString(key,JSONObject().put("complete",complete).put("alarms",JSONObject(alarms)).put("groups",JSONObject(groups)).toString()).commit())
    }
}
