package ir.clockapp.feature.settings

import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import ir.clockapp.core.designsystem.*
import ir.clockapp.engine.activity.*
import ir.clockapp.engine.calendar.ClockFormat
import ir.clockapp.engine.calendar.ClockDigits
import ir.clockapp.engine.planner.PlannerRepository
import ir.clockapp.engine.focus.FocusRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@Composable internal fun ActivityPreferencesPanel(fa:Boolean){
    val c=LocalContext.current;val scope=rememberCoroutineScope()
    val revision by ActivityRepository.revision.collectAsState()
    val planner by PlannerRepository.revision.collectAsState()
    val focus by FocusRepository.revision.collectAsState()
    var prefs by remember{mutableStateOf<ActivityPreferences?>(null)}
    var summary by remember{mutableStateOf<ActivitySummary?>(null)}
    var busy by remember{mutableStateOf(false)}
    var failed by remember{mutableStateOf(false)}
    var retry by remember{mutableIntStateOf(0)}
    LaunchedEffect(revision,planner,focus,retry){
        try{
            prefs=ActivityRepository.preferences(c)
            summary=if(prefs?.enabled==true)ActivityRepository.summary(c)else null
            failed=false
        }catch(e:CancellationException){throw e}catch(_:Exception){failed=true}
    }
    fun save(enabled:Boolean,notifications:Boolean){
        if(busy)return;busy=true
        scope.launch{
            try{ActivityRepository.configure(c,enabled,notifications);failed=false}
            catch(e:CancellationException){throw e}catch(_:Exception){failed=true}finally{busy=false}
        }
    }
    SettingsGroup(local(fa,"Progress and rewards","پیشرفت و دستاوردها")){
        Text(local(fa,"Optional, local only. No penalties, ranking or restrictions on app features. Points begin after enabling; disabling keeps earlier records but stops new rewards.","اختیاری و کاملاً محلی؛ بدون جریمه، رتبه‌بندی یا محدودیت امکانات. امتیاز از زمان فعال‌سازی شروع می‌شود. غیرفعال‌کردن، سابقه را حفظ و ثبت امتیاز جدید را متوقف می‌کند."))
        prefs?.let{p->
            CheckOption(local(fa,"Enable activity rewards","فعال‌سازی امتیاز فعالیت"),p.enabled,{save(it,p.notifications)},enabled=!busy)
            if(p.enabled){
                summary?.let{s->
                    Text(local(fa,"Total XP: ","مجموع امتیاز: ")+ClockFormat.digits(s.totalXp.toString(),if(fa)ClockDigits.PERSIAN else ClockDigits.LATIN),style=MaterialTheme.typography.titleLarge)
                    Text(local(fa,"Today's XP: ","امتیاز امروز: ")+ClockFormat.digits(s.todayXp.toString(),if(fa)ClockDigits.PERSIAN else ClockDigits.LATIN))
                    Text(local(fa,"Recorded activities: ","فعالیت‌های ثبت‌شده: ")+ClockFormat.digits(s.activeEvents.toString(),if(fa)ClockDigits.PERSIAN else ClockDigits.LATIN))
                }
                CheckOption(local(fa,"Achievement notifications","اعلان دستاوردها"),p.notifications,{save(true,it)},enabled=!busy)
                Text(local(fa,"Silent optional alerts for new medals when the app refreshes. Android notification settings also apply. Find levels and missions in More.","اعلان بی‌صدای اختیاری برای مدال تازه هنگام به‌روزرسانی برنامه؛ تنظیمات اعلان اندروید نیز اعمال می‌شود. سطح‌ها و مأموریت‌ها در بخش بیشتر در دسترس‌اند."),style=MaterialTheme.typography.bodySmall)
            }
        }
        if(failed)StatusNotice(NoticeKind.ERROR,local(fa,"Progress unavailable","پیشرفت در دسترس نیست"),local(fa,"Saved records are unchanged.","سوابق ذخیره‌شده بازنشانی نشده‌اند."),local(fa,"Retry","تلاش مجدد"),{retry++})
        else if(prefs==null||busy)LinearProgressIndicator()
    }
}
