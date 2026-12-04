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
import androidx.compose.ui.unit.dp
import ir.clockapp.engine.challenge.*
import kotlin.math.roundToInt

@Composable fun ChallengeSettings(fa:Boolean,value:ChallengeConfig,onChange:(ChallengeConfig)->Unit,label:String=ct(fa,"Dismissal challenge","چالش قطع زنگ")){
    var open by rememberSaveable{mutableStateOf(false)}
    OutlinedCard(onClick={open=true},modifier=Modifier.fillMaxWidth()){
        Row(Modifier.padding(14.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)){
            Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(3.dp)){
                Text(label,style=MaterialTheme.typography.labelLarge,color=MaterialTheme.colorScheme.primary)
                ChallengeSummary(fa,value)
            }
            Text("›",style=MaterialTheme.typography.headlineSmall)
        }
    }
    if(open)ChallengeEditor(fa,value,onClose={open=false},onSave={onChange(it);open=false})
}
@Composable internal fun ChallengeEditor(fa:Boolean,initial:ChallengeConfig,onClose:()->Unit,onSave:(ChallengeConfig)->Unit){
    val c=LocalContext.current
    var cfg by rememberSaveable(stateSaver=ChallengeConfigSaver){mutableStateOf(ChallengeEditing.normalized(initial))}
    var page by rememberSaveable{mutableStateOf("select")}
    var discard by remember{mutableStateOf(false)}
    var targets by remember{mutableStateOf(ChallengeStore.targets(c))}
    val active=targets.filter{it.active}.mapTo(hashSetOf()){it.id}
    val valid=ChallengeEditing.valid(cfg,active)
    fun back(){
        when(page){
            "qr"->{targets=ChallengeStore.targets(c);page="options"}
            "practice"->page="options"
            "options"->page="select"
            else->if(cfg!=ChallengeEditing.normalized(initial))discard=true else onClose()
        }
    }
    ChallengeFullPage(when(page){"options"->ct(fa,"Challenge options","تنظیم چالش");"qr"->ct(fa,"QR codes","کدهای بیدارباش");"practice"->ct(fa,"Practice","تمرین");else->ct(fa,"Choose challenge","انتخاب چالش")},fa,::back){
        when(page){
            "select"->{
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(10.dp)){
                    Text(ct(fa,"How do you want to wake up?","چطور می‌خواهی بیدار شوی؟"),style=MaterialTheme.typography.headlineSmall)
                    OutlinedCard(onClick={cfg=cfg.copy(kinds=emptyList())},modifier=Modifier.fillMaxWidth()){
                        Row(Modifier.padding(12.dp),verticalAlignment=Alignment.CenterVertically){RadioButton(!cfg.enabled,{cfg=cfg.copy(kinds=emptyList())});Text(ct(fa,"No challenge","بدون چالش"))}
                    }
                    Text(ct(fa,"Selection mode","روش انتخاب"),style=MaterialTheme.typography.titleMedium)
                    ChallengeMode.entries.forEach{mode->
                        Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){
                            RadioButton(cfg.mode==mode,{cfg=ChallengeEditing.normalized(cfg.copy(mode=mode))})
                            Column{Text(modeTitle(mode,fa));Text(when(mode){ChallengeMode.SINGLE->ct(fa,"One kind each time","هر بار یک نوع چالش");ChallengeMode.RANDOM->ct(fa,"Pick from selected kinds","از میان چالش‌های منتخب");ChallengeMode.COMBINED->ct(fa,"Complete selected kinds in order","انجام چالش‌های منتخب به ترتیب")},style=MaterialTheme.typography.bodySmall)}
                        }
                    }
                    ChallengeKind.entries.chunked(2).forEach{row->Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)){
                        row.forEach{k->
                            val selected=k in cfg.kinds
                            OutlinedCard(onClick={cfg=cfg.copy(kinds=ChallengeEditing.toggle(cfg.kinds,k,cfg.mode))},
                                modifier=Modifier.weight(1f).heightIn(min=120.dp),
                                colors=CardDefaults.outlinedCardColors(containerColor=if(selected)MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface)){
                                Column(Modifier.padding(12.dp),verticalArrangement=Arrangement.spacedBy(5.dp)){
                                    Text(kindSymbol(k)+(if(selected)"  ✓"else ""),style=MaterialTheme.typography.headlineSmall,color=MaterialTheme.colorScheme.primary)
                                    Text(kindName(k,fa),style=MaterialTheme.typography.titleMedium)
                                    Text(kindHint(k,fa),style=MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }}
                }
                Button(onClick={if(cfg.enabled)page="options"else onSave(cfg)},modifier=Modifier.fillMaxWidth().heightIn(min=52.dp)){
                    Text(if(cfg.enabled)ct(fa,"Continue","ادامه")else ct(fa,"Save without challenge","ذخیره بدون چالش"))
                }
            }
            "options"->{
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(12.dp)){
                    ChallengeSummary(fa,cfg)
                    if(cfg.mode==ChallengeMode.COMBINED){
                        Text(ct(fa,"Challenge order","ترتیب چالش‌ها"),style=MaterialTheme.typography.titleMedium)
                        cfg.kinds.forEachIndexed{i,k->Row(verticalAlignment=Alignment.CenterVertically){
                            Text("${i+1}. "+kindName(k,fa),Modifier.weight(1f))
                            TextButton(onClick={cfg=cfg.copy(kinds=ChallengeEditing.move(cfg.kinds,k,-1))},enabled=i>0){Text("↑")}
                            TextButton(onClick={cfg=cfg.copy(kinds=ChallengeEditing.move(cfg.kinds,k,1))},enabled=i<cfg.kinds.lastIndex){Text("↓")}
                        }}
                    }
                    if(cfg.kinds.any{it in listOf(ChallengeKind.MATH,ChallengeKind.MEMORY,ChallengeKind.PUZZLE,ChallengeKind.TYPING)}){
                        Text(ct(fa,"Difficulty","سطح دشواری"),style=MaterialTheme.typography.titleMedium)
                        Text(difficultyTitle(cfg.difficulty,fa),color=MaterialTheme.colorScheme.primary)
                        Slider(cfg.difficulty.toFloat(),{cfg=cfg.copy(difficulty=it.roundToInt())},valueRange=1f..4f,steps=2)
                        if(cfg.kinds.size>1)Text(ct(fa,"Shared by math, memory, puzzle and typing.","سطح مشترک ریاضی، حافظه، پازل و تایپ."),style=MaterialTheme.typography.bodySmall)
                    }
                    Stepper(ct(fa,"Rounds","تعداد دور"),cfg.rounds,1,5){cfg=cfg.copy(rounds=it)}
                    Text(ct(fa,"Total tasks: ","تعداد تکلیف‌ها: ")+(if(cfg.mode==ChallengeMode.COMBINED)cfg.rounds*cfg.kinds.size else cfg.rounds),style=MaterialTheme.typography.bodySmall)
                    if(ChallengeKind.STEPS in cfg.kinds){
                        HorizontalDivider();Stepper(ct(fa,"Steps to walk","تعداد قدم"),cfg.steps,5,200,5){cfg=cfg.copy(steps=it)}
                        Slider(cfg.steps.toFloat(),{cfg=cfg.copy(steps=it.roundToInt())},valueRange=5f..200f)
                        Text(ct(fa,"Motion permission and a supported sensor are required. Practice before relying on it.","مجوز فعالیت حرکتی و حسگر سازگار لازم است؛ ابتدا تمرین کن."),style=MaterialTheme.typography.bodySmall)
                    }
                    if(ChallengeKind.QR in cfg.kinds){
                        HorizontalDivider()
                        Text(ct(fa,"QR targets","کدهای QR"),style=MaterialTheme.typography.titleMedium)
                        Text(cfg.qrIds.map{id->targets.firstOrNull{it.id==id}?.name?:ct(fa,"Missing code","کد ناموجود")}.joinToString(" · ").ifBlank{ct(fa,"No code selected","هنوز کدی انتخاب نشده")})
                        OutlinedButton(onClick={page="qr"},modifier=Modifier.fillMaxWidth().heightIn(min=52.dp)){Text(ct(fa,"Choose / create / activate QR","انتخاب، ساخت و فعال‌سازی QR"))}
                        if(!valid)Text(ct(fa,"Choose activated QR codes before saving.","پیش از ذخیره، کدهای فعال را انتخاب کن."),color=MaterialTheme.colorScheme.error)
                    }
                    OutlinedButton(onClick={page="practice"},enabled=valid&&cfg.enabled,modifier=Modifier.fillMaxWidth().heightIn(min=52.dp)){Text(ct(fa,"Practice these settings","تمرین با همین تنظیمات"))}
                }
                Button(enabled=valid,onClick={onSave(ChallengeEditing.normalized(cfg))},modifier=Modifier.fillMaxWidth().heightIn(min=52.dp)){Text(ct(fa,"Save challenge","ذخیره چالش"))}
            }
            "qr"->{
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(10.dp)){
                    QrWorkspace(fa,selection=cfg.qrIds,mode=cfg.qrMode,onMode={m->cfg=ChallengeEditing.normalized(cfg.copy(qrMode=m))},
                        onSelect={ids->cfg=cfg.copy(qrIds=ids)},onTargets={targets=it})
                }
                Button(onClick={targets=ChallengeStore.targets(c);page="options"},modifier=Modifier.fillMaxWidth().heightIn(min=52.dp)){Text(ct(fa,"Return to challenge","بازگشت به چالش"))}
            }
            "practice"->Box(Modifier.weight(1f).fillMaxWidth()){PracticeContent(fa,ChallengeEditing.normalized(cfg)){page="options"}}
        }
    }
    if(discard)AlertDialog(onDismissRequest={discard=false},title={Text(ct(fa,"Discard challenge changes?","تغییرات چالش لغو شوند؟"))},
        text={Text(ct(fa,"Created QR codes remain in your code library.","کدهای QR ساخته‌شده در کتابخانه باقی می‌مانند."))},
        confirmButton={TextButton(onClick={discard=false;onClose()}){Text(ct(fa,"Discard","لغو تغییرات"))}},dismissButton={TextButton(onClick={discard=false}){Text(ct(fa,"Keep editing","ادامه ویرایش"))}})
}
@Composable private fun Stepper(label:String,value:Int,min:Int,max:Int,step:Int=1,change:(Int)->Unit){
    Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){
        Text(label,Modifier.weight(1f));OutlinedButton(onClick={change((value-step).coerceAtLeast(min))},enabled=value>min){Text("−")}
        Text(value.toString(),Modifier.padding(horizontal=10.dp),style=MaterialTheme.typography.titleLarge)
        OutlinedButton(onClick={change((value+step).coerceAtMost(max))},enabled=value<max){Text("+")}
    }
}
