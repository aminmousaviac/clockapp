package ir.clockapp.feature.tools

import ir.clockapp.core.designsystem.*
import android.os.SystemClock
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.Canvas
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import ir.clockapp.engine.alarm.AlarmEngine
import ir.clockapp.core.time.AppTime
import ir.clockapp.core.designsystem.ActionPair
import ir.clockapp.core.designsystem.StatusNotice
import ir.clockapp.core.designsystem.NoticeKind
import ir.clockapp.engine.tools.*
import ir.clockapp.feature.clock.cl
import ir.clockapp.core.designsystem.DisclosureSection
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.CancellationException

@Composable fun TimeTools(fa:Boolean,requestedTab:Int?=null,onEntryConsumed:()->Unit={},onFocus:()->Unit={}){
    var tab by rememberSaveable{mutableIntStateOf(0)}
    LaunchedEffect(requestedTab){if(requestedTab!=null){tab=requestedTab.coerceIn(0,3);onEntryConsumed()}}
    NeoTabs(listOf(cl(fa,"Timer","تایمر"),cl(fa,"Stopwatch","کرنومتر"),cl(fa,"Countdown","شمارش"),cl(fa,"Bedtime","خواب")),tab){tab=it}
    val holder=rememberSaveableStateHolder()
    holder.SaveableStateProvider(tab){when(tab){0->TimerScreen(fa);1->StopwatchScreen(fa);2->CountdownPanel(fa);else->BedtimePanel(fa)}}
}
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable private fun TimerScreen(fa:Boolean){
    val c=LocalContext.current
    val rev by AlarmEngine.revision.collectAsState()
    var journalRetry by remember{mutableIntStateOf(0)}
    val loaded=remember(rev,journalRetry){runCatching{AlarmEngine.timers(c) to AlarmEngine.state(c).active.map{it.id}.toSet()}}
    val pair=loaded.getOrNull()
    if(pair==null){
        StatusNotice(NoticeKind.ERROR,cl(fa,"Timer information unavailable","اطلاعات تایمر در دسترس نیست"),
            cl(fa,"Stored data was not reset. Check alarm health if recovery fails.","اطلاعات بازنشانی نشده است. در صورت شکست بازیابی، سلامت زنگ را بررسی کن."),
            cl(fa,"Retry","تلاش مجدد"),{journalRetry++})
        return
    }
    val (timers,active)=pair
    var h by rememberSaveable{mutableStateOf("0")};var m by rememberSaveable{mutableStateOf("5")};var s by rememberSaveable{mutableStateOf("0")}
    var name by rememberSaveable{mutableStateOf("")}
    var volume by rememberSaveable{mutableIntStateOf(100)}
    var vibrate by rememberSaveable{mutableStateOf(true)}
    var now by remember{mutableLongStateOf(SystemClock.elapsedRealtime())}
    var error by remember{mutableStateOf("")}
    val libraryScope=rememberCoroutineScope()
    var presetsPage by remember{mutableStateOf<LibraryPage<TimerPreset>?>(null)}
    var presetOffset by rememberSaveable{mutableIntStateOf(0)}
    var presetReload by remember{mutableIntStateOf(0)}
    var libraryBusy by remember{mutableStateOf(true)}
    var libraryError by remember{mutableStateOf(false)}
    val presets=presetsPage?.items.orEmpty()
    LaunchedEffect(presetOffset,presetReload){
        libraryBusy=true;libraryError=false
        try{presetsPage=TimeToolLibrary.presetPage(c,presetOffset)}
        catch(e:CancellationException){throw e}
        catch(_:Exception){libraryError=true}
        finally{libraryBusy=false}
    }
    fun presetAction(block:suspend ()->Unit,after:()->Unit={}){
        if(libraryBusy)return
        libraryBusy=true;libraryError=false
        libraryScope.launch{
            try{block();after();presetReload++}
            catch(e:CancellationException){throw e}
            catch(_:Exception){libraryError=true}
            finally{libraryBusy=false}
        }
    }
    var editing by remember{mutableStateOf<TimerPreset?>(null)}
    var remove by remember{mutableStateOf<Long?>(null)}
    var rename by remember{mutableStateOf<Long?>(null)}
    var renameText by rememberSaveable{mutableStateOf("")}
    val running=timers.any{it.nextAt>0}
    LaunchedEffect(running,rev){now=SystemClock.elapsedRealtime();while(running){delay(250);now=SystemClock.elapsedRealtime()}}
    val duration=runCatching{TimerMath.millis(toolNumber(h),toolNumber(m),toolNumber(s))}.getOrNull()
    fun act(block:()->Boolean){error=if(runCatching(block).getOrDefault(false))""else cl(fa,"Timer action failed; check exact alarm access and limits.","عملیات تایمر ناموفق؛ مجوز زنگ دقیق و محدودیت‌ها را بررسی کن.")}
    fun fill(p:TimerPreset){val sec=p.duration/1000;h=(sec/3600).toString();m=(sec/60%60).toString();s=(sec%60).toString();name=p.name;volume=p.volume;vibrate=p.vibrate}
    var newOpen by rememberSaveable{mutableStateOf(timers.isEmpty())}
    val formRequester=remember{androidx.compose.foundation.relocation.BringIntoViewRequester()}
    var showForm by remember{mutableStateOf(false)}
    LaunchedEffect(showForm){if(showForm){withFrameNanos{};formRequester.bringIntoView();showForm=false}}
    if(timers.size>=20)Text(cl(fa,"20 timer slots used; remove a completed timer.","۲۰ جایگاه تایمر پر است؛ یک تایمر پایان‌یافته را حذف کن."))
    if(timers.isNotEmpty())Text(cl(fa,"My timers","تایمرهای من"),style=MaterialTheme.typography.titleMedium)
    timers.sortedWith(compareBy<ir.clockapp.engine.alarm.AlarmSpec>{if(it.id in active)0 else if(it.nextAt>0)1 else if(it.timerRemainingMs>0)2 else 3}.thenBy{it.nextAt}).forEach{a->key(a.id){
        val isRunning=a.nextAt>0;val ringing=a.id in active
        val left=if(isRunning)TimerMath.remaining(a.timerEndElapsed,now).coerceAtMost(a.timerDurationMs)else a.timerRemainingMs
        NeoPanel(Modifier.fillMaxWidth(),color=MaterialTheme.colorScheme.secondaryContainer){Column(Modifier.padding(12.dp),verticalArrangement=Arrangement.spacedBy(6.dp)){
            Text(AlarmEngine.label(c,a.id),style=MaterialTheme.typography.titleMedium)
            TimerDial(toolDisplay(TimerMath.format(left),fa),left.toFloat().div(a.timerDurationMs.coerceAtLeast(1L)).coerceIn(0f,1f))
            Text(when{ringing->cl(fa,"Time is up","زمان تمام شد");isRunning->cl(fa,"Running","در حال شمارش");left>0->cl(fa,"Paused","متوقف موقت");else->cl(fa,"Completed","پایان یافته")})
            if(isRunning)Text(java.time.Instant.ofEpochMilli(a.nextAt).atZone(AppTime.localZone(java.time.Instant.ofEpochMilli(a.nextAt))).toLocalDateTime().toString().replace('T',' '),style=MaterialTheme.typography.bodySmall)
            Row(horizontalArrangement=Arrangement.spacedBy(4.dp)){
                if(isRunning&&!ringing)NeoButton(onClick={act{AlarmEngine.pauseTimer(c,a.id)}}){Text(cl(fa,"Pause","مکث"))}
                if(!isRunning&&!ringing)NeoButton(onClick={act{AlarmEngine.startTimer(c,a.timerDurationMs,if(left>0)left else a.timerDurationMs,id=a.id)}}){Text(if(left>0)cl(fa,"Resume","ادامه")else cl(fa,"Repeat","تکرار"))}
            }
            Row(horizontalArrangement=Arrangement.spacedBy(4.dp)){
                TextButton(onClick={remove=a.id}){Text(if(ringing)cl(fa,"Stop and remove","قطع و حذف")else cl(fa,"Remove","حذف"))}
                TextButton(onClick={rename=a.id;renameText=AlarmEngine.label(c,a.id)}){Text(cl(fa,"Name","نام"))}
            }
        }}
    }}
    if(timers.isNotEmpty())NeoButton(onClick={newOpen=!newOpen},modifier=Modifier.fillMaxWidth()){Text(if(newOpen)cl(fa,"Close new timer","بستن تایمر جدید")else cl(fa,"+ New timer","+ تایمر جدید"))}
    if(timers.isEmpty()||newOpen){
        Column(Modifier.fillMaxWidth().bringIntoViewRequester(formRequester),verticalArrangement=Arrangement.spacedBy(8.dp)){
            Text(cl(fa,"New timer","تایمر جدید"),style=MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement=Arrangement.spacedBy(4.dp)){
                TimeField(h,{h=it},cl(fa,"Hours","ساعت"),Modifier.weight(1f));TimeField(m,{m=it},cl(fa,"Minutes","دقیقه"),Modifier.weight(1f));TimeField(s,{s=it},cl(fa,"Seconds","ثانیه"),Modifier.weight(1f))
            }
            Text(cl(fa,"Quick durations","زمان‌های آماده"),style=MaterialTheme.typography.labelLarge)
            listOf(1,5,10,25).chunked(2).forEach{group->
                Row(horizontalArrangement=Arrangement.spacedBy(6.dp)){group.forEach{n->
                    FilterChip(duration==n*60000L,{h="0";m=n.toString();s="0"},label={Text(ir.clockapp.engine.calendar.ClockFormat.digits(n.toString(),if(fa)ir.clockapp.engine.calendar.ClockDigits.PERSIAN else ir.clockapp.engine.calendar.ClockDigits.LATIN)+cl(fa," min"," دقیقه"))},modifier=Modifier.weight(1f))
                }}
            }
            ir.clockapp.core.designsystem.DetailPage(cl(fa,"Timer options","تنظیمات تایمر"),name.ifBlank{cl(fa,"$volume% volume","صدا $volume٪")}){
            OutlinedTextField(name,{name=it.take(100)},label={Text(cl(fa,"Name (optional)","نام اختیاری"))},modifier=Modifier.fillMaxWidth(),singleLine=true)
            Text(cl(fa,"Volume: ","شدت صدا: ")+volume+"%");Slider(volume.toFloat(),{volume=it.toInt().coerceIn(1,100)},valueRange=1f..100f)
            Row(verticalAlignment=Alignment.CenterVertically){Text(cl(fa,"Vibrate","لرزش"),Modifier.weight(1f));Switch(vibrate,{vibrate=it})}
            }
            NeoButton(enabled=duration!=null&&duration>0&&timers.size<20,onClick={act{AlarmEngine.startTimer(c,duration!!,label=name,volume=volume,vibrate=vibrate)};if(error.isBlank())newOpen=false},modifier=Modifier.fillMaxWidth()){Text(cl(fa,"Start","شروع"))}
            NeoOutlinedButton(enabled=duration!=null&&duration>0&&!libraryBusy&&!libraryError&&presetsPage!=null&&presetsPage!!.total<TimeToolCodec.PRESET_LIMIT,onClick={editing=TimerPreset(java.util.UUID.randomUUID().toString(),name.ifBlank{cl(fa,"Timer","تایمر")+" "+TimerMath.format(duration!!)},duration!!,volume,vibrate)},modifier=Modifier.fillMaxWidth()){Text(cl(fa,"Save preset","ذخیره تایمر پرکاربرد"))}
        }
    }
    var presetsOpen by rememberSaveable{mutableStateOf(false)}
    var deletePreset by remember{mutableStateOf<TimerPreset?>(null)}
    NeoOutlinedButton(onClick={presetsOpen=true},modifier=Modifier.fillMaxWidth()){Text(cl(fa,"Saved presets","تایمرهای پرکاربرد"))}
    if(presetsOpen)ir.clockapp.core.designsystem.FullPage(cl(fa,"Saved presets","تایمرهای پرکاربرد"),fa,{presetsOpen=false}){
        ir.clockapp.core.designsystem.ScrollActionPage(Modifier.weight(1f),actions={}){
            if(error.isNotBlank())Text(error,color=MaterialTheme.colorScheme.error)
    if(libraryBusy)LinearProgressIndicator(Modifier.fillMaxWidth())
    if(libraryError){
        Text(cl(fa,"Could not read or save the timer library. Stored data was not reset.","خواندن یا ذخیره کتابخانه تایمر ناموفق بود. اطلاعات ذخیره‌شده بازنشانی نشده است."),color=MaterialTheme.colorScheme.error)
        TextButton(enabled=!libraryBusy,onClick={presetReload++}){Text(cl(fa,"Retry","تلاش مجدد"))}
    }
    if(!libraryBusy&&!libraryError&&presetsPage?.total==0)Text(cl(fa,"Save a timer to reuse it here.","تایمر ذخیره‌شده‌ای وجود ندارد."))
    if(presetsPage?.total==TimeToolCodec.PRESET_LIMIT)Text(cl(fa,"Preset library is full; remove an unused preset first.","ظرفیت الگوها تکمیل است؛ ابتدا یک الگوی غیرضروری حذف کن."))
    presets.forEach{p->NeoPanel(Modifier.fillMaxWidth()){Column(Modifier.padding(10.dp)){
        Text(p.name+" · "+TimerMath.format(p.duration))
        ir.clockapp.core.designsystem.ActionPair(cl(fa,"Load","بارگذاری"),{fill(p);newOpen=true;presetsOpen=false},
            cl(fa,"Start","شروع"),{
                act{AlarmEngine.startTimer(c,p.duration,label=p.name,volume=p.volume,vibrate=p.vibrate)}
                if(error.isBlank())presetsOpen=false
            },true,timers.size<20)
        ir.clockapp.core.designsystem.ActionPair(cl(fa,"Rename","تغییر نام"),{editing=p},cl(fa,"Delete","حذف"),{deletePreset=p},!libraryBusy,!libraryBusy)

    }}}
    presetsPage?.let{page->if(page.total>TimeToolLibrary.PAGE_SIZE){
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically){
            TextButton(enabled=!libraryBusy&&page.offset>0,onClick={presetOffset=(page.offset-TimeToolLibrary.PAGE_SIZE).coerceAtLeast(0)}){Text(cl(fa,"Previous","قبلی"))}
            Text("${page.offset+1}–${page.offset+page.items.size} / ${page.total}",style=MaterialTheme.typography.bodySmall)
            TextButton(enabled=!libraryBusy&&page.hasMore,onClick={presetOffset=page.offset+TimeToolLibrary.PAGE_SIZE}){Text(cl(fa,"Next","بعدی"))}
        }
    }}
    }
    }
    deletePreset?.let{p->AlertDialog(onDismissRequest={deletePreset=null},title={Text(cl(fa,"Delete preset?","الگو حذف شود؟"))},
        text={Text(p.name)},confirmButton={TextButton(onClick={deletePreset=null;presetAction({TimeToolLibrary.deletePreset(c,p.id)})}){Text(cl(fa,"Delete","حذف"))}},
        dismissButton={TextButton(onClick={deletePreset=null}){Text(cl(fa,"Cancel","انصراف"))}})}
    editing?.let{p->var title by remember(p.id){mutableStateOf(p.name)};AlertDialog(onDismissRequest={editing=null},title={Text(cl(fa,"Preset name","نام تایمر پرکاربرد"))},text={Column{OutlinedTextField(title,{title=it.take(100)},singleLine=true);if(libraryError)Text(cl(fa,"Save failed; retry.","ذخیره ناموفق؛ دوباره تلاش کن."),color=MaterialTheme.colorScheme.error)}},confirmButton={TextButton(enabled=title.isNotBlank()&&!libraryBusy,onClick={presetAction({TimeToolLibrary.save(c,p.copy(name=title.trim()))},{editing=null})}){Text(cl(fa,"Save","ذخیره"))}},dismissButton={TextButton(onClick={editing=null}){Text(cl(fa,"Cancel","انصراف"))}})}
    remove?.let{id->AlertDialog(onDismissRequest={remove=null},title={Text(cl(fa,"Stop and remove this timer?","این تایمر قطع و حذف شود؟"))},text={Text(cl(fa,"Other timers remain unchanged.","سایر تایمرها بدون تغییر می‌مانند."))},confirmButton={TextButton(onClick={act{AlarmEngine.resetTimer(c,id);true};remove=null}){Text(cl(fa,"Remove","حذف"))}},dismissButton={TextButton(onClick={remove=null}){Text(cl(fa,"Cancel","انصراف"))}})}
    rename?.let{id->AlertDialog(onDismissRequest={rename=null},title={Text(cl(fa,"Timer name","نام تایمر"))},text={OutlinedTextField(renameText,{renameText=it.take(100)},singleLine=true)},confirmButton={TextButton(onClick={act{AlarmEngine.renameTimer(c,id,renameText);true};rename=null}){Text(cl(fa,"Save","ذخیره"))}},dismissButton={TextButton(onClick={rename=null}){Text(cl(fa,"Cancel","انصراف"))}})}
    if(error.isNotBlank())Text(error,color=MaterialTheme.colorScheme.error)
    DisclosureSection(cl(fa,"How timers work","درباره تایمرها")){Text(cl(fa,"Timers continue independently. Simultaneous alerts play in order; reboot recovery uses saved deadlines.","تایمرها مستقل‌اند؛ زنگ‌های هم‌زمان به‌ترتیب پخش می‌شوند و پس از راه‌اندازی مجدد، موعدهای ذخیره‌شده مبنا هستند."),style=MaterialTheme.typography.bodySmall)}
}
@Composable private fun TimeField(value:String,change:(String)->Unit,label:String,modifier:Modifier){
    OutlinedTextField(value,{change(it.filter(Char::isDigit).take(2))},modifier=modifier,label={Text(label)},singleLine=true,keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Number))
}
@Composable private fun StopwatchScreen(fa:Boolean){
    val c=LocalContext.current
    val owner=LocalLifecycleOwner.current
    var state by remember{mutableStateOf(StopwatchStore.read(c))}
    var now by remember{mutableLongStateOf(SystemClock.elapsedRealtime())}
    var error by remember{mutableStateOf(false)}
    var reset by rememberSaveable{mutableStateOf(false)}
    fun save(s:StopwatchState){runCatching{StopwatchStore.save(c,s)}.onSuccess{state=s;error=false}.onFailure{error=true}}
    val latest by rememberUpdatedState(state)
    DisposableEffect(owner){
        val observer=LifecycleEventObserver{_,event->
            if(event==Lifecycle.Event.ON_STOP&&latest.running)save(StopwatchStore.checkpoint(c,latest))
        }
        owner.lifecycle.addObserver(observer)
        onDispose{owner.lifecycle.removeObserver(observer);if(latest.running)runCatching{StopwatchStore.save(c,StopwatchStore.checkpoint(c,latest))}}
    }
    LaunchedEffect(state.running,state.started){
        while(state.running){now=SystemClock.elapsedRealtime();delay(30)}
        now=SystemClock.elapsedRealtime()
    }
    val total=state.elapsed(now)
    NeoPanel(Modifier.fillMaxWidth()){
        Column(Modifier.padding(16.dp),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(10.dp)){
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr){Text(toolDisplay(TimerMath.format(total,true),fa),style=MaterialTheme.typography.displaySmall,textAlign=TextAlign.Center,maxLines=1)}
            Text(if(state.running)cl(fa,"Running","در حال شمارش")else cl(fa,"Paused","متوقف"),style=MaterialTheme.typography.labelLarge)
            ActionPair(if(state.running)cl(fa,"Pause","توقف")else if(total>0)cl(fa,"Resume","ادامه")else cl(fa,"Start","شروع"),{
                val t=SystemClock.elapsedRealtime()
                if(state.running)save(state.copy(accumulated=state.elapsed(t),started=0,running=false))
                else save(state.copy(started=t,running=true,boot=TimerMath.boot(c)))
            },cl(fa,"Lap","ثبت دور"),{
                val lap=state.elapsed(SystemClock.elapsedRealtime())
                save(state.copy(laps=state.laps+lap))
            },secondEnabled=state.running&&state.laps.size<500)
            TextButton(enabled=total>0,onClick={reset=true}){Text(cl(fa,"Reset","بازنشانی"))}
            if(error)Text(cl(fa,"Could not save stopwatch","ذخیره کرنومتر ناموفق"),color=MaterialTheme.colorScheme.error)
        }
    }
    if(reset)AlertDialog(onDismissRequest={reset=false},title={Text(cl(fa,"Reset stopwatch?","کرنومتر صفر شود؟"))},text={Text(cl(fa,"Current laps will be cleared. Saved sessions stay.","دورهای فعلی پاک می‌شوند؛ جلسه‌های ذخیره‌شده باقی می‌مانند."))},confirmButton={TextButton(onClick={save(StopwatchState(boot=TimerMath.boot(c)));reset=false}){Text(cl(fa,"Reset","بازنشانی"))}},dismissButton={TextButton(onClick={reset=false}){Text(cl(fa,"Cancel","انصراف"))}})
    if(state.laps.isNotEmpty()){
        DisclosureSection(cl(fa,"Lap times","زمان دورها"),cl(fa,"${state.laps.size} laps","${state.laps.size} دور"),initiallyOpen=true){
        val splits=state.laps.mapIndexed{i,t->t-state.laps.getOrElse(i-1){0L}}
        val best=splits.minOrNull();val worst=splits.maxOrNull()
        Row(Modifier.fillMaxWidth()){
            Text(cl(fa,"Lap","دور"),Modifier.weight(.5f),style=MaterialTheme.typography.labelMedium)
            Text(cl(fa,"Split","زمان دور"),Modifier.weight(1f),style=MaterialTheme.typography.labelMedium)
            Text(cl(fa,"Total","زمان کل"),Modifier.weight(1f),style=MaterialTheme.typography.labelMedium)
        }
        state.laps.indices.reversed().forEach{i->
            val previous=state.laps.getOrElse(i-1){0L}
            Row(Modifier.fillMaxWidth().padding(vertical=4.dp)){
                Text(toolDisplay("#${i+1}",fa),Modifier.weight(.5f))
                Column(Modifier.weight(1f)){
                    Text(toolDisplay(TimerMath.format(state.laps[i]-previous,true),fa))
                    if(splits.size>1&&best!=worst){if(splits[i]==best)Text(cl(fa,"Fastest","سریع‌ترین"),color=MaterialTheme.colorScheme.primary,style=MaterialTheme.typography.labelSmall)else if(splits[i]==worst)Text(cl(fa,"Slowest","کندترین"),style=MaterialTheme.typography.labelSmall)}
                }
                Text(toolDisplay(TimerMath.format(state.laps[i],true),fa),Modifier.weight(1f))
            }
        }
    }}
    StopwatchArchive(fa,state,total)
    Text(cl(fa,"Continues when the app is closed; after reboot it stops at the last saved checkpoint.","با بستن برنامه ادامه می‌یابد؛ بعد از ری‌استارت در آخرین نقطه ذخیره‌شده متوقف می‌شود."),style=MaterialTheme.typography.bodySmall)
}

