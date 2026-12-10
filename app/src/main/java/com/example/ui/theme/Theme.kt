package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

val LocalHustleSemantics = staticCompositionLocalOf { WarmCreamSemantic }

val AppShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun MiniSideHustleTheme(
    themeOption: AppThemeOption = AppThemeOption.WARM_CREAM,
    content: @Composable () -> Unit
) {
    val (colorScheme, semanticColors) = when (themeOption) {
        AppThemeOption.WARM_CREAM -> WarmCreamLightScheme to WarmCreamSemantic
        AppThemeOption.MATCHA_SAGE -> MatchaSageLightScheme to MatchaSageSemantic
        AppThemeOption.BERRY_LATTE -> BerryLatteLightScheme to BerryLatteSemantic
        AppThemeOption.MIDNIGHT_ESPRESSO -> MidnightEspressoDarkScheme to MidnightEspressoSemantic
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val insetsController = WindowCompat.getInsetsController(window, view)
            insetsController.isAppearanceLightStatusBars = !themeOption.isDark
            insetsController.isAppearanceLightNavigationBars = !themeOption.isDark
        }
    }

    CompositionLocalProvider(LocalHustleSemantics provides semanticColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            shapes = AppShapes,
            content = content
        )
    }
}
