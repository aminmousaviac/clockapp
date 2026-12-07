package ir.clockapp.feature.settings

import ir.clockapp.core.navigation.TourStep
import ir.clockapp.feature.onboarding.tourHighlight

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import ir.clockapp.LanguageOptions
import ir.clockapp.core.designsystem.*
import ir.clockapp.core.model.*

@Composable fun AppearanceScreen(fa:Boolean,current:AppTheme,onTheme:(AppTheme)->Unit,onLanguage:(AppLanguage)->Unit,custom:CustomPalette?,onCustom:(CustomPalette)->Unit){
    SectionHeading(local(fa,"Make it yours","ظاهر دلخواه"),local(fa,"Choose a theme. Your changes apply immediately.","پوسته را انتخاب کن؛ تغییرات بلافاصله اعمال می‌شوند."))
    Text(local(fa,"Interface language","زبان رابط"),style=MaterialTheme.typography.titleMedium)
    LanguageOptions(fa,onLanguage)
    Text(local(fa,"Themes","پوسته‌ها"),style=MaterialTheme.typography.titleLarge)
    val system=ClockPalettes.resolve(AppTheme.SYSTEM,isSystemInDarkTheme())
    val active=ClockPalettes.resolve(current,isSystemInDarkTheme()).theme
    ThemeCard(system,local(fa,"Follow system","هماهنگ با سیستم"),custom==null&&current==AppTheme.SYSTEM,Modifier.fillMaxWidth().tourHighlight(TourStep.PERSONALIZE)){onTheme(AppTheme.SYSTEM)}
    BoxWithConstraints(Modifier.fillMaxWidth()){
        val columns=if(maxWidth>=540.dp)3 else if(maxWidth>=300.dp)2 else 1
        Column(verticalArrangement=Arrangement.spacedBy(10.dp)){
            ClockPalettes.choices.chunked(columns).forEach{group->
                Row(horizontalArrangement=Arrangement.spacedBy(10.dp)){
                    group.forEach{p->ThemeCard(p,if(fa)p.faTitle else p.title,custom==null&&current!=AppTheme.SYSTEM&&active==p.theme,Modifier.weight(1f)){onTheme(p.theme)}}
                    repeat(columns-group.size){Spacer(Modifier.weight(1f))}
                }
            }
        }
    }
    var edit by rememberSaveable{mutableStateOf(false)}
    ThemeCard((custom?:CustomPalette()).resolve(),local(fa,"Custom theme","تم کاملاً دلخواه"),custom!=null,Modifier.fillMaxWidth()){edit=true}
    if(edit)CustomThemeEditor(fa,custom?:CustomPalette(),onClose={edit=false},onSave={onCustom(it);edit=false})
    CreatorCredit()
}
@Composable private fun ThemeCard(p:ClockPalette,title:String,active:Boolean,modifier:Modifier,onClick:()->Unit){
    OutlinedCard(onClick=onClick,modifier=modifier.semantics{selected=active},
        border=androidx.compose.foundation.BorderStroke(if(active)2.dp else 1.dp,if(active)MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant)){
        Column(Modifier.padding(10.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){
            Column(Modifier.fillMaxWidth().background(Color(p.background),MaterialTheme.shapes.small).padding(10.dp),verticalArrangement=Arrangement.spacedBy(6.dp)){
                Text("07:20",style=MaterialTheme.typography.headlineSmall,color=Color(p.onSurface))
                Box(Modifier.fillMaxWidth().height(18.dp).background(Color(p.surface),MaterialTheme.shapes.extraSmall)){
                    Box(Modifier.fillMaxWidth(.65f).height(18.dp).background(Color(p.primary),MaterialTheme.shapes.extraSmall))
                }
            }
            Row(verticalAlignment=Alignment.CenterVertically){
                Text(title,Modifier.weight(1f),style=MaterialTheme.typography.titleSmall)
                if(active)Text("✓",color=MaterialTheme.colorScheme.primary)
            }
        }
    }
}
