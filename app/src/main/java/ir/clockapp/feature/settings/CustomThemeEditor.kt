package ir.clockapp.feature.settings
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import ir.clockapp.core.designsystem.*
import ir.clockapp.feature.challenges.ChallengeFullPage

@Composable internal fun CustomThemeEditor(fa:Boolean,initial:CustomPalette,onClose:()->Unit,onSave:(CustomPalette)->Unit){
    fun hex(v:Long)=String.format(java.util.Locale.ROOT,"%06X",v and 0xffffffL)
    fun parse(s:String)=s.takeIf{it.length==6}?.toLongOrNull(16)?.or(0xff000000L)
    var bg by rememberSaveable{mutableStateOf(hex(initial.background))}
    var panel by rememberSaveable{mutableStateOf(hex(initial.surface))}
    var primary by rememberSaveable{mutableStateOf(hex(initial.primary))}
    val colors=listOf(parse(bg),parse(panel),parse(primary))
    val draft=if(colors.all{it!=null})CustomPalette(colors[0]!!,colors[1]!!,colors[2]!!)else null
    ChallengeFullPage(local(fa,"Custom theme","تم دلخواه"),fa,onClose){
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(12.dp)){
            ClockTheme(ir.clockapp.core.model.AppTheme.MIDNIGHT,draft?:initial){
                Surface(color=MaterialTheme.colorScheme.background,shape=MaterialTheme.shapes.large){
                    Column(Modifier.fillMaxWidth().padding(16.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){
                        Text("07:20",style=MaterialTheme.typography.displayMedium)
                        ElevatedCard(Modifier.fillMaxWidth()){Column(Modifier.padding(12.dp)){Text(local(fa,"University alarm","زنگ دانشگاه"));Text(local(fa,"Smart wake-up","بیدارباش هوشمند"),color=MaterialTheme.colorScheme.primary)}}
                        Button(onClick={},modifier=Modifier.fillMaxWidth()){Text(local(fa,"Preview button","نمونه دکمه"))}
                    }
                }
            }
            Text(local(fa,"Start with a palette or enter your own six-digit HEX colors. Text and accent colors are adjusted if necessary for contrast.","از یک پالت شروع کن یا رنگ‌های شش‌رقمی HEX را وارد کن؛ برای خوانایی رنگ متن و تأکید در صورت نیاز اصلاح می‌شوند."))
            ClockPalettes.choices.chunked(3).forEach{row->Row(horizontalArrangement=Arrangement.spacedBy(4.dp)){
                row.forEach{p->OutlinedButton(onClick={bg=hex(p.background);panel=hex(p.surface);primary=hex(p.primary)},modifier=Modifier.weight(1f)){Text(if(fa)p.faTitle else p.title,style=MaterialTheme.typography.labelSmall)}}
            }}
            listOf(Triple(local(fa,"Background","پس‌زمینه"),bg,{v:String->bg=v}),Triple(local(fa,"Cards","کارت‌ها"),panel,{v:String->panel=v}),Triple(local(fa,"Accent","رنگ اصلی"),primary,{v:String->primary=v})).forEach{(label,value,set)->
                OutlinedTextField(value,{set(it.filter{c->c in '0'..'9'||c.uppercaseChar() in 'A'..'F'}.take(6))},label={Text(label)},singleLine=true,isError=parse(value)==null,modifier=Modifier.fillMaxWidth())
            }
            if(draft!=null&&(draft.resolve().surface!=draft.surface||draft.resolve().primary!=draft.primary))Text(local(fa,"Preview uses contrast-safe adjusted colors.","پیش‌نمایش از رنگ‌های اصلاح‌شده برای کنتراست استفاده می‌کند."))
        }
        Button(enabled=draft!=null,onClick={draft?.let(onSave)},modifier=Modifier.fillMaxWidth().heightIn(min=52.dp)){Text(local(fa,"Save custom theme","ذخیره تم دلخواه"))}
    }
}
