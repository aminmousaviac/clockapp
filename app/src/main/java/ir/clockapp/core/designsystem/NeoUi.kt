package ir.clockapp.core.designsystem

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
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

/** Shadow color of the current theme. */
val LocalNeoShadow=staticCompositionLocalOf{Neo.ink}

/** The shadow takes real layout space, so it is never clipped and never overlaps a neighbour. */
fun Modifier.neoShadow(color:Color,offset:Dp=Neo.shadow,radius:Dp=Neo.radius):Modifier=absolutePadding(right=offset,bottom=offset).drawBehind{
    drawRoundRect(color,topLeft=Offset(offset.toPx(),offset.toPx()),size=size,cornerRadius=CornerRadius(radius.toPx()))
}

@Composable fun NeoCard(modifier:Modifier=Modifier,color:Color=MaterialTheme.colorScheme.surface,
    contentColor:Color=MaterialTheme.colorScheme.onSurface,onClick:(()->Unit)?=null,content:@Composable ()->Unit){
    val line=MaterialTheme.colorScheme.outline
    val shadowed=modifier.neoShadow(LocalNeoShadow.current)
    val border=BorderStroke(Neo.border,line)
    if(onClick==null)Surface(modifier=shadowed,shape=Neo.shape,color=color,contentColor=contentColor,border=border,content=content)
    else Surface(onClick=onClick,modifier=shadowed,shape=Neo.shape,color=color,contentColor=contentColor,border=border,content=content)
}

@Composable fun NeoButton(onClick:()->Unit,modifier:Modifier=Modifier,enabled:Boolean=true,primary:Boolean=true,contentPadding:PaddingValues=ButtonDefaults.ContentPadding,
    content:@Composable RowScope.()->Unit){
    val c=MaterialTheme.colorScheme
    Button(onClick=onClick,enabled=enabled,shape=Neo.shape,
        modifier=modifier.neoShadow(if(enabled)LocalNeoShadow.current else Color.Transparent).heightIn(min=48.dp),
        border=BorderStroke(Neo.border,if(enabled)c.outline else c.outline.copy(alpha=.38f)),
        colors=ButtonDefaults.buttonColors(containerColor=if(primary)c.primary else c.surface,
            contentColor=if(primary)c.onPrimary else c.onSurface),
        contentPadding=contentPadding,content=content)
}

@Composable fun NeoOutlinedButton(onClick:()->Unit,modifier:Modifier=Modifier,enabled:Boolean=true,contentPadding:PaddingValues=ButtonDefaults.ContentPadding,content:@Composable RowScope.()->Unit){
    NeoButton(onClick=onClick,modifier=modifier,enabled=enabled,primary=false,contentPadding=contentPadding,content=content)
}

@Composable fun NeoPanel(modifier:Modifier=Modifier,color:Color=MaterialTheme.colorScheme.surface,content:@Composable ColumnScope.()->Unit){
    NeoCard(modifier,color=color){Column(content=content)}
}

@Composable fun NeoTabs(labels:List<String>,selected:Int,modifier:Modifier=Modifier,onSelect:(Int)->Unit){
    val c=MaterialTheme.colorScheme
    val shade=LocalNeoShadow.current
    // More than four labels wrap onto rows of three so that none gets squeezed or hidden off screen.
    val columns=if(labels.size>4)3 else labels.size.coerceAtLeast(1)
    Column(modifier.fillMaxWidth().selectableGroup(),verticalArrangement=Arrangement.spacedBy(8.dp)){
        labels.withIndex().toList().chunked(columns).forEach{group->
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)){
                group.forEach{(index,label)->
                    val on=index==selected
                    Surface(modifier=Modifier.weight(1f).heightIn(min=48.dp).neoShadow(if(on)shade else Color.Transparent,3.dp)
                        .selectable(selected=on,role=Role.Tab,onClick={onSelect(index)}),
                        shape=Neo.shape,color=if(on)c.primary else c.surface,contentColor=if(on)c.onPrimary else c.onSurface,
                        border=BorderStroke(if(on)Neo.border else 1.5.dp,c.outline)){
                        Box(Modifier.padding(horizontal=4.dp,vertical=10.dp),contentAlignment=Alignment.Center){
                            Text(label,style=MaterialTheme.typography.labelLarge,textAlign=TextAlign.Center)
                        }
                    }
                }
                repeat(columns-group.size){Spacer(Modifier.weight(1f))}
            }
        }
    }
}
