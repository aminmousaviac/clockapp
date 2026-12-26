package ir.clockapp.feature.challenges

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.ui.Alignment
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import ir.clockapp.engine.challenge.*
import ir.clockapp.core.designsystem.*
import java.util.UUID

/** Three explicit choices; selection only changes the enclosing alarm draft. */
@Composable internal fun ChallengeChoice(fa:Boolean,value:ChallengeConfig,onClose:()->Unit,onChoose:(ChallengeConfig)->Unit){
    val c=LocalContext.current
    var page by rememberSaveable{mutableStateOf("choice")}
    var quickKind by rememberSaveable{mutableStateOf<String?>(null)}
    var library by remember{mutableStateOf(ChallengeStore.playlists(c))}
    var pendingId by rememberSaveable{mutableStateOf<String?>(null)}
    fun refresh(){library=ChallengeStore.playlists(c)}
    if(page=="custom"){
        val initial=quickKind?.let{QuickChallenge.select(value,ChallengeKind.valueOf(it))}?:value.copy(sourcePlaylistId=null)
        ChallengeEditor(fa,initial,onClose={page="choice";quickKind=null},onSave=onChoose)
        return
    }
    if(page=="library"){
        ChallengeFullPage(ct(fa,"Challenge playlists","پلی‌لیست‌های چالش"),fa,{refresh();page="choice"}){
            Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(bottom=24.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
                ChallengePlaylistLibrary(fa,onChanged=::refresh)
            }
        }
        return
    }
    val active=ChallengeStore.targets(c).filter{it.active}.map{it.id}.toSet()
    ChallengeFullPage(ct(fa,"Choose challenge","انتخاب چالش"),fa,onClose){
        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(bottom=24.dp),verticalArrangement=Arrangement.spacedBy(10.dp)){
            GoalChoice(ct(fa,"No challenge","بدون چالش"),ct(fa,"Stop the alarm without a task","قطع زنگ بدون انجام چالش"),!value.enabled,{onChoose(ChallengeConfig())})
            SettingsGroup(ct(fa,"Choose a task","یک چالش انتخاب کن"),ct(fa,"Review the requirement before saving; existing details are kept.","پیش از ذخیره، شرط انجام را بررسی کن؛ جزئیات قبلی حفظ می‌شوند.")){
                Column(verticalArrangement=Arrangement.spacedBy(6.dp)){
                    ChallengeKind.entries.forEach{k->
                        GoalChoice(kindName(k,fa),kindHint(k,fa),value.mode==ChallengeMode.SINGLE&&value.kinds==listOf(k),
                            {quickKind=k.name;page="custom"})
                    }
                }
            }
            NeoOutlinedButton(onClick={quickKind=null;page="custom"},modifier=Modifier.fillMaxWidth().heightIn(min=48.dp)){
                Text(ct(fa,"Combine or customize challenges","ترکیب و تنظیم اختصاصی چالش‌ها"))
            }
            SectionHeading(ct(fa,"Choose a saved playlist","انتخاب مجموعه آماده"))
            Text(ct(fa,"Your alarm keeps a snapshot. Later changes are applied only after you choose the new copy and save the alarm.","زنگ یک نسخه مستقل نگه می‌دارد. تغییرات بعدی فقط با انتخاب نسخه جدید و ذخیره زنگ اعمال می‌شوند."),style=MaterialTheme.typography.bodySmall)
            if(library.isEmpty())Text(ct(fa,"No playlists yet.","هنوز پلی‌لیستی نساخته‌ای."))
            library.forEach{p->
                val valid=ChallengeEditing.valid(p.config,active)
                NeoPanel(Modifier.fillMaxWidth()){
                    Column(Modifier.padding(12.dp),verticalArrangement=Arrangement.spacedBy(6.dp)){
                        Text(p.name,style=MaterialTheme.typography.titleMedium)
                        ChallengeSummary(fa,p.config)
                        if(value.sourcePlaylistId==p.id)Text(if(p.differsFrom(value))ct(fa,"New version available","نسخه جدید موجود است")else ct(fa,"Currently selected","نسخه فعلی"),color=MaterialTheme.colorScheme.primary)
                        if(!valid)Text(ct(fa,"Activate required QR codes before selecting.","پیش از انتخاب، کدهای QR لازم را فعال کن."),color=MaterialTheme.colorScheme.error,style=MaterialTheme.typography.bodySmall)
                        NeoButton(enabled=valid,onClick={pendingId=p.id},modifier=Modifier.fillMaxWidth().heightIn(min=48.dp)){
                            Text(if(value.sourcePlaylistId==p.id&&p.differsFrom(value))ct(fa,"Review update","بررسی و اعمال نسخه جدید")else ct(fa,"Use playlist","انتخاب پلی‌لیست"))
                        }
                    }
                }
            }
            NeoOutlinedButton(onClick={page="library"},modifier=Modifier.fillMaxWidth().heightIn(min=48.dp)){Text(ct(fa,"Manage challenge playlists","مدیریت پلی‌لیست‌های چالش"))}
        }
    }
    library.firstOrNull{it.id==pendingId}?.let{p->
        AlertDialog(onDismissRequest={pendingId=null},title={Text(p.name)},
            text={Column(verticalArrangement=Arrangement.spacedBy(6.dp)){
                ChallengeSummary(fa,p.config)
                ChallengeReadinessControls(fa,p.config)
                Text(ct(fa,"Replace this draft with the shown snapshot? Other alarms are not changed.","نسخه نمایش‌داده‌شده جایگزین تنظیمات این پیش‌نویس شود؟ سایر زنگ‌ها تغییر نمی‌کنند."))
            }},confirmButton={TextButton(onClick={
                pendingId=null
                if(ChallengeEditing.valid(p.config,ChallengeStore.targets(c).filter{it.active}.map{it.id}.toSet()))onChoose(p.snapshot())
            }){Text(ct(fa,"Apply to this alarm","اعمال برای این زنگ"))}},dismissButton={TextButton(onClick={pendingId=null}){Text(ct(fa,"Cancel","انصراف"))}})
    }
}

