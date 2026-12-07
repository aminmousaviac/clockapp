package ir.clockapp.core.designsystem

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

object ClockSpacing {
    val small=8.dp
    val medium=16.dp
    val large=24.dp
    val touch=48.dp
    val row=64.dp
    val section=12.dp
    val contentMax=720.dp
}
fun local(fa:Boolean,en:String,ps:String)=if(fa)ps else en

@Composable fun SectionHeading(title:String,subtitle:String?=null){
    Column(verticalArrangement=Arrangement.spacedBy(4.dp)){
        Text(title,style=MaterialTheme.typography.titleLarge)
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
