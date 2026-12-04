package ir.clockapp

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import ir.clockapp.core.designsystem.ClockTheme
import ir.clockapp.core.model.*
import ir.clockapp.core.permissions.*
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private var health by mutableStateOf(AlarmHealth(false, false, false, false))

    override fun onResume() {
        super.onResume()
        health = AlarmHealthCheck.read(this)
    }

    private fun openSetting(intent: Intent) {
        try { startActivity(intent) }
        catch (_: Exception) {
            try { startActivity(AlarmHealthCheck.appIntent(this)) }
            catch (_: Exception) { Toast.makeText(this, "Open Android Settings manually", Toast.LENGTH_LONG).show() }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val store = (application as ClockApplication).settings
        setContent {
            val settings by store.values.collectAsState(initial = AppSettings())
            val scope = rememberCoroutineScope()
            val fa = settings.language == AppLanguage.FA
            var page by rememberSaveable { mutableStateOf(0) }
            val notifications = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
                health = AlarmHealthCheck.read(this@MainActivity)
            }
            val requestNotification = {
                if (Build.VERSION.SDK_INT >= 33 && !health.notifications &&
                    checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                    notifications.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else openSetting(AlarmHealthCheck.notificationIntent(this@MainActivity))
            }
            ClockTheme(settings.theme) {
                CompositionLocalProvider(LocalLayoutDirection provides if (fa) LayoutDirection.Rtl else LayoutDirection.Ltr) {
                    val tabs = listOf(
                        Triple("Alarms", "زنگ‌ها", Icons.Default.Notifications),
                        Triple("Clock", "ساعت", Icons.Default.DateRange),
                        Triple("Music", "موسیقی", Icons.Default.PlayArrow),
                        Triple("Tools", "ابزارها", Icons.Default.Build),
                        Triple("Insights", "آمار", Icons.Default.Info)
                    )
                    Scaffold(
                        topBar = {
                            Surface(tonalElevation = 2.dp) {
                                Row(Modifier.fillMaxWidth().statusBarsPadding().padding(16.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                                    Text("Clock App", style = MaterialTheme.typography.headlineSmall)
                                    IconButton(onClick = { page = 5 }) {
                                        Icon(Icons.Default.Settings, contentDescription = tr(fa, "Settings", "تنظیمات"))
                                    }
                                }
                            }
                        },
                        bottomBar = {
                            NavigationBar {
                                tabs.forEachIndexed { index, tab ->
                                    NavigationBarItem(selected = page == index, onClick = { page = index },
                                        icon = { Icon(tab.third, contentDescription = null) },
                                        label = { Text(tr(fa, tab.first, tab.second), maxLines = 1) })
                                }
                            }
                        }
                    ) { padding ->
                        Column(Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            if (!settings.setupSeen || page == 5) {
                                Text(tr(fa, "Setup & settings", "راه‌اندازی و تنظیمات"), style = MaterialTheme.typography.headlineMedium)
                                Text(tr(fa, "Language", "زبان"))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    FilterChip(selected = !fa, onClick = { scope.launch { store.language(AppLanguage.EN) } }, label = { Text("English") })
                                    FilterChip(selected = fa, onClick = { scope.launch { store.language(AppLanguage.FA) } }, label = { Text("فارسی") })
                                }
                                Text(tr(fa, "Theme", "پوسته"))
                                AppTheme.entries.chunked(2).forEach { group ->
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        group.forEach { theme ->
                                            val label = when(theme) {
                                                AppTheme.SYSTEM -> tr(fa, "System", "سیستم")
                                                AppTheme.DARK -> tr(fa, "Dark", "تاریک")
                                                AppTheme.LIGHT -> tr(fa, "Light", "روشن")
                                                AppTheme.AMOLED -> "AMOLED"
                                                AppTheme.BLUE -> tr(fa, "Blue", "آبی")
                                                AppTheme.GREEN -> tr(fa, "Green", "سبز")
                                            }
                                            FilterChip(selected = settings.theme == theme,
                                                onClick = { scope.launch { store.theme(theme) } }, label = { Text(label) })
                                        }
                                    }
                                }
                                HorizontalDivider()
                                Text(tr(fa, "Alarm permission health", "بررسی مجوزهای زنگ"), style = MaterialTheme.typography.titleLarge)
                                Text(tr(fa, "The alarm engine is not active in this version. Permissions are checked when you return from Settings.", "موتور زنگ در این نسخه فعال نیست. مجوزها پس از بازگشت از تنظیمات دوباره بررسی می‌شوند."))
                                PermissionRow(fa, tr(fa, "Exact alarms", "زنگ دقیق"), health.exact) { openSetting(AlarmHealthCheck.exactIntent(this@MainActivity)) }
                                PermissionRow(fa, tr(fa, "Notifications", "اعلان‌ها"), health.notifications, requestNotification)
                                PermissionRow(fa, tr(fa, "Full-screen alarm", "نمایش تمام‌صفحه"), health.fullscreen) { openSetting(AlarmHealthCheck.fullScreenIntent(this@MainActivity)) }
                                PermissionRow(fa, tr(fa, "Battery exemption (optional)", "معافیت باتری (اختیاری)"), health.batteryUnrestricted) { openSetting(AlarmHealthCheck.batteryIntent()) }
                                Text(tr(fa, "On Samsung also review Settings > Battery > Background usage limits; remove Clock App from Deep sleeping apps.", "در سامسونگ محدودیت فعالیت پس‌زمینه را نیز بررسی کن و Clock App را از فهرست برنامه‌های خواب عمیق خارج کن."))
                                OutlinedButton(onClick = { health = AlarmHealthCheck.read(this@MainActivity) }) { Text(tr(fa, "Recheck", "بررسی دوباره")) }
                                if (!settings.setupSeen) Button(onClick = { scope.launch { store.finishSetup(); page = 0 } }) {
                                    Text(tr(fa, "Continue to app", "ورود به برنامه"))
                                }
                            } else {
                                val tab = tabs[page]
                                Text(tr(fa, tab.first, tab.second), style = MaterialTheme.typography.headlineMedium)
                                ElevatedCard(Modifier.fillMaxWidth()) {
                                    Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text(tr(fa, "Foundation · 0.1.0", "زیرساخت · ۰.۱.۰"), style = MaterialTheme.typography.titleMedium)
                                        Text(when(page) {
                                            0 -> tr(fa, "Alarm scheduling will be implemented in Part 02. Do not rely on this build for waking up.", "زمان‌بندی زنگ در پارت دوم پیاده‌سازی می‌شود. از این نسخه برای بیدارباش استفاده نکن.")
                                            1 -> tr(fa, "Flip clock and widgets are planned for Part 06.", "ساعت ورقه‌ای و ویجت‌ها در پارت ششم اضافه می‌شوند.")
                                            2 -> tr(fa, "Local music and playlists are planned for Part 03.", "موسیقی محلی و پلی‌لیست در پارت سوم اضافه می‌شوند.")
                                            3 -> tr(fa, "Challenges and QR tools arrive in Part 05; timer and stopwatch in Part 06.", "چالش‌ها و QR در پارت پنجم و تایمر و کرنومتر در پارت ششم اضافه می‌شوند.")
                                            else -> tr(fa, "Real wake-up insights arrive in Part 07.", "آمار واقعی بیدارباش در پارت هفتم اضافه می‌شود.")
                                        })
                                    }
                                }
                                if (page == 0) OutlinedButton(onClick = { page = 5 }) { Text(tr(fa, "Check permissions", "بررسی مجوزها")) }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun tr(fa: Boolean, en: String, persian: String) = if (fa) persian else en

@Composable
private fun PermissionRow(fa: Boolean, label: String, granted: Boolean, onClick: () -> Unit) {
    OutlinedCard(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(label, style = MaterialTheme.typography.titleSmall)
                Text(if (granted) tr(fa, "Granted", "فعال") else tr(fa, "Not granted", "غیرفعال"),
                    color = if (granted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error)
            }
            TextButton(onClick = onClick) { Text(tr(fa, "Settings", "تنظیمات")) }
        }
    }
}
