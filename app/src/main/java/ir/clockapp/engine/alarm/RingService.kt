package ir.clockapp.engine.alarm

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.Log
import ir.clockapp.R

class RingService : Service() {
    private val handler = Handler(Looper.getMainLooper())
    private lateinit var audio: AlarmAudio
    private var wakeLock: PowerManager.WakeLock? = null
    private var current: Occurrence? = null
    private var promoted = false
    private val manager by lazy { getSystemService(NotificationManager::class.java) }
    private val vibrator: Vibrator get() = if (Build.VERSION.SDK_INT >= 31)
        getSystemService(VibratorManager::class.java).defaultVibrator else getSystemService(Vibrator::class.java)
    override fun onBind(intent: Intent?): IBinder? = null
    override fun onCreate() {
        super.onCreate()
        audio = AlarmAudio(this)
        val channel = NotificationChannel(CHANNEL, "Alarm ringing", NotificationManager.IMPORTANCE_HIGH)
        channel.description = "Active alarm controls"
        channel.setSound(null, null)
        channel.enableVibration(false)
        channel.lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        manager.createNotificationChannel(channel)
    }
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        try {
            // Foreground promotion must occur promptly, including stale deliveries.
            if (!promoted) {
                startForeground(NOTIFICATION, notification(null))
                promoted = true
            }
            when (intent?.action) {
                AlarmReceiver.FIRE -> AlarmEngine.parse(intent.data)?.let { AlarmEngine.claim(this, it) }
                DISMISS, SNOOZE -> intent.data?.let { uri ->
                    AlarmEngine.parse(uri)?.let { o ->
                        AlarmEngine.finish(this, o.token, if (intent.action == SNOOZE) AlarmOutcome.SNOOZED else AlarmOutcome.DISMISSED)
                    }
                }
            }
            refresh()
        } catch (e: Exception) {
            Log.e("ClockApp", "Alarm service failed", e)
            stopSelf()
        }
        return START_STICKY
    }
    private fun refresh() {
        handler.removeCallbacksAndMessages(null)
        val state = AlarmEngine.state(this)
        val next = state.active.firstOrNull()
        val spec = state.alarms.firstOrNull { it.id == next?.id }
        if (next == null || spec == null) {
            stopPlayback()
            stopForeground(STOP_FOREGROUND_REMOVE)
            promoted = false
            stopSelf()
            return
        }
        if (current?.token != next.token) {
            stopPlayback()
            current = next
            val timeout = spec.timeoutMinutes * 60_000L
            // An alarm queued behind another starts its timeout when it starts playing.
            val remaining = if (state.active.size == 1 && System.currentTimeMillis() - next.claimedAt > timeout)
                1000L else timeout
            wakeLock = getSystemService(PowerManager::class.java)
                .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "clockapp:ring").apply { acquire(remaining + 5000) }
            manager.notify(NOTIFICATION, notification(next, spec))
            audio.start(spec)
            if (spec.vibrate) runCatching {
                if (vibrator.hasVibrator()) vibrator.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 700, 500, 700, 1200), 0))
            }
            expiresAt = android.os.SystemClock.elapsedRealtime() + remaining
        }
        if (android.os.SystemClock.elapsedRealtime() >= expiresAt) {
            AlarmEngine.finish(this, next.token, AlarmOutcome.TIMED_OUT)
            refresh()
        } else handler.postDelayed({
            runCatching { refresh() }.onFailure { Log.e("ClockApp", "Alarm refresh failed", it); stopSelf() }
        }, 500)
    }
    private var expiresAt = 0L
    private fun stopPlayback() {
        current = null
        audio.stop()
        runCatching { vibrator.cancel() }
        wakeLock?.let { if (it.isHeld) it.release() }
        wakeLock = null
    }
    private fun action(o: Occurrence, command: String): PendingIntent = PendingIntent.getService(this, 0,
        Intent(this, RingService::class.java).setAction(command).setData(Uri.parse("clockapp://alarm/" + o.token)),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    private fun notification(o: Occurrence?, spec: AlarmSpec? = null): Notification {
        val b = Notification.Builder(this, CHANNEL).setSmallIcon(R.drawable.ic_clock)
            .setContentTitle(if (o == null) "Clock App" else "Alarm")
            .setContentText(if (o == null) "Checking alarm" else "Alarm is ringing")
            .setCategory(Notification.CATEGORY_ALARM).setOngoing(true)
            .setVisibility(Notification.VISIBILITY_PUBLIC)
        if (o != null) {
            val screen = PendingIntent.getActivity(this, 0, Intent(this, RingActivity::class.java)
                .setData(Uri.parse("clockapp://alarm/" + o.token))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            b.setContentIntent(screen).setFullScreenIntent(screen, true)
            if (spec?.test != true) b.addAction(Notification.Action.Builder(null, "Snooze", action(o, SNOOZE)).build())
            b.addAction(Notification.Action.Builder(null, "Stop", action(o, DISMISS)).build())
        }
        return b.build()
    }
    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        stopPlayback()
        super.onDestroy()
    }
    companion object {
        const val CHANNEL = "ringing_alarm_v1"
        const val NOTIFICATION = 2001
        const val DISMISS = "ir.clockapp.DISMISS_ALARM"
        const val SNOOZE = "ir.clockapp.SNOOZE_ALARM"
    }
}
