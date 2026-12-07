package ir.clockapp.feature.challenges

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import ir.clockapp.core.designsystem.ClockSpacing
import android.view.WindowManager
import androidx.core.view.WindowCompat
import ir.clockapp.core.designsystem.sepidehSafeContent
import ir.clockapp.engine.challenge.*

internal val ChallengeConfigSaver:Saver<ChallengeConfig,Any> = listSaver(
    save={listOf(it.kinds.joinToString(","){k->k.name},it.mode.name,it.difficulty,it.rounds,it.steps,it.qrIds.joinToString(","),it.qrMode.name,ChallengeOverrides.encode(it.difficultyByKind),ChallengeOverrides.encode(it.roundsByKind),it.memoryGrid,it.memorySeconds,it.qrCount,it.sourcePlaylistId?:"")},
    restore={a->ChallengeConfig((a[0] as String).split(",").filter{it.isNotBlank()}.map{ChallengeKind.valueOf(it)},ChallengeMode.valueOf(a[1] as String),
        a[2] as Int,a[3] as Int,a[4] as Int,(a[5] as String).split(",").filter{it.isNotBlank()},QrMode.valueOf(a[6] as String),
        ChallengeOverrides.decode(a.getOrNull(7) as? String?:"",1..4),ChallengeOverrides.decode(a.getOrNull(8) as? String?:"",1..5),a.getOrNull(9) as? Int?:3,a.getOrNull(10) as? Int?:0,a.getOrNull(11) as? Int?:1,(a.getOrNull(12) as? String)?.takeIf{it.isNotBlank()})}
)
internal fun kindSymbol(k:ChallengeKind)=when(k){ChallengeKind.MATH->"123";ChallengeKind.MEMORY->"▦";ChallengeKind.PUZZLE->"▧";ChallengeKind.STEPS->"↗";ChallengeKind.TYPING->"Aa";ChallengeKind.QR->"▩"}
internal fun kindHint(k:ChallengeKind,fa:Boolean)=when(k){
    ChallengeKind.MATH->ct(fa,"Solve an arithmetic problem","یک عبارت ریاضی حل کن")
    ChallengeKind.MEMORY->ct(fa,"Remember a pattern","الگوی خانه‌ها را به خاطر بسپار")
    ChallengeKind.PUZZLE->ct(fa,"Arrange numbered tiles","خانه‌های شماره‌دار را مرتب کن")
    ChallengeKind.STEPS->ct(fa,"Walk a set number of steps","تعداد مشخصی قدم بزن")
    ChallengeKind.TYPING->ct(fa,"Type the displayed phrase","عبارت نمایش‌داده‌شده را تایپ کن")
    ChallengeKind.QR->ct(fa,"Scan your activated code","کد فعال‌شده خودت را اسکن کن")
}
internal fun modeTitle(m:ChallengeMode,fa:Boolean)=when(m){ChallengeMode.SINGLE->ct(fa,"One challenge","یک چالش");ChallengeMode.RANDOM->ct(fa,"Random","تصادفی");ChallengeMode.COMBINED->ct(fa,"Combined","ترکیبی")}
internal fun qrModeTitle(m:QrMode,fa:Boolean)=when(m){
    QrMode.ONE->ct(fa,"One fixed code","یک کد ثابت")
    QrMode.ANY->ct(fa,"Any selected code","یکی از کدهای منتخب")
    QrMode.RANDOM->ct(fa,"Random selected code","یک کد به انتخاب تصادفی سپیده")
    QrMode.ALL_UNORDERED->ct(fa,"All, any order","همه کدها، بدون ترتیب")
    QrMode.ALL->ct(fa,"All in order","همه کدها، به ترتیب مشخص")
    QrMode.COUNT->ct(fa,"A number of distinct codes","تعداد مشخصی از کدها")
}
internal fun qrModeHint(m:QrMode,fa:Boolean)=when(m){
    QrMode.ONE->ct(fa,"Scan the single chosen location.","فقط کد محل انتخاب‌شده را اسکن کن.")
    QrMode.ANY->ct(fa,"You choose any one of the selected locations at wake-up.","هنگام بیداری، هر یک از محل‌های منتخب را خودت انتخاب کن.")
    QrMode.RANDOM->ct(fa,"Sepideh chooses one selected location at the start of each QR stage.","سپیده ابتدای هر مرحله QR یکی از محل‌های منتخب را تعیین می‌کند.")
    QrMode.ALL_UNORDERED->ct(fa,"Scan every selected code once, in any order.","همه کدهای منتخب را یک بار، با هر ترتیبی اسکن کن.")
    QrMode.ALL->ct(fa,"Scan every selected code in the displayed order.","همه کدهای منتخب را دقیقاً به ترتیب تعیین‌شده اسکن کن.")
    QrMode.COUNT->ct(fa,"Scan the chosen number of different selected codes, in any order.","تعداد تعیین‌شده از کدهای متفاوت منتخب را با هر ترتیبی اسکن کن.")
}
internal fun difficultyTitle(level:Int,fa:Boolean)=when(level){1->ct(fa,"Easy","آسان");2->ct(fa,"Medium","متوسط");3->ct(fa,"Hard","سخت");else->ct(fa,"Very hard","خیلی سخت")}
@Composable internal fun ChallengeFullPage(title:String,fa:Boolean,onBack:()->Unit,showHeader:Boolean=true,content:@Composable ColumnScope.()->Unit){
    Dialog(onDismissRequest=onBack,properties=DialogProperties(usePlatformDefaultWidth=false,dismissOnClickOutside=false,decorFitsSystemWindows=false)){
        val window=(LocalView.current.parent as? DialogWindowProvider)?.window
        SideEffect{window?.let{w->
            WindowCompat.setDecorFitsSystemWindows(w,false)
            w.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
        }}
        CompositionLocalProvider(LocalLayoutDirection provides if(fa)LayoutDirection.Rtl else LayoutDirection.Ltr){
        Surface(Modifier.fillMaxSize(),color=MaterialTheme.colorScheme.background){
            Box(Modifier.fillMaxSize().sepidehSafeContent(dialog=true),contentAlignment=Alignment.TopCenter){
            val width=if(showHeader)Modifier.widthIn(max=ClockSpacing.contentMax)else Modifier
            Column(width.fillMaxWidth().fillMaxHeight().padding(start=16.dp,end=16.dp,top=8.dp,bottom=12.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){
                if(showHeader)Row(verticalAlignment=Alignment.CenterVertically){
                    TextButton(onClick=onBack,modifier=Modifier.heightIn(min=48.dp)){Text(ct(fa,"Back","بازگشت"))}
                    Text(title,Modifier.weight(1f),style=MaterialTheme.typography.titleLarge)
                }
                content()
            }
            }
        }
        }
    }
}
@Composable internal fun ChallengeSummary(fa:Boolean,config:ChallengeConfig){
    if(!config.enabled){Text(ct(fa,"No challenge required","بدون چالش"),style=MaterialTheme.typography.bodyMedium);return}
    val c=ChallengeEditing.normalized(config)
    Text(c.kinds.joinToString(" · "){kindName(it,fa)},style=MaterialTheme.typography.titleMedium)
    Text(modeTitle(c.mode,fa)+" · "+ct(fa,"${c.taskCount} stages","${c.taskCount} مرحله"),style=MaterialTheme.typography.bodySmall)
    c.kinds.forEach{k->
        val details=buildList{
            if(k in listOf(ChallengeKind.MATH,ChallengeKind.MEMORY,ChallengeKind.PUZZLE,ChallengeKind.TYPING))add(difficultyTitle(c.difficultyFor(k),fa))
            if(c.mode!=ChallengeMode.RANDOM)add(ct(fa,"${c.roundsFor(k)} rounds","${c.roundsFor(k)} دور"))
            if(k==ChallengeKind.MEMORY)add("${c.memoryGrid}×${c.memoryGrid} · "+ct(fa,"${Challenges.memoryDisplaySeconds(c.difficultyFor(k),c.memorySeconds)} s","${Challenges.memoryDisplaySeconds(c.difficultyFor(k),c.memorySeconds)} ثانیه"))
            if(k==ChallengeKind.STEPS)add(ct(fa,"${c.steps} steps","${c.steps} قدم"))
            if(k==ChallengeKind.QR){
                add(qrModeTitle(c.qrMode,fa))
                add(ct(fa,"${c.qrIds.size} selected","${c.qrIds.size} کد منتخب"))
                if(c.qrMode==QrMode.COUNT)add(ct(fa,"${c.qrCount} scans per round","${c.qrCount} اسکن در هر دور"))
            }
        }
        if(details.isNotEmpty())Text(kindName(k,fa)+": "+details.joinToString(" · "),style=MaterialTheme.typography.bodySmall)
    }
}
@Composable internal fun PracticeContent(fa:Boolean,config:ChallengeConfig,onBack:()->Unit){
    var completed by remember{mutableStateOf(false)}
    var attempt by remember{mutableIntStateOf(0)}
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom=24.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
        Text(ct(fa,"Practice only — no alarm is scheduled or stopped and no wake-up statistics are recorded.","فقط تمرین؛ هیچ زنگی تنظیم یا قطع نمی‌شود و آمار بیداری ثبت نمی‌شود."),style=MaterialTheme.typography.bodySmall)
        if(completed){
            Text("✓",style=MaterialTheme.typography.displayMedium,color=MaterialTheme.colorScheme.primary)
            Text(ct(fa,"Practice completed","تمرین با موفقیت انجام شد"),style=MaterialTheme.typography.headlineSmall)
            Button(onClick={attempt++;completed=false},modifier=Modifier.fillMaxWidth().heightIn(min=52.dp)){Text(ct(fa,"Try again","تمرین دوباره"))}
        }else key(attempt){ChallengeRunner(fa,config,onComplete={completed=true},practice=true)}
        OutlinedButton(onClick=onBack,modifier=Modifier.fillMaxWidth().heightIn(min=48.dp)){Text(ct(fa,"Return","بازگشت"))}
    }
}
