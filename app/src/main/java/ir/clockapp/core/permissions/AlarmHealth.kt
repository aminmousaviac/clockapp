package ir.clockapp.core.permissions

import android.app.AlarmManager
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings

data class AlarmHealth(
    val exact: Boolean, val notifications: Boolean, val fullscreen: Boolean, val batteryUnrestricted: Boolean
)
object AlarmHealthCheck {
    fun read(context: Context): AlarmHealth {
        val alarms = context.getSystemService(AlarmManager::class.java)
        val notifications = context.getSystemService(NotificationManager::class.java)
        val power = context.getSystemService(PowerManager::class.java)
        return AlarmHealth(
            Build.VERSION.SDK_INT < 31 || alarms.canScheduleExactAlarms(),
            notifications.areNotificationsEnabled() && (Build.VERSION.SDK_INT < 33 || androidx.core.content.ContextCompat.checkSelfPermission(context,android.Manifest.permission.POST_NOTIFICATIONS)==android.content.pm.PackageManager.PERMISSION_GRANTED),
            Build.VERSION.SDK_INT < 34 || notifications.canUseFullScreenIntent(),
            power.isIgnoringBatteryOptimizations(context.packageName)
        )
    }
    fun exactIntent(context: Context) = if (Build.VERSION.SDK_INT >= 31)
        Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:" + context.packageName))
        else appIntent(context)
    fun fullScreenIntent(context: Context) = if (Build.VERSION.SDK_INT >= 34)
        Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT, Uri.parse("package:" + context.packageName))
        else appIntent(context)
    fun notificationIntent(context: Context) = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
        .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
    fun batteryIntent() = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
    fun appIntent(context: Context) = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + context.packageName))
}
