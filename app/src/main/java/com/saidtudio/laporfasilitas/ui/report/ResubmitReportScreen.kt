package com.saidtudio.laporfasilitas.ui.report

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.saidtudio.laporfasilitas.R
import com.saidtudio.laporfasilitas.data.api.ApiConfig
import com.saidtudio.laporfasilitas.data.api.ApiError
import com.saidtudio.laporfasilitas.data.model.Report
import com.saidtudio.laporfasilitas.ui.common.AppTextField
import com.saidtudio.laporfasilitas.ui.common.CenteredContent
import com.saidtudio.laporfasilitas.ui.common.ErrorText
import com.saidtudio.laporfasilitas.ui.common.LoadingButton
import com.saidtudio.laporfasilitas.ui.common.ScreenHeader
import com.saidtudio.laporfasilitas.ui.common.SecondaryButton
import com.saidtudio.laporfasilitas.ui.common.SectionTitle
import com.saidtudio.laporfasilitas.ui.common.asMessage
import com.saidtudio.laporfasilitas.ui.theme.Dimens

private const val DESCRIPTION_MIN_LINES = 3
private const val NOTE_MIN_LINES = 2

/** Everything the revision form can ask for, so the screen takes one value instead of a dozen lambdas. */
class ResubmitReportActions(
    val onClose: () -> Unit,
    val onReload: () -> Unit,
    val onCategorySelect: (String) -> Unit,
    val onTitleChange: (String) -> Unit,
    val onDescriptionChange: (String) -> Unit,
    val onAddressChange: (String) -> Unit,
    val onNoteChange: (String) -> Unit,
    val onTakePhoto: () -> Unit,
    val onPickPhotos: () -> Unit,
    val onRemovePhoto: (Uri) -> Unit,
    val onSubmit: () -> Unit,
)

@Composable
fun ResubmitReportRoute(
    viewModel: ResubmitReportViewModel,
    onClose: () -> Unit,
    onSubmitted: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) { if (viewModel.claimInitialLoad()) viewModel.load() }
    // Tells the screens behind this one that the report moved, so they load it again.
    LaunchedEffect(state.isSubmitted) { if (state.isSubmitted) onSubmitted() }

    val pickPhotos = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(ApiConfig.MAX_PHOTOS_PER_REPORT),
    ) { uris -> viewModel.addPhotos(uris) }

    // The file the camera app is writing to. Saved, because the app can be recreated while the camera is open.
    var pendingCameraPhoto by rememberSaveable { mutableStateOf<Uri?>(null) }
    val takePhoto = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { saved ->
        val uri = pendingCameraPhoto
        pendingCameraPhoto = null
        if (uri != null) {
            if (saved) viewModel.addPhotos(listOf(uri)) else viewModel.discardCameraPhoto(uri)
        }
    }

    val actions = ResubmitReportActions(
        onClose = onClose,
        onReload = viewModel::load,
        onCategorySelect = viewModel::onCategoryChange,
        onTitleChange = viewModel::onTitleChange,
        onDescriptionChange = viewModel::onDescriptionChange,
        onAddressChange = viewModel::onAddressChange,
        onNoteChange = viewModel::onNoteChange,
        onTakePhoto = {
            val uri = viewModel.newCameraPhoto()
            pendingCameraPhoto = uri
            takePhoto.launch(uri)
        },
        onPickPhotos = {
            pickPhotos.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        },
        onRemovePhoto = viewModel::removePhoto,
        onSubmit = viewModel::submit,
    )
    ResubmitReportScreen(state = state, actions = actions, modifier = modifier)
}

