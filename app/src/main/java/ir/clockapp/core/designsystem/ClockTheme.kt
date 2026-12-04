package ir.clockapp.core.designsystem

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.clockapp.R
import ir.clockapp.core.model.AppTheme

private val appFont=FontFamily(Font(R.font.vazirmatn_regular,FontWeight.Normal),Font(R.font.vazirmatn_bold,FontWeight.Bold))
private val base=Typography()
private val type=Typography(
    displayLarge=base.displayLarge.copy(fontFamily=appFont,fontFeatureSettings="tnum"),
    displayMedium=base.displayMedium.copy(fontFamily=appFont,fontFeatureSettings="tnum"),
    displaySmall=base.displaySmall.copy(fontFamily=appFont,fontFeatureSettings="tnum"),
    headlineLarge=base.headlineLarge.copy(fontFamily=appFont,fontWeight=FontWeight.Bold),
    headlineMedium=base.headlineMedium.copy(fontFamily=appFont,fontWeight=FontWeight.Bold),
    headlineSmall=base.headlineSmall.copy(fontFamily=appFont,fontWeight=FontWeight.Bold),
    titleLarge=base.titleLarge.copy(fontFamily=appFont,fontWeight=FontWeight.Bold),
    titleMedium=base.titleMedium.copy(fontFamily=appFont,fontWeight=FontWeight.Bold),
    titleSmall=base.titleSmall.copy(fontFamily=appFont,fontWeight=FontWeight.Bold),
    bodyLarge=base.bodyLarge.copy(fontFamily=appFont,fontSize=16.sp,lineHeight=24.sp),
    bodyMedium=base.bodyMedium.copy(fontFamily=appFont,fontSize=15.sp,lineHeight=23.sp),
    bodySmall=base.bodySmall.copy(fontFamily=appFont,fontSize=13.sp,lineHeight=20.sp),
    labelLarge=base.labelLarge.copy(fontFamily=appFont,fontWeight=FontWeight.Bold),
    labelMedium=base.labelMedium.copy(fontFamily=appFont),
    labelSmall=base.labelSmall.copy(fontFamily=appFont,fontSize=12.sp,lineHeight=18.sp)
)
private val shapes=Shapes(extraSmall=RoundedCornerShape(8.dp),small=RoundedCornerShape(12.dp),
    medium=RoundedCornerShape(16.dp),large=RoundedCornerShape(24.dp),extraLarge=RoundedCornerShape(28.dp))
@Composable fun ClockTheme(theme:AppTheme,custom:CustomPalette?=null,content:@Composable ()->Unit){
    val p=custom?.resolve()?:ClockPalettes.resolve(theme,isSystemInDarkTheme())
    val b=Color(p.background);val s=Color(p.surface);val accent=Color(p.primary);val fg=Color(p.onSurface);val ink=Color(p.onPrimary)
    val base=if(p.dark)darkColorScheme()else lightColorScheme()
    val scheme=base.copy(primary=accent,onPrimary=ink,primaryContainer=s,onPrimaryContainer=fg,
        secondary=accent,onSecondary=ink,secondaryContainer=s,onSecondaryContainer=fg,
        tertiary=accent,onTertiary=ink,tertiaryContainer=s,onTertiaryContainer=fg,
        background=b,onBackground=fg,surface=s,onSurface=fg,surfaceVariant=s,onSurfaceVariant=Color(p.muted),
        outline=Color(p.outline),outlineVariant=Color(p.outline).copy(alpha=.5f),
        error=Color(p.error),onError=Color(p.onError),errorContainer=s,onErrorContainer=Color(p.error),
        inverseSurface=fg,inverseOnSurface=b,inversePrimary=ink,surfaceTint=accent,
        surfaceBright=s,surfaceDim=b,surfaceContainerLowest=b,surfaceContainerLow=s,surfaceContainer=s,
        surfaceContainerHigh=s,surfaceContainerHighest=s)
    MaterialTheme(colorScheme=scheme,typography=type,shapes=shapes,content=content)
}
