package ir.clockapp.feature.challenges

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import ir.clockapp.engine.challenge.*
import ir.clockapp.feature.music.ChoiceMenu
import kotlinx.coroutines.launch

@Composable
fun ChallengeTools(fa:Boolean){
    val c=LocalContext.current
    val scope=rememberCoroutineScope()
    var targets by remember{mutableStateOf(ChallengeStore.targets(c))}
    var name by remember{mutableStateOf("")}
    var message by remember{mutableStateOf("")}
    var show by remember{mutableStateOf<QrTarget?>(null)}
    var scan by remember{mutableStateOf<QrTarget?>(null)}
    var delete by remember{mutableStateOf<QrTarget?>(null)}
    var export by remember{mutableStateOf<QrTarget?>(null)}
    var side by remember{mutableIntStateOf(70)}
    var practice by remember{mutableStateOf(ChallengeConfig(listOf(ChallengeKind.MATH)))}
    var practicing by remember{mutableStateOf(false)}
    var complete by remember{mutableStateOf(false)}
    val launcher=rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")){uri->
        val target=export
        if(uri!=null&&target!=null)scope.launch{
            message=if(runCatching{QrFiles.export(c,target,uri,side)}.isSuccess)ct(fa,"PDF saved","PDF ذخیره شد")else ct(fa,"PDF export failed","خروجی PDF ناموفق بود")
        }
    }
    Text(ct(fa,"Challenge center","مرکز چالش‌ها"),style=MaterialTheme.typography.headlineMedium)
    ChallengeSettings(fa,practice,{practice=it},ct(fa,"Practice settings","تنظیم تمرین"))
    Button(enabled=practice.enabled,onClick={complete=false;practicing=true}){Text(ct(fa,"Practice challenge","تمرین چالش"))}
    if(practicing)Dialog(onDismissRequest={practicing=false}){
        Surface(shape=MaterialTheme.shapes.extraLarge){
            Column(Modifier.fillMaxWidth().heightIn(max=650.dp).verticalScroll(rememberScrollState()).padding(16.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){
                if(complete)Text(ct(fa,"Completed!","انجام شد!"),style=MaterialTheme.typography.headlineMedium)
                else ChallengeRunner(fa,practice,onComplete={complete=true})
                TextButton(onClick={practicing=false}){Text(ct(fa,"Close","بستن"))}
            }
        }
    }
    HorizontalDivider()
    Text(ct(fa,"Printable wake-up QR codes","کدهای QR بیدارباش قابل چاپ"),style=MaterialTheme.typography.titleLarge)
    Text(ct(fa,"Create, print, place in a safe location, then scan once to activate. A copy of the code also works; this is not location verification.","بساز، چاپ کن، در محل امن نصب کن و یک بار اسکن کن تا فعال شود. تصویر کپی کد نیز کار می‌کند؛ این روش احراز مکان نیست."))
    OutlinedTextField(name,{name=it.take(100)},label={Text(ct(fa,"Location / name","محل نصب / نام"))},singleLine=true,modifier=Modifier.fillMaxWidth())
    Button(enabled=name.isNotBlank(),onClick={
        runCatching{ChallengeStore.create(c,name)}.onSuccess{targets=ChallengeStore.targets(c);show=it;name=""}
            .onFailure{message=ct(fa,"Creation failed","ساخت ناموفق")}
    }){Text(ct(fa,"Create QR","ساخت QR"))}
    if(message.isNotBlank())Text(message)
    targets.forEach{q->
        OutlinedCard(Modifier.fillMaxWidth()){
            Column(Modifier.padding(12.dp)){
                Text(q.name,style=MaterialTheme.typography.titleMedium)
                Text(if(q.active)ct(fa,"Activated","فعال")else ct(fa,"Pending first scan","در انتظار اسکن اولیه"))
                Row{
                    TextButton(onClick={show=q}){Text(ct(fa,"QR / PDF","کد / PDF"))}
                    TextButton(onClick={scan=q}){Text(if(q.active)ct(fa,"Verify","بررسی")else ct(fa,"Activate","فعال‌سازی"))}
                    TextButton(onClick={delete=q}){Text(ct(fa,"Delete","حذف"))}
                }
            }
        }
    }
    show?.let{q->
        val bitmap=remember(q.token){QrFiles.bitmap(q)}
        DisposableEffect(bitmap){onDispose{bitmap.recycle()}}
        Dialog(onDismissRequest={show=null}){
            Surface(shape=MaterialTheme.shapes.extraLarge){
                Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){
                    Text(q.name,style=MaterialTheme.typography.titleLarge)
                    Image(bitmap.asImageBitmap(),contentDescription=ct(fa,"Wake-up QR","کد بیدارباش"),modifier=Modifier.fillMaxWidth().aspectRatio(1f))
                    Text(ct(fa,"Printed QR size","اندازه چاپ QR"))
                    ChoiceMenu(side,listOf(40,70,100,150),{"$it mm"}){side=it}
                    Button(onClick={export=q;launcher.launch("ClockApp-QR-${q.id.take(8)}.pdf")}){Text(ct(fa,"Save printable PDF","ذخیره PDF قابل چاپ"))}
                    TextButton(onClick={show=null;scan=q}){Text(ct(fa,"Scan printed code","اسکن کد چاپ‌شده"))}
                    TextButton(onClick={show=null}){Text(ct(fa,"Close","بستن"))}
                }
            }
        }
    }
    scan?.let{q->
        var wrong by remember(q.id){mutableStateOf(false)}
        Dialog(onDismissRequest={scan=null}){
            Surface(shape=MaterialTheme.shapes.extraLarge){
                Column(Modifier.fillMaxWidth().padding(16.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){
                    Text(ct(fa,"Scan: ","اسکن: ")+q.name)
                    QrScanner(fa,onScan={raw->
                        if(runCatching{ChallengeStore.activate(c,q.id,raw)}.getOrDefault(false)){
                            targets=ChallengeStore.targets(c);scan=null;message=ct(fa,"QR verified and activated","QR تأیید و فعال شد")
                        }else wrong=true
                    },onUnavailable={scan=null})
                    if(wrong)Text(ct(fa,"Wrong QR","کد اشتباه"),color=MaterialTheme.colorScheme.error)
                    TextButton(onClick={scan=null}){Text(ct(fa,"Close","بستن"))}
                }
            }
        }
    }
    delete?.let{q->AlertDialog(onDismissRequest={delete=null},title={Text(ct(fa,"Delete QR?","کد حذف شود؟"))},
        text={Text(ct(fa,"Affected challenges will offer math if the code is unavailable.","چالش‌های وابسته در صورت نبود کد، جایگزین ریاضی دارند."))},
        confirmButton={TextButton(onClick={runCatching{ChallengeStore.delete(c,q.id);targets=ChallengeStore.targets(c)};delete=null}){Text(ct(fa,"Delete","حذف"))}},
        dismissButton={TextButton(onClick={delete=null}){Text(ct(fa,"Cancel","انصراف"))}})}
}
