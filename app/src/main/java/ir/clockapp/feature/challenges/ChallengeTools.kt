package ir.clockapp.feature.challenges

import ir.clockapp.feature.onboarding.spotlightAnchor
import ir.clockapp.core.navigation.SpotlightStep


import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import ir.clockapp.engine.challenge.*
import ir.clockapp.core.designsystem.*
import androidx.compose.ui.platform.LocalContext

@Composable fun ChallengeTools(fa:Boolean){
    var practice by rememberSaveable(stateSaver=ChallengeConfigSaver){mutableStateOf(ChallengeConfig(listOf(ChallengeKind.MATH)))}
    var practicing by rememberSaveable{mutableStateOf(false)}
    var tab by rememberSaveable{mutableIntStateOf(0)}
    val holder=rememberSaveableStateHolder()
    val c=LocalContext.current
    val activeQr=if(tab==1)ChallengeStore.targets(c).filter{it.active}.map{it.id}.toSet()else emptySet()
    val canPractice=practice.enabled&&!QuickChallenge.needsSetup(practice,activeQr)
    NeoTabs(listOf(ct(fa,"Alarms","زنگ‌ها"),ct(fa,"Practice","تمرین"),ct(fa,"Saved tasks","مجموعه‌ها"),ct(fa,"QR codes","کدهای QR")),tab,Modifier.spotlightAnchor(SpotlightStep.CHALLENGES)){tab=it}
    holder.SaveableStateProvider(tab){
        when(tab){
            0->AlarmChallenges(fa)
            1->Column(Modifier.fillMaxWidth(),verticalArrangement=Arrangement.spacedBy(12.dp)){
                TaskPanel(ct(fa,"Practice without ringing","تمرین بدون پخش زنگ"),ct(fa,"Try a task without changing alarms or wake history.","بدون تغییر زنگ‌ها و تاریخچه بیدارباش تمرین کن.")){
                    ChallengeSummary(fa,practice)
                    NeoButton(enabled=canPractice,onClick={practicing=true},modifier=Modifier.fillMaxWidth().heightIn(min=52.dp)){Text(ct(fa,"Start practice","شروع تمرین"))}
                }
                ChallengeSettings(fa,practice,{practice=it},ct(fa,"Choose practice task","انتخاب چالش تمرینی"))
                if(practice.enabled&&!canPractice)Text(ct(fa,"Complete task setup before practice.","ابتدا تنظیمات چالش را کامل کن."),color=MaterialTheme.colorScheme.error)
            }
            2->ChallengePlaylistLibrary(fa)
            3->QrWorkspace(fa)
        }
    }
    if(practicing)ChallengeFullPage(ct(fa,"Practice","تمرین"),fa,{practicing=false}){
        Box(Modifier.weight(1f).fillMaxWidth()){PracticeContent(fa,practice){practicing=false}}
    }
}

/** Every alarm with its challenge, changeable in one tap. */
@Composable private fun AlarmChallenges(fa:Boolean){
    val c=LocalContext.current
    var revision by remember{mutableIntStateOf(0)}
    var failed by remember{mutableStateOf(false)}
    var custom by remember{mutableStateOf<String?>(null)}
    val profiles=remember(revision){ir.clockapp.engine.alarm.AlarmEngine.profiles(c)}
    Column(Modifier.fillMaxWidth(),verticalArrangement=Arrangement.spacedBy(16.dp)){
        if(profiles.isEmpty())Text(ct(fa,"No alarms yet.","هنوز زنگی نساختی."))
        if(failed)Text(ct(fa,"Not saved: this alarm is ringing or locked.","ذخیره نشد؛ این زنگ در حال زدن یا قفل است."),color=MaterialTheme.colorScheme.error)
        profiles.forEach{p->
            val stored=p.legacyAlarmId?.let{"a_$it"}?:"p_${p.id}"
            val current=remember(revision,p.id){ChallengeStore.config(c,stored)}
            NeoPanel(Modifier.fillMaxWidth()){
                Column(Modifier.padding(12.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){
                    Text(String.format(java.util.Locale.US,"%02d:%02d",p.alarm.hour,p.alarm.minute)+"  "+p.title,style=MaterialTheme.typography.titleMedium)
                    val save={level:ChallengeConfig->
                        runCatching{ir.clockapp.engine.alarm.AlarmEngine.saveProfile(c,p,level)}
                            .onSuccess{failed=false;revision++}.onFailure{failed=true}
                        Unit
                    }
                    ChallengeLevelPicker(fa,current,{custom=p.id}){level->save(level)}
                    if(custom==p.id)ChallengeEditor(fa,current,onClose={custom=null},onSave={level->custom=null;save(level)})
                }
            }
        }
    }
}
