package ir.clockapp.feature.profiles

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import ir.clockapp.engine.alarm.*
import ir.clockapp.engine.music.MusicStore
import ir.clockapp.engine.smartwake.*
import ir.clockapp.engine.challenge.*
import ir.clockapp.feature.challenges.ChallengeSettings
import ir.clockapp.feature.music.ChoiceMenu
import java.time.*
import java.time.format.DateTimeFormatter
import java.util.UUID
import java.util.Locale
import kotlin.math.roundToInt
import kotlin.random.Random

private fun t(fa:Boolean,en:String,ps:String)=if(fa)ps else en
private fun time(h:Int,m:Int)=String.format(Locale.ROOT,"%02d:%02d",h,m)
private val icons=listOf("work","university","holiday","sport","study","custom")
private val colors=listOf(0xFF7861C7,0xFF4779B9,0xFF3B927A,0xFFC58B48,0xFFAD5A77).map{it.toInt()}
private fun glyph(icon:String)=when(icon){"work"->"💼";"university"->"🎓";"holiday"->"☕";"sport"->"🏃";"study"->"📚";else->"⏰"}
private fun iconName(icon:String,fa:Boolean)=when(icon){
    "work"->t(fa,"Work","کاری")
    "university"->t(fa,"University","دانشگاه")
    "holiday"->t(fa,"Holiday","تعطیل")
    "sport"->t(fa,"Sport","ورزش")
    "study"->t(fa,"Study","مطالعه")
    else->t(fa,"Custom","دلخواه")
}
private fun days(fa:Boolean)=if(fa)listOf("دوشنبه","سه‌شنبه","چهارشنبه","پنجشنبه","جمعه","شنبه","یکشنبه")else listOf("Mon","Tue","Wed","Thu","Fri","Sat","Sun")
private fun pickDate(context:android.content.Context,initial:LocalDate,onPick:(LocalDate)->Unit){
    DatePickerDialog(context,{_,y,m,d->onPick(LocalDate.of(y,m+1,d))},initial.year,initial.monthValue-1,initial.dayOfMonth).show()
}

