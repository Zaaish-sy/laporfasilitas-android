package com.saidtudio.laporfasilitas.ui.report

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import coil3.compose.AsyncImage
import com.saidtudio.laporfasilitas.R
import com.saidtudio.laporfasilitas.ui.common.CenteredContent
import com.saidtudio.laporfasilitas.ui.common.InfoCard
import com.saidtudio.laporfasilitas.ui.common.PrimaryButton
import com.saidtudio.laporfasilitas.ui.common.SecondaryButton
import com.saidtudio.laporfasilitas.ui.theme.Dimens

/*
 * The pieces the create form and the revision form share, so the two screens look and behave alike.
 */

/** The scrolling body of a form, with the send button fixed below it so it never scrolls out of reach. */
@Composable
internal fun FormLayout(
    modifier: Modifier = Modifier,
    bottomBar: @Composable ColumnScope.() -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(modifier = modifier.imePadding()) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Dimens.ScreenPadding, vertical = Dimens.FieldSpacing),
            verticalArrangement = Arrangement.spacedBy(Dimens.CardPadding),
            content = content,
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(Dimens.ScreenPadding),
            verticalArrangement = Arrangement.spacedBy(Dimens.FieldSpacing),
            content = bottomBar,
        )
    }
}

/** A titled card that groups the fields of one part of a form. */
@Composable
internal fun FormSection(title: String, content: @Composable ColumnScope.() -> Unit) {
    InfoCard {
        Text(text = title, style = MaterialTheme.typography.titleMedium)
        content()
    }
}

/** The two ways to add a photo, side by side and of equal width. */
@Composable
internal fun PhotoActionRow(canAdd: Boolean, onTakePhoto: () -> Unit, onPickPhotos: () -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(Dimens.FieldSpacing)) {
        SecondaryButton(onClick = onTakePhoto, enabled = canAdd, modifier = Modifier.weight(1f)) {
            Text(stringResource(R.string.action_take_photo))
        }
        SecondaryButton(onClick = onPickPhotos, enabled = canAdd, modifier = Modifier.weight(1f)) {
            Text(stringResource(R.string.action_pick_photo))
        }
    }
}

/** A photo the user added, with a button to take it back out. */
@Composable
internal fun PhotoThumbnail(
    model: Any,
    description: String,
    enabled: Boolean,
    onRemove: () -> Unit,
    label: String? = null,
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        AsyncImage(
            model = model,
            contentDescription = description,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(Dimens.PhotoThumbnail)
                .clip(MaterialTheme.shapes.medium),
        )
        if (label != null) {
            Text(text = label, style = MaterialTheme.typography.labelSmall)
        }
        TextButton(onClick = onRemove, enabled = enabled) { Text(stringResource(R.string.action_remove_photo)) }
    }
}

/** What the screen shows once a form was sent. */
@Composable
internal fun SuccessContent(title: String, message: String, buttonText: String, onClick: () -> Unit) {
    CenteredContent {
        Icon(
            imageVector = Icons.Filled.CheckCircle,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(Dimens.SuccessIconSize),
        )
        Text(text = title, style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        PrimaryButton(onClick = onClick) { Text(buttonText) }
    }
}
