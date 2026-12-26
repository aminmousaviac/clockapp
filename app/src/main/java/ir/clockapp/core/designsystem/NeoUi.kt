package ir.clockapp.core.designsystem

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Neobrutalism tokens: thick ink border, hard offset shadow, flat bright fills. */
object Neo {
    val border=2.5.dp
    val shadow=4.dp
    val radius=8.dp
    val shape=RoundedCornerShape(8.dp)
    val ink=Color(0xFF111111)
    val yellow=Color(0xFFFFD23F)
    val pink=Color(0xFFFF9EBB)
    val mint=Color(0xFF86E3B5)
    val blue=Color(0xFF93C9FF)
}

fun Modifier.neoShadow(color:Color,offset:Dp=Neo.shadow,radius:Dp=Neo.radius):Modifier=drawBehind{
    drawRoundRect(color,topLeft=Offset(offset.toPx(),offset.toPx()),size=size,cornerRadius=CornerRadius(radius.toPx()))
}

@Composable fun NeoCard(modifier:Modifier=Modifier,color:Color=MaterialTheme.colorScheme.surface,
    contentColor:Color=MaterialTheme.colorScheme.onSurface,onClick:(()->Unit)?=null,content:@Composable ()->Unit){
    val line=MaterialTheme.colorScheme.outline
    val shadowed=modifier.neoShadow(line)
    val border=BorderStroke(Neo.border,line)
    if(onClick==null)Surface(modifier=shadowed,shape=Neo.shape,color=color,contentColor=contentColor,border=border,content=content)
    else Surface(onClick=onClick,modifier=shadowed,shape=Neo.shape,color=color,contentColor=contentColor,border=border,content=content)
}

@Composable fun NeoButton(onClick:()->Unit,modifier:Modifier=Modifier,enabled:Boolean=true,primary:Boolean=true,
    content:@Composable RowScope.()->Unit){
    val c=MaterialTheme.colorScheme
    Button(onClick=onClick,enabled=enabled,shape=Neo.shape,
        modifier=(if(enabled)modifier.neoShadow(c.outline)else modifier).heightIn(min=48.dp),
        border=BorderStroke(Neo.border,if(enabled)c.outline else c.outline.copy(alpha=.38f)),
        colors=ButtonDefaults.buttonColors(containerColor=if(primary)c.primary else c.surface,
            contentColor=if(primary)c.onPrimary else c.onSurface),
        content=content)
}
