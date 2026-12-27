package ir.clockapp.feature.challenges

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import ir.clockapp.core.designsystem.NeoTabs
import ir.clockapp.core.designsystem.local
import ir.clockapp.engine.challenge.ChallengeConfig
import ir.clockapp.engine.challenge.ChallengeKind
import ir.clockapp.engine.challenge.ChallengeMode

/** Ready-made challenge strengths, in the order shown: none, easy, medium, hard. */
object ChallengeLevels {
    val all:List<ChallengeConfig> = listOf(
        ChallengeConfig(),
        ChallengeConfig(kinds=listOf(ChallengeKind.MATH),difficulty=1,rounds=1),
        ChallengeConfig(kinds=listOf(ChallengeKind.MATH),difficulty=2,rounds=2),
        ChallengeConfig(kinds=listOf(ChallengeKind.MATH,ChallengeKind.MEMORY),mode=ChallengeMode.COMBINED,difficulty=3,rounds=2))
    fun indexOf(config:ChallengeConfig):Int=if(!config.enabled)0 else all.indexOf(config)
}

@Composable fun ChallengeLevelPicker(fa:Boolean,config:ChallengeConfig,onCustom:()->Unit,onPick:(ChallengeConfig)->Unit){
    val level=ChallengeLevels.indexOf(config)
    val selected=if(level<0)4 else level
    NeoTabs(listOf(local(fa,"None","بدون"),local(fa,"Easy","آسون"),local(fa,"Medium","متوسط"),local(fa,"Hard","سخت"),local(fa,"Custom","سفارشی")),selected){if(it==4)onCustom()else onPick(ChallengeLevels.all[it])}
    Text(when(selected){
        0->local(fa,"One tap stops the alarm.","با یک لمس قطع می‌شه.")
        1->local(fa,"One easy math problem.","یک مسئله‌ی ساده‌ی ریاضی.")
        2->local(fa,"Two math problems.","دو مسئله‌ی ریاضی.")
        3->local(fa,"Hard math and memory, one after the other.","ریاضی و حافظه‌ی سخت، پشت سر هم.")
        else->local(fa,"Custom challenge.","چالش سفارشی.")
    },style=MaterialTheme.typography.bodySmall)
}
