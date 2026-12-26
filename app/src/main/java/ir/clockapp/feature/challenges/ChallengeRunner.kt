package ir.clockapp.feature.challenges

import ir.clockapp.core.designsystem.*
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
import androidx.compose.foundation.background
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.style.TextAlign
import kotlin.random.Random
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
fun ChallengeRunner(fa:Boolean,config:ChallengeConfig,onComplete:()->Unit,onStage:(ChallengeKind,String,Long)->Unit={ _, _, _ -> },practice:Boolean=false,onQrCamera:(Boolean)->Unit={},visualPreview:Boolean=false,forceAlternative:Boolean=false){
    val context=LocalContext.current
    // Snapshot for this run; never accept a restored alternative when disabled.
    val allowAlternative=remember{forceAlternative||ir.clockapp.core.preferences.AlarmBehaviorStore.read(context).mathAlternativeEnabled}
    val seed=rememberSaveable(config){Random.nextInt()}
    val sequence=remember(config,seed){config.sequence(Random(seed))}
    var index by rememberSaveable(config){mutableIntStateOf(0)}
    var fallback by rememberSaveable(index){mutableStateOf(false)}
    var askFallback by remember(index,fallback){mutableStateOf(false)}
    var done by rememberSaveable(config){mutableStateOf(false)}
    if(sequence.isEmpty()){NeoButton(onClick=onComplete){Text(ct(fa,"Continue","ادامه"))};return}
    if(index>=sequence.size||done)return
    val stageIndex=index
    val original=sequence[index]
    val canUseAlternative=mathAlternativeAllowed(allowAlternative,original)
    val usingAlternative=fallback&&canUseAlternative
    val kind=if(usingAlternative)ChallengeKind.MATH else original
    val started=rememberSaveable(index,fallback){android.os.SystemClock.elapsedRealtime()}
    fun success(){
        if(done||index!=stageIndex||index>=sequence.size)return
        onStage(kind,if(usingAlternative)"FALLBACK_SOLVED" else "SOLVED",(android.os.SystemClock.elapsedRealtime()-started).coerceAtLeast(0))
        if(index+1>=sequence.size){done=true;onComplete()}else index++
    }
    fun alternative(){if(canUseAlternative&&!usingAlternative&&!done&&index==stageIndex){if(kind==ChallengeKind.QR)onQrCamera(false);askFallback=true}}
    if(askFallback&&allowAlternative)AlertDialog(onDismissRequest={askFallback=false},
        title={Text(ct(fa,"Use a math alternative?","از چالش ریاضی جایگزین استفاده شود؟"))},
        text={Text(ct(fa,"If the camera, printed code or step sensor is unavailable, you may solve a math problem instead. This does not skip the challenge.","اگر دوربین، کد چاپ‌شده یا حسگر قدم‌شمار در دسترس نیست، می‌توانی به‌جای آن مسئله ریاضی حل کنی. چالش حذف نمی‌شود."))},
        confirmButton={TextButton(onClick={
            askFallback=false
            if(canUseAlternative&&!usingAlternative&&!done&&index==stageIndex){onStage(original,"UNAVAILABLE",(android.os.SystemClock.elapsedRealtime()-started).coerceAtLeast(0));fallback=true}
        }){Text(ct(fa,"Use math","چالش ریاضی"))}},dismissButton={TextButton(onClick={askFallback=false}){Text(ct(fa,"Cancel","انصراف"))}})
    Surface(shape=MaterialTheme.shapes.large,color=MaterialTheme.colorScheme.surfaceVariant,modifier=Modifier.fillMaxWidth()){
        Column(Modifier.padding(12.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){
            Text(ir.clockapp.engine.calendar.ClockFormat.digits(ct(fa,"Challenge ${index+1} of ${sequence.size}","چالش ${index+1} از ${sequence.size}"),if(fa)ir.clockapp.engine.calendar.ClockDigits.PERSIAN else ir.clockapp.engine.calendar.ClockDigits.LATIN),style=MaterialTheme.typography.labelLarge)
            LinearProgressIndicator(progress={index.toFloat()/sequence.size},modifier=Modifier.fillMaxWidth())
            Text(kindName(kind,fa),style=MaterialTheme.typography.headlineSmall)
            Text(kindHint(kind,fa),style=MaterialTheme.typography.bodyMedium)
        }
    }
    if(usingAlternative)Text(ct(fa,"Math alternative","جایگزین ریاضی"),color=MaterialTheme.colorScheme.primary)
    key(index,usingAlternative){
        when(kind){
            ChallengeKind.MATH->MathStage(fa,config.difficultyFor(kind),practice,::success)
            ChallengeKind.MEMORY->MemoryStage(fa,config.difficultyFor(kind),config.memoryGrid,config.memorySeconds,practice,::success)
            ChallengeKind.PUZZLE->PuzzleStage(fa,config.difficultyFor(kind),practice,::success)
            ChallengeKind.TYPING->TypingStage(fa,config.difficultyFor(kind),practice,::success)
            ChallengeKind.STEPS->if(visualPreview)HardwarePreview(fa,kind,config,::success)else StepsStage(fa,config.steps,::success,if(canUseAlternative)::alternative else null)
            ChallengeKind.QR->if(visualPreview)HardwarePreview(fa,kind,config,::success)else QrStage(fa,config,::success,if(canUseAlternative)::alternative else null,onQrCamera)
        }
    }
}
private val MathQuestionSaver=listSaver<MathQuestion,Any>(
    save={listOf(it.prompt,it.answer)},restore={MathQuestion(it[0] as String,it[1] as Int)})
@Composable private fun MathStage(fa:Boolean,level:Int,practice:Boolean,done:()->Unit){
    val c=LocalContext.current
    val q=rememberSaveable(level,practice,saver=MathQuestionSaver){ChallengePromptHistory.math(c,practice,level)}
    var answer by rememberSaveable{mutableStateOf("")};var wrong by rememberSaveable{mutableStateOf(false)}
    NeoPanel(Modifier.fillMaxWidth()){CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr){Text(q.prompt,Modifier.fillMaxWidth().padding(20.dp),style=MaterialTheme.typography.headlineLarge,textAlign=TextAlign.Center)}}
    OutlinedTextField(answer,{answer=it;wrong=false},label={Text(ct(fa,"Answer","پاسخ"))},singleLine=true,
        keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Number),isError=wrong,modifier=Modifier.fillMaxWidth())
    TextButton(onClick={answer=if(answer.startsWith("-"))answer.drop(1)else "-"+answer;wrong=false}){Text(ct(fa,"Change sign (+ / −)","تغییر علامت (+ / −)"))}
    NeoButton(onClick={if(Challenges.number(answer)==q.answer)done()else wrong=true},enabled=answer.isNotBlank(),modifier=Modifier.fillMaxWidth().heightIn(min=52.dp)){Text(ct(fa,"Check","بررسی"))}
    if(wrong)Text(ct(fa,"Try again","دوباره تلاش کن"),color=MaterialTheme.colorScheme.error)
}
@Composable private fun MemoryStage(fa:Boolean,level:Int,grid:Int,seconds:Int,practice:Boolean,done:()->Unit){
    val c=LocalContext.current
    var attempt by rememberSaveable{mutableIntStateOf(0)}
    val savedPattern=rememberSaveable(attempt,level,grid,practice){ChallengePromptHistory.memory(c,practice,level,grid)}
    val pattern=remember(savedPattern){savedPattern.toSet()}
    val revealDuration=Challenges.memoryDisplaySeconds(level,seconds)*1000L
    val deadline=rememberSaveable(attempt,level,grid,seconds){android.os.SystemClock.elapsedRealtime()+revealDuration}
    var revealing by rememberSaveable(attempt,level,grid,seconds){mutableStateOf(true)}
    val showing=revealing&&MemoryReveal.remaining(deadline,android.os.SystemClock.elapsedRealtime(),revealDuration)>0
    var chosen by rememberSaveable(attempt){mutableStateOf(intArrayOf())}
    val selected=chosen.toSet()
    var wrong by remember{mutableStateOf(false)}
    LaunchedEffect(attempt,level,grid,seconds){
        if(revealing){delay(MemoryReveal.remaining(deadline,android.os.SystemClock.elapsedRealtime(),revealDuration));revealing=false}
    }
    Text(if(showing)ct(fa,"Memorize the highlighted cells","خانه‌های روشن را به خاطر بسپار")else ct(fa,"Reproduce the pattern","الگو را بازسازی کن"))
    repeat(grid){row->Row(horizontalArrangement=Arrangement.spacedBy(4.dp)){
        repeat(grid){col->val i=row*grid+col;val lit=if(showing)i in pattern else i in selected
            FilledTonalButton(onClick={chosen=(if(i in selected)selected-i else selected+i).toIntArray()},enabled=!showing,
                contentPadding=PaddingValues(0.dp),modifier=Modifier.weight(1f).heightIn(min=if(grid>=4)48.dp else 64.dp).semantics{contentDescription=ct(fa,"Cell ${i+1}","خانه ${i+1}")+if(lit)ct(fa,", highlighted", "، روشن")else "";this.selected=lit},colors=ButtonDefaults.filledTonalButtonColors(
                    containerColor=if(lit)MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                    disabledContainerColor=if(lit)MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant)){Text(if(lit)"●"else "·",color=if(lit)MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant)}
        }
    }}
    NeoButton(enabled=!showing,onClick={if(selected==pattern)done()else{wrong=true;attempt++}},modifier=Modifier.fillMaxWidth().heightIn(min=52.dp)){Text(ct(fa,"Check pattern","بررسی الگو"))}
    if(wrong)Text(ct(fa,"Incorrect, new pattern","اشتباه؛ الگوی جدید"))
}
@Composable private fun PuzzleStage(fa:Boolean,level:Int,practice:Boolean,done:()->Unit){
    val c=LocalContext.current
    var savedBoard by rememberSaveable{mutableStateOf(ChallengePromptHistory.puzzle(c,practice,level))}
    val board=savedBoard.toList()
    var moves by rememberSaveable{mutableIntStateOf(0)}
    Text(ct(fa,"Arrange 1–8 with the blank at the end.","اعداد ۱ تا ۸ را مرتب کن؛ خانه خالی در انتها."))
    Text(ct(fa,"Moves: $moves","حرکت‌ها: $moves"),style=MaterialTheme.typography.labelLarge)
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr){
    repeat(3){row->Row(horizontalArrangement=Arrangement.spacedBy(4.dp)){
        repeat(3){col->val i=row*3+col;val n=board[i]
            FilledTonalButton(onClick={val next=Challenges.move(board,i);if(next!=board){moves++;savedBoard=next.toIntArray();if(next==Challenges.solved)done()}},
                enabled=n!=0,modifier=Modifier.weight(1f).heightIn(min=64.dp).semantics{contentDescription=if(n==0)ct(fa,"Empty tile","خانه خالی")else n.toString()}){Text(if(n==0)"" else n.toString(),style=MaterialTheme.typography.titleLarge)}
        }
    }}
    }
}
@Composable private fun TypingStage(fa:Boolean,level:Int,practice:Boolean,done:()->Unit){
    val c=LocalContext.current
    val phrase=rememberSaveable(fa,level,practice){ChallengePromptHistory.phrase(c,practice,fa,level)}
    var typed by rememberSaveable{mutableStateOf("")};var wrong by rememberSaveable{mutableStateOf(false)}
    Text(phrase,style=MaterialTheme.typography.titleMedium)
    OutlinedTextField(typed,{typed=it;wrong=false},label={Text(ct(fa,"Type the phrase","عبارت را تایپ کن"))},isError=wrong,modifier=Modifier.fillMaxWidth())
    NeoButton(onClick={if(Challenges.normalize(typed)==Challenges.normalize(phrase))done()else wrong=true},enabled=typed.isNotBlank(),modifier=Modifier.fillMaxWidth().heightIn(min=52.dp)){Text(ct(fa,"Check","بررسی"))}
    if(wrong)Text(ct(fa,"The phrase does not match. Try again.","عبارت یکسان نیست؛ دوباره تلاش کن."),color=MaterialTheme.colorScheme.error)
}
@Composable private fun StepsStage(fa:Boolean,target:Int,done:()->Unit,alternative:(()->Unit)?){
    val c=LocalContext.current
    val sm=remember{c.getSystemService(SensorManager::class.java)}
    val detector=remember{sm.getDefaultSensor(Sensor.TYPE_STEP_DETECTOR)}
    val counter=remember{sm.getDefaultSensor(Sensor.TYPE_STEP_COUNTER)}
    var granted by remember{mutableStateOf(Build.VERSION.SDK_INT<29||ContextCompat.checkSelfPermission(c,Manifest.permission.ACTIVITY_RECOGNITION)==PackageManager.PERMISSION_GRANTED)}
    val launcher=rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()){granted=it}
    val revision=rememberResumeRevision()
    LaunchedEffect(revision){granted=Build.VERSION.SDK_INT<29||ContextCompat.checkSelfPermission(c,Manifest.permission.ACTIVITY_RECOGNITION)==PackageManager.PERMISSION_GRANTED}
    var steps by rememberSaveable(target){mutableIntStateOf(0)}
    var failed by remember{mutableStateOf(false)}
    val sensor=detector?:counter
    if(!granted&&Build.VERSION.SDK_INT>=29)NeoButton(onClick={launcher.launch(Manifest.permission.ACTIVITY_RECOGNITION)}){Text(ct(fa,"Allow motion permission","مجوز فعالیت حرکتی"))}
    if(sensor==null||!granted||failed){
        Text(ct(fa,"Step sensor or permission is unavailable.","حسگر قدم‌شمار یا مجوز حرکت در دسترس نیست."),color=MaterialTheme.colorScheme.error)
        if(alternative!=null)TextButton(onClick=alternative){Text(ct(fa,"Use math instead","چالش ریاضی جایگزین"))}
    }
    if(granted&&sensor!=null&&!failed){
        DisposableEffect(sensor,target){
            var previous:Float?=null
            val l=object:SensorEventListener{
                override fun onAccuracyChanged(s:Sensor?,accuracy:Int){}
                override fun onSensorChanged(e:SensorEvent){
                    if(sensor.type==Sensor.TYPE_STEP_DETECTOR)steps=StepProgress.detector(steps,target)
                    else if(e.values.isNotEmpty()){
                        val current=e.values[0]
                        steps=StepProgress.counter(steps,target,previous,current)
                        previous=current.takeIf{it.isFinite()&&it>=0f}
                    }
                }
            }
            if(!runCatching{sm.registerListener(l,sensor,SensorManager.SENSOR_DELAY_NORMAL)}.getOrDefault(false))failed=true
            onDispose{sm.unregisterListener(l)}
        }
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr){Text("$steps / $target",style=MaterialTheme.typography.headlineLarge)}
        LinearProgressIndicator(progress={steps.toFloat().div(target).coerceIn(0f,1f)},modifier=Modifier.fillMaxWidth())
        Text(ct(fa,"Walk safely in an unobstructed area.","در محیط امن و بدون مانع قدم بزن."))
        LaunchedEffect(steps){if(steps>=target)done()}
        if(alternative!=null)TextButton(onClick=alternative){Text(ct(fa,"Sensor not working? Math alternative","حسگر کار نمی‌کند؟ جایگزین ریاضی"))}
    }
}
@Composable private fun QrStage(fa:Boolean,config:ChallengeConfig,done:()->Unit,alternative:(()->Unit)?,onCameraActive:(Boolean)->Unit){
    val c=LocalContext.current
    val targets=remember(config){ChallengeStore.targets(c).filter{it.active}.associateBy{it.id}}
    val seed=rememberSaveable{Random.nextInt()}
    val plan=remember(config,targets,seed){QrPlan.create(config,targets.keys,Random(seed))}
    var scanned by rememberSaveable{mutableStateOf(arrayListOf<String>())}
    var wrong by remember{mutableStateOf(false)}
    if(plan==null){
        Text(ct(fa,"Not enough active QR targets are available for this mode.","کد QR فعال کافی برای این روش در دسترس نیست."))
        if(alternative!=null)NeoButton(onClick=alternative){Text(ct(fa,"Use math instead","چالش ریاضی جایگزین"))}
        return
    }
    val progress=scanned.size
    if(progress>=plan.required)return
    val remaining=plan.remaining(scanned)
    val next=if(plan.ordered||plan.ids.size==1)remaining.firstOrNull()else null
    NeoPanel(Modifier.fillMaxWidth()){
        Column(Modifier.padding(12.dp),verticalArrangement=Arrangement.spacedBy(6.dp)){
            Text(qrModeTitle(config.qrMode,fa),style=MaterialTheme.typography.labelLarge)
            Text(ct(fa,"$progress / ${plan.required} codes scanned","$progress از ${plan.required} کد اسکن شد"),style=MaterialTheme.typography.titleLarge)
            if(next!=null)Text(targets.getValue(next).name,style=MaterialTheme.typography.headlineSmall)
            else Text(ct(fa,"Scan any remaining selected code.","یکی از کدهای باقی‌مانده را اسکن کن."))
            plan.ids.forEach{id->
                Text((if(id in scanned)"✓ " else "○ ")+targets.getValue(id).name,style=MaterialTheme.typography.bodyMedium)
            }
        }
    }
    LinearProgressIndicator(progress={progress.toFloat()/plan.required},modifier=Modifier.fillMaxWidth())
    QrScanner(fa,onScan={value->
        if(scanned.size<plan.required){
            val id=targets.values.firstOrNull{it.token==value}?.id
            if(id!=null&&plan.accepts(id,scanned)){
                wrong=false
                scanned=ArrayList(scanned+id)
                if(scanned.size==plan.required){onCameraActive(false);done()}
            }else if(id !in scanned)wrong=true
        }
    },onUnavailable=alternative,onCameraActive=onCameraActive)
    if(wrong)Text(ct(fa,"This code is not an allowed next scan.","این کد برای اسکن بعدی مجاز نیست."),color=MaterialTheme.colorScheme.error)
    if(alternative!=null)TextButton(onClick=alternative){Text(ct(fa,"QR inaccessible? Math alternative","کد در دسترس نیست؟ جایگزین ریاضی"))}
}