private fun toolDisplay(s:String,fa:Boolean)=ir.clockapp.engine.calendar.ClockFormat.digits(s,if(fa)ir.clockapp.engine.calendar.ClockDigits.PERSIAN else ir.clockapp.engine.calendar.ClockDigits.LATIN)
private fun toolNumber(s:String):Int = ir.clockapp.engine.calendar.ClockFormat.digits(s.ifBlank{"0"},ir.clockapp.engine.calendar.ClockDigits.LATIN).toInt()
@Composable private fun TimerDial(time:String,progress:Float){
    val track=MaterialTheme.colorScheme.outline.copy(alpha=.28f)
    val accent=MaterialTheme.colorScheme.primary
    val ink=MaterialTheme.colorScheme.outline
    BoxWithConstraints(Modifier.fillMaxWidth(),contentAlignment=Alignment.Center){
        val diameter=minOf(maxWidth,240.dp)
        Box(Modifier.size(diameter),contentAlignment=Alignment.Center){
            Canvas(Modifier.fillMaxSize().padding(10.dp)){
                val stroke=18.dp.toPx()
                val edge=2.5.dp.toPx()
                drawCircle(track,radius=(size.minDimension-stroke)/2,style=Stroke(stroke))
                drawArc(accent,-90f,360f*progress,false,topLeft=androidx.compose.ui.geometry.Offset(stroke/2,stroke/2),
                    size=androidx.compose.ui.geometry.Size(size.width-stroke,size.height-stroke),style=Stroke(stroke,cap=StrokeCap.Butt))
                drawCircle(ink,radius=size.minDimension/2,style=Stroke(edge))
                drawCircle(ink,radius=size.minDimension/2-stroke,style=Stroke(edge))
            }
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr){Text(time,style=MaterialTheme.typography.headlineLarge,maxLines=1,textAlign=TextAlign.Center)}
        }
    }
}
