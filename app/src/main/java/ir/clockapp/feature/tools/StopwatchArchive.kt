package ir.clockapp.feature.tools
import android.content.Intent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import ir.clockapp.engine.tools.*
import ir.clockapp.feature.clock.cl
import ir.clockapp.core.designsystem.DisclosureSection
import java.util.UUID

@Composable internal fun StopwatchArchive(fa:Boolean,state:StopwatchState,total:Long){
    val c=LocalContext.current
    var items by remember{mutableStateOf(TimeToolLibrary.records(c))}
    var title by remember{mutableStateOf("")}
    var saving by remember{mutableStateOf(false)}
    var detail by remember{mutableStateOf<StopwatchRecord?>(null)}
    var delete by remember{mutableStateOf<StopwatchRecord?>(null)}
    var error by remember{mutableStateOf(false)}
    fun share(r:StopwatchRecord){
        val body=buildString{appendLine(r.title);appendLine("Total: "+TimerMath.format(r.duration,true));r.laps.forEachIndexed{i,t->appendLine("${i+1}, "+TimerMath.format(t-r.laps.getOrElse(i-1){0},true)+", "+TimerMath.format(t,true))}}
        runCatching{c.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT,body),null))}.onFailure{error=true}
    }
    if(state.laps.isNotEmpty()){
        val splits=state.laps.mapIndexed{i,t->t-state.laps.getOrElse(i-1){0}}
        Text(cl(fa,"Mean lap: ","میانگین دور: ")+TimerMath.format(splits.average().toLong(),true))
    }
    OutlinedButton(enabled=!state.running&&total>0&&items.size<100,onClick={title="";saving=true},modifier=Modifier.fillMaxWidth()){Text(cl(fa,"Save stopped session","ذخیره جلسه کرنومتر"))}
    DisclosureSection(cl(fa,"Saved sessions","جلسه‌های ذخیره‌شده"),cl(fa,"${items.size} sessions","${items.size} جلسه")){
    items.sortedByDescending{it.at}.forEach{r->OutlinedCard(Modifier.fillMaxWidth()){Column(Modifier.padding(10.dp)){
        Text(r.title);Text(TimerMath.format(r.duration,true)+" · "+r.laps.size+" "+cl(fa,"laps","دور"))
        Row{TextButton(onClick={detail=r}){Text(cl(fa,"Details","جزئیات"))};TextButton(onClick={share(r)}){Text(cl(fa,"Share","اشتراک"))};TextButton(onClick={delete=r}){Text(cl(fa,"Delete","حذف"))}}
    }}}
    }
    if(saving)AlertDialog(onDismissRequest={saving=false},title={Text(cl(fa,"Session name","نام جلسه"))},text={OutlinedTextField(title,{title=it.take(100)},singleLine=true)},confirmButton={TextButton(enabled=title.isNotBlank(),onClick={
        runCatching{TimeToolLibrary.save(c,StopwatchRecord(UUID.randomUUID().toString(),title.trim(),System.currentTimeMillis(),total,state.laps));items=TimeToolLibrary.records(c)}.onSuccess{saving=false;error=false}.onFailure{error=true}
    }){Text(cl(fa,"Save","ذخیره"))}},dismissButton={TextButton(onClick={saving=false}){Text(cl(fa,"Cancel","انصراف"))}})
    detail?.let{r->AlertDialog(onDismissRequest={detail=null},title={Text(r.title)},text={Column(Modifier.heightIn(max=360.dp).verticalScroll(rememberScrollState())){
        Text(TimerMath.format(r.duration,true)+" · "+r.laps.size+" "+cl(fa,"laps","دور"))
        r.laps.forEachIndexed{i,t->Text("#${i+1} · "+TimerMath.format(t-r.laps.getOrElse(i-1){0L},true)+" / "+TimerMath.format(t,true))}
    }},confirmButton={TextButton(onClick={share(r)}){Text(cl(fa,"Share all laps","اشتراک همه دورها"))}},dismissButton={TextButton(onClick={detail=null}){Text(cl(fa,"Close","بستن"))}})}
    delete?.let{r->AlertDialog(onDismissRequest={delete=null},title={Text(cl(fa,"Delete session?","جلسه حذف شود؟"))},text={Text(r.title)},confirmButton={TextButton(onClick={runCatching{TimeToolLibrary.deleteRecord(c,r.id);items=TimeToolLibrary.records(c)}.onFailure{error=true};delete=null}){Text(cl(fa,"Delete","حذف"))}},dismissButton={TextButton(onClick={delete=null}){Text(cl(fa,"Cancel","انصراف"))}})}
    if(error)Text(cl(fa,"Library action failed","عملیات کتابخانه ناموفق"),color=MaterialTheme.colorScheme.error)
}
