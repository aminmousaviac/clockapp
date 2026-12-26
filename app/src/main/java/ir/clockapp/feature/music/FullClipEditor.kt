package ir.clockapp.feature.music

import ir.clockapp.core.designsystem.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import ir.clockapp.core.designsystem.ScrollActionPage
import androidx.compose.material3.*
import ir.clockapp.core.designsystem.FormActions
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import ir.clockapp.engine.music.*
import ir.clockapp.engine.alarm.AlarmEngine
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.abs
import kotlin.math.roundToLong
import kotlin.random.Random

@Composable internal fun ColumnScope.FullClipEditor(fa:Boolean,track:Track?,initial:ClipRule,onClose:()->Unit,onReset:(()->Unit)?=null,onSave:(ClipRule)->Unit){
    val c=LocalContext.current
    val maxMs=track?.durationMs?.coerceAtLeast(1L)?:604800000L
    val initialClip=remember(track?.uri,initial){initial.resolve(maxMs,Random(42))}
    var mode by rememberSaveable(track?.uri){mutableStateOf(initial.mode.name)}
    var length by rememberSaveable(track?.uri){mutableStateOf(PlaylistEditing.timeText(initial.lengthMs))}
    var startText by rememberSaveable(track?.uri){mutableStateOf(PlaylistEditing.timeText(if(track==null)initial.startMs else initialClip.startMs))}
    var endText by rememberSaveable(track?.uri){mutableStateOf(PlaylistEditing.timeText(if(track==null)initial.endMs else initialClip.endMs))}
    var zoom by rememberSaveable{mutableIntStateOf(1)}
    var pan by rememberSaveable{mutableFloatStateOf(0f)}
    var sampleSeed by rememberSaveable{mutableIntStateOf(42)}
    var wave by remember(track?.uri){mutableStateOf<List<Float>?>(null)}
    var waveError by remember(track?.uri){mutableStateOf(false)}
    var retry by remember{mutableIntStateOf(0)}
    var playing by remember{mutableStateOf(false)}
    var ready by remember{mutableStateOf(false)}
    var playError by remember{mutableStateOf(false)}
    var player by remember{mutableStateOf<MusicPlayer?>(null)}
    var position by remember{mutableLongStateOf(0L)}
    var scrubbing by remember{mutableStateOf(false)}
    val rev by AlarmEngine.revision.collectAsState()
    val alarmActive=remember(rev){AlarmEngine.state(c).active.isNotEmpty()}
    fun stop(reset:Boolean=true){
        val old=player;player=null;playing=false;ready=false;scrubbing=false
        if(reset)position=0
        runCatching{old?.release()}
    }
    val stopper:()->Unit=remember{{stop()}}
    DisposableEffect(Unit){onDispose{MusicPreviewGate.unregister(stopper);stop()}}
    LaunchedEffect(alarmActive){if(alarmActive)stop()}
    LaunchedEffect(track?.uri,retry){
        if(track==null)return@LaunchedEffect
        wave=null;waveError=false
        try{
            wave=withTimeoutOrNull(45000){Waveform.decode(c,track,512)}
            waveError=wave==null
        }catch(e:CancellationException){throw e}catch(_:Exception){waveError=true}
    }
    LaunchedEffect(playing,ready){
        while(playing&&ready){if(!scrubbing)position=player?.positionMs()?:0L;delay(100)}
    }
    val selectedMode=SegmentMode.valueOf(mode)
    val a=PlaylistEditing.parseTime(startText)
    val b=PlaylistEditing.parseTime(endText)
    val len=PlaylistEditing.parseTime(length)?.takeIf{it>0}
    val validRange=a!=null&&b!=null&&b>a&&b<=maxMs
    val rule=when(selectedMode){
        SegmentMode.FULL->ClipRule()
        SegmentMode.CUSTOM->if(validRange)ClipRule(SegmentMode.CUSTOM,startMs=a!!,endMs=b!!)else null
        else->len?.let{ClipRule(selectedMode,it)}
    }
    val resolved=remember(rule,track?.uri,sampleSeed){track?.let{rule?.resolve(maxMs,Random(sampleSeed))}}
    fun seek(absolute:Long){
        val clip=resolved?:return
        position=(absolute-clip.startMs).coerceIn(0L,(clip.endMs-clip.startMs-1).coerceAtLeast(0L))
        if(playing)runCatching{player?.seekToMs(position)}.onFailure{playError=true;stop()}
    }
    fun setRange(x:Long,y:Long){
        stop()
        val r=PlaylistEditing.range(x,y,maxMs)
        startText=PlaylistEditing.timeText(r.startMs);endText=PlaylistEditing.timeText(r.endMs);mode=SegmentMode.CUSTOM.name
    }
    ScrollActionPage(Modifier.weight(1f),actions={
    FormActions(mt(fa,"Save section","ذخیره بازه"),{stop();rule?.let(onSave)},mt(fa,"Cancel","انصراف"),{stop();onClose()},enabled=rule!=null)
    }){
        Text(track?.title?:mt(fa,"Shared playback section","بازه مشترک پخش"),style=MaterialTheme.typography.headlineSmall)
        if(track!=null)Text(track.artist+" · "+duration(maxMs),style=MaterialTheme.typography.bodyMedium)
        else Text(mt(fa,"This rule is applied to each track separately. Short songs are clipped to their actual duration.","این قاعده برای هر آهنگ جداگانه اعمال می‌شود؛ بازه آهنگ کوتاه با مدت واقعی آن محدود می‌شود."),style=MaterialTheme.typography.bodySmall)
        Text(mt(fa,"Playback section","بخش پخش"),style=MaterialTheme.typography.titleMedium)
        SegmentMode.entries.chunked(2).forEach{row->Row(horizontalArrangement=Arrangement.spacedBy(6.dp)){
            row.forEach{m->FilterChip(selectedMode==m,{stop();if(m==SegmentMode.CUSTOM&&resolved!=null){startText=PlaylistEditing.timeText(resolved.startMs);endText=PlaylistEditing.timeText(resolved.endMs)};mode=m.name},label={Text(modeName(m,fa))})}
        }}
        if(selectedMode!=SegmentMode.FULL&&selectedMode!=SegmentMode.CUSTOM){
            TimeField(fa,mt(fa,"Section length","مدت بازه"),length,len==null){stop();length=it}
            listOf(30,60,90,120).chunked(2).forEach{group->
                Row(horizontalArrangement=Arrangement.spacedBy(5.dp)){
                    group.forEach{n->FilterChip(len==n*1000L,{stop();length=PlaylistEditing.timeText(n*1000L)},label={Text(duration(n*1000L))},modifier=Modifier.weight(1f))}
                }
            }
        }
        if(track!=null){
            Text(mt(fa,"Audio waveform","شکل موج صوتی"),style=MaterialTheme.typography.titleMedium)
            if(wave==null){
                if(!waveError)LinearProgressIndicator(Modifier.fillMaxWidth())
                Text(if(waveError)mt(fa,"Waveform unavailable; exact time editing still works.","شکل موج در دسترس نیست؛ تنظیم دقیق زمان همچنان ممکن است.")else mt(fa,"Reading actual audio…","در حال تحلیل صدای واقعی…"),style=MaterialTheme.typography.bodySmall)
                if(waveError)TextButton(onClick={retry++}){Text(mt(fa,"Retry waveform","تلاش مجدد"))}
            }
            val shown=resolved?:PlaylistEditing.range(a?:0,b?:maxMs,maxMs)
            val visible=(maxMs/zoom).coerceAtLeast(1L)
            val origin=((maxMs-visible)*pan).roundToLong().coerceIn(0L,maxMs-visible)
            val until=origin+visible
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr){
                WaveEditor(wave.orEmpty(),shown,maxMs,origin,until,if(resolved!=null)shown.startMs+position.coerceIn(0,shown.endMs-shown.startMs) else null, playing&&ready,onSeek={seek(it)},onRange={x,y->setRange(x,y)})
                Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){
                    Text(duration(origin),style=MaterialTheme.typography.labelSmall);Text(duration(until),style=MaterialTheme.typography.labelSmall)
                }
                if(resolved!=null){
                    val lengthMs=(shown.endMs-shown.startMs).coerceAtLeast(1L)
                    val progress=(position.toFloat()/lengthMs).coerceIn(0f,1f)
                    Slider(value=progress,onValueChange={v->
                        scrubbing=true;position=(v*lengthMs).roundToLong().coerceIn(0L,(lengthMs-1).coerceAtLeast(0L))
                    },onValueChangeFinished={seek(shown.startMs+position);scrubbing=false},enabled=!alarmActive,
                        modifier=Modifier.fillMaxWidth())
                    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){
                        Text(PlaylistEditing.timeText(position.coerceIn(0,lengthMs)),style=MaterialTheme.typography.labelMedium)
                        Text(PlaylistEditing.timeText(lengthMs),style=MaterialTheme.typography.labelMedium)
                    }
                    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(6.dp),verticalAlignment=Alignment.CenterVertically){
                        NeoOutlinedButton(onClick={seek(shown.startMs+position-5000)},enabled=!alarmActive){Text("−5s")}
                        NeoButton(enabled=!alarmActive,onClick={
                            if(playing){stop(false)}else{
                                playError=false
                                if(position>=lengthMs)position=0
                                val start=position
                                runCatching{
                                    MusicPreviewGate.register(stopper)
                                    val p=MusicPlayer(c,false);player=p;playing=true;ready=false
                                    p.play(track,shown,false,onEnd={stop(false);position=lengthMs},onError={playError=true;stop()},onReady={ready=true})
                                    if(start>0)p.seekToMs(start)
                                }.onFailure{playError=true;stop()}
                            }
                        },modifier=Modifier.weight(1f).heightIn(min=52.dp)){Text(if(playing)mt(fa,"Pause","مکث")else mt(fa,"Play","پخش"))}
                        NeoOutlinedButton(onClick={seek(shown.startMs+position+5000)},enabled=!alarmActive){Text("+5s")}
                    }
                    if(playing&&!ready)LinearProgressIndicator(Modifier.fillMaxWidth())
                    if(playError)Text(mt(fa,"Unable to play this file.","پخش این فایل ممکن نیست."),color=MaterialTheme.colorScheme.error)
                    if(alarmActive)Text(mt(fa,"Preview paused while an alarm is active.","هنگام زنگ خوردن، پیش‌نمایش غیرفعال است."))
                    Text(mt(fa,"Drag the playback cursor or seek bar to listen anywhere inside the selected section.","نشانگر پخش یا نوار پیشرفت را بکش تا بخش دلخواه بازه را بشنوی."),style=MaterialTheme.typography.bodySmall)
                }
                Row(verticalAlignment=Alignment.CenterVertically){
                    Text(mt(fa,"Zoom","بزرگ‌نمایی"),Modifier.weight(1f))
                    TextButton(onClick={zoom=(zoom/2).coerceAtLeast(1)},enabled=zoom>1){Text("−")}
                    Text("${zoom}×")
                    TextButton(onClick={zoom=(zoom*2).coerceAtMost(16)},enabled=zoom<16){Text("+")}
                }
                if(zoom>1)Slider(pan,{pan=it})
            }
            Text(mt(fa,"Drag either handle to choose a custom section. Zoom for precision.","برای انتخاب بازه دلخواه، دستگیره ابتدا یا انتها را بکش؛ برای دقت بیشتر بزرگ‌نمایی کن."),style=MaterialTheme.typography.bodySmall)
            if(selectedMode==SegmentMode.RANDOM){
                Text(mt(fa,"This is one example; the alarm picks a new random section.","این یک نمونه است؛ زنگ هر بار یک بخش تصادفی انتخاب می‌کند."),style=MaterialTheme.typography.bodySmall)
                TextButton(onClick={stop();sampleSeed=Random.nextInt()}){Text(mt(fa,"Another sample","نمونه دیگر"))}
            }
            Text(mt(fa,"Choose a custom section length","انتخاب مدت بازه دلخواه"),style=MaterialTheme.typography.labelLarge)
            listOf(30,60,90,120).chunked(2).forEach{group->
                Row(horizontalArrangement=Arrangement.spacedBy(5.dp)){
                    group.forEach{n->FilterChip(false,{val start=shown.startMs.coerceAtMost((maxMs-n*1000L).coerceAtLeast(0));setRange(start,(start+n*1000L).coerceAtMost(maxMs))},label={Text(duration(n*1000L))},modifier=Modifier.weight(1f))}
                }
            }
        }
        if(selectedMode==SegmentMode.CUSTOM){
            TimeField(fa,mt(fa,"Start","شروع"),startText,a==null||a>=maxMs){stop();startText=it}
            TimeField(fa,mt(fa,"End","پایان"),endText,!validRange){stop();endText=it}
            if(track!=null&&validRange){
                val start=requireNotNull(a);val end=requireNotNull(b)
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr){
                    Text(mt(fa,"Fine start adjustment","تنظیم دقیق شروع"))
                    Slider(start.toFloat()/maxMs,{v->setRange((v*maxMs).roundToLong().coerceIn(0,end-1),end)},valueRange=0f..1f)
                    Text(mt(fa,"Fine end adjustment","تنظیم دقیق پایان"))
                    Slider(end.toFloat()/maxMs,{v->setRange(start,(v*maxMs).roundToLong().coerceIn(start+1,maxMs))},valueRange=0f..1f)
                }
            }
            if(!validRange)Text(mt(fa,"End must be after start and within the track.","پایان باید بعد از شروع و در محدوده آهنگ باشد."),color=MaterialTheme.colorScheme.error)
        }
        val span=resolved?:if(selectedMode==SegmentMode.CUSTOM&&validRange)Clip(a!!,b!!)else null
        if(span!=null)NeoPanel(Modifier.fillMaxWidth()){
            Column(Modifier.padding(16.dp),horizontalAlignment=Alignment.CenterHorizontally){
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr){Text(duration(span.startMs)+" – "+duration(span.endMs),style=MaterialTheme.typography.titleLarge)}
                Text(mt(fa,"Selected duration: ","مدت انتخابی: ")+PlaylistEditing.timeText(span.endMs-span.startMs))
            }
        }
         if(onReset!=null)NeoOutlinedButton(onClick={stop();onReset()},modifier=Modifier.fillMaxWidth()){Text(mt(fa,"Use playlist default","استفاده از پیش‌فرض پلی‌لیست"))}
    }

}
@Composable private fun TimeField(fa:Boolean,label:String,value:String,error:Boolean,onChange:(String)->Unit){
    OutlinedTextField(value,{onChange(it.take(20))},label={Text(label)},singleLine=true,isError=error,modifier=Modifier.fillMaxWidth(),
        supportingText={Text(mt(fa,"Seconds or mm:ss (e.g. 1:30)","ثانیه یا دقیقه:ثانیه (مثلاً 1:30)"))})
}
@Composable private fun WaveEditor(values:List<Float>,clip:Clip,duration:Long,from:Long,to:Long,playhead:Long?,seeking:Boolean,onSeek:(Long)->Unit,onRange:(Long,Long)->Unit){
    val accent=MaterialTheme.colorScheme.primary
    val neutral=MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha=.45f)
    val background=MaterialTheme.colorScheme.surfaceVariant
    val currentClip by rememberUpdatedState(clip)
    val callback by rememberUpdatedState(onRange)
    val seekCallback by rememberUpdatedState(onSeek)
    val canSeek by rememberUpdatedState(seeking)
    val span=(to-from).coerceAtLeast(1)
    Canvas(Modifier.fillMaxWidth().height(150.dp).pointerInput(duration,from,to){
        var startHandle=true
        var dragPlayhead=false
        var live=clip
        detectDragGestures(onDragStart={p->
            live=currentClip
            val at=from+(p.x/size.width*span).roundToLong()
            val tolerance=(18.dp.toPx()/size.width*span).roundToLong()
            val nearHandle=abs(at-live.startMs)<=tolerance||abs(at-live.endMs)<=tolerance
            dragPlayhead=canSeek&&!nearHandle
            startHandle=abs(at-live.startMs)<=abs(at-live.endMs)
        }){change,_->
            change.consume()
            val at=(from+(change.position.x/size.width*span).roundToLong()).coerceIn(0,duration)
            if(dragPlayhead)seekCallback(at.coerceIn(live.startMs,live.endMs-1))
            else{
                live=if(startHandle)Clip(at.coerceIn(0,live.endMs-1),live.endMs)
                    else Clip(live.startMs,at.coerceIn(live.startMs+1,duration))
                callback(live.startMs,live.endMs)
            }
        }
    }.pointerInput(duration,from,to){
        detectTapGestures{p->
            val c=currentClip
            val at=from+(p.x/size.width*span).roundToLong()
            if(at in c.startMs until c.endMs)seekCallback(at)
        }
    }){
        drawRect(background)
        fun x(ms:Long)=(ms-from).toFloat()/span*size.width
        val left=x(clip.startMs).coerceIn(0f,size.width);val right=x(clip.endMs).coerceIn(0f,size.width)
        if(right>left)drawRect(accent.copy(alpha=.14f),Offset(left,0f),Size(right-left,size.height))
        if(values.isNotEmpty()){
            val binWidth=(duration.toDouble()/values.size/span*size.width).toFloat().coerceIn(1f,12f)
            values.forEachIndexed{i,v->
                val ms=((i+.5)*duration/values.size).toLong()
                if(ms in from..to){
                    val h=(v.coerceIn(0f,1f)*size.height*.45f).coerceAtLeast(1f)
                    drawLine(if(ms>=clip.startMs&&ms<clip.endMs)accent else neutral,Offset(x(ms),size.height/2-h),Offset(x(ms),size.height/2+h),strokeWidth=binWidth*.7f)
                }
            }
        }else drawLine(neutral,Offset(0f,size.height/2),Offset(size.width,size.height/2))
        listOf(clip.startMs,clip.endMs).forEach{ms->if(ms in from..to){
            val pos=x(ms)
            drawLine(accent,Offset(pos,0f),Offset(pos,size.height),strokeWidth=3.dp.toPx())
            drawCircle(accent,7.dp.toPx(),Offset(pos,size.height/2))
        }}
        playhead?.takeIf{it in from..to}?.let{val cursor=x(it);drawLine(accent,Offset(cursor,0f),Offset(cursor,size.height),strokeWidth=3.dp.toPx(),cap=StrokeCap.Round);drawCircle(accent,5.dp.toPx(),Offset(cursor,8.dp.toPx()))}
    }
}
