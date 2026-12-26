package ir.clockapp.feature.tools
import ir.clockapp.core.designsystem.*
import android.content.Intent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import kotlinx.coroutines.launch
import kotlinx.coroutines.CancellationException
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import ir.clockapp.engine.tools.*
import ir.clockapp.feature.clock.cl
import ir.clockapp.core.designsystem.DisclosureSection
import java.util.UUID

@Composable internal fun StopwatchArchive(fa:Boolean,state:StopwatchState,total:Long){
    val c=LocalContext.current
    val scope=rememberCoroutineScope()
    var page by remember{mutableStateOf<LibraryPage<StopwatchRecord>?>(null)}
    var offset by rememberSaveable{mutableIntStateOf(0)}
    var reload by remember{mutableIntStateOf(0)}
    var busy by remember{mutableStateOf(true)}
    val items=page?.items.orEmpty()
    var title by remember{mutableStateOf("")}
    var saving by remember{mutableStateOf(false)}
    var detail by remember{mutableStateOf<StopwatchRecord?>(null)}
    var delete by remember{mutableStateOf<StopwatchRecord?>(null)}
    var error by remember{mutableStateOf(false)}
    LaunchedEffect(offset,reload){
        busy=true;error=false
        try{page=TimeToolLibrary.recordPage(c,offset)}
        catch(e:CancellationException){throw e}
        catch(_:Exception){error=true}
        finally{busy=false}
    }
    fun action(block:suspend ()->Unit,after:()->Unit={}){
        if(busy)return
        busy=true;error=false
        scope.launch{
            try{block();after();reload++}
            catch(e:CancellationException){throw e}
            catch(_:Exception){error=true}
            finally{busy=false}
        }
    }
    fun share(r:StopwatchRecord){
        val body=buildString{appendLine(r.title);appendLine("Total: "+TimerMath.format(r.duration,true));r.laps.forEachIndexed{i,t->appendLine("${i+1}, "+TimerMath.format(t-r.laps.getOrElse(i-1){0},true)+", "+TimerMath.format(t,true))}}
        runCatching{c.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT,body),null))}.onFailure{error=true}
    }
    if(state.laps.isNotEmpty()){
        val splits=state.laps.mapIndexed{i,t->t-state.laps.getOrElse(i-1){0}}
        Text(cl(fa,"Mean lap: ","میانگین دور: ")+TimerMath.format(splits.average().toLong(),true))
    }
    NeoOutlinedButton(enabled=!state.running&&total>0&&!busy&&!error&&page!=null&&page!!.total<TimeToolCodec.RECORD_LIMIT,onClick={title="";saving=true},modifier=Modifier.fillMaxWidth()){Text(cl(fa,"Save stopped session","ذخیره جلسه کرنومتر"))}
    DisclosureSection(cl(fa,"Saved sessions","جلسه‌های ذخیره‌شده"),page?.let{cl(fa,"${it.total} sessions","${it.total} جلسه")}.orEmpty()){
    if(busy)LinearProgressIndicator(Modifier.fillMaxWidth())
    if(page?.total==0&&!busy&&!error)Text(cl(fa,"No saved sessions yet.","هنوز جلسه‌ای ذخیره نشده است."))
    if(page?.total==TimeToolCodec.RECORD_LIMIT)Text(cl(fa,"Archive is full; remove an unused session first.","ظرفیت آرشیو تکمیل است؛ ابتدا جلسه‌ای غیرضروری حذف کن."))
    items.forEach{r->NeoPanel(Modifier.fillMaxWidth()){Column(Modifier.padding(10.dp)){
        Text(r.title);Text(TimerMath.format(r.duration,true)+" · "+r.laps.size+" "+cl(fa,"laps","دور"))
        Row{TextButton(onClick={detail=r}){Text(cl(fa,"Details","جزئیات"))};TextButton(onClick={share(r)}){Text(cl(fa,"Share","اشتراک"))};TextButton(enabled=!busy,onClick={delete=r}){Text(cl(fa,"Delete","حذف"))}}
    }}}
    page?.let{p->if(p.total>TimeToolLibrary.PAGE_SIZE){
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=androidx.compose.ui.Alignment.CenterVertically){
            TextButton(enabled=!busy&&p.offset>0,onClick={offset=(p.offset-TimeToolLibrary.PAGE_SIZE).coerceAtLeast(0)}){Text(cl(fa,"Previous","قبلی"))}
            Text("${p.offset+1}–${p.offset+p.items.size} / ${p.total}",style=MaterialTheme.typography.bodySmall)
            TextButton(enabled=!busy&&p.hasMore,onClick={offset=p.offset+TimeToolLibrary.PAGE_SIZE}){Text(cl(fa,"Next","بعدی"))}
        }
    }}
    }
    if(saving)AlertDialog(onDismissRequest={saving=false},title={Text(cl(fa,"Session name","نام جلسه"))},text={Column{OutlinedTextField(title,{title=it.take(100)},singleLine=true);if(error)Text(cl(fa,"Save failed; retry.","ذخیره ناموفق؛ دوباره تلاش کن."),color=MaterialTheme.colorScheme.error)}},confirmButton={TextButton(enabled=title.isNotBlank()&&!busy,onClick={
        val record=StopwatchRecord(UUID.randomUUID().toString(),title.trim(),System.currentTimeMillis(),total,state.laps.toList())
        action({TimeToolLibrary.save(c,record)},{saving=false;offset=0})
    }){Text(cl(fa,"Save","ذخیره"))}},dismissButton={TextButton(onClick={saving=false}){Text(cl(fa,"Cancel","انصراف"))}})
    detail?.let{r->AlertDialog(onDismissRequest={detail=null},title={Text(r.title)},text={Column(Modifier.heightIn(max=360.dp).verticalScroll(rememberScrollState())){
        Text(TimerMath.format(r.duration,true)+" · "+r.laps.size+" "+cl(fa,"laps","دور"))
        r.laps.forEachIndexed{i,t->Text("#${i+1} · "+TimerMath.format(t-r.laps.getOrElse(i-1){0L},true)+" / "+TimerMath.format(t,true))}
    }},confirmButton={TextButton(onClick={share(r)}){Text(cl(fa,"Share all laps","اشتراک همه دورها"))}},dismissButton={TextButton(onClick={detail=null}){Text(cl(fa,"Close","بستن"))}})}
    delete?.let{r->AlertDialog(onDismissRequest={delete=null},title={Text(cl(fa,"Delete session?","جلسه حذف شود؟"))},text={Text(r.title)},confirmButton={TextButton(enabled=!busy,onClick={action({TimeToolLibrary.deleteRecord(c,r.id)},{delete=null})}){Text(cl(fa,"Delete","حذف"))}},dismissButton={TextButton(onClick={delete=null}){Text(cl(fa,"Cancel","انصراف"))}})}
    if(error){
        Text(cl(fa,"Library action failed. Stored data was not reset.","عملیات کتابخانه ناموفق بود؛ اطلاعات ذخیره‌شده بازنشانی نشده است."),color=MaterialTheme.colorScheme.error)
        TextButton(enabled=!busy,onClick={reload++}){Text(cl(fa,"Retry","تلاش مجدد"))}
    }
}
