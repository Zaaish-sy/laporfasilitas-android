package com.saidtudio.laporfasilitas.ui.report

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import coil3.compose.AsyncImage
import com.saidtudio.laporfasilitas.R
import com.saidtudio.laporfasilitas.data.api.ApiConfig
import com.saidtudio.laporfasilitas.data.model.Category
import com.saidtudio.laporfasilitas.ui.common.AppTextField
import com.saidtudio.laporfasilitas.ui.common.ErrorText
import com.saidtudio.laporfasilitas.ui.common.LoadingButton
import com.saidtudio.laporfasilitas.ui.common.SecondaryButton
import com.saidtudio.laporfasilitas.ui.common.SectionTitle
import com.saidtudio.laporfasilitas.ui.common.asMessage
import com.saidtudio.laporfasilitas.ui.theme.Dimens

private const val DESCRIPTION_MIN_LINES = 3

/** The filled-in form: category, text, photos, position, address, and the send button. */
@Composable
internal fun ReportForm(state: CreateReportUiState, actions: CreateReportActions) {
    CategorySection(state, actions)

    Column(verticalArrangement = Arrangement.spacedBy(Dimens.FieldSpacing)) {
        AppTextField(
            value = state.title,
            onValueChange = actions.onTitleChange,
            label = stringResource(R.string.label_title),
            modifier = Modifier.fillMaxWidth(),
            enabled = !state.isSubmitting,
            errorText = state.fieldErrors[CreateField.TITLE]?.message(),
            capitalization = KeyboardCapitalization.Sentences,
        )
        AppTextField(
            value = state.description,
            onValueChange = actions.onDescriptionChange,
            label = stringResource(R.string.label_description),
            modifier = Modifier.fillMaxWidth(),
            enabled = !state.isSubmitting,
            errorText = state.fieldErrors[CreateField.DESCRIPTION]?.message(),
            capitalization = KeyboardCapitalization.Sentences,
            singleLine = false,
            minLines = DESCRIPTION_MIN_LINES,
            imeAction = ImeAction.Default,
        )
    }

    PhotoSection(state, actions)
    LocationSection(state, actions)

    AppTextField(
        value = state.address,
        onValueChange = actions.onAddressChange,
        label = stringResource(R.string.label_address),
        modifier = Modifier.fillMaxWidth(),
        enabled = !state.isSubmitting,
        errorText = state.fieldErrors[CreateField.ADDRESS]?.message(),
        capitalization = KeyboardCapitalization.Sentences,
    )

    state.error?.let { ErrorText(it.asMessage()) }
    LoadingButton(
        text = stringResource(R.string.action_submit_report),
        isLoading = state.isSubmitting,
        onClick = actions.onSubmit,
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun CategorySection(state: CreateReportUiState, actions: CreateReportActions) {
    val categoriesError = state.categoriesError
    Column(verticalArrangement = Arrangement.spacedBy(Dimens.TextSpacing)) {
        SectionTitle(stringResource(R.string.create_category))
        when {
            state.isLoadingCategories -> CircularProgressIndicator()
            categoriesError != null -> {
                ErrorText(categoriesError.asMessage())
                SecondaryButton(onClick = actions.onRetryCategories) { Text(stringResource(R.string.action_retry)) }
            }
            else -> state.categories.forEach { category ->
                CategoryOption(
                    category = category,
                    selected = category.id == state.categoryId,
                    enabled = !state.isSubmitting,
                    onSelect = { actions.onCategorySelect(category.id) },
                )
            }
        }
        state.fieldErrors[CreateField.CATEGORY]?.let { ErrorText(it.message()) }
    }
}

@Composable
internal fun CategoryOption(category: Category, selected: Boolean, enabled: Boolean, onSelect: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .selectable(selected = selected, enabled = enabled, role = Role.RadioButton, onClick = onSelect),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = selected, onClick = null, enabled = enabled)
        Text(text = category.name, modifier = Modifier.padding(start = Dimens.FieldSpacing))
    }
}

