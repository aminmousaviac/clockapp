package ir.clockapp.feature.onboarding

import android.graphics.drawable.ColorDrawable
import android.view.WindowManager
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import kotlinx.coroutines.launch
import ir.clockapp.core.designsystem.*
import ir.clockapp.core.navigation.*

/** Coordinates in physical screen pixels; the actual Compose control registers its clipped bounds. */
internal class SpotlightAnchors(val step:SpotlightStep){
    var target by mutableStateOf<Rect?>(null)
    var page by mutableStateOf<Rect?>(null)
}
internal val LocalSpotlight=compositionLocalOf<SpotlightAnchors?>{null}

@OptIn(ExperimentalFoundationApi::class)
@Composable internal fun Modifier.spotlightAnchor(step:SpotlightStep?=null):Modifier{
    val anchors=LocalSpotlight.current?:return this
    if(step!=null&&step!=anchors.step)return this
    val view=LocalView.current
    val requester=remember(anchors,step){BringIntoViewRequester()}
    DisposableEffect(anchors,step){
        onDispose{if(step==null)anchors.page=null else anchors.target=null}
    }
    if(step!=null)LaunchedEffect(anchors,step){
        withFrameNanos{}
        requester.bringIntoView()
    }
    val observed=onGloballyPositioned{coordinates->
        val r=coordinates.boundsInRoot()
        val loc=IntArray(2);view.getLocationOnScreen(loc)
        val rect=if(r.width>1f&&r.height>1f)r.translate(Offset(loc[0].toFloat(),loc[1].toFloat()))else null
        if(step==null)anchors.page=rect else anchors.target=rect
    }
    return if(step==null)observed else observed.bringIntoViewRequester(requester)
}

private data class SpotlightCopy(val title:String,val message:String)
private fun copy(step:SpotlightStep,fa:Boolean):SpotlightCopy{
    fun t(en:String,ps:String)=local(fa,en,ps)
    return when(step){
        SpotlightStep.SMART->SpotlightCopy(t("Choose how to wake up","چطور بیدار شوی؟"),t("From Add alarm, choose one ring, several chances ending at your target, or a window around it. Review the times before saving.","از افزودن زنگ، یک زنگ معمولی، چند فرصت تا ساعت هدف یا اطراف آن را انتخاب کن. قبل از ذخیره زمان‌ها را ببین."))
        SpotlightStep.CHALLENGES->SpotlightCopy(t("Wake-up challenges","چالش‌های بیدارباش"),t("Practice math, memory, puzzles, steps, typing or QR without changing an alarm. Choose a challenge when editing an alarm.","ریاضی، حافظه، پازل، قدم، تایپ یا QR را بدون تغییر زنگ تمرین کن. چالش را هنگام ویرایش زنگ انتخاب کن."))
        SpotlightStep.CLOCK_WIDGET->SpotlightCopy(t("Your clock and widgets","ساعت و ویجت‌های تو"),t("Customize the clock or open My widgets to manage clock, calendar and prayer widgets. Your launcher controls installation.","ساعت را شخصی‌سازی کن یا از ویجت‌های من، ویجت ساعت، تقویم و شرعی را مدیریت کن. نصب به لانچر گوشی بستگی دارد."))
        SpotlightStep.CALENDAR->SpotlightCopy(t("Plan your days","برنامه روزها"),t("Create a task with just a title, then add a date, list, checklist or reminder if needed. The Calendar tab shows dates, events and planned alarms. Open Focus studio from Today or Clock to run a session. Habits tracks your chosen count or time goals.","با یک عنوان کار بساز و در صورت نیاز تاریخ، فهرست، چک‌لیست یا یادآوری اضافه کن. زبانه تقویم تاریخ‌ها، رویدادها و زنگ‌ها را نشان می‌دهد؛ مرکز تمرکز از امروز یا ساعت در دسترس است؛ عادت‌ها پیشرفت اهداف تعدادی یا زمانی را ثبت می‌کند."))
        SpotlightStep.MUSIC->SpotlightCopy(t("Wake to your music","با موسیقی بیدار شو"),t("Create a playlist from songs on your phone. You can choose a playback section and use the playlist in an alarm.","از آهنگ‌های گوشی پلی‌لیست بساز، بخش پخش را انتخاب کن و آن را به زنگ اختصاص بده."))
        SpotlightStep.HISTORY->SpotlightCopy(t("Understand your wake-ups","وضعیت بیدارباش خودت را ببین"),t("Review recorded confirmations and timing. This is not a measurement of sleep.","تأییدهای ثبت‌شده و زمان بیدارباش را بررسی کن؛ این آمار اندازه‌گیری خواب نیست."))
        SpotlightStep.PERSONALIZE->SpotlightCopy(t("Make Sepideh yours","سپیده را مطابق سلیقه‌ات کن"),t("Change appearance, language and alarm behavior here. Alarm health, backup and the guide are also in Settings.","ظاهر، زبان و رفتار زنگ را اینجا تغییر بده. سلامت زنگ، پشتیبان‌گیری و راهنما نیز در تنظیمات هستند."))
    }
}

/** Modal window blocks all underlying taps, keyboard focus and accessibility actions.
 * The transparent cutout is a view of the real screen, not an interactive target. */
