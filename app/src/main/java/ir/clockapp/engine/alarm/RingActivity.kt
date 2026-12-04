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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import ir.clockapp.engine.challenge.*
import ir.clockapp.feature.challenges.ChallengeRunner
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
                        Column(Modifier.fillMaxSize().safeDrawingPadding().verticalScroll(rememberScrollState()).padding(24.dp),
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
                                Text(if(spec.timerDurationMs>0) (if(fa) "تایمر تمام شد" else "Timer complete") else if(spec.checkIndex>0) (if(fa) "هنوز بیداری؟" else "Still awake?") else if (fa) "زمان بیداری" else "Time to wake up", style = MaterialTheme.typography.titleLarge)
                                if(spec.checkIndex>0&&remaining>0) Text(if(fa) "$remaining ثانیه تا زنگ مجدد" else "$remaining seconds until alarm")
                                Text(Instant.ofEpochMilli(current.at).atZone(ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern("HH:mm")),
                                    style = MaterialTheme.typography.displayLarge)
                                val label = AlarmEngine.label(this@RingActivity, current.id)
                                Text(if (spec.test) (if (fa) "زنگ آزمایشی" else "Test alarm") else label.ifBlank { if (fa) "زنگ بیدارباش" else "Alarm" })
                                if (state.active.size > 1) Text(if (fa) "زنگ‌های دیگر در صف: ${state.active.size - 1}" else "${state.active.size - 1} more alarms queued")
                                Spacer(Modifier.height(20.dp))
                                val cfg=remember(current.token){ChallengeStore.forAlarm(this@RingActivity,spec)}
                                var requested by remember(current.token){mutableStateOf<String?>(null)}
                                var solved by remember(current.token,requested){mutableStateOf(false)}
                                var emergency by remember(current.token){mutableStateOf(false)}
                                fun request(action:String){if(cfg.enabled)requested=action else command(current,action)}
                                fun complete(action:String){ChallengeGate.grant(current.token,action);command(current,action)}
                                if(requested!=null){
                                    val action=requested!!
                                    if(!solved)ChallengeRunner(fa,cfg,onComplete={solved=true;complete(action)},onStage={kind,result,elapsed->
                                        ChallengeStore.record(this@RingActivity,ChallengeEvent(current.token,spec.profileId,kind,result,elapsed,System.currentTimeMillis()))
                                    })
                                    else Button(onClick={complete(action)}){Text(if(fa)"تلاش مجدد برای ثبت نتیجه" else "Retry completion")}
                                    TextButton(onClick={requested=null}){Text(if(fa)"بازگشت" else "Back")}
                                }else{
                                if (!spec.test && spec.timerDurationMs==0L) Button(onClick = { request(RingService.CONFIRM) },modifier=Modifier.fillMaxWidth()) {
                                    Text(if(fa) "بیدار شدم" else "I am awake")
                                }
                                if (AlarmEngine.canSkip(this@RingActivity,spec,current,true)) OutlinedButton(onClick = { command(current, RingService.SNOOZE) }, modifier = Modifier.fillMaxWidth()) {
                                    Text(if (fa) "تعویق ${spec.snoozeMinutes} دقیقه" else "Snooze ${spec.snoozeMinutes} min")
                                }
                                if(spec.test||spec.timerDurationMs>0||AlarmEngine.canSkip(this@RingActivity,spec,current)) OutlinedButton(onClick = { command(current,RingService.DISMISS) }, modifier = Modifier.fillMaxWidth()) {
                                    Text(if(spec.test||spec.timerDurationMs>0) (if(fa) "قطع زنگ" else "Stop alarm") else (if(fa) "قطع همین زنگ · ${AlarmEngine.remainingSkips(this@RingActivity,spec,current)} فرصت" else "Skip this alarm · ${AlarmEngine.remainingSkips(this@RingActivity,spec,current)} left"))
                                }
                                }
                                if(!spec.test&&spec.timerDurationMs==0L) TextButton(onClick={emergency=true}){Text(if(fa)"توقف اضطراری بدون چالش" else "Emergency stop without challenge",color=MaterialTheme.colorScheme.error)}
                                if(emergency) AlertDialog(onDismissRequest={emergency=false},title={Text(if(fa)"توقف اضطراری زنگ؟" else "Emergency stop?")},
                                    text={Text(if(fa)"فقط همین زنگ قطع می‌شود؛ بیداری تأیید نمی‌شود." else "Stops this alarm only. Does not confirm wakefulness.")},
                                    confirmButton={TextButton(onClick={emergency=false;complete(RingService.EMERGENCY)}){Text(if(fa)"توقف" else "Stop")}},
                                    dismissButton={TextButton(onClick={emergency=false}){Text(if(fa)"انصراف" else "Cancel")}})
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
