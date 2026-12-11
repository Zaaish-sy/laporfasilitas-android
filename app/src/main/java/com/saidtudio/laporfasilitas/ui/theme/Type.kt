package com.saidtudio.laporfasilitas.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

// The planning asks for Inter. Until its font files are added to res/font, the system font is
// used; switching later means changing this one line.
private val AppFontFamily = FontFamily.Default

private fun style(sizeSp: Int, lineHeightSp: Int, weight: FontWeight) = TextStyle(
    fontFamily = AppFontFamily,
    fontWeight = weight,
    fontSize = sizeSp.sp,
    lineHeight = lineHeightSp.sp,
    letterSpacing = 0.sp,
)

private val Material = Typography()

/** Type scale from the UI/UX planning (section 3.2). */
val AppTypography = Material.copy(
    displaySmall = style(30, 38, FontWeight.Bold),
    headlineLarge = style(26, 34, FontWeight.Bold),
    headlineMedium = style(22, 30, FontWeight.SemiBold),
    titleLarge = style(20, 28, FontWeight.SemiBold),
    titleMedium = style(16, 24, FontWeight.SemiBold),
    bodyLarge = style(16, 24, FontWeight.Normal),
    bodyMedium = style(14, 20, FontWeight.Normal),
    bodySmall = style(12, 16, FontWeight.Normal),
    labelLarge = style(14, 20, FontWeight.Medium),
    labelSmall = style(11, 16, FontWeight.Medium),
    // Not in the planning: keep Material's size and weight, but use the app font.
    displayLarge = Material.displayLarge.copy(fontFamily = AppFontFamily),
    displayMedium = Material.displayMedium.copy(fontFamily = AppFontFamily),
    headlineSmall = Material.headlineSmall.copy(fontFamily = AppFontFamily),
    titleSmall = Material.titleSmall.copy(fontFamily = AppFontFamily),
    labelMedium = Material.labelMedium.copy(fontFamily = AppFontFamily),
)
