package ir.clockapp.engine.alarm

import android.content.Context
import android.media.AudioManager

/** Raises the phone's alarm volume while an alarm sounds and puts the old value back afterwards. */
object AlarmVolume {
    private fun prefs(c:Context)=c.createDeviceProtectedStorageContext().getSharedPreferences("alarm_volume",Context.MODE_PRIVATE)
    fun boostEnabled(c:Context):Boolean=prefs(c).getBoolean("boost",true)
    fun setBoost(c:Context,on:Boolean){prefs(c).edit().putBoolean("boost",on).commit()}
    fun raise(c:Context){
        if(!boostEnabled(c))return
        runCatching{
            val audio=c.getSystemService(AudioManager::class.java)
            val p=prefs(c)
            // Kept on disk so the old value survives a killed process.
            if(!p.contains("previous"))p.edit().putInt("previous",audio.getStreamVolume(AudioManager.STREAM_ALARM)).commit()
            audio.setStreamVolume(AudioManager.STREAM_ALARM,audio.getStreamMaxVolume(AudioManager.STREAM_ALARM),0)
        }
    }
    fun restore(c:Context){
        val p=prefs(c)
        if(!p.contains("previous"))return
        runCatching{c.getSystemService(AudioManager::class.java).setStreamVolume(AudioManager.STREAM_ALARM,p.getInt("previous",0),0)}
        p.edit().remove("previous").commit()
    }
}
