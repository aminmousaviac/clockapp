package ir.clockapp.feature.ring

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import ir.clockapp.core.designsystem.local
import ir.clockapp.engine.ring.*
import ir.clockapp.feature.music.ChoiceMenu

@Composable internal fun GreetingControls(fa:Boolean,value:RingGreeting?,allowInherit:Boolean,onChange:(RingGreeting?)->Unit){
    Text(local(fa,"Greeting and message","عنوان و پیام خوشامدگویی"),style=MaterialTheme.typography.titleMedium)
    val options=if(allowInherit)listOf<GreetingMode?>(null)+GreetingMode.entries else GreetingMode.entries.map{it as GreetingMode?}
    ChoiceMenu(value?.mode,options,{when(it){
        null->local(fa,"Inherit alarm appearance","تابع ظاهر بیدارباش")
        GreetingMode.DEFAULT->local(fa,"Default greeting","خوشامدگویی پیش‌فرض")
        GreetingMode.CUSTOM->local(fa,"Custom text","متن دلخواه")
        GreetingMode.HIDDEN->local(fa,"Hide greeting","پنهان کردن خوشامدگویی")
    }}){mode->onChange(mode?.let{(value?:RingGreeting()).copy(mode=it)})}
    if(value?.mode==GreetingMode.CUSTOM){
        OutlinedTextField(value.title,{onChange(value.copy(title=it.take(100)))},label={Text(local(fa,"Title","عنوان"))},modifier=Modifier.fillMaxWidth())
        OutlinedTextField(value.message,{onChange(value.copy(message=it.take(200)))},label={Text(local(fa,"Message","پیام"))},modifier=Modifier.fillMaxWidth(),minLines=2)
        listOf(local(fa,"Good morning","صبح بخیر"),local(fa,"Time to study","وقت مطالعه است"),local(fa,"Time for exercise","وقت ورزش است"),local(fa,"Time for university","وقت دانشگاه است")).forEach{title->
            TextButton(onClick={onChange(value.copy(title=title))}){Text(title)}
        }
    }
    Text(local(fa,"Applies to normal wake-up screens; timer and wake-check status retain their own titles. The appearance's title visibility still applies.","برای بیدارباش عادی؛ عنوان تایمر و بررسی بیداری مستقل باقی می‌ماند. گزینه نمایش عنوان در ظاهر نیز همچنان اعمال می‌شود."),style=MaterialTheme.typography.bodySmall)
}