@Composable
private fun PhotoSection(state: CreateReportUiState, actions: CreateReportActions) {
    Column(verticalArrangement = Arrangement.spacedBy(Dimens.FieldSpacing)) {
        SectionTitle(
            stringResource(R.string.create_photos, state.photos.size, ApiConfig.MAX_PHOTOS_PER_REPORT),
        )
        if (state.photos.isNotEmpty()) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(Dimens.FieldSpacing)) {
                itemsIndexed(items = state.photos, key = { _, uri -> uri.toString() }) { index, uri ->
                    PhotoThumbnail(
                        model = uri,
                        index = index,
                        enabled = !state.isSubmitting,
                        onRemove = { actions.onRemovePhoto(uri) },
                    )
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(Dimens.FieldSpacing)) {
            SecondaryButton(onClick = actions.onTakePhoto, enabled = state.canAddPhoto) {
                Text(stringResource(R.string.action_take_photo))
            }
            SecondaryButton(onClick = actions.onPickPhotos, enabled = state.canAddPhoto) {
                Text(stringResource(R.string.action_pick_photo))
            }
        }
        if (state.photoNotice == PhotoNotice.LIMIT_REACHED) {
            Text(
                text = stringResource(R.string.create_photo_limit_notice, ApiConfig.MAX_PHOTOS_PER_REPORT),
                style = MaterialTheme.typography.bodySmall,
            )
        }
        state.fieldErrors[CreateField.PHOTOS]?.let { ErrorText(it.message()) }
    }
}

@Composable
private fun PhotoThumbnail(model: Any, index: Int, enabled: Boolean, onRemove: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        AsyncImage(
            model = model,
            contentDescription = stringResource(R.string.photo_content_description, index + 1),
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(Dimens.PhotoThumbnail)
                .clip(MaterialTheme.shapes.medium),
        )
        if (index == 0) {
            Text(text = stringResource(R.string.photo_primary), style = MaterialTheme.typography.labelSmall)
        }
        TextButton(onClick = onRemove, enabled = enabled) { Text(stringResource(R.string.action_remove_photo)) }
    }
}

@Composable
private fun LocationSection(state: CreateReportUiState, actions: CreateReportActions) {
    Column(verticalArrangement = Arrangement.spacedBy(Dimens.TextSpacing)) {
        SectionTitle(stringResource(R.string.create_location))
        when (val location = state.location) {
            LocationState.Loading -> Row(
                horizontalArrangement = Arrangement.spacedBy(Dimens.FieldSpacing),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(Dimens.ProgressSize),
                    strokeWidth = Dimens.ProgressStroke,
                )
                Text(stringResource(R.string.location_loading))
            }
            is LocationState.Found -> {
                Text(
                    stringResource(
                        R.string.location_found,
                        location.coordinates.latitude,
                        location.coordinates.longitude,
                    ),
                )
                TextButton(onClick = actions.onRetryLocation, enabled = !state.isSubmitting) {
                    Text(stringResource(R.string.action_retry_location))
                }
            }
            LocationState.Unavailable -> {
                Text(stringResource(R.string.location_unavailable))
                SecondaryButton(onClick = actions.onRetryLocation) { Text(stringResource(R.string.action_retry_location)) }
            }
            LocationState.PermissionDenied -> {
                Text(stringResource(R.string.location_permission_denied))
                SecondaryButton(onClick = actions.onAllowLocation) { Text(stringResource(R.string.action_allow_location)) }
            }
        }
        state.fieldErrors[CreateField.LOCATION]?.let { ErrorText(it.message()) }
    }
}

@Composable
private fun CreateError.message(): String = when (this) {
    CreateError.CATEGORY_REQUIRED -> stringResource(R.string.field_category_required)
    CreateError.TITLE_REQUIRED -> stringResource(R.string.field_title_required)
    CreateError.TITLE_TOO_LONG -> stringResource(R.string.field_title_too_long, ReportRules.MAX_TITLE_LENGTH)
    CreateError.DESCRIPTION_REQUIRED -> stringResource(R.string.field_description_required)
    CreateError.DESCRIPTION_TOO_LONG ->
        stringResource(R.string.field_description_too_long, ReportRules.MAX_DESCRIPTION_LENGTH)
    CreateError.ADDRESS_TOO_LONG -> stringResource(R.string.field_address_too_long, ReportRules.MAX_ADDRESS_LENGTH)
    CreateError.PHOTO_REQUIRED -> stringResource(R.string.field_photo_required)
    CreateError.LOCATION_REQUIRED -> stringResource(R.string.field_location_required)
}
