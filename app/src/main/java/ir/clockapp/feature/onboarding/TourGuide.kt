package ir.clockapp.feature.onboarding

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import ir.clockapp.core.designsystem.local
import ir.clockapp.core.navigation.*
import kotlinx.coroutines.delay

val LocalTourStep=staticCompositionLocalOf<TourStep?>{null}
private val LocalTourFa=staticCompositionLocalOf{false}

@Composable fun TourScope(step:TourStep?,fa:Boolean,content:@Composable ()->Unit){
    CompositionLocalProvider(LocalTourStep provides step,LocalTourFa provides fa,content=content)
}

/** Applies to real controls only. It never replaces their click handlers. */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable fun Modifier.tourHighlight(vararg steps:TourStep):Modifier{
    val step=LocalTourStep.current
    if(step==null||step !in steps)return this
    val fa=LocalTourFa.current
    val requester=remember{BringIntoViewRequester()}
    LaunchedEffect(step){delay(120);requester.bringIntoView()}
    return this.bringIntoViewRequester(requester)
        .border(3.dp,MaterialTheme.colorScheme.primary,MaterialTheme.shapes.medium)
        .padding(4.dp).semantics{stateDescription=local(fa,"Tutorial target","بخش موردنظر راهنما")}
}
private fun title(s:TourStep,fa:Boolean)=when(s){
    TourStep.ALARM->local(fa,"Create your first alarm","اولین زنگت را بساز")
    TourStep.SMART->local(fa,"Smart wake-up","بیدارباش هوشمند")
    TourStep.CHALLENGES->local(fa,"Challenges and QR","چالش‌ها و QR")
    TourStep.MUSIC->local(fa,"Choose your morning music","موسیقی بیداری")
    TourStep.CLOCK_WIDGET->local(fa,"Clock and widgets","ساعت و ویجت")
    TourStep.PERSONALIZE->local(fa,"Make Sepideh yours","سپیده را شخصی‌سازی کن")
}
private fun description(s:TourStep,fa:Boolean)=when(s){
    TourStep.ALARM->local(fa,"Tap Add alarm, choose time, repeat days and sound. Save only if you want a real alarm.","افزودن زنگ را بزن، ساعت، روزهای تکرار و صدا را انتخاب کن. فقط اگر زنگ واقعی می‌خواهی ذخیره کن.")
    TourStep.SMART->local(fa,"In an alarm editor, turn on Smart wake-up. Choose minutes before/after the target, number and gaps; preview the schedule. Advanced settings also offer wake checks.","در تنظیم زنگ، بیدارباش هوشمند را روشن کن. دقایق قبل و بعد، تعداد و فاصله زنگ‌ها را تعیین و پیش‌نمایش را بررسی کن. بررسی بیداری هم در تنظیمات پیشرفته است.")
    TourStep.CHALLENGES->local(fa,"Practice math, memory, puzzles, steps, typing or QR without ringing. Save reusable challenge playlists here; select one in any alarm.","ریاضی، حافظه، پازل، قدم‌زدن، تایپ یا QR را بدون زنگ تمرین کن. پلی‌لیست‌های چالش را همین‌جا بساز و در زنگ‌ها انتخاب کن.")
    TourStep.MUSIC->local(fa,"Create a playlist from local audio, choose full tracks or clips and preview. Then select it in an alarm.","از آهنگ‌های گوشی پلی‌لیست بساز، آهنگ کامل یا بخش دلخواه را انتخاب و پیش‌شنوی کن؛ بعد آن را برای زنگ انتخاب کن.")
    TourStep.CLOCK_WIDGET->local(fa,"Add a widget using the launcher or this button when supported. Select local/world time, date, second city and appearance for each widget.","از صفحه اصلی گوشی یا دکمه افزودن ویجت (در صورت پشتیبانی) استفاده کن. ساعت محلی یا جهانی، تاریخ، شهر دوم و ظاهر هر ویجت را انتخاب کن.")
    TourStep.PERSONALIZE->local(fa,"Explore themes and language. Alarm appearance and alarm behavior have their own settings pages.","تم‌ها و زبان را بررسی کن. ظاهر صفحه بیدارباش و رفتار زنگ، تنظیمات مستقل دارند.")
}
@Composable fun TourCoach(fa:Boolean,step:TourStep,onTarget:Boolean,onGo:()->Unit,onPrevious:()->Unit,onNext:()->Unit,onSkip:()->Unit){
    var expanded by remember(step){mutableStateOf(true)}
    Surface(color=MaterialTheme.colorScheme.surfaceContainerHigh,tonalElevation=4.dp,shadowElevation=4.dp){
        Column(Modifier.fillMaxWidth().padding(horizontal=12.dp,vertical=6.dp),verticalArrangement=Arrangement.spacedBy(3.dp)){
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){
                Text(local(fa,"Step ${step.ordinal+1} of ${TourStep.entries.size}","قدم ${step.ordinal+1} از ${TourStep.entries.size}"),style=MaterialTheme.typography.labelLarge,color=MaterialTheme.colorScheme.primary)
                TextButton(onClick={expanded=!expanded},contentPadding=PaddingValues(0.dp)){Text(if(expanded)local(fa,"Collapse","جمع کردن")else local(fa,"Expand","باز کردن"))}
            }
            LinearProgressIndicator(progress={(step.ordinal+1f)/TourStep.entries.size},modifier=Modifier.fillMaxWidth())
            if(expanded){
                Column(Modifier.heightIn(max=100.dp).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(3.dp)){
                    Text(title(step,fa),style=MaterialTheme.typography.titleMedium)
                    Text(description(step,fa),style=MaterialTheme.typography.bodySmall)
                    if(!onTarget)TextButton(onClick=onGo){Text(local(fa,"Go to this step","رفتن به صفحه این مرحله"))}
                }
            }
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(4.dp)){
                TextButton(onClick=onSkip,modifier=Modifier.weight(1f),contentPadding=PaddingValues(0.dp)){Text(local(fa,"Skip tour","رد کردن راهنما"))}
                if(step.ordinal>0)OutlinedButton(onClick=onPrevious,modifier=Modifier.weight(1f),contentPadding=PaddingValues(horizontal=4.dp)){Text(local(fa,"Previous","قبلی"))}
                Button(onClick=onNext,modifier=Modifier.weight(1f),contentPadding=PaddingValues(horizontal=4.dp)){Text(if(step==TourStep.entries.last())local(fa,"Finish","پایان")else local(fa,"Next","بعدی"))}
            }
        }
    }
}
@Composable fun ReleaseGuide(fa:Boolean,version:String,onTour:()->Unit,onDismiss:()->Unit){
    AlertDialog(onDismissRequest=onDismiss,title={Text(local(fa,"What's new in Sepideh $version","تازه‌های سپیده $version"))},
        text={Column(Modifier.heightIn(max=280.dp).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(8.dp)){
            val items=if(version=="1.3.0")listOf(
                local(fa,"Local and world-clock widgets, independent styles and live preview.","ویجت ساعت محلی و جهانی، ظاهر مستقل و پیش‌نمایش زنده."),
                local(fa,"Six QR modes and reusable challenge playlists.","شش روش اسکن QR و پلی‌لیست‌های قابل استفاده مجدد چالش."),
                local(fa,"Optional quiet QR scan, volume key actions and alarm screen recovery.","فرصت بی‌صدای QR، عملکرد دکمه‌های صدا و بازیابی صفحه بیدارباش."),
                local(fa,"Interactive guide, available any time from General settings.","راهنمای تعاملی با امکان اجرای مجدد از تنظیمات عمومی."),
                local(fa,"24 app palettes, spectrum editor and named personal themes.","۲۴ تم برنامه، انتخاب طیف رنگ و تم‌های شخصی نام‌دار."),
                local(fa,"Full-screen alarm preview, custom looks and photo effects.","پیش‌نمایش تمام‌صفحه زنگ، ظاهرهای شخصی و جلوه‌های تصویر."),
                local(fa,"Offline prayer times for 61 cities, manual coordinates, seven methods and a prayer widget.","اوقات شرعی آفلاین برای ۶۱ شهر، مختصات دستی، هفت روش و ویجت مذهبی."),
                local(fa,"Persian calendar with published 1405–1406 holidays and optional prayer notifications.","تقویم شمسی با تعطیلات منتشرشده ۱۴۰۵ و ۱۴۰۶ و یادآوری اختیاری اوقات شرعی."),
                local(fa,"Extended backup options; imported alarms stay disabled.","گزینه‌های کامل‌تر پشتیبان‌گیری؛ زنگ‌های واردشده غیرفعال می‌مانند.")
            )else listOf(local(fa,"Explore the current clock, alarms, challenges and settings in the interactive guide.","ساعت، زنگ‌ها، چالش‌ها و تنظیمات نسخه فعلی را در راهنمای تعاملی بررسی کن."))
            items.forEach{Text("• "+it,style=MaterialTheme.typography.bodyMedium)}
            Text(local(fa,"The guide does not change or schedule alarms on its own.","راهنما به‌خودی‌خود زنگی تنظیم یا تغییر نمی‌دهد."),style=MaterialTheme.typography.bodySmall)
        }},
        confirmButton={TextButton(onClick=onTour){Text(local(fa,"Start guide","شروع راهنما"))}},
        dismissButton={TextButton(onClick=onDismiss){Text(local(fa,"Not now","فعلاً نه"))}})
}
