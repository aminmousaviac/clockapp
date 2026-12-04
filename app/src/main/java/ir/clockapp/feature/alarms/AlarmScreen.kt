package ir.clockapp.feature.alarms

import android.app.TimePickerDialog
import android.content.Context
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import ir.clockapp.engine.alarm.*
import ir.clockapp.engine.challenge.*
import ir.clockapp.feature.challenges.ChallengeSettings
import ir.clockapp.engine.music.MusicStore
import ir.clockapp.feature.music.ChoiceMenu
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

private fun t(fa: Boolean, en: String, persian: String) = if (fa) persian else en
private fun time(a: AlarmSpec) = String.format(Locale.ROOT, "%02d:%02d", a.hour, a.minute)
private fun nextLabel(at: Long, fa: Boolean): String =
    Instant.ofEpochMilli(at).atZone(ZoneId.systemDefault()).format(
        DateTimeFormatter.ofPattern("EEE, HH:mm", if (fa) Locale.forLanguageTag("fa") else Locale.ENGLISH))
private fun dayNames(fa: Boolean) = if (fa) listOf("دوشنبه", "سه‌شنبه", "چهارشنبه", "پنجشنبه", "جمعه", "شنبه", "یکشنبه")
    else listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
private fun repeatText(days: Int, fa: Boolean): String = when (days) {
    0 -> t(fa, "Once", "یک‌بار")
    127 -> t(fa, "Every day", "هر روز")
    else -> dayNames(fa).filterIndexed { i, _ -> (days and (1 shl i)) != 0 }.joinToString(" · ")
}

@Composable
fun AlarmScreen(fa: Boolean, exact: Boolean, notificationReady: Boolean, fullScreenReady: Boolean, onProfiles: () -> Unit, onPermissions: () -> Unit) {
    val context = LocalContext.current
    val revision by AlarmEngine.revision.collectAsState()
    val state = remember(revision) { AlarmEngine.state(context) }
    val musicRev by MusicStore.revision.collectAsState()
    val playlistNames = remember(musicRev) { runCatching { MusicStore.playlists(context).associate { it.id to it.name } }.getOrDefault(emptyMap()) }
    val alarms = state.alarms.filterNot { it.test || it.profileId != null || it.timerDurationMs>0 }.sortedWith(compareBy<AlarmSpec> { it.hour }.thenBy { it.minute })
    val hidden = AlarmEngine.profiles(context).filter { it.window.hideSecondary }.map { it.id }.toSet()
    val next = state.alarms.filter { it.timerDurationMs==0L && (it.profileId !in hidden || it.offsetMinutes == 0 || it.checkIndex > 0) }.flatMap { listOf(it.nextAt, it.snoozeAt) }.filter { it > 0 }.minOrNull()
    var editor by remember { mutableStateOf<AlarmSpec?>(null) }
    var delete by remember { mutableStateOf<AlarmSpec?>(null) }
    var feedback by remember { mutableStateOf("") }

    Text(t(fa, "Alarms", "زنگ‌های بیدارباش"), style = MaterialTheme.typography.headlineMedium)
    if (!exact || !notificationReady || !fullScreenReady) {
        OutlinedCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(t(fa, "Alarm setup needs attention", "مجوزهای زنگ نیاز به بررسی دارند"), color = MaterialTheme.colorScheme.error)
                Text(t(fa, "Exact alarm and notification permissions affect reliability. Full-screen permission affects the lock-screen display.",
                    "مجوز زنگ دقیق و اعلان بر اطمینان زنگ و مجوز تمام‌صفحه بر نمایش صفحه قفل اثر می‌گذارند."))
                TextButton(onClick = onPermissions) { Text(t(fa, "Check permissions", "بررسی مجوزها")) }
            }
        }
    }
    if (exact && next != null) {
        ElevatedCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp)) {
                Text(t(fa, "Next scheduled alarm", "زنگ برنامه‌ریزی‌شده بعدی"))
                Text(nextLabel(next, fa), style = MaterialTheme.typography.headlineSmall)
            }
        }
    }
    OutlinedButton(onClick = onProfiles, modifier = Modifier.fillMaxWidth()) { Text(t(fa, "Smart wake-up & profiles", "بیدارباش هوشمند و پروفایل‌ها")) }
    Button(onClick = { editor = AlarmSpec() }, modifier = Modifier.fillMaxWidth()) { Text(t(fa, "+ Add alarm", "+ افزودن زنگ")) }
    if (feedback.isNotBlank()) Text(feedback, color = MaterialTheme.colorScheme.primary)
    if (alarms.isEmpty()) Text(t(fa, "No alarms yet.", "هنوز زنگی تنظیم نشده است."))
    alarms.forEach { a ->
        val label = AlarmEngine.label(context, a.id)
        ElevatedCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(time(a), style = MaterialTheme.typography.headlineLarge)
                        if (label.isNotBlank()) Text(label, style = MaterialTheme.typography.titleMedium)
                        Text(repeatText(a.days, fa), style = MaterialTheme.typography.bodySmall)
                        MusicStore.alarmPlaylist(context, a.id)?.let { id ->
                            Text(t(fa, "Playlist: ", "پلی‌لیست: ") + (playlistNames[id] ?: t(fa, "Unavailable", "در دسترس نیست")), style = MaterialTheme.typography.labelSmall)
                        }
                    }
                    Switch(checked = a.enabled || a.snoozeAt > 0, onCheckedChange = { enabled ->
                        feedback = runCatching {
                            if (AlarmEngine.save(context, a.copy(enabled = enabled), label)) t(fa, "Saved", "ذخیره شد")
                            else t(fa, "Saved, but scheduling failed. Check permissions.", "ذخیره شد ولی زمان‌بندی ناموفق بود. مجوزها را بررسی کن.")
                        }.getOrElse { t(fa, "Unable to save alarm", "ذخیره زنگ ناموفق بود") }
                    })
                }
                if (a.snoozeAt > 0) Text(t(fa, "Snoozed until ", "تعویق تا ") + nextLabel(a.snoozeAt, fa))
                else if (a.enabled && a.nextAt > 0) Text(t(fa, "Next: ", "نوبت بعد: ") + nextLabel(a.nextAt, fa))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = { editor = a }) { Text(t(fa, "Edit", "ویرایش")) }
                    TextButton(onClick = { delete = a }) { Text(t(fa, "Delete", "حذف")) }
                }
            }
        }
    }
    editor?.let { a ->
        AlarmEditor(fa, a, if (a.id == 0L) "" else AlarmEngine.label(context, a.id),
            onClose = { editor = null }, onSave = { updated, label, playlistId, challenge ->
                val result = runCatching { AlarmEngine.save(context, updated, label, playlistId,challenge) }
                if (result.isSuccess) {
                    feedback = if (result.getOrThrow()) t(fa, "Alarm saved", "زنگ ذخیره شد")
                        else t(fa, "Saved, but not scheduled. Check exact alarm permission.", "ذخیره شد ولی زمان‌بندی نشد؛ مجوز زنگ دقیق را بررسی کن.")
                    editor = null
                } else feedback = t(fa, "Unable to save alarm", "ذخیره زنگ ناموفق بود")
            })
    }
    delete?.let { a ->
        AlertDialog(onDismissRequest = { delete = null }, title = { Text(t(fa, "Delete alarm?", "زنگ حذف شود؟")) },
            text = { Text(time(a)) }, confirmButton = {
                TextButton(onClick = {
                    feedback = runCatching { AlarmEngine.delete(context, a.id); t(fa, "Deleted", "حذف شد") }
                        .getOrElse { t(fa, "Delete failed", "حذف ناموفق بود") }; delete = null
                }) { Text(t(fa, "Delete", "حذف")) }
            }, dismissButton = { TextButton(onClick = { delete = null }) { Text(t(fa, "Cancel", "انصراف")) } })
    }
}

