package ir.clockapp.feature.challenges

import ir.clockapp.core.navigation.TourStep
import ir.clockapp.feature.onboarding.tourHighlight

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import ir.clockapp.engine.challenge.*

@Composable fun ChallengeTools(fa:Boolean){
    var practice by rememberSaveable(stateSaver=ChallengeConfigSaver){mutableStateOf(ChallengeConfig(listOf(ChallengeKind.MATH)))}
    var practicing by rememberSaveable{mutableStateOf(false)}
    var tab by rememberSaveable{mutableIntStateOf(0)}
    val holder=rememberSaveableStateHolder()
    TabRow(selectedTabIndex=tab){
        listOf(ct(fa,"Practice","تمرین"),ct(fa,"Saved tasks","مجموعه‌ها"),ct(fa,"QR codes","کدهای QR")).forEachIndexed{i,title->
            Tab(tab==i,{tab=i},text={Text(title)})
        }
    }
    holder.SaveableStateProvider(tab){
        when(tab){
            0->Column(Modifier.fillMaxWidth().tourHighlight(TourStep.CHALLENGES),verticalArrangement=Arrangement.spacedBy(12.dp)){
                Text(ct(fa,"Practice without ringing","تمرین بدون پخش زنگ"),style=MaterialTheme.typography.titleMedium)
                ChallengeSettings(fa,practice,{practice=it},ct(fa,"Practice tasks","چالش‌های تمرینی"))
                Button(enabled=practice.enabled,onClick={practicing=true},modifier=Modifier.fillMaxWidth().heightIn(min=52.dp)){Text(ct(fa,"Start practice","شروع تمرین"))}
            }
            1->ChallengePlaylistLibrary(fa)
            2->QrWorkspace(fa)
        }
    }
    if(practicing)ChallengeFullPage(ct(fa,"Practice","تمرین"),fa,{practicing=false}){
        Box(Modifier.weight(1f).fillMaxWidth()){PracticeContent(fa,practice){practicing=false}}
    }
}