@Composable internal fun SpotlightTour(fa:Boolean,anchors:SpotlightAnchors,onPrevious:()->Unit,onNext:()->Unit,onExit:()->Unit){
    val step=anchors.step
    val info=copy(step,fa)
    Dialog(onDismissRequest=onExit,properties=DialogProperties(usePlatformDefaultWidth=false,dismissOnClickOutside=false,decorFitsSystemWindows=false)){
        val view=LocalView.current
        val window=(view.parent as? DialogWindowProvider)?.window
        SideEffect{window?.let{w->
            WindowCompat.setDecorFitsSystemWindows(w,false)
            w.setBackgroundDrawable(ColorDrawable(android.graphics.Color.TRANSPARENT))
            w.clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
            w.setDimAmount(0f)
        }}
        var origin by remember{mutableStateOf(Offset.Zero)}
        val actual=anchors.target?:anchors.page
        val localRect=actual?.translate(Offset(-origin.x,-origin.y))
        Box(Modifier.fillMaxSize().onGloballyPositioned{coordinates->
            val loc=IntArray(2);view.getLocationOnScreen(loc)
            val bounds=coordinates.boundsInRoot()
            origin=Offset(loc[0]+bounds.left,loc[1]+bounds.top)
        }){
            Canvas(Modifier.fillMaxSize()){
                val raw=localRect
                val hole=raw?.let{Rect((it.left-4.dp.toPx()).coerceIn(0f,size.width),(it.top-4.dp.toPx()).coerceIn(0f,size.height),
                    (it.right+4.dp.toPx()).coerceIn(0f,size.width),(it.bottom+4.dp.toPx()).coerceIn(0f,size.height))}
                    ?.takeIf{it.width>1f&&it.height>1f}
                val path=Path().apply{
                    fillType=PathFillType.EvenOdd
                    addRect(Rect(0f,0f,size.width,size.height))
                    if(hole!=null)addRoundRect(RoundRect(hole,CornerRadius(12.dp.toPx())))
                }
                drawPath(path,Color.Black.copy(alpha=.72f))
                if(hole!=null)drawRoundRect(Color.White,topLeft=hole.topLeft,size=hole.size,cornerRadius=CornerRadius(12.dp.toPx()),style=Stroke(3.dp.toPx()))
            }
            BoxWithConstraints(Modifier.fillMaxSize().sepidehSafeContent(dialog=true).padding(12.dp)){
                val cardMaxHeight=maxHeight*0.68f
                var safeBounds by remember{mutableStateOf<Rect?>(null)}
                // Prefer the side with more room; short/landscape windows keep every action scrollable.
                val top=localRect?.let{r->safeBounds?.let{b->SpotlightPlacement.cardAtTop(r.top,r.bottom,b.top,b.bottom)}}?:false
                Box(Modifier.fillMaxSize().onGloballyPositioned{safeBounds=it.boundsInRoot()},
                    contentAlignment=if(top)Alignment.TopCenter else Alignment.BottomCenter){
                    Surface(Modifier.widthIn(max=480.dp).fillMaxWidth().heightIn(max=cardMaxHeight),
                        shape=MaterialTheme.shapes.extraLarge,color=MaterialTheme.colorScheme.surface,tonalElevation=8.dp){
                        Column(Modifier.verticalScroll(rememberScrollState()).padding(16.dp),verticalArrangement=Arrangement.spacedBy(10.dp)){
                            Text(local(fa,"Step ${step.number} of ${SpotlightStep.entries.size}","مرحله ${step.number} از ${SpotlightStep.entries.size}"),style=MaterialTheme.typography.labelLarge)
                            LinearProgressIndicator(progress={step.number.toFloat()/SpotlightStep.entries.size},modifier=Modifier.fillMaxWidth())
                            Text(info.title,Modifier.semantics{heading()},style=MaterialTheme.typography.titleLarge)
                            Text(info.message,style=MaterialTheme.typography.bodyMedium)
                            if(anchors.target==null)Text(local(fa,"This step introduces the current page; the specific control is not visible.","این مرحله صفحه فعلی را معرفی می‌کند؛ کنترل اختصاصی در دید نیست."),style=MaterialTheme.typography.bodySmall)
                            Text(local(fa,"View only. No alarm or setting changes.","فقط معرفی؛ زنگ یا تنظیماتی تغییر نمی‌کند."),style=MaterialTheme.typography.bodySmall)
                            ActionPair(if(step.next==null)local(fa,"Finish","پایان")else local(fa,"Next","بعدی"),onNext,
                                local(fa,"Previous","قبلی"),onPrevious,secondEnabled=step.previous!=null)
                            TextButton(onClick=onExit,modifier=Modifier.fillMaxWidth().heightIn(min=48.dp)){Text(local(fa,"Skip for now","فعلاً رد کن"))}
                        }
                    }
                }
            }
        }
    }
}

/** Optional contextual hint; dismissal stores only the guide preference, not the feature settings. */
@Composable internal fun ContextHint(id:String,fa:Boolean,title:String,message:String){
    if(LocalSpotlight.current!=null)return
    val c=androidx.compose.ui.platform.LocalContext.current
    val store=(c.applicationContext as ir.clockapp.ClockApplication).settings
    val hidden by store.hiddenHints.collectAsState(initial=null as Set<String>?)
    val scope=rememberCoroutineScope()
    var dismissed by remember{mutableStateOf(false)}
    if(hidden==null||id in hidden.orEmpty()||dismissed)return
    OutlinedCard(Modifier.fillMaxWidth()){
        Column(Modifier.padding(12.dp),verticalArrangement=Arrangement.spacedBy(4.dp)){
            Text(title,style=MaterialTheme.typography.titleSmall)
            Text(message,style=MaterialTheme.typography.bodySmall)
            TextButton(onClick={dismissed=true;scope.launch{
                runCatching{store.dismissHint(id)}.onFailure{dismissed=false}
            }},modifier=Modifier.heightIn(min=48.dp)){Text(local(fa,"Got it","متوجه شدم"))}
        }
    }
}
