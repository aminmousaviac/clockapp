package ir.clockapp.feature.alarms

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import ir.clockapp.core.designsystem.local
import ir.clockapp.engine.alarm.AlarmEngine
import ir.clockapp.engine.alarm.WakeCountdown
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.delay

private fun digits(n:Long,fa:Boolean)=n.toString().let{s->if(fa)s.map{if(it in '0'..'9')('۰'.code+it.digitToInt()).toChar()else it}.joinToString("")else s}
private fun durationText(at:Long,now:Long,fa:Boolean):String {
    val total=WakeCountdown.minutesUntil(at,now)
    if(total==0L)return local(fa,"Less than a minute","کمتر از یک دقیقه")
    val parts=buildList{
        val d=total/1440;val h=(total%1440)/60;val m=total%60
        if(d>0)add(digits(d,fa)+local(fa,if(d==1L)" day"else" days"," روز"))
        if(h>0)add(digits(h,fa)+local(fa,if(h==1L)" hour"else" hours"," ساعت"))
        if(m>0)add(digits(m,fa)+local(fa,if(m==1L)" minute"else" minutes"," دقیقه"))
    }
    return parts.joinToString(local(fa," · "," و "))
}
private fun dateText(at:Long,now:Long,fa:Boolean):String{
    val zone=ZoneId.systemDefault()
    val z=Instant.ofEpochMilli(at).atZone(zone)
    val today=Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
    val label=when(z.toLocalDate()){
        today->local(fa,"Today","امروز")
        today.plusDays(1)->local(fa,"Tomorrow","فردا")
        else->z.format(DateTimeFormatter.ofPattern("EEEE, d MMM",if(fa)Locale.forLanguageTag("fa")else Locale.ENGLISH))
    }
    return label+" · "+z.format(DateTimeFormatter.ofPattern("HH:mm",Locale.ROOT))
}

/** A notice only after a successful save/enable. No alarm side effects. */
@Composable internal fun WakeCountdownNotice(fa:Boolean,profileId:String,onDismiss:()->Unit,onEdit:()->Unit){
    val c=LocalContext.current
    val revision by AlarmEngine.revision.collectAsState()
    var now by remember(profileId){mutableLongStateOf(System.currentTimeMillis())}
    LaunchedEffect(profileId){while(true){now=System.currentTimeMillis();delay(1000)}}
    val countdown=remember(profileId,revision,now){
        val legacy=profileId.takeIf{it.startsWith("legacy-")}?.substringAfter("legacy-")?.toLongOrNull()
        WakeCountdown.from(AlarmEngine.state(c),profileId,now,legacy)
    }
    if(countdown==null){LaunchedEffect(profileId){onDismiss()};return}
    val title=remember(profileId,revision){AlarmEngine.profiles(c).firstOrNull{it.id==profileId}?.title.orEmpty()}
    val available=countdown.otherEarlierAt?:countdown.firstAt
    AlertDialog(
        onDismissRequest=onDismiss,
        title={Text(local(fa,"Alarm saved","زنگ تنظیم شد"))},
        text={
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(10.dp),horizontalAlignment=Alignment.CenterHorizontally){
                if(title.isNotBlank())Text(title,style=MaterialTheme.typography.titleMedium)
                Text(local(fa,"Time until the first ring","تا اولین زنگ این بیدارباش"),style=MaterialTheme.typography.bodyMedium)
                Text(durationText(countdown.firstAt,now,fa),style=MaterialTheme.typography.headlineSmall,color=MaterialTheme.colorScheme.primary)
                Text(dateText(countdown.firstAt,now,fa),style=MaterialTheme.typography.bodyMedium)
                countdown.targetAt?.takeIf{it!=countdown.firstAt}?.let{target->
                    HorizontalDivider()
                    Text(local(fa,"Smart wake-up target","ساعت هدف بیدارباش هوشمند"),style=MaterialTheme.typography.labelLarge)
                    Text(dateText(target,now,fa))
                    if(target>now)Text(local(fa,"Until target: ","تا ساعت هدف: ")+durationText(target,now,fa))
                }
                countdown.otherEarlierAt?.let{other->
                    HorizontalDivider()
                    Text(local(fa,"Another alarm is scheduled earlier","یک زنگ دیگر زودتر تنظیم شده است"),style=MaterialTheme.typography.labelLarge,color=MaterialTheme.colorScheme.primary)
                    Text(dateText(other,now,fa)+" · "+durationText(other,now,fa))
                }
                Text(if(WakeCountdown.minutesUntil(available,now)<360L)
                    local(fa,"The time until your next alarm is short. Rest well if you can.","زمان تا زنگ بعدی کوتاه است؛ اگر فرصت داری استراحت کن.")
                    else local(fa,"Rest well!","خواب خوبی داشته باش!"),style=MaterialTheme.typography.bodySmall)
                Text(local(fa,"This is time until the alarm, not measured sleep.","این مدت تا زنگ است، نه میزان خواب واقعی."),style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
            }
        },
        confirmButton={TextButton(onClick=onDismiss){Text(local(fa,"Done","باشه"))}},
        dismissButton={TextButton(onClick=onEdit){Text(local(fa,"Edit alarm","ویرایش زنگ"))}}
    )
}
