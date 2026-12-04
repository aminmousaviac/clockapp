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
import ir.clockapp.core.designsystem.*
import ir.clockapp.engine.alarm.AlarmEngine
import ir.clockapp.engine.ring.*
import ir.clockapp.feature.music.ChoiceMenu
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

private data class Target(val key:String,val title:String,val group:String?=null)
@Composable fun RingAppearanceScreen(fa:Boolean){
    val c=LocalContext.current
    val rev by AlarmEngine.revision.collectAsState()
    val targets=remember(rev,fa){
        val defs=AlarmEngine.profiles(c)
        listOf(Target(RingAppearanceStore.DEFAULT,local(fa,"Default for all alarms","پیش‌فرض همه زنگ‌ها")))+
            defs.filter{it.groupId!=null}.distinctBy{it.groupId}.map{Target(RingAppearanceStore.group(it.groupId!!),local(fa,"Profile: ","پروفایل: ")+it.groupName)}+
            defs.map{Target(RingAppearanceStore.alarm(it.id),local(fa,"Alarm: ","زنگ: ")+it.title+" · "+String.format(java.util.Locale.ROOT,"%02d:%02d",it.alarm.hour,it.alarm.minute),it.groupId?.let(RingAppearanceStore::group))}+
            AlarmEngine.state(c).alarms.filter{it.profileId==null&&!it.test&&it.timerDurationMs==0L}.map{
                Target(RingAppearanceStore.alarm("legacy-"+it.id),local(fa,"Alarm: ","زنگ: ")+AlarmEngine.label(c,it.id)+" · "+String.format(java.util.Locale.ROOT,"%02d:%02d",it.hour,it.minute))
            }
    }
    var selectedKey by rememberSaveable{mutableStateOf(RingAppearanceStore.DEFAULT)}
    val selected=targets.firstOrNull{it.key==selectedKey}?:targets.first()
    SectionHeading(local(fa,"Alarm screen","ظاهر صفحه بیدارباش"),local(fa,"Independent from the app theme. Preview before saving.","مستقل از تم برنامه؛ پیش از ذخیره پیش‌نمایش را ببین."))
    ChoiceMenu(selected.key,targets.map{it.key},{k->targets.firstOrNull{it.key==k}?.title?:k}){selectedKey=it}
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
    RingSample(fa,o)
    Text(local(fa,"Theme","تم"),style=MaterialTheme.typography.titleMedium)
    ClockPalettes.choices.chunked(3).forEach{row->Row(horizontalArrangement=Arrangement.spacedBy(5.dp)){
        row.forEach{p->OutlinedCard(onClick={o=o.copy(theme=p.theme,background=null,foreground=null,button=null)},modifier=Modifier.weight(1f)){
            Column(Modifier.padding(8.dp),verticalArrangement=Arrangement.spacedBy(4.dp)){
                Box(Modifier.fillMaxWidth().height(22.dp).background(Color(p.background),MaterialTheme.shapes.small)){
                    Box(Modifier.fillMaxWidth(.45f).height(22.dp).background(Color(p.primary),MaterialTheme.shapes.small))
                }
                Text((if(o.theme==p.theme)"✓ "else "")+(if(fa)p.faTitle else p.title),style=MaterialTheme.typography.labelSmall)
            }
        }}
        repeat(3-row.size){Spacer(Modifier.weight(1f))}
    }}
    ColorField(local(fa,"Background color","رنگ پس‌زمینه"),o.background){o=o.copy(background=it)}
    ColorField(local(fa,"Clock/text color","رنگ ساعت و متن"),o.foreground){o=o.copy(foreground=it)}
    ColorField(local(fa,"Button color","رنگ دکمه"),o.button){o=o.copy(button=it)}
    Text(local(fa,"Low-contrast text colors are automatically adjusted for readability.","رنگ متن کم‌کنتراست برای خوانایی خودکار اصلاح می‌شود."),style=MaterialTheme.typography.bodySmall)
    HorizontalDivider()
    Text(local(fa,"Gallery background","تصویر گالری"),style=MaterialTheme.typography.titleMedium)
    Row{Button(enabled=!busy,onClick={picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))}){Text(local(fa,"Choose photo","انتخاب تصویر"))}
        if(o.image!=null)TextButton(onClick={RingAppearanceStore.discardUnused(c,pendingImage);pendingImage=null;o=o.copy(image=null)}){Text(local(fa,"Remove","حذف تصویر"))}}
    if(busy)LinearProgressIndicator(Modifier.fillMaxWidth())
    if(o.image!=null){
        Adjust(local(fa,"Dim image %","تیرگی تصویر ٪"),o.dim,0,85){o=o.copy(dim=it)}
        Adjust(local(fa,"Zoom %","بزرگ‌نمایی ٪"),o.zoom,100,250){o=o.copy(zoom=it)}
        Adjust(local(fa,"Horizontal position","موقعیت افقی"),o.panX,-100,100){o=o.copy(panX=it)}
        Adjust(local(fa,"Vertical position","موقعیت عمودی"),o.panY,-100,100){o=o.copy(panY=it)}
        Text(local(fa,"Zoom above 100% to pan the image.","برای جابه‌جایی تصویر، بزرگ‌نمایی را بیشتر از ۱۰۰٪ کن."),style=MaterialTheme.typography.bodySmall)
    }
    Text(local(fa,"Clock design","طراحی ساعت"),style=MaterialTheme.typography.titleMedium)
    ChoiceMenu(o.style,RingClockStyle.entries.toList(),{when(it){RingClockStyle.DIGITAL->local(fa,"Digital","دیجیتال");RingClockStyle.FLIP->local(fa,"Flip","ورقه‌ای");RingClockStyle.MINIMAL->local(fa,"Minimal","مینیمال")}}){o=o.copy(style=it)}
    ChoiceMenu(o.position,RingClockPosition.entries.toList(),{when(it){RingClockPosition.TOP->local(fa,"Top","بالا");RingClockPosition.CENTER->local(fa,"Center","وسط");RingClockPosition.BOTTOM->local(fa,"Bottom","پایین")}}){o=o.copy(position=it)}
    ChoiceMenu(o.font,RingClockFont.entries.toList(),{when(it){RingClockFont.APP->local(fa,"Vazirmatn","وزیرمتن");RingClockFont.SYSTEM->local(fa,"System","سیستم");RingClockFont.MONO->local(fa,"Monospace","ثابت‌عرض")}}){o=o.copy(font=it)}
    Adjust(local(fa,"Clock size","اندازه ساعت"),o.size,40,100){o=o.copy(size=it)}
    SwitchRow(local(fa,"Rounded buttons","دکمه‌های گرد"),o.rounded){o=o.copy(rounded=it)}
    SwitchRow(local(fa,"Show date","نمایش تاریخ"),o.date){o=o.copy(date=it)}
    SwitchRow(local(fa,"Show music","نمایش موسیقی"),o.track){o=o.copy(track=it)}
    SwitchRow(local(fa,"Show remaining alarms","نمایش زنگ‌های باقی‌مانده"),o.remaining){o=o.copy(remaining=it)}
    Button(enabled=!busy,onClick={
        runCatching{RingAppearanceStore.save(c,scopeKey,o)}.onSuccess{
            val old=saved?.image;saved=o;pendingImage=null;RingAppearanceStore.discardUnused(c,old)
            message=local(fa,"Appearance saved","ظاهر ذخیره شد")
        }.onFailure{message=local(fa,"Save failed","ذخیره ناموفق")}
    },modifier=Modifier.fillMaxWidth().heightIn(min=52.dp)){Text(local(fa,"Save appearance","ذخیره ظاهر"))}
    OutlinedButton(enabled=!busy,onClick={
        runCatching{RingAppearanceStore.clear(c,scopeKey)}.onSuccess{
            val old=saved?.image;saved=null;o=RingAppearanceStore.resolve(c,scopeKey,groupKey)
            RingAppearanceStore.discardUnused(c,old);RingAppearanceStore.discardUnused(c,pendingImage);pendingImage=null
            message=local(fa,"Restored default / inherited appearance","ظاهر پیش‌فرض یا مشترک بازیابی شد")
        }.onFailure{message=local(fa,"Reset failed","بازنشانی ناموفق")}
    },modifier=Modifier.fillMaxWidth()){Text(local(fa,"Reset / use inherited appearance","بازنشانی / استفاده از ظاهر مشترک"))}
    if(message.isNotBlank())Text(message)
}
@Composable private fun ColorField(label:String,value:Long?,change:(Long?)->Unit){
    var raw by remember(value){mutableStateOf(value?.let{String.format(java.util.Locale.ROOT,"%06X",it and 0xFFFFFF)}?:"")}
    Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)){
        OutlinedTextField(raw,{v->raw=v.filter{it.isDigit()||it.uppercaseChar() in 'A'..'F'}.take(6);if(raw.length==6)raw.toLongOrNull(16)?.let{change(it or 0xFF000000L)}},
            label={Text(label)},placeholder={Text("RRGGBB")},singleLine=true,modifier=Modifier.weight(1f))
        TextButton(onClick={raw="";change(null)}){Text("↺")}
    }
}
@Composable private fun Adjust(label:String,value:Int,min:Int,max:Int,change:(Int)->Unit){
    Row{Text(label,Modifier.weight(1f));Text(value.toString())}
    Slider(value.toFloat(),{change(it.roundToInt())},valueRange=min.toFloat()..max.toFloat())
}
@Composable private fun SwitchRow(label:String,value:Boolean,change:(Boolean)->Unit){
    Row(Modifier.fillMaxWidth().heightIn(min=48.dp),verticalAlignment=Alignment.CenterVertically){Text(label,Modifier.weight(1f));Switch(value,change)}
}
