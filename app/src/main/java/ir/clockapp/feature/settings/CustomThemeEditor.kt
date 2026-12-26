package ir.clockapp.feature.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import ir.clockapp.core.designsystem.*
import ir.clockapp.core.model.AppTheme
import ir.clockapp.feature.challenges.ChallengeFullPage

private fun hex(v:Long)=String.format(java.util.Locale.ROOT,"%06X",v and 0xffffffL)
private fun parse(s:String)=s.takeIf{it.length==6}?.toLongOrNull(16)?.or(0xff000000L)

@Composable internal fun CustomThemeEditor(fa:Boolean,initial:CustomPalette,onClose:()->Unit,onSave:(CustomPalette)->Unit){
    var bg by rememberSaveable{mutableStateOf(hex(initial.background))}
    var panel by rememberSaveable{mutableStateOf(hex(initial.surface))}
    var primary by rememberSaveable{mutableStateOf(hex(initial.primary))}
    var opacity by rememberSaveable{mutableIntStateOf(initial.surfaceOpacity)}
    var target by rememberSaveable{mutableIntStateOf(0)}
    fun use(p:CustomPalette){bg=hex(p.background);panel=hex(p.surface);primary=hex(p.primary);opacity=p.surfaceOpacity}
    val colors=listOf(parse(bg),parse(panel),parse(primary))
    val draft=if(colors.all{it!=null})CustomPalette(colors[0]!!,colors[1]!!,colors[2]!!,opacity)else null
    val current=when(target){0->bg;1->panel;else->primary}
    fun change(v:String){when(target){0->bg=v;1->panel=v;else->primary=v}}
    ChallengeFullPage(local(fa,"Custom theme","تم دلخواه"),fa,onClose){
        ScrollActionPage(Modifier.weight(1f),actions={
            FormActions(local(fa,"Save theme","ذخیره پوسته"),{draft?.let(onSave)},local(fa,"Cancel","انصراف"),onClose,enabled=draft!=null)
        }){
            ClockTheme(AppTheme.MIDNIGHT,draft?:initial){
                Surface(color=MaterialTheme.colorScheme.background,shape=MaterialTheme.shapes.large){
                    Column(Modifier.fillMaxWidth().padding(16.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){
                        Text(local(fa,"Live preview","پیش‌نمایش زنده"),style=MaterialTheme.typography.labelLarge)
                        Text("07:20",style=MaterialTheme.typography.displayMedium)
                        NeoPanel(Modifier.fillMaxWidth()){Column(Modifier.padding(12.dp)){Text(local(fa,"University alarm","زنگ دانشگاه"));Text(local(fa,"Smart wake-up","بیدارباش هوشمند"),color=MaterialTheme.colorScheme.primary)}}
                        Surface(color=MaterialTheme.colorScheme.primary,shape=MaterialTheme.shapes.medium,modifier=Modifier.fillMaxWidth()){
                            Text(local(fa,"Sample button","نمونه دکمه"),Modifier.padding(14.dp),color=MaterialTheme.colorScheme.onPrimary)
                        }
                    }
                }
            }
            Text(local(fa,"Select a color to edit.","رنگ بخش دلخواه را انتخاب کن."),style=MaterialTheme.typography.bodySmall)
            val names=listOf(local(fa,"Background","پس‌زمینه"),local(fa,"Cards","کارت‌ها"),local(fa,"Accent","رنگ اصلی"))
            names.chunked(2).forEachIndexed{row,group->
                Row(horizontalArrangement=Arrangement.spacedBy(6.dp)){
                    group.forEachIndexed{i,n->val index=row*2+i
                        FilterChip(target==index,{target=index},label={Text(n)},modifier=Modifier.weight(1f))
                    }
                }
            }
            key(target){
                SharedColorField(fa,names[target],parse(current),when(target){0->initial.background;1->initial.surface;else->initial.primary},{it?.let{change(hex(it))}})
            }
            Text(local(fa,"Card opacity: $opacity%","شفافیت رنگ کارت: $opacity٪"),style=MaterialTheme.typography.titleSmall)
            Slider(value=opacity.toFloat(),onValueChange={opacity=it.toInt().coerceIn(20,100)},valueRange=20f..100f)
            Text(local(fa,"Card color blends with the app background; contrast is corrected automatically.","رنگ کارت با پس‌زمینه برنامه ترکیب می‌شود؛ کنتراست برای خوانایی خودکار اصلاح می‌شود."),style=MaterialTheme.typography.bodySmall)
            if(draft!=null&&(draft.resolve().surface!=draft.blendedSurface||draft.resolve().primary!=draft.primary))Text(local(fa,"Some colors were adjusted in the preview for readability.","بعضی رنگ‌ها در پیش‌نمایش برای خوانایی اصلاح شده‌اند."),color=MaterialTheme.colorScheme.primary)
            DisclosureSection(local(fa,"Start from a palette","انتخاب پالت آماده")){
                SharedPaletteGrid(fa,PaletteCatalog.all){use(it.colors.custom())}
                SharedPaletteLibrary(fa,PaletteColors.from(draft?:initial),{use(it.custom())},allowSave=false)
            }
            Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
                NeoOutlinedButton(onClick={use(initial)},modifier=Modifier.weight(1f)){Text(local(fa,"Undo edits","لغو تغییرات"))}
                NeoOutlinedButton(onClick={use(CustomPalette())},modifier=Modifier.weight(1f)){Text(local(fa,"Default colors","رنگ‌های اولیه"))}
            }
        }
    }
}
