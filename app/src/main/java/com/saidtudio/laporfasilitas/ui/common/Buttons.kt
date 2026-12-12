package com.saidtudio.laporfasilitas.ui.common

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.saidtudio.laporfasilitas.ui.theme.Dimens
import com.saidtudio.laporfasilitas.ui.theme.PrimaryButtonShape

/** The main action of a screen: filled teal, with the primary radius and a 48 dp touch target. */
@Composable
fun PrimaryButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit,
) {
    Button(
        onClick = onClick,
        modifier = modifier.heightIn(min = Dimens.ButtonHeight),
        enabled = enabled,
        shape = PrimaryButtonShape,
        content = content,
    )
}

/** A secondary action: the same shape as [PrimaryButton], outlined in teal instead of filled. */
@Composable
fun SecondaryButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit,
) {
    val borderColor = if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
    OutlinedButton(
        onClick = onClick,
        modifier = modifier.heightIn(min = Dimens.ButtonHeight),
        enabled = enabled,
        shape = PrimaryButtonShape,
        border = BorderStroke(Dimens.ButtonBorderWidth, borderColor),
        content = content,
    )
}
