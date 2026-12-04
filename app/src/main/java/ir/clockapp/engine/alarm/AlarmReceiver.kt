package ir.clockapp.engine.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.core.content.ContextCompat

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != FIRE || AlarmEngine.parse(intent.data) == null) return
        try {
            ContextCompat.startForegroundService(context, Intent(context, RingService::class.java).setAction(FIRE).setData(intent.data))
        } catch (e: Exception) {
            Log.e("ClockApp", "Unable to start alarm playback", e)
        }
    }
    companion object { const val FIRE = "ir.clockapp.FIRE_ALARM" }
}

class RestoreReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        // Never start media playback directly from a boot broadcast (Android 15 restriction).
        val boot = intent.action == Intent.ACTION_LOCKED_BOOT_COMPLETED
        val changed = intent.action == Intent.ACTION_TIME_CHANGED || intent.action == Intent.ACTION_TIMEZONE_CHANGED
        runCatching { AlarmEngine.reconcile(context, clockChanged = changed, reboot = boot) }
            .onFailure { Log.e("ClockApp", "Alarm restore failed", it) }
    }
}
