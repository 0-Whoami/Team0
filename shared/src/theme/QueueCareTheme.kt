package com.team0.queuecare.theme

import androidx.compose.material3.LocalRippleConfiguration
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RippleConfiguration
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFontFamilyResolver
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.team0.queuecare.domain.AppLanguage
import com.team0.queuecare.domain.BoardThemeMode
import com.team0.queuecare.resources.Res
import com.team0.queuecare.resources.noto_sans_bengali
import com.team0.queuecare.resources.noto_sans_bold
import com.team0.queuecare.resources.noto_sans_devanagari
import com.team0.queuecare.resources.noto_sans_regular
import org.jetbrains.compose.resources.Font

private val CalmMedicalColorScheme = lightColorScheme(
    primary = Color(0xFF0B6E99),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFD6EEF8),
    onPrimaryContainer = Color(0xFF062C3D),
    secondary = Color(0xFF1D7A8C),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFCCEBF0),
    onSecondaryContainer = Color(0xFF082F37),
    tertiary = Color(0xFF0D9488),
    onTertiary = Color(0xFFFFFFFF),
    background = Color(0xFFF3F8FC),
    onBackground = Color(0xFF0F172A),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF0F172A),
    surfaceVariant = Color(0xFFE6F0F7),
    onSurfaceVariant = Color(0xFF334155),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF7FBFE),
    surfaceContainer = Color(0xFFF0F6FB),
    surfaceContainerHigh = Color(0xFFE7F0F7),
    surfaceContainerHighest = Color(0xFFDCE8F2),
    surfaceTint = Color(0xFF0B6E99),
    outline = Color(0xFFCBD5E1),
    outlineVariant = Color(0xFFE2E8F0),
    error = Color(0xFFDC2626),
    onError = Color(0xFFFFFFFF),
)

private val HighContrastColorScheme = lightColorScheme(
    primary = Color(0xFF0047AB),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFDBEAFE),
    onPrimaryContainer = Color(0xFF001433),
    secondary = Color(0xFF0F172A),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFE2E8F0),
    onSecondaryContainer = Color(0xFF000000),
    background = Color(0xFFFFFFFF),
    onBackground = Color(0xFF000000),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF000000),
    surfaceVariant = Color(0xFFF1F5F9),
    onSurfaceVariant = Color(0xFF0F172A),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF8FAFC),
    surfaceContainer = Color(0xFFF1F5F9),
    surfaceContainerHigh = Color(0xFFE2E8F0),
    surfaceContainerHighest = Color(0xFFCBD5E1),
    surfaceTint = Color(0xFF0047AB),
    outline = Color(0xFF0F172A),
    outlineVariant = Color(0xFF94A3B8),
    error = Color(0xFFB91C1C),
    onError = Color(0xFFFFFFFF),
)

private val DarkBoardColorScheme = darkColorScheme(
    primary = Color(0xFF38BDF8),
    onPrimary = Color(0xFF082F49),
    primaryContainer = Color(0xFF0C4A6E),
    onPrimaryContainer = Color(0xFFE0F2FE),
    secondary = Color(0xFF2DD4BF),
    onSecondary = Color(0xFF042F2E),
    secondaryContainer = Color(0xFF115E59),
    onSecondaryContainer = Color(0xFFCCFBF1),
    tertiary = Color(0xFF2DD4BF),
    onTertiary = Color(0xFF042F2E),
    background = Color(0xFF09111E),
    onBackground = Color(0xFFF8FAFC),
    surface = Color(0xFF111C30),
    onSurface = Color(0xFFF8FAFC),
    surfaceVariant = Color(0xFF1A2942),
    onSurfaceVariant = Color(0xFFCBD5E1),
    surfaceContainerLowest = Color(0xFF09111E),
    surfaceContainerLow = Color(0xFF0F192B),
    surfaceContainer = Color(0xFF142238),
    surfaceContainerHigh = Color(0xFF1B2B46),
    surfaceContainerHighest = Color(0xFF233654),
    surfaceTint = Color(0xFF38BDF8),
    outline = Color(0xFF334155),
    outlineVariant = Color(0xFF24344D),
    error = Color(0xFFF87171),
    onError = Color(0xFF450A0A),
)

val LocalQueueSemanticColors = staticCompositionLocalOf { LightSemanticColors }

object QueueCareTheme {
    val semanticColors: QueueSemanticColors
        @Composable
        @ReadOnlyComposable
        get() = LocalQueueSemanticColors.current
}

