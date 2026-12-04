package ir.clockapp.feature.challenges

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import ir.clockapp.engine.challenge.*
import ir.clockapp.feature.music.ChoiceMenu
import kotlin.math.roundToInt

@Composable
fun ChallengeSettings(fa:Boolean,value:ChallengeConfig,onChange:(ChallengeConfig)->Unit,label:String=ct(fa,"Dismissal challenge","چالش قطع زنگ")){
    var open by remember{mutableStateOf(false)}
    OutlinedButton(onClick={open=true},modifier=Modifier.fillMaxWidth()){
        Text(label+" · "+if(value.enabled)value.kinds.joinToString(" / "){kindName(it,fa)}else ct(fa,"Off","خاموش"))
    }
    if(open)ChallengeDialog(fa,value,onClose={open=false},onSave={onChange(it);open=false})
}
@Composable private fun ChallengeDialog(fa:Boolean,initial:ChallengeConfig,onClose:()->Unit,onSave:(ChallengeConfig)->Unit){
    val c=LocalContext.current
    val targets=remember{ChallengeStore.targets(c).filter{it.active}}
    var kinds by remember{mutableStateOf(initial.kinds)}
    var mode by remember{mutableStateOf(initial.mode)}
    var difficulty by remember{mutableIntStateOf(initial.difficulty)}
    var rounds by remember{mutableIntStateOf(initial.rounds)}
    var steps by remember{mutableIntStateOf(initial.steps)}
    var qrMode by remember{mutableStateOf(initial.qrMode)}
    var ids by remember{mutableStateOf(initial.qrIds)}
    val activeIds=ids.filter{it in targets.map{t->t.id}}
    val valid=ChallengeKind.QR !in kinds || activeIds.isNotEmpty()
    Dialog(onDismissRequest=onClose){
        Surface(shape=MaterialTheme.shapes.extraLarge){
            Column(Modifier.fillMaxWidth().heightIn(max=680.dp).verticalScroll(rememberScrollState()).padding(16.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){
                Text(ct(fa,"Challenge settings","تنظیمات چالش"),style=MaterialTheme.typography.titleLarge)
                Text(ct(fa,"Select none to disable. Selection order determines combined order.","بدون انتخاب یعنی غیرفعال؛ ترتیب انتخاب، ترتیب چالش ترکیبی است."))
                ChallengeKind.entries.forEach{k->
                    Row(horizontalArrangement=Arrangement.spacedBy(4.dp)){
                        FilterChip(k in kinds,{kinds=if(k in kinds)kinds-k else kinds+k},label={Text(kindName(k,fa))})
                        if(k in kinds)Text("#"+(kinds.indexOf(k)+1))
                    }
                }
                ChoiceMenu(mode,ChallengeMode.entries,{when(it){ChallengeMode.SINGLE->ct(fa,"First selected","اولین انتخاب");ChallengeMode.RANDOM->ct(fa,"Random","تصادفی");ChallengeMode.COMBINED->ct(fa,"Combined in order","ترکیبی به ترتیب")}}){mode=it}
                Text(ct(fa,"Difficulty: ","سختی: ")+difficulty)
                Slider(difficulty.toFloat(),{difficulty=it.roundToInt()},valueRange=1f..4f,steps=2)
                Text(ct(fa,"Rounds: ","تعداد دور: ")+rounds)
                Slider(rounds.toFloat(),{rounds=it.roundToInt()},valueRange=1f..5f,steps=3)
                if(ChallengeKind.STEPS in kinds){
                    Text(ct(fa,"Steps: ","تعداد قدم: ")+steps)
                    Slider(steps.toFloat(),{steps=it.roundToInt()},valueRange=5f..200f)
                }
                if(ChallengeKind.QR in kinds){
                    Text(ct(fa,"Choose activated QR targets","کدهای فعال را انتخاب کن"))
                    ChoiceMenu(qrMode,QrMode.entries,{when(it){QrMode.ONE->ct(fa,"First selected","اولین انتخاب");QrMode.RANDOM->ct(fa,"Random target","کد تصادفی");QrMode.ALL->ct(fa,"All selected","همه انتخاب‌شده‌ها")}}){qrMode=it}
                    if(targets.isEmpty())Text(ct(fa,"Create and activate a QR in Tools first.","ابتدا در ابزارها QR بساز و فعال کن."))
                    targets.forEach{q->Row{Checkbox(q.id in ids,{checked->ids=if(checked)ids+q.id else ids-q.id});Text(q.name,Modifier.padding(top=12.dp))}}
                }
                if(!valid)Text(ct(fa,"Select an active QR target.","یک کد فعال انتخاب کن."),color=MaterialTheme.colorScheme.error)
                Row{
                    TextButton(onClick=onClose){Text(ct(fa,"Cancel","انصراف"))}
                    Button(enabled=valid,onClick={onSave(ChallengeConfig(kinds,mode,difficulty,rounds,steps,activeIds,qrMode))}){Text(ct(fa,"Save","ذخیره"))}
                }
            }
        }
    }
}
