package ir.clockapp.feature.challenges

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import ir.clockapp.core.designsystem.ScrollActionPage
import ir.clockapp.core.designsystem.*
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import ir.clockapp.engine.challenge.*
import ir.clockapp.feature.onboarding.ContextHint
import ir.clockapp.feature.music.ChoiceMenu
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

/** Shared QR manager used both inside an alarm challenge and in the central tools page. */
@Composable internal fun QrWorkspace(fa:Boolean,selection:List<String>?=null,mode:QrMode=QrMode.ONE,
    onMode:(QrMode)->Unit={},onSelect:(List<String>)->Unit={},onTargets:(List<QrTarget>)->Unit={},count:Int=1,onCount:(Int)->Unit={}){
    val c=LocalContext.current
    val scope=rememberCoroutineScope()
    var targets by remember{mutableStateOf(ChallengeStore.targets(c))}
    var name by rememberSaveable{mutableStateOf("")}
    var creating by rememberSaveable{mutableStateOf(false)}
    var message by rememberSaveable{mutableStateOf("")}
    var detailId by rememberSaveable{mutableStateOf<String?>(null)}
    var scanId by rememberSaveable{mutableStateOf<String?>(null)}
    var deleteId by rememberSaveable{mutableStateOf<String?>(null)}
    var renameId by rememberSaveable{mutableStateOf<String?>(null)}
    var renameText by rememberSaveable{mutableStateOf("")}
    var exportId by rememberSaveable{mutableStateOf<String?>(null)}
    var side by rememberSaveable{mutableIntStateOf(70)}
    var exportSide by rememberSaveable{mutableIntStateOf(70)}
    var exporting by remember{mutableStateOf(false)}
    fun refresh(){targets=ChallengeStore.targets(c);onTargets(targets)}
    val launcher=rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")){uri->
        val target=targets.firstOrNull{it.id==exportId}
        if(uri!=null&&target!=null)scope.launch{
            exporting=true
            try{QrFiles.export(c,target,uri,exportSide);message=ct(fa,"Printable PDF saved. Print at actual size (100%).","PDF قابل چاپ ذخیره شد؛ در اندازه واقعی (۱۰۰٪) چاپ کن.")}
            catch(e:CancellationException){throw e}catch(_:Exception){message=ct(fa,"PDF export failed","خروجی PDF ناموفق بود")}
            finally{exporting=false;exportId=null}
        }else exportId=null
    }
    Text(ct(fa,"Wake-up QR codes","کدهای QR بیدارباش"),style=MaterialTheme.typography.headlineSmall)
    if(targets.isEmpty())ContextHint("qr-activation-v1",fa,ct(fa,"First activate a code","ابتدا یک کد را فعال کن"),
        ct(fa,"Create and display or print a code, then scan it once. Only activated codes can be used in a challenge.","کد بساز و آن را نمایش بده یا چاپ کن؛ سپس یک بار اسکن کن. فقط کد فعال در چالش قابل استفاده است."))
    DisclosureSection(ct(fa,"How QR wake-up works","چالش QR چگونه کار می‌کند؟"),initiallyOpen=targets.isEmpty()){
        Text(ct(fa,"A printed code is placed in a safe location. The first matching scan activates it; active codes can be assigned to an alarm or practiced here. Print the PDF at 100% scale.","کد چاپ‌شده در محلی امن قرار می‌گیرد. نخستین اسکن همان کد، آن را فعال می‌کند. کد فعال در زنگ یا تمرین قابل استفاده است. فایل PDF برای چاپ در اندازه واقعی (۱۰۰٪) آماده می‌شود."),style=MaterialTheme.typography.bodyMedium)
    }
    if(selection!=null){
        Text(ct(fa,"Scan behavior","روش اسکن"),style=MaterialTheme.typography.titleMedium)
        DisclosureSection(ct(fa,"Scan mode","روش اسکن"),qrModeTitle(mode,fa)){
            Column(Modifier.selectableGroup(),verticalArrangement=Arrangement.spacedBy(6.dp)){
                listOf(QrMode.ONE,QrMode.ANY,QrMode.RANDOM,QrMode.ALL_UNORDERED,QrMode.ALL,QrMode.COUNT).forEach{option->
                    GoalChoice(qrModeTitle(option,fa),qrModeHint(option,fa),mode==option,{onMode(option)})
                }
            }
        }
        Text(qrModeHint(mode,fa),style=MaterialTheme.typography.bodySmall)
        if(mode==QrMode.COUNT){
            Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){
                Text(ct(fa,"Required scans per round","تعداد اسکن در هر دور"),Modifier.weight(1f))
                NeoOutlinedButton(onClick={onCount(count-1)},enabled=count>1,contentPadding=PaddingValues(0.dp),modifier=Modifier.size(48.dp)){Text("−")}
                Text(count.toString(),Modifier.padding(horizontal=8.dp),style=MaterialTheme.typography.titleLarge)
                NeoOutlinedButton(onClick={onCount(count+1)},enabled=count<selection.size.coerceAtMost(100),contentPadding=PaddingValues(0.dp),modifier=Modifier.size(48.dp)){Text("+")}
            }
            if(count>selection.size)Text(ct(fa,"Select more codes or reduce the required count.","کدهای بیشتری انتخاب کن یا تعداد لازم را کاهش بده."),color=MaterialTheme.colorScheme.error)
        }
        Text(ct(fa,"${selection.size} codes selected","${selection.size} کد انتخاب شده"),style=MaterialTheme.typography.labelLarge)
        if(mode==QrMode.ALL)Text(ct(fa,"Scan all codes in the order shown. Use arrows to reorder.","همه کدها را به ترتیب نمایش‌داده‌شده اسکن کن؛ با فلش‌ها ترتیب را تغییر بده."),style=MaterialTheme.typography.bodySmall)
        val missing=selection.filter{id->targets.none{it.id==id&&it.active}}
        if(missing.isNotEmpty()){
            Text(ct(fa,"Some selected codes are missing or inactive.","بعضی کدهای منتخب ناموجود یا غیرفعال‌اند."),color=MaterialTheme.colorScheme.error)
            TextButton(onClick={onSelect(selection-missing.toSet())}){Text(ct(fa,"Remove unavailable selections","حذف انتخاب‌های ناموجود"))}
        }
    }
    NeoButton(onClick={message="";creating=true},modifier=Modifier.fillMaxWidth().heightIn(min=48.dp)){Text(ct(fa,"+ New location code","+ ساخت کد محل جدید"))}
    if(creating)AlertDialog(onDismissRequest={creating=false},title={Text(ct(fa,"Create location code","ساخت کد محل"))},text={
        Column(verticalArrangement=Arrangement.spacedBy(8.dp)){
            Text(ct(fa,"Name it, print or display the code, then scan it once to activate it. The code is saved to your library.","نام محل را وارد کن؛ کد را چاپ یا نمایش بده و یک بار اسکن کن تا فعال شود. کد در کتابخانه ذخیره می‌شود."))
            OutlinedTextField(name,{name=it.take(100)},label={Text(ct(fa,"Location, e.g. Kitchen","محل نصب، مثلاً آشپزخانه"))},singleLine=true,modifier=Modifier.fillMaxWidth())
            if(message.isNotBlank())Text(message,color=MaterialTheme.colorScheme.error)
        }
    },confirmButton={TextButton(enabled=name.isNotBlank(),onClick={
        runCatching{ChallengeStore.create(c,name)}.onSuccess{refresh();detailId=it.id;name="";message="";creating=false}
            .onFailure{message=ct(fa,"Could not create code","ساخت کد ناموفق بود")}
    }){Text(ct(fa,"Create QR","ساخت QR"))}},dismissButton={TextButton(onClick={creating=false}){Text(ct(fa,"Cancel","انصراف"))}})
    if(message.isNotBlank())Text(message,style=MaterialTheme.typography.bodyMedium)
    val sorted=if(selection==null)targets else targets.sortedBy{selection.indexOf(it.id).let{i->if(i<0)Int.MAX_VALUE else i}}
    sorted.forEach{q->key(q.id){
        var menu by remember{mutableStateOf(false)}
        NeoPanel(Modifier.fillMaxWidth()){
            Column(Modifier.padding(12.dp),verticalArrangement=Arrangement.spacedBy(6.dp)){
                Row(verticalAlignment=Alignment.CenterVertically){
                    if(selection!=null){
                        if(mode==QrMode.ONE)RadioButton(q.id in selection,{onSelect(ChallengeEditing.toggleQr(selection,q.id,mode))},enabled=q.active)
                        else Checkbox(q.id in selection,{onSelect(ChallengeEditing.toggleQr(selection,q.id,mode))},enabled=q.active)
                    }
                    Column(Modifier.weight(1f)){
                        Text(q.name,style=MaterialTheme.typography.titleMedium)
                        Text(if(q.active)ct(fa,"✓ Active","✓ فعال")else ct(fa,"Waiting for first scan","در انتظار اسکن اولیه"),
                            color=if(q.active)MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,style=MaterialTheme.typography.bodySmall)
                        if(selection!=null&&q.id in selection&&mode==QrMode.ALL)Text("#"+(selection.indexOf(q.id)+1))
                    }
                    Box{
                        IconButton(onClick={menu=true}){Icon(Icons.Default.MoreVert,contentDescription=ct(fa,"Code actions","گزینه‌های کد"))}
                        DropdownMenu(menu,{menu=false}){
                            DropdownMenuItem(text={Text(ct(fa,"Rename","تغییر نام"))},onClick={menu=false;renameId=q.id;renameText=q.name})
                            DropdownMenuItem(text={Text(ct(fa,"Delete","حذف"),color=MaterialTheme.colorScheme.error)},onClick={menu=false;deleteId=q.id})
                        }
                    }
                    if(selection!=null&&mode==QrMode.ALL&&q.id in selection){
                        val i=selection.indexOf(q.id)
                        Column{
                            TextButton(onClick={onSelect(selection.toMutableList().apply{java.util.Collections.swap(this,i,i-1)})},enabled=i>0,modifier=Modifier.semantics{contentDescription=ct(fa,"Move code up","انتقال کد به بالا")}){Text("↑")}
                            TextButton(onClick={onSelect(selection.toMutableList().apply{java.util.Collections.swap(this,i,i+1)})},enabled=i<selection.lastIndex,modifier=Modifier.semantics{contentDescription=ct(fa,"Move code down","انتقال کد به پایین")}){Text("↓")}
                        }
                    }
                }
                if(q.active)ActionPair(ct(fa,"Verify scan","آزمایش اسکن"),{scanId=q.id},
                    ct(fa,"Show code / PDF","نمایش کد / PDF"),{detailId=q.id})
                else ActionPair(ct(fa,"Show code / PDF","نمایش کد / PDF"),{detailId=q.id},
                    ct(fa,"Activate code","فعال‌سازی کد"),{scanId=q.id})
            }
        }
    }}
    if(targets.isEmpty())Text(ct(fa,"No QR codes yet. Create your first location above.","هنوز کد QR نداری؛ اولین محل را در بالا بساز."))
    Text(ct(fa,"A copy of the QR also works; this is a wake-up aid, not proof of physical location.","تصویر کپی کد نیز کار می‌کند؛ QR ابزار بیدارباش است، نه احراز موقعیت مکانی."),style=MaterialTheme.typography.bodySmall)
    targets.firstOrNull{it.id==detailId}?.let{q->
        ChallengeFullPage(ct(fa,"Print your code","چاپ کد"),fa,{if(!exporting)detailId=null}){
            ScrollActionPage(Modifier.weight(1f),actions={
                NeoButton(enabled=!exporting,onClick={detailId=null;scanId=q.id},modifier=Modifier.fillMaxWidth().heightIn(min=52.dp)){Text(ct(fa,"Scan and activate","اسکن و فعال‌سازی"))}
            }){
                Column(Modifier.fillMaxWidth(),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(12.dp)){
                Text(q.name,style=MaterialTheme.typography.titleLarge)
                val bitmap=remember(q.token){QrFiles.bitmap(q,640)}
                DisposableEffect(bitmap){onDispose{bitmap.recycle()}}
                Image(bitmap.asImageBitmap(),contentDescription=ct(fa,"Printable wake-up QR","QR قابل چاپ بیدارباش"),modifier=Modifier.fillMaxWidth(.85f).widthIn(max=320.dp).aspectRatio(1f))
                Text(ct(fa,"Print this QR at actual size, place it in a safe location, then scan it once.","کد را در اندازه واقعی چاپ کن، در جای امن نصب کن و یک بار اسکن کن."))
                ChoiceMenu(side,listOf(40,70,100,150),{"$it mm"}){side=it}
                if(exporting)LinearProgressIndicator(Modifier.fillMaxWidth())
                NeoButton(enabled=!exporting,onClick={exportId=q.id;exportSide=side;launcher.launch("ClockApp-QR-${q.id.take(8)}.pdf")},modifier=Modifier.fillMaxWidth().heightIn(min=52.dp)){Text(ct(fa,"Save printable PDF","ذخیره PDF قابل چاپ"))}
                if(message.isNotBlank())Text(message)

                }
            }
        }
    }
    targets.firstOrNull{it.id==scanId}?.let{q->
        ChallengeFullPage(ct(fa,"Scan your code","اسکن کد"),fa,{scanId=null}){
            Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(bottom=24.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
                Text(q.name,style=MaterialTheme.typography.headlineSmall)
                Text(ct(fa,"Point the camera at the printed code for this location.","دوربین را روی کد چاپ‌شده همین محل بگیر."))
                var wrong by remember(q.id){mutableStateOf(false)}
                QrScanner(fa,onScan={raw->
                    if(runCatching{ChallengeStore.activate(c,q.id,raw)}.getOrDefault(false)){
                        refresh();scanId=null;message=ct(fa,"Code verified and active","کد تأیید و فعال شد")
                        if(selection!=null&&q.id !in selection)onSelect(ChallengeEditing.toggleQr(selection,q.id,mode))
                    }else wrong=true
                },onUnavailable={scanId=null})
                if(wrong)Text(ct(fa,"This is a different code. Scan the matching QR.","این کد متفاوت است؛ کد مربوط به همین محل را اسکن کن."),color=MaterialTheme.colorScheme.error)
            }
        }
    }
    if(renameId!=null)AlertDialog(onDismissRequest={renameId=null},title={Text(ct(fa,"Rename code","تغییر نام کد"))},
        text={OutlinedTextField(renameText,{renameText=it.take(100)},singleLine=true)},
        confirmButton={TextButton(enabled=renameText.isNotBlank(),onClick={
            val id=renameId?:return@TextButton
            runCatching{ChallengeStore.rename(c,id,renameText)}.onSuccess{refresh();message=ct(fa,"Renamed; existing prints still work.","نام تغییر کرد؛ چاپ‌های قبلی همچنان معتبرند.")}
                .onFailure{message=ct(fa,"Rename failed","تغییر نام ناموفق")}
            renameId=null
        }){Text(ct(fa,"Save","ذخیره"))}},dismissButton={TextButton(onClick={renameId=null}){Text(ct(fa,"Cancel","انصراف"))}})
    if(deleteId!=null)AlertDialog(onDismissRequest={deleteId=null},title={Text(ct(fa,"Delete code?","کد حذف شود؟"))},
        text={Text(ct(fa,"Alarms using this code may require the math fallback. The printed code will no longer activate this target.","زنگ‌های وابسته ممکن است به جایگزین ریاضی نیاز پیدا کنند؛ کد چاپ‌شده دیگر این هدف را فعال نمی‌کند."))},
        confirmButton={TextButton(onClick={
            val id=deleteId?:return@TextButton
            runCatching{ChallengeStore.delete(c,id)}.onSuccess{refresh();if(selection!=null)onSelect(selection-id);message=ct(fa,"Deleted","حذف شد")}
                .onFailure{message=ct(fa,"Delete failed","حذف ناموفق")}
            deleteId=null
        }){Text(ct(fa,"Delete","حذف"))}},dismissButton={TextButton(onClick={deleteId=null}){Text(ct(fa,"Cancel","انصراف"))}})
}
