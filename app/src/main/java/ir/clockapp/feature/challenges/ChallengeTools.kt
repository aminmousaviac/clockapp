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
    val activeQr=if(tab==0)ChallengeStore.targets(c).filter{it.active}.map{it.id}.toSet()else emptySet()
    val canPractice=practice.enabled&&!QuickChallenge.needsSetup(practice,activeQr)
    TabRow(selectedTabIndex=tab,modifier=Modifier.spotlightAnchor(SpotlightStep.CHALLENGES)){
        listOf(ct(fa,"Practice","تمرین"),ct(fa,"Saved tasks","مجموعه‌ها"),ct(fa,"QR codes","کدهای QR")).forEachIndexed{i,title->
            Tab(tab==i,{tab=i},text={Text(title)})
        }
    }
    holder.SaveableStateProvider(tab){
        when(tab){
            0->Column(Modifier.fillMaxWidth(),verticalArrangement=Arrangement.spacedBy(12.dp)){
                TaskPanel(ct(fa,"Practice without ringing","تمرین بدون پخش زنگ"),ct(fa,"Try a task without changing alarms or wake history.","بدون تغییر زنگ‌ها و تاریخچه بیدارباش تمرین کن.")){
                    ChallengeSummary(fa,practice)
                    Button(enabled=canPractice,onClick={practicing=true},modifier=Modifier.fillMaxWidth().heightIn(min=52.dp)){Text(ct(fa,"Start practice","شروع تمرین"))}
                }
                ChallengeSettings(fa,practice,{practice=it},ct(fa,"Choose practice task","انتخاب چالش تمرینی"))
                if(practice.enabled&&!canPractice)Text(ct(fa,"Complete task setup before practice.","ابتدا تنظیمات چالش را کامل کن."),color=MaterialTheme.colorScheme.error)
            }
            1->ChallengePlaylistLibrary(fa)
            2->QrWorkspace(fa)
        }
    }
    if(practicing)ChallengeFullPage(ct(fa,"Practice","تمرین"),fa,{practicing=false}){
        Box(Modifier.weight(1f).fillMaxWidth()){PracticeContent(fa,practice){practicing=false}}
    }
}
