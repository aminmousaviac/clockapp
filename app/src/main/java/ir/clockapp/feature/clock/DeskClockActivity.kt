package ir.clockapp.feature.clock

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import ir.clockapp.core.designsystem.ClockTheme
import ir.clockapp.core.model.AppTheme
import ir.clockapp.engine.calendar.ClockOptionsStore

class DeskClockActivity:ComponentActivity(){
    override fun onCreate(savedInstanceState:Bundle?){
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        WindowCompat.getInsetsController(window,window.decorView).apply{
            systemBarsBehavior=WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            hide(WindowInsetsCompat.Type.systemBars())
        }
        setContent{
            val o=remember{ClockOptionsStore.read(this)}
            var dim by remember{mutableStateOf(false)}
            SideEffect{window.attributes=window.attributes.apply{screenBrightness=if(dim).12f else -1f}}
            ClockTheme(AppTheme.DARK){
                BoxWithConstraints(Modifier.fillMaxSize().background(Color(o.background)).safeDrawingPadding().padding(horizontal=12.dp,vertical=20.dp),contentAlignment=Alignment.Center){
                    val width=if(o.face==ir.clockapp.engine.calendar.ClockFaceStyle.ANALOG)minOf(maxWidth,(maxHeight-112.dp).coerceAtLeast(80.dp))else minOf(maxWidth,maxHeight*(if(o.seconds)2.1f else 1.65f))
                    Column(Modifier.width(width).heightIn(max=maxHeight).verticalScroll(rememberScrollState()),horizontalAlignment=Alignment.CenterHorizontally){
                        FlipFace(o.copy(opacity=100))
                        Row{
                            TextButton(onClick={dim=!dim}){Text(cl(o.fa,if(dim)"Normal brightness" else "Dim",if(dim)"روشنایی معمول" else "کم‌نور"))}
                            TextButton(onClick={finish()}){Text(cl(o.fa,"Exit","خروج"))}
                        }
                    }
                }
            }
        }
    }
}