@Composable
fun ResubmitReportScreen(
    state: ResubmitUiState,
    actions: ResubmitReportActions,
    modifier: Modifier = Modifier,
) {
    val report = state.report
    val loadError = state.loadError
    Column(modifier = modifier.fillMaxSize()) {
        ScreenHeader(title = stringResource(R.string.resubmit_title)) {
            TextButton(onClick = actions.onClose) { Text(stringResource(R.string.action_close)) }
        }
        when {
            state.isLoading -> CenteredContent { CircularProgressIndicator() }
            loadError != null -> CenteredContent {
                Text(text = loadError.asMessage(), color = MaterialTheme.colorScheme.error)
                SecondaryButton(onClick = actions.onReload) { Text(stringResource(R.string.action_retry)) }
            }
            state.isSubmitted -> CenteredContent {
                Text(text = stringResource(R.string.resubmit_success_title), style = MaterialTheme.typography.titleLarge)
                Text(text = stringResource(R.string.resubmit_success_message))
                TextButton(onClick = actions.onClose) { Text(stringResource(R.string.action_back_to_report)) }
            }
            report != null && !state.canResubmit -> CenteredContent {
                Text(text = stringResource(R.string.resubmit_not_available))
                TextButton(onClick = actions.onClose) { Text(stringResource(R.string.action_back_to_report)) }
            }
            report != null -> ResubmitForm(report = report, state = state, actions = actions)
        }
    }
}

