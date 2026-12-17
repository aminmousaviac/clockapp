package ir.clockapp.feature.focus

import android.os.SystemClock
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import ir.clockapp.core.designsystem.*
import ir.clockapp.engine.alarm.AlarmEngine
import ir.clockapp.engine.focus.*
import ir.clockapp.engine.prayer.PrayerReminderScheduler
import ir.clockapp.feature.music.ChoiceMenu
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.util.UUID

@Composable fun FocusScreen(fa:Boolean){
    val c=LocalContext.current;val scope=rememberCoroutineScope()
    val rev by FocusRepository.revision.collectAsState()
    val alarmRev by AlarmEngine.revision.collectAsState()
    val alarmActive=remember(alarmRev){runCatching{AlarmEngine.state(c).active.isNotEmpty()}.getOrDefault(true)}
    var session by remember{mutableStateOf<FocusSession?>(null)}
    var recent by remember{mutableStateOf<FocusSession?>(null)}
    var loaded by remember{mutableStateOf(false)}
    var failed by remember{mutableStateOf(false)}
    var retry by remember{mutableIntStateOf(0)}
    var busy by remember{mutableStateOf(false)}
    var error by rememberSaveable{mutableStateOf("")}
    var tab by rememberSaveable{mutableIntStateOf(0)}
    var raw by rememberSaveable{mutableStateOf(FocusCodec.preset(FocusPresets.pomodoro()).toString())}
    val preset=remember(raw){FocusCodec.preset(JSONObject(raw))}
    var title by rememberSaveable{mutableStateOf("")}
    var taskId by rememberSaveable{mutableStateOf<String?>(null)}
    var projectId by rememberSaveable{mutableStateOf<String?>(null)}
    var habitId by rememberSaveable{mutableStateOf<String?>(null)}
    var tags by rememberSaveable{mutableStateOf(arrayListOf<String>())}
    val link=FocusLink(taskId,projectId,habitId,tags.toSet())
    var editor by rememberSaveable{mutableStateOf<String?>(null)}
    var confirmFinish by rememberSaveable{mutableStateOf(false)}
    var detail by rememberSaveable{mutableStateOf<String?>(null)}
    var muted by rememberSaveable{mutableStateOf(false)}
    val owner=LocalLifecycleOwner.current
    var visible by remember{mutableStateOf(owner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED))}
    val projectionClock=remember{FocusRepository.now(c)}
    var elapsed by remember{mutableLongStateOf(SystemClock.elapsedRealtime())}
    DisposableEffect(owner){
        val obs=LifecycleEventObserver{_,event->
            if(event==Lifecycle.Event.ON_RESUME){visible=true;FocusScheduler.request(c)}
            if(event==Lifecycle.Event.ON_PAUSE||event==Lifecycle.Event.ON_STOP){
                visible=false;FocusAudio.stop();FocusScheduler.request(c)
            }
        }
        owner.lifecycle.addObserver(obs)
        onDispose{owner.lifecycle.removeObserver(obs);FocusAudio.stop();FocusScheduler.request(c)}
    }
    LaunchedEffect(retry){FocusScheduler.request(c)}
    LaunchedEffect(rev,retry){
        try{
            val old=session
            val next=FocusRepository.snapshot(c)
            session=next;loaded=true;failed=false
            if(old!=null&&next==null){
                recent=FocusRepository.historyItem(c,old.id)
            }else if(next==null&&recent==null)recent=FocusRepository.history(c).items.firstOrNull()
        }catch(e:CancellationException){throw e}catch(_:Exception){failed=true;loaded=true}
    }
    // Project in memory each frame; checkpoint only every 15 seconds or at a boundary.
    LaunchedEffect(session?.id,session?.status,session?.clock?.elapsed,visible){
        val saved=session?:return@LaunchedEffect
        if(!visible||saved.status!=FocusStatus.RUNNING)return@LaunchedEffect
        while(true){
            elapsed=SystemClock.elapsedRealtime()
            val boundary=FocusPolicy.nextBoundary(saved)
            if(elapsed-saved.clock.elapsed>=15_000L||boundary!=null&&elapsed>=boundary){
                try{FocusRepository.checkpoint(c)}catch(e:CancellationException){throw e}catch(_:Exception){failed=true}
                break
            }
            delay(250)
        }
    }
    val shown=session?.let{s->FocusPolicy.advance(s,projectionClock.copy(elapsed=maxOf(projectionClock.elapsed,elapsed),wall=System.currentTimeMillis().coerceAtLeast(0)))}
    val playing=shown?.let{it.status==FocusStatus.RUNNING&&it.current.kind==PhaseKind.WORK&&visible&&tab==0&&!muted&&!alarmActive}==true
    DisposableEffect(playing,session?.id,session?.preset?.sound){
        if(playing)shown?.let{FocusAudio.play(c,it.preset.sound){error=local(fa,"Sound unavailable; focus continues silently.","صدا در دسترس نیست؛ تمرکز بی‌صدا ادامه دارد.")}}
        else FocusAudio.stop()
        onDispose{FocusAudio.stop()}
    }
    var priorPhase by remember{mutableStateOf<Pair<String,Int>?>(null)}
    LaunchedEffect(session?.id,session?.phase,recent?.id){
        val now=session?.let{it.id to it.phase}
        val old=priorPhase
        if(visible&&tab==0&&!alarmActive&&!muted&&old!=null){
            if(now!=null&&old.first==now.first&&old.second!=now.second)session?.let{FocusAudio.cue(c,it.preset.sound)}
            else if(now==null&&recent?.id==old.first)recent?.let{FocusAudio.cue(c,it.preset.sound)}
        }
        priorPhase=now
    }
    fun mutate(block:suspend ()->Unit){
        if(busy)return;busy=true;error=""
        scope.launch{
            try{block()}catch(e:CancellationException){throw e}
            catch(_:Exception){error=local(fa,"Operation failed. Check active alarms, storage and selections.","عملیات ناموفق بود؛ زنگ فعال، ذخیره‌سازی و انتخاب‌ها را بررسی کن.")}
            finally{busy=false}
        }
    }
    TabRow(tab){
        Tab(tab==0,{tab=0},text={Text(local(fa,"Focus","تمرکز"))})
        Tab(tab==1,{tab=1},text={Text(local(fa,"Presets","الگوها"))})
        Tab(tab==2,{tab=2},text={Text(local(fa,"History","تاریخچه"))})
        Tab(tab==3,{tab=3},text={Text(local(fa,"Reports","گزارش"))})
    }
    if(failed)StatusNotice(NoticeKind.ERROR,local(fa,"Focus information unavailable","اطلاعات تمرکز در دسترس نیست"),
        local(fa,"Stored data was not reset.","داده‌های ذخیره‌شده بازنشانی نشده‌اند."),local(fa,"Retry","تلاش مجدد"),{retry++})
    if(!loaded)LinearProgressIndicator(Modifier.fillMaxWidth())
    when(tab){
        0->if(loaded&&!failed){
            val active=session
            if(active!=null&&shown!=null){
                ActiveFocusCard(fa,shown,alarmActive,busy,
                    onPrimary={mutate{
                        if(shown.status==FocusStatus.RUNNING)FocusRepository.pause(c,active.id)
                        else FocusRepository.resume(c,active.id)
                    }},onFinish={confirmFinish=true})
                if(active.preset.sound.uri!=null)CheckOption(local(fa,"Mute focus audio","بی‌صدا کردن تمرکز"),muted,{muted=it})
            }else{
                Text(local(fa,"What are you focusing on?","روی چه چیزی تمرکز می‌کنی؟"),style=MaterialTheme.typography.headlineSmall)
                OutlinedTextField(title,{title=it.take(150)},label={Text(local(fa,"Session title (optional)","عنوان جلسه (اختیاری)"))},singleLine=true,modifier=Modifier.fillMaxWidth())
                val defaults=FocusPresets.defaults()
                listOf(defaults[0],defaults[2],defaults[4]).forEach{p->
                    GoalChoice(presetLabel(p,fa),presetSummary(p,fa),preset.id==p.id,{raw=FocusCodec.preset(p).toString()})
                }
                OutlinedCard(Modifier.fillMaxWidth()){
                    Column(Modifier.padding(12.dp)){
                        Text(presetLabel(preset,fa),style=MaterialTheme.typography.titleMedium)
                        Text(presetSummary(preset,fa),style=MaterialTheme.typography.bodySmall)
                        ActionPair(local(fa,"Customize","تنظیم الگو"),{editor=raw},local(fa,"All presets","همه الگوها"),{tab=1})
                    }
                }
                Button(enabled=!busy&&!alarmActive,onClick={
                    mutate{muted=false;FocusRepository.start(c,preset,title.trim().ifBlank{presetLabel(preset,fa)},link);recent=null}
                },modifier=Modifier.fillMaxWidth().heightIn(min=52.dp)){Text(local(fa,"Start focus","شروع تمرکز"))}
                if(alarmActive)Text(local(fa,"Finish the active alarm first.","ابتدا زنگ فعال را پایان بده."),color=MaterialTheme.colorScheme.error)
                ir.clockapp.core.designsystem.DetailPage(local(fa,"Link to plans (optional)","اتصال به برنامه‌ها (اختیاری)")){
                    FocusLinkFields(fa,link,{value->taskId=value.taskId;projectId=value.projectId;habitId=value.habitId;tags=ArrayList(value.tags)})
                }
                recent?.let{s->OutlinedCard(Modifier.fillMaxWidth()){
                    Column(Modifier.padding(12.dp)){
                        Text(local(fa,"Last session","آخرین جلسه"),style=MaterialTheme.typography.titleMedium)
                        Text(s.title+" · "+focusDuration(s.focusMs,fa))
                        TextButton(onClick={detail=s.id}){Text(local(fa,"View result","مشاهده نتیجه"))}
                    }
                }}
            }
            if(!PrayerReminderScheduler.canNotify(c))StatusNotice(NoticeKind.ATTENTION,local(fa,"Notifications disabled","اعلان‌ها غیرفعال‌اند"),
                local(fa,"Session controls will not be available in notifications.","کنترل جلسه از اعلان در دسترس نیست."))
            if(!PrayerReminderScheduler.exact(c))Text(local(fa,"Android may delay phase reminders. Elapsed time is still measured independently.","اندروید ممکن است اعلان مرحله را با تأخیر اجرا کند؛ مدت جلسه مستقل اندازه‌گیری می‌شود."),style=MaterialTheme.typography.bodySmall)
        }
        1->FocusPresetLibrary(fa,onUse={p->raw=FocusCodec.preset(p).toString();tab=0},onEdit={editor=FocusCodec.preset(it).toString()})
        2->FocusHistory(fa){detail=it}
        3->FocusReportScreen(fa)
    }
    if(error.isNotBlank())StatusNotice(NoticeKind.ERROR,local(fa,"Could not complete the action","عملیات انجام نشد"),error)
    editor?.let{value->FocusPresetEditor(fa,remember(value){FocusCodec.preset(JSONObject(value))},{editor=null}){p->
        raw=FocusCodec.preset(p).toString();editor=null;tab=0
    }}
    if(confirmFinish)AlertDialog(onDismissRequest={confirmFinish=false},title={Text(local(fa,"End session?","جلسه پایان یابد؟"))},
        text={Text(local(fa,"Measured focus and rest time will be kept in history, including an early finish.","مدت ثبت‌شده تمرکز و استراحت، حتی در پایان زودهنگام، در تاریخچه حفظ می‌شود."))},
        confirmButton={TextButton(enabled=!busy,onClick={val id=session?.id;confirmFinish=false;if(id!=null)mutate{FocusRepository.finish(c,id)}}){Text(local(fa,"Finish","پایان"))}},
        dismissButton={TextButton(onClick={confirmFinish=false}){Text(local(fa,"Continue session","ادامه جلسه"))}})
    detail?.let{id->FocusHistoryDetail(fa,id){detail=null}}
}
@Composable private fun ActiveFocusCard(fa:Boolean,s:FocusSession,alarm:Boolean,busy:Boolean,onPrimary:()->Unit,onFinish:()->Unit){
    OutlinedCard(Modifier.fillMaxWidth()){
        Column(Modifier.padding(20.dp),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(12.dp)){
            Text(s.title,style=MaterialTheme.typography.titleLarge,textAlign=TextAlign.Center)
            Text(phaseTitle(s.current.kind,fa),style=MaterialTheme.typography.titleMedium)
            Text(ir.clockapp.engine.calendar.ClockFormat.digits(local(fa,"Phase ${s.phase+1} of ${s.preset.phases.size}","مرحله ${s.phase+1} از ${s.preset.phases.size}"),if(fa)ir.clockapp.engine.calendar.ClockDigits.PERSIAN else ir.clockapp.engine.calendar.ClockDigits.LATIN),style=MaterialTheme.typography.labelLarge)
            val remaining=s.current.durationMs?.minus(s.phaseMs)?.coerceAtLeast(0L)
            Text(local(fa,if(remaining==null)"Elapsed time" else "Time remaining",if(remaining==null)"زمان سپری‌شده" else "زمان باقی‌مانده"),style=MaterialTheme.typography.labelMedium)
            Text(focusDuration(remaining?:s.phaseMs,fa),fontSize=44.sp,textAlign=TextAlign.Center,modifier=Modifier.fillMaxWidth())
            s.current.durationMs?.let{duration->LinearProgressIndicator(progress={(s.phaseMs.toDouble()/duration).toFloat().coerceIn(0f,1f)},modifier=Modifier.fillMaxWidth())}
            Text(local(fa,"Focus: ","تمرکز: ")+focusDuration(s.focusMs,fa)+" · "+local(fa,"Rest: ","استراحت: ")+focusDuration(s.restMs,fa),style=MaterialTheme.typography.bodySmall)
            if(s.status==FocusStatus.PAUSED)Text(when(s.pauseReason){
                PauseReason.REBOOT->local(fa,"Paused at last saved point after reboot.","پس از راه‌اندازی مجدد در آخرین نقطه ذخیره‌شده مکث شد.")
                PauseReason.ALARM->local(fa,"Paused for alarm.","برای زنگ مکث شد.")
                PauseReason.NEXT_PHASE->local(fa,"Next phase is ready.","مرحله بعد آماده است.")
                else->local(fa,"Paused","مکث")
            },textAlign=TextAlign.Center)
            ActionPair(if(s.status==FocusStatus.RUNNING)local(fa,"Pause","مکث")else local(fa,"Resume","ادامه"),onPrimary,
                local(fa,"Finish","پایان"),onFinish,!busy&&s.active&&(s.status==FocusStatus.RUNNING||!alarm),!busy)
        }
    }
}
@Composable private fun FocusPresetLibrary(fa:Boolean,onUse:(FocusPreset)->Unit,onEdit:(FocusPreset)->Unit){
    val c=LocalContext.current;val scope=rememberCoroutineScope()
    val rev by FocusRepository.revision.collectAsState()
    var offset by rememberSaveable{mutableIntStateOf(0)}
    var page by remember{mutableStateOf<FocusPage<FocusPreset>?>(null)}
    var failed by remember{mutableStateOf(false)}
    var retry by remember{mutableIntStateOf(0)}
    var busy by remember{mutableStateOf(false)}
    var error by remember{mutableStateOf("")}
    var deleting by remember{mutableStateOf<FocusPreset?>(null)}
    LaunchedEffect(rev,offset,retry){
        failed=false
        try{page=FocusRepository.presets(c,offset)}catch(e:CancellationException){throw e}catch(_:Exception){failed=true}
    }
    Button(onClick={onEdit(FocusPresets.custom(UUID.randomUUID().toString(),local(fa,"Custom cycle","چرخه اختصاصی"),listOf(FocusPhase(PhaseKind.WORK,25*60_000L))))},modifier=Modifier.fillMaxWidth()){
        Text(local(fa,"New custom pattern","چرخه اختصاصی جدید"))
    }
    SettingsGroup(local(fa,"Ready to use","الگوهای آماده")){
        FocusPresets.defaults().forEach{p->OutlinedCard(Modifier.fillMaxWidth()){
            Column(Modifier.padding(12.dp)){Text(presetLabel(p,fa));Text(presetSummary(p,fa),style=MaterialTheme.typography.bodySmall)
                ActionPair(local(fa,"Use","استفاده"),{onUse(p)},local(fa,"Customize","شخصی‌سازی"),{onEdit(p)})
            }
        }}
    }
    SettingsGroup(local(fa,"Saved patterns","الگوهای ذخیره‌شده")){
        if(failed)TextButton(onClick={retry++}){Text(local(fa,"Retry","تلاش مجدد"))}
        else if(page==null)LinearProgressIndicator(Modifier.fillMaxWidth())
        page?.let{p->
            if(p.items.isEmpty())Text(local(fa,"No saved patterns yet.","هنوز الگویی ذخیره نشده است."))
            p.items.forEach{item->key(item.id){
                OutlinedCard(Modifier.fillMaxWidth()){
                    Column(Modifier.padding(12.dp)){
                        Text(item.title);Text(presetSummary(item,fa),style=MaterialTheme.typography.bodySmall)
                        ActionPair(local(fa,"Use","استفاده"),{onUse(item)},local(fa,"Edit","ویرایش"),{onEdit(item)})
                        Row{
                            TextButton(enabled=!busy,onClick={onEdit(item.copy(id=UUID.randomUUID().toString(),title=(item.title+local(fa," copy"," کپی")).take(150)))}){Text(local(fa,"Duplicate","تکثیر"))}
                            TextButton(enabled=!busy,onClick={deleting=item}){Text(local(fa,"Delete","حذف"))}
                        }
                    }
                }
            }}
            if(p.total>50)ActionPair(local(fa,"Next","بعد"),{offset=p.offset+50},local(fa,"Previous","قبل"),{offset=(p.offset-50).coerceAtLeast(0)},(p.offset+p.items.size<p.total),p.offset>0)
        }
    }
    if(error.isNotBlank())Text(error,color=MaterialTheme.colorScheme.error)
    deleting?.let{item->AlertDialog(onDismissRequest={if(!busy)deleting=null},title={Text(local(fa,"Delete preset?","الگو حذف شود؟"))},
        text={Text(local(fa,"Saved sessions and history keep their original pattern.","جلسه‌ها و تاریخچه الگوی اصلی خود را حفظ می‌کنند."))},
        confirmButton={TextButton(enabled=!busy,onClick={busy=true;scope.launch{
            try{FocusRepository.deletePreset(c,item.id);deleting=null}catch(e:CancellationException){throw e}catch(_:Exception){error=local(fa,"Delete failed.","حذف ناموفق بود.")}finally{busy=false}
        }}){Text(local(fa,"Delete","حذف"))}},dismissButton={TextButton(enabled=!busy,onClick={deleting=null}){Text(local(fa,"Cancel","انصراف"))}})}
}
