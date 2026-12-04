package ir.clockapp.feature.tools

import android.os.SystemClock
import androidx.compose.foundation.layout.*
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
import ir.clockapp.engine.tools.*
import ir.clockapp.feature.clock.cl
import kotlinx.coroutines.delay

@Composable fun TimeTools(fa:Boolean){
    var tab by rememberSaveable{mutableIntStateOf(0)}
    Text(cl(fa,"Time tools","ابزارهای زمان"),style=MaterialTheme.typography.headlineMedium)
    Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
        FilterChip(tab==0,{tab=0},label={Text(cl(fa,"Timer","تایمر"))})
        FilterChip(tab==1,{tab=1},label={Text(cl(fa,"Stopwatch","کرنومتر"))})
    }
    if(tab==0)TimerScreen(fa)else StopwatchScreen(fa)
}
@Composable private fun TimerScreen(fa:Boolean){
    val c=LocalContext.current
    val rev by AlarmEngine.revision.collectAsState()
    val a=remember(rev){AlarmEngine.timer(c)}
    val ringing=remember(rev){a!=null&&AlarmEngine.state(c).active.any{it.id==a.id}}
    var h by rememberSaveable{mutableStateOf("0")};var m by rememberSaveable{mutableStateOf("5")};var s by rememberSaveable{mutableStateOf("0")}
    var now by remember{mutableLongStateOf(SystemClock.elapsedRealtime())}
    var error by remember{mutableStateOf("")}
    val running=a!=null&&a.nextAt>0
    LaunchedEffect(running,a?.id){while(running){now=SystemClock.elapsedRealtime();delay(100)}}
    val remaining=if(running)TimerMath.remaining(a!!.timerEndElapsed,now).coerceAtMost(a.timerDurationMs)else a?.timerRemainingMs?:0L
    val duration=runCatching{TimerMath.millis(toolNumber(h),toolNumber(m),toolNumber(s))}.getOrNull()
    fun begin(total:Long,left:Long=total){
        error=if(runCatching{AlarmEngine.startTimer(c,total,left)}.getOrDefault(false))""else cl(fa,"Timer could not be scheduled. Check exact alarm permission.","زمان‌بندی تایمر ناموفق بود؛ مجوز زنگ دقیق را بررسی کن.")
    }
    ElevatedCard(Modifier.fillMaxWidth()){
        Column(Modifier.padding(16.dp),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(10.dp)){
            val display=if(a==null)duration?:0 else remaining
            val progress=if(a!=null&&a.timerDurationMs>0)(remaining.toFloat()/a.timerDurationMs).coerceIn(0f,1f)else 1f
            TimerDial(TimerMath.format(display),progress)
            if(running)Text(cl(fa,"Finishes at ","پایان در ")+java.time.Instant.ofEpochMilli(a!!.nextAt).atZone(java.time.ZoneId.systemDefault()).format(java.time.format.DateTimeFormatter.ofPattern("HH:mm")),style=MaterialTheme.typography.bodySmall)
            if(a!=null)Text(when{ringing->cl(fa,"Time is up","زمان تمام شد");running->cl(fa,"Running","در حال شمارش");remaining>0->cl(fa,"Paused","متوقف موقت");else->cl(fa,"Completed","پایان یافته")})
            if(a==null||(!running&&remaining==0L&&!ringing)){
                Row(horizontalArrangement=Arrangement.spacedBy(4.dp)){
                    TimeField(h,{h=it},cl(fa,"Hours","ساعت"),Modifier.weight(1f))
                    TimeField(m,{m=it},cl(fa,"Minutes","دقیقه"),Modifier.weight(1f))
                    TimeField(s,{s=it},cl(fa,"Seconds","ثانیه"),Modifier.weight(1f))
                }
                Row(horizontalArrangement=Arrangement.spacedBy(4.dp)){
                    listOf(1,5,10,25).forEach{n->FilterChip(duration==n*60000L,{h="0";m=n.toString();s="0"},label={Text(n.toString()+cl(fa,"m","د"))})}
                }
                if(duration==null)Text(cl(fa,"Hours 0–99; minutes and seconds 0–59.","ساعت ۰ تا ۹۹؛ دقیقه و ثانیه ۰ تا ۵۹."),color=MaterialTheme.colorScheme.error)
                Button(enabled=duration!=null&&duration>0,onClick={begin(duration!!)},modifier=Modifier.fillMaxWidth().heightIn(min=52.dp)){Text(cl(fa,"Start","شروع"))}
                if(a!=null)TextButton(onClick={begin(a.timerDurationMs)}){Text(cl(fa,"Repeat previous timer","تکرار تایمر قبلی"))}
            }
            if(running)Button(onClick={if(!runCatching{AlarmEngine.pauseTimer(c)}.getOrDefault(false))error=cl(fa,"Unable to pause","توقف موقت ناموفق")},modifier=Modifier.fillMaxWidth().heightIn(min=52.dp)){Text(cl(fa,"Pause","توقف موقت"))}
            if(a!=null&&!running&&remaining>0)Button(onClick={begin(a.timerDurationMs,remaining)},modifier=Modifier.fillMaxWidth().heightIn(min=52.dp)){Text(cl(fa,"Resume","ادامه"))}
            if(a!=null)OutlinedButton(onClick={runCatching{AlarmEngine.resetTimer(c)}.onFailure{error=cl(fa,"Reset failed","بازنشانی ناموفق")}}){Text(cl(fa,"Reset / stop","بازنشانی / قطع"))}
            if(error.isNotBlank())Text(error,color=MaterialTheme.colorScheme.error)
        }
    }
    Text(cl(fa,"The timer uses the alarm permission and a monotonic countdown. After reboot, recovery uses the saved wall-clock deadline.","تایمر از مجوز زنگ دقیق و شمارش یکنواخت استفاده می‌کند. پس از ری‌استارت، بازیابی بر اساس موعد ذخیره‌شده انجام می‌شود."),style=MaterialTheme.typography.bodySmall)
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
    ElevatedCard(Modifier.fillMaxWidth()){
        Column(Modifier.padding(16.dp),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(10.dp)){
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr){Text(TimerMath.format(total,true),style=MaterialTheme.typography.displaySmall,textAlign=TextAlign.Center,maxLines=1)}
            Text(if(state.running)cl(fa,"Running","در حال شمارش")else cl(fa,"Paused","متوقف"),style=MaterialTheme.typography.labelLarge)
            Row(horizontalArrangement=Arrangement.spacedBy(5.dp)){
                Button(onClick={
                    val t=SystemClock.elapsedRealtime()
                    if(state.running)save(state.copy(accumulated=state.elapsed(t),started=0,running=false))
                    else save(state.copy(started=t,running=true,boot=TimerMath.boot(c)))
                },modifier=Modifier.weight(1f).heightIn(min=52.dp)){Text(if(state.running)cl(fa,"Pause","توقف")else cl(fa,"Start / resume","شروع / ادامه"))}
                OutlinedButton(enabled=state.running&&state.laps.size<500,onClick={
                    val lap=state.elapsed(SystemClock.elapsedRealtime())
                    save(state.copy(laps=state.laps+lap))
                },modifier=Modifier.weight(1f).heightIn(min=52.dp)){Text(cl(fa,"Lap","دور"))}
            }
            TextButton(onClick={save(StopwatchState(boot=TimerMath.boot(c)))}){Text(cl(fa,"Reset","بازنشانی"))}
            if(error)Text(cl(fa,"Could not save stopwatch","ذخیره کرنومتر ناموفق"),color=MaterialTheme.colorScheme.error)
        }
    }
    if(state.laps.isNotEmpty()){
        Text(cl(fa,"Lap times","زمان دورها"),style=MaterialTheme.typography.titleLarge)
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
                Text("#${i+1}",Modifier.weight(.5f))
                Column(Modifier.weight(1f)){
                    Text(TimerMath.format(state.laps[i]-previous,true))
                    if(splits.size>1&&best!=worst){if(splits[i]==best)Text(cl(fa,"Fastest","سریع‌ترین"),color=MaterialTheme.colorScheme.primary,style=MaterialTheme.typography.labelSmall)else if(splits[i]==worst)Text(cl(fa,"Slowest","کندترین"),style=MaterialTheme.typography.labelSmall)}
                }
                Text(TimerMath.format(state.laps[i],true),Modifier.weight(1f))
            }
        }
    }
    Text(cl(fa,"Continues when the app is closed; after reboot it stops at the last saved checkpoint.","با بستن برنامه ادامه می‌یابد؛ بعد از ری‌استارت در آخرین نقطه ذخیره‌شده متوقف می‌شود."),style=MaterialTheme.typography.bodySmall)
}

