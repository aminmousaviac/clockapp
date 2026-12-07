package ir.clockapp.core.preferences

import android.content.Context
import ir.clockapp.core.model.AlarmBehaviorPreferences

/** Device-protected so a later direct-boot-aware alarm service can read it before unlock.
 *  No alarm scheduling, permissions or audio side effects. Not wired to ring behavior in U01.
 */
object AlarmBehaviorStore {
    private fun prefs(c:Context)=c.applicationContext.createDeviceProtectedStorageContext()
        .getSharedPreferences("alarm_behavior_v1",Context.MODE_PRIVATE)

    fun read(c:Context):AlarmBehaviorPreferences=prefs(c).let{
        AlarmBehaviorPreferences.decode(
            quiet=it.getBoolean("qr_quiet_enabled",false),
            seconds=it.getInt("qr_quiet_seconds",15),
            volume=it.getString("volume_key_action",null),
            restore=it.getBoolean("restore_lock_screen",true)
        )
    }

    /** Save one complete validated snapshot; defaults do not touch existing settings. */
    fun save(c:Context,value:AlarmBehaviorPreferences):Boolean{
        val safe=AlarmBehaviorPreferences.decode(value.qrQuietEnabled,value.qrQuietSeconds,value.volumeKeyAction.name,value.restoreLockScreen)
        return prefs(c).edit().putBoolean("qr_quiet_enabled",safe.qrQuietEnabled)
            .putInt("qr_quiet_seconds",safe.qrQuietSeconds)
            .putString("volume_key_action",safe.volumeKeyAction.name)
            .putBoolean("restore_lock_screen",safe.restoreLockScreen).commit()
    }
}
