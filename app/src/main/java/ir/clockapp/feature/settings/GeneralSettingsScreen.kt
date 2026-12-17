package ir.clockapp.feature.settings

import ir.clockapp.feature.onboarding.spotlightAnchor
import ir.clockapp.core.navigation.SpotlightStep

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
    Box(Modifier.fillMaxWidth().spotlightAnchor(SpotlightStep.PERSONALIZE)){
        DirectoryPanel(local(fa,"Personalization","شخصی‌سازی")){
            DirectoryRow(local(fa,"Appearance & language","ظاهر و زبان"),local(fa,"Theme and app language","پوسته و زبان برنامه"),Icons.Default.Settings){onRoute(ClockRoute.APPEARANCE)}
            DirectoryRow(local(fa,"Alarm screen","ظاهر بیدارباش"),local(fa,"Clock, background and buttons","ساعت، پس‌زمینه و دکمه‌ها"),Icons.Default.Notifications){onRoute(ClockRoute.RING_APPEARANCE)}
        }
    }
    DirectoryPanel(local(fa,"Alarms","بیدارباش")){
        DirectoryRow(local(fa,"Alarm behavior","رفتار زنگ"),local(fa,"Volume buttons, QR and lock screen","دکمه‌های صدا، QR و صفحه قفل"),Icons.Default.Notifications){onRoute(ClockRoute.ALARM_BEHAVIOR)}
        DirectoryRow(local(fa,"Alarm health","سلامت زنگ"),local(fa,"Permissions, battery and test alarm","مجوزها، باتری و زنگ آزمایشی"),Icons.Default.Info){onRoute(ClockRoute.PERMISSIONS)}
    }
    DirectoryPanel(local(fa,"Date & time","تاریخ و ساعت")){
        DirectoryRow(local(fa,"Prayer times","اوقات شرعی"),local(fa,"City, calculation and reminders","شهر، محاسبه و یادآوری"),Icons.Default.DateRange){onRoute(ClockRoute.PRAYER)}
        IranTimeSettings(fa)
    }
    ActivityPreferencesPanel(fa)
    DirectoryPanel(local(fa,"Data & help","اطلاعات و راهنما")){
        DirectoryRow(local(fa,"Backup & restore","پشتیبان‌گیری و بازیابی"),"",Icons.Default.Build){onRoute(ClockRoute.BACKUP)}
        DirectoryRow(local(fa,"App guide","راهنمای سپیده"),"",Icons.Default.Info,onTour)
        DirectoryRow(local(fa,"What's new","تازه‌های نسخه"),"",Icons.Default.Info,onWhatsNew)
        DirectoryRow(local(fa,"About Sepideh","درباره سپیده"),local(fa,"Version and privacy","نسخه و حریم خصوصی"),Icons.Default.Info){onRoute(ClockRoute.ABOUT)}
    }
}