private fun toolNumber(s:String):Int = ir.clockapp.engine.calendar.ClockFormat.digits(s.ifBlank{"0"},ir.clockapp.engine.calendar.ClockDigits.LATIN).toInt()
@Composable private fun TimerDial(time:String,progress:Float){
    val track=MaterialTheme.colorScheme.outline.copy(alpha=.28f)
    val accent=MaterialTheme.colorScheme.primary
    BoxWithConstraints(Modifier.fillMaxWidth(),contentAlignment=Alignment.Center){
        val diameter=minOf(maxWidth,240.dp)
        Box(Modifier.size(diameter),contentAlignment=Alignment.Center){
            Canvas(Modifier.fillMaxSize().padding(10.dp)){
                val stroke=9.dp.toPx()
                drawCircle(track,radius=(size.minDimension-stroke)/2,style=Stroke(stroke))
                drawArc(accent,-90f,360f*progress,false,topLeft=androidx.compose.ui.geometry.Offset(stroke/2,stroke/2),
                    size=androidx.compose.ui.geometry.Size(size.width-stroke,size.height-stroke),style=Stroke(stroke,cap=StrokeCap.Round))
            }
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr){Text(time,style=MaterialTheme.typography.headlineLarge,maxLines=1,textAlign=TextAlign.Center)}
        }
    }
}
