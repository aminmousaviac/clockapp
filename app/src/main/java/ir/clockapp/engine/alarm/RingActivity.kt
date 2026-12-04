package ir.clockapp.engine.alarm

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.os.UserManager
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import ir.clockapp.ClockApplication
import ir.clockapp.core.designsystem.ClockTheme
import ir.clockapp.core.model.AppLanguage
import ir.clockapp.core.model.AppSettings
import ir.clockapp.core.model.AppTheme
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

class RingActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (android.os.Build.VERSION.SDK_INT >= 27) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON)
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        enableEdgeToEdge()
        val unlocked = getSystemService(UserManager::class.java).isUserUnlocked
        setContent {
            val settings = if (unlocked) {
                val value by (application as ClockApplication).settings.values.collectAsState(initial = AppSettings())
                value
            } else AppSettings(theme = AppTheme.DARK)
            val fa = settings.language == AppLanguage.FA
            val rev by AlarmEngine.revision.collectAsState()
            val state = remember(rev) { AlarmEngine.state(this) }
            val current = state.active.firstOrNull()
            val spec = state.alarms.firstOrNull { it.id == current?.id }
            LaunchedEffect(current) { if (current == null) finish() }
            ClockTheme(settings.theme) {
                CompositionLocalProvider(LocalLayoutDirection provides if (fa) LayoutDirection.Rtl else LayoutDirection.Ltr) {
                    Surface(Modifier.fillMaxSize()) {
                        Column(Modifier.fillMaxSize().safeDrawingPadding().padding(24.dp),
                            verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                            if (current != null && spec != null) {
                                var remaining by remember(current.token) { mutableStateOf(0L) }
                                LaunchedEffect(current.token,current.promptAt) {
                                    while (spec.checkIndex>0) {
                                        remaining=if(current.promptAt==0L)spec.checkResponseSeconds.toLong()else ((current.promptAt+spec.checkResponseSeconds*1000L-System.currentTimeMillis()+999)/1000).coerceIn(0L,spec.checkResponseSeconds.toLong())
                                        if(remaining==0L)break
                                        kotlinx.coroutines.delay(250)
                                    }
                                }
                                Text(if(spec.checkIndex>0) (if(fa) "هنوز بیداری؟" else "Still awake?") else if (fa) "زمان بیداری" else "Time to wake up", style = MaterialTheme.typography.titleLarge)
                                if(spec.checkIndex>0&&remaining>0) Text(if(fa) "$remaining ثانیه تا زنگ مجدد" else "$remaining seconds until alarm")
                                Text(Instant.ofEpochMilli(current.at).atZone(ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern("HH:mm")),
                                    style = MaterialTheme.typography.displayLarge)
                                val label = AlarmEngine.label(this@RingActivity, current.id)
                                Text(if (spec.test) (if (fa) "زنگ آزمایشی" else "Test alarm") else label.ifBlank { if (fa) "زنگ بیدارباش" else "Alarm" })
                                if (state.active.size > 1) Text(if (fa) "زنگ‌های دیگر در صف: ${state.active.size - 1}" else "${state.active.size - 1} more alarms queued")
                                Spacer(Modifier.height(32.dp))
                                if (spec.profileId != null) Button(onClick = { command(current,RingService.CONFIRM) },modifier=Modifier.fillMaxWidth()) {
                                    Text(if(fa) "بیدارم؛ پایان این گروه زنگ" else "I am awake — end this group")
                                }
                                if (!spec.test && spec.checkIndex==0) OutlinedButton(onClick = { command(current, RingService.SNOOZE) }, modifier = Modifier.fillMaxWidth()) {
                                    Text(if (fa) "تعویق ${spec.snoozeMinutes} دقیقه" else "Snooze ${spec.snoozeMinutes} min")
                                }
                                Button(onClick = { command(current, RingService.DISMISS) }, modifier = Modifier.fillMaxWidth()) {
                                    Text(if(spec.profileId!=null) (if(fa) "قطع فقط همین زنگ" else "Stop this alarm only") else if (fa) "قطع زنگ" else "Stop alarm")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    private fun command(o: Occurrence, action: String) {
        startService(Intent(this, RingService::class.java).setAction(action)
            .setData(Uri.parse("clockapp://alarm/" + o.token)))
    }
}
