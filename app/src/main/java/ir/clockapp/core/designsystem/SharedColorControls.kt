package ir.clockapp.core.designsystem

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import ir.clockapp.ClockApplication
import kotlinx.coroutines.launch
import java.util.UUID
import kotlin.math.roundToInt

/** A field opens a transactional visual picker; dismiss never mutates the target. */
@Composable fun SharedColorField(fa:Boolean,label:String,value:Long?,fallback:Long,onChange:(Long?)->Unit,allowReset:Boolean=false){
    var open by rememberSaveable{mutableStateOf(false)}
    val color=value?:fallback
    OutlinedCard(onClick={open=true},modifier=Modifier.fillMaxWidth()){
        Row(Modifier.padding(10.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)){
            Box(Modifier.size(42.dp).background(Color(color),MaterialTheme.shapes.small).border(1.dp,MaterialTheme.colorScheme.outline,MaterialTheme.shapes.small))
            Column(Modifier.weight(1f)){Text(label);Text(if(value==null&&allowReset)local(fa,"Inherited","ارث‌بری از پالت")else "#"+ColorHex.format(color),style=MaterialTheme.typography.bodySmall)}
            Text(local(fa,"Choose","انتخاب"),color=MaterialTheme.colorScheme.primary)
        }
    }
    if(allowReset&&value!=null)TextButton(onClick={onChange(null)}){Text(local(fa,"Use palette color","استفاده از رنگ پالت"))}
    if(open)SharedColorPicker(fa,label,color,{open=false}){onChange(it);open=false}
}

