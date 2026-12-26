package ir.clockapp.feature.widget

import ir.clockapp.core.designsystem.*
import android.content.Context
import android.content.Intent
import android.util.SizeF
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import ir.clockapp.core.designsystem.local
import ir.clockapp.engine.calendar.*
import java.util.UUID

internal fun openWidgetManager(c:Context,fa:Boolean,kind:Int=0){c.startActivity(Intent(c,WidgetManagerActivity::class.java).putExtra("fa",fa).putExtra("kind",kind.coerceIn(0,3)))}
@Composable internal fun WidgetPreviewSizes(fa:Boolean,id:Int,content:@Composable (Float,Float,Modifier)->Unit){
    val c=LocalContext.current
    val actual=remember(id){WidgetBounds.reported(c,id)}
    val choices=actual+listOf(SizeF(150f,110f),SizeF(240f,150f),SizeF(320f,180f),SizeF(300f,230f))
    var index by rememberSaveable(id){mutableIntStateOf(0)}
    val selected=choices[index.coerceIn(0,choices.lastIndex)]
    Text(local(fa,"Preview","پیش‌نمایش"),style=MaterialTheme.typography.titleMedium)
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(6.dp)){
        choices.forEachIndexed{i,size->
            val label=if(i<actual.size)local(fa,"Actual","واقعی")+" ${size.width.toInt()}×${size.height.toInt()}" else local(fa,"Sample","نمونه")+" ${size.width.toInt()}×${size.height.toInt()}"
            FilterChip(index==i,{index=i},label={Text(label)})
        }
    }
    if(actual.isEmpty())Text(local(fa,"The launcher has not reported dimensions yet; sample sizes are available.","لانچر هنوز ابعاد را گزارش نکرده؛ اندازه‌های نمونه در دسترس‌اند."),style=MaterialTheme.typography.bodySmall)
    Box(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),contentAlignment=Alignment.Center){
        content(selected.width,selected.height,Modifier.width(selected.width.dp).height(selected.height.dp))
    }
    Text(local(fa,"Preview uses the actual widget renderer. Launcher padding and font size may change the result.","پیش‌نمایش با موتور واقعی ویجت ساخته می‌شود؛ حاشیه لانچر و اندازه قلم ممکن است نتیجه را تغییر دهند."),style=MaterialTheme.typography.bodySmall)
}