@Composable private fun HardwarePreview(fa:Boolean,kind:ChallengeKind,config:ChallengeConfig,done:()->Unit){
    if(kind==ChallengeKind.STEPS){
        Text("0 / ${config.steps}",style=MaterialTheme.typography.headlineLarge)
        LinearProgressIndicator(progress={0f},modifier=Modifier.fillMaxWidth())
        Text(ct(fa,"Walk safely in an unobstructed area.","در محیط امن و بدون مانع قدم بزن."))
    }else{
        val c=LocalContext.current
        val targets=remember(config){ChallengeStore.targets(c).filter{it.active}.associateBy{it.id}}
        val plan=remember(config,targets){QrPlan.create(config,targets.keys,Random(19))}
        NeoPanel(Modifier.fillMaxWidth()){Column(Modifier.padding(12.dp)){
            Text(qrModeTitle(config.qrMode,fa))
            Text("0 / ${plan?.required?:0}",style=MaterialTheme.typography.titleLarge)
            plan?.ids?.forEach{id->Text("○ "+targets.getValue(id).name)}
        }}
        Box(Modifier.fillMaxWidth().height(180.dp).then(Modifier.background(androidx.compose.ui.graphics.Color.DarkGray)),contentAlignment=Alignment.Center){Text(ct(fa,"Camera preview placeholder","نمای نمونه دوربین"),color=androidx.compose.ui.graphics.Color.White)}
    }
    Text(ct(fa,"Visual preview only. Sensors and camera are not started; practice the actual task from challenge settings.","فقط پیش‌نمایش ظاهری؛ حسگر و دوربین فعال نیستند. تمرین واقعی در تنظیمات چالش در دسترس است."),style=MaterialTheme.typography.bodySmall)
    NeoOutlinedButton(onClick=done,modifier=Modifier.fillMaxWidth()){Text(ct(fa,"Next preview stage","مرحله بعدی پیش‌نمایش"))}
}
