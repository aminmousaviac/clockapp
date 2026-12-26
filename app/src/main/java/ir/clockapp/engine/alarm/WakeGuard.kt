package ir.clockapp.engine.alarm

import android.content.Context

/** Wake lock: from the first ring until the last challenge, a locked alarm cannot be switched off or bypassed. */
object WakeGuard {
    /** Safety valve so a phone left at home can never stay locked for ever. */
    const val MAX_LOCK_MS=3*60*60*1000L
    fun holds(since:Long,now:Long):Boolean=since>0L&&now-since<MAX_LOCK_MS
    fun key(a:AlarmSpec):String=a.profileId?:"a_${a.id}"
    private fun prefs(c:Context)=c.createDeviceProtectedStorageContext().getSharedPreferences("wake_guard",Context.MODE_PRIVATE)
    fun enabled(c:Context,key:String):Boolean=prefs(c).getBoolean("on_$key",false)
    fun locked(c:Context,key:String):Boolean=holds(prefs(c).getLong("since_$key",0L),System.currentTimeMillis())
    /** The option itself cannot be changed while the lock is holding. */
    fun set(c:Context,key:String,on:Boolean){if(!locked(c,key))prefs(c).edit().putBoolean("on_$key",on).commit()}
    fun ringStarted(c:Context,key:String){if(enabled(c,key)&&!locked(c,key))prefs(c).edit().putLong("since_$key",System.currentTimeMillis()).commit()}
    fun release(c:Context,key:String){prefs(c).edit().remove("since_$key").commit()}
}
