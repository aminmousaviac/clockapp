package ir.clockapp.feature.today

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import ir.clockapp.core.designsystem.*
import ir.clockapp.core.navigation.*

@Composable internal fun FeatureSearchDialog(fa:Boolean,onClose:()->Unit,onOpen:(FeatureEntry)->Unit){
    var query by rememberSaveable{mutableStateOf("")}
    val results=remember(query,fa){FeatureSearch.find(query,fa)}
    AlertDialog(onDismissRequest=onClose,title={Text(local(fa,"Find a feature","جست‌وجوی امکانات"))},text={
        Column(verticalArrangement=Arrangement.spacedBy(8.dp)){
            OutlinedTextField(query,{query=it.take(100)},label={Text(local(fa,"What do you need?","دنبال چه امکانی هستی؟"))},
                leadingIcon={Icon(Icons.Default.Search,contentDescription=null)},singleLine=true,modifier=Modifier.fillMaxWidth())
            Text(if(query.isBlank())local(fa,"Quick suggestions","پیشنهادهای سریع")else displayNumbers(local(fa,"Features found: ${results.size}","${results.size} امکان پیدا شد"),fa),style=MaterialTheme.typography.bodySmall)
            if(results.isEmpty())Text(local(fa,"No matching feature. Try another word.","امکان مطابق پیدا نشد؛ واژه دیگری امتحان کن."))
            else LazyColumn(Modifier.heightIn(max=320.dp)){
                items(results,key={it.id}){e->DestinationCard(e.title(fa),e.detail(fa),Icons.Default.Search){onOpen(e)}}
            }
        }
    },confirmButton={TextButton(onClick=onClose){Text(local(fa,"Close","بستن"))}})
}
