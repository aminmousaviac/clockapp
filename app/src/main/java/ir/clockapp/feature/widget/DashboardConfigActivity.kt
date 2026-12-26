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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.Saver
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import ir.clockapp.core.designsystem.*
import ir.clockapp.core.time.AppTime
import ir.clockapp.engine.calendar.*
import ir.clockapp.engine.focus.*
import ir.clockapp.engine.habits.*
import ir.clockapp.engine.planner.*
import ir.clockapp.engine.prayer.PrayerStore
import ir.clockapp.feature.music.ChoiceMenu
import kotlinx.coroutines.CancellationException
import org.json.JSONObject
import java.time.LocalDate

private val dashboardSaver=Saver<DashboardOptions,String>({DashboardCodec.encode(it).toString()},{DashboardCodec.decode(JSONObject(it))})
class DashboardConfigActivity:ComponentActivity(){
    override fun onCreate(savedInstanceState:Bundle?){
        super.onCreate(savedInstanceState);setResult(RESULT_CANCELED)
        val id=intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,-1)
        if(id<=0||id !in DashboardWidgetProvider.ids(this)){finish();return}
        enableEdgeToEdge()
        val fa=intent.getBooleanExtra("ui_fa",PrayerStore.fa(this))
        val initial=runCatching{WidgetProfiles.dashboard(this,id)}.getOrElse{finish();return}
        setContent{
            var o by rememberSaveable(stateSaver=dashboardSaver){mutableStateOf(initial)}
            var name by rememberSaveable{mutableStateOf(WidgetProfiles.name(this,id))}
            var error by rememberSaveable{mutableStateOf(false)}
            WidgetAppTheme{
                CompositionLocalProvider(LocalLayoutDirection provides if(fa)LayoutDirection.Rtl else LayoutDirection.Ltr){
                    Surface(Modifier.fillMaxSize()){
                        Column(Modifier.fillMaxSize().sepidehSafeContent().padding(16.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){
                            TextButton(onClick={finish()}){Text(local(fa,"Cancel","انصراف"))}
                            Text(local(fa,"Plans & focus widget","ویجت برنامه‌ها و تمرکز"),style=MaterialTheme.typography.titleLarge)
                            ScrollActionPage(Modifier.weight(1f),actions={
                                if(error)Text(local(fa,"Save failed","ذخیره ناموفق"),color=MaterialTheme.colorScheme.error)
                                NeoButton(enabled=o.kind!=DashboardKind.COUNTDOWN||o.countdownDate!=null,onClick={
                                    runCatching{
                                        require(id in DashboardWidgetProvider.ids(this@DashboardConfigActivity))
                                        WidgetProfiles.saveDashboard(this@DashboardConfigActivity,id,name,o)
                                        DashboardWidgetProvider.enqueue(this@DashboardConfigActivity)
                                    }.onSuccess{setResult(RESULT_OK,Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,id));finish()}.onFailure{error=true}
                                },modifier=Modifier.fillMaxWidth().heightIn(min=52.dp)){Text(local(fa,"Save widget","ذخیره ویجت"))}
                            }){
                                DashboardKind.entries.forEach{k->GoalChoice(DashboardWidgetProvider.label(k,fa),when(k){
                                    DashboardKind.TODAY->local(fa,"Date and today's tasks","تاریخ و کارهای امروز")
                                    DashboardKind.TASKS->local(fa,"Open today's tasks","کارهای امروز")
                                    DashboardKind.HABITS->local(fa,"Goal progress","پیشرفت اهداف")
                                    DashboardKind.FOCUS->local(fa,"Start, pause or resume a session","شروع، مکث یا ادامه جلسه")
                                    DashboardKind.COUNTDOWN->local(fa,"Days until a chosen date","روزهای مانده تا تاریخ انتخابی")
                                },o.kind==k,{o=o.copy(kind=k)})}
                                WidgetPreviewSizes(fa,id){w,h,m->DashboardPreview(o,fa,w,h,m)}
                                OutlinedTextField(name,{name=it.take(100)},label={Text(local(fa,"Widget name","نام ویجت"))},singleLine=true,modifier=Modifier.fillMaxWidth())
                                WidgetProfileControls(fa,id,dashboard=o){it.dashboard?.let{value->o=value}}
                                DashboardControls(fa,o){o=it}
                            }
                        }
                    }
                }
            }
        }
    }
}
@Composable internal fun DashboardPreview(o:DashboardOptions,fa:Boolean,w:Float,h:Float,modifier:Modifier=Modifier){
    val c=LocalContext.current
    val pRev by PlannerRepository.revision.collectAsState()
    val fRev by FocusRepository.revision.collectAsState()
    val now=ir.clockapp.feature.clock.clockNow(false)
    var data by remember(o){mutableStateOf<DashboardWidgetProvider.Companion.Data?>(null)}
    var failed by remember(o){mutableStateOf(false)}
    LaunchedEffect(o,pRev,fRev,now){
        try{data=DashboardWidgetProvider.load(c,o,AppTime.localDate(),fa);failed=false}
        catch(e:CancellationException){throw e}catch(_:Exception){failed=true}
    }
    val views=remember(o,data,w,h,fa){data?.let{runCatching{DashboardWidgetProvider.render(c,-1,o,it,w,h,fa,true)}.getOrNull()}}
    if(failed)Text(local(fa,"Data unavailable","اطلاعات در دسترس نیست"))
    else if(views==null)LinearProgressIndicator(modifier.fillMaxWidth())
    else AndroidView(modifier=modifier,factory={FrameLayout(it)},update={frame->
        if(frame.tag!==views)runCatching{
            val child=views.apply(frame.context,frame);frame.removeAllViews();frame.addView(child,FrameLayout.LayoutParams(-1,-1));frame.tag=views
        }.onFailure{failed=true}
    })
}
@Composable private fun DashboardControls(fa:Boolean,o:DashboardOptions,change:(DashboardOptions)->Unit){
    val c=LocalContext.current
    Text(local(fa,"Color theme","پوسته رنگی"))
    ChoiceMenu(o.theme,WidgetTheme.entries,{it.name}){change(o.copy(theme=it))}
    ChoiceMenu(o.language,WidgetLanguage.entries,{when(it){WidgetLanguage.FOLLOW_APP->local(fa,"Follow app","تابع برنامه");WidgetLanguage.PERSIAN->"فارسی";WidgetLanguage.ENGLISH->"English"}}){change(o.copy(language=it))}
    CheckOption(local(fa,"Show private titles","نمایش عنوان‌های شخصی"),o.showPrivate,{change(o.copy(showPrivate=it))})
    CheckOption(local(fa,"Show settings control","نمایش دکمه تنظیمات"),o.showSettings,{change(o.copy(showSettings=it))})
    if(o.kind in setOf(DashboardKind.TODAY,DashboardKind.TASKS,DashboardKind.HABITS)){
        Text(local(fa,"Maximum rows","حداکثر ردیف")+" · "+o.rows)
        Slider(o.rows.toFloat(),{change(o.copy(rows=it.toInt().coerceIn(1,5)))},valueRange=1f..5f,steps=3)
    }
    if(o.kind==DashboardKind.COUNTDOWN){
        var picker by rememberSaveable{mutableStateOf(false)}
        NeoButton(onClick={picker=true},modifier=Modifier.fillMaxWidth()){Text(local(fa,"Choose date","انتخاب تاریخ"))}
        if(picker)ir.clockapp.feature.calendar.PlannerDatePicker(fa,o.countdownDate?:AppTime.localDate(),fa,{picker=false}){date->change(o.copy(countdownDate=date));picker=false}
        var raw by rememberSaveable(o.countdownDate){mutableStateOf(o.countdownDate?.toString().orEmpty())}
        // Keep draft text independent of applied valid date.
        val parsed=runCatching{LocalDate.parse(ClockFormat.digits(raw,ClockDigits.LATIN))}.getOrNull()?.takeIf{it in PlannerDates.min..PlannerDates.max}
        OutlinedTextField(raw,{raw=it.take(10)},label={Text(local(fa,"Gregorian target date","تاریخ مقصد میلادی"))},supportingText={Text("YYYY-MM-DD")},isError=raw.isNotBlank()&&parsed==null,modifier=Modifier.fillMaxWidth())
        NeoOutlinedButton(enabled=parsed!=null,onClick={change(o.copy(countdownDate=parsed))},modifier=Modifier.fillMaxWidth()){Text(local(fa,"Apply date","اعمال تاریخ"))}
        o.countdownDate?.let{Text(local(fa,"Selected: ","انتخاب‌شده: ")+ClockFormat.date(it,CalendarMode.PERSIAN,DateStyle.SHORT,if(fa)ClockDigits.PERSIAN else ClockDigits.LATIN,fa))}
        OutlinedTextField(o.countdownName,{change(o.copy(countdownName=it.take(100)))},label={Text(local(fa,"Event name","عنوان رویداد"))},modifier=Modifier.fillMaxWidth())
        Text(local(fa,"Counts civil days, not 24-hour intervals; no alarm is created.","شمارش روزهای تقویمی است، نه بازه‌های ۲۴ساعته؛ زنگی ساخته نمی‌شود."),style=MaterialTheme.typography.bodySmall)
    }
    if(o.kind==DashboardKind.FOCUS){
        Text(local(fa,"Quick-start preset","الگوی شروع سریع"))
        FocusPresets.defaults().forEach{p->GoalChoice(p.title,p.kind.name,o.focusPreset==p,{change(o.copy(focusPreset=p))})}
        var offset by rememberSaveable{mutableIntStateOf(0)}
        var page by remember{mutableStateOf<FocusPage<FocusPreset>?>(null)}
        var failed by remember{mutableStateOf(false)}
        LaunchedEffect(offset){try{page=FocusRepository.presets(c,offset);failed=false}catch(e:CancellationException){throw e}catch(_:Exception){failed=true}}
        if(failed)Text(local(fa,"Saved presets unavailable","الگوهای ذخیره‌شده در دسترس نیستند"))
        page?.let{p->
            p.items.forEach{item->GoalChoice(item.title,item.kind.name,o.focusPreset==item,{change(o.copy(focusPreset=item))})}
            if(p.total>50)ActionPair(local(fa,"Next","بعد"),{offset=p.offset+50},local(fa,"Previous","قبل"),{offset=(p.offset-50).coerceAtLeast(0)},(p.offset+p.items.size<p.total),(p.offset>0))
        }
        Text(local(fa,"Quick start uses a saved snapshot, without task or goal linkage. Small widgets open Focus instead of showing controls.","شروع سریع از نسخه ذخیره‌شده الگو بدون پیوند کار یا هدف استفاده می‌کند. در ویجت کوچک، مرکز تمرکز باز می‌شود."),style=MaterialTheme.typography.bodySmall)
    }
    if(o.kind in setOf(DashboardKind.TODAY,DashboardKind.TASKS)){
        var offset by rememberSaveable{mutableIntStateOf(0)}
        var page by remember{mutableStateOf<PlannerPage<PlannerList>?>(null)}
        var failed by remember{mutableStateOf(false)}
        LaunchedEffect(offset){try{page=PlannerRepository.listPage(c,offset);failed=false}catch(e:CancellationException){throw e}catch(_:Exception){failed=true}}
        ir.clockapp.core.designsystem.DetailPage(local(fa,"Filter by list","فیلتر فهرست")){
            GoalChoice(local(fa,"All lists","همه فهرست‌ها"),"",o.listId==null,{change(o.copy(listId=null))})
            if(failed)Text(local(fa,"Lists unavailable","فهرست‌ها در دسترس نیستند"))
            page?.let{p->
                p.items.filter{it.archivedAt==null}.forEach{l->GoalChoice(l.title,"",o.listId==l.id,{change(o.copy(listId=l.id))})}
                if(p.hasMore||p.offset>0)ActionPair(local(fa,"Next","بعد"),{offset=p.offset+50},local(fa,"Previous","قبل"),{offset=(p.offset-50).coerceAtLeast(0)},p.hasMore,p.offset>0)
            }
        }
    }
    if(o.kind==DashboardKind.HABITS){
        var offset by rememberSaveable{mutableIntStateOf(0)}
        var page by remember{mutableStateOf<PlannerPage<HabitSummary>?>(null)}
        var failed by remember{mutableStateOf(false)}
        LaunchedEffect(offset){try{page=HabitRepository.page(c,AppTime.localDate(),false,offset);failed=false}catch(e:CancellationException){throw e}catch(_:Exception){failed=true}}
        ir.clockapp.core.designsystem.DetailPage(local(fa,"Choose goal","انتخاب هدف")){
            GoalChoice(local(fa,"Multiple goals","چند هدف"),"",o.habitId==null,{change(o.copy(habitId=null))})
            if(failed)Text(local(fa,"Goals unavailable","اهداف در دسترس نیستند"))
            page?.let{p->
                p.items.filter{!it.habit.paused}.forEach{h->GoalChoice(h.habit.title,"",o.habitId==h.habit.id,{change(o.copy(habitId=h.habit.id))})}
                if(p.hasMore||p.offset>0)ActionPair(local(fa,"Next","بعد"),{offset=p.offset+50},local(fa,"Previous","قبل"),{offset=(p.offset-50).coerceAtLeast(0)},p.hasMore,p.offset>0)
            }
        }
    }
    Text(local(fa,"Edit or remove the widget from the widget manager or launcher. Task and goal changes are made in the app.","ویرایش ویجت از مرکز ویجت‌ها و حذف از لانچر انجام می‌شود. تغییر کار و هدف از داخل برنامه است."),style=MaterialTheme.typography.bodySmall)
}
