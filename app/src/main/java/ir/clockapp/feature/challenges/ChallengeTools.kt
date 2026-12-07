package ir.clockapp.feature.challenges

import ir.clockapp.core.navigation.TourStep
import ir.clockapp.feature.onboarding.tourHighlight

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import ir.clockapp.core.designsystem.SectionHeading
import ir.clockapp.engine.challenge.*

@Composable fun ChallengeTools(fa:Boolean){
    var practice by rememberSaveable(stateSaver=ChallengeConfigSaver){mutableStateOf(ChallengeConfig(listOf(ChallengeKind.MATH)))}
    var practicing by rememberSaveable{mutableStateOf(false)}
    SectionHeading(ct(fa,"Challenge center","مرکز چالش‌ها"),ct(fa,"Practice your wake-up tasks or manage QR codes.","چالش‌های بیدارباش را تمرین کن یا کدهای QR را مدیریت کن."))
    ElevatedCard(Modifier.fillMaxWidth().tourHighlight(TourStep.CHALLENGES)){
        Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
            Text(ct(fa,"Practice without an alarm","تمرین بدون زنگ"),style=MaterialTheme.typography.titleLarge)
            ChallengeSettings(fa,practice,{practice=it},ct(fa,"Choose and configure practice challenges","انتخاب و تنظیم چالش‌های تمرینی"))
            Button(enabled=practice.enabled,onClick={practicing=true},modifier=Modifier.fillMaxWidth().heightIn(min=52.dp)){Text(ct(fa,"Start practice","شروع تمرین"))}
        }
    }
    if(practicing)ChallengeFullPage(ct(fa,"Practice","تمرین"),fa,{practicing=false}){
        Box(Modifier.weight(1f).fillMaxWidth()){PracticeContent(fa,practice){practicing=false}}
    }
    HorizontalDivider()
    ChallengePlaylistLibrary(fa)
    HorizontalDivider()
    QrWorkspace(fa)
}
