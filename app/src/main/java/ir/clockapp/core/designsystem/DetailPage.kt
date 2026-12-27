package ir.clockapp.core.designsystem

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.*
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.semantics.*
import android.view.WindowManager
import android.app.Activity
import android.content.ContextWrapper
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowCompat
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings

internal val LocalOpenPages = staticCompositionLocalOf<MutableIntState?> { null }

@Composable internal fun HoldExternalNavigation() {
    val pages=LocalOpenPages.current
    DisposableEffect(pages) {
        if(pages!=null) pages.intValue++
        onDispose { if(pages!=null) pages.intValue-- }
    }
}

@Composable internal fun FullPage(title:String,fa:Boolean,onBack:()->Unit,showHeader:Boolean=true,content:@Composable ColumnScope.()->Unit){
    HoldExternalNavigation()
    // The activity's own window reports the navigation bar reliably; a dialog window may not.
    val hostContext=LocalContext.current
    val host=remember(hostContext){generateSequence(hostContext){(it as? ContextWrapper)?.baseContext}.filterIsInstance<Activity>().firstOrNull()?.window?.decorView}
    Dialog(onDismissRequest=onBack,properties=DialogProperties(usePlatformDefaultWidth=false,dismissOnClickOutside=false,decorFitsSystemWindows=false)){
        val window=(LocalView.current.parent as? DialogWindowProvider)?.window
        SideEffect{window?.let{w->
            WindowCompat.setDecorFitsSystemWindows(w,false)
            w.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
        }}
        CompositionLocalProvider(LocalLayoutDirection provides if(fa)LayoutDirection.Rtl else LayoutDirection.Ltr){
        Surface(Modifier.fillMaxSize(),color=MaterialTheme.colorScheme.background){
            val view=LocalView.current
            var overlap by remember{mutableIntStateOf(0)}
            Box(Modifier.fillMaxSize().onGloballyPositioned{box->
                val decor=host?:return@onGloballyPositioned
                val navigation=ViewCompat.getRootWindowInsets(decor)?.getInsets(WindowInsetsCompat.Type.navigationBars())?.bottom?:0
                val mine=IntArray(2);view.getLocationOnScreen(mine)
                val theirs=IntArray(2);decor.getLocationOnScreen(theirs)
                val visibleBottom=theirs[1]+decor.height-navigation
                overlap=(mine[1]+box.positionInRoot().y.toInt()+box.size.height-visibleBottom).coerceAtLeast(0)
            }.windowInsetsPadding(sepidehSystemInsets(dialog=true).union(WindowInsets(bottom=overlap))),contentAlignment=Alignment.TopCenter){
            val width=if(showHeader)Modifier.widthIn(max=ClockSpacing.contentMax)else Modifier
            Column(width.fillMaxWidth().fillMaxHeight().padding(start=16.dp,end=16.dp,top=8.dp,bottom=20.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){
                if(showHeader)Row(verticalAlignment=Alignment.CenterVertically){
                    TextButton(onClick=onBack,modifier=Modifier.heightIn(min=48.dp)){Text(local(fa,"Back","بازگشت"))}
                    Text(title,Modifier.weight(1f).semantics{heading()},style=MaterialTheme.typography.titleLarge)
                }
                content()
            }
            }
        }
        }
    }
}

@Composable internal fun DetailPage(title:String,summary:String="",content:@Composable ColumnScope.()->Unit){
    val fa=LocalLayoutDirection.current==LayoutDirection.Rtl
    var open by rememberSaveable{mutableStateOf(false)}
    val holder=rememberSaveableStateHolder()
    DestinationCard(title,summary,Icons.Default.Settings){open=true}
    if(open)holder.SaveableStateProvider("detail"){
        FullPage(title,fa,{open=false}){
            ScrollActionPage(Modifier.weight(1f),actions={
                OutlinedButton(onClick={open=false},modifier=Modifier.fillMaxWidth().heightIn(min=48.dp)){
                    Text(local(fa,"Back","بازگشت"))
                }
            },content=content)
        }
    }
}

@Composable internal fun DraftExit(fa:Boolean,valid:Boolean,save:()->Unit,discard:()->Unit,resume:()->Unit,note:String=""){
    AlertDialog(onDismissRequest=resume,title={Text(local(fa,"Save your changes?","تغییرات ذخیره شوند؟"))},
        text={Column{
            if(note.isNotBlank())Text(note)
            if(!valid)Text(local(fa,"Review the form before saving.","پیش از ذخیره فرم را بررسی کن."))
        }},
        confirmButton={TextButton(enabled=valid,onClick=save){Text(local(fa,"Save","ذخیره"))}},
        dismissButton={Column{
            TextButton(onClick=resume){Text(local(fa,"Keep editing","ادامه ویرایش"))}
            TextButton(onClick=discard){Text(local(fa,"Discard changes","صرف‌نظر از تغییرات"),color=MaterialTheme.colorScheme.error)}
        }})
}

internal fun displayNumbers(label:String,fa:Boolean)=ir.clockapp.engine.calendar.ClockFormat.digits(label,
    if(fa)ir.clockapp.engine.calendar.ClockDigits.PERSIAN else ir.clockapp.engine.calendar.ClockDigits.LATIN)
