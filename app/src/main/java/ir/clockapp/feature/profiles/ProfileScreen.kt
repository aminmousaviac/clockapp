package ir.clockapp.feature.profiles

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import ir.clockapp.core.designsystem.*
import ir.clockapp.engine.alarm.*
import ir.clockapp.engine.smartwake.*
import ir.clockapp.engine.challenge.*
import ir.clockapp.feature.alarms.*
import ir.clockapp.feature.ring.RingAppearanceEditor
import ir.clockapp.engine.ring.RingAppearanceStore
import ir.clockapp.feature.music.ChoiceMenu

@Composable fun ProfileScreen(fa:Boolean,onBack:()->Unit){
    val c=LocalContext.current
    val revision by AlarmEngine.revision.collectAsState()
    var retry by remember{mutableIntStateOf(0)}
    val loaded=remember(revision,retry){runCatching{AlarmEngine.profiles(c).filter{it.groupId!=null}.groupBy{it.groupId!!}}}
    val groups=loaded.getOrNull()
    if(groups==null){
        StatusNotice(NoticeKind.ERROR,local(fa,"Profiles unavailable","پروفایل‌ها در دسترس نیستند"),
            local(fa,"Stored alarms were not reset. Check alarm health if recovery fails.","زنگ‌های ذخیره‌شده بازنشانی نشده‌اند؛ در صورت شکست بازیابی، سلامت زنگ را بررسی کن."),
            local(fa,"Retry","تلاش مجدد"),{retry++})
        return
    }
    var groupId by rememberSaveable{mutableStateOf<String?>(null)}
    var editing by rememberSaveable{mutableStateOf<String?>(null)}
    var newId by rememberSaveable{mutableStateOf<String?>(null)}
    var copyId by rememberSaveable{mutableStateOf<String?>(null)}
    var create by rememberSaveable{mutableStateOf(false)}
    var groupName by rememberSaveable{mutableStateOf("")}
    var icon by rememberSaveable{mutableStateOf("work")}
    var color by rememberSaveable{mutableIntStateOf(0xFF7861C7.toInt())}
    var feedback by rememberSaveable{mutableStateOf("")}
    var countdownId by rememberSaveable{mutableStateOf<String?>(null)}
    var deleting by remember{mutableStateOf<WakeProfile?>(null)}
    var deleteGroup by remember{mutableStateOf(false)}
    var rename by rememberSaveable{mutableStateOf(false)}
    var share by remember{mutableStateOf(false)}
    var appearance by rememberSaveable{mutableStateOf(false)}
    val members=groups[groupId].orEmpty()
    val first=members.firstOrNull()
    val source=members.firstOrNull{it.id==copyId}?:first
    val newDraft=remember(newId,fa){newId?.let{id->
        if(source!=null)source.copy(id=id,title=local(fa,"New alarm","زنگ جدید"),alarm=source.alarm.copy(enabled=false),onceDate=null,generation="",legacyAlarmId=null,dateLocked=false,exceptions=emptyList())
        else WakeProfile(id,local(fa,"Morning alarm","زنگ صبح"),icon,color,AlarmSpec(days=127),plainWindow(),groupId=groupId,groupName=groupName)
    }}
    val draft=members.firstOrNull{it.id==editing}?:newDraft
    fun closeEditor(){editing=null;newId=null;copyId=null}
    fun save(p:WakeProfile,ch:ChallengeConfig=ChallengeStore.config(c,"p_${p.id}"),ck:ChallengeConfig=ChallengeStore.config(c,"check_p_${p.id}"),rearmOnce:Boolean=false,showCountdown:Boolean=false):Boolean{
        val r=runCatching{AlarmEngine.saveProfile(c,p,ch,ck,rearmOnce)}
        feedback=if(r.isFailure)local(fa,"Unable to save","ذخیره ناموفق")else if(r.getOrThrow())local(fa,"Saved","ذخیره شد")else local(fa,"Saved; scheduling needs attention","ذخیره شد؛ مجوز زمان‌بندی را بررسی کن")
        if(showCountdown&&p.alarm.enabled&&r.getOrDefault(false))countdownId=p.id
        return r.isSuccess
    }
    BackHandler(groupId!=null||draft!=null){if(draft!=null)closeEditor()else if(appearance)appearance=false else groupId=null}
    if(appearance&&groupId!=null&&first!=null){
        TextButton(onClick={appearance=false}){Text(local(fa,"Back","بازگشت"))}
        SectionHeading(local(fa,"Profile alarm screen","ظاهر بیدارباش پروفایل"),first.groupName)
        RingAppearanceEditor(fa,RingAppearanceStore.group(groupId!!))
        return
    }
    if(draft!=null){
        val configId=if(newId!=null)source?.id?:draft.id else draft.id
        key(draft.id){LaunchedEffect(draft.id){feedback=""};DefinitionEditor(fa,draft,ChallengeStore.config(c,"p_$configId"),ChallengeStore.config(c,"check_p_$configId"),
            onCancel={closeEditor();if(members.isEmpty())groupId=null},onSave={p,ch,ck->if(save(p,ch,ck,rearmOnce=p.alarm.enabled&&draft.alarm.days==0&&draft.onceDate!=null&&!AlarmEngine.isDefinitionEnabled(c,draft),showCountdown=true)){closeEditor()}},isNew=newId!=null,saveError=feedback)}
        return
    }
    if(groupId==null){
        SectionHeading(local(fa,"Profiles","پروفایل‌ها"),local(fa,"Group different alarm schedules for work, university or other routines.","چند برنامه زنگ متفاوت را برای کار، دانشگاه یا برنامه‌های دیگر گروه‌بندی کن."))
        NeoButton(onClick={groupName="";icon="work";create=true},modifier=Modifier.fillMaxWidth()){Text(local(fa,"+ New profile","+ پروفایل جدید"))}
        groups.forEach{(id,list)->
            val p=list.first()
            NeoCard(onClick={groupId=id},modifier=Modifier.fillMaxWidth()){
                Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(4.dp)){
                    Text(p.groupName,style=MaterialTheme.typography.titleLarge,color=MaterialTheme.colorScheme.primary)
                    Text(local(fa,"${list.size} schedules","${list.size} برنامه زمانی"))
                    Text(list.joinToString(" · "){alarmTime(it.alarm)})
                    Text(local(fa,"Tap to manage","لمس برای مدیریت"),style=MaterialTheme.typography.bodySmall)
                }
            }
        }
        if(groups.isEmpty())Text(local(fa,"No profiles yet.","هنوز پروفایلی نداری."))
    }else{
        TextButton(onClick={groupId=null}){Text(local(fa,"Back to profiles","بازگشت به پروفایل‌ها"))}
        SectionHeading(first?.groupName?:groupName,local(fa,"Every schedule has its own time and settings.","هر برنامه ساعت و تنظیمات مستقل دارد."))
        Row{TextButton(onClick={groupName=first?.groupName.orEmpty();icon=first?.icon?:"work";color=first?.color?:0xFF7861C7.toInt();rename=true}){Text(local(fa,"Edit profile","ویرایش پروفایل"))}
            TextButton(onClick={deleteGroup=true}){Text(local(fa,"Delete profile","حذف پروفایل"))}}
        NeoButton(onClick={newId=freshId();copyId=null},modifier=Modifier.fillMaxWidth()){Text(local(fa,"+ Add schedule","+ افزودن ساعت"))}
        if(members.isNotEmpty()){
            NeoOutlinedButton(onClick={appearance=true},modifier=Modifier.fillMaxWidth()){Text(local(fa,"Customize profile alarm screen","شخصی‌سازی صفحه بیدارباش پروفایل"))}
            var enabling by rememberSaveable(groupId){mutableStateOf<Boolean?>(null)}
            ActionPair(local(fa,"Enable all","فعال‌سازی همه"),{enabling=true},local(fa,"Disable all","غیرفعال‌سازی همه"),{enabling=false})
            enabling?.let{enable->
                AlertDialog(onDismissRequest={enabling=null},title={Text(if(enable)local(fa,"Enable all schedules?","همه زنگ‌ها فعال شوند؟")else local(fa,"Disable all schedules?","همه زنگ‌ها غیرفعال شوند؟"))},
                    text={Text(displayNumbers(local(fa,"${members.size} schedules","${members.size} زنگ"),fa))},
                    confirmButton={TextButton(onClick={
                        enabling=null
                        feedback=applyAlarmBatch(members){p->AlarmEngine.saveProfile(c,p.copy(alarm=p.alarm.copy(enabled=enable)),rearmOnce=enable)}.summary(fa)
                    }){Text(local(fa,"Apply","اعمال"))}},dismissButton={TextButton(onClick={enabling=null}){Text(local(fa,"Cancel","انصراف"))}})
            }
            if(members.size>1)NeoOutlinedButton(onClick={share=true},modifier=Modifier.fillMaxWidth()){Text(local(fa,"Apply common settings from a schedule","اعمال تنظیمات مشترک از یک زنگ"))}
            NeoOutlinedButton(onClick={
                val id=freshId()
                members.forEach{p->val copy=p.copy(id=freshId(),groupId=id,groupName=p.groupName+local(fa," copy"," کپی"),alarm=p.alarm.copy(enabled=false),onceDate=null,generation="",legacyAlarmId=null,dateLocked=false)
                    if(save(copy,ChallengeStore.config(c,"p_${p.id}"),ChallengeStore.config(c,"check_p_${p.id}")))
                        runCatching{RingAppearanceStore.copyOverride(c,RingAppearanceStore.alarm(p.id),RingAppearanceStore.alarm(copy.id))}
                }
                runCatching{RingAppearanceStore.copyOverride(c,RingAppearanceStore.group(groupId!!),RingAppearanceStore.group(id))}
                groupId=id
            },modifier=Modifier.fillMaxWidth()){Text(local(fa,"Duplicate profile (disabled)","کپی پروفایل (غیرفعال)"))}
        }
        members.sortedBy{it.alarm.hour*60+it.alarm.minute}.forEach{p->key(p.id){
            AlarmDefinitionCard(fa,p,AlarmEngine.isDefinitionEnabled(c,p),{editing=p.id},{save(p.copy(alarm=p.alarm.copy(enabled=it)),rearmOnce=it,showCountdown=it)},{deleting=p}){closeMenu->
                DropdownMenuItem(text={Text(local(fa,"Copy schedule","کپی ساعت"))},onClick={closeMenu();copyId=p.id;newId=freshId()})
            }
        }}
    }
    if(feedback.isNotBlank())Text(feedback)
    countdownId?.let{id->WakeCountdownNotice(fa,id,onDismiss={countdownId=null},onEdit={countdownId=null;editing=id})}
    if(create||rename)AlertDialog(onDismissRequest={create=false;rename=false},title={Text(local(fa,"Profile details","مشخصات پروفایل"))},text={Column(verticalArrangement=Arrangement.spacedBy(8.dp)){
        OutlinedTextField(groupName,{groupName=it.take(100)},label={Text(local(fa,"Name","نام پروفایل"))},singleLine=true)
        ChoiceMenu(icon,listOf("work","university","holiday","sport","study","custom"),{when(it){"work"->local(fa,"Work","کاری");"university"->local(fa,"University","دانشگاه");"holiday"->local(fa,"Holiday","تعطیل");"sport"->local(fa,"Sport","ورزش");"study"->local(fa,"Study","مطالعه");else->local(fa,"Custom","دلخواه")}}){icon=it}
        Row{listOf(0xFF7861C7,0xFF4779B9,0xFF3B927A,0xFFC58B48,0xFFAD5A77).forEach{x->FilterChip(color==x.toInt(),{color=x.toInt()},label={Text("●",color=Color(x))})}}
        ir.clockapp.core.designsystem.SharedColorField(fa,local(fa,"Custom profile color","رنگ دلخواه پروفایل"),ir.clockapp.core.designsystem.PaletteCatalog.opaque(color),0xff7861c7L,{it?.let{color=it.toInt()}})
    }},confirmButton={TextButton(enabled=groupName.isNotBlank(),onClick={
        if(create){groupId=freshId();newId=freshId()}else feedback=applyAlarmBatch(members){AlarmEngine.saveProfile(c,it.copy(groupName=groupName.trim(),icon=icon,color=color))}.summary(fa)
        create=false;rename=false
    }){Text(local(fa,"Save","ذخیره"))}},dismissButton={TextButton(onClick={create=false;rename=false}){Text(local(fa,"Cancel","انصراف"))}})
    if(share)AlertDialog(onDismissRequest={share=false},title={Text(local(fa,"Choose source schedule","انتخاب زنگ مرجع"))},text={Column{
        Text(local(fa,"Copies sound, challenges, wake checks and skip allowance; times, days and smart windows stay unchanged.","صدا، چالش‌ها، بررسی بیداری و سهمیه را کپی می‌کند؛ ساعت، روزها و بازه هوشمند تغییر نمی‌کنند."))
        members.forEach{p->TextButton(onClick={
            feedback=applyAlarmBatch(members.filterNot{it.id==p.id}){other->
                val a=p.alarm
                AlarmEngine.saveProfile(c,other.copy(alarm=other.alarm.copy(volume=a.volume,rampSeconds=a.rampSeconds,vibrate=a.vibrate,snoozeMinutes=a.snoozeMinutes,timeoutMinutes=a.timeoutMinutes,builtInTone=a.builtInTone),playlistId=p.playlistId,checks=p.checks,skipLimit=p.skipLimit),
                    ChallengeStore.config(c,"p_${p.id}"),ChallengeStore.config(c,"check_p_${p.id}"))
            }.summary(fa);share=false
        }){Text(alarmTime(p.alarm)+" · "+p.title)}}
    }},confirmButton={TextButton(onClick={share=false}){Text(local(fa,"Cancel","انصراف"))}})
    if(deleteGroup||deleting!=null)AlertDialog(onDismissRequest={deleteGroup=false;deleting=null},title={Text(local(fa,"Confirm deletion","تأیید حذف"))},text={Text(if(deleteGroup)first?.groupName.orEmpty()else deleting?.title.orEmpty())},
        confirmButton={TextButton(onClick={
            runCatching{if(deleteGroup){members.forEach{AlarmEngine.deleteProfile(c,it.id)};groupId=null}else deleting?.let{AlarmEngine.deleteProfile(c,it.id)}}.onFailure{feedback=local(fa,"Deletion failed","حذف ناموفق")}
            deleteGroup=false;deleting=null
        }){Text(local(fa,"Delete","حذف"))}},dismissButton={TextButton(onClick={deleteGroup=false;deleting=null}){Text(local(fa,"Cancel","انصراف"))}})
}
