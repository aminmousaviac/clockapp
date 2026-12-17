package ir.clockapp.feature.settings

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import ir.clockapp.R
import ir.clockapp.core.designsystem.*

private data class Shortcut(val title:String,val icon:ImageVector?,val open:()->Unit,val detail:String="")

@Composable internal fun MoreScreen(
    fa:Boolean,onProgress:()->Unit,onReports:()->Unit,onPrayer:()->Unit,onBedtime:()->Unit,
    onMusic:()->Unit,onChallenges:()->Unit,onWidgets:()->Unit,onSettings:()->Unit,
    onBackup:()->Unit,onGuide:()->Unit
){
    ShortcutGrid(listOf(
        Shortcut(local(fa,"My progress","پیشرفت من"),Icons.Default.Star,onProgress,
            local(fa,"Levels, medals and goals","سطح، مدال و هدف‌ها")),
        Shortcut(local(fa,"Reports","گزارش‌ها"),Icons.AutoMirrored.Filled.List,onReports,
            local(fa,"Activity and wake history","فعالیت‌ها و بیدارباش"))
    ))
    SettingsGroup(local(fa,"Tools","ابزارها")){
        ShortcutGrid(listOf(
            Shortcut(local(fa,"Bedtime reminder","یادآوری خواب"),null,onBedtime),
            Shortcut(local(fa,"Prayer times","اوقات شرعی"),Icons.Default.DateRange,onPrayer),
            Shortcut(local(fa,"Music","موسیقی"),Icons.Default.PlayArrow,onMusic),
            Shortcut(local(fa,"Challenges","چالش‌ها"),Icons.Default.Build,onChallenges)
        ))
    }
    DirectoryPanel(local(fa,"App & support","برنامه و پشتیبانی")){
        DirectoryRow(local(fa,"Settings","تنظیمات"),local(fa,"Appearance, language, alarms and time","ظاهر، زبان، زنگ و ساعت"),Icons.Default.Settings,onSettings)
        DirectoryRow(local(fa,"Widgets","ویجت‌ها"),local(fa,"Gallery and installed widgets","گالری و ویجت‌های نصب‌شده"),Icons.Default.Home,onWidgets)
        DirectoryRow(local(fa,"Backup & restore","پشتیبان‌گیری و بازیابی"),"",Icons.Default.Build,onBackup)
        DirectoryRow(local(fa,"Sepideh guide","راهنمای سپیده"),"",Icons.Default.Info,onGuide)
    }
}

@Composable private fun ShortcutGrid(entries:List<Shortcut>){
    BoxWithConstraints(Modifier.fillMaxWidth()){
        val columns=SepidehLayoutPolicy.columns(maxWidth.value,LocalDensity.current.fontScale)
        Column(verticalArrangement=Arrangement.spacedBy(8.dp)){
            entries.chunked(columns).forEach{group->
                Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min),horizontalArrangement=Arrangement.spacedBy(8.dp)){
                    group.forEach{item->
                        Surface(onClick=item.open,modifier=Modifier.weight(1f).fillMaxHeight(),
                            shape=MaterialTheme.shapes.medium,color=MaterialTheme.colorScheme.surface,
                            contentColor=MaterialTheme.colorScheme.onSurface){
                            Column(Modifier.heightIn(min=56.dp).padding(14.dp),verticalArrangement=Arrangement.spacedBy(6.dp)){
                                if(item.icon==null)Icon(painterResource(R.drawable.ic_nav_clock),null,Modifier.size(24.dp),tint=MaterialTheme.colorScheme.primary)
                                else Icon(item.icon,null,tint=MaterialTheme.colorScheme.primary)
                                Text(item.title,style=MaterialTheme.typography.titleMedium)
                                if(item.detail.isNotEmpty())Text(item.detail,style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable internal fun DirectoryPanel(title:String,content:@Composable ColumnScope.()->Unit){
    SettingsGroup(title){
        Surface(Modifier.fillMaxWidth(),shape=MaterialTheme.shapes.medium,color=MaterialTheme.colorScheme.surface,
            contentColor=MaterialTheme.colorScheme.onSurface){
            Column(Modifier.padding(vertical=4.dp),content=content)
        }
    }
}

@Composable internal fun DirectoryRow(title:String,subtitle:String,icon:ImageVector,onClick:()->Unit){
    Surface(onClick=onClick,color=MaterialTheme.colorScheme.surface,contentColor=MaterialTheme.colorScheme.onSurface){
        Row(Modifier.fillMaxWidth().heightIn(min=52.dp).padding(horizontal=16.dp,vertical=10.dp),
            horizontalArrangement=Arrangement.spacedBy(12.dp),verticalAlignment=Alignment.CenterVertically){
            Icon(icon,null,tint=MaterialTheme.colorScheme.primary)
            Column(Modifier.weight(1f)){
                Text(title,style=MaterialTheme.typography.titleMedium)
                if(subtitle.isNotEmpty())Text(subtitle,style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight,null,tint=MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
