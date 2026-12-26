package ir.clockapp.feature.ring

import ir.clockapp.core.time.AppTime

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.blur
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import ir.clockapp.core.designsystem.sepidehSafeContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.clockapp.engine.ring.*
import ir.clockapp.core.designsystem.ClockTheme
import ir.clockapp.core.designsystem.local
import ir.clockapp.core.designsystem.Neo
import ir.clockapp.core.designsystem.neoShadow
import androidx.compose.foundation.BorderStroke
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.*
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable fun RingTheme(o:RingAppearance,content:@Composable ()->Unit){
    ClockTheme(o.theme){
        val bg=Color(o.bg);val panel=Color(o.palette.surface)
        val accent=Color(o.accent)
        val base=MaterialTheme.colorScheme
        val scheme=base.copy(primary=accent,onPrimary=Color(o.inkOn(o.accent,0xFF102030)),
            background=bg,onBackground=Color(o.inkOn(o.bg)),surface=panel,onSurface=Color(o.inkOn(o.palette.surface)),
            surfaceVariant=panel,onSurfaceVariant=Color(o.inkOn(o.palette.surface)),secondaryContainer=panel,
            onSecondaryContainer=Color(o.inkOn(o.palette.surface)),outline=Color(o.inkOn(o.bg)),
            primaryContainer=panel,onPrimaryContainer=Color(o.inkOn(o.palette.surface)))
        MaterialTheme(colorScheme=scheme,typography=MaterialTheme.typography,shapes=MaterialTheme.shapes,content=content)
    }
}
@Composable fun RingBackdrop(o:RingAppearance,modifier:Modifier=Modifier,content:@Composable BoxScope.()->Unit){
    val c=LocalContext.current
    val imageKey=o.image
    // Reset immediately when the image changes; cancel the prior load on key change.
    var photo by remember(c,imageKey){mutableStateOf<Bitmap?>(null)}
    LaunchedEffect(c,imageKey){
        if(imageKey!=null){
            val loaded=withContext(Dispatchers.IO){RingAppearanceStore.load(c,imageKey)}
            photo=loaded
        }
    }
    BoxWithConstraints(modifier.fillMaxWidth().clip(androidx.compose.ui.graphics.RectangleShape).background(Color(o.bg))){
        val img=photo
        if(img!=null){
            val zoom=o.zoom/100f
            val density=LocalDensity.current
            val dx=with(density){maxWidth.toPx()}*(zoom-1)/2*(o.panX/100f)
            val dy=with(density){maxHeight.toPx()}*(zoom-1)/2*(o.panY/100f)
            Image(img.asImageBitmap(),contentDescription=null,modifier=Modifier.matchParentSize().graphicsLayer{
                scaleX=zoom;scaleY=zoom;translationX=dx;translationY=dy
            }.then(if(android.os.Build.VERSION.SDK_INT>=31&&o.blur>0)Modifier.blur(o.blur.dp)else Modifier),contentScale=ContentScale.Crop)
            Box(Modifier.matchParentSize().background(Color.Black.copy(alpha=o.dim/100f)))
        }
        content()
    }
}
@Composable fun RingClock(o:RingAppearance,time:String,date:String?,title:String,subtitle:String?=null,modifier:Modifier=Modifier,message:String?=null){
    val color=Color(o.inkOn(o.bg))
    val font=when(o.font){RingClockFont.APP->MaterialTheme.typography.displayLarge.fontFamily;RingClockFont.SYSTEM->FontFamily.SansSerif;RingClockFont.MONO->FontFamily.Monospace}
    val clockStyle=MaterialTheme.typography.displayLarge.copy(fontFamily=font,fontSize=o.size.sp,
        fontWeight=if(o.style==RingClockStyle.MINIMAL)FontWeight.Normal else FontWeight.Bold,fontFeatureSettings="tnum")
    // Solid backing on photo keeps arbitrary gallery colors from reducing readability.
    Column(modifier.fillMaxWidth().background(Color(o.bg).copy(alpha=if(o.image==null)0f else 1f),MaterialTheme.shapes.large).padding(10.dp),
        horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(4.dp)){
        if(o.date&&date!=null)Text(date,color=color,style=MaterialTheme.typography.bodyMedium,textAlign=TextAlign.Center)
        if(o.titleVisible&&title.isNotBlank())Text(title,color=color,style=MaterialTheme.typography.titleMedium.copy(fontSize=o.titleSize.sp),textAlign=TextAlign.Center)
        if(o.titleVisible&&!message.isNullOrBlank())Text(message,color=color,style=MaterialTheme.typography.bodyMedium,textAlign=TextAlign.Center)
        if(o.style==RingClockStyle.FLIP){
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr){
            Row(horizontalArrangement=Arrangement.spacedBy(6.dp),verticalAlignment=Alignment.CenterVertically){
                time.split(':').forEach{part->
                    Box(Modifier.weight(1f).background(Color(o.palette.surface),MaterialTheme.shapes.medium).padding(vertical=5.dp),contentAlignment=Alignment.Center){
                        Text(part,color=Color(o.inkOn(o.palette.surface)),style=clockStyle.copy(fontSize=minOf(o.size*.72f, (o.size*.72f)/LocalDensity.current.fontScale.coerceAtLeast(1f)).sp),maxLines=1)
                        HorizontalDivider(Modifier.fillMaxWidth().align(Alignment.Center),color=Color(o.bg))
                    }
                }
            }
            }
        }else BoxWithConstraints(Modifier.fillMaxWidth(),contentAlignment=Alignment.Center){
            val density=LocalDensity.current
            val available=maxWidth.value/(density.fontScale.coerceAtLeast(1f)*3.25f)
            Text(time,color=color,style=clockStyle.copy(fontSize=minOf(o.size.toFloat(),available.coerceAtLeast(26f)).sp),textAlign=TextAlign.Center,maxLines=1,softWrap=false)
        }
        subtitle?.takeIf{it.isNotBlank()}?.let{Text(it,color=color,style=MaterialTheme.typography.bodyMedium,textAlign=TextAlign.Center)}
    }
}
@Composable fun RingPrimary(o:RingAppearance,label:String,action:()->Unit,enabled:Boolean=true){
    val line=Color(o.inkOn(o.bg))
    Button(onClick=action,enabled=enabled,modifier=Modifier.fillMaxWidth().neoShadow(line,radius=ringRadius(o)).heightIn(min=o.buttonSize.dp),
        border=BorderStroke(Neo.border,line),
        shape=ringButtonShape(o),
        colors=ButtonDefaults.buttonColors(containerColor=Color(o.accent),contentColor=Color(o.inkOn(o.accent,0xFF102030)))){
        Text(label,style=MaterialTheme.typography.titleMedium.copy(fontSize=o.buttonTextSize.sp),textAlign=TextAlign.Center)
    }
}
private fun ringRadius(o:RingAppearance)=if(o.rounded)28.dp else 8.dp
fun ringButtonShape(o:RingAppearance)=RoundedCornerShape(ringRadius(o))
@Composable fun RingSecondary(o:RingAppearance,label:String,action:()->Unit,modifier:Modifier=Modifier){
    val line=Color(o.inkOn(o.bg))
    OutlinedButton(onClick=action,modifier=modifier.neoShadow(line,radius=ringRadius(o)).heightIn(min=maxOf(52,o.buttonSize-8).dp),shape=ringButtonShape(o),
        border=BorderStroke(Neo.border,line),
        colors=ButtonDefaults.outlinedButtonColors(containerColor=Color(o.palette.surface),contentColor=Color(o.inkOn(o.palette.surface)))){Text(label,textAlign=TextAlign.Center,fontSize=o.buttonTextSize.sp)}
}
/** Shared real/preview layout; actions are supplied only by the caller. */
@Composable fun RingScreenLayout(o:RingAppearance,time:String,date:String?,title:String,subtitle:String?,challenge:Boolean,modifier:Modifier=Modifier,dialog:Boolean=false,message:String?=null,content:@Composable ColumnScope.()->Unit){
    BoxWithConstraints(modifier.fillMaxSize().sepidehSafeContent(dialog=dialog)){
        val focused=challenge&&o.challengeLayout==RingChallengeLayout.FOCUSED
        val headerHeight=if(challenge)(maxHeight*.10f).coerceIn(48.dp,88.dp)else(maxHeight*.25f).coerceIn(72.dp,220.dp)
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(start=16.dp,end=16.dp,top=12.dp,bottom=28.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
            if(!focused)Box(Modifier.fillMaxWidth().heightIn(min=headerHeight),contentAlignment=when(o.position){
                RingClockPosition.TOP->Alignment.TopCenter;RingClockPosition.CENTER->Alignment.Center;RingClockPosition.BOTTOM->Alignment.BottomCenter
            }){RingClock(o,time,date,title,subtitle,message=message)}
            Surface(color=Color(o.bg),shape=MaterialTheme.shapes.large){
                Column(Modifier.fillMaxWidth().padding(16.dp),verticalArrangement=Arrangement.spacedBy(10.dp),horizontalAlignment=Alignment.CenterHorizontally,content=content)
            }
        }
    }
}
@Composable fun RingSkipActions(o:RingAppearance,snooze:String?,skip:String?,onSnooze:()->Unit,onSkip:()->Unit){
    if(o.buttonLayout==RingButtonLayout.COMPACT&&snooze!=null&&skip!=null){
        BoxWithConstraints(Modifier.fillMaxWidth()){
            if(!ir.clockapp.core.designsystem.SepidehLayoutPolicy.stackActions(maxWidth.value,LocalDensity.current.fontScale))Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
                RingSecondary(o,snooze,onSnooze,Modifier.weight(1f));RingSecondary(o,skip,onSkip,Modifier.weight(1f))
            }else Column{RingSecondary(o,snooze,onSnooze,Modifier.fillMaxWidth());RingSecondary(o,skip,onSkip,Modifier.fillMaxWidth())}
        }
    }else{
        if(snooze!=null)RingSecondary(o,snooze,onSnooze,Modifier.fillMaxWidth())
        if(skip!=null)TextButton(onClick=onSkip,modifier=Modifier.fillMaxWidth().heightIn(min=48.dp)){Text(skip,color=Color(o.inkOn(o.bg,o.accent)))}
    }
}
@Composable fun RingSample(fa:Boolean,o:RingAppearance){
    RingTheme(o){
        RingBackdrop(o,Modifier.height(390.dp)){
            Column(Modifier.fillMaxSize().padding(12.dp)){
                Box(Modifier.weight(1f).fillMaxWidth(),contentAlignment=when(o.position){
                    RingClockPosition.TOP->Alignment.TopCenter;RingClockPosition.CENTER->Alignment.Center;RingClockPosition.BOTTOM->Alignment.BottomCenter
                }){
                    val greeting=o.greeting.resolve(local(fa,"Good morning","صبح بخیر"))
                    RingClock(o,"07:10",local(fa,"Friday, 4 December","جمعه، ۱۳ آذر"),greeting.first,if(o.remaining)local(fa,"Alarm 4 of 7","زنگ ۴ از ۷")else null,message=greeting.second)
                }
                Surface(shape=MaterialTheme.shapes.large,color=Color(o.bg)){
                    Column(Modifier.padding(10.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){
                        if(o.track)Text(local(fa,"Morning music","موسیقی صبحگاهی"),color=Color(o.inkOn(o.bg)),style=MaterialTheme.typography.bodySmall)
                        RingPrimary(o,local(fa,"I am awake","بیدار شدم"),{})
                        Text(local(fa,"Snooze · 5 min","تعویق · ۵ دقیقه"),modifier=Modifier.fillMaxWidth(),color=Color(o.inkOn(o.bg)),textAlign=TextAlign.Center)
                    }
                }
            }
        }
    }
}
fun ringDate(fa:Boolean,now:Long):String {
    val date=Instant.ofEpochMilli(now).atZone(AppTime.localZone()).toLocalDate()
    return if(fa)runCatching{ir.clockapp.engine.calendar.ClockFormat.date(date,ir.clockapp.engine.calendar.CalendarMode.PERSIAN,
        ir.clockapp.engine.calendar.DateStyle.FULL,ir.clockapp.engine.calendar.ClockDigits.PERSIAN,true)}.getOrElse{date.toString()}
    else date.format(DateTimeFormatter.ofPattern("EEEE, d MMMM",Locale.ENGLISH))
}
fun ringTime(at:Long):String=Instant.ofEpochMilli(at).atZone(AppTime.localZone(Instant.ofEpochMilli(at))).format(DateTimeFormatter.ofPattern("HH:mm",Locale.ROOT))

@Composable fun RingPrompt(fa:Boolean,ms:Long,totalSeconds:Int){
    val seconds=(ms+999)/1000
    Text(local(fa,"Confirm before the countdown ends.","پیش از پایان مهلت، بیداری را تأیید کن."),textAlign=TextAlign.Center)
    Text(ir.clockapp.engine.calendar.ClockFormat.digits(String.format(Locale.ROOT,"%02d:%02d",seconds/60,seconds%60),if(fa)ir.clockapp.engine.calendar.ClockDigits.PERSIAN else ir.clockapp.engine.calendar.ClockDigits.LATIN),style=MaterialTheme.typography.displaySmall)
    LinearProgressIndicator(progress={(ms/(totalSeconds*1000f).coerceAtLeast(1f)).coerceIn(0f,1f)},modifier=Modifier.fillMaxWidth())
    Text(local(fa,"No response → alarm sounds again","بدون پاسخ ← زنگ دوباره به صدا درمی‌آید"),style=MaterialTheme.typography.bodySmall)
}
@Composable fun RingConfirmAction(fa:Boolean,o:RingAppearance,prompting:Boolean,challenge:Boolean,action:()->Unit){
    val label=when{
        prompting->local(fa,"Yes, I am awake","بله، بیدارم")
        challenge->local(fa,"Complete challenge","انجام چالش بیدارباش")
        else->local(fa,"I am awake","بیدار شدم")
    }
    RingPrimary(o,label,action)
    if(!prompting&&challenge)Text(local(fa,"Confirm wakefulness by completing the challenge.","با انجام چالش، بیداری را تأیید کن."),style=MaterialTheme.typography.bodySmall,textAlign=TextAlign.Center)
    else if(prompting)Text(local(fa,"Confirm that you are still awake.","تأیید کن که هنوز بیداری."),style=MaterialTheme.typography.bodySmall,textAlign=TextAlign.Center)
}
