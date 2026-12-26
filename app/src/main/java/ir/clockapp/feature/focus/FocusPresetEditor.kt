package ir.clockapp.feature.focus

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import ir.clockapp.core.designsystem.*
import ir.clockapp.engine.calendar.*
import ir.clockapp.engine.focus.*
import ir.clockapp.feature.challenges.ChallengeFullPage
import ir.clockapp.feature.music.ChoiceMenu
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.util.UUID

internal fun focusKind(k:FocusKind,fa:Boolean)=when(k){
    FocusKind.POMODORO->local(fa,"Pomodoro","پومودورو")
    FocusKind.DEEP->local(fa,"Deep focus","تمرکز عمیق")
    FocusKind.FLOW->local(fa,"Free focus","تمرکز آزاد")
    FocusKind.CUSTOM->local(fa,"Custom cycle","چرخه اختصاصی")
}
internal fun phaseTitle(k:PhaseKind,fa:Boolean)=when(k){
    PhaseKind.WORK->local(fa,"Focus","تمرکز")
    PhaseKind.SHORT_BREAK->local(fa,"Short break","استراحت کوتاه")
    PhaseKind.LONG_BREAK->local(fa,"Long break","استراحت بلند")
}
internal fun focusDuration(ms:Long,fa:Boolean)=ClockFormat.digits(ir.clockapp.engine.tools.TimerMath.format(ms),if(fa)ClockDigits.PERSIAN else ClockDigits.LATIN)
internal fun presetLabel(p:FocusPreset,fa:Boolean)=if(p.id.startsWith("builtin-"))focusKind(p.kind,fa)+
    (if(p.kind==FocusKind.DEEP)" · "+(p.phases.first().durationMs!!/60_000)+local(fa," min"," دقیقه")else "")else p.title
internal fun presetSummary(p:FocusPreset,fa:Boolean)=if(p.kind==FocusKind.FLOW)local(fa,"Count up · finish when ready","شمارش آزاد · پایان به انتخاب شما")
    else local(fa,"${p.phases.count{it.kind==PhaseKind.WORK}} focus phases · ","${p.phases.count{it.kind==PhaseKind.WORK}} مرحله تمرکز · ")+
        focusDuration(p.phases.sumOf{it.durationMs?:0},fa)

