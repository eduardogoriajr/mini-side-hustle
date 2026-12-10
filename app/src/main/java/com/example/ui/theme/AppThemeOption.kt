package com.example.ui.theme

import androidx.compose.ui.graphics.Color

enum class AppThemeOption(
    val id: String,
    val displayName: String,
    val subtitle: String,
    val isDark: Boolean,
    val previewBackground: Color,
    val previewPrimary: Color,
    val previewAccent: Color
) {
    WARM_CREAM(
        id = "warm_cream",
        displayName = "Warm Cream",
        subtitle = "Soft bakery cream & terracotta",
        isDark = false,
        previewBackground = Color(0xFFFAF6EE),
        previewPrimary = Color(0xFFC4552A),
        previewAccent = Color(0xFF2E7D5B)
    ),
    MATCHA_SAGE(
        id = "matcha_sage",
        displayName = "Matcha Oat",
        subtitle = "Calm sage mist & pine green",
        isDark = false,
        previewBackground = Color(0xFFF3F6F0),
        previewPrimary = Color(0xFF2D6A4F),
        previewAccent = Color(0xFFD48C29)
    ),
    BERRY_LATTE(
        id = "berry_latte",
        displayName = "Berry Latte",
        subtitle = "Warm oat blush & berry plum",
        isDark = false,
        previewBackground = Color(0xFFFBF3F5),
        previewPrimary = Color(0xFF8B3A62),
        previewAccent = Color(0xFFDF7A58)
    ),
    MIDNIGHT_ESPRESSO(
        id = "midnight_espresso",
        displayName = "Midnight Espresso",
        subtitle = "Soft dark roast & warm coral",
        isDark = true,
        previewBackground = Color(0xFF28221F),
        previewPrimary = Color(0xFFF08D65),
        previewAccent = Color(0xFF69D19D)
    );

    companion object {
        fun fromId(id: String?): AppThemeOption {
            return entries.firstOrNull { it.id == id } ?: WARM_CREAM
        }
    }
}
