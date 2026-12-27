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
    NeoCard(onClick={open=true},modifier=Modifier.fillMaxWidth()){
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
    // A QR challenge starts with an activated code already picked.
    fun withCode(next:ChallengeConfig):ChallengeConfig{
        if(ChallengeKind.QR !in next.kinds)return next
        val codes=ChallengeStore.targets(c).filter{it.active}.map{it.id}
        return if(codes.isEmpty()||next.qrIds.any{it in codes})next else next.copy(qrIds=codes.take(1))
    }
    var cfg by rememberSaveable(stateSaver=ChallengeConfigSaver){mutableStateOf(withCode(ChallengeEditing.normalized(initial)))}
    var page by rememberSaveable{mutableStateOf("select")}
    var discard by remember{mutableStateOf(false)}
    var targets by remember{mutableStateOf(ChallengeStore.targets(c))}
    val active=targets.filter{it.active}.mapTo(hashSetOf()){it.id}
    val valid=ChallengeEditing.valid(cfg,active)&&(!requireEnabled||cfg.enabled)
    val scroll=rememberScrollState()
    fun back(){
        when(page){
            "qr"->{targets=ChallengeStore.targets(c);cfg=withCode(cfg);page="select"}
            "practice"->page="select"
            else->if(cfg!=ChallengeEditing.normalized(initial))discard=true else onClose()
        }
    }
    fun toggle(kind:ChallengeKind){
        val kinds=if(kind in cfg.kinds)cfg.kinds-kind else cfg.kinds+kind
        val mode=if(kinds.size<=1)ChallengeMode.SINGLE else if(cfg.mode==ChallengeMode.SINGLE)ChallengeMode.COMBINED else cfg.mode
        cfg=withCode(cfg.copy(kinds=kinds,mode=mode))
    }
    ChallengeFullPage(when(page){"qr"->ct(fa,"QR codes","کدهای بیدارباش");"practice"->ct(fa,"Practice","تمرین");else->ct(fa,"Configure challenges","تنظیم چالش‌های بیدارباش")},fa,::back){
        when(page){
            "qr"->Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(10.dp)){
                QrWorkspace(fa,selection=cfg.qrIds,mode=cfg.qrMode,onMode={m->cfg=ChallengeEditing.normalized(cfg.copy(qrMode=m))},
                    onSelect={ids->cfg=cfg.copy(qrIds=ids)},onTargets={targets=it},count=cfg.qrCount,onCount={cfg=cfg.copy(qrCount=it)})
                NeoButton(onClick={targets=ChallengeStore.targets(c);cfg=withCode(cfg);page="select"},modifier=Modifier.fillMaxWidth().heightIn(min=52.dp)){Text(ct(fa,"Return to settings","بازگشت به تنظیمات چالش"))}
                Spacer(Modifier.height(32.dp))
            }
            "practice"->Box(Modifier.weight(1f).fillMaxWidth()){PracticeContent(fa,ChallengeEditing.normalized(cfg)){page="select"}}
            else->ScrollActionPage(Modifier.weight(1f),scroll=scroll,actions={
                NeoButton(enabled=valid,onClick={onSave(ChallengeEditing.normalized(cfg))},modifier=Modifier.fillMaxWidth().heightIn(min=52.dp)){Text(if(cfg.enabled)ct(fa,"Save challenge settings","ذخیره تنظیمات چالش")else ct(fa,"Save without challenge","ذخیره بدون چالش"))}
            }){
                Text(ct(fa,"Switch on the tasks you want.","هر چالشی رو که می‌خوای روشن کن."),style=MaterialTheme.typography.bodyMedium)
                ChallengeKind.entries.forEach{k->key(k.name){
                    val selected=k in cfg.kinds
                    NeoPanel(Modifier.fillMaxWidth(),color=if(selected)MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surface){
                        Column(Modifier.padding(12.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){
                            Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)){
                                Column(Modifier.weight(1f)){
                                    Text(kindName(k,fa),style=MaterialTheme.typography.titleMedium)
                                    Text(kindHint(k,fa),style=MaterialTheme.typography.bodySmall)
                                }
                                Switch(selected,{toggle(k)},modifier=Modifier.semantics{contentDescription=kindName(k,fa)})
                            }
                            if(selected){
                                if(k==ChallengeKind.MATH||k==ChallengeKind.MEMORY||k==ChallengeKind.PUZZLE||k==ChallengeKind.TYPING)
                                    NeoTabs((1..4).map{difficultyTitle(it,fa)},cfg.difficultyFor(k)-1){cfg=cfg.copy(difficultyByKind=cfg.difficultyByKind+(k to it+1))}
                                if(cfg.mode!=ChallengeMode.RANDOM)
                                    Stepper(ct(fa,"How many times?","چند بار؟"),cfg.roundsFor(k),1,5){n->cfg=cfg.copy(roundsByKind=cfg.roundsByKind+(k to n))}
                                if(k==ChallengeKind.MEMORY)NeoTabs(listOf("3×3","4×4","5×5"),cfg.memoryGrid-3){cfg=cfg.copy(memoryGrid=it+3)}
                                if(k==ChallengeKind.STEPS){
                                    Stepper(ct(fa,"Steps each time","هر بار چند قدم؟"),cfg.steps,5,200,5){cfg=cfg.copy(steps=it)}
                                    ChallengeReadinessControls(fa,cfg.copy(kinds=listOf(k),mode=ChallengeMode.SINGLE))
                                }
                                if(k==ChallengeKind.QR){
                                    Text(cfg.qrIds.map{id->targets.firstOrNull{it.id==id}?.name?:ct(fa,"Missing code","کد ناموجود")}.joinToString(" · ").ifBlank{ct(fa,"No code selected","هنوز کدی انتخاب نشده")},style=MaterialTheme.typography.titleSmall)
                                    NeoOutlinedButton(onClick={page="qr"},modifier=Modifier.fillMaxWidth()){Text(ct(fa,"Change or create a code","عوض کردن یا ساختن کد"))}
                                    if(!valid)Text(ct(fa,"Activate a code before saving.","پیش از ذخیره یک کد فعال بساز."),color=MaterialTheme.colorScheme.error)
                                    ChallengeReadinessControls(fa,cfg.copy(kinds=listOf(k),mode=ChallengeMode.SINGLE))
                                }
                            }
                        }
                    }
                }}
                if(cfg.kinds.size>1){
                    Text(ct(fa,"How should they run?","چطور انجام بشن؟"),style=MaterialTheme.typography.titleMedium)
                    NeoTabs(listOf(ct(fa,"All, in order","همه، به ترتیب"),ct(fa,"Random","تصادفی")),if(cfg.mode==ChallengeMode.RANDOM)1 else 0){
                        cfg=cfg.copy(mode=if(it==1)ChallengeMode.RANDOM else ChallengeMode.COMBINED)
                    }
                    if(cfg.mode==ChallengeMode.RANDOM)Stepper(ct(fa,"How many stages?","چند مرحله؟"),cfg.rounds,1,5){cfg=cfg.copy(rounds=it)}
                    else cfg.kinds.forEachIndexed{i,k->Row(verticalAlignment=Alignment.CenterVertically){
                        Text(kindName(k,fa),Modifier.weight(1f))
                        TextButton(onClick={cfg=cfg.copy(kinds=ChallengeEditing.move(cfg.kinds,k,-1))},enabled=i>0,modifier=Modifier.heightIn(min=48.dp).semantics{contentDescription=ct(fa,"Move ${kindName(k,fa)} earlier","انتقال ${kindName(k,fa)} به قبل")}){Text("↑")}
                        TextButton(onClick={cfg=cfg.copy(kinds=ChallengeEditing.move(cfg.kinds,k,1))},enabled=i<cfg.kinds.lastIndex,modifier=Modifier.heightIn(min=48.dp).semantics{contentDescription=ct(fa,"Move ${kindName(k,fa)} later","انتقال ${kindName(k,fa)} به بعد")}){Text("↓")}
                    }}
                }
                NeoOutlinedButton(onClick={page="practice"},enabled=valid&&cfg.enabled,modifier=Modifier.fillMaxWidth().heightIn(min=52.dp)){Text(ct(fa,"Try it","امتحانش کن"))}
            }
        }
    }
    if(discard)ir.clockapp.core.designsystem.DraftExit(fa,valid,{discard=false;onSave(ChallengeEditing.normalized(cfg))},{discard=false;onClose()},{discard=false},
        ct(fa,"Created QR codes remain in your code library.","کدهای QR ساخته‌شده در کتابخانه باقی می‌مانند."))
}
@Composable private fun Stepper(label:String,value:Int,min:Int,max:Int,step:Int=1,change:(Int)->Unit){
    val fa=LocalLayoutDirection.current==LayoutDirection.Rtl
    Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){
        Text(label,Modifier.weight(1f))
        NeoOutlinedButton(onClick={change((value-step).coerceAtLeast(min))},enabled=value>min,contentPadding=PaddingValues(0.dp),modifier=Modifier.size(48.dp).semantics{contentDescription=ct(fa,"Decrease $label","کاهش $label")}){Text("−")}
        Text(ir.clockapp.engine.calendar.ClockFormat.digits(value.toString(),if(fa)ir.clockapp.engine.calendar.ClockDigits.PERSIAN else ir.clockapp.engine.calendar.ClockDigits.LATIN),Modifier.padding(horizontal=8.dp),style=MaterialTheme.typography.titleLarge)
        NeoOutlinedButton(onClick={change((value+step).coerceAtMost(max))},enabled=value<max,contentPadding=PaddingValues(0.dp),modifier=Modifier.size(48.dp).semantics{contentDescription=ct(fa,"Increase $label","افزایش $label")}){Text("+")}
    }
}
