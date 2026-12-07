package ir.clockapp.feature.ring

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import ir.clockapp.core.designsystem.local
import ir.clockapp.engine.ring.*
import ir.clockapp.engine.challenge.*
import ir.clockapp.feature.challenges.ChallengeFullPage
import ir.clockapp.feature.challenges.ChallengeRunner

/** No service, alarm, camera, skip budget or history access. */
@Composable internal fun RingPreview(fa:Boolean,o:RingAppearance,onClose:()->Unit){
    var mode by rememberSaveable{mutableStateOf("alarm")}
    var done by rememberSaveable{mutableStateOf(false)}
    var note by rememberSaveable{mutableStateOf("")}
    var attempt by rememberSaveable{mutableIntStateOf(0)}
    RingTheme(o){
        ChallengeFullPage(local(fa,"Full-screen preview · no alarm","پیش‌نمایش تمام‌صفحه · بدون زنگ"),fa,onClose){
            Row(horizontalArrangement=Arrangement.spacedBy(4.dp)){
                listOf("alarm" to local(fa,"Alarm","زنگ"),"challenge" to local(fa,"Challenge","چالش"),"check" to local(fa,"Wake check","بررسی")).forEach{(id,label)->
                    FilterChip(mode==id,{mode=id;done=false;attempt++;note=""},label={Text(label)},modifier=Modifier.weight(1f))
                }
            }
            RingBackdrop(o,Modifier.weight(1f).fillMaxWidth()){
                val now=System.currentTimeMillis()
                RingScreenLayout(o,ringTime(now),ringDate(fa,now),if(mode=="check")local(fa,"Still awake?","هنوز بیداری؟")else local(fa,"Good morning","صبح بخیر"),
                    if(o.remaining)local(fa,"University · 3 alarms left","دانشگاه · ۳ زنگ باقی‌مانده")else local(fa,"University","دانشگاه"),
                    mode=="challenge",dialog=true){
                    if(o.track&&mode!="check")Text("♫ "+local(fa,"Morning music","موسیقی صبحگاهی"),color=Color(o.inkOn(o.bg)))
                    when(mode){
                        "challenge"->if(done){
                            Text(local(fa,"Preview challenge completed","چالش نمونه کامل شد"))
                            RingPrimary(o,local(fa,"Try again","تمرین دوباره"),{done=false;attempt++})
                        }else key(attempt){ChallengeRunner(fa,ChallengeConfig(listOf(ChallengeKind.MATH)),onComplete={done=true},practice=true)}
                        "check"->{
                            Text(local(fa,"Confirm before the countdown ends.","پیش از پایان مهلت، بیداری را تأیید کن."))
                            Text("00:24",style=MaterialTheme.typography.displaySmall)
                            LinearProgressIndicator(progress={.8f},modifier=Modifier.fillMaxWidth())
                            RingPrimary(o,local(fa,"Yes, I am awake","بله، بیدارم"),{note=local(fa,"Preview only","فقط پیش‌نمایش")})
                        }
                        else->{
                            RingPrimary(o,local(fa,"I am awake","بیدار شدم"),{mode="challenge";done=false;attempt++})
                            RingSkipActions(o,local(fa,"Snooze 5 min","۵ دقیقه دیگر"),local(fa,"Skip · 2 left","قطع زنگ · ۲ فرصت"),
                                {note=local(fa,"Snooze preview only","فقط پیش‌نمایش تعویق")},{note=local(fa,"Skip preview only","فقط پیش‌نمایش قطع")})
                            TextButton(onClick={note=local(fa,"Emergency option preview only","فقط پیش‌نمایش گزینه اضطراری")}){Text(local(fa,"Other options · emergency","گزینه‌های دیگر · اضطراری"))}
                        }
                    }
                    if(note.isNotBlank())Text(note,style=MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}
