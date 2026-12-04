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
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import ir.clockapp.core.designsystem.ClockTheme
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
            var o by remember{mutableStateOf(ClockOptionsStore.read(this,FlipWidgetProvider.key(id)))}
            var error by remember{mutableStateOf(false)}
            ClockTheme(AppTheme.SYSTEM){
                CompositionLocalProvider(LocalLayoutDirection provides if(o.fa)LayoutDirection.Rtl else LayoutDirection.Ltr){
                    Surface(Modifier.fillMaxSize()){
                        Column(Modifier.fillMaxSize().safeDrawingPadding().verticalScroll(rememberScrollState()).padding(16.dp),
                            verticalArrangement=Arrangement.spacedBy(10.dp)){
                            Text(cl(o.fa,"Widget settings","تنظیمات ویجت"),style=MaterialTheme.typography.headlineMedium)
                            FlipFace(o,showNext=false)
                            Text(cl(o.fa,"Preview is animated in the app; the home widget is a static split-flap style with live time.","پیش‌نمایش داخل برنامه متحرک است؛ ویجت ظاهر ورقه‌ای ثابت و ساعت زنده دارد."))
                            ClockControls(o.fa,o,{o=it},widget=true)
                            if(error)Text(cl(o.fa,"Unable to save widget","ذخیره ویجت ناموفق"),color=MaterialTheme.colorScheme.error)
                            Button(onClick={
                                runCatching{
                                    ClockOptionsStore.save(this@WidgetConfigActivity,o,FlipWidgetProvider.key(id))
                                    FlipWidgetProvider.update(this@WidgetConfigActivity,id)
                                    FlipWidgetProvider.scheduleDate(this@WidgetConfigActivity)
                                }.onSuccess{
                                    setResult(RESULT_OK,Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,id));finish()
                                }.onFailure{error=true}
                            },modifier=Modifier.fillMaxWidth()){Text(cl(o.fa,"Save widget","ذخیره ویجت"))}
                            TextButton(onClick={finish()}){Text(cl(o.fa,"Cancel","انصراف"))}
                        }
                    }
                }
            }
        }
    }
}
