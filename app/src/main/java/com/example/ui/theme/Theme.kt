package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.example.data.AppLanguage
import com.example.ui.ClinicStrings
import com.example.ui.EnglishStrings
import com.example.ui.LocalClinicStrings
import com.example.ui.stringsFor

@Immutable
data class StatusPalette(
    val waitingBg: Color,
    val waitingFg: Color,
    val calledBg: Color,
    val calledFg: Color,
    val doneBg: Color,
    val doneFg: Color,
    val urgentBg: Color,
    val urgentFg: Color,
    val processingBg: Color,
    val processingFg: Color,
)

private val LightStatusPalette = StatusPalette(
    waitingBg = StatusWaitingBgLight,
    waitingFg = StatusWaitingFgLight,
    calledBg = StatusCalledBgLight,
    calledFg = StatusCalledFgLight,
    doneBg = StatusDoneBgLight,
    doneFg = StatusDoneFgLight,
    urgentBg = StatusUrgentBgLight,
    urgentFg = StatusUrgentFgLight,
    processingBg = StatusProcessingBgLight,
    processingFg = StatusProcessingFgLight,
)

private val DarkStatusPalette = StatusPalette(
    waitingBg = StatusWaitingBgDark,
    waitingFg = StatusWaitingFgDark,
    calledBg = StatusCalledBgDark,
    calledFg = StatusCalledFgDark,
    doneBg = StatusDoneBgDark,
    doneFg = StatusDoneFgDark,
    urgentBg = StatusUrgentBgDark,
    urgentFg = StatusUrgentFgDark,
    processingBg = StatusProcessingBgDark,
    processingFg = StatusProcessingFgDark,
)

val LocalStatusPalette = staticCompositionLocalOf { LightStatusPalette }

private val LightColorScheme = lightColorScheme(
    primary = TealPrimary,
    onPrimary = TealOnPrimary,
    primaryContainer = TealPrimaryContainer,
    onPrimaryContainer = TealOnPrimaryContainer,
    secondary = SlateSecondary,
    onSecondary = SlateOnSecondary,
    secondaryContainer = SlateSecondaryContainer,
    onSecondaryContainer = SlateOnSecondaryContainer,
    tertiary = AmberTertiary,
    onTertiary = AmberOnTertiary,
    tertiaryContainer = AmberTertiaryContainer,
    onTertiaryContainer = AmberOnTertiaryContainer,
    background = BackgroundLight,
    onBackground = OnBackgroundLight,
    surface = SurfaceLight,
    onSurface = OnSurfaceLight,
    surfaceVariant = SurfaceVariantLight,
    onSurfaceVariant = OnSurfaceVariantLight,
    outline = OutlineLight,
    outlineVariant = OutlineVariantLight,
    error = ErrorLight,
    errorContainer = ErrorContainerLight,
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF0F5F4),
    surfaceContainer = Color(0xFFE9F1F0),
    surfaceContainerHigh = Color(0xFFE2ECEB),
    surfaceContainerHighest = Color(0xFFD9E6E5),
)

private val DarkColorScheme = darkColorScheme(
    primary = TealPrimaryDark,
    onPrimary = TealOnPrimaryDark,
    primaryContainer = TealPrimaryContainerDark,
    onPrimaryContainer = TealOnPrimaryContainerDark,
    secondary = SlateSecondaryDark,
    onSecondary = SlateOnSecondaryDark,
    secondaryContainer = SlateSecondaryContainerDark,
    onSecondaryContainer = SlateOnSecondaryContainerDark,
    tertiary = AmberTertiaryDark,
    onTertiary = AmberOnTertiaryDark,
    tertiaryContainer = AmberTertiaryContainerDark,
    onTertiaryContainer = AmberOnTertiaryContainerDark,
    background = BackgroundDark,
    onBackground = OnBackgroundDark,
    surface = SurfaceDark,
    onSurface = OnSurfaceDark,
    surfaceVariant = SurfaceVariantDark,
    onSurfaceVariant = OnSurfaceVariantDark,
    outline = OutlineDark,
    outlineVariant = OutlineVariantDark,
    error = ErrorDark,
    errorContainer = ErrorContainerDark,
    surfaceContainerLowest = Color(0xFF0A1212),
    surfaceContainerLow = Color(0xFF121E1E),
    surfaceContainer = Color(0xFF172525),
    surfaceContainerHigh = Color(0xFF1D2E2E),
    surfaceContainerHighest = Color(0xFF233636),
)

val ClinicShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun ClinicDeskTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    language: AppLanguage = AppLanguage.EN,
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val statusPalette = if (darkTheme) DarkStatusPalette else LightStatusPalette
    val typography = buildClinicTypography(useBengali = language == AppLanguage.BN)
    val strings: ClinicStrings = stringsFor(language)

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !darkTheme
                WindowCompat.getInsetsController(window, view).isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    CompositionLocalProvider(
        LocalStatusPalette provides statusPalette,
        LocalClinicStrings provides strings,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            shapes = ClinicShapes,
            content = content,
        )
    }
}
