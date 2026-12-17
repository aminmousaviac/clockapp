package ir.clockapp.feature.clock

import androidx.lifecycle.repeatOnLifecycle

import ir.clockapp.feature.onboarding.spotlightAnchor
import ir.clockapp.core.navigation.SpotlightStep

import ir.clockapp.core.time.AppTime


import android.content.Intent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.List
import ir.clockapp.core.designsystem.DestinationCard
import ir.clockapp.core.designsystem.ActionPair
import ir.clockapp.core.designsystem.SettingsGroup
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.Saver
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.sp
import org.json.JSONObject
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.foundation.Image
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import kotlin.math.sin
import kotlin.math.cos
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import ir.clockapp.engine.calendar.*
import ir.clockapp.core.designsystem.PaletteCatalog
import ir.clockapp.core.designsystem.PaletteColors
import ir.clockapp.core.designsystem.SharedPaletteGrid
import ir.clockapp.core.designsystem.SharedPaletteLibrary
import ir.clockapp.core.designsystem.SharedColorField
import ir.clockapp.feature.music.ChoiceMenu
import kotlinx.coroutines.delay
import java.time.*
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

val ClockOptionsSaver=Saver<ClockOptions,String>(save={ClockOptionsStore.encode(it).toString()},restore={ClockOptionsStore.decode(JSONObject(it))})

internal fun cl(fa:Boolean,en:String,ps:String)=if(fa)ps else en

