package ir.clockapp.feature.clock

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import ir.clockapp.engine.calendar.*
import ir.clockapp.feature.challenges.ChallengeFullPage

@Composable fun ClockCustomization(fa:Boolean,o:ClockOptions,change:(ClockOptions)->Unit,onClose:()->Unit,onSave:()->Unit,error:Boolean=false){
    ChallengeFullPage(cl(fa,"Customize clock","شخصی‌سازی ساعت"),fa,onClose){
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(10.dp)){
            FlipFace(o,showNext=false)
            ClockControls(fa,o,change)
            OutlinedButton(onClick={change(ClockOptions(fa=o.fa))},modifier=Modifier.fillMaxWidth()){Text(cl(fa,"Restore defaults","بازنشانی پیش‌فرض"))}
            if(error)Text(cl(fa,"Save failed","ذخیره ناموفق"),color=MaterialTheme.colorScheme.error)
        }
        Button(onClick=onSave,modifier=Modifier.fillMaxWidth().heightIn(min=52.dp)){Text(cl(fa,"Save clock","ذخیره ساعت"))}
    }
}
