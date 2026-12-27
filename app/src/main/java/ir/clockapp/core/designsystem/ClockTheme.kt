package ir.clockapp.core.designsystem

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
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
    displayLarge=base.displayLarge.copy(fontFamily=appFont,letterSpacing=0.sp,fontFeatureSettings="tnum"),
    displayMedium=base.displayMedium.copy(fontFamily=appFont,letterSpacing=0.sp,fontFeatureSettings="tnum",fontSize=48.sp,lineHeight=60.sp),
    displaySmall=base.displaySmall.copy(fontFamily=appFont,letterSpacing=0.sp,fontFeatureSettings="tnum",fontSize=36.sp,lineHeight=46.sp),
    headlineLarge=base.headlineLarge.copy(fontFamily=appFont,letterSpacing=0.sp,fontWeight=FontWeight.Bold),
    headlineMedium=base.headlineMedium.copy(fontFamily=appFont,letterSpacing=0.sp,fontWeight=FontWeight.Bold),
    headlineSmall=base.headlineSmall.copy(fontFamily=appFont,letterSpacing=0.sp,fontWeight=FontWeight.Bold),
    titleLarge=base.titleLarge.copy(fontFamily=appFont,letterSpacing=0.sp,fontWeight=FontWeight.Bold,fontSize=24.sp,lineHeight=34.sp),
    titleMedium=base.titleMedium.copy(fontFamily=appFont,letterSpacing=0.sp,fontWeight=FontWeight.Bold,fontSize=16.sp,lineHeight=24.sp),
    titleSmall=base.titleSmall.copy(fontFamily=appFont,letterSpacing=0.sp,fontWeight=FontWeight.Bold,fontSize=14.sp,lineHeight=21.sp),
    bodyLarge=base.bodyLarge.copy(fontFamily=appFont,letterSpacing=0.sp,fontSize=16.sp,lineHeight=25.sp),
    bodyMedium=base.bodyMedium.copy(fontFamily=appFont,letterSpacing=0.sp,fontSize=15.sp,lineHeight=23.sp),
    bodySmall=base.bodySmall.copy(fontFamily=appFont,letterSpacing=0.sp,fontSize=13.sp,lineHeight=20.sp),
    labelLarge=base.labelLarge.copy(fontFamily=appFont,letterSpacing=0.sp,fontWeight=FontWeight.Bold),
    labelMedium=base.labelMedium.copy(fontFamily=appFont,letterSpacing=0.sp),
    labelSmall=base.labelSmall.copy(fontFamily=appFont,letterSpacing=0.sp,fontSize=12.sp,lineHeight=18.sp)
)
private val shapes=Shapes(extraSmall=RoundedCornerShape(4.dp),small=RoundedCornerShape(6.dp),
    medium=RoundedCornerShape(8.dp),large=RoundedCornerShape(10.dp),extraLarge=RoundedCornerShape(12.dp))
@Composable fun ClockTheme(theme:AppTheme,custom:CustomPalette?=null,content:@Composable ()->Unit){
    val saved=custom?.let(Dawn::palette)?:ClockPalettes.resolve(theme,isSystemInDarkTheme())
    val stock=custom==null&&(theme==AppTheme.SYSTEM||theme==AppTheme.LIGHT||theme==AppTheme.DARK)
    val look=NeoPalette.derive(saved,stock)
    val fill=Color(look.fill)
    val line=Color(look.palette.outline)
    val colors=clockColors(look.palette,custom)
    val scheme=colors.copy(primaryContainer=fill,secondaryContainer=fill,tertiaryContainer=fill,
        surfaceContainerHigh=colors.surface,surfaceContainerHighest=fill,outline=line,outlineVariant=line.copy(alpha=.55f))
    CompositionLocalProvider(LocalNeoShadow provides Color(look.shadow)){
        MaterialTheme(colorScheme=scheme,typography=type,shapes=shapes,content=content)
    }
}

internal fun clockColors(p:ClockPalette,custom:CustomPalette?=null):ColorScheme {
    val b=Color(p.background);val s=Color(p.surface);val accent=Color(p.primary);val fg=Color(p.onSurface);val ink=Color(p.onPrimary)
    val roles=SurfaceRolePolicy.resolve(p)
    val raised=Color(Dawn.raised(custom,roles.raised))
    val base=if(p.dark)darkColorScheme()else lightColorScheme()
    return base.copy(primary=accent,onPrimary=ink,primaryContainer=raised,onPrimaryContainer=fg,
        secondary=accent,onSecondary=ink,secondaryContainer=raised,onSecondaryContainer=fg,
        tertiary=accent,onTertiary=ink,tertiaryContainer=raised,onTertiaryContainer=fg,
        background=b,onBackground=fg,surface=s,onSurface=fg,surfaceVariant=s,onSurfaceVariant=Color(p.muted),
        outline=Color(roles.controlOutline),outlineVariant=Color(roles.controlOutline).copy(alpha=.5f),
        error=Color(p.error),onError=Color(p.onError),errorContainer=Color(p.error),onErrorContainer=Color(p.onError),
        inverseSurface=fg,inverseOnSurface=b,inversePrimary=ink,surfaceTint=accent,
        surfaceBright=s,surfaceDim=b,surfaceContainerLowest=b,surfaceContainerLow=s,surfaceContainer=s,
        surfaceContainerHigh=raised,surfaceContainerHighest=raised)
}