@Composable fun clockNow(seconds:Boolean):Long {
    var now by remember{mutableLongStateOf(System.currentTimeMillis())}
    val lifecycle=androidx.lifecycle.compose.LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(seconds,lifecycle){
        lifecycle.repeatOnLifecycle(androidx.lifecycle.Lifecycle.State.STARTED){
            val period=if(seconds)1000L else 60_000L
            while(true){
                now=System.currentTimeMillis()
                delay((period-Math.floorMod(now,period)).coerceAtLeast(50L))
            }
        }
    }
    return now
}
@Composable fun FlipFace(o:ClockOptions,modifier:Modifier=Modifier,showNext:Boolean=true,widgetPreview:Boolean=false){
    val c=LocalContext.current
    val now=clockNow(o.seconds)
    val z=Instant.ofEpochMilli(now).atZone(if(widgetPreview)WidgetZones.primary(o)else AppTime.localZone())
    val hour=ClockFormat.two(ClockFormat.hour(z.hour,o.twelve),o.digits)
    val minute=ClockFormat.two(z.minute,o.digits)
    val alpha=o.opacity/100f
    val ink=ClockColors.safe(o.foreground,o.background)
    Column(modifier.fillMaxWidth().clip(RoundedCornerShape((o.corner+4).dp)).background(Color(o.background).copy(alpha=alpha)).padding(o.margin.dp),
        horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(8.dp)){
        if(o.face==ClockFaceStyle.ANALOG&&(!widgetPreview||WidgetZones.analogAvailable(o,android.os.Build.VERSION.SDK_INT)))AnalogFace(o,z,Modifier.widthIn(max=360.dp).fillMaxWidth().aspectRatio(1f))
        else CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr){
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(o.gap.dp)){
                FlipTile(hour,o,Modifier.weight(1f))
                FlipTile(minute,o,Modifier.weight(1f))
                if(o.seconds)FlipTile(ClockFormat.two(z.second,o.digits),o,Modifier.weight(1f))
            }
        }
        if(o.twelve)Text(if(z.hour<12)cl(o.fa,"AM","قبل‌ازظهر")else cl(o.fa,"PM","بعدازظهر"),color=Color(ink))
        if(o.date)Text(if(widgetPreview)ClockFormat.widgetDate(z.toLocalDate(),o,if(o.calendar==CalendarMode.BOTH)2 else 1,o.dateStyle==DateStyle.SHORT)else ClockFormat.date(z.toLocalDate(),o.calendar,o.dateStyle,o.digits,o.fa),color=Color(ink),
            style=MaterialTheme.typography.titleMedium,textAlign=androidx.compose.ui.text.style.TextAlign.Center)
        if(widgetPreview&&o.primaryZone!=null)Text(WidgetZones.title(z.zone.id,o.fa),color=Color(ink))
        if(widgetPreview)WidgetZones.secondary(o)?.let{zone->
            val second=Instant.ofEpochMilli(now).atZone(zone)
            Text(WidgetZones.title(zone.id,o.fa)+" · "+ClockFormat.digits(second.format(DateTimeFormatter.ofPattern(if(o.twelve)"hh:mm a" else "HH:mm")),o.digits),color=Color(ink),style=MaterialTheme.typography.bodyMedium)
        }
        if(o.nextAlarm&&showNext){
            val rev by ir.clockapp.engine.alarm.AlarmEngine.revision.collectAsState()
            val next=remember(rev,now/60_000){nextVisibleAlarm(c)}
            if(next!=null)Text(cl(o.fa,"Next alarm: ","زنگ بعدی: ")+ClockFormat.digits(Instant.ofEpochMilli(next).atZone(AppTime.localZone())
                .let{z->ir.clockapp.engine.calendar.WeekdayOrder.full(z.dayOfWeek.value-1,o.fa)+" "+z.format(DateTimeFormatter.ofPattern(if(o.twelve)"hh:mm a"else "HH:mm"))},o.digits),color=Color(ink))
        }
    }
}
@Composable private fun AnalogFace(o:ClockOptions,z:ZonedDateTime,modifier:Modifier){
    val dial=remember(o){AnalogDial.bitmap(o).asImageBitmap()}
    val ink=Color(ClockColors.safe(o.foreground,o.panel))
    val accent=Color(AnalogDial.accent(o))
    Box(modifier.semantics{contentDescription=z.format(DateTimeFormatter.ofPattern("HH:mm"))},contentAlignment=Alignment.Center){
        Image(dial,contentDescription=null,modifier=Modifier.fillMaxSize())
        Canvas(Modifier.fillMaxSize()){
            val r=minOf(size.width,size.height)/2f
            val c=center
            fun hand(deg:Double,length:Float,width:Float,color:Color){
                val a=deg*Math.PI/180
                drawLine(color,c,Offset(c.x+(r*length*sin(a)).toFloat(),c.y-(r*length*cos(a)).toFloat()),r*width,cap=StrokeCap.Round)
            }
            hand((z.hour%12)*30.0+z.minute*.5,.53f,.065f,ink)
            hand(z.minute*6.0+z.second*.1,.74f,.042f,ink)
            if(o.seconds)hand(z.second*6.0,.84f,.018f,accent)
            drawCircle(accent,r*.055f,c)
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
    LaunchedEffect(value,o.animationMs,o.face){
        if(value!=shown){old=shown;shown=value;if(!android.animation.ValueAnimator.areAnimatorsEnabled()||o.animationMs==0||o.face==ClockFaceStyle.CLEAN)p.snapTo(1f)else{p.snapTo(0f);p.animateTo(1f,tween(o.animationMs))}}
    }
    val progress=p.value
    BoxWithConstraints(modifier.aspectRatio(1.15f).clip(RoundedCornerShape(o.corner.dp)).background(Color(o.panel)).semantics{contentDescription=value},
        contentAlignment=Alignment.Center){
        val half=maxHeight/2
        Column(Modifier.fillMaxSize()){
            Half(shown,true,o,Modifier.fillMaxWidth().height(half))
            Half(if(progress<.5f)old else shown,false,o,Modifier.fillMaxWidth().height(half))
        }
        if(o.face==ClockFaceStyle.FLIP&&progress<.5f){
            Half(old,true,o,Modifier.align(Alignment.TopCenter).fillMaxWidth().height(half).graphicsLayer{
                rotationX=-progress*180f;transformOrigin=TransformOrigin(.5f,1f);cameraDistance=12*density;clip=true
            })
        }else if(o.face==ClockFaceStyle.FLIP&&progress<1f){
            Half(shown,false,o,Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(half).graphicsLayer{
                rotationX=(1f-progress)*180f;transformOrigin=TransformOrigin(.5f,0f);cameraDistance=12*density;clip=true
            })
        }
        if(o.face==ClockFaceStyle.FLIP&&o.animationMs>0)Box(Modifier.fillMaxWidth().height(1.dp).background(Color(o.background)))
    }
}
@Composable private fun Half(value:String,upper:Boolean,o:ClockOptions,modifier:Modifier){
    Canvas(modifier){
        val nc=drawContext.canvas.nativeCanvas
        val paint=android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply{
            color=ClockColors.safe(o.foreground,o.panel);textAlign=android.graphics.Paint.Align.CENTER
            typeface=android.graphics.Typeface.create("sans-serif-condensed",android.graphics.Typeface.BOLD)
            textSize=size.height*1.62f
            val measured=measureText(value);if(measured>size.width*.90f)textSize*=size.width*.90f/measured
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
    ir.clockapp.core.designsystem.DetailPage(cl(fa,"Date & time","تاریخ و زمان"),(if(o.twelve)"12"else"24")+cl(fa,"-hour format"," ساعته")+(if(o.seconds)cl(fa," · seconds"," · ثانیه")else "")){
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
    }
    ir.clockapp.core.designsystem.DetailPage(cl(fa,"Clock face","نوع ساعت"),when(o.face){ClockFaceStyle.FLIP->cl(fa,"Split-flap","ورقه‌ای");ClockFaceStyle.CLEAN->cl(fa,"Digital","دیجیتال");ClockFaceStyle.ANALOG->cl(fa,"Analog","عقربه‌ای")}){
    val faces=if(widget)listOf(ClockFaceStyle.CLEAN,ClockFaceStyle.ANALOG)else ClockFaceStyle.entries
    val current=if(widget&&o.face==ClockFaceStyle.FLIP)ClockFaceStyle.CLEAN else o.face
    Text(cl(fa,"Clock type","نوع ساعت"),style=MaterialTheme.typography.titleMedium)
    ChoiceMenu(current,faces,{when(it){ClockFaceStyle.FLIP->cl(fa,"Split-flap","ورقه‌ای");ClockFaceStyle.CLEAN->cl(fa,"Digital","دیجیتال");ClockFaceStyle.ANALOG->cl(fa,"Analog","عقربه‌ای")}}){change(if(it==ClockFaceStyle.ANALOG&&o.face!=it)AnalogDial.preset(o.copy(face=it),o.analogStyle)else o.copy(face=it))}
    if(o.face==ClockFaceStyle.ANALOG){
        Text(cl(fa,"Analog dial style","سبک صفحه عقربه‌ای"),style=MaterialTheme.typography.titleMedium)
        ChoiceMenu(o.analogStyle,AnalogStyle.entries,{when(it){AnalogStyle.SEPIDEH->cl(fa,"Sepideh","سپیده");AnalogStyle.MINIMAL->cl(fa,"Minimal","مینیمال");AnalogStyle.CLASSIC->cl(fa,"Classic","کلاسیک");AnalogStyle.AMOLED->"AMOLED"}}){change(AnalogDial.preset(o,it))}
        if(widget&&android.os.Build.VERSION.SDK_INT<31)Text(cl(fa,"Older Android versions use the default analog dial without seconds.","در اندروید قدیمی، صفحه عقربه‌ای پیش‌فرض و بدون ثانیه‌شمار نمایش داده می‌شود."),style=MaterialTheme.typography.bodySmall)
    }
    }
    ir.clockapp.core.designsystem.DetailPage(cl(fa,"Colors","رنگ‌ها"),cl(fa,"Palettes and custom colors","پالت و رنگ دلخواه")){
    fun applyPalette(p:PaletteColors){change(o.copy(background=p.background.toInt(),panel=p.custom().blendedSurface.toInt(),foreground=p.text().toInt()))}
    SharedPaletteGrid(fa,PaletteCatalog.all,active={p->o.background==p.colors.background.toInt()&&o.panel==p.colors.surface.toInt()&&ClockColors.safe(o.foreground,o.panel)==ClockColors.safe(p.colors.text().toInt(),o.panel)}){applyPalette(it.colors)}
    SharedPaletteLibrary(fa,PaletteColors(PaletteCatalog.opaque(o.background),PaletteCatalog.opaque(o.panel),PaletteCatalog.opaque(o.foreground),PaletteCatalog.opaque(o.foreground)),::applyPalette)
    SharedColorField(fa,cl(fa,"Digit color","رنگ اعداد"),PaletteCatalog.opaque(o.foreground),PaletteCatalog.opaque(o.foreground),{it?.let{change(o.copy(foreground=it.toInt()))}})
    SharedColorField(fa,cl(fa,"Panel color","رنگ صفحه"),PaletteCatalog.opaque(o.panel),PaletteCatalog.opaque(o.panel),{it?.let{change(o.copy(panel=it.toInt()))}})
    SharedColorField(fa,cl(fa,"Background color","رنگ پس‌زمینه"),PaletteCatalog.opaque(o.background),PaletteCatalog.opaque(o.background),{it?.let{change(o.copy(background=it.toInt()))}})
    }
    ir.clockapp.core.designsystem.DetailPage(cl(fa,"Size & animation","اندازه و حرکت"),cl(fa,"Spacing, corners and transparency","فاصله، گوشه‌ها و شفافیت")){
    Text(cl(fa,"Background opacity: ","شفافیت پس‌زمینه: ")+o.opacity+"%")
    Slider(o.opacity.toFloat(),{change(o.copy(opacity=it.roundToInt()))},valueRange=0f..100f)
    Text(cl(fa,"Tile gap: ","فاصله پنل‌ها: ")+o.gap)
    Slider(o.gap.toFloat(),{change(o.copy(gap=it.roundToInt()))},valueRange=2f..12f)
    Text(cl(fa,"Corner radius: ","گردی گوشه‌ها: ")+o.corner)
    Slider(o.corner.toFloat(),{change(o.copy(corner=it.roundToInt()))},valueRange=0f..24f)
    Text(cl(fa,"Inner margin: ","حاشیه داخلی: ")+o.margin)
    Slider(o.margin.toFloat(),{change(o.copy(margin=it.roundToInt()))},valueRange=2f..12f)
    if(!widget&&o.face==ClockFaceStyle.FLIP)ChoiceMenu(o.animationMs,listOf(0,250,440,700),{when(it){0->cl(fa,"Animation off","بدون انیمیشن");250->cl(fa,"Fast flip","ورق سریع");440->cl(fa,"Normal flip","ورق معمولی");else->cl(fa,"Slow flip","ورق آهسته")}}){change(o.copy(animationMs=it))}
    Text(cl(fa,"Low contrast digit colors are adjusted automatically. Transparent backgrounds depend on the wallpaper.","رنگ کم‌کنتراست اعداد خودکار اصلاح می‌شود؛ خوانایی پس‌زمینه شفاف به تصویر زمینه گوشی بستگی دارد."),style=MaterialTheme.typography.bodySmall)
    }
}
@Composable private fun ToggleClock(label:String,on:Boolean,change:(Boolean)->Unit){
    Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){Text(label,Modifier.weight(1f));Switch(on,change,modifier=Modifier.semantics{contentDescription=label})}
}
@Composable fun ClockScreen(fa:Boolean,onTimeTools:()->Unit,openWorld:Boolean=false,onEntryConsumed:()->Unit={},onFocus:()->Unit={}){
    val c=LocalContext.current
    var o by rememberSaveable(stateSaver=ClockOptionsSaver){mutableStateOf(ClockOptionsStore.read(c))}
    var draft by rememberSaveable(stateSaver=ClockOptionsSaver){mutableStateOf(o)}
    var saveError by remember{mutableStateOf(false)}
    var settings by rememberSaveable{mutableStateOf(false)}
    var worlds by rememberSaveable{mutableStateOf(false)}
    LaunchedEffect(openWorld){if(openWorld){worlds=true;onEntryConsumed()}}
    FlipFace(o)
    ActionPair(cl(fa,"Desk clock","ساعت رومیزی"),{c.startActivity(Intent(c,DeskClockActivity::class.java))},
        cl(fa,"Customize","شخصی‌سازی"),{draft=o;saveError=false;settings=true})
    if(settings)ClockCustomization(fa,draft,{draft=it},onClose={settings=false},onSave={
        runCatching{ClockOptionsStore.save(c,draft)}.onSuccess{o=draft;settings=false;saveError=false}.onFailure{saveError=true}
    },error=saveError)
    HorizontalDivider()
    SettingsGroup(cl(fa,"Time tools","ابزارهای زمان")){
        DestinationCard(cl(fa,"Timer & stopwatch","تایمر و کرنومتر"),cl(fa,"Countdown and elapsed time","شمارش معکوس و اندازه‌گیری زمان"),Icons.Default.Notifications,onTimeTools)
        DestinationCard(cl(fa,"World clock","ساعت جهانی"),cl(fa,"Cities and time conversion","شهرها و تبدیل زمان"),Icons.Default.Place){worlds=true}
        DestinationCard(cl(fa,"Focus studio","مرکز تمرکز"),cl(fa,"Pomodoro, deep focus and history","پومودورو، تمرکز عمیق و تاریخچه"),Icons.Default.List,onFocus)
    }
    Box(Modifier.fillMaxWidth().spotlightAnchor(SpotlightStep.CLOCK_WIDGET)){
        SettingsGroup(cl(fa,"Home screen","صفحه اصلی گوشی")){
            DestinationCard(cl(fa,"My widgets","ویجت‌های من"),cl(fa,"Add or edit widgets","افزودن و ویرایش ویجت‌ها"),Icons.Default.List){ir.clockapp.feature.widget.openWidgetManager(c,fa)}
        }
    }
    if(worlds)ir.clockapp.feature.challenges.ChallengeFullPage(cl(fa,"World clock","ساعت جهانی"),fa,{worlds=false}){
        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(bottom=24.dp),verticalArrangement=Arrangement.spacedBy(10.dp)){WorldClock(fa,o)}
    }
}
@Composable private fun WorldClock(fa:Boolean,o:ClockOptions){
    val c=LocalContext.current
    val prefs=remember{c.getSharedPreferences("world_clock_v1",android.content.Context.MODE_PRIVATE)}
    var zones by remember{mutableStateOf(prefs.getString("zones","Asia/Tehran,Europe/Berlin,America/New_York,Asia/Tokyo")!!.split(',').filter{it in ZoneId.getAvailableZoneIds()})}
    var add by remember{mutableStateOf(false)}
    var converter by rememberSaveable{mutableStateOf(false)}
    var reorder by rememberSaveable{mutableStateOf(false)}
    val now=clockNow(o.seconds)
    val localTime=Instant.ofEpochMilli(now).atZone(AppTime.localZone())
    Text(cl(fa,"Local time","زمان محلی")+" · "+ClockFormat.digits(localTime.format(DateTimeFormatter.ofPattern("HH:mm")),o.digits),style=MaterialTheme.typography.titleLarge)
    fun save(v:List<String>){zones=v;prefs.edit().putString("zones",v.joinToString(",")).apply()}
    ActionPair(cl(fa,"Add city","افزودن شهر"),{add=true},cl(fa,"Convert time","تبدیل زمان"),{converter=true},zones.size<60)
    if(zones.isEmpty())Text(cl(fa,"Add a city to compare its time with your local time.","برای مقایسه زمان، یک شهر اضافه کن."))
    if(converter)WorldTimeConverter(fa,o,zones){converter=false}
    TextButton(onClick={reorder=!reorder}){Text(if(reorder)cl(fa,"Done","پایان ویرایش")else cl(fa,"Manage cities","مدیریت شهرها"))}
    zones.forEachIndexed{index,id->
        val z=Instant.ofEpochMilli(now).atZone(AppTime.namedZone(ZoneId.of(id),Instant.ofEpochMilli(now)))
        Row(Modifier.fillMaxWidth().padding(vertical=8.dp),verticalAlignment=Alignment.CenterVertically){
            Column(Modifier.weight(1f)){
                Text(zoneTitle(id,fa),style=MaterialTheme.typography.titleMedium)
                Text(ClockFormat.date(z.toLocalDate(),o.calendar,DateStyle.SHORT,o.digits,o.fa)+" · UTC"+z.offset.id.removePrefix("Z").ifBlank{"+00:00"},style=MaterialTheme.typography.bodySmall)
                val dayDiff=z.toLocalDate().toEpochDay()-localTime.toLocalDate().toEpochDay()
                val offsetDiff=(z.offset.totalSeconds-localTime.offset.totalSeconds)/60
                Text(cl(fa,"Relative to local: ","اختلاف با محلی: ")+(if(offsetDiff<0)"−"else "+")+kotlin.math.abs(offsetDiff)/60+":"+String.format(java.util.Locale.ROOT,"%02d",kotlin.math.abs(offsetDiff)%60)+(when{dayDiff<0->cl(fa," · Yesterday"," · دیروز");dayDiff>0->cl(fa," · Tomorrow"," · فردا");else->""}),style=MaterialTheme.typography.bodySmall)
            }
            Text(ClockFormat.two(ClockFormat.hour(z.hour,o.twelve),o.digits)+":"+ClockFormat.two(z.minute,o.digits)+(if(o.seconds)":"+ClockFormat.two(z.second,o.digits)else "")+(if(o.twelve)if(z.hour<12)cl(fa," AM"," قبل‌ازظهر") else cl(fa," PM"," بعدازظهر") else ""),style=MaterialTheme.typography.titleLarge)
            Column{
                if(reorder){
                    TextButton(enabled=index>0,onClick={save(zones.toMutableList().apply{java.util.Collections.swap(this,index,index-1)})},modifier=Modifier.semantics{contentDescription=cl(fa,"Move city up","انتقال شهر به بالا")}){Text("↑")}
                    TextButton(enabled=index<zones.lastIndex,onClick={save(zones.toMutableList().apply{java.util.Collections.swap(this,index,index+1)})},modifier=Modifier.semantics{contentDescription=cl(fa,"Move city down","انتقال شهر به پایین")}){Text("↓")}
                    TextButton(onClick={save(zones-id)}){Text(cl(fa,"Remove","حذف"))}
                }
            }
        }
        HorizontalDivider()
    }
    if(add){
        var query by remember{mutableStateOf("")}
        val all=remember{ZoneId.getAvailableZoneIds().sorted()}
        AlertDialog(onDismissRequest={add=false},title={Text(cl(fa,"Time zone","منطقه زمانی"))},text={
            Column{
                OutlinedTextField(query,{query=it},label={Text(cl(fa,"Search city / zone","جست‌وجوی شهر / منطقه"))},singleLine=true)
                LazyColumn(Modifier.height(300.dp)){items(all.filter{it !in zones&&(it.replace('_',' ').contains(query,true)||zoneTitle(it,fa).contains(query,true))}){id->
                    TextButton(onClick={save(zones+id);add=false}){Text(zoneTitle(id,fa))}
                }}
            }
        },confirmButton={TextButton(onClick={add=false}){Text(cl(fa,"Close","بستن"))}})
    }
}

private fun zoneTitle(id:String,fa:Boolean):String=if(!fa)id.replace('_',' ')else when(id){
    "Asia/Tehran"->"تهران";"Europe/Berlin"->"برلین";"America/New_York"->"نیویورک";"Asia/Tokyo"->"توکیو";
    "Europe/London"->"لندن";"Europe/Paris"->"پاریس";"Asia/Dubai"->"دبی";"Asia/Istanbul"->"استانبول";"Asia/Kabul"->"کابل";"Asia/Kolkata"->"کلکته";"Asia/Shanghai"->"شانگهای";"America/Los_Angeles"->"لس‌آنجلس";else->id.replace('_',' ')
}
