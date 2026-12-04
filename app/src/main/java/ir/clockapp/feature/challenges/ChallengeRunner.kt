package ir.clockapp.feature.challenges

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import ir.clockapp.engine.challenge.*
import kotlinx.coroutines.delay

fun kindName(k:ChallengeKind,fa:Boolean)=when(k){
    ChallengeKind.MATH->ct(fa,"Math","ریاضی")
    ChallengeKind.MEMORY->ct(fa,"Memory","حافظه")
    ChallengeKind.PUZZLE->ct(fa,"Number puzzle","پازل اعداد")
    ChallengeKind.STEPS->ct(fa,"Steps","قدم زدن")
    ChallengeKind.TYPING->ct(fa,"Typing","تایپ عبارت")
    ChallengeKind.QR->ct(fa,"QR scan","اسکن QR")
}

@Composable
fun ChallengeRunner(fa:Boolean,config:ChallengeConfig,onComplete:()->Unit,onStage:(ChallengeKind,String,Long)->Unit={ _, _, _ -> }){
    val sequence=remember(config){config.sequence()}
    var index by remember(config){mutableIntStateOf(0)}
    var fallback by remember(index){mutableStateOf(false)}
    var done by remember{mutableStateOf(false)}
    if(sequence.isEmpty()){Button(onClick=onComplete){Text(ct(fa,"Continue","ادامه"))};return}
    if(index>=sequence.size||done)return
    val original=sequence[index]
    val kind=if(fallback)ChallengeKind.MATH else original
    val started=remember(index,fallback){android.os.SystemClock.elapsedRealtime()}
    fun success(){
        if(done||index>=sequence.size)return
        onStage(kind,if(fallback)"FALLBACK_SOLVED" else "SOLVED",android.os.SystemClock.elapsedRealtime()-started)
        if(index+1>=sequence.size){done=true;onComplete()}else index++
    }
    fun alternative(){
        if(!fallback){onStage(original,"UNAVAILABLE",android.os.SystemClock.elapsedRealtime()-started);fallback=true}
    }
    Text(ct(fa,"Challenge","چالش")+" ${index+1}/${sequence.size} · "+kindName(kind,fa),style=MaterialTheme.typography.titleLarge)
    key(index,fallback){
        when(kind){
            ChallengeKind.MATH->MathStage(fa,config.difficulty,::success)
            ChallengeKind.MEMORY->MemoryStage(fa,config.difficulty,::success)
            ChallengeKind.PUZZLE->PuzzleStage(fa,config.difficulty,::success)
            ChallengeKind.TYPING->TypingStage(fa,config.difficulty,::success)
            ChallengeKind.STEPS->StepsStage(fa,config.steps,::success,::alternative)
            ChallengeKind.QR->QrStage(fa,config,::success,::alternative)
        }
    }
}
@Composable private fun MathStage(fa:Boolean,level:Int,done:()->Unit){
    val q=remember{Challenges.math(level)}
    var answer by remember{mutableStateOf("")};var wrong by remember{mutableStateOf(false)}
    Text(q.prompt,style=MaterialTheme.typography.headlineMedium)
    OutlinedTextField(answer,{answer=it;wrong=false},label={Text(ct(fa,"Answer","پاسخ"))},singleLine=true,
        keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Text),isError=wrong,modifier=Modifier.fillMaxWidth())
    Button(onClick={if(Challenges.number(answer)==q.answer)done()else wrong=true}){Text(ct(fa,"Check","بررسی"))}
    if(wrong)Text(ct(fa,"Try again","دوباره تلاش کن"),color=MaterialTheme.colorScheme.error)
}
@Composable private fun MemoryStage(fa:Boolean,level:Int,done:()->Unit){
    var attempt by remember{mutableIntStateOf(0)}
    val pattern=remember(attempt){Challenges.memory(level).toSet()}
    var showing by remember(attempt){mutableStateOf(true)}
    var selected by remember(attempt){mutableStateOf(emptySet<Int>())}
    var wrong by remember{mutableStateOf(false)}
    LaunchedEffect(attempt){delay((5-level)*1000L+1000);showing=false}
    Text(if(showing)ct(fa,"Memorize the highlighted cells","خانه‌های روشن را به خاطر بسپار")else ct(fa,"Reproduce the pattern","الگو را بازسازی کن"))
    repeat(3){row->Row(horizontalArrangement=Arrangement.spacedBy(4.dp)){
        repeat(3){col->val i=row*3+col;val lit=if(showing)i in pattern else i in selected
            FilledTonalButton(onClick={selected=if(i in selected)selected-i else selected+i},enabled=!showing,
                modifier=Modifier.weight(1f).height(48.dp),colors=ButtonDefaults.filledTonalButtonColors(
                    containerColor=if(lit)MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                    disabledContainerColor=if(lit)MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant)){Text(" ")}
        }
    }}
    Button(enabled=!showing,onClick={if(selected==pattern)done()else{wrong=true;attempt++}}){Text(ct(fa,"Check pattern","بررسی الگو"))}
    if(wrong)Text(ct(fa,"Incorrect, new pattern","اشتباه؛ الگوی جدید"))
}
@Composable private fun PuzzleStage(fa:Boolean,level:Int,done:()->Unit){
    var board by remember{mutableStateOf(Challenges.puzzle(level))}
    Text(ct(fa,"Arrange 1–8 with the blank at the end.","اعداد ۱ تا ۸ را مرتب کن؛ خانه خالی در انتها."))
    repeat(3){row->Row(horizontalArrangement=Arrangement.spacedBy(4.dp)){
        repeat(3){col->val i=row*3+col;val n=board[i]
            FilledTonalButton(onClick={board=Challenges.move(board,i);if(board==Challenges.solved)done()},
                enabled=n!=0,modifier=Modifier.weight(1f).height(48.dp)){Text(if(n==0)"" else n.toString())}
        }
    }}
}
@Composable private fun TypingStage(fa:Boolean,level:Int,done:()->Unit){
    val phrase=remember{Challenges.phrase(fa,level)}
    var typed by remember{mutableStateOf("")};var wrong by remember{mutableStateOf(false)}
    Text(phrase,style=MaterialTheme.typography.titleMedium)
    OutlinedTextField(typed,{typed=it;wrong=false},label={Text(ct(fa,"Type the phrase","عبارت را تایپ کن"))},isError=wrong,modifier=Modifier.fillMaxWidth())
    Button(onClick={if(Challenges.normalize(typed)==Challenges.normalize(phrase))done()else wrong=true}){Text(ct(fa,"Check","بررسی"))}
}
@Composable private fun StepsStage(fa:Boolean,target:Int,done:()->Unit,alternative:()->Unit){
    val c=LocalContext.current
    val sm=remember{c.getSystemService(SensorManager::class.java)}
    val detector=remember{sm.getDefaultSensor(Sensor.TYPE_STEP_DETECTOR)}
    val counter=remember{sm.getDefaultSensor(Sensor.TYPE_STEP_COUNTER)}
    var granted by remember{mutableStateOf(Build.VERSION.SDK_INT<29||ContextCompat.checkSelfPermission(c,Manifest.permission.ACTIVITY_RECOGNITION)==PackageManager.PERMISSION_GRANTED)}
    val launcher=rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()){granted=it}
    var steps by remember{mutableIntStateOf(0)}
    var failed by remember{mutableStateOf(false)}
    val sensor=detector?:counter
    if(!granted&&Build.VERSION.SDK_INT>=29)Button(onClick={launcher.launch(Manifest.permission.ACTIVITY_RECOGNITION)}){Text(ct(fa,"Allow motion permission","مجوز فعالیت حرکتی"))}
    if(sensor==null||!granted||failed)TextButton(onClick=alternative){Text(ct(fa,"Use math instead","چالش ریاضی جایگزین"))}
    if(granted&&sensor!=null&&!failed){
        DisposableEffect(sensor){
            var baseline:Float?=null
            val l=object:SensorEventListener{
                override fun onAccuracyChanged(s:Sensor?,accuracy:Int){}
                override fun onSensorChanged(e:SensorEvent){
                    if(sensor.type==Sensor.TYPE_STEP_DETECTOR)steps++
                    else {if(baseline==null)baseline=e.values[0];steps=(e.values[0]-baseline!!).toInt().coerceAtLeast(0)}
                }
            }
            if(!runCatching{sm.registerListener(l,sensor,SensorManager.SENSOR_DELAY_NORMAL)}.getOrDefault(false))failed=true
            onDispose{sm.unregisterListener(l)}
        }
        Text("$steps / $target",style=MaterialTheme.typography.headlineLarge)
        LinearProgressIndicator(progress={steps.toFloat().div(target).coerceIn(0f,1f)},modifier=Modifier.fillMaxWidth())
        Text(ct(fa,"Walk safely in an unobstructed area.","در محیط امن و بدون مانع قدم بزن."))
        LaunchedEffect(steps){if(steps>=target)done()}
        TextButton(onClick=alternative){Text(ct(fa,"Sensor not working? Math alternative","حسگر کار نمی‌کند؟ جایگزین ریاضی"))}
    }
}
@Composable private fun QrStage(fa:Boolean,config:ChallengeConfig,done:()->Unit,alternative:()->Unit){
    val c=LocalContext.current
    val targets=remember{val available=ChallengeStore.targets(c).filter{it.active}.associateBy{it.id};config.qrIds.mapNotNull{available[it]}}
    val chosen=remember(targets){when(config.qrMode){QrMode.ONE->targets.takeIf{it.firstOrNull()?.id==config.qrIds.firstOrNull()}?.take(1).orEmpty();QrMode.RANDOM->listOfNotNull(targets.randomOrNull());QrMode.ALL->targets.takeIf{it.size==config.qrIds.size}.orEmpty()}}
    var index by remember{mutableIntStateOf(0)}
    var wrong by remember{mutableStateOf(false)}
    if(chosen.isEmpty()){
        Text(ct(fa,"No active QR target is available.","کد QR فعال در دسترس نیست."))
        Button(onClick=alternative){Text(ct(fa,"Use math instead","چالش ریاضی جایگزین"))}
        return
    }
    if(index>=chosen.size)return
    val target=chosen[index]
    Text(ct(fa,"Scan: ","اسکن کن: ")+target.name+" · ${index+1}/${chosen.size}")
    QrScanner(fa,onScan={value->
        if(index<chosen.size&&value==chosen[index].token){wrong=false;index++;if(index==chosen.size)done()}else wrong=true
    },onUnavailable=alternative)
    if(wrong)Text(ct(fa,"Wrong QR code","کد اشتباه است"),color=MaterialTheme.colorScheme.error)
    TextButton(onClick=alternative){Text(ct(fa,"QR inaccessible? Math alternative","کد در دسترس نیست؟ جایگزین ریاضی"))}
}