@Composable
private fun rememberAppTypography(language: AppLanguage): Typography {
    val latinRegular = Font(Res.font.noto_sans_regular, FontWeight.Normal)
    val latinMedium = Font(Res.font.noto_sans_regular, FontWeight.Medium)
    val latinSemiBold = Font(Res.font.noto_sans_bold, FontWeight.SemiBold)
    val latinBold = Font(Res.font.noto_sans_bold, FontWeight.Bold)
    val latinExtraBold = Font(Res.font.noto_sans_bold, FontWeight.ExtraBold)

    val bengaliRegular = Font(Res.font.noto_sans_bengali, FontWeight.Normal)
    val bengaliBold = Font(Res.font.noto_sans_bengali, FontWeight.Bold)

    val devanagariRegular = Font(Res.font.noto_sans_devanagari, FontWeight.Normal)
    val devanagariBold = Font(Res.font.noto_sans_devanagari, FontWeight.Bold)

    val latinFamily = remember(latinRegular, latinMedium, latinSemiBold, latinBold, latinExtraBold) {
        FontFamily(latinRegular, latinMedium, latinSemiBold, latinBold, latinExtraBold)
    }
    val bengaliFamily = remember(bengaliRegular, bengaliBold) {
        FontFamily(bengaliRegular, bengaliBold)
    }
    val devanagariFamily = remember(devanagariRegular, devanagariBold) {
        FontFamily(devanagariRegular, devanagariBold)
    }

    // Preload all 3 script font families so Skiko registers Bengali and Devanagari
    // alongside Latin in TypefaceFontProviderWithFallback for mixed-script strings.
    val fontFamilyResolver = LocalFontFamilyResolver.current
    LaunchedEffect(latinFamily, bengaliFamily, devanagariFamily) {
        runCatching { fontFamilyResolver.preload(latinFamily) }
        runCatching { fontFamilyResolver.preload(bengaliFamily) }
        runCatching { fontFamilyResolver.preload(devanagariFamily) }
    }

    val activeFamily = when (language) {
        AppLanguage.EN -> latinFamily
        AppLanguage.BN -> bengaliFamily
        AppLanguage.HI -> devanagariFamily
    }

    return remember(activeFamily) {
        val base = Typography()
        Typography(
            displayLarge = base.displayLarge.copy(fontFamily = activeFamily),
            displayMedium = base.displayMedium.copy(fontFamily = activeFamily),
            displaySmall = base.displaySmall.copy(fontFamily = activeFamily),
            headlineLarge = base.headlineLarge.copy(fontFamily = activeFamily),
            headlineMedium = base.headlineMedium.copy(fontFamily = activeFamily),
            headlineSmall = base.headlineSmall.copy(fontFamily = activeFamily),
            titleLarge = base.titleLarge.copy(fontFamily = activeFamily),
            titleMedium = base.titleMedium.copy(fontFamily = activeFamily),
            titleSmall = base.titleSmall.copy(fontFamily = activeFamily),
            bodyLarge = base.bodyLarge.copy(fontFamily = activeFamily),
            bodyMedium = base.bodyMedium.copy(fontFamily = activeFamily),
            bodySmall = base.bodySmall.copy(fontFamily = activeFamily),
            labelLarge = base.labelLarge.copy(fontFamily = activeFamily),
            labelMedium = base.labelMedium.copy(fontFamily = activeFamily),
            labelSmall = base.labelSmall.copy(fontFamily = activeFamily),
        )
    }
}

@Composable
fun QueueCareTheme(
    mode: BoardThemeMode,
    language: AppLanguage = AppLanguage.EN,
    content: @Composable () -> Unit,
) {
    val colorScheme = when (mode) {
        BoardThemeMode.CALM_MEDICAL -> CalmMedicalColorScheme
        BoardThemeMode.HIGH_CONTRAST -> HighContrastColorScheme
        BoardThemeMode.DARK_BOARD -> DarkBoardColorScheme
    }
    val semantic = when (mode) {
        BoardThemeMode.CALM_MEDICAL -> LightSemanticColors
        BoardThemeMode.HIGH_CONTRAST -> HighContrastSemanticColors
        BoardThemeMode.DARK_BOARD -> DarkBoardSemanticColors
    }
    val typography = rememberAppTypography(language)
    val rippleConfig = remember(colorScheme) {
        RippleConfiguration(color = colorScheme.primary)
    }

    CompositionLocalProvider(
        LocalQueueSemanticColors provides semantic,
        LocalRippleConfiguration provides rippleConfig,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            content = content,
        )
    }
}
