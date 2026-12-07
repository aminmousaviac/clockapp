package ir.clockapp.feature.widget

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
import ir.clockapp.core.designsystem.sepidehSafeContent
import ir.clockapp.core.model.AppTheme
import ir.clockapp.engine.calendar.*
import ir.clockapp.feature.clock.*

class WidgetConfigActivity:ComponentActivity(){
    override fun onCreate(savedInstanceState:Bundle?){
        super.onCreate(savedInstanceState)
        val id=intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,AppWidgetManager.INVALID_APPWIDGET_ID)
        setResult(RESULT_CANCELED)
        if(id==AppWidgetManager.INVALID_APPWIDGET_ID||id !in FlipWidgetProvider.ids(this)){finish();return}
        enableEdgeToEdge()
        setContent{
            var o by rememberSaveable(stateSaver=ClockOptionsSaver){mutableStateOf(ClockOptionsStore.read(this,FlipWidgetProvider.key(id)))}
            var preview by rememberSaveable{mutableIntStateOf(1)}
            var error by remember{mutableStateOf(false)}
            ClockTheme(AppTheme.SYSTEM){
                CompositionLocalProvider(LocalLayoutDirection provides if(o.fa)LayoutDirection.Rtl else LayoutDirection.Ltr){
                    Surface(Modifier.fillMaxSize()){
                        Column(Modifier.fillMaxSize().sepidehSafeContent().verticalScroll(rememberScrollState()).padding(start=16.dp,end=16.dp,top=16.dp,bottom=32.dp),
                            verticalArrangement=Arrangement.spacedBy(10.dp)){
                            Text(cl(o.fa,"Widget settings","تنظیمات ویجت"),style=MaterialTheme.typography.headlineMedium)
                            Text(cl(o.fa,"Preview size","اندازه پیش‌نمایش"),style=MaterialTheme.typography.titleMedium)
                            Row(horizontalArrangement=Arrangement.spacedBy(6.dp)){
                                listOf("2×2","3×2","4×2").forEachIndexed{i,label->FilterChip(preview==i,{preview=i},label={Text(label)})}
                            }
                            BoxWithConstraints(Modifier.fillMaxWidth(),contentAlignment=Alignment.Center){
                                val width=minOf(maxWidth,listOf(150.dp,240.dp,320.dp)[preview])
                                FlipFace(o.copy(face=if(o.face==ClockFaceStyle.ANALOG)ClockFaceStyle.ANALOG else ClockFaceStyle.CLEAN,animationMs=0,dateStyle=if(preview==0)DateStyle.SHORT else o.dateStyle),modifier=Modifier.width(width),showNext=true,widgetPreview=true)
                            }
                            Text(cl(o.fa,"Illustrative preview. The launcher controls actual size and live digits. Both calendars appear without a repeated weekday; compact layouts use shorter dates. Digital and analog faces are live; seconds and custom analog styles require Android 12+.","پیش‌نمایش تقریبی است؛ اندازه واقعی و اعداد زنده تابع لانچر هستند. در ابعاد کوچک تاریخ کوتاه می‌شود. ساعت دیجیتال و عقربه‌ای زنده‌اند؛ ثانیه‌شمار و شخصی‌سازی ساعت عقربه‌ای به اندروید ۱۲ به بعد نیاز دارند."),style=MaterialTheme.typography.bodySmall)
                            val templates=remember{ClockOptionsStore.widgetTemplates(this@WidgetConfigActivity)}
                            if(templates.isNotEmpty()){
                                Text(cl(o.fa,"Imported widget styles","ظاهرهای بازیابی‌شده ویجت"),style=MaterialTheme.typography.titleMedium)
                                templates.forEachIndexed{i,t->OutlinedButton(onClick={o=t},modifier=Modifier.fillMaxWidth()){Text(cl(o.fa,"Apply saved widget style ${i+1}","اعمال ظاهر ذخیره‌شده ${i+1}"))}}
                            }
                            WidgetZoneControls(o){o=it}
                            ClockControls(o.fa,o,{o=it},widget=true)
                            if(!WidgetZones.analogAvailable(o,android.os.Build.VERSION.SDK_INT)&&o.face==ClockFaceStyle.ANALOG)
                                Text(cl(o.fa,"World analog clocks require Android 12+. This widget will use digital time on this device.","ساعت عقربه‌ای شهرهای جهانی به اندروید ۱۲ یا بالاتر نیاز دارد؛ در این گوشی ساعت دیجیتال نمایش داده می‌شود."),style=MaterialTheme.typography.bodySmall)
                            OutlinedButton(onClick={o=ClockOptions(fa=o.fa)},modifier=Modifier.fillMaxWidth()){Text(cl(o.fa,"Restore defaults","بازنشانی پیش‌فرض"))}
                            if(error)Text(cl(o.fa,"Unable to save widget","ذخیره ویجت ناموفق"),color=MaterialTheme.colorScheme.error)
                            Button(onClick={
                                runCatching{
                                    ClockOptionsStore.save(this@WidgetConfigActivity,o,FlipWidgetProvider.key(id))
                                    FlipWidgetProvider.update(this@WidgetConfigActivity,id)
                                    FlipWidgetProvider.scheduleDate(this@WidgetConfigActivity)
                                }.onSuccess{
                                    setResult(RESULT_OK,Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,id));finish()
                                }.onFailure{error=true}
                            },modifier=Modifier.fillMaxWidth().heightIn(min=52.dp)){Text(cl(o.fa,"Save widget","ذخیره ویجت"))}
                            TextButton(onClick={finish()}){Text(cl(o.fa,"Cancel","انصراف"))}
                        }
                    }
                }
            }
        }
    }
}
