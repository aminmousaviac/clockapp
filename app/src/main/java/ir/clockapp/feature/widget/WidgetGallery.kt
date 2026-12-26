package ir.clockapp.feature.widget

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import ir.clockapp.core.designsystem.*
import ir.clockapp.engine.calendar.*

private fun themeName(t:WidgetTheme,fa:Boolean)=when(t){
    WidgetTheme.MIDNIGHT->local(fa,"Midnight","نیمه‌شب")
    WidgetTheme.PAPER->local(fa,"Paper","کاغذی")
    WidgetTheme.JADE->local(fa,"Jade","یشمی")
    WidgetTheme.INDIGO->local(fa,"Indigo","نیلی")
}
private data class GalleryChoice(val title:String,val detail:String,val theme:WidgetTheme)
private fun choices(kind:Int,fa:Boolean):List<GalleryChoice> = when(kind){
    0->listOf(
        GalleryChoice(local(fa,"Clean clock","ساعت خلوت"),local(fa,"Large time, minimal background","زمان درشت، پس‌زمینه خلوت"),WidgetTheme.MIDNIGHT),
        GalleryChoice(local(fa,"Unified clock","ساعت یکپارچه"),local(fa,"Single time panel","پنل یکپارچه ساعت"),WidgetTheme.PAPER),
        GalleryChoice(local(fa,"Twin tiles","پنل‌های دوتایی"),local(fa,"Separate hour and minute","ساعت و دقیقه جدا"),WidgetTheme.INDIGO),
        GalleryChoice(local(fa,"Analog dial","صفحه عقربه‌ای"),local(fa,"Analog where supported","عقربه‌ای در دستگاه سازگار"),WidgetTheme.JADE))
    1->listOf(
        GalleryChoice(local(fa,"Next prayer","وقت بعدی"),local(fa,"Large upcoming time","ساعت بزرگ وقت بعدی"),WidgetTheme.JADE),
        GalleryChoice(local(fa,"Next & daily","بعدی و جدول"),local(fa,"Upcoming time with selected events","وقت بعدی و اوقات انتخابی"),WidgetTheme.MIDNIGHT),
        GalleryChoice(local(fa,"Daily table","جدول روزانه"),local(fa,"Aligned names and times","نام و زمان در ستون‌های جدا"),WidgetTheme.PAPER),
        GalleryChoice(local(fa,"Clock & prayer","ساعت و شرعی"),local(fa,"Live clock with prayer times","ساعت زنده و اوقات شرعی"),WidgetTheme.INDIGO))
    else->listOf(
        GalleryChoice(local(fa,"Minimal date","تاریخ مینیمال"),local(fa,"Large day and month","روز درشت و ماه"),WidgetTheme.PAPER),
        GalleryChoice(local(fa,"Week strip","نوار هفته"),local(fa,"Seven days at a glance","هفت روز در یک نگاه"),WidgetTheme.INDIGO),
        GalleryChoice(local(fa,"Month grid","شبکه ماه"),local(fa,"Highlighted today and holidays","امروز و تعطیلات مشخص"),WidgetTheme.MIDNIGHT),
        GalleryChoice(local(fa,"Agenda","دستور کار"),local(fa,"Upcoming personal events if enabled","رویدادهای پیش رو در صورت فعال بودن"),WidgetTheme.JADE),
        GalleryChoice(local(fa,"Adaptive","تطبیقی"),local(fa,"Changes with available space","متناسب با فضای موجود"),WidgetTheme.MIDNIGHT))
}
private fun candidate(base:WidgetTemplate,index:Int,theme:WidgetTheme,fa:Boolean):WidgetTemplate{
    val title=choices(base.kind,fa)[index].title
    return when(base.kind){
        0->{
            val style=listOf(WidgetDigitalStyle.MINIMAL,WidgetDigitalStyle.UNIFIED,WidgetDigitalStyle.TILES,WidgetDigitalStyle.MINIMAL)[index]
            val value=WidgetDesignPolicy.clock(requireNotNull(base.clock),theme,style)
            WidgetTemplate(base.id,title,clock=if(index==3)value.copy(face=ClockFaceStyle.ANALOG)else value)
        }
        1->WidgetTemplate(base.id,title,prayer=WidgetDesignPolicy.prayer(requireNotNull(base.prayer),theme,
            listOf(PrayerWidgetLayout.NEXT,PrayerWidgetLayout.COMBINED,PrayerWidgetLayout.TABLE,PrayerWidgetLayout.CLOCK)[index]))
        else->WidgetTemplate(base.id,title,calendar=WidgetDesignPolicy.calendar(requireNotNull(base.calendar),theme,
            listOf(CalendarWidgetLayout.DATE,CalendarWidgetLayout.WEEK,CalendarWidgetLayout.MONTH,CalendarWidgetLayout.AGENDA,CalendarWidgetLayout.AUTO)[index]))
    }
}
/** Same renderer as launcher/config. Selection is a draft; no writes or pin actions here. */
@Composable internal fun WidgetGallery(fa:Boolean,base:WidgetTemplate,onClose:()->Unit,applyLabel:String=if(fa)"استفاده از طرح" else "Use this design",onApply:(WidgetTemplate)->Unit){
    val catalog=remember(base.kind,fa){choices(base.kind,fa)}
    var index by rememberSaveable(base.kind){mutableIntStateOf(0)}
    var theme by rememberSaveable(base.kind){mutableStateOf(catalog[0].theme.name)}
    var size by rememberSaveable{mutableIntStateOf(1)}
    val selected=catalog[index.coerceIn(0,catalog.lastIndex)]
    val draft=candidate(base,index.coerceIn(0,catalog.lastIndex),WidgetTheme.valueOf(theme),fa)
    val dimensions=listOf(150f to 110f,240f to 150f,300f to 230f)
    val (w,h)=dimensions[size.coerceIn(0,dimensions.lastIndex)]
    AlertDialog(onDismissRequest=onClose,title={Text(local(fa,"Widget design gallery","گالری طراحی ویجت"))},text={
        Column(Modifier.fillMaxWidth().heightIn(max=530.dp).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(8.dp)){
            Text(selected.title,style=MaterialTheme.typography.titleMedium)
            Text(selected.detail,style=MaterialTheme.typography.bodySmall)
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(4.dp)){
                dimensions.forEachIndexed{i,d->FilterChip(size==i,{size=i},label={Text(listOf(local(fa,"Small","کوچک"),local(fa,"Medium","متوسط"),local(fa,"Large","بزرگ"))[i])})}
            }
            Box(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),contentAlignment=Alignment.Center){
                val m=Modifier.width(w.dp).height(h.dp)
                when{
                    draft.clock!=null->WidgetLivePreview(draft.clock,w,h,m)
                    draft.prayer!=null->PrayerWidgetPreview(draft.prayer,fa,w,h,m)
                    draft.calendar!=null->CalendarWidgetPreview(draft.calendar,fa,w,h,m)
                    else->Unit
                }
            }
            Text(local(fa,"Sample preview · actual size depends on launcher","پیش‌نمایش نمونه؛ اندازه نصب‌شده به صفحه اصلی بستگی دارد"),style=MaterialTheme.typography.bodySmall)
            catalog.forEachIndexed{i,choice->GoalChoice(choice.title,choice.detail,index==i,{index=i;theme=choice.theme.name})}
            Text(local(fa,"Color theme","پوسته رنگی"),style=MaterialTheme.typography.titleSmall)
            WidgetTheme.entries.forEach{t->
                val colors=WidgetDesignPolicy.colors(t)
                Row(verticalAlignment=Alignment.CenterVertically){
                    RadioButton(theme==t.name,{theme=t.name})
                    Box(Modifier.size(24.dp).background(Color(colors.background),RoundedCornerShape(6.dp)))
                    Spacer(Modifier.width(4.dp))
                    Box(Modifier.size(24.dp).background(Color(colors.accent),RoundedCornerShape(6.dp)))
                    Spacer(Modifier.width(8.dp))
                    Text(themeName(t,fa))
                }
            }
            Text(local(fa,"The gallery changes the draft's visual design. Existing display settings and private-event choices are kept. Save to apply.","گالری ظاهر پیش‌نویس را تغییر می‌دهد؛ انتخاب‌های نمایش و حریم رویدادهای شخصی حفظ می‌شوند. برای اعمال، ذخیره کن."),style=MaterialTheme.typography.bodySmall)
        }
    },confirmButton={TextButton(onClick={onApply(draft)}){Text(applyLabel)}},dismissButton={TextButton(onClick=onClose){Text(local(fa,"Cancel","انصراف"))}})
}
@Composable internal fun WidgetGalleryButton(fa:Boolean,clock:ClockOptions?=null,prayer:PrayerWidgetOptions?=null,calendar:CalendarWidgetOptions?=null,onApply:(WidgetTemplate)->Unit){
    var open by rememberSaveable{mutableStateOf(false)}
    NeoButton(onClick={open=true},modifier=Modifier.fillMaxWidth()){Text(local(fa,"Choose a design","انتخاب طرح ویجت"))}
    if(open)WidgetGallery(fa,WidgetTemplate("draft","Draft",clock,prayer,calendar),{open=false}){t->onApply(t);open=false}
}
@Composable internal fun WidgetDesignControls(fa:Boolean,design:WidgetDesign,settings:Boolean,onDesign:(WidgetDesign)->Unit,onSettings:(Boolean)->Unit){
    CheckOption(local(fa,"Studio design 2.0","طراحی استودیو ۲"),design==WidgetDesign.STUDIO,{onDesign(if(it)WidgetDesign.STUDIO else WidgetDesign.CLASSIC)})
    CheckOption(local(fa,"Show settings control","نمایش دکمه تنظیمات"),settings,onSettings)
    Text(local(fa,"Studio hides controls in small sizes. Edit any installed widget in My widgets, even with its button hidden.","استودیو کنترل‌ها را در ابعاد کوچک پنهان می‌کند. حتی با دکمه پنهان، از «ویجت‌های من» می‌توان هر نمونه نصب‌شده را ویرایش کرد."),style=MaterialTheme.typography.bodySmall)
}
