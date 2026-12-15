package ir.clockapp.feature.settings

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import ir.clockapp.core.designsystem.*
import ir.clockapp.core.navigation.ClockRoute

/** One directory for app-wide settings; language belongs to Appearance, widgets to Clock. */
@Composable fun SettingsDirectory(fa:Boolean,onRoute:(ClockRoute)->Unit,onTour:()->Unit,onWhatsNew:()->Unit){
    Column(Modifier.fillMaxWidth()){
        Text(local(fa,"Personalization","شخصی‌سازی"),style=MaterialTheme.typography.titleSmall,
            color=MaterialTheme.colorScheme.onSurfaceVariant)
        DestinationCard(local(fa,"Appearance & language","ظاهر و زبان"),local(fa,"Theme and app language","پوسته و زبان برنامه"),Icons.Default.Settings){onRoute(ClockRoute.APPEARANCE)}
        DestinationCard(local(fa,"Alarm screen","ظاهر بیدارباش"),local(fa,"Clock, background and buttons","ساعت، پس‌زمینه و دکمه‌ها"),Icons.Default.Notifications){onRoute(ClockRoute.RING_APPEARANCE)}
    }
    HorizontalDivider()
    Column(Modifier.fillMaxWidth()){
        Text(local(fa,"Alarms","بیدارباش"),style=MaterialTheme.typography.titleSmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
        DestinationCard(local(fa,"Alarm behavior","رفتار زنگ"),local(fa,"Volume buttons, QR and lock screen","دکمه‌های صدا، QR و صفحه قفل"),Icons.Default.Notifications){onRoute(ClockRoute.ALARM_BEHAVIOR)}
        DestinationCard(local(fa,"Alarm health","سلامت زنگ"),local(fa,"Permissions, battery and test alarm","مجوزها، باتری و زنگ آزمایشی"),Icons.Default.Info){onRoute(ClockRoute.PERMISSIONS)}
    }
    IranTimeSettings(fa)
    HorizontalDivider()
    Column(Modifier.fillMaxWidth()){
        Text(local(fa,"Data & help","اطلاعات و راهنما"),style=MaterialTheme.typography.titleSmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
        DestinationCard(local(fa,"Backup & restore","پشتیبان‌گیری و بازیابی"),"",Icons.Default.Build){onRoute(ClockRoute.BACKUP)}
        DestinationCard(local(fa,"App guide","راهنمای سپیده"),"",Icons.Default.Info,onTour)
        DestinationCard(local(fa,"What's new","تازه‌های نسخه"),"",Icons.Default.Info,onWhatsNew)
        DestinationCard(local(fa,"About Sepideh","درباره سپیده"),local(fa,"Version and privacy","نسخه و حریم خصوصی"),Icons.Default.Info){onRoute(ClockRoute.ABOUT)}
    }
}
