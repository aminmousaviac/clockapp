package ir.clockapp.feature.settings

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import ir.clockapp.core.designsystem.*
import ir.clockapp.core.model.*
import ir.clockapp.core.preferences.AlarmBehaviorStore

@Composable fun AlarmBehaviorScreen(fa:Boolean){
    val c=LocalContext.current
    var value by remember{mutableStateOf(AlarmBehaviorStore.read(c))}
    var error by remember{mutableStateOf(false)}
    fun save(next:AlarmBehaviorPreferences){
        error=!runCatching{AlarmBehaviorStore.save(c,next)}.getOrDefault(false)
        if(!error)value=next
    }
    Text(local(fa,"Sound and button preferences apply immediately. Math replacement is read at the start of each challenge run.","تنظیمات صدا و دکمه‌ها بلافاصله اعمال می‌شوند. جایگزینی ریاضی در شروع هر اجرای چالش بررسی می‌شود."),style=MaterialTheme.typography.bodySmall)
    Column(Modifier.fillMaxWidth(),verticalArrangement=Arrangement.spacedBy(8.dp)){
            Row(verticalAlignment=Alignment.CenterVertically){
                Column(Modifier.weight(1f)){
                    Text(local(fa,"Quiet QR scan","فرصت بی‌صدای اسکن QR"),style=MaterialTheme.typography.titleMedium)
                    Text(local(fa,"Vibration only while the camera is ready. Once per alarm occurrence; leaving the camera or screen ends the opportunity.","وقتی دوربین آماده است فقط لرزش فعال می‌شود. یک بار برای هر نوبت زنگ؛ خروج از دوربین یا خاموش شدن صفحه فرصت را پایان می‌دهد."),style=MaterialTheme.typography.bodySmall)
                }
                Switch(value.qrQuietEnabled,{save(value.copy(qrQuietEnabled=it))},modifier=Modifier.semantics{contentDescription=local(fa,"Quiet QR scan","فرصت بی‌صدای اسکن QR")})
            }
            if(value.qrQuietEnabled){
                Text(local(fa,"Duration (seconds)","مدت فرصت (ثانیه)"),style=MaterialTheme.typography.labelLarge)
                AlarmBehaviorPreferences.allowedQuietSeconds.chunked(3).forEach{group->
                    Row(horizontalArrangement=Arrangement.spacedBy(6.dp)){
                        group.forEach{n->FilterChip(value.qrQuietSeconds==n,{save(value.copy(qrQuietSeconds=n))},label={Text(n.toString())},modifier=Modifier.weight(1f))}
                    }
                }
                Text(local(fa,"Sound resumes automatically. Scanning the wrong code never extends the timer.","صدا خودکار بازمی‌گردد؛ اسکن کد اشتباه زمان را تمدید نمی‌کند."),style=MaterialTheme.typography.bodySmall)
            }
    }
    HorizontalDivider()
    Column(Modifier.fillMaxWidth(),verticalArrangement=Arrangement.spacedBy(8.dp)){
            Text(local(fa,"Volume buttons during ringing","دکمه‌های صدا هنگام زنگ"),style=MaterialTheme.typography.titleMedium)
            VolumeKeyAction.entries.forEach{action->
                Surface(onClick={save(value.copy(volumeKeyAction=action))},modifier=Modifier.fillMaxWidth(),color=MaterialTheme.colorScheme.background){
                    Row(Modifier.padding(8.dp),verticalAlignment=Alignment.CenterVertically){
                        RadioButton(value.volumeKeyAction==action,null)
                        Column(Modifier.weight(1f).padding(start=8.dp)){
                            Text(when(action){
                                VolumeKeyAction.SYSTEM->local(fa,"Normal device behavior (default)","رفتار معمول دستگاه (پیش‌فرض)")
                                VolumeKeyAction.MUTE_TEMPORARY->local(fa,"Mute for 15 seconds","بی‌صدا کردن موقت برای ۱۵ ثانیه")
                                VolumeKeyAction.NEXT->local(fa,"Skip to next allowed alarm","رفتن به زنگ بعدی در صورت مجاز بودن")
                                VolumeKeyAction.SNOOZE->local(fa,"Snooze according to alarm settings","تعویق طبق تنظیمات زنگ")
                            },style=MaterialTheme.typography.titleSmall)
                            Text(when(action){
                                VolumeKeyAction.SYSTEM->local(fa,"Android handles the keys.","اندروید دکمه‌ها را مدیریت می‌کند.")
                                VolumeKeyAction.MUTE_TEMPORARY->local(fa,"Once per occurrence; no global volume change.","یک بار در هر نوبت زنگ؛ بدون تغییر صدای عمومی گوشی.")
                                VolumeKeyAction.NEXT,VolumeKeyAction.SNOOZE->local(fa,"Uses the existing skip budget; cannot confirm or bypass a required final challenge.","از سهمیه توقف موجود استفاده می‌کند؛ تأیید بیداری یا دور زدن چالش الزامی ممکن نیست.")
                            },style=MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
            Text(local(fa,"Custom keys work only while the alarm screen is receiving key events. Android controls buttons on other screens.","عملکرد سفارشی فقط وقتی صفحه زنگ رویداد دکمه‌ها را دریافت می‌کند کار می‌کند؛ در دیگر صفحات اندروید آن‌ها را کنترل می‌کند."),style=MaterialTheme.typography.bodySmall)
    }
    HorizontalDivider()
        Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){
            Column(Modifier.weight(1f)){
                Text(local(fa,"Restore alarm screen","بازیابی صفحه بیدارباش"),style=MaterialTheme.typography.titleMedium)
                Text(local(fa,"Try to restore the active alarm when the display turns on. Android and device permissions may restrict this. The alarm notification remains available.","با روشن شدن نمایشگر، برای بازگشت صفحه زنگ فعال تلاش می‌شود. محدودیت‌های اندروید و مجوز دستگاه ممکن است مانع شوند؛ اعلان زنگ در دسترس می‌ماند."),style=MaterialTheme.typography.bodySmall)
            }
            Switch(value.restoreLockScreen,{save(value.copy(restoreLockScreen=it))},modifier=Modifier.semantics{contentDescription=local(fa,"Restore alarm screen","بازیابی صفحه بیدارباش")})
        }
    HorizontalDivider()
    Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){
        Column(Modifier.weight(1f)){
            Text(local(fa,"Math alternative","جایگزینی چالش با ریاضی"),style=MaterialTheme.typography.titleMedium)
            Text(local(fa,"Allow replacing a step or QR challenge with math. Off by default; emergency stop remains separate.","اجازه حل مسئله ریاضی به‌جای قدم‌زدن یا QR. پیش‌فرض خاموش است؛ توقف اضطراری مستقل باقی می‌ماند."),style=MaterialTheme.typography.bodySmall)
        }
        Switch(value.mathAlternativeEnabled,{save(value.copy(mathAlternativeEnabled=it))},modifier=Modifier.semantics{contentDescription=local(fa,"Math alternative","جایگزینی چالش با ریاضی")})
    }
    if(error)Text(local(fa,"Could not save settings. Try again.","ذخیره تنظیمات ناموفق بود؛ دوباره تلاش کن."),color=MaterialTheme.colorScheme.error)
}
