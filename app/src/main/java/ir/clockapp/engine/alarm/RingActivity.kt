package ir.clockapp.engine.alarm

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.os.UserManager
import android.os.SystemClock
import android.view.WindowManager
import android.view.KeyEvent
import ir.clockapp.core.preferences.AlarmBehaviorStore
import ir.clockapp.core.model.VolumeKeyAction
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import ir.clockapp.core.designsystem.sepidehSafeContent
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import ir.clockapp.ClockApplication
import ir.clockapp.core.designsystem.local
import ir.clockapp.core.model.AppLanguage
import ir.clockapp.core.model.AppSettings
import ir.clockapp.core.model.AppTheme
import ir.clockapp.engine.challenge.*
import ir.clockapp.engine.ring.*
import ir.clockapp.engine.smartwake.WakeStore
import ir.clockapp.feature.challenges.ChallengeRunner
import ir.clockapp.feature.ring.*
import kotlinx.coroutines.delay

class RingActivity : ComponentActivity() {
    private var deliveredToken by mutableStateOf<String?>(null)
    private var cameraToken:String?=null
    override fun onResume(){
        super.onResume();RingUiState.activityVisible=true
        if(android.os.Build.VERSION.SDK_INT>=27)setShowWhenLocked(true)
    }
    override fun onPause(){
        cameraToken?.let{token->sendQuiet(token,false)}
        cameraToken=null
        RingUiState.activityVisible=false
        interceptedVolumeKeys.clear()
        super.onPause()
    }
    private val interceptedVolumeKeys=mutableSetOf<Int>()
    override fun onKeyDown(keyCode:Int,event:KeyEvent):Boolean{
        if(keyCode!=KeyEvent.KEYCODE_VOLUME_UP&&keyCode!=KeyEvent.KEYCODE_VOLUME_DOWN)return super.onKeyDown(keyCode,event)
        if(keyCode in interceptedVolumeKeys)return true
        val mode=AlarmBehaviorStore.read(this).volumeKeyAction
        if(mode==VolumeKeyAction.SYSTEM)return super.onKeyDown(keyCode,event)
        val state=AlarmEngine.state(this);val o=state.active.firstOrNull()?:return super.onKeyDown(keyCode,event)
        val spec=state.alarms.firstOrNull{it.id==o.id}?:return super.onKeyDown(keyCode,event)
        val visual=RingUiState.visual.value
        if(spec.test||spec.timerDurationMs>0||visual.token!=o.token||!visual.audible)return super.onKeyDown(keyCode,event)
        if(event.repeatCount==0){
            val action=when(mode){
                VolumeKeyAction.MUTE_TEMPORARY->RingService.VOLUME_MUTE
                VolumeKeyAction.NEXT->RingService.VOLUME_NEXT
                VolumeKeyAction.SNOOZE->RingService.VOLUME_SNOOZE
                VolumeKeyAction.SYSTEM->return super.onKeyDown(keyCode,event)
            }
            interceptedVolumeKeys.add(keyCode)
            command(o,action)
        }
        return true
    }
    override fun onKeyUp(keyCode:Int,event:KeyEvent):Boolean{
        if(interceptedVolumeKeys.remove(keyCode))return true
        return super.onKeyUp(keyCode,event)
    }
    private fun sendQuiet(token:String,active:Boolean){
        if(AlarmEngine.state(this).active.firstOrNull()?.token!=token)return
        runCatching{startService(Intent(this,RingService::class.java).setAction(if(active)RingService.QR_QUIET_BEGIN else RingService.QR_QUIET_END).setData(Uri.parse("clockapp://alarm/"+token)))}
    }
    override fun onNewIntent(intent:Intent){
        super.onNewIntent(intent);setIntent(intent);deliveredToken=AlarmEngine.parse(intent.data)?.token
    }
    override fun onCreate(savedInstanceState:Bundle?){
        super.onCreate(savedInstanceState)
        deliveredToken=AlarmEngine.parse(intent.data)?.token
        if(android.os.Build.VERSION.SDK_INT>=27){setShowWhenLocked(true);setTurnScreenOn(true)}
        else{
            @Suppress("DEPRECATION")
            window.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON)
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        enableEdgeToEdge()
        val unlocked=getSystemService(UserManager::class.java).isUserUnlocked
        setContent{
            val settings=if(unlocked){
                val value by (application as ClockApplication).settings.values.collectAsState(initial=AppSettings())
                value
            }else AppSettings(theme=AppTheme.MIDNIGHT)
            val fa=settings.language==AppLanguage.FA
            val revision by AlarmEngine.revision.collectAsState()
            val state=remember(revision){AlarmEngine.state(this)}
            val current=state.active.firstOrNull()
            val spec=state.alarms.firstOrNull{it.id==current?.id}
            val visual by RingUiState.visual.collectAsState()
            val receipt by RingUiState.receipt.collectAsState()
            var lastToken by remember{mutableStateOf(deliveredToken)}
            var lastAppearance by remember{mutableStateOf(RingAppearance())}
            val o=if(spec!=null)remember(current?.token,spec.profileId){RingAppearanceStore.forAlarm(this,spec)}else lastAppearance
            LaunchedEffect(current?.token){
                if(current!=null){lastToken=current.token;lastAppearance=o}
            }
            val success=receipt?.takeIf{current==null&&it.token==(lastToken?:deliveredToken)}
            LaunchedEffect(current?.token,success){
                if(current==null){
                    if(success!=null)delay(4500)
                    else delay(500)
                    finish()
                }
            }
            RingTheme(o){
                CompositionLocalProvider(LocalLayoutDirection provides if(fa)LayoutDirection.Rtl else LayoutDirection.Ltr){
                    RingBackdrop(o,Modifier.fillMaxSize()){
                        if(current!=null&&spec!=null){
                            key(current.token){
                                var now by remember{mutableLongStateOf(System.currentTimeMillis())}
                                var elapsed by remember{mutableLongStateOf(SystemClock.elapsedRealtime())}
                                LaunchedEffect(current.token){
                                    while(true){now=System.currentTimeMillis();elapsed=SystemClock.elapsedRealtime();delay(250)}
                                }
                                val ms=if(spec.checkIndex<=0)0L else if(visual.token==current.token)
                                    (visual.deadlineElapsed-elapsed).coerceAtLeast(0L) else AlarmEngine.promptRemaining(this@RingActivity,current,spec)
                                val prompting=spec.checkIndex>0&&ms>0&&!(visual.token==current.token&&visual.audible)
                                val seconds=(ms+999)/1000
                                val cfg=remember(current.token,prompting){if(prompting)ChallengeConfig()else ChallengeStore.forAlarm(this@RingActivity,spec)}
                                var requested by remember{mutableStateOf(false)}
                                var solved by remember{mutableStateOf(false)}
                                var emergency by remember{mutableStateOf(false)}
                                var confirmAt by remember{mutableLongStateOf(0L)}
                                val p=remember(spec.profileId){WakeStore.profiles(this@RingActivity).firstOrNull{it.id==spec.profileId}}
                                val count=state.alarms.count{it.session!=null&&it.session==spec.session&&it.checkIndex==0&&it.nextAt>0}
                                val label=AlarmEngine.label(this@RingActivity,current.id)
                                val subtitle=buildList{
                                    if(spec.test)add(local(fa,"Test","آزمایشی"))else if(label.isNotBlank())add(label)
                                    if(o.remaining&&spec.session!=null&&spec.checkIndex==0)add(local(fa,"$count alarms left","$count زنگ باقی‌مانده"))
                                    if(spec.checkIndex>0&&!spec.test)add(local(fa,"Check ${spec.checkIndex} of ${p?.checks?.count?:spec.checkIndex}","بررسی ${spec.checkIndex} از ${p?.checks?.count?:spec.checkIndex}"))
                                }.joinToString(" · ")
                                val title=when{
                                    spec.timerDurationMs>0->local(fa,"Timer complete","تایمر تمام شد")
                                    prompting->local(fa,"Still awake?","هنوز بیداری؟")
                                    spec.checkIndex>0->local(fa,"Wake-up check unanswered","بررسی بیداری بی‌پاسخ ماند")
                                    else->local(fa,"Good morning","صبح بخیر")
                                }
                                fun request(){
                                    if(prompting||!cfg.enabled)command(current,RingService.CONFIRM)
                                    else {requested=true;solved=false}
                                }
                                fun complete(action:String){ChallengeGate.grant(current.token,action);command(current,action)}
                                BoxWithConstraints(Modifier.fillMaxSize().sepidehSafeContent()){
                                    val headerHeight=if(requested&&!prompting)(maxHeight*.12f).coerceIn(48.dp,100.dp)else (maxHeight*.36f).coerceIn(100.dp,310.dp)
                                    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(start=16.dp,end=16.dp,top=12.dp,bottom=28.dp),
                                        verticalArrangement=Arrangement.spacedBy(12.dp)){
                                        Box(Modifier.fillMaxWidth().heightIn(min=headerHeight),contentAlignment=when(o.position){
                                            RingClockPosition.TOP->Alignment.TopCenter;RingClockPosition.CENTER->Alignment.Center;RingClockPosition.BOTTOM->Alignment.BottomCenter
                                        }){
                                            RingClock(o,ringTime(now),ringDate(fa,now),title,subtitle)
                                        }
                                        Surface(color=Color(o.bg),shape=MaterialTheme.shapes.large){
                                            Column(Modifier.fillMaxWidth().padding(16.dp),verticalArrangement=Arrangement.spacedBy(10.dp),horizontalAlignment=Alignment.CenterHorizontally){
                                                val track=visual.track?.takeIf{visual.token==current.token}
                                                if(o.track&&!prompting&&track!=null)Text("♫  "+track,color=Color(o.inkOn(o.bg)),textAlign=TextAlign.Center)
                                                if(state.active.size>1)Text(local(fa,"${state.active.size-1} other alarms queued","${state.active.size-1} زنگ دیگر در صف"),style=MaterialTheme.typography.bodySmall)
                                                if(prompting){
                                                    Text(local(fa,"Confirm before the countdown ends.","پیش از پایان مهلت، بیداری را تأیید کن."),textAlign=TextAlign.Center)
                                                    Text(String.format(java.util.Locale.ROOT,"%02d:%02d",seconds/60,seconds%60),style=MaterialTheme.typography.displaySmall)
                                                    LinearProgressIndicator(progress={(ms/(spec.checkResponseSeconds*1000f).coerceAtLeast(1f)).coerceIn(0f,1f)},modifier=Modifier.fillMaxWidth())
                                                    Text(local(fa,"No response → alarm sounds again","بدون پاسخ ← زنگ دوباره به صدا درمی‌آید"),style=MaterialTheme.typography.bodySmall)
                                                }
                                                val quietMs=if(visual.token==current.token)(visual.quietUntilElapsed-elapsed).coerceAtLeast(0L)else 0L
                                                if(quietMs>0){
                                                    val quietSeconds=(quietMs+999)/1000
                                                    Text(if(visual.quietKind==QuietKind.QR.name)local(fa,"QR scan: vibration only · $quietSeconds s","فرصت اسکن با لرزش · $quietSeconds ثانیه")else local(fa,"Temporary mute · $quietSeconds s","سکوت موقت · $quietSeconds ثانیه"),color=MaterialTheme.colorScheme.primary,style=MaterialTheme.typography.titleMedium)
                                                }
                                                if(requested&&!prompting){
                                                    if(!solved)ChallengeRunner(fa,cfg,onComplete={solved=true;complete(RingService.CONFIRM)},onStage={kind,result,duration->
                                                        ChallengeStore.record(this@RingActivity,ChallengeEvent(current.token,spec.profileId,kind,result,duration,System.currentTimeMillis()))
                                                    },onQrCamera={active->
                                                        if(active){cameraToken=current.token;sendQuiet(current.token,true)}
                                                        else {if(cameraToken==current.token)cameraToken=null;sendQuiet(current.token,false)}
                                                    })
                                                    else RingPrimary(o,local(fa,"Retry confirmation","تلاش مجدد برای تأیید"),{complete(RingService.CONFIRM)})
                                                    TextButton(onClick={sendQuiet(current.token,false);requested=false;solved=false}){Text(local(fa,"Back","بازگشت"))}
                                                }else{
                                                    if((!spec.test||spec.checkIndex>0)&&spec.timerDurationMs==0L){
                                                        RingPrimary(o,if(prompting)local(fa,"Yes, I am awake","بله، بیدارم")else local(fa,"I am awake","بیدار شدم"),{request()})
                                                        if(!prompting&&cfg.enabled)Text(local(fa,"Complete the selected challenge","چالش انتخاب‌شده را انجام بده"),style=MaterialTheme.typography.bodySmall)
                                                        if(!prompting&&p!=null&&spec.checkIndex<p.checks.count)Text(local(fa,"Next check ${p.checks.delayMinutes} min after confirmation","بررسی بعدی ${p.checks.delayMinutes} دقیقه پس از تأیید"),style=MaterialTheme.typography.bodySmall)
                                                    }
                                                    if(!prompting&&AlarmEngine.canSkip(this@RingActivity,spec,current,true)){
                                                        OutlinedButton(onClick={command(current,RingService.SNOOZE)},modifier=Modifier.fillMaxWidth().heightIn(min=52.dp)){Text(local(fa,"Snooze ${spec.snoozeMinutes} min"," ${spec.snoozeMinutes} دقیقه دیگر"))}
                                                    }
                                                    if(!prompting&&AlarmEngine.canSkip(this@RingActivity,spec,current)){
                                                        TextButton(onClick={command(current,RingService.DISMISS)},modifier=Modifier.fillMaxWidth().heightIn(min=48.dp)){Text(local(fa,"Skip this alarm · ${AlarmEngine.remainingSkips(this@RingActivity,spec,current)} left","قطع همین زنگ · ${AlarmEngine.remainingSkips(this@RingActivity,spec,current)} فرصت"))}
                                                    }
                                                    if(!prompting&&((spec.test&&spec.checkIndex==0)||spec.timerDurationMs>0))RingPrimary(o,local(fa,"Stop","قطع زنگ"),{command(current,RingService.DISMISS)})
                                                }
                                                if(!spec.test&&spec.timerDurationMs==0L){
                                                    TextButton(onClick={emergency=true;confirmAt=SystemClock.elapsedRealtime()},modifier=Modifier.heightIn(min=48.dp)){
                                                        Text(local(fa,"Other options · emergency","گزینه‌های دیگر · اضطراری"),color=MaterialTheme.colorScheme.onSurfaceVariant)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                                if(emergency){
                                    val wait=(5000-(elapsed-confirmAt)).coerceAtLeast(0L)
                                    AlertDialog(onDismissRequest={emergency=false},title={Text(local(fa,"Emergency stop without challenge","توقف اضطراری بدون چالش"))},
                                        text={Text(local(fa,"Stops only the current alarm. It does not confirm wakefulness; future alarms remain scheduled. Use only if you cannot complete the challenge.","فقط زنگ فعلی قطع می‌شود؛ بیداری تأیید نمی‌شود و زنگ‌های بعدی باقی می‌مانند. اگر انجام چالش ممکن نیست از این گزینه استفاده کن."))},
                                        confirmButton={TextButton(enabled=WakePromptPolicy.emergencyReady(confirmAt,elapsed),onClick={emergency=false;complete(RingService.EMERGENCY)}){
                                            Text(if(wait>0)local(fa,"Wait ${(wait+999)/1000}s","${(wait+999)/1000} ثانیه صبر کن")else local(fa,"Emergency stop","توقف اضطراری"),color=MaterialTheme.colorScheme.error)
                                        }},dismissButton={TextButton(onClick={emergency=false}){Text(local(fa,"Cancel","انصراف"))}})
                                }
                            }
                        }else if(success!=null){
                            Box(Modifier.fillMaxSize().safeDrawingPadding().padding(24.dp),contentAlignment=Alignment.Center){
                                Surface(shape=MaterialTheme.shapes.extraLarge,color=Color(o.bg)){
                                    Column(Modifier.verticalScroll(rememberScrollState()).padding(24.dp),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(12.dp)){
                                        Text("✓",style=MaterialTheme.typography.displayLarge,color=MaterialTheme.colorScheme.primary)
                                        Text(local(fa,"Wakefulness confirmed","بیداری تأیید شد"),style=MaterialTheme.typography.headlineSmall)
                                        if(success.nextAt!=null)Text(local(fa,"Next check: ${ringTime(success.nextAt)}","بررسی بعدی: ${ringTime(success.nextAt)}"))
                                        else Text(local(fa,"No further checks scheduled.","بررسی دیگری برنامه‌ریزی نشده است."))
                                        RingPrimary(o,local(fa,"Done","تمام"),{finish()})
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    private fun command(o:Occurrence,action:String){
        startService(Intent(this,RingService::class.java).setAction(action).setData(Uri.parse("clockapp://alarm/"+o.token)))
    }
}
