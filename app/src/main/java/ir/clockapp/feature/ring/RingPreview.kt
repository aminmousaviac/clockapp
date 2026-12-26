package ir.clockapp.feature.ring

import ir.clockapp.core.designsystem.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import ir.clockapp.core.designsystem.local
import ir.clockapp.engine.ring.*
import ir.clockapp.engine.challenge.*
import ir.clockapp.feature.challenges.ChallengeRunner
import kotlinx.coroutines.delay

/** Select the mode before entering the real-sized window. No alarm/service/confirmation tokens. */
@Composable internal fun RingPreview(fa:Boolean,o:RingAppearance,challenge:ChallengeConfig=ChallengeConfig(),
    checkChallenge:ChallengeConfig=ChallengeConfig(),label:String="",greeting:RingGreeting?=null,
    snoozeMinutes:Int=5,skips:Int=3,responseSeconds:Int=60,remaining:Int=0,smart:Boolean=false,onClose:()->Unit){
    var mode by rememberSaveable{mutableStateOf<String?>(null)}
    if(mode==null){
        AlertDialog(onDismissRequest=onClose,title={Text(local(fa,"Preview alarm screen","پیش‌نمایش صفحه بیدارباش"))},text={
            Column(verticalArrangement=Arrangement.spacedBy(8.dp)){
                Text(local(fa,"The next screen uses the full app window. Back closes it. No alarm plays and no alarm history changes.","صفحه بعد در تمام ابعاد پنجره نمایش داده می‌شود. بازگشت آن را می‌بندد؛ زنگی پخش نمی‌شود و سابقه بیدارباش تغییر نمی‌کند."))
                listOf("alarm" to local(fa,"Alarm","زنگ عادی"),"smart" to local(fa,"Smart wake-up","بیدارباش هوشمند"),"challenge" to local(fa,"Selected challenge","چالش انتخاب‌شده"),"check" to local(fa,"Wake-up check","بررسی مجدد بیداری")).forEach{(id,title)->
                    NeoOutlinedButton(onClick={mode=id},enabled=id!="challenge"||challenge.enabled,modifier=Modifier.fillMaxWidth()){Text(title)}
                }
                if(!challenge.enabled)Text(local(fa,"No challenge is configured for this preview.","برای این پیش‌نمایش چالشی تنظیم نشده است."),style=MaterialTheme.typography.bodySmall)
            }
        },confirmButton={TextButton(onClick=onClose){Text(local(fa,"Close","بستن"))}})
        return
    }
    Dialog(onDismissRequest=onClose,properties=DialogProperties(usePlatformDefaultWidth=false,dismissOnClickOutside=false,decorFitsSystemWindows=false)){
        CompositionLocalProvider(LocalLayoutDirection provides if(fa)LayoutDirection.Rtl else LayoutDirection.Ltr){
            RingTheme(o){
                RingBackdrop(o,Modifier.fillMaxSize()){
                    var now by remember{mutableLongStateOf(System.currentTimeMillis())}
                    var countdown by remember(mode){mutableLongStateOf(responseSeconds*1000L)}
                    var requested by remember(mode){mutableStateOf(mode=="challenge")}
                    var completed by remember{mutableStateOf(false)}
                    var emergency by remember{mutableStateOf(false)}
                    var emergencyStart by remember{mutableLongStateOf(0L)}
                    LaunchedEffect(mode){val start=android.os.SystemClock.elapsedRealtime();while(true){
                        now=System.currentTimeMillis()
                        countdown=(responseSeconds*1000L-(android.os.SystemClock.elapsedRealtime()-start)).coerceAtLeast(0L)
                        delay(250)
                    }}
                    val checking=mode=="check"
                    val prompting=checking&&countdown>0&&!completed
                    val cfg=if(checking)checkChallenge.takeIf{it.enabled}?:challenge else challenge
                    val title=when{prompting->local(fa,"Still awake?","هنوز بیداری؟");checking->local(fa,"Wake-up check unanswered","بررسی بیداری بی‌پاسخ ماند");else->local(fa,"Good morning","صبح بخیر")}
                    val g=if(checking)title to null else (greeting?:o.greeting).resolve(title)
                    val subtitle=buildList{
                        if(o.labelVisible&&label.isNotBlank())add(label)
                        if(o.remaining&&(smart||mode=="smart")&&!checking)add(local(fa,"${remaining.coerceAtLeast(0)} alarms left","${remaining.coerceAtLeast(0)} زنگ باقی‌مانده"))
                        if(checking)add(local(fa,"Check 1 of 1","بررسی ۱ از ۱"))
                    }.joinToString(" · ")
                    RingScreenLayout(o,ringTime(now),ringDate(fa,now),g.first,subtitle,requested&&!prompting,message=g.second){
                        if(completed){Text(local(fa,"Preview complete","پیش‌نمایش کامل شد"));RingPrimary(o,local(fa,"Close","بستن"),onClose)}
                        else{
                            if(o.track&&!prompting)Text("♫ "+local(fa,"Sample music","موسیقی نمونه"),color=Color(o.inkOn(o.bg)))
                            if(prompting)RingPrompt(fa,countdown,responseSeconds)
                            if(requested&&!prompting&&cfg.enabled){
                                ChallengeRunner(fa,cfg,onComplete={completed=true},practice=true,visualPreview=true)
                                TextButton(onClick={requested=false}){Text(local(fa,"Back","بازگشت"))}
                            }else{
                                RingConfirmAction(fa,o,prompting,cfg.enabled){if(prompting||!cfg.enabled)completed=true else requested=true}
                                RingSkipActions(o,
                                    if(!prompting&&skips>0)local(fa,"Snooze $snoozeMinutes min","$snoozeMinutes دقیقه دیگر")else null,
                                    if(!prompting&&skips>0)local(fa,"Skip this alarm · $skips left","قطع همین زنگ · $skips فرصت")else null,
                                    {completed=true},{completed=true})
                            }
                            TextButton(onClick={emergency=true;emergencyStart=android.os.SystemClock.elapsedRealtime()},modifier=Modifier.heightIn(min=48.dp)){Text(local(fa,"Other options · emergency","گزینه‌های دیگر · اضطراری"))}
                        }
                    }
                    if(emergency){
                        val wait=(5000-(android.os.SystemClock.elapsedRealtime()-emergencyStart)).coerceAtLeast(0L)
                        // Reading now updates the same countdown cadence; no real emergency command.
                        val ready=now>0&&wait==0L
                        AlertDialog(onDismissRequest={emergency=false},title={Text(local(fa,"Emergency stop without challenge","توقف اضطراری بدون چالش"))},
                            text={Text(local(fa,"Preview only; no running alarm is affected.","فقط پیش‌نمایش؛ هیچ زنگی تغییر نمی‌کند."))},
                            confirmButton={TextButton(enabled=ready,onClick={emergency=false;completed=true}){Text(if(ready)local(fa,"Emergency stop","توقف اضطراری")else "${(wait+999)/1000}")}},
                            dismissButton={TextButton(onClick={emergency=false}){Text(local(fa,"Cancel","انصراف"))}})
                    }
                }
            }
        }
    }
}
