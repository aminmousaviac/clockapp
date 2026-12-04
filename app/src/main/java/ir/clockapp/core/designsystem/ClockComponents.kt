package ir.clockapp.core.designsystem

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

object ClockSpacing {
    val small=8.dp
    val medium=16.dp
    val large=24.dp
    val touch=48.dp
    val contentMax=720.dp
}
fun local(fa:Boolean,en:String,ps:String)=if(fa)ps else en

@Composable fun SectionHeading(title:String,subtitle:String?=null){
    Column(verticalArrangement=Arrangement.spacedBy(4.dp)){
        Text(title,style=MaterialTheme.typography.headlineSmall)
        if(subtitle!=null)Text(subtitle,style=MaterialTheme.typography.bodyMedium,color=MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
@Composable fun DestinationCard(title:String,subtitle:String,icon:ImageVector,onClick:()->Unit){
    OutlinedCard(onClick=onClick,modifier=Modifier.fillMaxWidth().heightIn(min=72.dp)){
        Row(Modifier.fillMaxWidth().padding(ClockSpacing.medium),verticalAlignment=Alignment.CenterVertically,
            horizontalArrangement=Arrangement.spacedBy(12.dp)){
            Box(Modifier.size(48.dp).background(MaterialTheme.colorScheme.primary.copy(alpha=.12f),MaterialTheme.shapes.medium),contentAlignment=Alignment.Center){
                Icon(icon,contentDescription=null,tint=MaterialTheme.colorScheme.primary)
            }
            Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(2.dp)){
                Text(title,style=MaterialTheme.typography.titleMedium)
                Text(subtitle,style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
@Composable fun CreatorCredit(){
    Text("Created ByJavad",modifier=Modifier.fillMaxWidth().padding(vertical=12.dp),
        textAlign=TextAlign.Center,style=MaterialTheme.typography.labelSmall,
        color=MaterialTheme.colorScheme.onSurfaceVariant)
}
