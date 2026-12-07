package ir.clockapp.feature.widget

import android.widget.FrameLayout
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import ir.clockapp.engine.calendar.*
import ir.clockapp.feature.clock.*
import ir.clockapp.feature.music.ChoiceMenu
import kotlin.math.roundToInt

/** Use the very same RemoteViews renderer as the launcher. No preview PendingIntents. */
@Composable internal fun WidgetLivePreview(o:ClockOptions,width:Float,height:Float,modifier:Modifier=Modifier){
    val c=LocalContext.current
    val now=clockNow(false)
    val revision by ir.clockapp.engine.alarm.AlarmEngine.revision.collectAsState()
    val next=remember(revision,now/60_000,o.nextAlarm){if(o.nextAlarm)nextVisibleAlarm(c)else null}
    val date=WidgetZones.date(now,WidgetZones.primary(o))
    val views=remember(o,width,height,next,date){runCatching{FlipWidgetProvider.render(c,-1,o,width,height,next,preview=true)}.getOrNull()}
    var failed by remember(views){mutableStateOf(views==null)}
    if(failed){
        Text(cl(o.fa,"Native preview unavailable on this device. Save and check the home-screen widget.","پیش‌نمایش بومی در این دستگاه در دسترس نیست؛ ویجت را ذخیره و در صفحه اصلی بررسی کن."),style=MaterialTheme.typography.bodySmall)
        FlipFace(o,modifier=modifier,widgetPreview=true)
    }else AndroidView(
        modifier=modifier,
        factory={FrameLayout(it)},
        update={frame->
            if(frame.tag!==views){
                runCatching{
                    val child=requireNotNull(views).apply(frame.context,frame)
                    frame.removeAllViews()
                    frame.addView(child,FrameLayout.LayoutParams(-1,-1))
                    frame.tag=views
                }.onFailure{failed=true}
            }
        }
    )
}

@Composable internal fun WidgetAppearanceControls(o:ClockOptions,change:(ClockOptions)->Unit){
    val fa=o.fa
    Text(cl(fa,"Widget layouts","چیدمان ویجت"),style=MaterialTheme.typography.titleLarge)
    if(o.face!=ClockFaceStyle.ANALOG||!WidgetZones.analogAvailable(o,android.os.Build.VERSION.SDK_INT)){
        WidgetDigitalStyle.entries.forEach{style->
            val name=when(style){
                WidgetDigitalStyle.TILES->cl(fa,"Classic tiles","پنلی کلاسیک")
                WidgetDigitalStyle.UNIFIED->cl(fa,"Unified panel","یکپارچه")
                WidgetDigitalStyle.MINIMAL->cl(fa,"Minimal","مینیمال")
            }
            FilterChip(selected=o.widgetDigitalStyle==style,onClick={change(o.copy(widgetDigitalStyle=style))},label={Text(name)},modifier=Modifier.fillMaxWidth())
        }
        if(o.widgetDigitalStyle!=WidgetDigitalStyle.TILES){
            Text(cl(fa,"Clock alignment","موقعیت ساعت"),style=MaterialTheme.typography.titleMedium)
            ChoiceMenu(o.widgetAlignment,WidgetTextAlignment.entries,{when(it){
                WidgetTextAlignment.CENTER->cl(fa,"Center","وسط")
                WidgetTextAlignment.START->cl(fa,"Start","ابتدای خط")
                WidgetTextAlignment.END->cl(fa,"End","انتهای خط")
            }}){change(o.copy(widgetAlignment=it))}
        }
        Text(cl(fa,"Digit size: ","اندازه اعداد: ")+o.widgetDigitScale+"%")
        Slider(o.widgetDigitScale.toFloat(),{change(o.copy(widgetDigitScale=it.roundToInt()))},valueRange=70f..100f)
        Text(cl(fa,"100% is the largest adaptive size that fits the widget.","۱۰۰٪ بزرگ‌ترین اندازه تطبیقی است؛ با تغییر ابعاد ویجت تنظیم می‌شود."),style=MaterialTheme.typography.bodySmall)
    }
    HorizontalDivider()
    Text(cl(fa,"12 new widget palettes","۱۲ پالت جدید ویجت"),style=MaterialTheme.typography.titleLarge)
    WidgetPalettes.choices.chunked(2).forEach{group->
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)){
            group.forEach{palette->
                val active=o.background==palette.background&&o.panel==palette.panel&&o.foreground==ClockColors.safe(palette.ink,palette.panel)
                OutlinedCard(onClick={change(palette.apply(o))},modifier=Modifier.weight(1f)){
                    Column(Modifier.padding(8.dp),verticalArrangement=Arrangement.spacedBy(6.dp)){
                        Box(Modifier.fillMaxWidth().height(64.dp).background(Color(palette.background),RoundedCornerShape(8.dp)),contentAlignment=Alignment.Center){
                            Text("06:30",color=Color(ClockColors.safe(palette.ink,palette.panel)),style=MaterialTheme.typography.titleLarge,modifier=Modifier.background(Color(palette.panel),RoundedCornerShape(6.dp)).padding(horizontal=8.dp,vertical=5.dp))
                        }
                        Row(verticalAlignment=Alignment.CenterVertically){
                            Text(if(fa)palette.fa else palette.en,Modifier.weight(1f),style=MaterialTheme.typography.labelLarge)
                            if(active)Text("✓",color=MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
        }
    }
}
