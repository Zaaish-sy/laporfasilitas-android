package com.saidtudio.laporfasilitas.ui.common

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.saidtudio.laporfasilitas.ui.theme.BrandErrorContainer
import com.saidtudio.laporfasilitas.ui.theme.BrandOnErrorContainer
import com.saidtudio.laporfasilitas.ui.theme.BrandPrimaryDark
import com.saidtudio.laporfasilitas.ui.theme.BrandPrimaryLight
import com.saidtudio.laporfasilitas.ui.theme.BrandSurfaceContainer
import com.saidtudio.laporfasilitas.ui.theme.BrandTextSecondary
import com.saidtudio.laporfasilitas.ui.theme.Dimens
import com.saidtudio.laporfasilitas.ui.theme.StatusAmberContainer
import com.saidtudio.laporfasilitas.ui.theme.StatusAmberContent
import com.saidtudio.laporfasilitas.ui.theme.StatusBlueContainer
import com.saidtudio.laporfasilitas.ui.theme.StatusBlueContent
import com.saidtudio.laporfasilitas.ui.theme.StatusGreenContainer
import com.saidtudio.laporfasilitas.ui.theme.StatusGreenContent
import com.saidtudio.laporfasilitas.ui.theme.StatusOrangeContainer
import com.saidtudio.laporfasilitas.ui.theme.StatusOrangeContent

/** How a status looks. The meaning is always in the badge text; the color only supports it. */
enum class StatusTone(val container: Color, val content: Color) {
    Neutral(BrandSurfaceContainer, BrandTextSecondary),
    Pending(StatusAmberContainer, StatusAmberContent),
    Revision(StatusOrangeContainer, StatusOrangeContent),
    Positive(StatusGreenContainer, StatusGreenContent),
    Negative(BrandErrorContainer, BrandOnErrorContainer),
    Published(BrandPrimaryLight, BrandPrimaryDark),
    Info(StatusBlueContainer, StatusBlueContent),
}

@Composable
fun StatusBadge(text: String, tone: StatusTone, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.extraSmall,
        color = tone.container,
        contentColor = tone.content,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.padding(
                horizontal = Dimens.BadgePaddingHorizontal,
                vertical = Dimens.BadgePaddingVertical,
            ),
        )
    }
}
