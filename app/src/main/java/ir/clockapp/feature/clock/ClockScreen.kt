package ir.clockapp.feature.clock

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import ir.clockapp.engine.calendar.*
import ir.clockapp.feature.music.ChoiceMenu
import ir.clockapp.feature.widget.FlipWidgetProvider
import kotlinx.coroutines.delay
import java.time.*
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

internal fun cl(fa:Boolean,en:String,ps:String)=if(fa)ps else en

@Composable fun clockNow(seconds:Boolean):Long {
    var now by remember{mutableLongStateOf(System.currentTimeMillis())}
    LaunchedEffect(seconds){
        val period=if(seconds)1000L else 60_000L
        while(true){
            now=System.currentTimeMillis()
            delay((period-Math.floorMod(now,period)).coerceAtLeast(50L))
        }
    }
    return now
}
@Composable fun FlipFace(o:ClockOptions,modifier:Modifier=Modifier,showNext:Boolean=true){
    val c=LocalContext.current
    val now=clockNow(o.seconds)
    val z=Instant.ofEpochMilli(now).atZone(ZoneId.systemDefault())
    val hour=ClockFormat.two(ClockFormat.hour(z.hour,o.twelve),o.digits)
    val minute=ClockFormat.two(z.minute,o.digits)
    val alpha=o.opacity/100f
    Column(modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Color(o.background).copy(alpha=alpha)).padding(12.dp),
        horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(8.dp)){
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr){
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(6.dp)){
                FlipTile(hour,o,Modifier.weight(1f))
                FlipTile(minute,o,Modifier.weight(1f))
                if(o.seconds)FlipTile(ClockFormat.two(z.second,o.digits),o,Modifier.weight(1f))
            }
        }
        if(o.twelve)Text(if(z.hour<12)cl(o.fa,"AM","قبل‌ازظهر")else cl(o.fa,"PM","بعدازظهر"),color=Color(o.foreground))
        if(o.date)Text(ClockFormat.date(z.toLocalDate(),o.calendar,o.dateStyle,o.digits,o.fa),color=Color(o.foreground),
            style=MaterialTheme.typography.titleMedium,textAlign=androidx.compose.ui.text.style.TextAlign.Center)
        if(o.nextAlarm&&showNext){
            val rev by ir.clockapp.engine.alarm.AlarmEngine.revision.collectAsState()
            val next=remember(rev,now/60_000){nextVisibleAlarm(c)}
            if(next!=null)Text(cl(o.fa,"Next alarm: ","زنگ بعدی: ")+ClockFormat.digits(Instant.ofEpochMilli(next).atZone(ZoneId.systemDefault())
                .let{z->ir.clockapp.engine.calendar.WeekdayOrder.full(z.dayOfWeek.value-1,o.fa)+" "+z.format(DateTimeFormatter.ofPattern("HH:mm"))},o.digits),color=Color(o.foreground))
        }
    }
}
fun nextVisibleAlarm(c:android.content.Context):Long?=runCatching{
    val hidden=ir.clockapp.engine.alarm.AlarmEngine.profiles(c).filter{it.window.hideSecondary}.map{it.id}.toSet()
    ir.clockapp.engine.alarm.AlarmEngine.state(c).alarms.filter{!it.test&&it.timerDurationMs==0L&&(it.profileId !in hidden||it.offsetMinutes==0||it.checkIndex>0)}
        .flatMap{listOf(it.nextAt,it.snoozeAt)}.filter{it>System.currentTimeMillis()}.minOrNull()
}.getOrNull()

