package ir.clockapp.feature.challenges

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import ir.clockapp.engine.challenge.*
import ir.clockapp.core.designsystem.*
import androidx.compose.foundation.selection.selectableGroup
import kotlin.math.roundToInt
import kotlin.random.Random

@Composable fun ChallengeSettings(fa:Boolean,value:ChallengeConfig,onChange:(ChallengeConfig)->Unit,label:String=ct(fa,"Dismissal challenge","چالش قطع زنگ")){
    val c=LocalContext.current
    var open by rememberSaveable{mutableStateOf(false)}
    val source=value.sourcePlaylistId?.let{id->ChallengeStore.playlists(c).firstOrNull{it.id==id}}
    OutlinedCard(onClick={open=true},modifier=Modifier.fillMaxWidth()){
        Column(Modifier.padding(14.dp),verticalArrangement=Arrangement.spacedBy(5.dp)){
            Text(label,style=MaterialTheme.typography.labelLarge,color=MaterialTheme.colorScheme.primary)
            if(value.sourcePlaylistId!=null){
                Text(source?.name?:ct(fa,"Saved playlist copy","نسخه ذخیره‌شده پلی‌لیست"),style=MaterialTheme.typography.titleSmall)
                if(source?.differsFrom(value)==true)Text(ct(fa,"Playlist updated — review before applying","نسخه جدید پلی‌لیست موجود است؛ پیش از اعمال بررسی کن"),color=MaterialTheme.colorScheme.primary,style=MaterialTheme.typography.bodySmall)
            }
            ChallengeSummary(fa,value)
            Text(ct(fa,"Choose and configure challenges  ›","انتخاب و تنظیم چالش‌ها"),color=MaterialTheme.colorScheme.primary,style=MaterialTheme.typography.labelLarge)
        }
    }
    if(value.enabled)ChallengeReadinessControls(fa,value)
    if(open)ChallengeChoice(fa,value,onClose={open=false},onChoose={onChange(it);open=false})
}
@Composable internal fun ChallengeEditor(fa:Boolean,initial:ChallengeConfig,onClose:()->Unit,onSave:(ChallengeConfig)->Unit,requireEnabled:Boolean=false){
    val c=LocalContext.current
    var cfg by rememberSaveable(stateSaver=ChallengeConfigSaver){mutableStateOf(ChallengeEditing.normalized(initial))}
    var page by rememberSaveable{mutableStateOf("select")}
    var discard by remember{mutableStateOf(false)}
    var targets by remember{mutableStateOf(ChallengeStore.targets(c))}
    val active=targets.filter{it.active}.mapTo(hashSetOf()){it.id}
    val valid=ChallengeEditing.valid(cfg,active)&&(!requireEnabled||cfg.enabled)
    val scroll=rememberScrollState()
    fun back(){
        when(page){
            "qr"->{targets=ChallengeStore.targets(c);page="select"}
            "practice"->page="select"
            else->if(cfg!=ChallengeEditing.normalized(initial))discard=true else onClose()
        }
    }
    ChallengeFullPage(when(page){"qr"->ct(fa,"QR codes","کدهای بیدارباش");"practice"->ct(fa,"Practice","تمرین");else->ct(fa,"Configure challenges","تنظیم چالش‌های بیدارباش")},fa,::back){
        when(page){
            "qr"->Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(10.dp)){
                QrWorkspace(fa,selection=cfg.qrIds,mode=cfg.qrMode,onMode={m->cfg=ChallengeEditing.normalized(cfg.copy(qrMode=m))},
                    onSelect={ids->cfg=cfg.copy(qrIds=ids)},onTargets={targets=it},count=cfg.qrCount,onCount={cfg=cfg.copy(qrCount=it)})
                Button(onClick={targets=ChallengeStore.targets(c);page="select"},modifier=Modifier.fillMaxWidth().heightIn(min=52.dp)){Text(ct(fa,"Return to settings","بازگشت به تنظیمات چالش"))}
                Spacer(Modifier.height(32.dp))
            }
            "practice"->Box(Modifier.weight(1f).fillMaxWidth()){PracticeContent(fa,ChallengeEditing.normalized(cfg)){page="select"}}
            else->ScrollActionPage(Modifier.weight(1f),scroll=scroll,actions={
                Button(enabled=valid,onClick={onSave(ChallengeEditing.normalized(cfg))},modifier=Modifier.fillMaxWidth().heightIn(min=52.dp)){Text(if(cfg.enabled)ct(fa,"Save challenge settings","ذخیره تنظیمات چالش")else ct(fa,"Save without challenge","ذخیره بدون چالش"))}
            }){
                Text(ct(fa,"Choose your wake-up tasks and adjust each one here.","چالش‌ها را انتخاب کن و سختی و تعداد آن‌ها را همین‌جا تنظیم کن."),style=MaterialTheme.typography.bodyMedium)
                if(!requireEnabled)GoalChoice(ct(fa,"No challenge","بدون چالش"),ct(fa,"No task required","بدون شرط انجام چالش"),!cfg.enabled,{cfg=cfg.copy(kinds=emptyList())})
                DisclosureSection(ct(fa,"Combine or randomize tasks","ترکیب یا انتخاب تصادفی چالش‌ها"),modeTitle(cfg.mode,fa),initiallyOpen=true){
                    Column(Modifier.selectableGroup(),verticalArrangement=Arrangement.spacedBy(4.dp)){
                        ChallengeMode.entries.forEach{mode->
                            val detail=when(mode){
                                ChallengeMode.SINGLE->ct(fa,"Repeat one selected task.","یک نوع چالش با تعداد دور دلخواه.")
                                ChallengeMode.RANDOM->ct(fa,"Each stage is randomly selected; total stages are shared.","در هر مرحله یک چالش تصادفی؛ تعداد کل مراحل مشترک است.")
                                ChallengeMode.COMBINED->ct(fa,"Complete all selected tasks in the configured order.","همه چالش‌ها به ترتیب انجام می‌شوند.")
                            }
                            GoalChoice(modeTitle(mode,fa),detail,cfg.mode==mode,{cfg=ChallengeEditing.normalized(cfg.copy(mode=mode))})
                        }
                    }
                    if(cfg.enabled&&cfg.mode==ChallengeMode.RANDOM)
                        Stepper(ct(fa,"Total random stages","تعداد کل مراحل تصادفی"),cfg.rounds,1,5){cfg=cfg.copy(rounds=it)}
                }
                if(cfg.enabled&&cfg.mode==ChallengeMode.RANDOM)
                    Text(ct(fa,"${cfg.rounds} random stages","${cfg.rounds} مرحله تصادفی"),style=MaterialTheme.typography.bodySmall)
                ChallengeKind.entries.forEach{k->key(k.name){
                    val selected=k in cfg.kinds
                    OutlinedCard(Modifier.fillMaxWidth(),colors=CardDefaults.outlinedCardColors(containerColor=if(selected)MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surface)){
                        Column(Modifier.padding(12.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){
                            CheckOption(kindName(k,fa),selected,{cfg=cfg.copy(kinds=ChallengeEditing.toggle(cfg.kinds,k,cfg.mode))},detail=kindHint(k,fa))
                            if(selected){
                                if(k!=ChallengeKind.QR)DisclosureSection(ct(fa,"Task details","جزئیات انجام چالش"),
                                    if(k==ChallengeKind.STEPS)ct(fa,"${cfg.steps} steps","${cfg.steps} قدم")else difficultyTitle(cfg.difficultyFor(k),fa),initiallyOpen=true){
                                if(k in listOf(ChallengeKind.MATH,ChallengeKind.MEMORY,ChallengeKind.PUZZLE,ChallengeKind.TYPING)){
                                    Text(ct(fa,"Difficulty","سطح دشواری"),style=MaterialTheme.typography.labelLarge)
                                    (1..4).chunked(2).forEach{levels->
                                        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(6.dp)){
                                            levels.forEach{level->FilterChip(selected=cfg.difficultyFor(k)==level,onClick={cfg=cfg.copy(difficultyByKind=cfg.difficultyByKind+(k to level))},label={Text(difficultyTitle(level,fa))},modifier=Modifier.weight(1f))}
                                        }
                                    }
                                }
                                if(cfg.mode!=ChallengeMode.RANDOM){
                                    val label=when(k){ChallengeKind.MATH->ct(fa,"Problems","تعداد مسائل");ChallengeKind.TYPING->ct(fa,"Phrases","تعداد عبارات");else->ct(fa,"Rounds","تعداد دور")}
                                    Stepper(label,cfg.roundsFor(k),1,5){n->cfg=cfg.copy(roundsByKind=cfg.roundsByKind+(k to n))}
                                }
                                when(k){
                                    ChallengeKind.MATH->{
                                        val level=cfg.difficultyFor(k)
                                        val example=remember(level){Challenges.math(level,Random(19))}
                                        Text(ct(fa,"Example","نمونه مسئله"),style=MaterialTheme.typography.labelMedium)
                                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr){Text(example.prompt+" = ?",style=MaterialTheme.typography.titleLarge)}
                                    }
                                    ChallengeKind.TYPING->{
                                        val level=cfg.difficultyFor(k)
                                        val example=remember(fa,level){Challenges.phrase(fa,level,Random(21))}
                                        Text(ct(fa,"Example phrase","نمونه عبارت"),style=MaterialTheme.typography.labelMedium)
                                        Text(example,style=MaterialTheme.typography.bodyMedium)
                                    }
                                    ChallengeKind.MEMORY->{
                                        Text(ct(fa,"Grid size","اندازه جدول"),style=MaterialTheme.typography.labelLarge)
                                        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(4.dp)){
                                            (3..5).forEach{n->FilterChip(cfg.memoryGrid==n,{cfg=cfg.copy(memoryGrid=n)},label={Text("${n}×${n}")},modifier=Modifier.weight(1f))}
                                        }
                                        FilterChip(cfg.memorySeconds==0,{cfg=cfg.copy(memorySeconds=0)},label={Text(ct(fa,"Automatic display time","زمان نمایش خودکار"))})
                                        Stepper(ct(fa,"Display time (seconds)","زمان نمایش (ثانیه)"),Challenges.memoryDisplaySeconds(cfg.difficultyFor(k),cfg.memorySeconds),1,15){cfg=cfg.copy(memorySeconds=it)}
                                    }
                                    ChallengeKind.STEPS->{
                                        Stepper(ct(fa,"Steps per round","قدم در هر دور"),cfg.steps,5,200,5){cfg=cfg.copy(steps=it)}
                                        Slider(cfg.steps.toFloat(),{cfg=cfg.copy(steps=it.roundToInt())},valueRange=5f..200f)
                                        Text(ct(fa,"Requires a supported sensor and motion permission.","به حسگر سازگار و مجوز فعالیت حرکتی نیاز دارد."),style=MaterialTheme.typography.bodySmall)
                                    }
                                    else->Unit
                                }
                                }
                                if(k==ChallengeKind.STEPS)ChallengeReadinessControls(fa,cfg.copy(kinds=listOf(k),mode=ChallengeMode.SINGLE))
                                if(k==ChallengeKind.QR){
                                    if(cfg.mode!=ChallengeMode.RANDOM)Stepper(ct(fa,"Rounds","تعداد دور"),cfg.roundsFor(k),1,5){n->cfg=cfg.copy(roundsByKind=cfg.roundsByKind+(k to n))}
                                        Text(cfg.qrIds.map{id->targets.firstOrNull{it.id==id}?.name?:ct(fa,"Missing code","کد ناموجود")}.joinToString(" · ").ifBlank{ct(fa,"No code selected","هنوز کدی انتخاب نشده")})
                                        Text(qrModeTitle(cfg.qrMode,fa),style=MaterialTheme.typography.bodySmall)
                                        Text(qrModeHint(cfg.qrMode,fa),style=MaterialTheme.typography.bodySmall)
                                        if(cfg.qrMode==QrMode.COUNT)Text(ct(fa,"Required distinct scans: ${cfg.qrCount}","تعداد اسکن متفاوت لازم: ${cfg.qrCount}"))
                                        OutlinedButton(onClick={page="qr"},modifier=Modifier.fillMaxWidth().heightIn(min=48.dp)){Text(ct(fa,"Choose / create / activate QR","انتخاب، ساخت و فعال‌سازی QR"))}
                                        if(!valid)Text(ct(fa,"Choose enough activated QR codes before saving.","پیش از ذخیره، به تعداد کافی کد فعال انتخاب کن."),color=MaterialTheme.colorScheme.error)
                                        ChallengeReadinessControls(fa,cfg.copy(kinds=listOf(k),mode=ChallengeMode.SINGLE))
                                    }
                            }
                        }
                    }
                }
                }
                if(cfg.enabled&&cfg.mode==ChallengeMode.COMBINED){
                    Text(ct(fa,"Challenge order","ترتیب انجام چالش‌ها"),style=MaterialTheme.typography.titleMedium)
                    cfg.kinds.forEachIndexed{i,k->Row(verticalAlignment=Alignment.CenterVertically){
                        Text("${i+1}. "+kindName(k,fa),Modifier.weight(1f))
                        TextButton(onClick={cfg=cfg.copy(kinds=ChallengeEditing.move(cfg.kinds,k,-1))},enabled=i>0,modifier=Modifier.heightIn(min=48.dp).semantics{contentDescription=ct(fa,"Move ${kindName(k,fa)} earlier","انتقال ${kindName(k,fa)} به قبل")}){Text("↑")}
                        TextButton(onClick={cfg=cfg.copy(kinds=ChallengeEditing.move(cfg.kinds,k,1))},enabled=i<cfg.kinds.lastIndex,modifier=Modifier.heightIn(min=48.dp).semantics{contentDescription=ct(fa,"Move ${kindName(k,fa)} later","انتقال ${kindName(k,fa)} به بعد")}){Text("↓")}
                    }}
                }
                ElevatedCard(Modifier.fillMaxWidth()){
                    Column(Modifier.padding(14.dp),verticalArrangement=Arrangement.spacedBy(5.dp)){
                        Text(ct(fa,"Before saving","خلاصه تنظیمات"),style=MaterialTheme.typography.titleMedium)
                        ChallengeSummary(fa,cfg)
                        if(ChallengeKind.QR in cfg.kinds&&cfg.qrMode==QrMode.ALL)Text(ct(fa,"Each QR stage scans all selected codes.","هر مرحله QR شامل اسکن تمام کدهای انتخابی است."),style=MaterialTheme.typography.bodySmall)
                    }
                }
                OutlinedButton(onClick={page="practice"},enabled=valid&&cfg.enabled,modifier=Modifier.fillMaxWidth().heightIn(min=52.dp)){Text(ct(fa,"Practice these settings","تمرین با همین تنظیمات"))}

            }
        }
    }
    if(discard)AlertDialog(onDismissRequest={discard=false},title={Text(ct(fa,"Discard challenge changes?","تغییرات چالش لغو شوند؟"))},
        text={Text(ct(fa,"Created QR codes remain in your code library.","کدهای QR ساخته‌شده در کتابخانه باقی می‌مانند."))},
        confirmButton={TextButton(onClick={discard=false;onClose()}){Text(ct(fa,"Discard","لغو تغییرات"))}},dismissButton={TextButton(onClick={discard=false}){Text(ct(fa,"Keep editing","ادامه ویرایش"))}})
}
@Composable private fun Stepper(label:String,value:Int,min:Int,max:Int,step:Int=1,change:(Int)->Unit){
    val fa=LocalLayoutDirection.current==LayoutDirection.Rtl
    Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){
        Text(label,Modifier.weight(1f))
        OutlinedButton(onClick={change((value-step).coerceAtLeast(min))},enabled=value>min,contentPadding=PaddingValues(0.dp),modifier=Modifier.size(48.dp).semantics{contentDescription=ct(fa,"Decrease $label","کاهش $label")}){Text("−")}
        Text(ir.clockapp.engine.calendar.ClockFormat.digits(value.toString(),if(fa)ir.clockapp.engine.calendar.ClockDigits.PERSIAN else ir.clockapp.engine.calendar.ClockDigits.LATIN),Modifier.padding(horizontal=8.dp),style=MaterialTheme.typography.titleLarge)
        OutlinedButton(onClick={change((value+step).coerceAtMost(max))},enabled=value<max,contentPadding=PaddingValues(0.dp),modifier=Modifier.size(48.dp).semantics{contentDescription=ct(fa,"Increase $label","افزایش $label")}){Text("+")}
    }
}