@Composable
fun ProfileScreen(fa:Boolean,onBack:()->Unit){
    val c=LocalContext.current
    val revision by AlarmEngine.revision.collectAsState()
    val profiles=remember(revision){AlarmEngine.profiles(c)}
    val alarms=remember(revision){AlarmEngine.state(c).alarms}
    var editing by remember{mutableStateOf<WakeProfile?>(null)}
    var copySource by remember{mutableStateOf<String?>(null)}
    var deleting by remember{mutableStateOf<WakeProfile?>(null)}
    var message by remember{mutableStateOf("")}
    fun save(p:WakeProfile,challenge:ChallengeConfig=ChallengeStore.config(c,"p_${p.id}"),checks:ChallengeConfig=ChallengeStore.config(c,"check_p_${p.id}")):Boolean{
        val result=runCatching{AlarmEngine.saveProfile(c,p,challenge,checks)}
        message=if(result.isFailure)t(fa,"Could not save profile","ذخیره پروفایل ناموفق بود")
            else if(result.getOrThrow())t(fa,"Profile saved","پروفایل ذخیره شد")
            else t(fa,"Saved, but some alarms could not be scheduled. Check exact alarm permission.","ذخیره شد؛ بعضی زنگ‌ها زمان‌بندی نشدند. مجوز زنگ دقیق را بررسی کن.")
        return result.isSuccess
    }
    if(editing!=null){
        ProfileEditor(fa,editing!!,copySource?:editing!!.id,onBack={editing=null;copySource=null},onSave={p,challenge,checks->if(save(p,challenge,checks)){editing=null;copySource=null}})
        if(message.isNotBlank())Text(message)
        return
    }
    TextButton(onClick=onBack){Text(t(fa,"← Alarms","بازگشت به زنگ‌ها"))}
    Text(t(fa,"Smart wake-up","بیدارباش هوشمند"),style=MaterialTheme.typography.headlineMedium)
    Text(t(fa,"Create a group around a target time. Confirming wakefulness cancels only that session.","چند زنگ پیرامون ساعت هدف بساز. تأیید بیداری فقط همان جلسه را لغو می‌کند."))
    Button(onClick={
        copySource=null;editing=WakeProfile(UUID.randomUUID().toString(),t(fa,"Morning profile","پروفایل صبح"),alarm=AlarmSpec(days=127))
    },modifier=Modifier.fillMaxWidth()){Text(t(fa,"+ New profile","+ پروفایل جدید"))}
    if(message.isNotBlank())Text(message)
    if(profiles.isEmpty())Text(t(fa,"No profiles yet.","هنوز پروفایلی نداری."))
    profiles.sortedBy{it.title}.forEach{p->
        ElevatedCard(Modifier.fillMaxWidth()){
            Column(Modifier.padding(14.dp),verticalArrangement=Arrangement.spacedBy(6.dp)){
                Row(verticalAlignment=Alignment.CenterVertically){
                    Box(Modifier.size(42.dp).background(Color(p.color),MaterialTheme.shapes.medium),contentAlignment=Alignment.Center){Text(glyph(p.icon))}
                    Column(Modifier.weight(1f).padding(horizontal=10.dp)){
                        Text(p.title,style=MaterialTheme.typography.titleLarge)
                        Text(time(p.alarm.hour,p.alarm.minute),style=MaterialTheme.typography.headlineMedium)
                    }
                    Switch(p.alarm.enabled,{save(p.copy(alarm=p.alarm.copy(enabled=it)))})
                }
                Text(days(fa).filterIndexed{i,_->(p.alarm.days and (1 shl i))!=0}.joinToString(" · "),style=MaterialTheme.typography.bodySmall)
                Text("${p.window.count} "+t(fa,"alarms · gap","زنگ · فاصله")+" ${p.window.minGap}–${p.window.maxGap} "+t(fa,"min","دقیقه"))
                Text(t(fa,"Before / after: ","قبل / بعد: ")+"${p.window.before} / ${p.window.after}")
                if(p.checks.count>0)Text(t(fa,"Wake checks: ","بررسی بیداری: ")+p.checks.count)
                p.pausedUntil?.let{Text(t(fa,"Paused through ","توقف تا پایان ")+it)}
                val future=alarms.filter{it.profileId==p.id&&it.nextAt>System.currentTimeMillis()&&(!p.window.hideSecondary||it.offsetMinutes==0||it.checkIndex>0)}.minByOrNull{it.nextAt}
                future?.let{Text(t(fa,"Next visible alarm: ","زنگ قابل نمایش بعدی: ")+Instant.ofEpochMilli(it.nextAt).atZone(ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern("EEE HH:mm",if(fa)Locale.forLanguageTag("fa")else Locale.ENGLISH)))}
                Row{
                    TextButton(onClick={copySource=null;editing=p}){Text(t(fa,"Edit","ویرایش"))}
                    TextButton(onClick={copySource=p.id;editing=p.copy(id=UUID.randomUUID().toString(),title=p.title+t(fa," copy"," کپی"),alarm=p.alarm.copy(enabled=false),seed=Random.nextInt())}){Text(t(fa,"Copy","کپی"))}
                    TextButton(onClick={deleting=p}){Text(t(fa,"Delete","حذف"))}
                }
            }
        }
    }
    deleting?.let{p->AlertDialog(onDismissRequest={deleting=null},title={Text(t(fa,"Delete profile?","پروفایل حذف شود؟"))},text={Text(p.title)},
        confirmButton={TextButton(onClick={runCatching{AlarmEngine.deleteProfile(c,p.id)}.onFailure{message=t(fa,"Delete failed","حذف ناموفق")};deleting=null}){Text(t(fa,"Delete","حذف"))}},
        dismissButton={TextButton(onClick={deleting=null}){Text(t(fa,"Cancel","انصراف"))}})}
}