@Composable private fun FlipTile(value:String,o:ClockOptions,modifier:Modifier){
    var old by remember{mutableStateOf(value)}
    var shown by remember{mutableStateOf(value)}
    val p=remember{Animatable(1f)}
    LaunchedEffect(value){
        if(value!=shown){old=shown;shown=value;p.snapTo(0f);p.animateTo(1f,tween(440))}
    }
    val progress=p.value
    BoxWithConstraints(modifier.aspectRatio(1.02f).clip(RoundedCornerShape(12.dp)).background(Color(o.panel)).semantics{contentDescription=value},
        contentAlignment=Alignment.Center){
        val half=maxHeight/2
        Column(Modifier.fillMaxSize()){
            Half(shown,true,o,Modifier.fillMaxWidth().height(half))
            Half(if(progress<.5f)old else shown,false,o,Modifier.fillMaxWidth().height(half))
        }
        if(progress<.5f){
            Half(old,true,o,Modifier.align(Alignment.TopCenter).fillMaxWidth().height(half).graphicsLayer{
                rotationX=-progress*180f;transformOrigin=TransformOrigin(.5f,1f);cameraDistance=12*density;clip=true
            })
        }else if(progress<1f){
            Half(shown,false,o,Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(half).graphicsLayer{
                rotationX=(1f-progress)*180f;transformOrigin=TransformOrigin(.5f,0f);cameraDistance=12*density;clip=true
            })
        }
        Box(Modifier.fillMaxWidth().height(1.5.dp).background(Color(o.background)))
    }
}
@Composable private fun Half(value:String,upper:Boolean,o:ClockOptions,modifier:Modifier){
    Canvas(modifier){
        val nc=drawContext.canvas.nativeCanvas
        val paint=android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply{
            color=o.foreground;textAlign=android.graphics.Paint.Align.CENTER
            typeface=android.graphics.Typeface.create("sans-serif-condensed",android.graphics.Typeface.BOLD)
            textSize=size.height*1.52f
        }
        nc.save()
        nc.clipRect(0f,0f,size.width,size.height)
        nc.drawColor(o.panel)
        val middle=if(upper)size.height else 0f
        val baseline=middle-(paint.ascent()+paint.descent())/2
        nc.drawText(value,size.width/2,baseline,paint)
        nc.restore()
    }
}
@Composable fun ClockControls(fa:Boolean,o:ClockOptions,change:(ClockOptions)->Unit,widget:Boolean=false){
    Text(cl(fa,"Calendar","تقویم"),style=MaterialTheme.typography.titleMedium)
    ChoiceMenu(o.calendar,CalendarMode.entries,{when(it){CalendarMode.PERSIAN->cl(fa,"Solar Hijri","هجری شمسی");CalendarMode.GREGORIAN->cl(fa,"Gregorian","میلادی");CalendarMode.BOTH->cl(fa,"Both","هر دو")}}){change(o.copy(calendar=it))}
    ChoiceMenu(o.dateStyle,DateStyle.entries,{if(it==DateStyle.FULL)cl(fa,"Full date","تاریخ کامل")else cl(fa,"Short date","تاریخ کوتاه")}){change(o.copy(dateStyle=it))}
    ChoiceMenu(o.digits,ClockDigits.entries,{if(it==ClockDigits.LATIN)"123" else "۱۲۳"}){change(o.copy(digits=it))}
    if(widget)Text(cl(fa,"Widget time digits follow Android's locale; this choice controls the date.","اعداد ساعت ویجت تابع زبان سیستم اندروید است؛ این گزینه اعداد تاریخ را تنظیم می‌کند."),style=MaterialTheme.typography.bodySmall)
    ToggleClock(cl(fa,"Persian date language","زبان فارسی تاریخ"),o.fa){change(o.copy(fa=it))}
    ToggleClock(cl(fa,"12-hour format","قالب ۱۲ ساعته"),o.twelve){change(o.copy(twelve=it))}
    ToggleClock(cl(fa,"Show seconds","نمایش ثانیه"),o.seconds){change(o.copy(seconds=it))}
    ToggleClock(cl(fa,"Show date","نمایش تاریخ"),o.date){change(o.copy(date=it))}
    ToggleClock(cl(fa,"Show next alarm","نمایش زنگ بعدی"),o.nextAlarm){change(o.copy(nextAlarm=it))}
    Text(cl(fa,"Color presets","رنگ‌بندی"))
    val presets=listOf(Triple(0xFFFFFFFF,0xFF25252A,0xFF15151A),Triple(0xFF222222,0xFFF5F5EF,0xFFE0E0D9),
        Triple(0xFFE3F2FF,0xFF1C354E,0xFF10243A),Triple(0xFFD6F4DF,0xFF203D32,0xFF142B23),Triple(0xFFFFFFFF,0xFF101010,0xFF000000))
    Row(horizontalArrangement=Arrangement.spacedBy(4.dp)){
        presets.forEach{(fg,p,b)->FilterChip(o.panel==p.toInt(),{change(o.copy(foreground=fg.toInt(),panel=p.toInt(),background=b.toInt()))},
            label={Box(Modifier.size(18.dp).background(Color(p.toInt()),RoundedCornerShape(4.dp)))})}
    }
    var fg by remember(o.foreground){mutableStateOf(String.format(java.util.Locale.ROOT,"%06X",o.foreground and 0xffffff))}
    var panel by remember(o.panel){mutableStateOf(String.format(java.util.Locale.ROOT,"%06X",o.panel and 0xffffff))}
    var bg by remember(o.background){mutableStateOf(String.format(java.util.Locale.ROOT,"%06X",o.background and 0xffffff))}
    fun parse(s:String)=s.takeIf{it.length==6}?.toLongOrNull(16)?.let{(it or 0xff000000L).toInt()}
    OutlinedTextField(fg,{fg=it.take(6)},label={Text(cl(fa,"Digit color HEX","رنگ اعداد HEX"))},singleLine=true)
    OutlinedTextField(panel,{panel=it.take(6)},label={Text(cl(fa,"Panel color HEX","رنگ صفحه HEX"))},singleLine=true)
    OutlinedTextField(bg,{bg=it.take(6)},label={Text(cl(fa,"Background HEX","رنگ پس‌زمینه HEX"))},singleLine=true)
    TextButton(enabled=parse(fg)!=null&&parse(panel)!=null&&parse(bg)!=null,onClick={change(o.copy(foreground=parse(fg)!!,panel=parse(panel)!!,background=parse(bg)!!))}){Text(cl(fa,"Apply colors","اعمال رنگ‌ها"))}
    Text(cl(fa,"Background opacity: ","شفافیت پس‌زمینه: ")+o.opacity+"%")
    Slider(o.opacity.toFloat(),{change(o.copy(opacity=it.roundToInt()))},valueRange=0f..100f)
}
@Composable private fun ToggleClock(label:String,on:Boolean,change:(Boolean)->Unit){
    Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){Text(label,Modifier.weight(1f));Switch(on,change)}
}
@Composable fun ClockScreen(fa:Boolean){
    val c=LocalContext.current
    var o by remember{mutableStateOf(ClockOptionsStore.read(c))}
    var settings by remember{mutableStateOf(false)}
    var worlds by remember{mutableStateOf(false)}
    Text(cl(fa,"Flip clock","ساعت ورقه‌ای"),style=MaterialTheme.typography.headlineMedium)
    FlipFace(o)
    Row(horizontalArrangement=Arrangement.spacedBy(4.dp)){
        OutlinedButton(onClick={c.startActivity(Intent(c,DeskClockActivity::class.java))}){Text(cl(fa,"Desk clock","ساعت رومیزی"))}
        OutlinedButton(onClick={settings=!settings}){Text(cl(fa,"Customize","شخصی‌سازی"))}
    }
    if(settings)ClockControls(fa,o,{o=it;ClockOptionsStore.save(c,it)})
    HorizontalDivider()
    Text(cl(fa,"Home-screen widget","ویجت صفحه اصلی"),style=MaterialTheme.typography.titleLarge)
    Text(cl(fa,"Add a resizable flip-style widget. Tap its date/settings to edit independently. The launcher controls live time updates; animation is in the app.","ویجت ورقه‌ای قابل تغییر اندازه را اضافه کن. برای تنظیم مستقل روی بخش تاریخ/تنظیمات بزن. ساعت زنده توسط لانچر و انیمیشن داخل برنامه اجرا می‌شود."))
    val manager=AppWidgetManager.getInstance(c)
    if(manager.isRequestPinAppWidgetSupported)Button(onClick={
        manager.requestPinAppWidget(ComponentName(c,FlipWidgetProvider::class.java),null,null)
    }){Text(cl(fa,"Add widget","افزودن ویجت"))}
    else Text(cl(fa,"Long-press home screen → Widgets → Clock App.","صفحه اصلی را نگه دار ← ویجت‌ها ← Clock App"))
    HorizontalDivider()
    OutlinedButton(onClick={worlds=!worlds},modifier=Modifier.fillMaxWidth()){Text(cl(fa,"World clock","ساعت جهانی"))}
    if(worlds)WorldClock(fa,o)
}
@Composable private fun WorldClock(fa:Boolean,o:ClockOptions){
    val c=LocalContext.current
    val prefs=remember{c.getSharedPreferences("world_clock_v1",android.content.Context.MODE_PRIVATE)}
    var zones by remember{mutableStateOf(prefs.getString("zones","Asia/Tehran,Europe/Berlin,America/New_York,Asia/Tokyo")!!.split(',').filter{it in ZoneId.getAvailableZoneIds()})}
    var add by remember{mutableStateOf(false)}
    val now=clockNow(false)
    fun save(v:List<String>){zones=v;prefs.edit().putString("zones",v.joinToString(",")).apply()}
    zones.forEach{id->
        val z=Instant.ofEpochMilli(now).atZone(ZoneId.of(id))
        OutlinedCard(Modifier.fillMaxWidth()){Row(Modifier.padding(12.dp),verticalAlignment=Alignment.CenterVertically){
            Column(Modifier.weight(1f)){
                Text(id.replace('_',' '))
                Text(ClockFormat.date(z.toLocalDate(),o.calendar,DateStyle.SHORT,o.digits,o.fa)+" · UTC"+z.offset.id.removePrefix("Z").ifBlank{"+00:00"},style=MaterialTheme.typography.bodySmall)
            }
            Text(ClockFormat.two(ClockFormat.hour(z.hour,o.twelve),o.digits)+":"+ClockFormat.two(z.minute,o.digits)+(if(o.twelve)if(z.hour<12)" AM" else " PM" else ""),style=MaterialTheme.typography.titleLarge)
            TextButton(onClick={save(zones-id)}){Text("×")}
        }}
    }
    Button(onClick={add=true}){Text(cl(fa,"+ Add time zone","+ افزودن منطقه زمانی"))}
    if(add){
        var query by remember{mutableStateOf("")}
        val all=remember{ZoneId.getAvailableZoneIds().sorted()}
        AlertDialog(onDismissRequest={add=false},title={Text(cl(fa,"Time zone","منطقه زمانی"))},text={
            Column{
                OutlinedTextField(query,{query=it},label={Text(cl(fa,"Search city / zone","جست‌وجوی شهر / منطقه"))},singleLine=true)
                LazyColumn(Modifier.height(300.dp)){items(all.filter{it !in zones&&it.replace('_',' ').contains(query,true)}){id->
                    TextButton(onClick={save(zones+id);add=false}){Text(id.replace('_',' '))}
                }}
            }
        },confirmButton={TextButton(onClick={add=false}){Text(cl(fa,"Close","بستن"))}})
    }
}
