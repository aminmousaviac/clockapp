package ir.clockapp.feature.widget

import ir.clockapp.core.designsystem.*
import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import ir.clockapp.core.designsystem.ClockTheme
import ir.clockapp.core.designsystem.ScrollActionPage
import ir.clockapp.core.designsystem.sepidehSafeContent
import ir.clockapp.engine.calendar.*
import ir.clockapp.feature.clock.*
import ir.clockapp.engine.prayer.PrayerStore

class WidgetConfigActivity:ComponentActivity(){
    override fun onCreate(savedInstanceState:Bundle?){
        super.onCreate(savedInstanceState)
        val id=intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,AppWidgetManager.INVALID_APPWIDGET_ID)
        setResult(RESULT_CANCELED)
        if(id==AppWidgetManager.INVALID_APPWIDGET_ID||id !in FlipWidgetProvider.ids(this)){finish();return}
        enableEdgeToEdge()
        val fa=intent.getBooleanExtra("ui_fa",PrayerStore.fa(this))
        setContent{
            var o by rememberSaveable(stateSaver=ClockOptionsSaver){mutableStateOf(ClockOptionsStore.read(this,FlipWidgetProvider.key(id)))}
            var name by rememberSaveable{mutableStateOf(WidgetProfiles.name(this,id))}
            var error by remember{mutableStateOf(false)}
            WidgetAppTheme{
                CompositionLocalProvider(LocalLayoutDirection provides if(fa)LayoutDirection.Rtl else LayoutDirection.Ltr){
                    Surface(Modifier.fillMaxSize()){
                        Column(Modifier.fillMaxSize().sepidehSafeContent().padding(horizontal=16.dp,vertical=8.dp),
                            verticalArrangement=Arrangement.spacedBy(10.dp)){
                            Row(verticalAlignment=Alignment.CenterVertically){TextButton(onClick={finish()}){Text(cl(fa,"Cancel","انصراف"))};Text(cl(fa,"Clock widget","ویجت ساعت"),style=MaterialTheme.typography.titleLarge)}
                            ScrollActionPage(Modifier.weight(1f),actions={
                            if(error)Text(cl(fa,"Unable to save widget","ذخیره ویجت ناموفق"),color=MaterialTheme.colorScheme.error)
                            NeoButton(onClick={
                                runCatching{
                                    require(id in FlipWidgetProvider.ids(this@WidgetConfigActivity))
                                    ClockOptionsStore.save(this@WidgetConfigActivity,o,FlipWidgetProvider.key(id))
                                    WidgetProfiles.saveName(this@WidgetConfigActivity,id,name)
                                    FlipWidgetProvider.update(this@WidgetConfigActivity,id)
                                    FlipWidgetProvider.scheduleDate(this@WidgetConfigActivity)
                                }.onSuccess{
                                    setResult(RESULT_OK,Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,id));finish()
                                }.onFailure{error=true}
                            },modifier=Modifier.fillMaxWidth().heightIn(min=52.dp)){Text(cl(fa,"Save widget","ذخیره ویجت"))}
                            }){
                            OutlinedTextField(name,{name=it.take(100)},singleLine=true,label={Text(cl(fa,"Widget name (optional)","نام ویجت (اختیاری)"))},modifier=Modifier.fillMaxWidth())
                            WidgetGalleryButton(fa,clock=o){t->t.clock?.let{o=it}}
                            WidgetPreviewSizes(fa,id){w,h,m->WidgetLivePreview(o,w,h,m)}
                            WidgetProfileControls(fa,id,clock=o){t->t.clock?.let{o=it}}
                            ir.clockapp.core.designsystem.DetailPage(cl(fa,"City & time zone","شهر و منطقه زمانی"),WidgetZones.title(WidgetZones.primary(o).id,fa)){WidgetZoneControls(o,fa){o=it}}
                            ClockControls(fa,o,{o=it},widget=true)
                            ir.clockapp.core.designsystem.DetailPage(cl(fa,"Widget layout","چیدمان ویجت")){WidgetDesignControls(fa,o.widgetDesign,o.widgetShowSettings,{o=o.copy(widgetDesign=it)},{o=o.copy(widgetShowSettings=it)});WidgetAppearanceControls(o,fa){o=it}}
                            if(!WidgetZones.analogAvailable(o,android.os.Build.VERSION.SDK_INT)&&o.face==ClockFaceStyle.ANALOG)
                                Text(cl(fa,"World analog clocks require Android 12+. This widget will use digital time on this device.","ساعت عقربه‌ای شهرهای جهانی به اندروید ۱۲ یا بالاتر نیاز دارد؛ در این گوشی ساعت دیجیتال نمایش داده می‌شود."),style=MaterialTheme.typography.bodySmall)
                            NeoOutlinedButton(onClick={o=ClockOptions(fa=o.fa)},modifier=Modifier.fillMaxWidth()){Text(cl(fa,"Restore defaults","بازنشانی پیش‌فرض"))}
                            }
                        }
                    }
                }
            }
        }
    }
}
