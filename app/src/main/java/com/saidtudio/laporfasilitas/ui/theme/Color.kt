package com.saidtudio.laporfasilitas.ui.theme

import androidx.compose.ui.graphics.Color

// Brand palette from the UI/UX planning (section 3.1). Hex values are written only in this file;
// screens read them through MaterialTheme.colorScheme (see Theme.kt).
val BrandPrimary = Color(0xFF167D70)
val BrandPrimaryDark = Color(0xFF105C53)
val BrandPrimaryLight = Color(0xFFD9EEE9)
val BrandAccent = Color(0xFFF2B84B)
val BrandBackground = Color(0xFFF7F9F8)
val BrandSurface = Color(0xFFFFFFFF)
val BrandTextPrimary = Color(0xFF24332F)
val BrandBorder = Color(0xFFE5EBE8)

// Deviations from the planning, made for contrast (WCAG AA, 4.5:1 for small text):
// - secondary text: planning #84918C is 3.1:1 on the background.
// - error: planning #D9534F is 4.0:1 on white, too low for error messages and white button text.
val BrandTextSecondary = Color(0xFF5B6A65)
val BrandError = Color(0xFFC93F3B)

// Derived tones the planning does not list. They fill the Material roles that would otherwise fall
// back to the template's purple-tinted defaults.
val BrandOutline = Color(0xFF7A8883) // input borders: 3.7:1 on white, above the 3:1 UI minimum
val BrandSurfaceContainer = Color(0xFFEEF2F0)
val BrandSurfaceContainerHighest = Color(0xFFDCE4E1)
val BrandErrorContainer = Color(0xFFFBE4E2)
val BrandOnErrorContainer = Color(0xFF8A2A26)
val BrandAccentContainer = Color(0xFFFCEFD2)
