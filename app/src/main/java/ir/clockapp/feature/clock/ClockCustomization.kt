package ir.clockapp.feature.clock

import ir.clockapp.core.designsystem.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import ir.clockapp.core.designsystem.ScrollActionPage
import ir.clockapp.core.designsystem.TaskPanel
import ir.clockapp.core.designsystem.FormActions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import ir.clockapp.engine.calendar.*
import ir.clockapp.feature.challenges.ChallengeFullPage

@Composable fun ClockCustomization(fa:Boolean,o:ClockOptions,change:(ClockOptions)->Unit,onClose:()->Unit,onSave:()->Unit,error:Boolean=false){
    ChallengeFullPage(cl(fa,"Customize clock","شخصی‌سازی ساعت"),fa,onClose){
        ScrollActionPage(Modifier.weight(1f),actions={
            FormActions(cl(fa,"Save clock","ذخیره ساعت"),onSave,cl(fa,"Cancel","انصراف"),onClose)
        }){
            TaskPanel(cl(fa,"Preview","پیش‌نمایش"),cl(fa,"Changes apply only when you save.","تغییرات فقط با ذخیره اعمال می‌شوند.")){FlipFace(o,showNext=false)}
            ClockControls(fa,o,change)
            NeoOutlinedButton(onClick={change(ClockOptions(fa=o.fa))},modifier=Modifier.fillMaxWidth()){Text(cl(fa,"Restore defaults","بازنشانی پیش‌فرض"))}
            if(error)Text(cl(fa,"Save failed","ذخیره ناموفق"),color=MaterialTheme.colorScheme.error)
        }
    }
}
