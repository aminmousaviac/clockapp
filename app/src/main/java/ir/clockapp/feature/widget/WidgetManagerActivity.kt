package ir.clockapp.feature.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import ir.clockapp.core.designsystem.*
import ir.clockapp.core.model.AppTheme
import ir.clockapp.engine.calendar.*
import ir.clockapp.engine.prayer.PrayerStore

class WidgetManagerActivity:ComponentActivity(){
    private var revision by mutableIntStateOf(0)
    override fun onResume(){super.onResume();revision++}
    override fun onCreate(savedInstanceState:Bundle?){
        super.onCreate(savedInstanceState);enableEdgeToEdge()
        val fa=intent.getBooleanExtra("fa",PrayerStore.fa(this))
        setContent{
            val c=this@WidgetManagerActivity
            val clocks=remember(revision){FlipWidgetProvider.ids(c).sorted()}
            val prayers=remember(revision){PrayerWidgetProvider.ids(c).sorted()}
            val calendars=remember(revision){CalendarWidgetProvider.ids(c).sorted()}
            var status by remember{mutableStateOf("")}
            ClockTheme(AppTheme.SYSTEM){
                CompositionLocalProvider(LocalLayoutDirection provides if(fa)LayoutDirection.Rtl else LayoutDirection.Ltr){
                    Surface(Modifier.fillMaxSize()){
                        Column(Modifier.fillMaxSize().sepidehSafeContent().verticalScroll(rememberScrollState()).padding(16.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
                            Row(verticalAlignment=Alignment.CenterVertically){TextButton(onClick={finish()}){Text(local(fa,"Back","بازگشت"))};Text(local(fa,"My widgets","ویجت‌های من"),style=MaterialTheme.typography.headlineSmall)}
                            Text(local(fa,"Manage installed widgets individually. Adding or removing widgets is controlled by the Android launcher.","مدیریت مستقل ویجت‌های نصب‌شده؛ افزودن یا حذف ویجت تحت کنترل لانچر اندروید است."))
                            Text(local(fa,"Clock widgets","ویجت‌های ساعت")+" · ${clocks.size}",style=MaterialTheme.typography.titleLarge)
                            clocks.forEach{id->
                                val o=remember(revision,id){ClockOptionsStore.read(c,FlipWidgetProvider.key(id))}
                                OutlinedCard(Modifier.fillMaxWidth()){
                                    Column(Modifier.padding(12.dp),verticalArrangement=Arrangement.spacedBy(5.dp)){
                                        Text(WidgetProfiles.name(c,id).ifBlank{local(fa,"Clock","ساعت")+" #"+id},style=MaterialTheme.typography.titleMedium)
                                        Text(WidgetZones.title(WidgetZones.primary(o).id,fa)+(WidgetZones.secondary(o)?.let{" · "+WidgetZones.title(it.id,fa)}?:""))
                                        WidgetLivePreview(o,180f,105f,Modifier.width(180.dp).height(105.dp))
                                        Button(onClick={startActivity(Intent(c,WidgetConfigActivity::class.java).putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,id).putExtra("ui_fa",fa))},modifier=Modifier.fillMaxWidth()){Text(local(fa,"Widget settings","تنظیمات ویجت"))}
                                    }
                                }
                            }
                            if(clocks.isEmpty())Text(local(fa,"No installed clock widgets.","ویجت ساعت نصب نشده است."),style=MaterialTheme.typography.bodySmall)
                            Text(local(fa,"Prayer widgets","ویجت‌های اوقات شرعی")+" · ${prayers.size}",style=MaterialTheme.typography.titleLarge)
                            prayers.forEach{id->
                                val o=remember(revision,id){WidgetProfiles.prayer(c,id)}
                                OutlinedCard(Modifier.fillMaxWidth()){
                                    Column(Modifier.padding(12.dp),verticalArrangement=Arrangement.spacedBy(5.dp)){
                                        Text(WidgetProfiles.name(c,id).ifBlank{local(fa,"Prayer times","اوقات شرعی")+" #"+id},style=MaterialTheme.typography.titleMedium)
                                        Text(o.settings(PrayerStore.read(c)).place.title(fa))
                                        PrayerWidgetPreview(o,fa,180f,120f,Modifier.width(180.dp).height(120.dp))
                                        Button(onClick={startActivity(Intent(c,PrayerWidgetConfigActivity::class.java).putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,id).putExtra("ui_fa",fa))},modifier=Modifier.fillMaxWidth()){Text(local(fa,"Widget settings","تنظیمات ویجت"))}
                                    }
                                }
                            }
                            if(prayers.isEmpty())Text(local(fa,"No installed prayer widgets.","ویجت اوقات شرعی نصب نشده است."),style=MaterialTheme.typography.bodySmall)
                            Text(local(fa,"Calendar widgets","ویجت‌های تقویم")+" · ${calendars.size}",style=MaterialTheme.typography.titleLarge)
                            calendars.forEach{id->
                                val o=remember(revision,id){WidgetProfiles.calendar(c,id)}
                                OutlinedCard(Modifier.fillMaxWidth()){
                                    Column(Modifier.padding(12.dp),verticalArrangement=Arrangement.spacedBy(5.dp)){
                                        Text(WidgetProfiles.name(c,id).ifBlank{local(fa,"Calendar","تقویم")+" #"+id},style=MaterialTheme.typography.titleMedium)
                                        CalendarWidgetPreview(o,fa,180f,150f,Modifier.width(180.dp).height(150.dp))
                                        Button(onClick={startActivity(Intent(c,CalendarWidgetConfigActivity::class.java).putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,id).putExtra("ui_fa",fa))},modifier=Modifier.fillMaxWidth()){Text(local(fa,"Widget settings","تنظیمات ویجت"))}
                                    }
                                }
                            }
                            if(calendars.isEmpty())Text(local(fa,"No installed calendar widgets.","ویجت تقویم نصب نشده است."),style=MaterialTheme.typography.bodySmall)
                            val m=AppWidgetManager.getInstance(c)
                            if(m.isRequestPinAppWidgetSupported){
                                fun pin(provider:Class<*>){
                                    val accepted=runCatching{m.requestPinAppWidget(ComponentName(c,provider),null,null)}.getOrDefault(false)
                                    status=if(accepted)local(fa,"Confirm the widget in your launcher, then refresh.","افزودن ویجت را در لانچر تأیید کن، سپس فهرست را تازه‌سازی کن.")else local(fa,"The launcher did not accept the request.","لانچر درخواست را نپذیرفت.")
                                }
                                OutlinedButton(onClick={pin(FlipWidgetProvider::class.java)},modifier=Modifier.fillMaxWidth()){Text(local(fa,"Add clock widget","افزودن ویجت ساعت"))}
                                OutlinedButton(onClick={pin(PrayerWidgetProvider::class.java)},modifier=Modifier.fillMaxWidth()){Text(local(fa,"Add prayer widget","افزودن ویجت اوقات شرعی"))}
                                OutlinedButton(onClick={pin(CalendarWidgetProvider::class.java)},modifier=Modifier.fillMaxWidth()){Text(local(fa,"Add calendar widget","افزودن ویجت تقویم"))}
                            }else Text(local(fa,"Long-press home screen → Widgets → Sepideh.","صفحه اصلی را نگه دار ← ویجت‌ها ← سپیده"))
                            OutlinedButton(onClick={revision++;status=""},modifier=Modifier.fillMaxWidth()){Text(local(fa,"Refresh widget list","تازه‌سازی فهرست ویجت‌ها"))}
                            if(status.isNotBlank())Text(status,style=MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }
    }
}
