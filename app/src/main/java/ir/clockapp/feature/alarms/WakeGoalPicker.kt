package ir.clockapp.feature.alarms

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import ir.clockapp.engine.calendar.ClockFormat
import ir.clockapp.engine.calendar.ClockDigits
import ir.clockapp.core.designsystem.*
import ir.clockapp.engine.smartwake.*

@Composable internal fun WakeGoalPicker(fa:Boolean,goal:WakeGoal,at:java.time.LocalTime,onGoal:(WakeGoal)->Unit){
    fun digits(s:String)=ClockFormat.digits(s,if(fa)ClockDigits.PERSIAN else ClockDigits.LATIN)
    fun time(minutes:Int)=digits(at.plusMinutes(minutes.toLong()).let{String.format(java.util.Locale.US,"%02d:%02d",it.hour,it.minute)})
    val early=WakeGoals.window(WakeGoal.BY_TARGET)
    val around=WakeGoals.window(WakeGoal.AROUND_TARGET)
    Column(Modifier.selectableGroup(),verticalArrangement=Arrangement.spacedBy(10.dp)){
        GoalChoice(local(fa,"Just once","فقط یک بار"),local(fa,"Rings at ${time(0)}","سر ساعت ${time(0)} زنگ می‌زنه"),goal==WakeGoal.SINGLE,{onGoal(WakeGoal.SINGLE)})
        GoalChoice(local(fa,"Also a bit earlier","از قبلش هم بیدارم کن"),local(fa,"Several rings from ${time(-early.before)} to ${time(0)}","چند زنگ از ${time(-early.before)} تا ${time(0)}؛ بعدش نه"),goal==WakeGoal.BY_TARGET,{onGoal(WakeGoal.BY_TARGET)})
        GoalChoice(local(fa,"Before and after","قبل و بعدش"),local(fa,"Several rings from ${time(-around.before)} to ${time(around.after)}","چند زنگ از ${time(-around.before)} تا ${time(around.after)}"),goal==WakeGoal.AROUND_TARGET,{onGoal(WakeGoal.AROUND_TARGET)})
        GoalChoice(local(fa,"Let me choose","خودم تنظیم می‌کنم"),local(fa,"Number of rings and spacing","تعداد و فاصله‌ی زنگ‌ها"),goal==WakeGoal.CUSTOM,{onGoal(WakeGoal.CUSTOM)})
    }
}
@Composable internal fun WakePresetPicker(fa:Boolean,goal:WakeGoal,current:WakeWindow?,onPreset:(WakePreset)->Unit){
    if(goal!=WakeGoal.BY_TARGET&&goal!=WakeGoal.AROUND_TARGET)return
    val selected=current?.let(WakeGoals::matchingPreset)
    SettingsGroup(local(fa,"How many chances?","چند فرصت بیدارشدن؟")){
        Column(Modifier.selectableGroup(),verticalArrangement=Arrangement.spacedBy(4.dp)){
            WakePreset.entries.forEach{p->
                val w=WakeGoals.window(goal,p)
                val label=when(p){
                    WakePreset.LIGHT->local(fa,"Light","ملایم")
                    WakePreset.BALANCED->local(fa,"Balanced","متعادل")
                    WakePreset.STRONG->local(fa,"More chances","فرصت بیشتر")
                }
                val desc=if(goal==WakeGoal.BY_TARGET)local(fa,"${w.count} rings over ${w.before} min, ending at target","${w.count} زنگ در ${w.before} دقیقه، تا ساعت هدف")
                    else local(fa,"${w.count} rings, ±${w.before} min","${w.count} زنگ، ${w.before} دقیقه قبل و بعد")
                GoalChoice(label,ClockFormat.digits(desc,if(fa)ClockDigits.PERSIAN else ClockDigits.LATIN),selected==p,{onPreset(p)})
            }
        }
        if(selected==null)Text(local(fa,"Custom timing is active; a preset changes timing only.","زمان‌بندی اختصاصی فعال است؛ انتخاب الگو فقط زمان‌بندی را عوض می‌کند."),style=MaterialTheme.typography.bodySmall)
    }
}
@Composable internal fun WakeDraftPreview(fa:Boolean,preview:WakeDraftSchedule.Preview?,enabled:Boolean,valid:Boolean,
    hide:Boolean,onRetryPattern:(()->Unit)?=null){
    SettingsGroup(local(fa,"Upcoming schedule","پیش‌نمایش زمان‌بندی")){
        when{
            !valid->Text(local(fa,"Adjust time or window to see a valid preview.","برای پیش‌نمایش معتبر، زمان یا بازه را اصلاح کن."),color=MaterialTheme.colorScheme.error)
            !enabled->Text(local(fa,"Saved disabled; no alarm is planned.","زنگ غیرفعال ذخیره می‌شود؛ نوبتی برنامه‌ریزی نشده است."))
            preview==null->Text(local(fa,"No future session found in the scheduling search. Review date, pause, exceptions or prayer availability.","جلسه آینده‌ای در محدوده جست‌وجوی زمان‌بندی پیدا نشد؛ تاریخ، توقف، استثناها یا دسترسی به وقت شرعی را بررسی کن."),color=MaterialTheme.colorScheme.error)
            else->{
                val slots=preview.slots
                Text(local(fa,"Wake-up target · ","ساعت هدف بیداری · ")+displayAt(preview.center,fa),style=MaterialTheme.typography.titleMedium)
                if(!hide && (slots.size>1 || slots.first().at!=preview.center)){
                    Text(local(fa,"First ring · ","اولین زنگ · ")+displayAt(slots.first().at,fa))
                    if(slots.size>1)Text(local(fa,"Last ring · ","آخرین زنگ · ")+displayAt(slots.last().at,fa))
                }
                if(slots.size>1)Text(alarmDigits(local(fa,"${slots.size} upcoming rings","${slots.size} نوبت آینده"),fa))
                if(preview.elapsedCount>0)Text(alarmDigits(local(fa,"Past rings excluded · ${preview.elapsedCount}","نوبت‌های گذشته و حذف‌شده از پیش‌نمایش · ${preview.elapsedCount}"),fa))
                if(hide)Text(local(fa,"Secondary times are hidden.","زمان نوبت‌های فرعی پنهان است."),style=MaterialTheme.typography.bodySmall)
                else if(slots.size>1)DetailPage(local(fa,"All planned times","همه زمان‌های پیشنهادی")){
                    preview.slots.forEachIndexed{index,slot->
                        Row(Modifier.fillMaxWidth().padding(vertical=4.dp),horizontalArrangement=Arrangement.spacedBy(12.dp)){
                            Text(ClockFormat.digits((index+1).toString(),if(fa)ClockDigits.PERSIAN else ClockDigits.LATIN),style=MaterialTheme.typography.labelLarge,color=MaterialTheme.colorScheme.primary)
                            Text(displayAt(slot.at,fa),Modifier.weight(1f),style=MaterialTheme.typography.titleMedium)
                            if(slot.offset==0)Text(local(fa,"Target","هدف"),color=MaterialTheme.colorScheme.primary)
                        }
                    }
                }
                Text(local(fa,"Calculated draft, not proof of Android delivery. Existing consumed slots, snoozes and later daily patterns may differ.","پیش‌نمایش محاسباتی است، نه تأیید اجرای اندروید. نوبت‌های مصرف‌شده، تعویق‌ها و الگوی روزهای بعد ممکن است متفاوت باشند."),style=MaterialTheme.typography.bodySmall)
                if(onRetryPattern!=null)TextButton(onClick=onRetryPattern){Text(local(fa,"Generate another pattern","الگوی زمانی دیگر"))}
            }
        }
    }
}