@Composable fun SharedColorPicker(fa:Boolean,title:String,initial:Long,onDismiss:()->Unit,onApply:(Long)->Unit){
    val store=(LocalContext.current.applicationContext as ClockApplication).settings
    val collection by store.colorCollection.collectAsState(initial=ColorCollection())
    val scope=rememberCoroutineScope()
    val start=remember(initial){ColorMath.hsv(initial)}
    var h by rememberSaveable{mutableFloatStateOf(start.hue)}
    var s by rememberSaveable{mutableFloatStateOf(start.saturation)}
    var v by rememberSaveable{mutableFloatStateOf(start.value)}
    var raw by rememberSaveable{mutableStateOf(ColorHex.format(initial))}
    var error by rememberSaveable{mutableStateOf(false)}
    val chosen=ColorMath.argb(Hsv(h,s,v))
    fun update(next:Hsv){h=next.hue;s=next.saturation;v=next.value;raw=ColorHex.format(ColorMath.argb(next))}
    fun choose(c:Long){update(ColorMath.hsv(c))}
    Dialog(onDismissRequest=onDismiss){
        Surface(shape=MaterialTheme.shapes.large,color=MaterialTheme.colorScheme.surface){
            Column(Modifier.fillMaxWidth().padding(16.dp),verticalArrangement=Arrangement.spacedBy(10.dp)){
                Text(title,style=MaterialTheme.typography.titleLarge)
                Column(Modifier.weight(1f,fill=false).heightIn(max=530.dp).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(8.dp)){
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr){
                        val planeUpdate by rememberUpdatedState<(Float,Float,Float,Float)->Unit>({x,y,w,height->update(ColorPickerMath.plane(h,x,y,w,height))})
                        Canvas(Modifier.fillMaxWidth().height(170.dp)
                            .semantics{contentDescription=local(fa,"Saturation and brightness color plane; sliders below are also available","صفحه لمسی اشباع و روشنایی؛ اسلایدرهای قابل دسترس در پایین")}
                            .pointerInput(Unit){awaitEachGesture{
                                val down=awaitFirstDown(requireUnconsumed=false)
                                planeUpdate(down.position.x,down.position.y,size.width.toFloat(),size.height.toFloat());down.consume()
                                while(true){
                                    val event=awaitPointerEvent()
                                    val change=event.changes.firstOrNull{it.id==down.id}?:break
                                    if(!change.pressed)break
                                    planeUpdate(change.position.x,change.position.y,size.width.toFloat(),size.height.toFloat());change.consume()
                                }
                            }}){
                            val hue=Color(ColorMath.argb(Hsv(h,1f,1f)))
                            drawRect(Brush.horizontalGradient(listOf(Color.White,hue)))
                            drawRect(Brush.verticalGradient(listOf(Color.Transparent,Color.Black)))
                            val pos=Offset(s*size.width,(1f-v)*size.height)
                            val radius=8.dp.toPx()
                            drawCircle(Color.Black,radius+2.dp.toPx(),pos,style=Stroke(2.dp.toPx()))
                            drawCircle(Color.White,radius,pos,style=Stroke(2.dp.toPx()))
                        }
                        val hueUpdate by rememberUpdatedState<(Float,Float)->Unit>({x,w->if(w>0)update(Hsv((x/w).coerceIn(0f,1f)*359.999f,s,v))})
                        Canvas(Modifier.fillMaxWidth().height(48.dp).semantics{contentDescription=local(fa,"Touch hue strip","نوار لمسی طیف رنگ")}
                            .pointerInput(Unit){awaitEachGesture{
                                val down=awaitFirstDown(requireUnconsumed=false)
                                hueUpdate(down.position.x,size.width.toFloat());down.consume()
                                while(true){
                                    val event=awaitPointerEvent()
                                    val change=event.changes.firstOrNull{it.id==down.id}?:break
                                    if(!change.pressed)break
                                    hueUpdate(change.position.x,size.width.toFloat());change.consume()
                                }
                            }}){
                            drawRect(Brush.horizontalGradient(listOf(Color.Red,Color.Yellow,Color.Green,Color.Cyan,Color.Blue,Color.Magenta,Color.Red)))
                            val x=(h/360f)*size.width
                            val center=Offset(x,size.height/2)
                            drawCircle(Color.Black,10.dp.toPx(),center,style=Stroke(3.dp.toPx()))
                            drawCircle(Color.White,8.dp.toPx(),center,style=Stroke(2.dp.toPx()))
                        }
                    }
                    Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)){
                        Box(Modifier.size(48.dp).background(Color(chosen),MaterialTheme.shapes.small).border(1.dp,MaterialTheme.colorScheme.outline,MaterialTheme.shapes.small))
                        OutlinedTextField(raw,{input->raw=ColorHex.clean(input);ColorHex.parse(raw)?.let{val n=ColorMath.hsv(it);h=n.hue;s=n.saturation;v=n.value}},
                            label={Text("HEX #")},singleLine=true,isError=ColorHex.parse(raw)==null,modifier=Modifier.weight(1f))
                        TextButton(enabled=ColorHex.parse(raw)!=null&&(chosen in collection.favorites||collection.favorites.size<48),onClick={
                            scope.launch{runCatching{store.toggleFavoriteColor(chosen)}.onFailure{error=true}}
                        }){Text(if(chosen in collection.favorites)local(fa,"★ Saved","★ محبوب") else local(fa,"☆ Favorite","☆ محبوب"))}
                    }
                    // Accessible keyboard/TalkBack controls also provide precise numerical adjustments.
                    Text(local(fa,"Hue","طیف رنگ")+" · "+h.roundToInt()+"°",style=MaterialTheme.typography.labelMedium)
                    Slider(h,{update(Hsv(it,s,v))},valueRange=0f..359.999f,modifier=Modifier.semantics{contentDescription=local(fa,"Hue","طیف رنگ")})
                    Text(local(fa,"Saturation","اشباع")+" · "+(s*100).roundToInt()+"%",style=MaterialTheme.typography.labelMedium)
                    Slider(s,{update(Hsv(h,it,v))},valueRange=0f..1f,modifier=Modifier.semantics{contentDescription=local(fa,"Saturation","اشباع")})
                    Text(local(fa,"Brightness","روشنایی")+" · "+(v*100).roundToInt()+"%",style=MaterialTheme.typography.labelMedium)
                    Slider(v,{update(Hsv(h,s,it))},valueRange=0f..1f,modifier=Modifier.semantics{contentDescription=local(fa,"Brightness","روشنایی")})
                    ColorSwatches(local(fa,"Favorites","رنگ‌های محبوب"),collection.favorites,chosen,::choose)
                    ColorSwatches(local(fa,"Recent colors","رنگ‌های اخیر"),collection.recent,chosen,::choose)
                    if(error)Text(local(fa,"Unable to save color collection","ذخیره مجموعه رنگ ناموفق بود"),color=MaterialTheme.colorScheme.error)
                }
                Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.End){
                    TextButton(onClick=onDismiss){Text(local(fa,"Cancel","انصراف"))}
                    Button(enabled=ColorHex.parse(raw)!=null,onClick={
                        val c=ColorHex.parse(raw)?:return@Button
                        scope.launch{runCatching{store.recordColor(c)}.onSuccess{onApply(c)}.onFailure{error=true}}
                    }){Text(local(fa,"Apply color","اعمال رنگ"))}
                }
            }
        }
    }
}
@Composable private fun ColorSwatches(title:String,colors:List<Long>,active:Long,choose:(Long)->Unit){
    if(colors.isEmpty())return
    Text(title,style=MaterialTheme.typography.titleSmall)
    colors.chunked(5).forEach{row->
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(4.dp)){
            row.forEach{c->Box(Modifier.weight(1f).heightIn(min=48.dp).clickable(role=Role.Button){choose(c)}.semantics{contentDescription="#"+ColorHex.format(c);selected=c==active},contentAlignment=Alignment.Center){
                Box(Modifier.size(34.dp).background(Color(c),CircleShape).border(if(c==active)3.dp else 1.dp,if(c==active)MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,CircleShape))
            }}
            repeat(5-row.size){Spacer(Modifier.weight(1f))}
        }
    }
}

