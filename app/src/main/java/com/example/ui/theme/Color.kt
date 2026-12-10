package com.example.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

@Immutable
data class HustleSemanticColors(
    val profitPositive: Color,
    val profitContainer: Color,
    val onProfitContainer: Color,
    val expenseNegative: Color,
    val expenseContainer: Color,
    val onExpenseContainer: Color,
    val warningAmber: Color,
    val warningContainer: Color,
    val onWarningContainer: Color,
    val chartBarSales: Color,
    val chartBarExpenses: Color
)

val WarmCreamLightScheme: ColorScheme = lightColorScheme(
    primary = Color(0xFFC4552A),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFFCE2D6),
    onPrimaryContainer = Color(0xFF5A1E08),
    secondary = Color(0xFF6E5A4F),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFF2E6DC),
    onSecondaryContainer = Color(0xFF2D221B),
    tertiary = Color(0xFFD48C29),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFFAECD2),
    onTertiaryContainer = Color(0xFF472C04),
    background = Color(0xFFFAF6EE),
    onBackground = Color(0xFF1F1A16),
    surface = Color(0xFFFAF6EE),
    onSurface = Color(0xFF1F1A16),
    surfaceVariant = Color(0xFFF1E9DC),
    onSurfaceVariant = Color(0xFF5D5248),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFFFDF8),
    surfaceContainer = Color(0xFFF7F0E4),
    surfaceContainerHigh = Color(0xFFEFE6D6),
    surfaceContainerHighest = Color(0xFFE8DEC9),
    outline = Color(0xFFD5C9B8),
    outlineVariant = Color(0xFFE7DDD0),
    error = Color(0xFFBA3B3B),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFBE2E2),
    onErrorContainer = Color(0xFF5C1414)
)

val WarmCreamSemantic = HustleSemanticColors(
    profitPositive = Color(0xFF247A52),
    profitContainer = Color(0xFFDDF3E7),
    onProfitContainer = Color(0xFF11442D),
    expenseNegative = Color(0xFFC2443E),
    expenseContainer = Color(0xFFFCE4E2),
    onExpenseContainer = Color(0xFF601612),
    warningAmber = Color(0xFFC27A14),
    warningContainer = Color(0xFFFCF0D6),
    onWarningContainer = Color(0xFF563404),
    chartBarSales = Color(0xFF247A52),
    chartBarExpenses = Color(0xFFC4552A)
)

val MatchaSageLightScheme: ColorScheme = lightColorScheme(
    primary = Color(0xFF2D6A4F),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFD6EDE1),
    onPrimaryContainer = Color(0xFF0D3825),
    secondary = Color(0xFF5A6B5C),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFE5EDE3),
    onSecondaryContainer = Color(0xFF202B22),
    tertiary = Color(0xFFD48C29),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFFAECD2),
    onTertiaryContainer = Color(0xFF472C04),
    background = Color(0xFFF3F6F0),
    onBackground = Color(0xFF19211B),
    surface = Color(0xFFF3F6F0),
    onSurface = Color(0xFF19211B),
    surfaceVariant = Color(0xFFE4ECE0),
    onSurfaceVariant = Color(0xFF4E5B50),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFAFDF8),
    surfaceContainer = Color(0xFFEDF2E8),
    surfaceContainerHigh = Color(0xFFE3EAD9),
    surfaceContainerHighest = Color(0xFFD9E2CE),
    outline = Color(0xFFC2CEBE),
    outlineVariant = Color(0xFFDCE5D8),
    error = Color(0xFFBA3B3B),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFBE2E2),
    onErrorContainer = Color(0xFF5C1414)
)

val MatchaSageSemantic = HustleSemanticColors(
    profitPositive = Color(0xFF1F7A4C),
    profitContainer = Color(0xFFD8F3E4),
    onProfitContainer = Color(0xFF0B3D24),
    expenseNegative = Color(0xFFC04842),
    expenseContainer = Color(0xFFFBE4E2),
    onExpenseContainer = Color(0xFF5C1713),
    warningAmber = Color(0xFFC57E18),
    warningContainer = Color(0xFFFCF0D6),
    onWarningContainer = Color(0xFF563404),
    chartBarSales = Color(0xFF2D6A4F),
    chartBarExpenses = Color(0xFFD48C29)
)