@Composable
private fun ProfileEditor(fa:Boolean,initial:WakeProfile,challengeSource:String,onBack:()->Unit,onSave:(WakeProfile,ChallengeConfig,ChallengeConfig)->Unit){
    val c=LocalContext.current
    var challenge by remember(initial.id){mutableStateOf(ChallengeStore.config(c,"p_$challengeSource"))}
    var checkChallenge by remember(initial.id){mutableStateOf(ChallengeStore.config(c,"check_p_$challengeSource"))}
    var name by remember(initial.id){mutableStateOf(initial.title)}
    var icon by remember{mutableStateOf(initial.icon)}
    var color by remember{mutableStateOf(initial.color)}
    var alarm by remember{mutableStateOf(initial.alarm)}
    var before by remember{mutableStateOf(initial.window.before.toString())}
    var after by remember{mutableStateOf(initial.window.after.toString())}
    var count by remember{mutableStateOf(initial.window.count.toString())}
    var minGap by remember{mutableStateOf(initial.window.minGap.toString())}
    var maxGap by remember{mutableStateOf(initial.window.maxGap.toString())}
    var manual by remember{mutableStateOf(initial.window.manualBefore!=null)}
    var split by remember{mutableStateOf((initial.window.manualBefore?:3).toString())}
    var vary by remember{mutableStateOf(initial.window.varyDaily)}
    var hide by remember{mutableStateOf(initial.window.hideSecondary)}
    var checkCount by remember{mutableStateOf(initial.checks.count.toString())}
    var checkDelay by remember{mutableStateOf(initial.checks.delayMinutes.toString())}
    var checkResponse by remember{mutableStateOf(initial.checks.responseSeconds.toString())}
    var playlistId by remember{mutableStateOf(initial.playlistId)}
    var pause by remember{mutableStateOf(initial.pausedUntil)}
    var exceptions by remember{mutableStateOf(initial.exceptions)}
    var seed by remember{mutableStateOf(initial.seed)}
    var exceptionDate by remember{mutableStateOf<LocalDate?>(null)}
    var showPreview by remember{mutableStateOf(false)}
    val playlists=remember{runCatching{MusicStore.playlists(c)}.getOrDefault(emptyList())}
    val window=runCatching{WakeWindow(before.toInt(),after.toInt(),count.toInt(),minGap.toInt(),maxGap.toInt(),if(manual)split.toInt()else null,vary,hide)}.getOrNull()
    val checks=runCatching{WakeCheckConfig(checkCount.toInt(),checkDelay.toInt(),checkResponse.toInt())}.getOrNull()
    val plan=window?.let{WakePlanner.plan(it,Random(seed.toLong() xor if(vary)LocalDate.now().toEpochDay()else 0L))}
    val valid=name.isNotBlank()&&alarm.days!=0&&window!=null&&checks!=null&&plan!=null
    Row(verticalAlignment=Alignment.CenterVertically){
        TextButton(onClick=onBack){Text(t(fa,"Cancel","انصراف"))}
        Spacer(Modifier.weight(1f))
        Button(enabled=valid,onClick={onSave(initial.copy(title=name.trim(),icon=icon,color=color,alarm=alarm,window=window!!,checks=checks!!,
            playlistId=playlistId,pausedUntil=pause,exceptions=exceptions,seed=seed),challenge,checkChallenge)}){Text(t(fa,"Save","ذخیره"))}
    }
    Text(t(fa,"Profile settings","تنظیمات پروفایل"),style=MaterialTheme.typography.headlineMedium)
    OutlinedTextField(name,{name=it.take(100)},label={Text(t(fa,"Name","نام"))},modifier=Modifier.fillMaxWidth(),singleLine=true)
    ChoiceMenu(icon,icons,{glyph(it)+" "+iconName(it,fa)}){icon=it}
    Row(horizontalArrangement=Arrangement.spacedBy(5.dp)){
        colors.forEach{x->FilterChip(color==x,{color=x},label={Box(Modifier.size(18.dp).background(Color(x),MaterialTheme.shapes.small))})}
    }
    Toggle(t(fa,"Enabled","فعال"),alarm.enabled){alarm=alarm.copy(enabled=it)}
    OutlinedButton(onClick={TimePickerDialog(c,{_,h,m->alarm=alarm.copy(hour=h,minute=m)},alarm.hour,alarm.minute,true).show()},modifier=Modifier.fillMaxWidth()){
        Text(time(alarm.hour,alarm.minute),style=MaterialTheme.typography.displaySmall)
    }
    Text(t(fa,"Active days","روزهای فعال"))
    days(fa).mapIndexed{i,n->i to n}.chunked(2).forEach{group->Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
        group.forEach{(i,n)->FilterChip((alarm.days and (1 shl i))!=0,{alarm=alarm.copy(days=alarm.days xor (1 shl i))},label={Text(n)})}
    }}
    HorizontalDivider()
    Text(t(fa,"Smart alarm window","بازه زنگ هوشمند"),style=MaterialTheme.typography.titleLarge)
    NumberField(before,{before=it},t(fa,"Minutes before (0–180)","دقایق قبل (۰ تا ۱۸۰)"))
    NumberField(after,{after=it},t(fa,"Minutes after (0–180)","دقایق بعد (۰ تا ۱۸۰)"))
    NumberField(count,{count=it},t(fa,"Total alarms incl. target (1–30)","تعداد کل با زنگ هدف (۱ تا ۳۰)"))
    NumberField(minGap,{minGap=it},t(fa,"Minimum gap (1–60 min)","حداقل فاصله (۱ تا ۶۰ دقیقه)"))
    NumberField(maxGap,{maxGap=it},t(fa,"Maximum gap (1–60 min)","حداکثر فاصله (۱ تا ۶۰ دقیقه)"))
    Toggle(t(fa,"Manual number before target","تعیین دستی تعداد قبل"),manual){manual=it}
    if(manual)NumberField(split,{split=it},t(fa,"Number of alarms before target","تعداد زنگ‌های قبل از هدف"))
    Toggle(t(fa,"New pattern each day","الگوی جدید هر روز"),vary){vary=it}
    Toggle(t(fa,"Hide secondary alarm times in app","پنهان کردن زمان زنگ‌های فرعی در برنامه"),hide){hide=it}
    if(plan==null)Text(t(fa,"Impossible or invalid window. Change the count, window or gaps.","بازه نامعتبر یا ناممکن است؛ تعداد، بازه یا فاصله‌ها را تغییر بده."),color=MaterialTheme.colorScheme.error)
    else{
        Text(t(fa,"Before / main / after: ","قبل / اصلی / بعد: ")+"${plan.beforeCount} / 1 / ${plan.afterCount}")
        Row{
            OutlinedButton(onClick={showPreview=!showPreview}){Text(t(fa,"Preview","پیش‌نمایش"))}
            TextButton(onClick={seed=Random.nextInt();showPreview=true}){Text(t(fa,"Shuffle","تولید مجدد"))}
        }
        if(showPreview)plan.offsets.forEach{offset->
            val dt=LocalDate.now().atTime(alarm.hour,alarm.minute).plusMinutes(offset.toLong())
            val day=when{dt.toLocalDate()<LocalDate.now()->t(fa," (previous day)"," (روز قبل)");dt.toLocalDate()>LocalDate.now()->t(fa," (next day)"," (روز بعد)");else->""}
            Text(time(dt.hour,dt.minute)+day+" · "+if(offset==0)t(fa,"Target","هدف")else "$offset "+t(fa,"min","دقیقه"))
        }
        Text(t(fa,"Preview uses today's normal target; date exceptions and DST may change wall-clock display.","پیش‌نمایش بر اساس هدف معمول امروز است؛ استثنای تاریخ و تغییر ساعت رسمی ممکن است نمایش زمان را تغییر دهد."),style=MaterialTheme.typography.bodySmall)
    }
    HorizontalDivider()
    Text(t(fa,"Sound & snooze","صدا و تعویق"),style=MaterialTheme.typography.titleLarge)
    ChoiceMenu(playlistId,(listOf<String?>(null)+playlists.map{it.id}+listOfNotNull(playlistId)).distinct(),{id->
        if(id==null)t(fa,"No playlist","بدون پلی‌لیست")else playlists.firstOrNull{it.id==id}?.name?:t(fa,"Unavailable playlist","پلی‌لیست در دسترس نیست")
    }){playlistId=it}
    ChoiceMenu(alarm.builtInTone,listOf(false,true),{if(it)t(fa,"Built-in fallback","صدای داخلی")else t(fa,"System tone","صدای سیستم")}){alarm=alarm.copy(builtInTone=it)}
    Text(t(fa,"Volume: ","حجم صدا: ")+"${alarm.volume}%")
    Slider(alarm.volume.toFloat(),{alarm=alarm.copy(volume=it.roundToInt())},valueRange=1f..100f)
    Text(t(fa,"Ramp: ","افزایش تدریجی: ")+"${alarm.rampSeconds}s")
    Slider(alarm.rampSeconds.toFloat(),{alarm=alarm.copy(rampSeconds=it.roundToInt())},valueRange=0f..120f)
    Toggle(t(fa,"Vibration","لرزش"),alarm.vibrate){alarm=alarm.copy(vibrate=it)}
    Text(t(fa,"Snooze: ","تعویق: ")+"${alarm.snoozeMinutes} "+t(fa,"min","دقیقه"))
    Slider(alarm.snoozeMinutes.toFloat(),{alarm=alarm.copy(snoozeMinutes=it.roundToInt())},valueRange=1f..30f)
    Text(t(fa,"Auto stop: ","توقف خودکار: ")+"${alarm.timeoutMinutes} "+t(fa,"min","دقیقه"))
    Slider(alarm.timeoutMinutes.toFloat(),{alarm=alarm.copy(timeoutMinutes=it.roundToInt())},valueRange=1f..120f)
    HorizontalDivider()
    ChallengeSettings(fa,challenge,{challenge=it})
    Text(t(fa,"Wake-up checks","بررسی مجدد بیداری"),style=MaterialTheme.typography.titleLarge)
    NumberField(checkCount,{checkCount=it},t(fa,"Number of checks (0–5)","تعداد بررسی (۰ تا ۵)"))
    NumberField(checkDelay,{checkDelay=it},t(fa,"Delay after confirmation (1–60 min)","فاصله پس از تأیید (۱ تا ۶۰ دقیقه)"))
    NumberField(checkResponse,{checkResponse=it},t(fa,"Response window (15–300 sec)","فرصت پاسخ (۱۵ تا ۳۰۰ ثانیه)"))
    ChallengeSettings(fa,checkChallenge,{checkChallenge=it},t(fa,"Wake-check challenge","چالش بررسی بیداری"))
    if(checks==null)Text(t(fa,"Invalid check settings","تنظیمات بررسی نامعتبر"),color=MaterialTheme.colorScheme.error)
    HorizontalDivider()
    Text(t(fa,"Calendar exceptions","استثناهای تقویمی"),style=MaterialTheme.typography.titleLarge)
    OutlinedButton(onClick={pickDate(c,pause?:LocalDate.now()){pause=it}}){Text(t(fa,"Pause through: ","توقف تا پایان: ")+(pause?.toString()?:"—"))}
    if(pause!=null)TextButton(onClick={pause=null}){Text(t(fa,"Remove pause","لغو توقف"))}
    Button(onClick={pickDate(c,LocalDate.now()){exceptionDate=it}}){Text(t(fa,"+ Date exception","+ استثنای تاریخ"))}
    exceptions.sortedBy{it.date}.forEach{e->Row(verticalAlignment=Alignment.CenterVertically){
        Text(e.date.toString()+" · "+if(e.skip)t(fa,"Skip","بدون زنگ")else time(e.hour?:alarm.hour,e.minute?:alarm.minute),modifier=Modifier.weight(1f))
        TextButton(onClick={exceptionDate=e.date}){Text(t(fa,"Edit","ویرایش"))}
        TextButton(onClick={exceptions=exceptions.filterNot{it.date==e.date}}){Text("×")}
    }}
    exceptionDate?.let{date->
        val existing=exceptions.firstOrNull{it.date==date}
        var skip by remember(date){mutableStateOf(existing?.skip?:true)}
        var h by remember(date){mutableStateOf(existing?.hour?:alarm.hour)}
        var m by remember(date){mutableStateOf(existing?.minute?:alarm.minute)}
        AlertDialog(onDismissRequest={exceptionDate=null},title={Text(date.toString())},text={Column{
            Toggle(t(fa,"Skip this date","این روز زنگ نزن"),skip){skip=it}
            if(!skip)OutlinedButton(onClick={TimePickerDialog(c,{_,hour,minute->h=hour;m=minute},h,m,true).show()}){Text(time(h,m))}
        }},confirmButton={TextButton(onClick={
            exceptions=exceptions.filterNot{it.date==date}+WakeOverride(date,skip,if(skip)null else h,if(skip)null else m)
            exceptionDate=null
        }){Text(t(fa,"Save","ذخیره"))}},dismissButton={TextButton(onClick={exceptionDate=null}){Text(t(fa,"Cancel","انصراف"))}})
    }
    Button(enabled=valid,onClick={onSave(initial.copy(title=name.trim(),icon=icon,color=color,alarm=alarm,window=window!!,checks=checks!!,
        playlistId=playlistId,pausedUntil=pause,exceptions=exceptions,seed=seed),challenge,checkChallenge)},modifier=Modifier.fillMaxWidth()){Text(t(fa,"Save profile","ذخیره پروفایل"))}
}
@Composable private fun NumberField(value:String,onChange:(String)->Unit,label:String){
    OutlinedTextField(value,{onChange(it.filter(Char::isDigit).take(3))},label={Text(label)},singleLine=true,modifier=Modifier.fillMaxWidth(),
        keyboardOptions=androidx.compose.foundation.text.KeyboardOptions(keyboardType=androidx.compose.ui.text.input.KeyboardType.Number))
}
@Composable private fun Toggle(label:String,value:Boolean,onChange:(Boolean)->Unit){
    Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){
        Text(label,modifier=Modifier.weight(1f));Switch(value,onChange)
    }
}
