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
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp

/** Apply after Scaffold's padding has been consumed. Insets are not added twice. */
@Composable fun Modifier.sepidehSafeContent():Modifier=windowInsetsPadding(
    WindowInsets.safeDrawing.union(WindowInsets.ime).union(WindowInsets.navigationBars))

/** Reserve space for the body, even when the IME is open or font scale is large. */
object SafePagePolicy {
    fun pinned(availableDp:Float,fontScale:Float):Boolean =
        availableDp >= 300f * fontScale.coerceIn(1f,2f)
}

@Composable private fun ActionPanel(content:@Composable ColumnScope.()->Unit){
    Surface(color=MaterialTheme.colorScheme.background){
        Column(Modifier.fillMaxWidth().padding(top=8.dp,bottom=8.dp),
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
            }
            if(pinned)ActionPanel(actions)
        }
    }
}
