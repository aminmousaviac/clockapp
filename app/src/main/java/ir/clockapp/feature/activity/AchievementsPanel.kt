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
@Composable internal fun AchievementsPanel(fa:Boolean,section:Int,select:(Int)->Unit){
    val c=LocalContext.current
    val activity by ActivityRepository.revision.collectAsState()
    val planner by PlannerRepository.revision.collectAsState()
    val focus by FocusRepository.revision.collectAsState()
    val instant=Instant.ofEpochMilli(clockNow(false))
    val day=instant.atZone(AppTime.localZone(instant)).toLocalDate()
    var snapshot by remember{mutableStateOf<AchievementSnapshot?>(null)}
    var failed by remember{mutableStateOf(false)}
    var retry by remember{mutableIntStateOf(0)}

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
            if(section==0)ActionPair(local(fa,"View medals","دیدن مدال‌ها"),{select(1)},local(fa,"Personal records","رکوردهای شخصی"),{select(3)})
            if(section==1)MedalCollection(fa,s.medals)
            if(section==3){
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

internal enum class MedalFilter {
    ALL, EARNED, IN_PROGRESS;
    fun select(medals:List<Medal>)=when(this){
        ALL->medals
        EARNED->medals.filter{it.reached}
        IN_PROGRESS->medals.filterNot{it.reached}
    }
}
@Composable private fun MedalCollection(fa:Boolean,medals:List<Medal>){
    var filter by rememberSaveable{mutableIntStateOf(0)}
    var selected by rememberSaveable{mutableStateOf<String?>(null)}
    val filtered=MedalFilter.entries[filter].select(medals)
    ScrollableTabRow(selectedTabIndex=filter,edgePadding=0.dp){
        listOf(local(fa,"All","همه"),local(fa,"Earned","کسب‌شده"),local(fa,"In progress","در مسیر")).forEachIndexed{i,label->
            Tab(filter==i,{filter=i},text={Text(label+" · "+number(MedalFilter.entries[i].select(medals).size.toLong(),fa))})
        }
    }
    if(filtered.isEmpty())Text(local(fa,"No medals in this group yet.","هنوز مدالی در این گروه نیست."))
    BoxWithConstraints(Modifier.fillMaxWidth()){
        val columns=(maxWidth.value/(150*androidx.compose.ui.platform.LocalDensity.current.fontScale)).toInt().coerceIn(1,3)
        Column(verticalArrangement=Arrangement.spacedBy(10.dp)){
            filtered.chunked(columns).forEach{items->
                Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
                    items.forEach{m->
                        OutlinedCard(onClick={selected=m.id},modifier=Modifier.weight(1f)){
                            Column(Modifier.padding(12.dp),verticalArrangement=Arrangement.spacedBy(6.dp)){
                                MedalView(m,fa)
                            }
                        }
                    }
                    repeat(columns-items.size){Spacer(Modifier.weight(1f))}
                }
            }
        }
    }
    medals.firstOrNull{it.id==selected}?.let{m->
        FullPage(metricName(m.metric,fa),fa,{selected=null}){
            ScrollActionPage(Modifier.weight(1f),actions={}){
                MedalView(m,fa)
                Text(when(m.metric){
                    AchievementMetric.WAKE_DAYS->local(fa,"Confirm waking within five minutes of the target.","بیداری را در فاصلهٔ پنج دقیقه از زمان هدف تأیید کن.")
                    AchievementMetric.CHALLENGE_DAYS->local(fa,"Complete challenges during real alarms. Practice does not count.","چالش زنگ واقعی را انجام بده. تمرین شمرده نمی‌شود.")
                    AchievementMetric.TASKS->local(fa,"Complete tasks in Plans.","کارهای بخش برنامه‌ها را تکمیل کن.")
                    AchievementMetric.FOCUS_MINUTES->local(fa,"Record time in Focus sessions.","زمان تمرکز را در جلسه‌های تمرکز ثبت کن.")
                    AchievementMetric.HABIT_DAYS->local(fa,"Log habit activity on distinct days.","فعالیت عادت را در روزهای مختلف ثبت کن.")
                    AchievementMetric.ACTIVE_WEEKS->local(fa,"Record activity on three different days in a week.","در سه روز متفاوت هفته فعالیت ثبت کن.")
                })
                Text(local(fa,"Corrections to recorded activity can change this result.","اصلاح سوابق فعالیت می‌تواند این نتیجه را تغییر دهد."))
            }
        }
    }
}
@Composable private fun MedalView(m:Medal,fa:Boolean){
    val ink=MaterialTheme.colorScheme.onPrimaryContainer
    val fill=MaterialTheme.colorScheme.primaryContainer
    val edge=if(m.reached)MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
    Box(Modifier.fillMaxWidth(),contentAlignment=androidx.compose.ui.Alignment.Center){
        androidx.compose.foundation.Canvas(Modifier.size(76.dp)){
            val u=size.minDimension/80f
            drawCircle(fill,34*u)
            drawCircle(edge,34*u,style=androidx.compose.ui.graphics.drawscope.Stroke(3*u))
            repeat(m.tier){drawCircle(ink,2*u,androidx.compose.ui.geometry.Offset((40+7*(it-(m.tier-1)/2f))*u,64*u))}
        }
        Text(listOf("☀","◆","✓","◷","✿","★")[m.metric.ordinal],color=ink,style=MaterialTheme.typography.headlineSmall)
    }
    Text(metricName(m.metric,fa),style=MaterialTheme.typography.titleMedium)
    Text(tierName(m.tier,fa)+" · "+if(m.reached)local(fa,"Earned","کسب‌شده")else local(fa,"In progress","در مسیر"))
    Text(number(m.value,fa)+" / "+number(m.target,fa))
    LinearProgressIndicator(progress={m.ratio},modifier=Modifier.fillMaxWidth())
}
