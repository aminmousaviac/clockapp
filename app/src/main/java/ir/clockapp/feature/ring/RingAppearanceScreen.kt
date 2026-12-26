package ir.clockapp.feature.ring

import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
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
import ir.clockapp.engine.alarm.AlarmEngine
import ir.clockapp.engine.challenge.*
import ir.clockapp.engine.ring.*
import ir.clockapp.feature.music.ChoiceMenu
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt
import java.util.UUID

private data class Target(val key:String,val title:String,val group:String?=null)
@Composable fun RingAppearanceScreen(fa:Boolean){
    val c=LocalContext.current
    val rev by AlarmEngine.revision.collectAsState()
    var retry by remember{mutableIntStateOf(0)}
    val loaded=remember(rev,fa,retry){runCatching{
        val defs=AlarmEngine.profiles(c)
        listOf(Target(RingAppearanceStore.DEFAULT,local(fa,"Default for all alarms","پیش‌فرض همه زنگ‌ها")))+
            defs.filter{it.groupId!=null}.distinctBy{it.groupId}.map{Target(RingAppearanceStore.group(it.groupId!!),local(fa,"Profile: ","پروفایل: ")+it.groupName)}+
            defs.map{Target(RingAppearanceStore.alarm(it.id),local(fa,"Alarm: ","زنگ: ")+it.title+" · "+String.format(java.util.Locale.ROOT,"%02d:%02d",it.alarm.hour,it.alarm.minute),it.groupId?.let(RingAppearanceStore::group))}+
            AlarmEngine.state(c).alarms.filter{it.profileId==null&&!it.test&&it.timerDurationMs==0L}.map{
                Target(RingAppearanceStore.alarm("legacy-"+it.id),local(fa,"Alarm: ","زنگ: ")+AlarmEngine.label(c,it.id)+" · "+String.format(java.util.Locale.ROOT,"%02d:%02d",it.hour,it.minute))
            }
    }}
    val targets=loaded.getOrNull()
    if(targets==null){
        StatusNotice(NoticeKind.ERROR,local(fa,"Alarm information unavailable","اطلاعات زنگ در دسترس نیست"),
            local(fa,"Saved looks were not reset. Retry before choosing which alarms to edit.","ظاهرهای ذخیره‌شده بازنشانی نشده‌اند؛ پیش از انتخاب زنگ دوباره تلاش کن."),
            local(fa,"Retry","تلاش مجدد"),{retry++})
        return
    }
    var selectedKey by rememberSaveable{mutableStateOf(RingAppearanceStore.DEFAULT)}
    val selected=targets.firstOrNull{it.key==selectedKey}?:targets.first()
    SettingsGroup(local(fa,"Appearance applies to","ظاهر برای"),selected.title){
        GoalChoice(local(fa,"Default look","ظاهر مشترک"),local(fa,"Used unless an alarm or profile has its own look.","برای زنگ‌هایی که ظاهر اختصاصی ندارند."),selected.key==RingAppearanceStore.DEFAULT,{selectedKey=RingAppearanceStore.DEFAULT})
        if(targets.size>1)DisclosureSection(local(fa,"Choose a specific profile or alarm","انتخاب پروفایل یا زنگ اختصاصی"),
            if(selected.key==RingAppearanceStore.DEFAULT)local(fa,"Optional","اختیاری")else selected.title){
            ChoiceMenu(selected.key,targets.map{it.key},{k->targets.firstOrNull{it.key==k}?.title?:k}){selectedKey=it}
        }
    }
    key(selected.key){RingAppearanceEditor(fa,selected.key,selected.group)}
}
@Composable fun RingAppearanceEditor(fa:Boolean,scopeKey:String,groupKey:String?=null){
    val c=LocalContext.current
    val scope=rememberCoroutineScope()
    var saved by remember(scopeKey){mutableStateOf(RingAppearanceStore.explicit(c,scopeKey))}
    var o by remember(scopeKey){mutableStateOf(RingAppearanceStore.resolve(c,scopeKey,groupKey))}
    var busy by remember{mutableStateOf(false)}
    var message by remember{mutableStateOf("")}
    var pendingImage by remember{mutableStateOf<String?>(null)}
    var preview by rememberSaveable{mutableStateOf(false)}
    var resetConfirm by rememberSaveable(scopeKey){mutableStateOf(false)}
    var looks by remember{mutableStateOf(RingAppearanceStore.looks(c))}
    var lookId by rememberSaveable{mutableStateOf<String?>(null)}
    var deleteId by rememberSaveable{mutableStateOf<String?>(null)}
    var lookName by rememberSaveable{mutableStateOf("")}
    fun refreshLooks(){looks=RingAppearanceStore.looks(c)}
    fun saveLook(v:SavedRingLook){runCatching{RingAppearanceStore.saveLook(c,v)}.onSuccess{refreshLooks();message=local(fa,"Look saved","ظاهر ذخیره شد")}.onFailure{message=local(fa,"Save failed","ذخیره ناموفق")}}
    val latestPending by rememberUpdatedState(pendingImage)
    DisposableEffect(scopeKey){onDispose{RingAppearanceStore.discardUnused(c,latestPending)}}
    val picker=rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()){uri->
        if(uri!=null)scope.launch{
            busy=true
            try{
                val name=withContext(Dispatchers.IO){RingAppearanceStore.importImage(c,uri)}
                RingAppearanceStore.discardUnused(c,pendingImage);pendingImage=name
                o=o.copy(image=name);message=""
            }catch(e:kotlinx.coroutines.CancellationException){throw e}
            catch(_:Exception){message=local(fa,"Unable to import photo","وارد کردن تصویر ناموفق بود")}
            finally{busy=false}
        }
    }
    if(scopeKey!=RingAppearanceStore.DEFAULT)Text(if(saved==null)local(fa,"Using inherited appearance","در حال استفاده از ظاهر مشترک")else local(fa,"Custom appearance enabled","ظاهر اختصاصی فعال است"),style=MaterialTheme.typography.labelMedium)
    TaskPanel(local(fa,"Alarm look preview","پیش‌نمایش ظاهر زنگ"),local(fa,"Save appearance applies this draft independently of the alarm editor. Preview does not ring.","ذخیره ظاهر، این پیش‌نویس را مستقل از ویرایش زنگ اعمال می‌کند؛ پیش‌نمایش زنگ واقعی نیست.")){
        RingSample(fa,o)
        NeoButton(enabled=!busy,onClick={preview=true},modifier=Modifier.fillMaxWidth().heightIn(min=52.dp)){Text(local(fa,"Open full-screen preview","پیش‌نمایش تمام‌صفحه"))}
    }
    if(preview){
        val id=scopeKey.removePrefix("alarm:")
        val p=AlarmEngine.profiles(c).firstOrNull{it.id==id||scopeKey==RingAppearanceStore.group(it.groupId.orEmpty())}
        val legacy=id.removePrefix("legacy-").toLongOrNull()?.takeIf{scopeKey.startsWith("alarm:legacy-")}
        val cfg=if(p!=null)ChallengeStore.config(c,"p_${p.id}")else if(legacy!=null)ChallengeStore.config(c,"a_$legacy")else ChallengeConfig()
        val check=p?.let{ChallengeStore.config(c,"check_p_${it.id}")}?:ChallengeConfig()
        RingPreview(fa,o,cfg,check,p?.title?:legacy?.let{AlarmEngine.label(c,it)}.orEmpty(),p?.greeting,p?.alarm?.snoozeMinutes?:5,p?.skipLimit?:3,p?.checks?.responseSeconds?:60,(p?.window?.count?:1)-1,(p?.window?.count?:1)>1){preview=false}
    }
    DisclosureSection(local(fa,"Saved looks","ظاهرهای ذخیره‌شده"),local(fa,"${looks.size} saved","${looks.size} ذخیره‌شده")){
    Text(local(fa,"Apply a copy to this draft, then save. Other alarms do not change.","یک نسخه را به این پیش‌نویس اعمال و سپس ذخیره کن؛ سایر زنگ‌ها تغییر نمی‌کنند."),style=MaterialTheme.typography.bodySmall)
    NeoOutlinedButton(enabled=!busy&&looks.size<RingAppearanceStore.LOOK_LIMIT,onClick={lookId="";lookName=""},modifier=Modifier.fillMaxWidth()){Text(local(fa,"+ Save draft as a look","+ ذخیره پیش‌نویس به‌عنوان ظاهر"))}
    looks.forEach{v->
        NeoPanel(Modifier.fillMaxWidth()){
            Column(Modifier.padding(10.dp),verticalArrangement=Arrangement.spacedBy(4.dp)){
                Text(v.name,style=MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement=Arrangement.spacedBy(5.dp)){
                    listOf(v.appearance.bg,v.appearance.accent,v.appearance.requestedInk).forEach{color->Box(Modifier.size(24.dp).background(Color(color),MaterialTheme.shapes.small))}
                }
                Row(horizontalArrangement=Arrangement.spacedBy(4.dp)){
                    TextButton(onClick={
                        if(pendingImage!=v.appearance.image)RingAppearanceStore.discardUnused(c,pendingImage)
                        pendingImage=null;o=v.appearance
                    },modifier=Modifier.weight(1f)){Text(local(fa,"Apply","اعمال"))}
                    TextButton(onClick={lookId=v.id;lookName=v.name},modifier=Modifier.weight(1f)){Text(local(fa,"Update","به‌روزرسانی"))}
                    TextButton(onClick={deleteId=v.id},modifier=Modifier.weight(1f)){Text(local(fa,"Delete","حذف"))}
                }
            }
        }
    }
    }
    lookId?.let{id->AlertDialog(onDismissRequest={lookId=null},title={Text(local(fa,"Save current draft as a look","ذخیره ظاهر فعلی"))},
        text={Column{if(id.isNotEmpty())Text(local(fa,"Replace the library look with this draft; existing alarms keep their copies.","ظاهر کتابخانه با پیش‌نویس فعلی جایگزین می‌شود؛ زنگ‌های قبلی بدون تغییر می‌مانند."))
            OutlinedTextField(lookName,{lookName=it.take(100)},label={Text(local(fa,"Name","نام"))},singleLine=true)}},
        confirmButton={TextButton(enabled=lookName.isNotBlank(),onClick={saveLook(SavedRingLook(id.ifEmpty{UUID.randomUUID().toString()},lookName.trim(),o));lookId=null}){Text(local(fa,"Save","ذخیره"))}},
        dismissButton={TextButton(onClick={lookId=null}){Text(local(fa,"Cancel","انصراف"))}})}
    looks.firstOrNull{it.id==deleteId}?.let{v->AlertDialog(onDismissRequest={deleteId=null},title={Text(local(fa,"Delete look?","ظاهر حذف شود؟"))},
        text={Text(local(fa,"Existing saved alarm appearances are kept.","ظاهر زنگ‌های ذخیره‌شده حفظ می‌شود."))},
        confirmButton={TextButton(onClick={
            runCatching{RingAppearanceStore.deleteLook(c,v.id,o.image)}.onSuccess{if(v.appearance.image==o.image)pendingImage=o.image;refreshLooks()}.onFailure{message=local(fa,"Delete failed","حذف ناموفق")};deleteId=null
        }){Text(local(fa,"Delete","حذف"))}},dismissButton={TextButton(onClick={deleteId=null}){Text(local(fa,"Cancel","انصراف"))}})}

    DisclosureSection(local(fa,"Colors","رنگ‌ها")){
    fun applyPalette(p:PaletteColors){o=o.copy(background=p.background,foreground=p.text(),button=p.accent)}
    SharedPaletteGrid(fa,PaletteCatalog.all,active={p->o.bg==p.colors.background&&o.accent==p.colors.accent&&o.requestedInk==p.colors.text()}){p->
        if(p.theme!=null)o=o.copy(theme=p.theme,background=null,foreground=null,button=null)else applyPalette(p.colors)
    }
    SharedPaletteLibrary(fa,PaletteColors(o.bg,o.palette.surface,o.accent,o.requestedInk),::applyPalette)
    SharedColorField(fa,local(fa,"Background color","رنگ پس‌زمینه"),o.background,o.palette.background,{o=o.copy(background=it)},allowReset=true)
    SharedColorField(fa,local(fa,"Clock/text color","رنگ ساعت و متن"),o.foreground,o.palette.onSurface,{o=o.copy(foreground=it)},allowReset=true)
    SharedColorField(fa,local(fa,"Button color","رنگ دکمه"),o.button,o.palette.primary,{o=o.copy(button=it)},allowReset=true)
    Text(local(fa,"Low-contrast text colors are automatically adjusted for readability.","رنگ متن کم‌کنتراست برای خوانایی خودکار اصلاح می‌شود."),style=MaterialTheme.typography.bodySmall)
    }
    DisclosureSection(local(fa,"Background photo","تصویر پس‌زمینه"),if(o.image==null)local(fa,"No photo","بدون تصویر")else local(fa,"Custom photo","تصویر دلخواه")){
    Row{NeoButton(enabled=!busy,onClick={picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))}){Text(local(fa,"Choose photo","انتخاب تصویر"))}
        if(o.image!=null)TextButton(onClick={RingAppearanceStore.discardUnused(c,pendingImage);pendingImage=null;o=o.copy(image=null)}){Text(local(fa,"Remove","حذف تصویر"))}}
    if(busy)LinearProgressIndicator(Modifier.fillMaxWidth())
    if(o.image!=null){
        Adjust(local(fa,"Dim image %","تیرگی تصویر ٪"),o.dim,0,85){o=o.copy(dim=it)}
        if(android.os.Build.VERSION.SDK_INT>=31)Adjust(local(fa,"Image blur","محوشدگی تصویر"),o.blur,0,24){o=o.copy(blur=it)}
        else Text(local(fa,"Live image blur requires Android 12 or later.","محوشدگی زنده تصویر به اندروید ۱۲ یا بالاتر نیاز دارد."),style=MaterialTheme.typography.bodySmall)
        Adjust(local(fa,"Zoom %","بزرگ‌نمایی ٪"),o.zoom,100,250){o=o.copy(zoom=it)}
        Adjust(local(fa,"Horizontal position","موقعیت افقی"),o.panX,-100,100){o=o.copy(panX=it)}
        Adjust(local(fa,"Vertical position","موقعیت عمودی"),o.panY,-100,100){o=o.copy(panY=it)}
        Text(local(fa,"Zoom above 100% to pan the image.","برای جابه‌جایی تصویر، بزرگ‌نمایی را بیشتر از ۱۰۰٪ کن."),style=MaterialTheme.typography.bodySmall)
    }
    }
    DisclosureSection(local(fa,"Clock design","طراحی ساعت")){
    ChoiceMenu(o.style,RingClockStyle.entries.toList(),{when(it){RingClockStyle.DIGITAL->local(fa,"Digital","دیجیتال");RingClockStyle.FLIP->local(fa,"Flip","ورقه‌ای");RingClockStyle.MINIMAL->local(fa,"Minimal","مینیمال")}}){o=o.copy(style=it)}
    ChoiceMenu(o.position,RingClockPosition.entries.toList(),{when(it){RingClockPosition.TOP->local(fa,"Top","بالا");RingClockPosition.CENTER->local(fa,"Center","وسط");RingClockPosition.BOTTOM->local(fa,"Bottom","پایین")}}){o=o.copy(position=it)}
    ChoiceMenu(o.font,RingClockFont.entries.toList(),{when(it){RingClockFont.APP->local(fa,"Vazirmatn","وزیرمتن");RingClockFont.SYSTEM->local(fa,"System","سیستم");RingClockFont.MONO->local(fa,"Monospace","ثابت‌عرض")}}){o=o.copy(font=it)}
    Adjust(local(fa,"Clock size","اندازه ساعت"),o.size,40,100){o=o.copy(size=it)}
    }
    DisclosureSection(local(fa,"Buttons & challenge","دکمه‌ها و چالش")){
    SwitchRow(local(fa,"Rounded buttons","دکمه‌های گرد"),o.rounded){o=o.copy(rounded=it)}
    Text(local(fa,"Button layout","چیدمان دکمه‌ها"),style=MaterialTheme.typography.titleSmall)
    ChoiceMenu(o.buttonLayout,RingButtonLayout.entries.toList(),{if(it==RingButtonLayout.STACKED)local(fa,"Stacked","زیر هم")else local(fa,"Compact","فشرده")}){o=o.copy(buttonLayout=it)}
    Text(local(fa,"Challenge display","نمایش چالش"),style=MaterialTheme.typography.titleSmall)
    ChoiceMenu(o.challengeLayout,RingChallengeLayout.entries.toList(),{if(it==RingChallengeLayout.WITH_CLOCK)local(fa,"With clock","همراه ساعت")else local(fa,"Focused challenge","تمرکز روی چالش")}){o=o.copy(challengeLayout=it)}

    Adjust(local(fa,"Button height","ارتفاع دکمه"),o.buttonSize,52,88){o=o.copy(buttonSize=it)}
    Adjust(local(fa,"Button text size","اندازه متن دکمه"),o.buttonTextSize,14,24){o=o.copy(buttonTextSize=it)}
    }
    DisclosureSection(local(fa,"Text & information","متن و اطلاعات")){
    GreetingControls(fa,o.greeting,false){it?.let{o=o.copy(greeting=it)}}
    Adjust(local(fa,"Greeting size","اندازه عنوان"),o.titleSize,14,36){o=o.copy(titleSize=it)}
    SwitchRow(local(fa,"Show alarm name","نمایش نام زنگ"),o.labelVisible){o=o.copy(labelVisible=it)}
    SwitchRow(local(fa,"Show greeting / title","نمایش عنوان و خوشامدگویی"),o.titleVisible){o=o.copy(titleVisible=it)}
    SwitchRow(local(fa,"Show date","نمایش تاریخ"),o.date){o=o.copy(date=it)}
    SwitchRow(local(fa,"Show music","نمایش موسیقی"),o.track){o=o.copy(track=it)}
    SwitchRow(local(fa,"Show remaining alarms","نمایش زنگ‌های باقی‌مانده"),o.remaining){o=o.copy(remaining=it)}
    }
    NeoButton(enabled=!busy,onClick={
        runCatching{RingAppearanceStore.save(c,scopeKey,o)}.onSuccess{
            val old=saved?.image;saved=o;pendingImage=null;RingAppearanceStore.discardUnused(c,old)
            message=local(fa,"Appearance saved","ظاهر ذخیره شد")
        }.onFailure{message=local(fa,"Save failed","ذخیره ناموفق")}
    },modifier=Modifier.fillMaxWidth().heightIn(min=52.dp)){Text(local(fa,"Save appearance","ذخیره ظاهر"))}
    NeoOutlinedButton(enabled=!busy,onClick={resetConfirm=true},modifier=Modifier.fillMaxWidth()){Text(local(fa,"Reset / use inherited appearance","بازنشانی / استفاده از ظاهر مشترک"))}
    if(resetConfirm)AlertDialog(onDismissRequest={resetConfirm=false},title={Text(local(fa,"Reset this appearance?","این ظاهر بازنشانی شود؟"))},
        text={Text(local(fa,"This changes the saved look for this scope immediately. Other saved looks remain.","ظاهر ذخیره‌شده این محدوده بلافاصله بازنشانی می‌شود؛ سایر ظاهرهای ذخیره‌شده باقی می‌مانند."))},
        confirmButton={TextButton(enabled=!busy,onClick={
            resetConfirm=false
            runCatching{RingAppearanceStore.clear(c,scopeKey)}.onSuccess{
                val old=saved?.image;saved=null;o=RingAppearanceStore.resolve(c,scopeKey,groupKey)
                RingAppearanceStore.discardUnused(c,old);RingAppearanceStore.discardUnused(c,pendingImage);pendingImage=null
                message=local(fa,"Restored default / inherited appearance","ظاهر پیش‌فرض یا مشترک بازیابی شد")
            }.onFailure{message=local(fa,"Reset failed","بازنشانی ناموفق")}
        }){Text(local(fa,"Reset","بازنشانی"))}},dismissButton={TextButton(onClick={resetConfirm=false}){Text(local(fa,"Cancel","انصراف"))}})
    if(message.isNotBlank())Text(message)
}
@Composable private fun Adjust(label:String,value:Int,min:Int,max:Int,change:(Int)->Unit){
    Row{Text(label,Modifier.weight(1f));Text(value.toString())}
    Slider(value.toFloat(),{change(it.roundToInt())},valueRange=min.toFloat()..max.toFloat())
}
@Composable private fun SwitchRow(label:String,value:Boolean,change:(Boolean)->Unit){
    Row(Modifier.fillMaxWidth().heightIn(min=48.dp),verticalAlignment=Alignment.CenterVertically){Text(label,Modifier.weight(1f));Switch(value,change,modifier=Modifier.semantics{contentDescription=label})}
}
