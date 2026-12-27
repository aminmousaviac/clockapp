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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import ir.clockapp.R
import ir.clockapp.core.designsystem.*

private data class Shortcut(val title:String,val icon:ImageVector?,val open:()->Unit)

/** Tools hub: every tool one tap away, grouped by what the person wants to do. */
@Composable internal fun MoreScreen(
    fa:Boolean,onProgress:()->Unit,onReports:()->Unit,onPrayer:()->Unit,onBedtime:()->Unit,
    onMusic:()->Unit,onChallenges:()->Unit,onWidgets:()->Unit,
    onClock:()->Unit,onWorld:()->Unit,onTimer:()->Unit,onStopwatch:()->Unit,onCountdown:()->Unit,onFocus:()->Unit
){
    NeoCard(Modifier.fillMaxWidth(),color=MaterialTheme.colorScheme.primary,contentColor=MaterialTheme.colorScheme.onPrimary,onClick=onChallenges){
        Row(Modifier.padding(16.dp),horizontalArrangement=Arrangement.spacedBy(12.dp)){
            Icon(Icons.Default.Build,null,Modifier.size(32.dp))
            Column(Modifier.weight(1f)){
                Text(local(fa,"Challenge centre","مرکز چالش"),style=MaterialTheme.typography.titleLarge)
                Text(local(fa,"Choose each alarm's challenge and practise","چالش هر زنگ رو انتخاب و تمرین کن"),style=MaterialTheme.typography.bodySmall)
            }
        }
    }
    ToolGroup(local(fa,"Time","زمان"),MaterialTheme.colorScheme.primaryContainer,listOf(
        Shortcut(local(fa,"Clock","ساعت"),null,onClock),
        Shortcut(local(fa,"World clock","ساعت جهانی"),Icons.Default.Place,onWorld),
        Shortcut(local(fa,"Timer","تایمر"),Icons.Default.PlayArrow,onTimer),
        Shortcut(local(fa,"Stopwatch","کرنومتر"),Icons.Default.Refresh,onStopwatch),
        Shortcut(local(fa,"Countdown","شمارش معکوس"),Icons.Default.DateRange,onCountdown),
        Shortcut(local(fa,"Focus","تمرکز"),Icons.Default.CheckCircle,onFocus)
    ))
    ToolGroup(local(fa,"Wake & daily","خواب و روزانه"),MaterialTheme.colorScheme.surface,listOf(
        Shortcut(local(fa,"Bedtime reminder","یادآوری خواب"),Icons.Default.Notifications,onBedtime),
        Shortcut(local(fa,"Prayer times","اوقات شرعی"),Icons.Default.DateRange,onPrayer),
        Shortcut(local(fa,"Music","موسیقی"),Icons.Default.PlayArrow,onMusic)
    ))
    ToolGroup(local(fa,"Mine","مال من"),MaterialTheme.colorScheme.primaryContainer,listOf(
        Shortcut(local(fa,"Widgets","ویجت‌ها"),Icons.Default.Home,onWidgets),
        Shortcut(local(fa,"Reports","گزارش‌ها"),Icons.AutoMirrored.Filled.List,onReports),
        Shortcut(local(fa,"My progress","پیشرفت من"),Icons.Default.Star,onProgress)
    ))
}

@Composable private fun ToolGroup(title:String,color:Color,entries:List<Shortcut>){
    SettingsGroup(title){
        BoxWithConstraints(Modifier.fillMaxWidth()){
            val columns=SepidehLayoutPolicy.columns(maxWidth.value,LocalDensity.current.fontScale)
            Column(verticalArrangement=Arrangement.spacedBy(12.dp)){
                entries.chunked(columns).forEach{group->
                    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min),horizontalArrangement=Arrangement.spacedBy(12.dp)){
                        group.forEach{item->
                            NeoCard(Modifier.weight(1f).fillMaxHeight(),color=color,contentColor=MaterialTheme.colorScheme.onSurface,onClick=item.open){
                                Column(Modifier.heightIn(min=72.dp).padding(14.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){
                                    if(item.icon==null)Icon(painterResource(R.drawable.ic_nav_clock),null,Modifier.size(28.dp))
                                    else Icon(item.icon,null,Modifier.size(28.dp))
                                    Text(item.title,style=MaterialTheme.typography.titleMedium)
                                }
                            }
                        }
                        if(group.size<columns)repeat(columns-group.size){Spacer(Modifier.weight(1f))}
                    }
                }
            }
        }
    }
}

@Composable internal fun DirectoryPanel(title:String,content:@Composable ColumnScope.()->Unit){
    SettingsGroup(title){
        NeoCard(Modifier.fillMaxWidth()){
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
