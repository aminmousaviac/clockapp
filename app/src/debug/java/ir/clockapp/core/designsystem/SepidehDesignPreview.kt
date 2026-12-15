package ir.clockapp.core.designsystem

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import ir.clockapp.core.model.AppTheme

/** Debug design specimen, not an alarm editor. No engine call or persistent side effect. */
@Composable private fun AlarmSpecimen(fa:Boolean,theme:AppTheme){
    ClockTheme(theme){
        CompositionLocalProvider(LocalLayoutDirection provides if(fa)LayoutDirection.Rtl else LayoutDirection.Ltr){
            Surface(color=MaterialTheme.colorScheme.background){
                var selected by remember{mutableIntStateOf(0)}
                Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
                    verticalArrangement=Arrangement.spacedBy(12.dp)){
                    SectionHeading(local(fa,"New alarm","زنگ جدید"))
                    TaskPanel(local(fa,"When do you want to wake up?","چه ساعتی می‌خواهی بیدار شوی؟")){
                        Text("07:00",style=MaterialTheme.typography.displayMedium)
                        Text(local(fa,"Tomorrow · one time","فردا · یک‌بار"),style=MaterialTheme.typography.bodyMedium)
                    }
                    Column(Modifier.selectableGroup(),verticalArrangement=Arrangement.spacedBy(8.dp)){
                        GoalChoice(local(fa,"One alarm","یک زنگ"),local(fa,"Ring at the selected time","در ساعت انتخاب‌شده"),selected==0,{selected=0})
                        GoalChoice(local(fa,"Several chances to wake","چند فرصت بیدارشدن"),local(fa,"Review the exact wake-up window first","ابتدا بازه واقعی زنگ‌ها را ببین"),selected==1,{selected=1})
                    }
                    DisclosureSection(local(fa,"Advanced settings","تنظیمات پیشرفته"),local(fa,"Sound, challenge, exceptions","صدا، چالش، استثناها")){
                        Text(local(fa,"Controls appear here in B03.","کنترل‌های واقعی در B03 متصل می‌شوند."))
                    }
                    StatusNotice(NoticeKind.INFO,local(fa,"Preview only","فقط نمونه طراحی"),local(fa,"No alarm is created.","هیچ زنگی ساخته نمی‌شود."))
                    FormActions(local(fa,"Save","ذخیره"),{},local(fa,"Cancel","انصراف"),{},enabled=false)
                }
            }
        }
    }
}

@Preview(name="FA / dark / compact",widthDp=320,heightDp=740,showBackground=true)
@Composable private fun CompactFa(){AlarmSpecimen(true,AppTheme.MIDNIGHT)}
@Preview(name="EN / light",widthDp=390,heightDp=820,showBackground=true)
@Composable private fun LightEn(){AlarmSpecimen(false,AppTheme.NORDIC)}
@Preview(name="FA / large font",widthDp=360,heightDp=780,fontScale=1.6f,showBackground=true)
@Composable private fun LargeFa(){AlarmSpecimen(true,AppTheme.NORDIC)}