@Composable
private fun AlarmEditor(fa: Boolean, a: AlarmSpec, initialLabel: String, onClose: () -> Unit, onSave: (AlarmSpec, String, String?,ChallengeConfig) -> Unit) {
    val context = LocalContext.current
    var hour by remember(a.id) { mutableStateOf(a.hour) }
    var minute by remember(a.id) { mutableStateOf(a.minute) }
    var label by remember(a.id) { mutableStateOf(initialLabel) }
    var days by remember(a.id) { mutableStateOf(a.days) }
    var volume by remember(a.id) { mutableStateOf(a.volume) }
    var ramp by remember(a.id) { mutableStateOf(a.rampSeconds) }
    var vibrate by remember(a.id) { mutableStateOf(a.vibrate) }
    var snooze by remember(a.id) { mutableStateOf(a.snoozeMinutes.toString()) }
    var timeout by remember(a.id) { mutableStateOf(a.timeoutMinutes.toString()) }
    var builtIn by remember(a.id) { mutableStateOf(a.builtInTone) }
    var enabled by remember(a.id) { mutableStateOf(a.enabled) }
    val musicRevision by MusicStore.revision.collectAsState()
    val playlists = remember(musicRevision) { runCatching { MusicStore.playlists(context) }.getOrDefault(emptyList()) }
    var playlistId by remember(a.id) { mutableStateOf(MusicStore.alarmPlaylist(context, a.id)) }
    var challenge by remember(a.id){mutableStateOf(ChallengeStore.config(context,"a_${a.id}"))}
    val snoozeValue = snooze.toIntOrNull()
    val timeoutValue = timeout.toIntOrNull()
    val valid = snoozeValue != null && snoozeValue in 1..30 && timeoutValue != null && timeoutValue in 1..120

    Dialog(onDismissRequest = onClose) {
        Surface(shape = MaterialTheme.shapes.extraLarge, tonalElevation = 6.dp) {
            Column(Modifier.fillMaxWidth().heightIn(max = 680.dp).verticalScroll(rememberScrollState()).padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(t(fa, "Alarm settings", "تنظیمات زنگ"), style = MaterialTheme.typography.headlineSmall)
                OutlinedButton(onClick = {
                    TimePickerDialog(context, { _, h, m -> hour = h; minute = m }, hour, minute, true).show()
                }, modifier = Modifier.fillMaxWidth()) {
                    Text(String.format(Locale.ROOT, "%02d:%02d", hour, minute), style = MaterialTheme.typography.displaySmall)
                }
                OutlinedTextField(label, { label = it.take(100) }, label = { Text(t(fa, "Label", "نام زنگ")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(t(fa, "Enabled", "فعال"), modifier = Modifier.weight(1f))
                    Switch(enabled, { enabled = it })
                }
                Text(t(fa, "Repeat days (none = once)", "روزهای تکرار (بدون انتخاب = یک‌بار)"))
                dayNames(fa).mapIndexed { i, name -> i to name }.chunked(2).forEach { group ->
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        group.forEach { (i, name) ->
                            FilterChip(selected = (days and (1 shl i)) != 0, onClick = { days = days xor (1 shl i) }, label = { Text(name) })
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TextButton(onClick = { days = 127 }) { Text(t(fa, "Every day", "همه روزها")) }
                    TextButton(onClick = { days = 0 }) { Text(t(fa, "Once", "یک‌بار")) }
                }
                Text(t(fa, "Sound", "صدای زنگ"))
                FilterChip(playlistId == null && !builtIn, { builtIn = false; playlistId = null }, label = { Text(t(fa, "System alarm tone", "صدای پیش‌فرض سیستم")) })
                FilterChip(playlistId == null && builtIn, { builtIn = true; playlistId = null }, label = { Text(t(fa, "Built-in beep", "صدای داخلی برنامه")) })
                if (playlists.isNotEmpty() || playlistId != null) {
                    ChoiceMenu(playlistId, (listOf<String?>(null) + playlists.map { it.id } + listOfNotNull(playlistId)).distinct(),
                        { id -> if (id == null) t(fa, "No playlist", "بدون پلی‌لیست") else playlists.firstOrNull { it.id == id }?.name ?: t(fa, "Unavailable playlist", "پلی‌لیست در دسترس نیست") }) {
                        playlistId = it
                    }
                } else Text(t(fa, "Create playlists in the Music tab.", "پلی‌لیست را در بخش موسیقی بساز."))
                if (playlistId != null) {
                    Text(t(fa, "Fallback sound if music is unavailable:", "صدای پشتیبان در صورت نبود موسیقی:"))
                    ChoiceMenu(builtIn, listOf(false, true), { if (it) t(fa, "Built-in beep", "صدای داخلی") else t(fa, "System tone", "صدای سیستم") }) { builtIn = it }
                }
                Text(t(fa, "Volume: ", "حجم صدا: ") + "$volume%")
                Slider(value = volume.toFloat(), onValueChange = { volume = it.roundToInt() }, valueRange = 1f..100f)
                Text(t(fa, "Relative to the device alarm volume.", "نسبت به حجم صدای زنگ گوشی؛ تنظیمات کلی صدا تغییر نمی‌کند."), style = MaterialTheme.typography.bodySmall)
                Text(t(fa, "Volume ramp: ", "افزایش تدریجی: ") + "$ramp " + t(fa, "sec", "ثانیه"))
                Slider(value = ramp.toFloat(), onValueChange = { ramp = it.roundToInt() }, valueRange = 0f..120f)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(t(fa, "Vibration", "لرزش"), modifier = Modifier.weight(1f))
                    Switch(vibrate, { vibrate = it })
                }
                OutlinedTextField(snooze, { snooze = it.filter(Char::isDigit).take(2) }, label = { Text(t(fa, "Snooze (1–30 min)", "تعویق (۱ تا ۳۰ دقیقه)")) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), isError = snoozeValue == null || snoozeValue !in 1..30, singleLine = true)
                OutlinedTextField(timeout, { timeout = it.filter(Char::isDigit).take(3) }, label = { Text(t(fa, "Auto-stop (1–120 min)", "توقف خودکار (۱ تا ۱۲۰ دقیقه)")) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), isError = timeoutValue == null || timeoutValue !in 1..120, singleLine = true)
                ChallengeSettings(fa,challenge,{challenge=it})
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = onClose) { Text(t(fa, "Cancel", "انصراف")) }
                    Button(enabled = valid, onClick = { onSave(a.copy(hour = hour, minute = minute, days = days, enabled = enabled,
                        volume = volume, rampSeconds = ramp, vibrate = vibrate, snoozeMinutes = snoozeValue!!,
                        timeoutMinutes = timeoutValue!!, builtInTone = builtIn), label, playlistId,challenge) }) { Text(t(fa, "Save", "ذخیره")) }
                }
            }
        }
    }
}
