package ir.clockapp.feature.widget

import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import android.widget.FrameLayout
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import ir.clockapp.core.designsystem.*
import ir.clockapp.engine.calendar.*
import ir.clockapp.engine.prayer.PrayerStore
import ir.clockapp.feature.music.ChoiceMenu
import org.json.JSONObject
import java.time.LocalDate
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private val calendarSaver=Saver<CalendarWidgetOptions,String>(save={CalendarWidgetCodec.encode(it).toString()},restore={CalendarWidgetCodec.decode(JSONObject(it))})
class CalendarWidgetConfigActivity:ComponentActivity(){
    override fun onCreate(savedInstanceState:Bundle?){
        super.onCreate(savedInstanceState);setResult(RESULT_CANCELED)
        val id=intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,AppWidgetManager.INVALID_APPWIDGET_ID)
        if(id<=0||id !in CalendarWidgetProvider.ids(this)){finish();return}
        enableEdgeToEdge()
        val fa=intent.getBooleanExtra("ui_fa",PrayerStore.fa(this))
        setContent{
            var o by rememberSaveable(stateSaver=calendarSaver){mutableStateOf(WidgetProfiles.calendar(this,id))}
            var name by rememberSaveable{mutableStateOf(WidgetProfiles.name(this,id))}
            var error by rememberSaveable{mutableStateOf(false)}
            WidgetAppTheme{
                CompositionLocalProvider(LocalLayoutDirection provides if(fa)LayoutDirection.Rtl else LayoutDirection.Ltr){
                    Surface(Modifier.fillMaxSize()){
                        Column(Modifier.fillMaxSize().sepidehSafeContent().padding(horizontal=16.dp,vertical=8.dp),verticalArrangement=Arrangement.spacedBy(10.dp)){
                            Row(verticalAlignment=Alignment.CenterVertically){TextButton(onClick={finish()}){Text(local(fa,"Cancel","انصراف"))};Text(local(fa,"Calendar widget","ویجت تقویم"),style=MaterialTheme.typography.titleLarge)}
                            ScrollActionPage(Modifier.weight(1f),actions={
                            if(error)Text(local(fa,"Save failed","ذخیره ناموفق"),color=MaterialTheme.colorScheme.error)
                            NeoButton(onClick={
                                runCatching{require(id in CalendarWidgetProvider.ids(this@CalendarWidgetConfigActivity));WidgetProfiles.saveCalendar(this@CalendarWidgetConfigActivity,id,name,o);CalendarWidgetProvider.refreshAll(this@CalendarWidgetConfigActivity)}
                                    .onSuccess{setResult(RESULT_OK,Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,id));finish()}.onFailure{error=true}
                            },modifier=Modifier.fillMaxWidth().heightIn(min=52.dp)){Text(local(fa,"Save widget","ذخیره ویجت"))}
                            }){
                            OutlinedTextField(name,{name=it.take(100)},singleLine=true,label={Text(local(fa,"Widget name","نام ویجت"))},modifier=Modifier.fillMaxWidth())
                            WidgetGalleryButton(fa,calendar=o){t->t.calendar?.let{o=it}}
                            WidgetPreviewSizes(fa,id){w,h,m->CalendarWidgetPreview(o,fa,w,h,m)}
                            WidgetProfileControls(fa,id,calendar=o){t->t.calendar?.let{o=it}}
                            ir.clockapp.core.designsystem.DetailPage(local(fa,"Layout & information","چیدمان و اطلاعات")){
                            WidgetDesignControls(fa,o.design,o.showSettings,{o=o.copy(design=it)},{o=o.copy(showSettings=it)})
                            ChoiceMenu(o.layout,CalendarWidgetLayout.entries,{when(it){CalendarWidgetLayout.AUTO->local(fa,"Automatic (fits widget size)","خودکار (متناسب با اندازه)");CalendarWidgetLayout.WEEK->local(fa,"Week grid","تقویم هفته");CalendarWidgetLayout.DATE->local(fa,"Date & occasions","تاریخ و مناسبت");CalendarWidgetLayout.MONTH->local(fa,"Month grid","تقویم ماه");CalendarWidgetLayout.AGENDA->local(fa,"Upcoming events","برنامه‌های پیش رو")}}){o=o.copy(layout=it)}
                            ChoiceMenu(o.language,WidgetLanguage.entries,{when(it){WidgetLanguage.FOLLOW_APP->local(fa,"Follow app","تابع برنامه");WidgetLanguage.PERSIAN->"فارسی";WidgetLanguage.ENGLISH->"English"}}){o=o.copy(language=it)}
                            ChoiceMenu(o.digits,listOf<ClockDigits?>(null)+ClockDigits.entries,{when(it){null->local(fa,"Follow language","تابع زبان");ClockDigits.PERSIAN->"۱۲۳";ClockDigits.LATIN->"123"}}){o=o.copy(digits=it)}
                            CalendarToggle(local(fa,"Solar Hijri dates","تاریخ شمسی"),o.solar){o=o.copy(solar=it)}
                            CalendarToggle(local(fa,"Show both solar and Gregorian dates","نمایش تاریخ شمسی و میلادی"),o.showSecondary){o=o.copy(showSecondary=it)}
                            CalendarToggle(local(fa,"Show occasions","نمایش مناسبت‌ها"),o.showOccasions){o=o.copy(showOccasions=it)}
                            CalendarToggle(local(fa,"Show estimated Hijri date","نمایش قمری تقریبی"),o.showLunar){o=o.copy(showLunar=it)}
                            CalendarToggle(local(fa,"Show private event titles on home screen","نمایش عنوان رویدادهای شخصی روی صفحه اصلی"),o.showPersonal){o=o.copy(showPersonal=it)}
                            Text(local(fa,"Personal titles are private by default. Tap a date to open it. Use the arrows to browse, or Today to reset. Small widgets use a compact view.","عنوان رویدادهای شخصی پیش‌فرض پنهان است. لمس روز، تقویم همان تاریخ را باز می‌کند. با فلش‌ها جابه‌جا شو و با «امروز» برگرد. در ابعاد کوچک نمای فشرده نمایش داده می‌شود."),style=MaterialTheme.typography.bodySmall)
                            }
                            ir.clockapp.core.designsystem.DetailPage(local(fa,"Colors & appearance","رنگ و ظاهر")){
                            fun palette(p:PaletteColors){o=o.copy(background=p.background.toInt(),foreground=p.text().toInt(),accent=p.accent.toInt())}
                            SharedPaletteGrid(fa,PaletteCatalog.all){palette(it.colors)}
                            SharedPaletteLibrary(fa,PaletteColors(PaletteCatalog.opaque(o.background),PaletteCatalog.opaque(o.background),PaletteCatalog.opaque(o.accent),PaletteCatalog.opaque(o.foreground)),::palette)
                            SharedColorField(fa,local(fa,"Background","پس‌زمینه"),PaletteCatalog.opaque(o.background),PaletteCatalog.opaque(o.background),{it?.let{o=o.copy(background=it.toInt())}})
                            SharedColorField(fa,local(fa,"Text","متن"),PaletteCatalog.opaque(o.foreground),PaletteCatalog.opaque(o.foreground),{it?.let{o=o.copy(foreground=it.toInt())}})
                            SharedColorField(fa,local(fa,"Accent","رنگ اصلی"),PaletteCatalog.opaque(o.accent),PaletteCatalog.opaque(o.accent),{it?.let{o=o.copy(accent=it.toInt())}})
                            Text(local(fa,"Opacity","شفافیت")+" · "+o.opacity);Slider(o.opacity.toFloat(),{o=o.copy(opacity=it.roundToInt())},valueRange=0f..100f)
                            Text(local(fa,"Corners","گردی گوشه‌ها")+" · "+o.corner);Slider(o.corner.toFloat(),{o=o.copy(corner=it.roundToInt())},valueRange=0f..32f)
                            Text(local(fa,"Text scale","اندازه متن")+" · "+o.textScale);Slider(o.textScale.toFloat(),{o=o.copy(textScale=it.roundToInt())},valueRange=70f..120f)
                            }
                            NeoOutlinedButton(onClick={o=CalendarWidgetOptions()},modifier=Modifier.fillMaxWidth()){Text(local(fa,"Defaults","پیش‌فرض"))}
                            }
                        }
                    }
                }
            }
        }
    }
}
@Composable private fun CalendarToggle(label:String,checked:Boolean,change:(Boolean)->Unit){Row(verticalAlignment=Alignment.CenterVertically){Text(label,Modifier.weight(1f));Switch(checked,change)}}
@Composable internal fun CalendarWidgetPreview(o:CalendarWidgetOptions,fa:Boolean,w:Float,h:Float,modifier:Modifier=Modifier){
    val c=LocalContext.current;val revision by PlannerStore.revision.collectAsState()
    val now=ir.clockapp.feature.clock.clockNow(false)
    val today=remember(now){ir.clockapp.core.time.AppTime.localDate()}
    var loaded by remember{mutableStateOf<Result<List<PlannerEvent>>?>(null)}
    LaunchedEffect(revision){
        loaded=withContext(Dispatchers.IO){runCatching{PlannerStore.events(c)}}
    }
    if(loaded==null){LinearProgressIndicator(modifier);return}
    val views=remember(o,fa,w,h,loaded,today){loaded?.getOrNull()?.let{events->runCatching{CalendarWidgetProvider.render(c,-1,o,today,fa,events,w,h,preview=true)}.getOrNull()}}
    var failed by remember(views){mutableStateOf(views==null)}
    if(failed)Text(local(fa,"Native preview unavailable","پیش‌نمایش بومی در دسترس نیست"))else AndroidView(modifier=modifier,factory={FrameLayout(it)},update={frame->
        if(frame.tag!==views)runCatching{val child=requireNotNull(views).apply(frame.context,frame);frame.removeAllViews();frame.addView(child,FrameLayout.LayoutParams(-1,-1));frame.tag=views}.onFailure{failed=true}
    })
}
