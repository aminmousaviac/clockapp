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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import ir.clockapp.core.designsystem.*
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
            val dashboards=remember(revision){DashboardWidgetProvider.ids(c).sorted()}
            var status by rememberSaveable{mutableStateOf("")}
            var gallery by rememberSaveable{mutableStateOf(false)}
            var previewId by rememberSaveable{mutableStateOf<Int?>(null)}
            var kind by rememberSaveable{mutableIntStateOf(intent.getIntExtra("kind",0).coerceIn(0,3))}
            WidgetAppTheme{
                CompositionLocalProvider(LocalLayoutDirection provides if(fa)LayoutDirection.Rtl else LayoutDirection.Ltr){
                    Surface(Modifier.fillMaxSize()){
                        Column(Modifier.fillMaxSize().sepidehSafeContent().verticalScroll(rememberScrollState()).padding(16.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
                            Row(verticalAlignment=Alignment.CenterVertically){TextButton(onClick={finish()}){Text(local(fa,"Back","بازگشت"))};Text(local(fa,"My widgets","ویجت‌های من"),style=MaterialTheme.typography.headlineSmall)}
                            ScrollableTabRow(selectedTabIndex=kind){
                                listOf(local(fa,"Clock","ساعت")+" (${clocks.size})",local(fa,"Prayer","اوقات شرعی")+" (${prayers.size})",local(fa,"Calendar","تقویم")+" (${calendars.size})",local(fa,"Plans & focus","برنامه‌ها و تمرکز")+" (${dashboards.size})").forEachIndexed{i,title->
                                    Tab(kind==i,{kind=i;status="";previewId=null},text={Text(ClockFormat.digits(title,if(fa)ClockDigits.PERSIAN else ClockDigits.LATIN))})
                                }
                            }
                            if(kind!=3)OutlinedButton(onClick={gallery=true},modifier=Modifier.fillMaxWidth()){Text(local(fa,"Browse designs","گالری طرح‌ها"))}
                            Text(local(fa,"Select an installed widget below to edit it, including hidden settings buttons.","برای ویرایش، یکی از ویجت‌های نصب‌شده را از فهرست زیر انتخاب کن؛ حتی اگر دکمه تنظیمات آن پنهان باشد."),style=MaterialTheme.typography.bodySmall)
                            if(gallery){
                                val base=when(kind){
                                    0->WidgetTemplate("gallery","Gallery",clock=ClockOptions(fa=fa))
                                    1->WidgetTemplate("gallery","Gallery",prayer=PrayerWidgetOptions())
                                    else->WidgetTemplate("gallery","Gallery",calendar=CalendarWidgetOptions())
                                }
                                WidgetGallery(fa,base,{gallery=false},local(fa,"Save as template","ذخیره به‌عنوان الگو")){t->
                                    runCatching{WidgetProfiles.saveTemplate(c,t.copy(id=java.util.UUID.randomUUID().toString()))}
                                        .onSuccess{gallery=false;status=local(fa,"Template saved. Open an installed widget or add one, then apply it from Templates.","الگو ذخیره شد؛ یک ویجت نصب‌شده را باز کن یا ویجت جدید اضافه کن و از بخش الگوها آن را اعمال کن.")}
                                        .onFailure{gallery=false;status=local(fa,"Could not save template; library may be full.","ذخیره الگو ناموفق بود؛ ممکن است کتابخانه پر باشد.")}
                                }
                            }
                            val m=AppWidgetManager.getInstance(c)
                            val provider=when(kind){0->FlipWidgetProvider::class.java;1->PrayerWidgetProvider::class.java;2->CalendarWidgetProvider::class.java;else->DashboardWidgetProvider::class.java}
                            val ids=when(kind){0->clocks;1->prayers;2->calendars;else->dashboards}
                            var pendingKind by rememberSaveable{mutableIntStateOf(-1)}
                            var previousIds by rememberSaveable{mutableStateOf(intArrayOf())}
                            androidx.compose.runtime.LaunchedEffect(revision,kind,ids){
                                if(kind==pendingKind && ids.any{it !in previousIds}){
                                    pendingKind=-1
                                    status=local(fa,"New widget detected","ویجت جدید شناسایی شد")
                                }
                            }
                            if(kind==pendingKind)Text(local(fa,"Installation has not been confirmed yet.","نصب هنوز تأیید نشده است."))
                            if(m.isRequestPinAppWidgetSupported){
                                Button(onClick={
                                    val accepted=runCatching{m.requestPinAppWidget(ComponentName(c,provider),null,null)}.getOrDefault(false)
                                    if(accepted){pendingKind=kind;previousIds=ids.toIntArray()}
                                    status=if(accepted)local(fa,"Confirm the widget in your launcher, then refresh.","افزودن ویجت را در صفحه اصلی تأیید کن، سپس فهرست را تازه‌سازی کن.")else local(fa,"The launcher did not accept the request.","لانچر درخواست را نپذیرفت.")
                                },modifier=Modifier.fillMaxWidth()){Text(local(fa,"+ Add widget","+ افزودن ویجت"))}
                            }else Text(local(fa,"Long-press home screen → Widgets → Sepideh.","برای افزودن، صفحه اصلی گوشی را نگه دار و از بخش ویجت‌ها سپیده را انتخاب کن."))
                            TextButton(onClick={revision++;status=""}){Text(local(fa,"Refresh list","تازه‌سازی فهرست"))}
                            SectionHeading(local(fa,"Installed widgets","ویجت‌های نصب‌شده"))
                            if(ids.isEmpty())StatusNotice(NoticeKind.INFO,local(fa,"No installed widgets","هنوز ویجتی نصب نشده"),local(fa,"Add a widget using the launcher to see it here.","با افزودن ویجت از صفحه اصلی گوشی، آن را اینجا ببین."))
                            ids.forEach{id->key(kind,id){
                                val name=remember(revision,id){WidgetProfiles.name(c,id)}
                                val fallback=when(kind){0->local(fa,"Clock","ساعت");1->local(fa,"Prayer times","اوقات شرعی");2->local(fa,"Calendar","تقویم");else->local(fa,"Plans & focus","برنامه‌ها و تمرکز")}
                                val config=when(kind){0->WidgetConfigActivity::class.java;1->PrayerWidgetConfigActivity::class.java;2->CalendarWidgetConfigActivity::class.java;else->DashboardConfigActivity::class.java}
                                val clock=if(kind==0)remember(revision,id){ClockOptionsStore.read(c,FlipWidgetProvider.key(id))}else null
                                val prayer=if(kind==1)remember(revision,id){WidgetProfiles.prayer(c,id)}else null
                                val calendar=if(kind==2)remember(revision,id){WidgetProfiles.calendar(c,id)}else null
                                val dashboard=if(kind==3)remember(revision,id){runCatching{WidgetProfiles.dashboard(c,id)}.getOrNull()}else null
                                val subtitle=when{
                                    dashboard!=null->DashboardWidgetProvider.label(dashboard.kind,fa)
                                    clock!=null->WidgetZones.title(WidgetZones.primary(clock).id,fa)+(WidgetZones.secondary(clock)?.let{" · "+WidgetZones.title(it.id,fa)}?:"")
                                    prayer!=null->prayer.settings(PrayerStore.read(c)).place.title(fa)
                                    else->local(fa,"Calendar widget","ویجت تقویم")
                                }
                                DestinationCard(name.ifBlank{fallback+" #"+ClockFormat.digits(id.toString(),if(fa)ClockDigits.PERSIAN else ClockDigits.LATIN)},subtitle,Icons.Default.Settings){
                                    startActivity(Intent(c,config).putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,id).putExtra("ui_fa",fa))
                                }
                                OutlinedButton(onClick={previewId=if(previewId==id)null else id},modifier=Modifier.fillMaxWidth()){Text(if(previewId==id)local(fa,"Close preview","بستن پیش‌نمایش")else local(fa,"Preview widget","پیش‌نمایش ویجت"))}
                                if(previewId==id){
                                    when{
                                        clock!=null->WidgetPreviewSizes(fa,id){w,h,v->WidgetLivePreview(clock,w,h,v)}
                                        prayer!=null->WidgetPreviewSizes(fa,id){w,h,v->PrayerWidgetPreview(prayer,fa,w,h,v)}
                                        calendar!=null->WidgetPreviewSizes(fa,id){w,h,v->CalendarWidgetPreview(calendar,fa,w,h,v)}
                                        dashboard!=null->WidgetPreviewSizes(fa,id){w,h,v->DashboardPreview(dashboard,fa,w,h,v)}
                                    }
                                }
                                HorizontalDivider()
                            }}
                            Text(local(fa,"To remove a widget, use your home screen.","حذف ویجت از صفحه اصلی گوشی انجام می‌شود."),style=MaterialTheme.typography.bodySmall)
                            if(status.isNotBlank())StatusNotice(NoticeKind.INFO,local(fa,"Widget request","وضعیت درخواست ویجت"),status)
                        }
                    }
                }
            }
        }
    }
}
