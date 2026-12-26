package ir.clockapp.feature.widget

import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import android.widget.FrameLayout
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import ir.clockapp.engine.prayer.*
import ir.clockapp.feature.clock.clockNow
import ir.clockapp.feature.music.ChoiceMenu
import org.json.JSONObject
import java.time.Instant
import kotlin.math.roundToInt

private val prayerWidgetSaver=Saver<PrayerWidgetOptions,String>(save={PrayerWidgetCodec.encode(it).toString()},restore={PrayerWidgetCodec.decode(JSONObject(it))})

class PrayerWidgetConfigActivity:ComponentActivity(){
    override fun onCreate(savedInstanceState:Bundle?){
        super.onCreate(savedInstanceState);setResult(RESULT_CANCELED)
        val id=intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,AppWidgetManager.INVALID_APPWIDGET_ID)
        if(id<=0||id !in PrayerWidgetProvider.ids(this)){finish();return}
        enableEdgeToEdge()
        val fa=intent.getBooleanExtra("ui_fa",PrayerStore.fa(this))
        setContent{
            var o by rememberSaveable(stateSaver=prayerWidgetSaver){mutableStateOf(WidgetProfiles.prayer(this,id))}
            var name by rememberSaveable{mutableStateOf(WidgetProfiles.name(this,id))}
            var error by rememberSaveable{mutableStateOf(false)}
            WidgetAppTheme{
                CompositionLocalProvider(LocalLayoutDirection provides if(fa)LayoutDirection.Rtl else LayoutDirection.Ltr){
                    Surface(Modifier.fillMaxSize()){
                        Column(Modifier.fillMaxSize().sepidehSafeContent().padding(horizontal=16.dp,vertical=8.dp),verticalArrangement=Arrangement.spacedBy(10.dp)){
                            Row(verticalAlignment=Alignment.CenterVertically){TextButton(onClick={finish()}){Text(local(fa,"Cancel","انصراف"))};Text(local(fa,"Prayer widget","ویجت اوقات شرعی"),style=MaterialTheme.typography.titleLarge)}
                            ScrollActionPage(Modifier.weight(1f),actions={
                            if(error)Text(local(fa,"Unable to save widget","ذخیره ویجت ناموفق"),color=MaterialTheme.colorScheme.error)
                            NeoButton(onClick={
                                runCatching{require(id in PrayerWidgetProvider.ids(this@PrayerWidgetConfigActivity));WidgetProfiles.savePrayer(this@PrayerWidgetConfigActivity,id,name,o);PrayerWidgetProvider.refreshAll(this@PrayerWidgetConfigActivity)}
                                    .onSuccess{setResult(RESULT_OK,Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,id));finish()}
                                    .onFailure{error=true}
                            },modifier=Modifier.fillMaxWidth().heightIn(min=52.dp)){Text(local(fa,"Save widget","ذخیره ویجت"))}
                            }){
                            OutlinedTextField(name,{name=it.take(100)},label={Text(local(fa,"Widget name (optional)","نام ویجت (اختیاری)"))},singleLine=true,modifier=Modifier.fillMaxWidth())
                            WidgetGalleryButton(fa,prayer=o){t->t.prayer?.let{o=it}}
                            WidgetPreviewSizes(fa,id){w,h,m->PrayerWidgetPreview(o,fa,w,h,m)}
                            WidgetProfileControls(fa,id,prayer=o){t->t.prayer?.let{o=it}}
                            PrayerWidgetControls(fa,o){o=it}
                            NeoOutlinedButton(onClick={o=PrayerWidgetOptions()},modifier=Modifier.fillMaxWidth()){Text(local(fa,"Restore default settings","بازنشانی تنظیمات"))}
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable internal fun PrayerWidgetPreview(o:PrayerWidgetOptions,fa:Boolean,w:Float,h:Float,modifier:Modifier=Modifier){
    val c=LocalContext.current
    val now=clockNow(false)
    val base=remember{PrayerStore.read(c)}
    val views=remember(o,fa,w,h,now/60_000){
        runCatching{
            val instant=Instant.ofEpochMilli(now)
            val frame=PrayerWidgetProvider.frame(instant,o.settings(base),o.nextEvents())
            PrayerWidgetProvider.render(c,-1,o,frame,instant,fa,w,h,preview=true)
        }.getOrNull()
    }
    var failed by remember(views){mutableStateOf(views==null)}
    if(failed)Text(local(fa,"Native preview unavailable; check the saved widget on the launcher.","پیش‌نمایش بومی در دسترس نیست؛ ویجت ذخیره‌شده را در لانچر بررسی کن."))
    else AndroidView(modifier=modifier,factory={FrameLayout(it)},update={frame->
        if(frame.tag!==views)runCatching{
            val child=requireNotNull(views).apply(frame.context,frame)
            frame.removeAllViews();frame.addView(child,FrameLayout.LayoutParams(-1,-1));frame.tag=views
        }.onFailure{failed=true}
    })
}

@Composable private fun PrayerWidgetControls(fa:Boolean,o:PrayerWidgetOptions,change:(PrayerWidgetOptions)->Unit){
    val c=LocalContext.current
    val base=remember{PrayerStore.read(c)}
    var cityPicker by rememberSaveable{mutableStateOf(false)}
    ir.clockapp.core.designsystem.DetailPage(local(fa,"City & calculation","شهر و محاسبه"),o.settings(base).place.title(fa)){
    CheckOption(local(fa,"Independent calculation","محاسبات کاملاً مستقل"),o.independent!=null,{on->change(if(on)o.copy(independent=o.settings(base)) else o.copy(independent=null,place=null,method=null))},detail=local(fa,"Independent settings affect only this widget. Turning off follows app calculation.","تنظیمات مستقل فقط همین ویجت را تغییر می‌دهد؛ با خاموش‌کردن، محاسبات تابع برنامه است."))
    if(o.independent!=null){IndependentPrayerControls(fa,o.independent){change(o.copy(independent=it))}}else{
    NeoOutlinedButton(onClick={cityPicker=true},modifier=Modifier.fillMaxWidth()){
        Text(o.place?.title(fa)?:local(fa,"Follow prayer settings: ","تابع اوقات شرعی: ")+base.place.title(fa))
    }
    val methods=listOf<PrayerMethod?>(null)+PrayerMethod.entries
    ChoiceMenu(o.method,methods,{it?.name?:local(fa,"Follow app calculation method","تابع روش محاسبه برنامه")}){change(o.copy(method=it))}
    Text(local(fa,"City and method changes are display-only. App offsets are used only when both match the app's settings. Prayer notifications are never changed.","تغییر شهر و روش فقط برای نمایش است. اصلاحات دقیقه‌ای برنامه فقط در صورت تطابق شهر و روش استفاده می‌شوند؛ یادآوری‌های مذهبی تغییر نمی‌کنند."),style=MaterialTheme.typography.bodySmall)
    if(cityPicker){
        var query by rememberSaveable{mutableStateOf("")}
        AlertDialog(onDismissRequest={cityPicker=false},title={Text(local(fa,"Widget city","شهر ویجت"))},text={
            Column{
                OutlinedTextField(query,{query=it},singleLine=true,label={Text(local(fa,"Search city","جست‌وجوی شهر"))},modifier=Modifier.fillMaxWidth())
                TextButton(onClick={change(o.copy(place=null));cityPicker=false}){Text(local(fa,"Follow app city","تابع شهر برنامه"))}
                val matches=remember(query,base.place){(if(query.isBlank())listOf(base.place)+PrayerCities.all else PrayerCities.search(query)+listOf(base.place).filter{it.title(fa).contains(query,true)||it.en.contains(query,true)}).distinctBy{it.id}}
                LazyColumn(Modifier.heightIn(max=300.dp)){
                    items(matches,key={it.id}){p->
                        TextButton(onClick={change(o.copy(place=p));cityPicker=false},modifier=Modifier.fillMaxWidth()){Text(p.title(fa)+" · "+p.zone)}
                    }
                }
            }
        },confirmButton={TextButton(onClick={cityPicker=false}){Text(local(fa,"Close","بستن"))}})
    }
    }
    }
    ir.clockapp.core.designsystem.DetailPage(local(fa,"Layout & information","چیدمان و اطلاعات")){
    WidgetDesignControls(fa,o.design,o.showSettings,{change(o.copy(design=it))},{change(o.copy(showSettings=it))})
    ChoiceMenu(o.layout,PrayerWidgetLayout.entries,{when(it){
        PrayerWidgetLayout.COMBINED->local(fa,"Next time and daily list","وقت بعدی و فهرست روز")
        PrayerWidgetLayout.NEXT->local(fa,"Minimal next time","مینیمال وقت بعدی")
        PrayerWidgetLayout.TABLE->local(fa,"Daily table","جدول روزانه")
        PrayerWidgetLayout.CLOCK->local(fa,"Clock and prayer times","ساعت و اوقات شرعی")
    }}){change(o.copy(layout=it))}
    ChoiceMenu(o.language,WidgetLanguage.entries,{when(it){WidgetLanguage.FOLLOW_APP->local(fa,"Follow app language","تابع زبان برنامه");WidgetLanguage.PERSIAN->"فارسی";WidgetLanguage.ENGLISH->"English"}}){change(o.copy(language=it))}
    val digitOptions=listOf<ClockDigits?>(null)+ClockDigits.entries
    ChoiceMenu(o.digits,digitOptions,{when(it){null->local(fa,"Follow display language","تابع زبان نمایش");ClockDigits.PERSIAN->"۱۲۳";ClockDigits.LATIN->"123"}}){change(o.copy(digits=it))}
    ChoiceMenu(o.calendar,CalendarMode.entries,{when(it){CalendarMode.PERSIAN->local(fa,"Solar Hijri","شمسی");CalendarMode.GREGORIAN->local(fa,"Gregorian","میلادی");CalendarMode.BOTH->local(fa,"Both dates","هر دو تاریخ")}}){change(o.copy(calendar=it))}
    PrayerToggle(local(fa,"Show city","نمایش شهر"),o.showCity){change(o.copy(showCity=it))}
    PrayerToggle(local(fa,"Show date","نمایش تاریخ"),o.showDate){change(o.copy(showDate=it))}
    PrayerToggle(local(fa,"12-hour format","قالب ۱۲ ساعته"),o.twelve){change(o.copy(twelve=it))}
    if(o.layout!=PrayerWidgetLayout.TABLE){
        PrayerToggle(local(fa,"Countdown","شمارش معکوس"),o.countdown){change(o.copy(countdown=it))}
        PrayerToggle(local(fa,"Next time only from selected events","وقت بعدی فقط از اوقات انتخابی"),o.nextFromSelected){change(o.copy(nextFromSelected=it))}
    }
    Text(local(fa,"Displayed events","اوقات قابل نمایش"),style=MaterialTheme.typography.titleMedium)
    PrayerEvent.entries.forEach{e->Row(verticalAlignment=Alignment.CenterVertically){
        Checkbox(e in o.events,{on->val events=if(on)o.events+e else o.events-e;if(events.isNotEmpty())change(o.copy(events=events))},enabled=e !in o.events||o.events.size>1)
        Text(PrayerLabels.name(e,fa))
    }}
    Text(local(fa,"Small widgets may hide optional lines; +N indicates more selected events. * means estimated time. Studio countdown requires exact alarm access and can still be delayed. Live clock/countdown digits follow Android's locale.","ویجت کوچک ممکن است خطوط اختیاری را پنهان کند؛ +N تعداد اوقات بیشتر است. * یعنی تخمینی. شمارش معکوس استودیو نیازمند دسترسی زنگ دقیق است و ممکن است تأخیر داشته باشد. اعداد زنده تابع زبان اندروید است."),style=MaterialTheme.typography.bodySmall)
    }
    ir.clockapp.core.designsystem.DetailPage(local(fa,"Colors & appearance","رنگ و ظاهر")){
    fun palette(p:PaletteColors){change(o.copy(background=p.background.toInt(),foreground=p.text().toInt(),accent=p.accent.toInt()))}
    SharedPaletteGrid(fa,PaletteCatalog.all){palette(it.colors)}
    SharedPaletteLibrary(fa,PaletteColors(PaletteCatalog.opaque(o.background),PaletteCatalog.opaque(o.background),PaletteCatalog.opaque(o.accent),PaletteCatalog.opaque(o.foreground)),::palette)
    SharedColorField(fa,local(fa,"Background","پس‌زمینه"),PaletteCatalog.opaque(o.background),PaletteCatalog.opaque(o.background),{it?.let{change(o.copy(background=it.toInt()))}})
    SharedColorField(fa,local(fa,"Text","متن"),PaletteCatalog.opaque(o.foreground),PaletteCatalog.opaque(o.foreground),{it?.let{change(o.copy(foreground=it.toInt()))}})
    SharedColorField(fa,local(fa,"Accent","رنگ اصلی"),PaletteCatalog.opaque(o.accent),PaletteCatalog.opaque(o.accent),{it?.let{change(o.copy(accent=it.toInt()))}})
    PrayerAdjust(local(fa,"Background opacity","شفافیت پس‌زمینه"),o.opacity,0,100){change(o.copy(opacity=it))}
    PrayerAdjust(local(fa,"Corner radius","گردی گوشه‌ها"),o.corner,0,32){change(o.copy(corner=it))}
    PrayerAdjust(local(fa,"Padding","حاشیه داخلی"),o.padding,2,16){change(o.copy(padding=it))}
    PrayerAdjust(local(fa,"Text scale","اندازه متن"),o.textScale,70,120){change(o.copy(textScale=it))}
    Text(local(fa,"Contrast is adjusted against the configured background. Transparent widgets depend on wallpaper. Android may delay event changes during sleep.","کنتراست نسبت به پس‌زمینه تنظیم می‌شود؛ خوانایی ویجت شفاف تابع تصویر زمینه است. اندروید ممکن است تغییر وقت را در حالت خواب با تأخیر انجام دهد."),style=MaterialTheme.typography.bodySmall)
    }
}
@Composable private fun PrayerToggle(label:String,checked:Boolean,change:(Boolean)->Unit){
    Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){Text(label,Modifier.weight(1f));Switch(checked,change)}
}
@Composable private fun PrayerAdjust(label:String,value:Int,min:Int,max:Int,change:(Int)->Unit){
    Text("$label · $value")
    Slider(value.toFloat(),{change(it.roundToInt())},valueRange=min.toFloat()..max.toFloat())
}
