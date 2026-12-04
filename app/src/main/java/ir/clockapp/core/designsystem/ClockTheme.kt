package ir.clockapp.core.designsystem

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import ir.clockapp.core.model.AppTheme

@Composable
fun ClockTheme(theme: AppTheme, content: @Composable () -> Unit) {
    val dark = darkColorScheme(primary = Color(0xFFB6A1FF), background = Color(0xFF15151D), surface = Color(0xFF1E1E28))
    val light = lightColorScheme(primary = Color(0xFF5941A9))
    val scheme = when (theme) {
        AppTheme.SYSTEM -> if (isSystemInDarkTheme()) dark else light
        AppTheme.DARK -> dark
        AppTheme.LIGHT -> light
        AppTheme.AMOLED -> darkColorScheme(primary = Color(0xFFB6A1FF), background = Color.Black, surface = Color.Black)
        AppTheme.BLUE -> darkColorScheme(primary = Color(0xFFA9D7FF), background = Color(0xFF10243A), surface = Color(0xFF1C354E))
        AppTheme.GREEN -> darkColorScheme(primary = Color(0xFFA7E9BF), background = Color(0xFF142B23), surface = Color(0xFF203D32))
    }
    MaterialTheme(colorScheme = scheme, content = content)
}
