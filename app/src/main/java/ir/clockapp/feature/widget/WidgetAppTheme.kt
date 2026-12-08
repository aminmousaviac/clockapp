package ir.clockapp.feature.widget
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import ir.clockapp.core.designsystem.ClockTheme
import ir.clockapp.core.model.AppSettings
import ir.clockapp.core.preferences.SettingsStore

/** Configuration chrome follows the app, while RemoteViews keep their independent options. */
@Composable internal fun WidgetAppTheme(content:@Composable ()->Unit){
    val c=LocalContext.current
    val store=remember(c.applicationContext){SettingsStore(c.applicationContext)}
    val settings by store.values.collectAsState(initial=AppSettings())
    val custom by store.customPalette.collectAsState(initial=null)
    ClockTheme(settings.theme,custom,content)
}
