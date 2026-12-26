package ir.clockapp.feature.settings


import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import ir.clockapp.LanguageOptions
import ir.clockapp.core.designsystem.*
import ir.clockapp.core.model.*
import ir.clockapp.ClockApplication
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.launch
import java.util.UUID

@Composable fun AppearanceScreen(fa:Boolean,current:AppTheme,onTheme:(AppTheme)->Unit,onLanguage:(AppLanguage)->Unit,custom:CustomPalette?,onCustom:(CustomPalette)->Unit){
    val context=LocalContext.current
    val store=(context.applicationContext as ClockApplication).settings
    val saved by store.savedThemes.collectAsState(initial=emptyList())
    val scope=rememberCoroutineScope()
    var message by rememberSaveable{mutableStateOf("")}
    Text(local(fa,"Choose a ready theme or build your own. Tapping a theme applies it immediately.","یک پوسته آماده انتخاب کن یا پوسته دلخواه بساز؛ لمس پوسته آن را بلافاصله اعمال می‌کند."),style=MaterialTheme.typography.bodySmall)
    Text(local(fa,"Interface language","زبان رابط"),style=MaterialTheme.typography.titleMedium)
    LanguageOptions(fa,onLanguage)
    SectionHeading(local(fa,"Themes","پوسته‌ها"))
    val system=ClockPalettes.resolve(AppTheme.SYSTEM,isSystemInDarkTheme())
    val active=ClockPalettes.resolve(current,isSystemInDarkTheme()).theme
    ThemeCard(Dawn.palette(Dawn.light),local(fa,"Quiet Dawn · Light","سپیده آرام · روشن"),custom==Dawn.light,Modifier.fillMaxWidth()){onCustom(Dawn.light)}
    ThemeCard(Dawn.palette(Dawn.night),local(fa,"Quiet Dawn · Dark","سپیده آرام · تیره"),custom==Dawn.night,Modifier.fillMaxWidth()){onCustom(Dawn.night)}
    ThemeCard(system,local(fa,"Follow system","هماهنگ با سیستم"),custom==null&&current==AppTheme.SYSTEM,Modifier.fillMaxWidth()){onTheme(AppTheme.SYSTEM)}
    DisclosureSection(local(fa,"Choose a ready theme","انتخاب پوسته آماده"),if(custom!=null)local(fa,"Custom theme","پوسته اختصاصی")else if(current==AppTheme.SYSTEM)local(fa,"Follow system","تابع سیستم")else ClockPalettes.choices.firstOrNull{it.theme==active}?.let{if(fa)it.faTitle else it.title}.orEmpty()){
    BoxWithConstraints(Modifier.fillMaxWidth()){
        val columns=SepidehLayoutPolicy.columns(maxWidth.value,androidx.compose.ui.platform.LocalDensity.current.fontScale,if(maxWidth>=540.dp)3 else 2)
        Column(verticalArrangement=Arrangement.spacedBy(10.dp)){
            ClockPalettes.choices.chunked(columns).forEach{group->
                Row(horizontalArrangement=Arrangement.spacedBy(10.dp)){
                    group.forEach{p->ThemeCard(p,if(fa)p.faTitle else p.title,custom==null&&current!=AppTheme.SYSTEM&&active==p.theme,Modifier.weight(1f)){onTheme(p.theme)}}
                    repeat(columns-group.size){Spacer(Modifier.weight(1f))}
                }
            }
        }
    }
    }
    var edit by rememberSaveable{mutableStateOf(false)}
    var editId by rememberSaveable{mutableStateOf<String?>(null)}
    var renameId by rememberSaveable{mutableStateOf<String?>(null)}
    var deleteId by rememberSaveable{mutableStateOf<String?>(null)}
    var name by rememberSaveable{mutableStateOf("")}
    var reset by rememberSaveable{mutableStateOf(false)}
    var naming by rememberSaveable{mutableStateOf(false)}
    var pending by rememberSaveable{mutableStateOf<String?>(null)}
    fun saveTheme(p:SavedTheme,apply:Boolean){scope.launch{
        runCatching{store.saveTheme(p,apply)}.onSuccess{message=local(fa,"Theme saved","تم ذخیره شد")}.onFailure{message=local(fa,"Unable to save theme","ذخیره تم ناموفق بود")}
    }}
    HorizontalDivider()
    Text(local(fa,"Personal themes","پوسته‌های من"),style=MaterialTheme.typography.titleMedium)
    NeoButton(onClick={editId=null;edit=true},modifier=Modifier.fillMaxWidth()){Text(local(fa,"Create custom theme","ساخت پوسته دلخواه"))}
    if(message.isNotBlank())Text(message,style=MaterialTheme.typography.bodySmall)
    DisclosureSection(local(fa,"Saved themes","پوسته‌های ذخیره‌شده"),local(fa,"${saved.size} saved","${saved.size} ذخیره‌شده")){
        if(saved.isEmpty())Text(local(fa,"No saved themes.","پوسته‌ای ذخیره نشده است."),style=MaterialTheme.typography.bodySmall)
        saved.forEach{p->key(p.id){
            var menu by remember{mutableStateOf(false)}
            Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){
                ThemeCard(Dawn.palette(p.palette),p.name,custom==p.palette,Modifier.weight(1f)){onCustom(p.palette)}
                Box{
                    IconButton(onClick={menu=true}){Icon(Icons.Default.MoreVert,contentDescription=local(fa,"Theme actions","گزینه‌های پوسته"))}
                    DropdownMenu(menu,{menu=false}){
                        DropdownMenuItem(text={Text(local(fa,"Edit","ویرایش"))},onClick={menu=false;editId=p.id;edit=true})
                        DropdownMenuItem(text={Text(local(fa,"Rename","تغییر نام"))},onClick={menu=false;renameId=p.id;name=p.name})
                        DropdownMenuItem(text={Text(local(fa,"Copy","کپی"))},enabled=saved.size<SavedThemesCodec.LIMIT,onClick={menu=false;saveTheme(p.copy(id=UUID.randomUUID().toString(),name=(p.name.take(90)+local(fa," copy"," کپی")).take(100)),false)})
                        DropdownMenuItem(text={Text(local(fa,"Delete","حذف"),color=MaterialTheme.colorScheme.error)},onClick={menu=false;deleteId=p.id})
                    }
                }
            }
        }}
    }
    if(edit)CustomThemeEditor(fa,saved.firstOrNull{it.id==editId}?.palette?:custom?:CustomPalette(),onClose={edit=false},onSave={p->
        val existing=saved.firstOrNull{it.id==editId}
        if(existing!=null){saveTheme(existing.copy(palette=p),true);edit=false}
        else {pending=p.encode();name="";edit=false;naming=true}
    })
    if(naming||renameId!=null)AlertDialog(onDismissRequest={naming=false;renameId=null;pending=null},title={Text(local(fa,"Theme name","نام تم"))},
        text={OutlinedTextField(name,{name=it.take(100)},singleLine=true,label={Text(local(fa,"Name","نام"))})},
        confirmButton={TextButton(enabled=name.isNotBlank()&&(!naming||saved.size<SavedThemesCodec.LIMIT),onClick={
            if(naming){pending?.let{CustomPalette.decode(it)}?.let{saveTheme(SavedTheme(UUID.randomUUID().toString(),name.trim(),it),true)}}
            else saved.firstOrNull{it.id==renameId}?.let{saveTheme(it.copy(name=name.trim()),false)}
            naming=false;renameId=null;pending=null
        }){Text(local(fa,"Save","ذخیره"))}},
        dismissButton={TextButton(onClick={naming=false;renameId=null;pending=null}){Text(local(fa,"Cancel","انصراف"))}})
    saved.firstOrNull{it.id==deleteId}?.let{p->AlertDialog(onDismissRequest={deleteId=null},title={Text(local(fa,"Delete saved theme?","تم ذخیره‌شده حذف شود؟"))},
        text={Text(local(fa,"The current appearance will not change.","ظاهر فعلی برنامه تغییر نمی‌کند."))},
        confirmButton={TextButton(onClick={deleteId=null;scope.launch{runCatching{store.deleteTheme(p.id)}.onFailure{message=local(fa,"Delete failed","حذف ناموفق بود")}}}){Text(local(fa,"Delete","حذف"))}},
        dismissButton={TextButton(onClick={deleteId=null}){Text(local(fa,"Cancel","انصراف"))}})}
    NeoOutlinedButton(onClick={reset=true},modifier=Modifier.fillMaxWidth()){Text(local(fa,"Reset active app theme","بازگشت به تم پیش‌فرض برنامه"))}
    if(reset)AlertDialog(onDismissRequest={reset=false},title={Text(local(fa,"Reset appearance?","ظاهر به حالت اولیه برگردد؟"))},
        text={Text(local(fa,"Follow the system theme again. Saved themes, widget styles and alarm screen appearance are kept.","تم برنامه دوباره تابع سیستم می‌شود. تم‌های ذخیره‌شده، ویجت و ظاهر صفحه بیدارباش حفظ می‌شوند."))},
        confirmButton={TextButton(onClick={reset=false;onTheme(AppTheme.SYSTEM)}){Text(local(fa,"Reset","بازنشانی"))}},dismissButton={TextButton(onClick={reset=false}){Text(local(fa,"Cancel","انصراف"))}})
}
@Composable private fun ThemeCard(p:ClockPalette,title:String,active:Boolean,modifier:Modifier,onClick:()->Unit){
    OutlinedCard(onClick=onClick,modifier=modifier.semantics{selected=active},
        border=androidx.compose.foundation.BorderStroke(if(active)2.dp else 1.dp,if(active)MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant)){
        Column(Modifier.padding(10.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){
            Column(Modifier.fillMaxWidth().background(Color(p.background),MaterialTheme.shapes.small).padding(10.dp),verticalArrangement=Arrangement.spacedBy(6.dp)){
                Text("07:20",style=MaterialTheme.typography.headlineSmall,color=Color(p.onSurface))
                Box(Modifier.fillMaxWidth().height(18.dp).background(Color(p.surface),MaterialTheme.shapes.extraSmall)){
                    Box(Modifier.fillMaxWidth(.65f).height(18.dp).background(Color(p.primary),MaterialTheme.shapes.extraSmall))
                }
            }
            Row(verticalAlignment=Alignment.CenterVertically){
                Text(title,Modifier.weight(1f),style=MaterialTheme.typography.titleSmall)
                if(active)Text("✓",color=MaterialTheme.colorScheme.primary)
            }
        }
    }
}
