package ir.clockapp.core.designsystem

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.unit.dp

object ClockSpacing {
    val small=8.dp
    val medium=16.dp
    val large=24.dp
    val touch=SepidehLayoutPolicy.MIN_TOUCH_DP.dp
    val row=64.dp
    val section=12.dp
    val contentMax=SepidehLayoutPolicy.PAGE_MAX_DP.dp
}
fun local(fa:Boolean,en:String,ps:String)=if(fa)ps else en

@Composable fun SectionHeading(title:String,subtitle:String?=null){
    Column(verticalArrangement=Arrangement.spacedBy(4.dp)){
        Text(title,modifier=Modifier.semantics{heading()},style=MaterialTheme.typography.titleLarge)
        if(subtitle!=null)Text(subtitle,style=MaterialTheme.typography.bodyMedium,color=MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
/** Existing destination API, now a quiet list row instead of a separate card for every link. */
@Composable fun DestinationCard(title:String,subtitle:String,icon:ImageVector,onClick:()->Unit){
    val rtl=LocalLayoutDirection.current==LayoutDirection.Rtl
    Surface(onClick=onClick,modifier=Modifier.fillMaxWidth().heightIn(min=ClockSpacing.row),
        color=MaterialTheme.colorScheme.background,shape=MaterialTheme.shapes.small){
        Row(Modifier.fillMaxWidth().padding(horizontal=ClockSpacing.small,vertical=ClockSpacing.small),
            verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)){
            Icon(icon,contentDescription=null,tint=MaterialTheme.colorScheme.onSurfaceVariant,modifier=Modifier.size(24.dp))
            Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(2.dp)){
                Text(title,style=MaterialTheme.typography.titleMedium)
                if(subtitle.isNotBlank())Text(subtitle,style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(Icons.Default.KeyboardArrowRight,contentDescription=null,
                tint=MaterialTheme.colorScheme.onSurfaceVariant,
                modifier=Modifier.size(20.dp).graphicsLayer{scaleX=if(rtl)-1f else 1f})
        }
    }
}
@Composable fun CreatorCredit(){
    Text("Created by Javad",modifier=Modifier.fillMaxWidth().padding(vertical=12.dp),
        textAlign=TextAlign.Center,style=MaterialTheme.typography.labelSmall,
        color=MaterialTheme.colorScheme.onSurfaceVariant)
}

/** A single accessible disclosure row. Values belong to the caller, not the section. */
@Composable fun DisclosureSection(title:String,summary:String="",initiallyOpen:Boolean=false,content:@Composable ColumnScope.()->Unit){
    var open by rememberSaveable{mutableStateOf(initiallyOpen)}
    Column(Modifier.fillMaxWidth(),verticalArrangement=Arrangement.spacedBy(ClockSpacing.small)){
        DisclosureHeader(title,summary,open){open=!open}
        // Keep saveable child UI (e.g. template dialogs) while collapsed.
        val holder=androidx.compose.runtime.saveable.rememberSaveableStateHolder()
        if(open)holder.SaveableStateProvider("detail"){Column(Modifier.fillMaxWidth(),verticalArrangement=Arrangement.spacedBy(ClockSpacing.small),content=content)}
    }
}

/** Shared controlled header for both independent and mutually exclusive disclosure sections. */
@Composable fun DisclosureHeader(title:String,summary:String,expanded:Boolean,onClick:()->Unit){
    val fa=LocalLayoutDirection.current==LayoutDirection.Rtl
    Surface(onClick=onClick,modifier=Modifier.fillMaxWidth().heightIn(min=56.dp).semantics{
        role=Role.Button
        stateDescription=if(expanded)local(fa,"Expanded","باز")else local(fa,"Collapsed","بسته")
    },color=MaterialTheme.colorScheme.background){
        Row(Modifier.padding(vertical=8.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)){
            Column(Modifier.weight(1f)){
                Text(title,style=MaterialTheme.typography.titleMedium)
                if(summary.isNotBlank())Text(summary,style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(if(expanded)Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,contentDescription=null)
        }
    }
}