@Composable fun SharedPaletteGrid(fa:Boolean,presets:List<PalettePreset>,active:(PalettePreset)->Boolean={false},select:(PalettePreset)->Unit){
    BoxWithConstraints(Modifier.fillMaxWidth()){
        val columns=if(maxWidth>=480.dp)3 else if(maxWidth>=250.dp)2 else 1
        Column(verticalArrangement=Arrangement.spacedBy(6.dp)){
            presets.chunked(columns).forEach{row->Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(6.dp)){
                row.forEach{p->PaletteTile(if(fa)p.fa else p.en,p.colors,active(p),Modifier.weight(1f)){select(p)}}
                repeat(columns-row.size){Spacer(Modifier.weight(1f))}
            }}
        }
    }
}
@Composable private fun PaletteTile(title:String,p:PaletteColors,active:Boolean,modifier:Modifier,onClick:()->Unit){
    OutlinedCard(onClick=onClick,modifier=modifier.semantics{selected=active},border=androidx.compose.foundation.BorderStroke(if(active)2.dp else 1.dp,if(active)MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant)){
        Column(Modifier.padding(8.dp),verticalArrangement=Arrangement.spacedBy(4.dp)){
            Row(Modifier.fillMaxWidth().height(32.dp),horizontalArrangement=Arrangement.spacedBy(3.dp)){
                listOf(p.background,p.surface,p.accent,p.text()).forEach{c->Box(Modifier.weight(1f).fillMaxHeight().background(Color(c),MaterialTheme.shapes.extraSmall).border(1.dp,MaterialTheme.colorScheme.outlineVariant,MaterialTheme.shapes.extraSmall))}
            }
            Text((if(active)"✓ "else "")+title,style=MaterialTheme.typography.labelMedium)
        }
    }
}
/** One named library is shared with the existing app-theme manager. Applying copies compatible roles only. */
@Composable fun SharedPaletteLibrary(fa:Boolean,current:PaletteColors,onApply:(PaletteColors)->Unit,allowSave:Boolean=true){
    val store=(LocalContext.current.applicationContext as ClockApplication).settings
    val saved by store.savedThemes.collectAsState(initial=emptyList())
    val scope=rememberCoroutineScope()
    var expanded by rememberSaveable{mutableStateOf(false)}
    var naming by rememberSaveable{mutableStateOf(false)}
    var name by rememberSaveable{mutableStateOf("")}
    var error by rememberSaveable{mutableStateOf(false)}
    OutlinedButton(onClick={expanded=!expanded},modifier=Modifier.fillMaxWidth()){Text(local(fa,"Personal palettes","پالت‌های شخصی")+" ("+saved.size+") "+if(expanded)"−" else "+")}
    if(expanded){
        Text(local(fa,"Shared with app themes. Applying a palette copies color roles, not layout, images or widget transparency.","مشترک با تم‌های برنامه؛ فقط نقش‌های رنگ کپی می‌شوند، نه چیدمان، تصویر یا شفافیت ویجت."),style=MaterialTheme.typography.bodySmall)
        saved.chunked(2).forEach{row->Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(6.dp)){
            row.forEach{p->val colors=PaletteColors.from(p);PaletteTile(p.name,colors,current==colors,Modifier.weight(1f)){onApply(colors)}}
            if(row.size==1)Spacer(Modifier.weight(1f))
        }}
        if(saved.isEmpty())Text(local(fa,"No saved palettes yet","هنوز پالتی ذخیره نشده است"),style=MaterialTheme.typography.bodySmall)
        if(allowSave)OutlinedButton(enabled=saved.size<SavedThemesCodec.LIMIT,onClick={name="";error=false;naming=true},modifier=Modifier.fillMaxWidth()){Text(local(fa,"Save current colors as a palette","ذخیره رنگ‌های فعلی به‌عنوان پالت"))}
        if(allowSave&&saved.size>=SavedThemesCodec.LIMIT)Text(local(fa,"Library full. Manage personal themes in Appearance.","کتابخانه پر است؛ تم‌های شخصی را در بخش ظاهر مدیریت کن."),style=MaterialTheme.typography.bodySmall)
    }
    if(naming)AlertDialog(onDismissRequest={naming=false},title={Text(local(fa,"Palette name","نام پالت"))},text={
        Column{OutlinedTextField(name,{name=it.take(100)},singleLine=true,label={Text(local(fa,"Name","نام"))});if(error)Text(local(fa,"Save failed","ذخیره ناموفق"),color=MaterialTheme.colorScheme.error)}
    },confirmButton={TextButton(enabled=name.isNotBlank(),onClick={scope.launch{
        runCatching{store.saveTheme(SavedTheme(UUID.randomUUID().toString(),name.trim(),current.custom(),current.ink))}.onSuccess{naming=false}.onFailure{error=true}
    }}){Text(local(fa,"Save","ذخیره"))}},dismissButton={TextButton(onClick={naming=false}){Text(local(fa,"Cancel","انصراف"))}})
}