@Composable internal fun WidgetProfileControls(fa:Boolean,id:Int,clock:ClockOptions?=null,prayer:PrayerWidgetOptions?=null,calendar:CalendarWidgetOptions?=null,dashboard:DashboardOptions?=null,apply:(WidgetTemplate)->Unit){
    val c=LocalContext.current
    var items by remember{mutableStateOf(WidgetProfiles.templates(c))}
    var expanded by rememberSaveable{mutableStateOf(false)}
    var saving by rememberSaveable{mutableStateOf(false)}
    var editId by rememberSaveable{mutableStateOf<String?>(null)}
    var deleteId by rememberSaveable{mutableStateOf<String?>(null)}
    var name by rememberSaveable{mutableStateOf("")}
    var error by rememberSaveable{mutableStateOf(false)}
    val kind=if(dashboard!=null)3 else if(calendar!=null)2 else if(prayer!=null)1 else 0
    val others=remember(id,kind){(when(kind){3->DashboardWidgetProvider.ids(c);2->CalendarWidgetProvider.ids(c);1->PrayerWidgetProvider.ids(c);else->FlipWidgetProvider.ids(c)}).filter{it!=id}}
    fun title(other:Int)=WidgetProfiles.name(c,other).ifBlank{local(fa,"Widget","ویجت")+" #"+other}
    NeoOutlinedButton(onClick={expanded=!expanded},modifier=Modifier.fillMaxWidth()){
        Text(local(fa,"Templates and copy settings","الگوها و کپی تنظیمات")+" "+if(expanded)"−"else"+")
    }
    if(expanded){
        Text(local(fa,"Applying a template or another widget copies its settings into this draft. Neither the source widget nor prayer reminders are changed.","اعمال الگو یا کپی ویجت دیگر، فقط پیش‌نویس این ویجت را تغییر می‌دهد؛ ویجت مبدأ و یادآوری‌های مذهبی تغییر نمی‌کنند."),style=MaterialTheme.typography.bodySmall)
        others.forEach{other->
            NeoOutlinedButton(onClick={
                apply(when(kind){3->WidgetTemplate("copy",title(other),dashboard=WidgetProfiles.dashboard(c,other));2->WidgetTemplate("copy",title(other),calendar=WidgetProfiles.calendar(c,other));1->WidgetTemplate("copy",title(other),prayer=WidgetProfiles.prayer(c,other));else->WidgetTemplate("copy",title(other),clock=ClockOptionsStore.read(c,FlipWidgetProvider.key(other)))})
            },modifier=Modifier.fillMaxWidth()){Text(local(fa,"Copy from ","کپی از ")+title(other))}
        }
        items.filter{it.kind==kind}.forEach{t->
            NeoPanel(Modifier.fillMaxWidth()){
                Column(Modifier.padding(8.dp)){
                    Text(t.name,style=MaterialTheme.typography.titleMedium)
                    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(4.dp)){
                        TextButton(onClick={apply(t)},modifier=Modifier.weight(1f)){Text(local(fa,"Apply","اعمال"))}
                        TextButton(onClick={editId=t.id;name=t.name;error=false;saving=true},modifier=Modifier.weight(1f)){Text(local(fa,"Rename","نام‌گذاری"))}
                        TextButton(onClick={deleteId=t.id},modifier=Modifier.weight(1f)){Text(local(fa,"Delete","حذف"))}
                    }
                    TextButton(onClick={runCatching{WidgetProfiles.saveTemplate(c,t.copy(clock=clock,prayer=prayer,calendar=calendar,dashboard=dashboard));items=WidgetProfiles.templates(c)}.onFailure{error=true}}){Text(local(fa,"Update from current draft","به‌روزرسانی از پیش‌نویس فعلی"))}
                }
            }
        }
        if(kind==0)ClockOptionsStore.widgetTemplates(c).forEachIndexed{i,o->
            NeoOutlinedButton(onClick={apply(WidgetTemplate("legacy","Imported ${i+1}",clock=o))},modifier=Modifier.fillMaxWidth()){Text(local(fa,"Imported style ${i+1}","ظاهر بازیابی‌شده ${i+1}"))}
        }
        NeoButton(enabled=items.size<WidgetTemplateCodec.LIMIT,onClick={name="";editId=null;error=false;saving=true},modifier=Modifier.fillMaxWidth()){Text(local(fa,"Save draft as template","ذخیره پیش‌نویس به‌عنوان الگو"))}
        if(items.size>=WidgetTemplateCodec.LIMIT)Text(local(fa,"Template library is full.","کتابخانه الگوها پر است."))
        if(error&&!saving)Text(local(fa,"Unable to save template","ذخیره الگو ناموفق"),color=MaterialTheme.colorScheme.error)
    }
    if(saving)AlertDialog(onDismissRequest={saving=false},title={Text(local(fa,"Template name","نام الگو"))},text={
        Column{OutlinedTextField(name,{name=it.take(100)},singleLine=true,label={Text(local(fa,"Name","نام"))});if(error)Text(local(fa,"Save failed","ذخیره ناموفق"),color=MaterialTheme.colorScheme.error)}
    },confirmButton={TextButton(enabled=name.isNotBlank(),onClick={
        runCatching{
            val old=items.firstOrNull{it.id==editId}
            val value=old?.copy(name=name.trim())?:WidgetTemplate(UUID.randomUUID().toString(),name.trim(),clock,prayer,calendar,dashboard)
            WidgetProfiles.saveTemplate(c,value);items=WidgetProfiles.templates(c)
        }.onSuccess{saving=false;error=false}.onFailure{error=true}
    }){Text(local(fa,"Save","ذخیره"))}},dismissButton={TextButton(onClick={saving=false}){Text(local(fa,"Cancel","انصراف"))}})
    if(deleteId!=null)AlertDialog(onDismissRequest={deleteId=null},title={Text(local(fa,"Delete template?","الگو حذف شود؟"))},text={Text(local(fa,"Installed widgets keep their settings.","تنظیمات ویجت‌های نصب‌شده حفظ می‌شود."))},confirmButton={TextButton(onClick={
        runCatching{WidgetProfiles.deleteTemplate(c,deleteId!!);items=WidgetProfiles.templates(c)}.onFailure{error=true};deleteId=null
    }){Text(local(fa,"Delete","حذف"))}},dismissButton={TextButton(onClick={deleteId=null}){Text(local(fa,"Cancel","انصراف"))}})
}
