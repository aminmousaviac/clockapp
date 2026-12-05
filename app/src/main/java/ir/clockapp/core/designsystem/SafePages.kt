package ir.clockapp.core.designsystem

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalView
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import android.view.ViewTreeObserver
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp


/**
 * System bars in the CURRENT window, including fullscreen dialogs.
 * Some edge-to-edge windows report zero/consumed Compose insets. Keep a conservative
 * floor for the navigation bar (three-button navigation included), and merge native
 * root insets rather than relying solely on Compose's dialog insets.
 * This is a union, not an addition: ancestors can consume these same insets.
 */
@Composable fun sepidehSystemInsets(dialog:Boolean=false):WindowInsets {
    val view=LocalView.current
    val density=LocalDensity.current
    var native by remember(view){mutableStateOf(Insets.NONE)}
    DisposableEffect(view){
        fun refresh(){
            val root=ViewCompat.getRootWindowInsets(view)
            native=root?.getInsetsIgnoringVisibility(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
            )?:Insets.NONE
        }
        val listener=ViewTreeObserver.OnPreDrawListener{refresh();true}
        val observer=view.viewTreeObserver
        observer.addOnPreDrawListener(listener)
        refresh()
        ViewCompat.requestApplyInsets(view)
        onDispose{
            if(observer.isAlive)observer.removeOnPreDrawListener(listener)
            else if(view.viewTreeObserver.isAlive)view.viewTreeObserver.removeOnPreDrawListener(listener)
        }
    }
    val top=with(density){24.dp.roundToPx()}
    val bottom=with(density){(if(dialog)56 else 48).dp.roundToPx()}
    val guard=WindowInsets(left=native.left,top=SafePagePolicy.guardedInset(native.top,top),
        right=native.right,bottom=SafePagePolicy.guardedInset(native.bottom,bottom))
    return WindowInsets.safeDrawing.union(WindowInsets.navigationBars).union(guard)
}

/** Apply once at the window content root, after consuming any Scaffold padding. */
@Composable fun Modifier.sepidehSafeContent(dialog:Boolean=false):Modifier{
    val view=LocalView.current
    var imeBottom by remember(view){mutableIntStateOf(0)}
    DisposableEffect(view){
        val observer=view.viewTreeObserver
        fun refresh(){
            imeBottom=ViewCompat.getRootWindowInsets(view)?.getInsets(WindowInsetsCompat.Type.ime())?.bottom?:0
        }
        val listener=ViewTreeObserver.OnPreDrawListener{refresh();true}
        observer.addOnPreDrawListener(listener);refresh()
        onDispose{
            if(observer.isAlive)observer.removeOnPreDrawListener(listener)
            else if(view.viewTreeObserver.isAlive)view.viewTreeObserver.removeOnPreDrawListener(listener)
        }
    }
    return windowInsetsPadding(sepidehSystemInsets(dialog)
        .union(WindowInsets.ime).union(WindowInsets(bottom=imeBottom)))
}

/** Reserve space for the body, even when the IME is open or font scale is large. */
object SafePagePolicy {
    fun guardedInset(reportedPx:Int,minimumPx:Int):Int=maxOf(reportedPx,minimumPx,0)
    fun pinned(availableDp:Float,fontScale:Float):Boolean =
        availableDp >= 300f * fontScale.coerceIn(1f,2f)
}

@Composable private fun ActionPanel(content:@Composable ColumnScope.()->Unit){
    Surface(color=MaterialTheme.colorScheme.background){
        Column(Modifier.fillMaxWidth().padding(top=8.dp,bottom=12.dp),
            verticalArrangement=Arrangement.spacedBy(6.dp),content=content)
    }
}

/** Fixed footer on roomy screens, otherwise reachable through the same scroll body. */
@Composable fun ScrollActionPage(modifier:Modifier=Modifier,scroll:ScrollState=rememberScrollState(),
    actions:@Composable ColumnScope.()->Unit,content:@Composable ColumnScope.()->Unit){
    BoxWithConstraints(modifier.fillMaxWidth()){
        val pinned=SafePagePolicy.pinned(maxHeight.value,LocalDensity.current.fontScale)
        Column(Modifier.fillMaxSize()){
            Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(scroll).padding(bottom=12.dp),
                verticalArrangement=Arrangement.spacedBy(12.dp)){
                content()
                if(!pinned)ActionPanel(actions)
                Spacer(Modifier.height(16.dp))
            }
            if(pinned)ActionPanel(actions)
        }
    }
}

/** Lazy list headers scroll with results; on short viewports the action appears before results. */
@Composable fun LazyActionPage(modifier:Modifier=Modifier,state:LazyListState=rememberLazyListState(),
    actions:@Composable ColumnScope.()->Unit,header:@Composable ColumnScope.()->Unit,
    content:LazyListScope.()->Unit){
    BoxWithConstraints(modifier.fillMaxWidth()){
        val pinned=SafePagePolicy.pinned(maxHeight.value,LocalDensity.current.fontScale)
        Column(Modifier.fillMaxSize()){
            LazyColumn(Modifier.weight(1f).fillMaxWidth(),state=state,
                contentPadding=PaddingValues(bottom=24.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){
                item(key="sepideh:header"){
                    Column(Modifier.fillMaxWidth(),verticalArrangement=Arrangement.spacedBy(8.dp)){
                        if(!pinned)ActionPanel(actions)
                        header()
                    }
                }
                content()
                if(!pinned)item(key="sepideh:footer"){ActionPanel(actions)}
            }
            if(pinned)ActionPanel(actions)
        }
    }
}
