package ir.clockapp.feature.activity

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import ir.clockapp.core.designsystem.*
import ir.clockapp.engine.activity.*
import ir.clockapp.engine.calendar.*
import ir.clockapp.engine.focus.FocusRepository
import ir.clockapp.engine.planner.PlannerRepository
import ir.clockapp.feature.clock.clockNow
import ir.clockapp.core.time.AppTime
import java.time.Instant
import kotlinx.coroutines.CancellationException

private fun number(n:Long,fa:Boolean)=ClockFormat.digits(n.toString(),if(fa)ClockDigits.PERSIAN else ClockDigits.LATIN)
private fun metricName(m:AchievementMetric,fa:Boolean)=when(m){
    AchievementMetric.WAKE_DAYS->local(fa,"On-target wake days","روزهای بیداری مطابق هدف")
    AchievementMetric.CHALLENGE_DAYS->local(fa,"Real challenge days","روزهای چالش واقعی")
    AchievementMetric.TASKS->local(fa,"Completed tasks","کارهای تکمیل‌شده")
    AchievementMetric.FOCUS_MINUTES->local(fa,"Focus minutes","دقیقه تمرکز")
    AchievementMetric.HABIT_DAYS->local(fa,"Habit practice days","روزهای فعالیت عادت")
    AchievementMetric.ACTIVE_WEEKS->local(fa,"Active weeks","هفته‌های فعال")
}
private fun tierName(tier:Int,fa:Boolean)=when(tier){
    1->local(fa,"Bronze","برنزی")
    2->local(fa,"Silver","نقره‌ای")
    else->local(fa,"Gold","طلایی")
}
@Composable internal fun AchievementsPanel(fa:Boolean){
    val c=LocalContext.current
    val activity by ActivityRepository.revision.collectAsState()
    val planner by PlannerRepository.revision.collectAsState()
    val focus by FocusRepository.revision.collectAsState()
    val instant=Instant.ofEpochMilli(clockNow(false))
    val day=instant.atZone(AppTime.localZone(instant)).toLocalDate()
    var snapshot by remember{mutableStateOf<AchievementSnapshot?>(null)}
    var failed by remember{mutableStateOf(false)}
    var retry by remember{mutableIntStateOf(0)}
    var expanded by rememberSaveable{mutableStateOf(true)}
    LaunchedEffect(activity,planner,focus,day,retry){
        try{snapshot=AchievementRepository.snapshot(c);failed=false}
        catch(e:CancellationException){throw e}catch(_:Exception){snapshot=null;failed=true}
    }
    if(failed){
        StatusNotice(NoticeKind.ERROR,local(fa,"Progress unavailable","پیشرفت در دسترس نیست"),
            local(fa,"Saved activity was not reset.","سابقه فعالیت بازنشانی نشده است."),local(fa,"Retry","تلاش مجدد"),{retry++})
    }else if(snapshot==null)LinearProgressIndicator(Modifier.fillMaxWidth())
    snapshot?.let{s->
        SettingsGroup(local(fa,"Progress overview","خلاصه مسیر پیشرفت")){
            val l=s.level
            Text(local(fa,"Level ","سطح ")+number(l.level.toLong(),fa),style=MaterialTheme.typography.headlineSmall)
            Text(number(l.xp,fa)+local(fa," XP"," امتیاز"),style=MaterialTheme.typography.titleLarge)
            Text(number((l.next-l.xp).coerceAtLeast(0L),fa)+local(fa," to next level"," تا سطح بعد"),style=MaterialTheme.typography.bodyMedium)
            LinearProgressIndicator(progress={l.ratio},modifier=Modifier.fillMaxWidth())
            Text(number(s.medals.count{it.reached}.toLong(),fa)+" / "+number(s.medals.size.toLong(),fa)+local(fa," medals earned"," مدال کسب‌شده"))
            val rec=s.records
            Text(local(fa,"Active this week: ","فعالیت این هفته: ")+number(rec.weekDays.toLong(),fa)+local(fa," days"," روز"))
            Text(local(fa,"Any three days count; rest days are welcome.","سه روز دلخواه کافی است؛ استراحت هم بخشی از برنامه است."),style=MaterialTheme.typography.bodySmall)
            TextButton(onClick={expanded=!expanded}){
                Text(if(expanded)local(fa,"Hide medals and records","بستن مدال‌ها و رکوردها")else local(fa,"Medals and personal records","مدال‌ها و رکوردهای من"))
            }
            if(expanded){
                if(s.medals.none{it.reached})Text(local(fa,"Your first medal will appear after real activity.","اولین مدال با فعالیت واقعی به دست می‌آید."))
                AchievementMetric.entries.forEach{metric->
                    OutlinedCard(Modifier.fillMaxWidth()){
                        Column(Modifier.padding(12.dp),verticalArrangement=Arrangement.spacedBy(6.dp)){
                            Text(metricName(metric,fa),style=MaterialTheme.typography.titleMedium)
                            s.medals.filter{it.metric==metric}.forEach{m->
                                Text(tierName(m.tier,fa)+" · "+number(m.value.coerceAtMost(m.target),fa)+" / "+number(m.target,fa)+" · "+
                                    (if(m.reached)local(fa,"Earned","کسب‌شده")else local(fa,"In progress","در مسیر")))
                                LinearProgressIndicator(progress={m.ratio},modifier=Modifier.fillMaxWidth())
                            }
                        }
                    }
                }
                SectionHeading(local(fa,"Personal records","رکوردهای شخصی"))
                Text(local(fa,"Active days: ","روزهای فعال: ")+number(rec.activeDays,fa))
                Text(local(fa,"Active weeks: ","هفته‌های فعال: ")+number(rec.activeWeeks.toLong(),fa))
                Text(local(fa,"Current active-week run: ","هفته‌های فعال پیوسته: ")+number(rec.currentRun.toLong(),fa))
                Text(local(fa,"Best active-week run: ","بهترین استمرار هفتگی: ")+number(rec.bestRun.toLong(),fa))
                Text(local(fa,"Most active days in a week: ","بیشترین روز فعال در هفته: ")+number(rec.bestWeekDays.toLong(),fa))
                Text(local(fa,"Most tasks in a day: ","بیشترین کار در یک روز: ")+number(rec.bestDailyTasks,fa))
                Text(local(fa,"Most focus minutes in a day: ","بیشترین دقیقه تمرکز در یک روز: ")+number(rec.bestDailyFocusMinutes,fa))
                Text(local(fa,"Records and medals reflect valid recorded activity. Corrections can change them; no app feature is locked.","رکوردها و مدال‌ها بر پایه فعالیت معتبر ثبت‌شده‌اند. اصلاح سابقه می‌تواند آن‌ها را تغییر دهد؛ هیچ امکانی قفل نمی‌شود."),style=MaterialTheme.typography.bodySmall)
            }
        }
    }
}