@Composable internal fun ChallengePlaylistLibrary(fa:Boolean,onChanged:()->Unit={}){
    val c=LocalContext.current
    var items by remember{mutableStateOf(ChallengeStore.playlists(c))}
    var editId by rememberSaveable{mutableStateOf<String?>(null)}
    var renameId by rememberSaveable{mutableStateOf<String?>(null)}
    var name by rememberSaveable{mutableStateOf("")}
    var deleteId by rememberSaveable{mutableStateOf<String?>(null)}
    var practiceId by rememberSaveable{mutableStateOf<String?>(null)}
    var message by rememberSaveable{mutableStateOf("")}
    fun refresh(){items=ChallengeStore.playlists(c);onChanged()}
    fun save(p:ChallengePlaylist):Boolean=runCatching{ChallengeStore.savePlaylist(c,p)}.fold(
        onSuccess={refresh();message=ct(fa,"Playlist saved. Existing alarm copies are unchanged.","پلی‌لیست ذخیره شد؛ نسخه‌های زنگ‌های قبلی بدون تغییر ماندند.");true},
        onFailure={message=ct(fa,"Unable to save playlist","ذخیره پلی‌لیست ناموفق بود");false})
    Text(ct(fa,"Saved challenge sets","مجموعه‌های چالش"),style=MaterialTheme.typography.titleMedium)
    Text(ct(fa,"Changes to a set do not change alarms already using it.","ویرایش مجموعه، چالش زنگ‌های قبلی را تغییر نمی‌دهد."),style=MaterialTheme.typography.bodySmall)
    NeoButton(enabled=items.size<200,onClick={name="";renameId=""},modifier=Modifier.fillMaxWidth().heightIn(min=52.dp)){Text(ct(fa,"+ New challenge playlist","+ ساخت پلی‌لیست چالش"))}
    if(message.isNotBlank())Text(message,style=MaterialTheme.typography.bodySmall)
    if(items.isEmpty())Text(ct(fa,"No saved challenge playlists yet.","هنوز پلی‌لیست چالش ذخیره نشده است."),style=MaterialTheme.typography.bodyMedium)
    val active=ChallengeStore.targets(c).filter{it.active}.map{it.id}.toSet()
    items.forEach{p->key(p.id){
        var menu by remember{mutableStateOf(false)}
        NeoPanel(Modifier.fillMaxWidth()){
            Column(Modifier.padding(12.dp),verticalArrangement=Arrangement.spacedBy(6.dp)){
                Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){
                    Text(p.name,style=MaterialTheme.typography.titleMedium,modifier=Modifier.weight(1f))
                    Box{
                        IconButton(onClick={menu=true}){Icon(Icons.Default.MoreVert,contentDescription=ct(fa,"Set actions","گزینه‌های مجموعه"))}
                        DropdownMenu(menu,{menu=false}){
                            DropdownMenuItem(text={Text(ct(fa,"Rename","تغییر نام"))},onClick={menu=false;name=p.name;renameId=p.id})
                            DropdownMenuItem(text={Text(ct(fa,"Duplicate","کپی"))},enabled=items.size<200,onClick={menu=false;save(p.copy(id=UUID.randomUUID().toString(),name=(p.name.take(90)+ct(fa," copy"," کپی")).take(100)))})
                            DropdownMenuItem(text={Text(ct(fa,"Delete","حذف"),color=MaterialTheme.colorScheme.error)},onClick={menu=false;deleteId=p.id})
                        }
                    }
                }
                ChallengeSummary(fa,p.config)
                val usage=ChallengeStore.playlistUsage(c,p.id)
                Text(ct(fa,"$usage saved alarm/check settings reference this playlist","$usage تنظیم زنگ یا بررسی بیداری به این پلی‌لیست مرتبط است"),style=MaterialTheme.typography.bodySmall)
                val valid=ChallengeEditing.valid(p.config,active)
                if(!valid)Text(ct(fa,"Some QR settings need attention.","بعضی تنظیمات QR نیاز به بررسی دارند."),color=MaterialTheme.colorScheme.error)
                Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(6.dp)){
                    NeoOutlinedButton(onClick={editId=p.id},modifier=Modifier.weight(1f)){Text(ct(fa,"Edit","ویرایش"))}
                    NeoButton(enabled=valid,onClick={practiceId=p.id},modifier=Modifier.weight(1f)){Text(ct(fa,"Practice","تمرین"))}
                }
            }
        }
    }}
    renameId?.let{id->
        AlertDialog(onDismissRequest={renameId=null},title={Text(if(id.isEmpty())ct(fa,"New playlist name","نام پلی‌لیست جدید")else ct(fa,"Rename playlist","تغییر نام پلی‌لیست"))},
            text={OutlinedTextField(name,{name=it.take(100)},label={Text(ct(fa,"Name","نام"))},singleLine=true)},
            confirmButton={TextButton(enabled=name.isNotBlank(),onClick={
                if(id.isEmpty()){renameId=null;editId=""}
                else items.firstOrNull{it.id==id}?.let{if(save(it.copy(name=name.trim())))renameId=null}
            }){Text(ct(fa,"Continue","ادامه"))}},dismissButton={TextButton(onClick={renameId=null}){Text(ct(fa,"Cancel","انصراف"))}})
    }
    editId?.let{id->
        val p=items.firstOrNull{it.id==id}
        if(id.isEmpty()||p!=null){
            ChallengeEditor(fa,p?.config?:ChallengeConfig(listOf(ChallengeKind.MATH)),onClose={editId=null},onSave={cfg->
                val updated=ChallengePlaylist(p?.id?:UUID.randomUUID().toString(),p?.name?:name.trim(),cfg.copy(sourcePlaylistId=null))
                if(save(updated))editId=null
            },requireEnabled=true)
        }
    }
    items.firstOrNull{it.id==practiceId}?.let{p->
        ChallengeFullPage(p.name,fa,{practiceId=null}){
            Box(Modifier.weight(1f).fillMaxWidth()){PracticeContent(fa,p.config){practiceId=null}}
        }
    }
    items.firstOrNull{it.id==deleteId}?.let{p->
        AlertDialog(onDismissRequest={deleteId=null},title={Text(ct(fa,"Delete playlist?","پلی‌لیست حذف شود؟"))},
            text={Text(ct(fa,"Only the library item is deleted. Saved alarms and wake checks keep their existing tasks.","فقط پلی‌لیست از کتابخانه حذف می‌شود. زنگ‌ها و بررسی‌های بیداری، چالش‌های ذخیره‌شده خود را حفظ می‌کنند."))},
            confirmButton={TextButton(onClick={
                runCatching{ChallengeStore.deletePlaylist(c,p.id)}.onSuccess{refresh();message=ct(fa,"Playlist deleted; alarm copies retained.","پلی‌لیست حذف شد؛ نسخه‌های زنگ‌ها حفظ شدند.")}.onFailure{message=ct(fa,"Delete failed","حذف ناموفق بود")}
                deleteId=null
            }){Text(ct(fa,"Delete","حذف"))}},dismissButton={TextButton(onClick={deleteId=null}){Text(ct(fa,"Cancel","انصراف"))}})
    }
}