@Composable internal fun FocusPresetEditor(fa:Boolean,initial:FocusPreset,onClose:()->Unit,onUse:(FocusPreset)->Unit){
    val c=LocalContext.current;val scope=rememberCoroutineScope()
    var raw by rememberSaveable(initial.id){mutableStateOf(FocusCodec.preset(initial).toString())}
    val p=remember(raw){FocusCodec.preset(JSONObject(raw))}
    fun update(next:FocusPreset){raw=FocusCodec.preset(next).toString()}
    var title by rememberSaveable(initial.id){mutableStateOf(if(initial.id.startsWith("builtin-"))presetLabel(initial,fa)else initial.title)}
    var error by rememberSaveable{mutableStateOf("")}
    var busy by remember{mutableStateOf(false)}
    var work by rememberSaveable{mutableStateOf("25")}
    var short by rememberSaveable{mutableStateOf("5")}
    var long by rememberSaveable{mutableStateOf("15")}
    var rounds by rememberSaveable{mutableStateOf("4")}
    var longEvery by rememberSaveable{mutableStateOf("4")}
    var finalBreak by rememberSaveable{mutableStateOf(true)}
    var repeatPattern by rememberSaveable{mutableStateOf("1")}
    var phaseEdit by rememberSaveable{mutableIntStateOf(-2)}
    var flowReminder by rememberSaveable(initial.id){mutableStateOf(initial.flowBreakMs?.div(60_000)?.toString().orEmpty())}
    fun attempt(block:()->Unit){try{block();error=""}catch(_:Exception){error=local(fa,"Check phase lengths, count and total duration (max 7 days).","مدت، تعداد مراحل و مجموع چرخه (حداکثر ۷ روز) را بررسی کن.")}}
    fun numeric(v:String)=ClockFormat.digits(v,ClockDigits.LATIN).filter{it in '0'..'9'}.take(4)
    val chooseAudio=rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()){uri:Uri?->
        if(uri!=null)try{
            require(uri.scheme=="content")
            c.contentResolver.takePersistableUriPermission(uri,Intent.FLAG_GRANT_READ_URI_PERMISSION)
            update(p.copy(sound=p.sound.copy(uri=uri.toString())));error=""
        }catch(_:Exception){error=local(fa,"This file cannot be kept for later playback.","دسترسی پایدار به این فایل ممکن نیست.")}
    }
    fun draft():FocusPreset{
        val reminder=if(p.kind==FocusKind.FLOW&&flowReminder.isNotBlank())requireNotNull(flowReminder.toIntOrNull()).also{require(it in 1..1440)}*60_000L else null
        return p.copy(title=title.trim(),flowBreakMs=reminder)
    }
    val valid=runCatching{draft()}.isSuccess
    var exiting by rememberSaveable{mutableStateOf(false)}
    val dirty=p!=initial || title!=(if(initial.id.startsWith("builtin-"))presetLabel(initial,fa) else initial.title) || flowReminder!=initial.flowBreakMs?.div(60_000)?.toString().orEmpty()
    fun close(){if(!busy){if(dirty)exiting=true else onClose()}}
    fun savePreset(){
        if(busy || !(valid))return

        busy=true;scope.launch{
            try{
                val d=draft().let{if(it.id.startsWith("builtin-"))it.copy(id=UUID.randomUUID().toString())else it}
                FocusRepository.savePreset(c,d);onUse(d)
            }catch(e:CancellationException){throw e}catch(_:Exception){error=local(fa,"Preset could not be saved.","ذخیره الگو ناموفق بود.")}finally{busy=false}
        }
    }
    if(exiting)ir.clockapp.core.designsystem.DraftExit(fa,valid&&!busy,{exiting=false;savePreset()},{exiting=false;onClose()},{exiting=false})
    ChallengeFullPage(local(fa,"Focus preset","الگوی تمرکز"),fa,::close){
        ScrollActionPage(Modifier.weight(1f),actions={
            if(error.isNotBlank())Text(error,color=MaterialTheme.colorScheme.error)
            FormActions(local(fa,"Use this pattern","استفاده از الگو"),{if(valid)onUse(draft())},local(fa,"Cancel","انصراف"),::close,enabled=valid,busy=busy)
            NeoButton(enabled=valid&&!busy,onClick=::savePreset,modifier=Modifier.fillMaxWidth()){Text(local(fa,"Save preset","ذخیره الگو"))}
        }){
            OutlinedTextField(title,{title=it.take(150)},label={Text(local(fa,"Name","نام الگو"))},singleLine=true,modifier=Modifier.fillMaxWidth())
            Text(focusKind(p.kind,fa),style=MaterialTheme.typography.titleMedium)
            if(p.kind==FocusKind.FLOW){
                OutlinedTextField(flowReminder,{flowReminder=numeric(it)},label={Text(local(fa,"Optional break reminder (minutes)","یادآوری اختیاری استراحت (دقیقه)"))},
                    supportingText={Text(local(fa,"Leave empty for no reminder.","برای غیرفعال‌بودن خالی بگذار."))},singleLine=true,modifier=Modifier.fillMaxWidth())
            }else{
                if(p.kind==FocusKind.POMODORO)ir.clockapp.core.designsystem.DetailPage(local(fa,"Build Pomodoro cycle","ساخت چرخه پومودورو")){
                    MinuteField(fa,work,{work=it},local(fa,"Focus minutes","دقیقه تمرکز"))
                    MinuteField(fa,short,{short=it},local(fa,"Short break minutes","دقیقه استراحت کوتاه"))
                    MinuteField(fa,long,{long=it},local(fa,"Long break minutes","دقیقه استراحت بلند"))
                    MinuteField(fa,rounds,{rounds=it},local(fa,"Rounds","تعداد دور"))
                    MinuteField(fa,longEvery,{longEvery=it},local(fa,"Long break every N rounds","استراحت بلند پس از چند دور"))
                    CheckOption(local(fa,"Include final break","استراحت پایانی"),finalBreak,{finalBreak=it})
                    NeoOutlinedButton(onClick={attempt{
                        update(FocusPresets.pomodoro(p.id,p.title,work.toInt(),short.toInt(),long.toInt(),rounds.toInt(),longEvery.toInt(),p.autoAdvance,finalBreak)
                            .copy(alarmPolicy=p.alarmPolicy,sound=p.sound))
                    }},modifier=Modifier.fillMaxWidth()){Text(local(fa,"Update draft cycle","به‌روزرسانی چرخه پیش‌نویس"))}
                }
                Text(presetSummary(p,fa),style=MaterialTheme.typography.bodyMedium)
                p.phases.forEachIndexed{i,phase->key(i){
                    NeoPanel(Modifier.fillMaxWidth()){
                        Column(Modifier.padding(8.dp)){
                            Text("${i+1}. "+phaseTitle(phase.kind,fa)+" · "+focusDuration(requireNotNull(phase.durationMs),fa))
                            Row(horizontalArrangement=Arrangement.spacedBy(2.dp)){
                                TextButton(onClick={phaseEdit=i}){Text(local(fa,"Edit","ویرایش"))}
                                TextButton(enabled=p.phases.size>1&&i>0,onClick={attempt{update(p.copy(kind=FocusKind.CUSTOM,phases=p.phases.filterIndexed{j,_->j!=i}))}}){Text(local(fa,"Remove","حذف"))}
                                TextButton(enabled=i>1,onClick={attempt{
                                    val next=p.phases.toMutableList();val value=next.removeAt(i);next.add(i-1,value)
                                    update(p.copy(kind=FocusKind.CUSTOM,phases=next))
                                }}){Text(local(fa,"Up","بالاتر"))}
                            }
                        }
                    }
                }}
                NeoOutlinedButton(enabled=p.phases.size<120,onClick={phaseEdit=-1},modifier=Modifier.fillMaxWidth()){Text(local(fa,"Add phase","افزودن مرحله"))}
                ir.clockapp.core.designsystem.DetailPage(local(fa,"Repeat this pattern","تکرار این الگو")){
                    MinuteField(fa,repeatPattern,{repeatPattern=it},local(fa,"Number of repeats","تعداد دور"))
                    NeoOutlinedButton(onClick={attempt{
                        update(FocusPresets.custom(p.id,p.title,p.phases,repeatPattern.toInt(),p.autoAdvance).copy(alarmPolicy=p.alarmPolicy,sound=p.sound))
                        repeatPattern="1"
                    }}){Text(local(fa,"Update draft repeats","به‌روزرسانی تکرار پیش‌نویس"))}
                }
                CheckOption(local(fa,"Automatically advance phases","انتقال خودکار مراحل"),p.autoAdvance,{update(p.copy(autoAdvance=it))},
                    detail=local(fa,"Otherwise wait for you before starting the next phase.","در حالت عادی برای شروع مرحله بعد منتظر انتخاب شما می‌ماند."))
            }
            ir.clockapp.core.designsystem.DetailPage(local(fa,"Alarm and sound","زنگ و صدا")){
                CheckOption(local(fa,"Pause for alarms","مکث هنگام زنگ"),p.alarmPolicy==AlarmPolicy.PAUSE,{update(p.copy(alarmPolicy=if(it)AlarmPolicy.PAUSE else AlarmPolicy.CONTINUE))},
                    detail=local(fa,"Wake alarms always have audio priority.","صدای زنگ بیدارباش همیشه اولویت دارد."))
                NeoOutlinedButton(onClick={chooseAudio.launch(arrayOf("audio/*"))},modifier=Modifier.fillMaxWidth()){
                    Text(if(p.sound.uri==null)local(fa,"Choose local background sound","انتخاب صدای پس‌زمینه محلی")else local(fa,"Replace selected sound","تغییر صدای انتخاب‌شده"))
                }
                if(p.sound.uri!=null)TextButton(onClick={update(p.copy(sound=p.sound.copy(uri=null)))}){Text(local(fa,"Remove sound","حذف صدا"))}
                Text(local(fa,"Sound volume","شدت صدا")+" · ${p.sound.volume}%")
                Slider(p.sound.volume.toFloat(),{update(p.copy(sound=p.sound.copy(volume=it.toInt())))},valueRange=0f..100f)
                CheckOption(local(fa,"Phase transition tone","صدای تغییر مرحله"),p.sound.cue,{update(p.copy(sound=p.sound.copy(cue=it)))})
                CheckOption(local(fa,"Phase vibration","لرزش تغییر مرحله"),p.sound.vibrate,{update(p.copy(sound=p.sound.copy(vibrate=it)))})
                Text(local(fa,"Sound and cues play only while the Focus screen is visible. The session itself continues in the background.","صدا و لرزش فقط هنگام نمایش صفحه تمرکز فعال‌اند؛ خود جلسه در پس‌زمینه ادامه دارد."),style=MaterialTheme.typography.bodySmall)
            }
        }
    }
    if(phaseEdit>=-1){
        val initialPhase=p.phases.getOrNull(phaseEdit)
        var kind by rememberSaveable(phaseEdit){mutableStateOf(initialPhase?.kind?.name?:PhaseKind.WORK.name)}
        var minutes by rememberSaveable(phaseEdit){mutableStateOf((initialPhase?.durationMs?.div(60_000)?:25).toString())}
        AlertDialog(onDismissRequest={phaseEdit=-2},title={Text(local(fa,"Phase","مرحله"))},text={
            Column{
                ChoiceMenu(PhaseKind.valueOf(kind),if(phaseEdit==0)listOf(PhaseKind.WORK)else PhaseKind.entries,{phaseTitle(it,fa)}){kind=it.name}
                MinuteField(fa,minutes,{minutes=it},local(fa,"Minutes","دقیقه"))
            }
        },confirmButton={TextButton(enabled=minutes.toIntOrNull()?.let{it in 1..1440}==true,onClick={
            attempt{
                val value=FocusPhase(PhaseKind.valueOf(kind),minutes.toLong()*60_000)
                val list=p.phases.toMutableList();if(phaseEdit<0)list.add(value)else list[phaseEdit]=value
                update(p.copy(kind=if(list.size==1&&p.kind==FocusKind.DEEP)FocusKind.DEEP else FocusKind.CUSTOM,phases=list))
                phaseEdit=-2
            }
        }){Text(local(fa,"Apply","اعمال"))}},dismissButton={TextButton(onClick={phaseEdit=-2}){Text(local(fa,"Cancel","انصراف"))}})
    }
}
@Composable private fun MinuteField(fa:Boolean,value:String,onChange:(String)->Unit,label:String){
    OutlinedTextField(value,{onChange(ClockFormat.digits(it,ClockDigits.LATIN).filter{ch->ch in '0'..'9'}.take(4))},label={Text(label)},singleLine=true,modifier=Modifier.fillMaxWidth())
}
