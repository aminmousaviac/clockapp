package ir.clockapp.core.designsystem

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

enum class NoticeKind { INFO, SUCCESS, ATTENTION, ERROR }

@Composable fun SettingsGroup(title:String,description:String?=null,content:@Composable ColumnScope.()->Unit){
    Column(Modifier.fillMaxWidth(),verticalArrangement=Arrangement.spacedBy(4.dp)){
        Text(title,Modifier.semantics{heading()},style=MaterialTheme.typography.titleSmall,
            color=MaterialTheme.colorScheme.onSurfaceVariant)
        if(!description.isNullOrBlank())Text(description,style=MaterialTheme.typography.bodySmall)
        content()
    }
}

/** One focal panel per task, not a card around every field. */
@Composable fun TaskPanel(title:String,summary:String?=null,content:@Composable ColumnScope.()->Unit){
    Surface(Modifier.fillMaxWidth(),shape=MaterialTheme.shapes.large,
        color=MaterialTheme.colorScheme.surface,contentColor=MaterialTheme.colorScheme.onSurface){
        Column(Modifier.padding(ClockSpacing.medium),verticalArrangement=Arrangement.spacedBy(ClockSpacing.section)){
            Text(title,Modifier.semantics{heading()},style=MaterialTheme.typography.titleLarge)
            if(!summary.isNullOrBlank())Text(summary,style=MaterialTheme.typography.bodyMedium,color=MaterialTheme.colorScheme.onSurfaceVariant)
            content()
        }
    }
}

/** A status must have text; color alone is not evidence that an alarm is ready. */
@Composable fun StatusNotice(kind:NoticeKind,title:String,message:String,actionLabel:String?=null,onAction:(()->Unit)?=null){
    val scheme=MaterialTheme.colorScheme
    val preferred=when(kind){
        NoticeKind.INFO->scheme.primary
        NoticeKind.SUCCESS->Color(0xFF2E7D32)
        NoticeKind.ATTENTION->Color(0xFF946200)
        NoticeKind.ERROR->scheme.error
    }
    fun Color.argb()=toArgb().toLong() and 0xffffffffL
    val ink=Color(SemanticInk.readable(preferred.argb(),scheme.surface.argb(),scheme.onSurface.argb()))
    OutlinedCard(Modifier.fillMaxWidth().semantics{if(kind==NoticeKind.ERROR||kind==NoticeKind.ATTENTION)liveRegion=LiveRegionMode.Polite},colors=CardDefaults.outlinedCardColors(containerColor=scheme.surface)){
        Column(Modifier.padding(ClockSpacing.section),verticalArrangement=Arrangement.spacedBy(6.dp)){
            Text(title,style=MaterialTheme.typography.titleMedium,color=ink)
            Text(message,style=MaterialTheme.typography.bodyMedium)
            if(actionLabel!=null&&onAction!=null)TextButton(onClick=onAction,modifier=Modifier.heightIn(min=ClockSpacing.touch)){Text(actionLabel)}
        }
    }
}

/** Full-row accessible selection. The radio indicator is not a second click target. */
@Composable fun GoalChoice(title:String,detail:String,selected:Boolean,onSelect:()->Unit,enabled:Boolean=true){
    Surface(Modifier.fillMaxWidth(),shape=MaterialTheme.shapes.medium,
        color=if(selected)MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surface,
        border=if(selected)androidx.compose.foundation.BorderStroke(2.dp,MaterialTheme.colorScheme.primary)else
            androidx.compose.foundation.BorderStroke(1.dp,MaterialTheme.colorScheme.outlineVariant)){
        Row(Modifier.fillMaxWidth().selectable(selected=selected,enabled=enabled,role=Role.RadioButton,onClick=onSelect)
            .heightIn(min=ClockSpacing.row).padding(ClockSpacing.section),
            verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(ClockSpacing.small)){
            RadioButton(selected,onClick=null,enabled=enabled)
            Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(2.dp)){
                Text(title,style=MaterialTheme.typography.titleMedium)
                Text(detail,style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable fun FormActions(primary:String,onPrimary:()->Unit,secondary:String,onSecondary:()->Unit,
    enabled:Boolean=true,busy:Boolean=false){
    BoxWithConstraints(Modifier.fillMaxWidth()){
        if(SepidehLayoutPolicy.stackActions(maxWidth.value,LocalDensity.current.fontScale)){
            Column(verticalArrangement=Arrangement.spacedBy(8.dp)){
                Button(onPrimary,Modifier.fillMaxWidth().heightIn(min=ClockSpacing.touch),enabled=enabled&&!busy){Text(primary)}
                OutlinedButton(onSecondary,Modifier.fillMaxWidth().heightIn(min=ClockSpacing.touch),enabled=!busy){Text(secondary)}
            }
        }else{
            Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
                Button(onPrimary,Modifier.weight(1f).heightIn(min=ClockSpacing.touch),enabled=enabled&&!busy){Text(primary)}
                OutlinedButton(onSecondary,Modifier.weight(1f).heightIn(min=ClockSpacing.touch),enabled=!busy){Text(secondary)}
            }
        }
    }
}

/** A single accessible action for the whole checkbox row. */
@Composable fun CheckOption(title:String,checked:Boolean,onChange:(Boolean)->Unit,enabled:Boolean=true,detail:String?=null){
    Row(Modifier.fillMaxWidth().toggleable(value=checked,enabled=enabled,role=Role.Checkbox,onValueChange=onChange)
        .heightIn(min=ClockSpacing.touch).padding(vertical=6.dp),
        verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)){
        Checkbox(checked,onCheckedChange=null,enabled=enabled)
        Column(Modifier.weight(1f)){
            Text(title,style=MaterialTheme.typography.bodyLarge)
            if(!detail.isNullOrBlank())Text(detail,style=MaterialTheme.typography.bodySmall)
        }
    }
}

/** Two actions, independently enabled, with adaptive layout. */
@Composable fun ActionPair(first:String,onFirst:()->Unit,second:String,onSecond:()->Unit,
    firstEnabled:Boolean=true,secondEnabled:Boolean=true){
    BoxWithConstraints(Modifier.fillMaxWidth()){
        if(SepidehLayoutPolicy.stackActions(maxWidth.value,LocalDensity.current.fontScale)){
            Column(verticalArrangement=Arrangement.spacedBy(6.dp)){
                Button(onFirst,Modifier.fillMaxWidth().heightIn(min=ClockSpacing.touch),enabled=firstEnabled){Text(first)}
                OutlinedButton(onSecond,Modifier.fillMaxWidth().heightIn(min=ClockSpacing.touch),enabled=secondEnabled){Text(second)}
            }
        }else Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
            Button(onFirst,Modifier.weight(1f).heightIn(min=ClockSpacing.touch),enabled=firstEnabled){Text(first)}
            OutlinedButton(onSecond,Modifier.weight(1f).heightIn(min=ClockSpacing.touch),enabled=secondEnabled){Text(second)}
        }
    }
}
