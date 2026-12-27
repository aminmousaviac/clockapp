package ir.clockapp.feature.alarms

import ir.clockapp.feature.challenges.ChallengeLevels
import ir.clockapp.feature.challenges.ChallengeLevelPicker
import ir.clockapp.feature.onboarding.spotlightAnchor
import ir.clockapp.feature.onboarding.ContextHint
import ir.clockapp.core.navigation.SpotlightStep

import ir.clockapp.core.time.AppTime


import android.app.TimePickerDialog
import android.app.DatePickerDialog
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Info
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import ir.clockapp.core.designsystem.*
import ir.clockapp.engine.calendar.ClockFormat
import ir.clockapp.engine.calendar.ClockDigits
import ir.clockapp.engine.alarm.*
import ir.clockapp.engine.challenge.*
import ir.clockapp.engine.smartwake.*
import ir.clockapp.engine.prayer.*
import ir.clockapp.engine.music.MusicStore
import ir.clockapp.feature.challenges.ChallengeSettings
import ir.clockapp.feature.challenges.ChallengeConfigSaver
import ir.clockapp.feature.ring.RingAppearanceEditor
import ir.clockapp.engine.ring.RingAppearanceStore
import ir.clockapp.engine.ring.RingGreeting
import ir.clockapp.feature.ring.GreetingControls
import ir.clockapp.feature.ring.RingPreview
import ir.clockapp.feature.challenges.AlarmReadinessPanel
import ir.clockapp.feature.challenges.PracticeContent
import ir.clockapp.feature.challenges.ChallengeFullPage
import ir.clockapp.feature.music.ChoiceMenu
import java.time.*
import java.time.format.DateTimeFormatter
import java.util.UUID
import java.util.Locale
import kotlin.math.roundToInt
import kotlin.random.Random

internal fun freshId()=UUID.randomUUID().toString()
internal fun plainWindow()=WakeWindow(before=0,after=0,count=1)
internal fun alarmTime(a:AlarmSpec)=String.format(Locale.ROOT,"%02d:%02d",a.hour,a.minute)
internal fun repeatLabel(days:Int,fa:Boolean):String=when(days){
    0->local(fa,"Once","یک‌بار")
    127->local(fa,"Every day","هر روز")
    else->ir.clockapp.engine.calendar.WeekdayOrder.selected(days,fa).joinToString(" · "){it.full}
}
internal fun legacyDefinition(c:android.content.Context,a:AlarmSpec)=WakeProfile("legacy-"+a.id,
    AlarmEngine.label(c,a.id).ifBlank{"Alarm"},alarm=a.copy(id=0,nextAt=0,snoozeAt=0),
    window=plainWindow(),playlistId=MusicStore.alarmPlaylist(c,a.id),groupId=null,legacyAlarmId=a.id)
internal fun challengeFor(c:android.content.Context,p:WakeProfile)=if(p.legacyAlarmId!=null&&AlarmEngine.profiles(c).none{it.id==p.id})
    ChallengeStore.config(c,"a_${p.legacyAlarmId}")else ChallengeStore.config(c,"p_${p.id}")
internal fun alarmDigits(value:String,fa:Boolean)=ClockFormat.digits(value,if(fa)ClockDigits.PERSIAN else ClockDigits.LATIN)
internal fun displayAt(at:Long,fa:Boolean)=alarmDigits(Instant.ofEpochMilli(at).atZone(AppTime.localZone(Instant.ofEpochMilli(at)))
    .format(DateTimeFormatter.ofPattern("EEE, HH:mm",if(fa)Locale.forLanguageTag("fa")else Locale.ENGLISH)),fa)

