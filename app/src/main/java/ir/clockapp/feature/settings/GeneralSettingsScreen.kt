package ir.clockapp.feature.settings

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import ir.clockapp.LanguageOptions
import ir.clockapp.core.model.AppLanguage
import ir.clockapp.core.designsystem.*

/** General preferences and links to dedicated behavior/health screens. */
@Composable fun GeneralSettingsScreen(fa:Boolean,onLanguage:(AppLanguage)->Unit,onAlarmHealth:()->Unit,onAbout:()->Unit,onAlarmBehavior:()->Unit={},onTour:()->Unit={},onWhatsNew:()->Unit={}){
    SectionHeading(local(fa,"General settings","تنظیمات عمومی"),local(fa,"App-wide preferences and information.","تنظیمات و اطلاعات کلی برنامه."))
    ElevatedCard(modifier=Modifier.fillMaxWidth()){
        Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){
            Text(local(fa,"App language","زبان برنامه"),style=MaterialTheme.typography.titleMedium)
            Text(local(fa,"Choose the interface language. This does not change alarm times.","زبان رابط را انتخاب کن؛ ساعت زنگ‌ها تغییر نمی‌کند."),style=MaterialTheme.typography.bodySmall)
            LanguageOptions(fa,onLanguage)
        }
    }
    DestinationCard(local(fa,"Alarm behavior","رفتار بیدارباش"),local(fa,"QR silence, volume buttons and lock screen","سکوت QR، دکمه‌های صدا و صفحه قفل"),Icons.Default.Notifications,onAlarmBehavior)
    val c=LocalContext.current
    DestinationCard(local(fa,"My widgets","ویجت‌های من"),local(fa,"Manage installed clock, prayer and calendar widgets","مدیریت ویجت‌های ساعت، اوقات شرعی و تقویم"),Icons.Default.Info,{ir.clockapp.feature.widget.openWidgetManager(c,fa)})
    DestinationCard(local(fa,"Alarm health","سلامت و مجوزهای زنگ"),local(fa,"Permissions, battery settings and test alarm","مجوزها، تنظیمات باتری و زنگ آزمایشی"),Icons.Default.Notifications,onAlarmHealth)
    DestinationCard(local(fa,"Interactive guide","راهنمای تعاملی"),local(fa,"Replay the six-step tour","اجرای دوباره راهنمای شش‌مرحله‌ای"),Icons.Default.Info,onTour)
    DestinationCard(local(fa,"What's new","تازه‌های نسخه"),local(fa,"Review the current update","معرفی امکانات نسخه فعلی"),Icons.Default.Info,onWhatsNew)
    DestinationCard(local(fa,"About Sepideh","درباره سپیده"),local(fa,"Version, privacy and credits","نسخه، حریم خصوصی و سازنده"),Icons.Default.Info,onAbout)
}