@Composable
private fun ResubmitForm(report: Report, state: ResubmitUiState, actions: ResubmitReportActions) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(Dimens.ScreenPadding),
        verticalArrangement = Arrangement.spacedBy(Dimens.SectionSpacing),
    ) {
        RevisionNote(state.revisionNote)
        CategorySection(report, state, actions)

        Column(verticalArrangement = Arrangement.spacedBy(Dimens.FieldSpacing)) {
            AppTextField(
                value = state.title,
                onValueChange = actions.onTitleChange,
                label = stringResource(R.string.label_title),
                modifier = Modifier.fillMaxWidth(),
                enabled = !state.isSubmitting,
                errorText = state.fieldErrors[ResubmitField.TITLE]?.message(),
                capitalization = KeyboardCapitalization.Sentences,
            )
            AppTextField(
                value = state.description,
                onValueChange = actions.onDescriptionChange,
                label = stringResource(R.string.label_description),
                modifier = Modifier.fillMaxWidth(),
                enabled = !state.isSubmitting,
                errorText = state.fieldErrors[ResubmitField.DESCRIPTION]?.message(),
                capitalization = KeyboardCapitalization.Sentences,
                singleLine = false,
                minLines = DESCRIPTION_MIN_LINES,
                imeAction = ImeAction.Default,
            )
        }

        PhotoSection(report, state, actions)

        Column(verticalArrangement = Arrangement.spacedBy(Dimens.FieldSpacing)) {
            SectionTitle(stringResource(R.string.create_location))
            Text(text = stringResource(R.string.resubmit_location_unchanged))
            AppTextField(
                value = state.address,
                onValueChange = actions.onAddressChange,
                label = stringResource(R.string.label_address),
                modifier = Modifier.fillMaxWidth(),
                enabled = !state.isSubmitting,
                errorText = state.fieldErrors[ResubmitField.ADDRESS]?.message(),
                capitalization = KeyboardCapitalization.Sentences,
            )
        }

        AppTextField(
            value = state.note,
            onValueChange = actions.onNoteChange,
            label = stringResource(R.string.label_resubmit_note),
            modifier = Modifier.fillMaxWidth(),
            enabled = !state.isSubmitting,
            errorText = state.fieldErrors[ResubmitField.NOTE]?.message(),
            capitalization = KeyboardCapitalization.Sentences,
            singleLine = false,
            minLines = NOTE_MIN_LINES,
            imeAction = ImeAction.Default,
        )

        SubmitError(state.error, actions)
        LoadingButton(
            text = stringResource(R.string.action_resubmit),
            isLoading = state.isSubmitting,
            onClick = actions.onSubmit,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun RevisionNote(note: String?) {
    Column(verticalArrangement = Arrangement.spacedBy(Dimens.TextSpacing)) {
        SectionTitle(stringResource(R.string.resubmit_admin_note))
        Text(text = note ?: stringResource(R.string.resubmit_admin_note_missing))
        Text(
            text = stringResource(R.string.resubmit_intro),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun CategorySection(report: Report, state: ResubmitUiState, actions: ResubmitReportActions) {
    Column(verticalArrangement = Arrangement.spacedBy(Dimens.TextSpacing)) {
        SectionTitle(stringResource(R.string.create_category))
        if (state.categories.isEmpty()) {
            // The list could not be loaded: the category stays as it is.
            Text(text = report.category?.name.orEmpty())
        } else {
            state.categories.forEach { category ->
                CategoryOption(
                    category = category,
                    selected = category.id == state.categoryId,
                    enabled = !state.isSubmitting,
                    onSelect = { actions.onCategorySelect(category.id) },
                )
            }
        }
    }
}

@Composable
private fun PhotoSection(report: Report, state: ResubmitUiState, actions: ResubmitReportActions) {
    Column(verticalArrangement = Arrangement.spacedBy(Dimens.FieldSpacing)) {
        SectionTitle(
            stringResource(
                R.string.create_photos,
                state.existingPhotoCount + state.newPhotos.size,
                ApiConfig.MAX_PHOTOS_PER_REPORT,
            ),
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(Dimens.FieldSpacing)) {
            items(items = report.images.sortedBy { it.displayOrder }, key = { it.id }) { image ->
                AsyncImage(
                    model = image.url,
                    contentDescription = stringResource(R.string.report_thumbnail_description, report.title),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(Dimens.PhotoThumbnail)
                        .clip(MaterialTheme.shapes.medium),
                )
            }
        }
        Text(
            text = stringResource(R.string.resubmit_existing_photos_note),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        if (state.newPhotos.isNotEmpty()) {
            SectionTitle(stringResource(R.string.resubmit_new_photos))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(Dimens.FieldSpacing)) {
                itemsIndexed(items = state.newPhotos, key = { _, uri -> uri.toString() }) { index, uri ->
                    NewPhotoThumbnail(
                        uri = uri,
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
        state.fieldErrors[ResubmitField.PHOTOS]?.let { ErrorText(it.message()) }
    }
}

/** An added photo. Unlike the create form, none of these is the primary photo: that one stays as it is. */
@Composable
private fun NewPhotoThumbnail(uri: Uri, index: Int, enabled: Boolean, onRemove: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        AsyncImage(
            model = uri,
            contentDescription = stringResource(R.string.photo_content_description, index + 1),
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(Dimens.PhotoThumbnail)
                .clip(MaterialTheme.shapes.medium),
        )
        TextButton(onClick = onRemove, enabled = enabled) { Text(stringResource(R.string.action_remove_photo)) }
    }
}

/** A conflict means someone changed the report meanwhile, so the way out is to load it again. */
@Composable
private fun SubmitError(error: ApiError?, actions: ResubmitReportActions) {
    when (error) {
        null -> Unit
        is ApiError.Conflict -> {
            ErrorText(stringResource(R.string.resubmit_conflict))
            SecondaryButton(onClick = actions.onReload) { Text(stringResource(R.string.action_reload)) }
        }
        else -> ErrorText(error.asMessage())
    }
}

@Composable
private fun ResubmitError.message(): String = when (this) {
    ResubmitError.TITLE_REQUIRED -> stringResource(R.string.field_title_required)
    ResubmitError.TITLE_TOO_LONG -> stringResource(R.string.field_title_too_long, ReportRules.MAX_TITLE_LENGTH)
    ResubmitError.DESCRIPTION_REQUIRED -> stringResource(R.string.field_description_required)
    ResubmitError.DESCRIPTION_TOO_LONG ->
        stringResource(R.string.field_description_too_long, ReportRules.MAX_DESCRIPTION_LENGTH)
    ResubmitError.ADDRESS_TOO_LONG -> stringResource(R.string.field_address_too_long, ReportRules.MAX_ADDRESS_LENGTH)
    ResubmitError.NOTE_TOO_LONG -> stringResource(R.string.field_note_too_long, ResubmitRules.MAX_NOTE_LENGTH)
    ResubmitError.TOO_MANY_PHOTOS -> stringResource(R.string.field_too_many_photos, ApiConfig.MAX_PHOTOS_PER_REPORT)
}
