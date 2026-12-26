package ir.clockapp.feature.widget

import ir.clockapp.core.designsystem.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import ir.clockapp.engine.calendar.*
import ir.clockapp.feature.clock.cl
import java.time.ZoneId

@Composable internal fun WidgetZoneControls(o:ClockOptions,fa:Boolean=o.fa,change:(ClockOptions)->Unit){
    var picker by rememberSaveable{mutableStateOf(0)}
    Text(cl(fa,"Widget time zone","منطقه زمانی ویجت"),style=MaterialTheme.typography.titleLarge)
    Text(cl(fa,"Each widget has its own city. Local follows the phone's time zone.","هر ویجت شهر مستقل دارد؛ ساعت محلی تابع منطقه زمانی گوشی است."),style=MaterialTheme.typography.bodySmall)
    NeoOutlinedButton(onClick={picker=1},modifier=Modifier.fillMaxWidth()){
        Text(cl(fa,"Primary: ","ساعت اصلی: ")+(o.primaryZone?.let{WidgetZones.title(it,fa)}?:cl(fa,"Device time","زمان محلی گوشی")))
    }
    NeoOutlinedButton(onClick={picker=2},modifier=Modifier.fillMaxWidth()){
        Text(cl(fa,"Second clock: ","ساعت دوم: ")+(o.secondaryZone?.let{WidgetZones.title(it,fa)}?:cl(fa,"Off","خاموش")))
    }
    Text(cl(fa,"The date follows the primary city. Next alarm remains in device time. Very small widgets may hide the second clock; resize to show it.","تاریخ تابع شهر اصلی است؛ زنگ بعدی با زمان محلی گوشی نمایش داده می‌شود. در ویجت بسیار کوچک، ساعت دوم ممکن است پنهان شود؛ اندازه را بزرگ‌تر کن."),style=MaterialTheme.typography.bodySmall)
    if(picker!=0){
        var query by rememberSaveable{mutableStateOf("")}
        val all=remember{ZoneId.getAvailableZoneIds().sorted()}
        val featured=listOf("Asia/Tehran","Europe/London","Europe/Berlin","America/New_York","Asia/Tokyo","Asia/Dubai","Europe/Paris","Europe/Istanbul","Asia/Kabul","Asia/Shanghai","Australia/Sydney")
        val ordered=remember(all){(featured.filter{it in all}+all).distinct()}
        fun choose(id:String?){
            if(picker==1)change(o.copy(primaryZone=id,secondaryZone=o.secondaryZone?.takeIf{it!=(id?:ZoneId.systemDefault().id)}))
            else change(o.copy(secondaryZone=id))
            picker=0
        }
        AlertDialog(onDismissRequest={picker=0},title={Text(if(picker==1)cl(fa,"Primary city","شهر ساعت اصلی")else cl(fa,"Second city","شهر ساعت دوم"))},text={
            Column(verticalArrangement=Arrangement.spacedBy(4.dp)){
                OutlinedTextField(query,{query=it},label={Text(cl(fa,"Search city / zone","جست‌وجوی شهر / منطقه"))},singleLine=true,modifier=Modifier.fillMaxWidth())
                TextButton(onClick={choose(null)}){Text(if(picker==1)cl(fa,"Device time","زمان محلی گوشی")else cl(fa,"Off","بدون ساعت دوم"))}
                LazyColumn(Modifier.heightIn(max=300.dp)){
                    items(ordered.filter{id->(picker==1||id!=WidgetZones.primary(o).id)&&(id.replace('_',' ').contains(query,true)||WidgetZones.title(id,fa).contains(query,true))},key={it}){id->
                        TextButton(onClick={choose(id)},modifier=Modifier.fillMaxWidth()){
                            Column(Modifier.fillMaxWidth()){
                                Text(WidgetZones.title(id,fa))
                                Text(id.replace('_',' '),style=MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }
        },confirmButton={TextButton(onClick={picker=0}){Text(cl(fa,"Close","بستن"))}})
    }
}