val BerryLatteLightScheme: ColorScheme = lightColorScheme(
    primary = Color(0xFF8B3A62),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFF7DDE9),
    onPrimaryContainer = Color(0xFF46122B),
    secondary = Color(0xFF6E5660),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFF1E3E8),
    onSecondaryContainer = Color(0xFF2B1C22),
    tertiary = Color(0xFFDF7A58),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFFCE4DB),
    onTertiaryContainer = Color(0xFF59220F),
    background = Color(0xFFFBF3F5),
    onBackground = Color(0xFF23181D),
    surface = Color(0xFFFBF3F5),
    onSurface = Color(0xFF23181D),
    surfaceVariant = Color(0xFFF2E3E8),
    onSurfaceVariant = Color(0xFF614E56),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFFFAFC),
    surfaceContainer = Color(0xFFF7EAEF),
    surfaceContainerHigh = Color(0xFFEFDEE4),
    surfaceContainerHighest = Color(0xFFE7D2D9),
    outline = Color(0xFFD8C2CA),
    outlineVariant = Color(0xFFEAD9DF),
    error = Color(0xFFBA3B3B),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFBE2E2),
    onErrorContainer = Color(0xFF5C1414)
)

val BerryLatteSemantic = HustleSemanticColors(
    profitPositive = Color(0xFF277958),
    profitContainer = Color(0xFFDDF3E9),
    onProfitContainer = Color(0xFF10422D),
    expenseNegative = Color(0xFFC2424C),
    expenseContainer = Color(0xFFFCE2E4),
    onExpenseContainer = Color(0xFF5C141A),
    warningAmber = Color(0xFFC97E1A),
    warningContainer = Color(0xFFFCF0D6),
    onWarningContainer = Color(0xFF563404),
    chartBarSales = Color(0xFF8B3A62),
    chartBarExpenses = Color(0xFFDF7A58)
)

val MidnightEspressoDarkScheme: ColorScheme = darkColorScheme(
    primary = Color(0xFFF08D65),
    onPrimary = Color(0xFF381406),
    primaryContainer = Color(0xFF7A3519),
    onPrimaryContainer = Color(0xFFFFE4D8),
    secondary = Color(0xFFDFCEC1),
    onSecondary = Color(0xFF2F251F),
    secondaryContainer = Color(0xFF4E4037),
    onSecondaryContainer = Color(0xFFF6EBE2),
    tertiary = Color(0xFFEEBE63),
    onTertiary = Color(0xFF382604),
    tertiaryContainer = Color(0xFF684A14),
    onTertiaryContainer = Color(0xFFFDEBC4),
    background = Color(0xFF28221F),
    onBackground = Color(0xFFFAF3EB),
    surface = Color(0xFF28221F),
    onSurface = Color(0xFFFAF3EB),
    surfaceVariant = Color(0xFF3F3631),
    onSurfaceVariant = Color(0xFFDDD0C4),
    surfaceContainerLowest = Color(0xFF211C19),
    surfaceContainerLow = Color(0xFF322B27),
    surfaceContainer = Color(0xFF3A322E),
    surfaceContainerHigh = Color(0xFF453C37),
    surfaceContainerHighest = Color(0xFF504640),
    outline = Color(0xFF78685E),
    outlineVariant = Color(0xFF52463F),
    error = Color(0xFFF48983),
    onError = Color(0xFF4E110E),
    errorContainer = Color(0xFF752824),
    onErrorContainer = Color(0xFFFEE0DE)
)

val MidnightEspressoSemantic = HustleSemanticColors(
    profitPositive = Color(0xFF69D19D),
    profitContainer = Color(0xFF1F4D37),
    onProfitContainer = Color(0xFFCEF6E0),
    expenseNegative = Color(0xFFF48983),
    expenseContainer = Color(0xFF5B2623),
    onExpenseContainer = Color(0xFFFEE1DF),
    warningAmber = Color(0xFFF4BE5B),
    warningContainer = Color(0xFF573F14),
    onWarningContainer = Color(0xFFFEECC4),
    chartBarSales = Color(0xFF69D19D),
    chartBarExpenses = Color(0xFFF08D65)
)