@Composable fun AlarmScreen(fa:Boolean,exact:Boolean,notificationReady:Boolean,fullScreenReady:Boolean,onProfiles:()->Unit,onPermissions:()->Unit,
    openNew:Boolean=false,onEntryConsumed:()->Unit={},onChallenges:(()->Unit)?=null){
    val c=LocalContext.current
    val revision by AlarmEngine.revision.collectAsState()
    var retry by remember{mutableIntStateOf(0)}
    val loaded=remember(revision,retry){runCatching{AlarmEngine.state(c) to AlarmEngine.profiles(c)}}
    val pair=loaded.getOrNull()
    if(pair==null){
        NeoPanel(Modifier.fillMaxWidth()){
            Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){
                Text(local(fa,"Alarm data needs attention","اطلاعات زنگ نیاز به بررسی دارد"),color=MaterialTheme.colorScheme.error,style=MaterialTheme.typography.titleMedium)
                Text(local(fa,"Saved data was not reset. Alarm scheduling cannot be guaranteed until recovery succeeds. Use another alarm meanwhile.","اطلاعات ذخیره‌شده بازنشانی نشده است. تا بازیابی موفق، اجرای زنگ قابل تضمین نیست؛ فعلاً از یک زنگ دیگر استفاده کن."))
                NeoButton(onClick={retry++}){Text(local(fa,"Retry recovery","تلاش مجدد برای بازیابی"))}
                TextButton(onClick=onPermissions){Text(local(fa,"Alarm health and permissions","سلامت و مجوزهای زنگ"))}
            }
        }
        return
    }
    val (state,defs)=pair
    val legacy=state.alarms.filter{!it.test&&it.timerDurationMs==0L&&it.profileId==null&&defs.none{p->p.legacyAlarmId==it.id}}
    val all=defs+legacy.map{legacyDefinition(c,it)}
    var editId by rememberSaveable{mutableStateOf<String?>(null)}
    var newId by rememberSaveable{mutableStateOf<String?>(null)}
    var feedback by rememberSaveable{mutableStateOf("")}
    var management by rememberSaveable{mutableStateOf(false)}
    var forecast by rememberSaveable{mutableStateOf(false)}
    var countdownId by rememberSaveable{mutableStateOf<String?>(null)}
    var delete by remember{mutableStateOf<WakeProfile?>(null)}
    var nextEdit by remember{mutableStateOf<Pair<WakeProfile,LocalDate>?>(null)}
    LaunchedEffect(openNew){
        if(openNew){
            if(editId==null&&newId==null)newId=freshId()
            onEntryConsumed()
        }
    }
    val newDraft=remember(newId,fa){newId?.let{WakeProfile(it,local(fa,"Alarm","زنگ"),alarm=AlarmSpec(),window=plainWindow(),groupId=null)}}
    val draft=editId?.let{id->all.firstOrNull{it.id==id}}?:newDraft
    if(draft!=null){
        key(draft.id){
            LaunchedEffect(draft.id){feedback=""}
            DefinitionEditor(fa,draft,challengeFor(c,draft),ChallengeStore.config(c,"check_p_${draft.id}"),
                onCancel={editId=null;newId=null},onSave={p,ch,ck->
                    runCatching{AlarmEngine.saveProfile(c,p,ch,ck,rearmOnce=p.alarm.enabled&&draft.alarm.days==0&&draft.onceDate!=null&&!AlarmEngine.isDefinitionEnabled(c,draft))}.onSuccess{
                        feedback=if(it)local(fa,"Saved","ذخیره شد")else local(fa,"Alarm saved, but scheduling needs attention.","زنگ ذخیره شد، اما زمان‌بندی نیاز به بررسی دارد.")
                        if(it&&p.alarm.enabled)countdownId=p.id
                        editId=null;newId=null
                    }.onFailure{feedback=local(fa,"Could not save the alarm. Try again.","زنگ ذخیره نشد. دوباره تلاش کن.")}
                },isNew=newId!=null,saveError=feedback)
        }
        return
    }
    if(management||forecast){
        ChallengeFullPage(if(forecast)local(fa,"Upcoming schedule","برنامه آینده")else local(fa,"Manage alarms","مدیریت زنگ‌ها"),fa,{management=false;forecast=false}){
            ScrollActionPage(Modifier.weight(1f).fillMaxWidth(),actions={}){
                if(forecast)ScheduleOverview(fa,all,initiallyExpanded=true){forecast=false;editId=it}
                else BulkScheduleActions(fa,defs,initiallyOpen=true){feedback=it;management=false}
            }
        }
        return
    }
    if(!exact||!notificationReady||!fullScreenReady)NeoCard(onClick=onPermissions,modifier=Modifier.fillMaxWidth()){
        Column(Modifier.padding(12.dp)){Text(local(fa,"Alarm permissions need attention","مجوزهای زنگ نیاز به بررسی دارند"),color=MaterialTheme.colorScheme.error)
            Text(local(fa,"Check exact alarm and lock-screen permissions","بررسی زنگ دقیق و نمایش صفحه قفل"))}
    }
    val now=ir.clockapp.feature.clock.clockNow(false)
    val overview=ir.clockapp.feature.today.TodayPolicy.alarms(state,defs.filter{it.window.hideSecondary}.map{it.id}.toSet(),now)
    val next=overview.next?.let{it.alarm to it.at}
    if(overview.earlierHidden)Text(local(fa,"A hidden ring may sound earlier.","ممکن است نوبت پنهان زودتر اجرا شود."))
    if(next!=null){
        val owner=all.firstOrNull{it.id==next.first.profileId||it.legacyAlarmId==next.first.id}
        NeoCard(Modifier.fillMaxWidth(),color=MaterialTheme.colorScheme.secondaryContainer,onClick={if(owner!=null){val date=next.first.session?.substringAfterLast('/')?.let{runCatching{LocalDate.parse(it)}.getOrNull()};if(date!=null&&owner.alarm.days!=0&&next.first.checkIndex==0)nextEdit=owner to date else editId=owner.id}}){
            Column(Modifier.padding(20.dp)){
                Text(local(fa,"Next alarm","زنگ بعدی"),style=MaterialTheme.typography.labelLarge,color=MaterialTheme.colorScheme.primary)
                Text(overview.next?.label(fa).orEmpty(),color=MaterialTheme.colorScheme.onSurfaceVariant)
                Text(displayAt(next.second,fa),style=MaterialTheme.typography.displaySmall)
                Text(owner?.title.orEmpty(),color=MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
    NeoButton(onClick={newId=freshId()},modifier=Modifier.fillMaxWidth().heightIn(min=52.dp).spotlightAnchor(SpotlightStep.SMART)){Text(local(fa,"+ Add alarm","+ افزودن زنگ"))}
    if(feedback.isNotBlank())Text(feedback)
    if(next==null&&!overview.earlierHidden)StatusNotice(NoticeKind.INFO,local(fa,"No upcoming alarm","زنگ آینده‌ای نیست"),local(fa,"Add or enable an alarm to schedule your next wake-up.","برای بیدارباش بعدی زنگی بساز یا فعال کن."))
    if(all.isEmpty())Text(local(fa,"No alarms yet. Add one for a single time or several chances to wake.","هنوز زنگی تنظیم نشده است. یک زنگ معمولی یا چند فرصت بیدارشدن بساز."),color=MaterialTheme.colorScheme.onSurfaceVariant)
    else Text(local(fa,"My alarms","زنگ‌های من"),style=MaterialTheme.typography.titleMedium)
    all.sortedBy{it.alarm.hour*60+it.alarm.minute}.forEach{p->key(p.id){
        val old=legacy.firstOrNull{it.id==p.legacyAlarmId}
        val enabled=old?.let{it.enabled||it.snoozeAt>0}?:AlarmEngine.isDefinitionEnabled(c,p)
        AlarmDefinitionCard(fa,p,enabled,{editId=p.id},{value->
            runCatching{
                if(old!=null)AlarmEngine.save(c,old.copy(enabled=value),AlarmEngine.label(c,old.id))
                else AlarmEngine.saveProfile(c,p.copy(alarm=p.alarm.copy(enabled=value)),rearmOnce=value)
            }.onSuccess{feedback=if(it)local(fa,"Saved","ذخیره شد")else local(fa,"Scheduling failed","زمان‌بندی ناموفق");if(it&&value)countdownId=p.id}.onFailure{feedback=local(fa,"Could not change alarm","تغییر زنگ ناموفق")}
        },{delete=p}){closeMenu->
            DropdownMenuItem(text={Text(local(fa,"Duplicate","کپی زنگ"))},onClick={
                closeMenu()
                runCatching{AlarmEngine.duplicateProfile(c,p,p.title+local(fa," copy"," کپی"))}
                    .onSuccess{feedback=local(fa,"Disabled copy saved","کپی غیرفعال ذخیره شد")}.onFailure{feedback=local(fa,"Copy failed","کپی ناموفق")}
            })
            if(p.alarm.days!=0&&p.alarm.enabled&&p in defs){
                val tomorrow=LocalDate.now(p.scheduleZone(AppTime.localZone())).plusDays(1)
                val skipped=p.exceptions.any{it.date==tomorrow&&it.skip}
                val hasOtherOverride=p.exceptions.any{it.date==tomorrow&&!it.skip}
                DropdownMenuItem(text={Text(if(skipped)local(fa,"Undo tomorrow skip","لغو رد فردا")else local(fa,"Skip tomorrow","فردا زنگ نزن"))},enabled=!hasOtherOverride,onClick={
                    closeMenu()
                    val exceptions=p.exceptions.filterNot{it.date==tomorrow}
                    runCatching{AlarmEngine.saveProfile(c,p.copy(exceptions=if(skipped)exceptions else exceptions+WakeOverride(tomorrow,true)))}
                        .onSuccess{feedback=if(it)local(fa,"Tomorrow updated","برنامه فردا تغییر کرد")else local(fa,"Check scheduling","زمان‌بندی را بررسی کن")}.onFailure{feedback=local(fa,"Unable to save","ذخیره ناموفق")}
                })
            }
        }
    }}
    DisclosureSection(local(fa,"Alarm tools","ابزارهای زنگ"),local(fa,"Profiles, forecast, bulk edit, health","پروفایل، برنامه آینده، ویرایش گروهی، سلامت")){
    DestinationCard(local(fa,"Profiles","پروفایل‌ها"),local(fa,"Group alarm schedules","گروه‌بندی برنامه‌های زنگ"),Icons.Default.Settings,onClick=onProfiles)
    if(onChallenges!=null)DestinationCard(local(fa,"Wake-up challenges","چالش‌های بیدارباش"),local(fa,"Practice and manage QR codes","تمرین و مدیریت کدهای QR"),Icons.Default.Settings,onClick=onChallenges)
    DestinationCard(local(fa,"Upcoming schedule & conflicts","برنامه آینده و تداخل"),local(fa,"Review the next 7, 14 or 30 days","بررسی ۷، ۱۴ یا ۳۰ روز آینده"),Icons.Default.DateRange){forecast=true}
    DestinationCard(local(fa,"Manage several alarms","مدیریت گروهی زنگ‌ها"),local(fa,"Enable, pause or shift selected alarms","فعال‌سازی، توقف یا جابه‌جایی زنگ‌های انتخابی"),Icons.Default.Settings){management=true}
    DestinationCard(local(fa,"Alarm health","سلامت زنگ"),local(fa,"Permissions and test alarm","مجوزها و زنگ آزمایشی"),Icons.Default.Info,onClick=onPermissions)
    }
    countdownId?.let{id->WakeCountdownNotice(fa,id,onDismiss={countdownId=null},onEdit={countdownId=null;editId=id})}
    nextEdit?.let{(p,date)->AlertDialog(onDismissRequest={nextEdit=null},title={Text(local(fa,"Edit next alarm","ویرایش زنگ بعدی"))},text={Text(date.toString())},
        confirmButton={TextButton(onClick={
            nextEdit=null
            TimePickerDialog(c,{_,h,m->
                runCatching{AlarmEngine.saveProfile(c,p.copy(exceptions=p.exceptions.filterNot{it.date==date}+WakeOverride(date,false,h,m)))}
                    .onSuccess{feedback=if(it)local(fa,"Next occurrence updated","فقط نوبت بعد تغییر کرد")else local(fa,"Scheduling failed","زمان‌بندی ناموفق");if(it&&p.alarm.enabled)countdownId=p.id}
                    .onFailure{feedback=local(fa,"Unable to save","ذخیره ناموفق")}
            },p.exceptions.firstOrNull{it.date==date}?.hour?:p.alarm.hour,p.exceptions.firstOrNull{it.date==date}?.minute?:p.alarm.minute,true).show()
        }){Text(local(fa,"Only this date","فقط همین تاریخ"))}},
        dismissButton={TextButton(onClick={nextEdit=null;editId=p.id}){Text(local(fa,"Edit repeating schedule","ویرایش کل برنامه"))}})}
    delete?.let{p->AlertDialog(onDismissRequest={delete=null},title={Text(local(fa,"Delete alarm?","زنگ حذف شود؟"))},text={Text(p.title)},
        confirmButton={TextButton(onClick={
            runCatching{if(defs.any{it.id==p.id})AlarmEngine.deleteProfile(c,p.id)else p.legacyAlarmId?.let{AlarmEngine.delete(c,it)}}
                .onFailure{feedback=local(fa,"Delete failed","حذف ناموفق")}
            delete=null
        }){Text(local(fa,"Delete","حذف"))}},dismissButton={TextButton(onClick={delete=null}){Text(local(fa,"Cancel","انصراف"))}})}
}

@Composable internal fun AlarmDefinitionCard(fa:Boolean,p:WakeProfile,enabled:Boolean,onEdit:()->Unit,onToggle:(Boolean)->Unit,onDelete:()->Unit,
    extraActions:@Composable (() -> Unit)->Unit={}){
    var menu by rememberSaveable(p.id){mutableStateOf(false)}
    val locked=ir.clockapp.engine.alarm.WakeGuard.locked(androidx.compose.ui.platform.LocalContext.current,p.id)
    NeoCard(Modifier.fillMaxWidth(),color=if(enabled)MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surface,onClick=onEdit){
        Column(Modifier.padding(ClockSpacing.medium),verticalArrangement=Arrangement.spacedBy(4.dp)){
            Row(verticalAlignment=Alignment.CenterVertically){
                Column(Modifier.weight(1f)){
                    Text(alarmDigits(p.prayerRule?.let{PrayerLabels.name(it.event,fa)+" "+(if(it.offsetMinutes>0)"+"else"")+it.offsetMinutes+local(fa," min"," دقیقه")}?:alarmTime(p.alarm),fa),
                        style=if(p.prayerRule==null)MaterialTheme.typography.displaySmall else MaterialTheme.typography.titleLarge,
                        color=if(enabled)MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(p.title,style=MaterialTheme.typography.titleMedium)
                    Text(alarmDigits(repeatLabel(p.alarm.days,fa)+(if(p.dateLocked)"، "+p.onceDate else ""),fa),style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(if(enabled)local(fa,"Enabled","فعال")else local(fa,"Disabled","غیرفعال"),style=MaterialTheme.typography.labelMedium,
                        color=if(enabled)MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant)
                    if(locked)Text(local(fa,"Locked until the challenge is done","قفل تا انجام چالش"),color=MaterialTheme.colorScheme.error,style=MaterialTheme.typography.labelLarge)
                if(p.groupId!=null)Text(p.groupName,color=MaterialTheme.colorScheme.primary,style=MaterialTheme.typography.labelMedium)
                }
                Switch(enabled,onToggle,enabled=!locked,modifier=Modifier.semantics{contentDescription=local(fa,"Enable "+p.title,"فعال بودن "+p.title)})
                Box{
                    IconButton(onClick={menu=true}){Icon(Icons.Default.MoreVert,tint=MaterialTheme.colorScheme.onSurfaceVariant,contentDescription=local(fa,"Alarm actions","گزینه‌های زنگ"))}
                    DropdownMenu(expanded=menu,onDismissRequest={menu=false}){
                        DropdownMenuItem(text={Text(local(fa,"Edit","ویرایش"))},onClick={menu=false;onEdit()})
                        extraActions{menu=false}
                        DropdownMenuItem(text={Text(local(fa,"Delete","حذف"),color=MaterialTheme.colorScheme.error)},onClick={menu=false;onDelete()})
                    }
                }
            }
            if(p.window.count>1)Text(alarmDigits(local(fa,"Smart wake-up: ${p.window.count} alarms","بیدارباش هوشمند: ${p.window.count} زنگ"),fa),color=MaterialTheme.colorScheme.primary,style=MaterialTheme.typography.bodySmall)
            if(p.checks.count>0)Text(alarmDigits(local(fa,"Wake checks: ${p.checks.count}","بررسی بیداری: ${p.checks.count}"),fa),style=MaterialTheme.typography.bodySmall)
            if(p.holidayRule.behavior!=HolidayBehavior.NORMAL)Text(local(fa,"Holiday rule active","برنامه ویژه تعطیلات"),style=MaterialTheme.typography.bodySmall)
            p.pausedUntil?.let{Text(local(fa,"Paused through ","توقف تا پایان ")+it,style=MaterialTheme.typography.bodySmall)}
        }
    }
}
@Composable internal fun DefinitionEditor(fa:Boolean,initial:WakeProfile,initialChallenge:ChallengeConfig,initialCheck:ChallengeConfig,
    onCancel:()->Unit,onSave:(WakeProfile,ChallengeConfig,ChallengeConfig)->Unit,fixedDate:LocalDate?=null,isNew:Boolean=false,saveError:String=""){
    val c=LocalContext.current
    var name by rememberSaveable(initial.id){mutableStateOf(initial.title)}
    var group by rememberSaveable(initial.id){mutableStateOf(initial.groupId)}
    val groups=remember{AlarmEngine.profiles(c).filter{it.groupId!=null}.distinctBy{it.groupId}}
    var hour by rememberSaveable(initial.id){mutableIntStateOf(initial.alarm.hour)}
    var minute by rememberSaveable(initial.id){mutableIntStateOf(initial.alarm.minute)}
    var dateChoice by rememberSaveable(initial.id){mutableStateOf((fixedDate?:initial.onceDate?.takeIf{initial.dateLocked})?.toString())}
    val selectedFixedDate=dateChoice?.let(LocalDate::parse)
    var holidayRaw by rememberSaveable(initial.id){mutableStateOf(WakeScheduleCodec.holiday(initial.holidayRule).toString())}
    var prayerRaw by rememberSaveable(initial.id){mutableStateOf(initial.prayerRule?.let(WakeScheduleCodec::prayer)?.toString())}
    val holiday=remember(holidayRaw){WakeScheduleCodec.holiday(org.json.JSONObject(holidayRaw))}
    val prayer=remember(prayerRaw){WakeScheduleCodec.prayer(prayerRaw?.let{org.json.JSONObject(it)})}
    var days by rememberSaveable(initial.id){mutableIntStateOf(if(selectedFixedDate!=null)0 else initial.alarm.days)}
    var enabled by rememberSaveable(initial.id){mutableStateOf(if(fixedDate==null&&initial.alarm.days==0&&initial.onceDate!=null)AlarmEngine.isDefinitionEnabled(c,initial)else initial.alarm.enabled)}
    var smart by rememberSaveable(initial.id){mutableStateOf(initial.window.count>1)}
    var before by rememberSaveable(initial.id){mutableIntStateOf(if(initial.window.count>1)initial.window.before else 15)}
    var after by rememberSaveable(initial.id){mutableIntStateOf(if(initial.window.count>1)initial.window.after else 15)}
    var count by rememberSaveable(initial.id){mutableIntStateOf(if(initial.window.count>1)initial.window.count else 7)}
    var min by rememberSaveable(initial.id){mutableIntStateOf(initial.window.minGap)}
    var max by rememberSaveable(initial.id){mutableIntStateOf(initial.window.maxGap)}
    var manual by rememberSaveable(initial.id){mutableStateOf(initial.window.manualBefore!=null)}
    var split by rememberSaveable(initial.id){mutableIntStateOf(initial.window.manualBefore?:3)}
    var vary by rememberSaveable(initial.id){mutableStateOf(initial.window.varyDaily)}
    var hide by rememberSaveable(initial.id){mutableStateOf(initial.window.hideSecondary)}
    var seed by rememberSaveable(initial.id){mutableIntStateOf(initial.seed)}
    var skips by rememberSaveable(initial.id){mutableIntStateOf(initial.skipLimit)}
    var detail by rememberSaveable(initial.id){mutableStateOf("")}
    var ringAppearance by rememberSaveable{mutableStateOf(false)}
    var checksOn by rememberSaveable(initial.id){mutableStateOf(initial.checks.count>0)}
    var checks by rememberSaveable(initial.id){mutableIntStateOf(initial.checks.count.coerceAtLeast(1))}
    var delay by rememberSaveable(initial.id){mutableIntStateOf(initial.checks.delayMinutes)}
    var response by rememberSaveable(initial.id){mutableIntStateOf(initial.checks.responseSeconds)}
    var volume by rememberSaveable(initial.id){mutableIntStateOf(initial.alarm.volume)}
    var ramp by rememberSaveable(initial.id){mutableIntStateOf(initial.alarm.rampSeconds)}
    var vibrate by rememberSaveable(initial.id){mutableStateOf(initial.alarm.vibrate)}
    var snooze by rememberSaveable(initial.id){mutableIntStateOf(initial.alarm.snoozeMinutes)}
    var timeout by rememberSaveable(initial.id){mutableIntStateOf(initial.alarm.timeoutMinutes)}
    var builtIn by rememberSaveable(initial.id){mutableStateOf(initial.alarm.builtInTone)}
    var playlist by rememberSaveable(initial.id){mutableStateOf(initial.playlistId)}
    var challenge by rememberSaveable(initial.id,stateSaver=ChallengeConfigSaver){mutableStateOf(initialChallenge)}
    var checkChallenge by rememberSaveable(initial.id,stateSaver=ChallengeConfigSaver){mutableStateOf(initialCheck)}
    var pauseRaw by rememberSaveable(initial.id){mutableStateOf(initial.pausedUntil?.toString())}
    val pause=pauseRaw?.let(LocalDate::parse)
    var exceptionRaw by rememberSaveable(initial.id){mutableStateOf(encodeDraftExceptions(initial.exceptions))}
    val exceptions=remember(exceptionRaw){decodeDraftExceptions(exceptionRaw)}
    fun setExceptions(items:List<WakeOverride>){exceptionRaw=encodeDraftExceptions(items)}
    var exceptionDate by remember{mutableStateOf<LocalDate?>(null)}
    val musicRev by MusicStore.revision.collectAsState()
    val lists=remember(musicRev){MusicStore.playlists(c)}
    var simpleChanged by rememberSaveable(initial.id){mutableStateOf(false)}
    val window=if(!smart){if(!simpleChanged&&initial.window.count==1)initial.window else plainWindow()}
        else runCatching{WakeWindow(before,after,count,min,max,if(manual)split else null,vary,hide)}.getOrNull()
    val goal=window?.let(WakeGoals::goal)?:WakeGoal.CUSTOM
    fun applyWindow(w:WakeWindow){
        simpleChanged=true;smart=w.count>1;before=w.before;after=w.after
        count=w.count.coerceAtLeast(2);min=w.minGap;max=w.maxGap
        manual=w.manualBefore!=null;split=w.manualBefore?:0;vary=w.varyDaily;hide=w.hideSecondary
    }
    val plan=window?.let{WakePlanner.plan(it,Random(seed.toLong()))}
    val tick=ir.clockapp.feature.clock.clockNow(false)
    var previewRefresh by remember{mutableLongStateOf(0L)}
    val now=maxOf(tick,previewRefresh)
    val existing=remember(initial.id){AlarmEngine.profiles(c).firstOrNull{it.id==initial.id}}
    var reviewError by rememberSaveable(initial.id){mutableStateOf(false)}
    var greetingRaw by rememberSaveable(initial.id){mutableStateOf(initial.greeting?.let(RingAppearanceStore::encodeGreeting)?.toString())}
    val greeting=remember(greetingRaw){greetingRaw?.let{RingAppearanceStore.decodeGreeting(org.json.JSONObject(it))}}
    var visualPreview by rememberSaveable{mutableStateOf(false)}
    var practice by rememberSaveable{mutableIntStateOf(0)}
    var readinessWarning by remember{mutableStateOf<List<String>>(emptyList())}
    var discard by rememberSaveable{mutableStateOf(false)}
    val scroll=rememberScrollState()
    val valid=plan!=null&&(selectedFixedDate==null||!enabled||selectedFixedDate.atTime(hour,minute).atZone(AppTime.localZone(selectedFixedDate.year)).toInstant().toEpochMilli()>now)
    fun draftProfile():WakeProfile{
        val owner=groups.firstOrNull{it.groupId==group}
        return initial.copy(title=alarmDraftName(name,fa),groupId=group,groupName=owner?.groupName?:initial.groupName,icon=owner?.icon?:initial.icon,color=owner?.color?:initial.color,alarm=initial.alarm.copy(hour=hour,minute=minute,days=days,enabled=enabled,
            volume=volume,rampSeconds=ramp,vibrate=vibrate,snoozeMinutes=snooze,timeoutMinutes=timeout,builtInTone=builtIn),
            window=window!!,checks=WakeCheckConfig(if(checksOn)checks else 0,delay,response),playlistId=playlist,
            pausedUntil=pause,exceptions=exceptions,seed=seed,skipLimit=skips,onceDate=selectedFixedDate?:initial.onceDate?.takeUnless{initial.dateLocked},dateLocked=selectedFixedDate!=null,holidayRule=if(days==0)HolidayRule()else holiday,prayerRule=prayer.takeIf{days!=0},greeting=greeting)
    }
    fun previewAt(at:Long):WakeDraftSchedule.Preview?{
        if(window==null)return null
        return runCatching{
            val p=draftProfile()
            val rearm=p.alarm.enabled&&initial.alarm.days==0&&initial.onceDate!=null&&!AlarmEngine.isDefinitionEnabled(c,initial)
            val prepared=WakeDraftSchedule.prepare(p,existing,at,AppTime.localZone(),{year->AppTime.localZone(year)},
                rearm,selectedFixedDate){"draft-preview"}
            val closed=AlarmEngine.state(c).closedSessions
            WakeDraftSchedule.next(prepared,at,AppTime.localZone()){session->
                session in closed||WakeStore.closed(c,session)
            }
        }.getOrNull()
    }
    val candidate=if(window!=null)draftProfile()else null
    val revision by AlarmEngine.revision.collectAsState()
    val preview=remember(candidate,now,existing,revision){previewAt(now)}
    fun save(acknowledged:Boolean=false){
        if(!valid)return
        if(enabled){
            val at=System.currentTimeMillis()
            val fresh=previewAt(at)
            if(fresh!=preview){previewRefresh=at;reviewError=true;return}
            if(fresh==null&&!acknowledged){
                readinessWarning=listOf(local(fa,"No upcoming session found; review schedule or save disabled.","نوبت آینده‌ای پیدا نشد؛ برنامه را بررسی کن یا غیرفعال ذخیره کن."));return
            }
        }
        reviewError=false
        if(enabled&&!acknowledged){
            val health=ir.clockapp.core.permissions.AlarmHealthCheck.read(c)
            val issues=buildList{
                if(!health.exact)add(local(fa,"Exact alarm access missing","مجوز زنگ دقیق داده نشده"))
                if(!health.notifications)add(local(fa,"Notifications disabled","اعلان‌ها غیرفعال‌اند"))
                if(!health.fullscreen)add(local(fa,"Full-screen alarm access missing","مجوز نمایش تمام‌صفحه داده نشده"))
                val checks=ir.clockapp.core.permissions.ChallengeReadiness.read(c,challenge)+(if(checksOn)ir.clockapp.core.permissions.ChallengeReadiness.read(c,checkChallenge)else emptySet())
                checks.forEach{add(ir.clockapp.feature.challenges.issueText(fa,it))}
                if(playlist!=null&&(!ir.clockapp.engine.music.LocalMusic.allowed(c)||lists.none{it.id==playlist&&it.entries.isNotEmpty()}))add(local(fa,"Music permission or playlist unavailable","مجوز موسیقی یا پلی‌لیست در دسترس نیست"))
            }.distinct()
            if(issues.isNotEmpty()){readinessWarning=issues;return}
        }
        val saved=draftProfile();ir.clockapp.engine.alarm.WakeGuard.set(c,saved.id,strict);onSave(saved,challenge,checkChallenge)
    }
    fun close(){
        if(detail.isNotEmpty()){detail=if(detail=="timing")"goal"else "";return}
        val changed=window==null||draftProfile()!=initial||challenge!=initialChallenge||checkChallenge!=initialCheck
        if(changed)discard=true else onCancel()
    }
    val editorTitle=when(detail){
        "repeat"->local(fa,"Repeat","تکرار")
        "goal"->local(fa,"How many rings?","چند بار زنگ بزنه؟")
        "timing"->local(fa,"Customize timing","تنظیم دقیق زمان‌بندی")
        "challenge"->local(fa,"Wake-up challenge","چالش بیدارباش")
        "sound"->local(fa,"Sound & snooze","صدا و تعویق")
        "appearance"->local(fa,"Appearance & greeting","ظاهر و خوشامدگویی")
        "checks"->local(fa,"Wake-up check","بررسی بیداری")
        "schedule"->local(fa,"Schedule & profile","برنامه و پروفایل")
        "readiness"->local(fa,"Alarm readiness","آمادگی زنگ")
        else->local(fa,if(isNew)"New alarm"else"Edit alarm",if(isNew)"زنگ جدید"else"ویرایش زنگ")
    }
    var advanced by rememberSaveable{mutableStateOf(false)}
    var strict by rememberSaveable{mutableStateOf(ir.clockapp.engine.alarm.WakeGuard.enabled(c,initial.id))}
    ChallengeFullPage(editorTitle,fa,::close){
    if(discard)DraftExit(fa,valid,{discard=false;save()},{discard=false;onCancel()},{discard=false},
        local(fa,"Separately saved music and appearance changes remain.","تغییرات جداگانهٔ موسیقی و ظاهر حفظ می‌شوند."))
    if(readinessWarning.isNotEmpty())AlertDialog(onDismissRequest={readinessWarning=emptyList()},title={Text(local(fa,"Alarm readiness needs attention","آمادگی زنگ نیاز به بررسی دارد"))},text={
        Column(Modifier.heightIn(max=300.dp).verticalScroll(androidx.compose.foundation.rememberScrollState())){
            readinessWarning.forEach{Text("• "+it)}
            Text(local(fa,"You can review permissions, save disabled, or explicitly continue. Math alternatives are available only if enabled in Alarm behavior. Scheduling may still fail.","می‌توانی مجوزها را بررسی کنی، غیرفعال ذخیره کنی یا با آگاهی ادامه دهی. جایگزین ریاضی فقط در صورت فعال بودن در رفتار زنگ در دسترس است؛ زمان‌بندی ممکن است ناموفق باشد."))
        }
    },confirmButton={TextButton(onClick={readinessWarning=emptyList();save(true)}){Text(local(fa,"Save anyway","ذخیره با وجود هشدار"))}},dismissButton={
        Column{
            TextButton(onClick={readinessWarning=emptyList();detail="readiness"}){Text(local(fa,"Review readiness","بررسی آمادگی"))}
            TextButton(onClick={readinessWarning=emptyList();enabled=false;save(true)}){Text(local(fa,"Save disabled","ذخیره غیرفعال"))}
        }
    })
    if(detail.isEmpty()){
    ScrollActionPage(Modifier.weight(1f).fillMaxWidth(),scroll=scroll,actions={
        if(saveError.isNotBlank())Text(saveError,color=MaterialTheme.colorScheme.error,style=MaterialTheme.typography.bodySmall)
        if(reviewError)Text(local(fa,"The upcoming schedule changed. Review the refreshed preview and save again.","زمان‌بندی آینده تغییر کرد؛ پیش‌نمایش تازه را بررسی و دوباره ذخیره کن."),color=MaterialTheme.colorScheme.error,style=MaterialTheme.typography.bodySmall)
        if(!valid)Text(if(plan==null)local(fa,"Adjust the smart wake-up window.","بازه یا تعداد زنگ‌های هوشمند را اصلاح کن.")else local(fa,"Choose a future date and time or save disabled.","تاریخ و ساعت آینده انتخاب کن یا زنگ را غیرفعال ذخیره کن."),color=MaterialTheme.colorScheme.error,style=MaterialTheme.typography.bodySmall)
        NeoButton(enabled=valid,onClick={save()},modifier=Modifier.fillMaxWidth().heightIn(min=56.dp)){Text(local(fa,"Save alarm","ذخیره زنگ"))}
    }){
    TaskPanel(if(days!=0&&prayer!=null)local(fa,"Time relative to prayer","زمان وابسته به اوقات شرعی")else local(fa,"When do you want to wake up?","چه ساعتی می‌خواهی بیدار شوی؟")){
        NeoOutlinedButton(enabled=days==0||prayer==null,onClick={TimePickerDialog(c,{_,h,m->hour=h;minute=m},hour,minute,true).show()},modifier=Modifier.fillMaxWidth().heightIn(min=80.dp)){
            Text(if(days!=0&&prayer!=null)PrayerLabels.name(prayer.event,fa) else ClockFormat.digits(alarmTime(initial.alarm.copy(hour=hour,minute=minute)),if(fa)ClockDigits.PERSIAN else ClockDigits.LATIN),
                style=if(days!=0&&prayer!=null)MaterialTheme.typography.titleLarge else MaterialTheme.typography.displayLarge)
        }
        Text(if(selectedFixedDate!=null)selectedFixedDate.toString()else repeatLabel(days,fa),style=MaterialTheme.typography.bodyMedium)
        if(selectedFixedDate==null)DayChips(fa,days){days=it}
    }

    val preset=window?.let(WakeGoals::matchingPreset)
    val level=when{
        goal==WakeGoal.SINGLE&&!checksOn&&!strict&&!challenge.enabled->0
        goal==WakeGoal.BY_TARGET&&preset==ir.clockapp.engine.smartwake.WakePreset.LIGHT&&checksOn&&!strict&&challenge==ChallengeLevels.all[1]->1
        goal==WakeGoal.BY_TARGET&&preset==ir.clockapp.engine.smartwake.WakePreset.BALANCED&&checksOn&&strict&&challenge==ChallengeLevels.all[2]->2
        else->-1
    }
    Text(local(fa,"How hard should I wake you?","چقدر سخت بیدارت کنم؟"),style=MaterialTheme.typography.titleMedium)
    NeoTabs(listOf(local(fa,"Simple","ساده"),local(fa,"Sure","مطمئن"),local(fa,"Strict","سخت‌گیر")),level){pick->
        val rings=when(pick){
            0->WakeGoals.window(WakeGoal.SINGLE)
            1->WakeGoals.window(WakeGoal.BY_TARGET,ir.clockapp.engine.smartwake.WakePreset.LIGHT)
            else->WakeGoals.window(WakeGoal.BY_TARGET,ir.clockapp.engine.smartwake.WakePreset.BALANCED)
        }
        applyWindow(rings.copy(hideSecondary=hide))
        challenge=ChallengeLevels.all[pick]
        checksOn=pick>0;checks=1
        strict=pick==2
    }
    Text(when(level){
        0->local(fa,"One ring, one tap to stop.","یک زنگ؛ با یک لمس قطع می‌شه.")
        1->local(fa,"3 rings before the time, easy challenge, one wake check.","۳ زنگ تا ساعت هدف، چالش آسون و یک بررسی بیداری.")
        2->local(fa,"5 rings, medium challenge, wake check and wake lock.","۵ زنگ، چالش متوسط، بررسی بیداری و قفل بیداری.")
        else->local(fa,"Custom: your own mix of the settings below.","سفارشی: ترکیب خودت از تنظیمات پایین.")
    },style=MaterialTheme.typography.bodySmall)
    DestinationCard(local(fa,"Date & repeat","تاریخ و تکرار"),selectedFixedDate?.toString()?:repeatLabel(days,fa),Icons.Default.DateRange){detail="repeat"}
    OutlinedTextField(name,{name=it.take(100)},label={Text(local(fa,"Alarm name (optional)","نام زنگ (اختیاری)"))},singleLine=true,modifier=Modifier.fillMaxWidth())
    if(days==0&&(prayer!=null||holiday.behavior!=HolidayBehavior.NORMAL))Text(local(fa,"One-time alarms do not use prayer or holiday rules. Saving will remove these repeating rules.","زنگ یک‌بار از قواعد اوقات شرعی یا تعطیلات استفاده نمی‌کند؛ با ذخیره، این قواعد تکرار حذف می‌شوند."),style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.error)

    DestinationCard(local(fa,"Wake-up challenge","چالش بیدارباش"),if(challenge.enabled)local(fa,"On · configure challenge","فعال · تنظیم چالش")else local(fa,"Off · choose a challenge","خاموش · انتخاب چالش"),Icons.Default.Settings){detail="challenge"}
    if(challenge.enabled)NeoOutlinedButton(onClick={practice=1},modifier=Modifier.fillMaxWidth()){Text(local(fa,"Practice this alarm's challenge","تمرین چالش همین زنگ"))}
    NeoPanel(Modifier.fillMaxWidth(),color=if(strict)MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surface){
        Row(Modifier.fillMaxWidth().padding(12.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)){
            Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(4.dp)){
                Text(local(fa,"Wake lock","قفل بیداری"),style=MaterialTheme.typography.titleMedium)
                Text(local(fa,"After the first ring there is no emergency stop, and this alarm cannot be turned off or edited until you finish the challenge.","از اولین زنگ، توقف اضطراری نداری و تا چالش رو انجام ندی نمی‌شه این زنگ رو خاموش یا ویرایش کرد."),style=MaterialTheme.typography.bodySmall)
                if(strict&&!challenge.enabled)Text(local(fa,"No challenge chosen: 3 math problems will be used.","چالشی انتخاب نشده؛ سه مسئله‌ی ریاضی گذاشته می‌شه."),style=MaterialTheme.typography.bodySmall)
                if(ir.clockapp.engine.alarm.WakeGuard.locked(c,initial.id))Text(local(fa,"Locked now: changes will not be saved.","الان قفله؛ تغییرات ذخیره نمی‌شه."),color=MaterialTheme.colorScheme.error,style=MaterialTheme.typography.labelLarge)
            }
            Switch(strict,{strict=it},modifier=Modifier.semantics{contentDescription=local(fa,"Wake lock","قفل بیداری")})
        }
    }
    if(challenge.enabled)Text(if(strict)local(fa,"The last alarm requires this challenge. Wake lock: no emergency exit.","زنگ آخر به این چالش نیاز دارد؛ با قفل بیداری، خروج اضطراری نیست.")else local(fa,"The last alarm requires this challenge. Emergency exit remains available.","زنگ آخر به این چالش نیاز دارد؛ خروج اضطراری در دسترس است."),style=MaterialTheme.typography.bodySmall)

    AlarmSoundCard(fa,initial.id,playlist,builtIn,lists){id,internal->playlist=id;builtIn=internal}

    DestinationCard(local(fa,"Sound & snooze","صدا و تعویق"),ClockFormat.digits(local(fa,"$volume% volume · $snooze min snooze","صدا $volume٪ · تعویق $snooze دقیقه"),if(fa)ClockDigits.PERSIAN else ClockDigits.LATIN),Icons.Default.Settings){detail="sound"}
    WakeDraftPreview(fa,preview,enabled,valid,hide,if(smart&&(vary||window?.minGap!=window?.maxGap)){{seed=Random.nextInt()}}else null)

    val goalLabel=when(goal){
        WakeGoal.SINGLE->local(fa,"Single alarm","زنگ معمولی")
        WakeGoal.BY_TARGET->local(fa,"Wake me by this time","تا این ساعت بیدارم کن")
        WakeGoal.AROUND_TARGET->local(fa,"Wake me around this time","نزدیک این ساعت بیدارم کن")
        WakeGoal.CUSTOM->local(fa,"Custom schedule","زمان‌بندی دلخواه")
    }
    DisclosureHeader(local(fa,"Advanced","پیشرفته"),goalLabel+if(checksOn)local(fa," · wake check on"," · بررسی بیداری روشن")else "",advanced){advanced=!advanced}
    if(advanced){
    DestinationCard(local(fa,"How many rings?","چند بار زنگ بزنه؟"),goalLabel,Icons.Default.Notifications){detail="goal"}
    DestinationCard(local(fa,"Wake-up check","بررسی بیداری"),if(checksOn)local(fa,"$checks checks","$checks بررسی")else local(fa,"Off","خاموش"),Icons.Default.Info){detail="checks"}
    DestinationCard(local(fa,"Schedule & profile","برنامه و پروفایل"),if(days!=0&&prayer!=null)PrayerLabels.name(prayer.event,fa)else if(enabled)local(fa,"Enabled","فعال")else local(fa,"Disabled","غیرفعال"),Icons.Default.DateRange){detail="schedule"}
    DestinationCard(local(fa,"Appearance & greeting","ظاهر و خوشامدگویی"),greeting?.let{local(fa,"Individual greeting","متن اختصاصی")}?:local(fa,"Inherited appearance","ظاهر پیش‌فرض"),Icons.Default.Settings){detail="appearance"}
    DestinationCard(local(fa,"Alarm readiness","آمادگی زنگ"),local(fa,"Permissions and audio","مجوزها و صدا"),Icons.Default.Info){detail="readiness"}
    }
    }
    }else{
        key(detail){
            ScrollActionPage(Modifier.weight(1f).fillMaxWidth(),actions={
                NeoButton(onClick={detail=if(detail=="timing")"goal"else ""},modifier=Modifier.fillMaxWidth().heightIn(min=56.dp)){
                    Text(if(detail=="timing")local(fa,"Back","بازگشت")else local(fa,"Back to alarm","بازگشت به زنگ"))
                }
            }){
                if(detail!="readiness")Text(local(fa,"Changes here update the alarm draft. Save the alarm to schedule it.","تغییرات این صفحه در پیش‌نویس زنگ اعمال می‌شوند. برای زمان‌بندی، زنگ را ذخیره کن."),style=MaterialTheme.typography.bodySmall)
                when(detail){
                    "repeat"->{
                        if(selectedFixedDate!=null){
        NeoOutlinedButton(enabled=fixedDate==null,onClick={datePick(c,selectedFixedDate){dateChoice=it.toString();days=0}}){Text(local(fa,"One-time date: ","تاریخ یک‌بار: ")+selectedFixedDate)}
        if(fixedDate==null)TextButton(onClick={dateChoice=null;days=0}){Text(local(fa,"Use next occurrence instead","استفاده از نزدیک‌ترین نوبت"))}
    }else{
    DayChips(fa,days){days=it}
    Row{TextButton(onClick={days=0}){Text(local(fa,"Once","یک‌بار"))};TextButton(onClick={days=127}){Text(local(fa,"Every day","همه روزها"))}}
    TextButton(onClick={datePick(c,AppTime.localDate().plusDays(1)){dateChoice=it.toString();days=0}}){Text(local(fa,"Choose date","انتخاب تاریخ"))}
    }
                        if(days==0&&(prayer!=null||holiday.behavior!=HolidayBehavior.NORMAL))Text(local(fa,"One-time alarms do not use prayer or holiday rules. Saving will remove these repeating rules.","زنگ یک‌بار از قواعد اوقات شرعی یا تعطیلات استفاده نمی‌کند؛ با ذخیره، این قواعد تکرار حذف می‌شوند."),style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.error)
                    }
                    "goal"->{
                        if(smart)ContextHint("smart-window-v1",fa,local(fa,"Target is not always the final ring","ساعت هدف همیشه آخرین زنگ نیست"),
        local(fa,"Choose by-target if initial rings must end at that time. Snooze and wake checks can still occur later.","اگر می‌خواهی نوبت‌های اولیه تا ساعت هدف تمام شوند، حالت «تا این ساعت» را انتخاب کن. تعویق و بررسی بیداری ممکن است بعدتر باشند."))
                        WakeGoalPicker(fa,goal,java.time.LocalTime.of(hour,minute)){chosen->
        if(chosen==WakeGoal.CUSTOM){
            if(!smart)applyWindow(WakeGoals.window(WakeGoal.BY_TARGET).copy(hideSecondary=hide))
            detail="timing"
        }else if(chosen!=goal){
            applyWindow(WakeGoals.window(chosen).copy(hideSecondary=hide))
        }
    }
                        if(smart){
                            WakePresetPicker(fa,goal,window){preset->applyWindow(WakeGoals.window(goal,preset).copy(hideSecondary=hide))}
                            DestinationCard(local(fa,"Customize timing","تنظیم دقیق زمان‌بندی"),local(fa,"$count rings · $before min before · $after min after","$count زنگ · $before دقیقه قبل · $after دقیقه بعد"),Icons.Default.Settings){detail="timing"}
                        }
                        if(goal==WakeGoal.BY_TARGET)Text(local(fa,"This limits the initial wake-up window only; snooze and wake checks can occur later.","این محدودیت برای بازه اولیه زنگ‌هاست؛ تعویق و بررسی مجدد بیداری ممکن است بعدتر باشند."),style=MaterialTheme.typography.bodySmall)
                        WakeDraftPreview(fa,preview,enabled,valid,hide,if(smart&&(vary||window?.minGap!=window?.maxGap)){{seed=Random.nextInt()}}else null)
                    }
                    "timing"->{
                        Scale(local(fa,"Minutes before","دقیقه قبل"),before,0,180){before=it}
            Scale(local(fa,"Minutes after","دقیقه بعد"),after,0,180){after=it}
            Scale(local(fa,"Number of alarms (includes target)","تعداد کل زنگ‌ها با هدف"),count,2,30){count=it;split=split.coerceAtMost(it-1)}
            Scale(local(fa,"Minimum gap","حداقل فاصله"),min,1,60){min=it;max=max.coerceAtLeast(it)}
            Scale(local(fa,"Maximum gap","حداکثر فاصله"),max,1,60){max=it;min=min.coerceAtMost(it)}
            Toggle(fa,local(fa,"Manual split","تقسیم دستی"),manual){manual=it}
            if(manual)Scale(local(fa,"Alarms before target","تعداد قبل از هدف"),split,0,count-1){split=it}
            Toggle(fa,local(fa,"New pattern each day","الگوی جدید روزانه"),vary){vary=it}
            Toggle(fa,local(fa,"Hide secondary times","پنهان کردن زمان‌های فرعی"),hide){hide=it}
            if(plan==null)Text(local(fa,"These alarms do not fit. Increase the window or decrease the count/gap.","این تعداد در بازه جا نمی‌شود؛ بازه را بیشتر یا تعداد و فاصله را کمتر کن."),color=MaterialTheme.colorScheme.error)
                        WakeDraftPreview(fa,preview,enabled,valid,hide,if(smart&&(vary||window?.minGap!=window?.maxGap)){{seed=Random.nextInt()}}else null)
                    }
                    "challenge"->{
                        ChallengeLevelPicker(fa,challenge){challenge=it}
                DisclosureSection(local(fa,"Custom challenge","چالش سفارشی"),local(fa,"Types, rounds, order and QR","نوع، تعداد، ترتیب و QR")){
                    ChallengeSettings(fa,challenge,{challenge=it},local(fa,"Wake-up challenge","چالش بیدارباش"))
                }
    if(challenge.enabled)NeoOutlinedButton(onClick={practice=1},modifier=Modifier.fillMaxWidth()){Text(local(fa,"Practice this alarm's challenge","تمرین چالش همین زنگ"))}
    if(challenge.enabled)Text(if(strict)local(fa,"Wake lock: no emergency exit.","با قفل بیداری، خروج اضطراری نیست.")else local(fa,"The last alarm requires this challenge. Emergency exit remains available.","زنگ آخر به این چالش نیاز دارد؛ خروج اضطراری در دسترس است."),style=MaterialTheme.typography.bodySmall)
                    }
                    "sound"->{
                Text(local(fa,"Loudness","بلندی زنگ"),style=MaterialTheme.typography.titleMedium)
                NeoTabs(listOf(local(fa,"Soft","ملایم"),local(fa,"Normal","معمولی"),local(fa,"Loud","بلند")),listOf(40,70,100).indexOf(volume)){volume=listOf(40,70,100)[it]}
                Text(local(fa,"Get louder gradually","کم‌کم بلند بشه"),style=MaterialTheme.typography.titleMedium)
                NeoTabs(listOf(local(fa,"No","نه"),local(fa,"30 sec","۳۰ ثانیه"),local(fa,"1 min","۱ دقیقه")),listOf(0,30,60).indexOf(ramp)){ramp=listOf(0,30,60)[it]}
                var boost by remember{mutableStateOf(ir.clockapp.engine.alarm.AlarmVolume.boostEnabled(c))}
                Toggle(fa,local(fa,"Raise phone alarm volume (all alarms)","صدای هشدار گوشی رو بالا ببر (همه‌ی زنگ‌ها)"),boost){boost=it;ir.clockapp.engine.alarm.AlarmVolume.setBoost(c,it)}
                RealSoundTest(fa,initial.alarm.copy(volume=volume,rampSeconds=ramp,builtInTone=builtIn))
                Toggle(fa,local(fa,"Vibration","لرزش"),vibrate){vibrate=it}
                Text(local(fa,"Snooze length (minutes)","هر تعویق چند دقیقه؟"),style=MaterialTheme.typography.titleMedium)
                NeoTabs(listOf(local(fa,"5","۵"),local(fa,"10","۱۰"),local(fa,"15","۱۵")),listOf(5,10,15).indexOf(snooze)){snooze=listOf(5,10,15)[it]}
                Text(local(fa,"How many snoozes or skips?","چند بار بشه تعویق یا رد کرد؟"),style=MaterialTheme.typography.titleMedium)
                NeoTabs(listOf(local(fa,"None","هیچ"),local(fa,"1","۱"),local(fa,"3","۳"),local(fa,"5","۵")),listOf(0,1,3,5).indexOf(skips)){skips=listOf(0,1,3,5)[it]}
                DisclosureSection(local(fa,"Exact values","تنظیم دقیق‌تر"),local(fa,"Sliders, auto stop and backup tone","لغزنده‌ها، توقف خودکار و صدای پشتیبان")){
                    Scale(local(fa,"Volume %","بلندی صدا ٪"),volume,1,100){volume=it}
                    Scale(local(fa,"Fade-in seconds","افزایش تدریجی صدا (ثانیه)"),ramp,0,120){ramp=it}
                    Scale(local(fa,"Snooze minutes","تعویق (دقیقه)"),snooze,1,30){snooze=it}
                    Scale(local(fa,"Auto stop minutes","توقف خودکار (دقیقه)"),timeout,1,120){timeout=it}
                    Scale(local(fa,"Shared skip / snooze allowance","تعداد مشترک قطع و تعویق"),skips,0,10){skips=it}
                    Toggle(fa,local(fa,"Built-in fallback sound","صدای داخلی پشتیبان"),builtIn){builtIn=it}
                    ir.clockapp.feature.music.AlarmSoundSample(fa,lists.firstOrNull{it.id==playlist},builtIn,volume,ramp)
                }
            }
            "appearance"->{
                        GreetingControls(fa,greeting,true){greetingRaw=it?.let(RingAppearanceStore::encodeGreeting)?.toString()}
        NeoOutlinedButton(onClick={visualPreview=true},modifier=Modifier.fillMaxWidth()){Text(local(fa,"Full-screen preview","پیش‌نمایش تمام‌صفحه"))}
    if(AlarmEngine.profiles(c).any{it.id==initial.id}||initial.legacyAlarmId!=null){
        TextButton(onClick={ringAppearance=!ringAppearance}){Text(local(fa,"Customize alarm screen","شخصی‌سازی صفحه بیدارباش")+(if(ringAppearance)" −"else" +"))}
        if(ringAppearance){
            Text(local(fa,"Appearance is saved separately from the alarm.","ظاهر جداگانه از تنظیمات زنگ ذخیره می‌شود."),style=MaterialTheme.typography.bodySmall)
            RingAppearanceEditor(fa,RingAppearanceStore.alarm(initial.id),group?.let(RingAppearanceStore::group))
        }
    }else Text(local(fa,"Save this alarm first to customize its individual screen. Default and profile appearance apply automatically.","برای ظاهر اختصاصی ابتدا زنگ را ذخیره کن؛ ظاهر عمومی یا پروفایل خودکار اعمال می‌شود."),style=MaterialTheme.typography.bodySmall)
                    }
                    "checks"->{
                        Toggle(fa,local(fa,"Wake-up check","بررسی مجدد بیداری"),checksOn){checksOn=it}
    if(checksOn){
        Scale(local(fa,"Check count","تعداد بررسی"),checks,1,5){checks=it}
        Scale(local(fa,"Minutes after confirmation","دقیقه پس از تأیید"),delay,1,60){delay=it}
        Scale(local(fa,"Response seconds","مهلت پاسخ (ثانیه)"),response,15,300){response=it}
        Text(local(fa,"A silent prompt appears first. No reply triggers audio and the challenge below; if none is selected, the original alarm challenge applies.","ابتدا پیام بی‌صدا می‌آید؛ اگر پاسخ ندهی زنگ و چالش زیر فعال می‌شود. بدون انتخاب چالش، چالش اصلی زنگ اعمال می‌شود."),style=MaterialTheme.typography.bodySmall)
        ChallengeSettings(fa,checkChallenge,{checkChallenge=it},local(fa,"Challenge after missed check","چالش پس از بررسی بی‌پاسخ"))
        if(checkChallenge.enabled||challenge.enabled)NeoOutlinedButton(onClick={practice=2},modifier=Modifier.fillMaxWidth()){Text(local(fa,"Practice wake-check challenge","تمرین چالش بررسی بیداری"))}
        NeoOutlinedButton(onClick={runCatching{AlarmEngine.test(c,true)}.onSuccess{ok->android.widget.Toast.makeText(c,if(ok)local(fa,"Test in 15 seconds; lock screen if desired.","آزمون ۱۵ ثانیه دیگر؛ در صورت تمایل گوشی را قفل کن.")else local(fa,"Check exact alarm permission","مجوز زنگ دقیق را بررسی کن"),android.widget.Toast.LENGTH_LONG).show()}.onFailure{android.widget.Toast.makeText(c,local(fa,"Test failed","آزمون ناموفق"),android.widget.Toast.LENGTH_LONG).show()}}){Text(local(fa,"Try wake-check prompt","آزمایش پیام بررسی بیداری"))}
    }
                    }
                    "schedule"->{
                        Toggle(fa,local(fa,"Enabled","فعال"),enabled){enabled=it}
    if(groups.isNotEmpty()&&initial.groupId==null){
        Text(local(fa,"Profile","پروفایل"))
        ChoiceMenu(group,listOf<String?>(null)+groups.map{it.groupId},{id->groups.firstOrNull{it.groupId==id}?.groupName?:local(fa,"Independent alarm","زنگ مستقل")}){group=it}
    }
    if(days!=0){
        ScheduleRules(fa,days,holiday,prayer,{holidayRaw=WakeScheduleCodec.holiday(it).toString()},{prayerRaw=it?.let(WakeScheduleCodec::prayer)?.toString()})
        HorizontalDivider()
            NeoOutlinedButton(onClick={datePick(c,pause?:AppTime.localDate()){pauseRaw=it.toString()}}){Text(local(fa,"Pause through: ","توقف تا پایان: ")+(pause?.toString()?:"—"))}
            if(pause!=null)TextButton(onClick={pauseRaw=null}){Text(local(fa,"Remove pause","لغو توقف"))}
            NeoButton(onClick={datePick(c,AppTime.localDate()){exceptionDate=it}}){Text(local(fa,"Add date exception","افزودن استثنای تاریخ"))}
            exceptions.sortedBy{it.date}.forEach{e->Row(verticalAlignment=Alignment.CenterVertically){
                Text(e.date.toString()+" · "+if(e.skip)local(fa,"Skip","بدون زنگ")else "${e.hour}:${e.minute}",Modifier.weight(1f))
                TextButton(onClick={exceptionDate=e.date}){Text(local(fa,"Edit","ویرایش"))}
                TextButton(onClick={setExceptions(exceptions.filterNot{it.date==e.date})}){Text("×")}
            }}
    }
                    }
                    "readiness"->AlarmReadinessPanel(fa,challenge,checkChallenge,playlist,checksOn)
                }
            }
        }
    }
    if(visualPreview){
        val appearance=RingAppearanceStore.resolve(c,RingAppearanceStore.alarm(initial.id),group?.let(RingAppearanceStore::group))
        RingPreview(fa,appearance,challenge,checkChallenge,name,greeting,snooze,skips,response,(window?.count?:1)-1,smart){visualPreview=false}
    }
    if(practice!=0)ChallengeFullPage(local(fa,"Practice only","فقط تمرین"),fa,{practice=0}){
        Box(Modifier.weight(1f).fillMaxWidth()){PracticeContent(fa,if(practice==2)checkChallenge.takeIf{it.enabled}?:challenge else challenge){practice=0}}
    }
    exceptionDate?.let{d->
        val e=exceptions.firstOrNull{it.date==d}
        var skip by remember(d){mutableStateOf(e?.skip?:true)}
        var h by remember(d){mutableIntStateOf(e?.hour?:hour)}
        var m by remember(d){mutableIntStateOf(e?.minute?:minute)}
        AlertDialog(onDismissRequest={exceptionDate=null},title={Text(d.toString())},text={Column{
            Toggle(fa,local(fa,"Skip this day","این روز زنگ نزن"),skip){skip=it}
            if(!skip)NeoOutlinedButton(onClick={TimePickerDialog(c,{_,a,b->h=a;m=b},h,m,true).show()}){Text("$h:$m")}
        }},confirmButton={TextButton(onClick={setExceptions(exceptions.filterNot{it.date==d}+WakeOverride(d,skip,if(skip)null else h,if(skip)null else m));exceptionDate=null}){Text(local(fa,"Save","ذخیره"))}},
        dismissButton={TextButton(onClick={exceptionDate=null}){Text(local(fa,"Cancel","انصراف"))}})
    }
    }
}
@Composable private fun DayChips(fa:Boolean,days:Int,onChange:(Int)->Unit){
    val dayNames=ir.clockapp.engine.calendar.WeekdayOrder.ordered(fa)
    BoxWithConstraints(Modifier.fillMaxWidth()){
        val fontScale=androidx.compose.ui.platform.LocalDensity.current.fontScale
        val columns=if(maxWidth>=300.dp&&fontScale<=1.2f)7 else if(maxWidth<250.dp||fontScale>1.6f)3 else 4
        Column(verticalArrangement=Arrangement.spacedBy(4.dp)){
            dayNames.chunked(columns).forEach{row->
                Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(4.dp)){
                    row.forEach{d->
                        val chosen=days and (1 shl d.bit)!=0
                        FilterChip(chosen,{onChange(days xor (1 shl d.bit))},label={Text(d.short)},
                            modifier=Modifier.weight(1f).heightIn(min=48.dp).semantics{contentDescription=d.full})
                    }
                    repeat(columns-row.size){Spacer(Modifier.weight(1f))}
                }
            }
        }
    }
}
private fun datePick(c:android.content.Context,d:LocalDate,cb:(LocalDate)->Unit){DatePickerDialog(c,{_,y,m,day->cb(LocalDate.of(y,m+1,day))},d.year,d.monthValue-1,d.dayOfMonth).show()}
@Composable private fun Toggle(fa:Boolean,label:String,value:Boolean,onChange:(Boolean)->Unit){
    Row(Modifier.fillMaxWidth().heightIn(min=48.dp),verticalAlignment=Alignment.CenterVertically){Text(label,Modifier.weight(1f));Switch(value,onChange,modifier=Modifier.semantics{contentDescription=label})}
}
/** Plays exactly what the alarm will play, including the gradual rise. */
@Composable private fun RealSoundTest(fa:Boolean,spec:AlarmSpec){
    val c=LocalContext.current
    val audio=remember{ir.clockapp.engine.alarm.AlarmAudio(c.applicationContext)}
    var playing by remember{mutableStateOf(false)}
    DisposableEffect(Unit){onDispose{audio.stop()}}
    LaunchedEffect(playing,spec){
        if(playing){
            audio.start(spec)
            kotlinx.coroutines.delay((spec.rampSeconds.coerceAtMost(60)+8)*1000L)
            playing=false
        }else audio.stop()
    }
    NeoButton(onClick={playing=!playing},modifier=Modifier.fillMaxWidth()){
        Text(if(playing)local(fa,"Stop","توقف")else local(fa,"Play like a real alarm","پخش مثل زنگ واقعی"))
    }
}
@Composable private fun Scale(label:String,value:Int,min:Int,max:Int,onChange:(Int)->Unit){
    Row(verticalAlignment=Alignment.CenterVertically){Text(label,Modifier.weight(1f));Text(value.toString(),style=MaterialTheme.typography.titleMedium)}
    Slider(value.toFloat().coerceIn(min.toFloat(),max.toFloat()),{onChange(it.roundToInt())},valueRange=min.toFloat()..max.toFloat(),enabled=min<max)
    Row{TextButton(enabled=value>min,onClick={onChange(value-1)}){Text("−")};TextButton(enabled=value<max,onClick={onChange(value+1)}){Text("+")}}
}
