package com.saidtudio.laporfasilitas.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes

/** Corner radii from the UI/UX planning (section 3.4); the dp values live in [Dimens]. */
val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(Dimens.RadiusBadge),
    small = RoundedCornerShape(Dimens.RadiusSmallButton),
    medium = RoundedCornerShape(Dimens.RadiusInput),
    large = RoundedCornerShape(Dimens.RadiusCard),
    extraLarge = RoundedCornerShape(Dimens.RadiusSheet),
)

/** Material buttons are pill-shaped by default, so the primary button passes this shape itself. */
val PrimaryButtonShape = RoundedCornerShape(Dimens.RadiusPrimaryButton)
