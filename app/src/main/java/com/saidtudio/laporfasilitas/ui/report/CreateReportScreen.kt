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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.saidtudio.laporfasilitas.R
import com.saidtudio.laporfasilitas.data.api.ApiConfig
import com.saidtudio.laporfasilitas.ui.common.rememberLocationAccess
import com.saidtudio.laporfasilitas.ui.theme.Dimens

/** Everything the form can ask for, so the screen takes one value instead of a dozen lambdas. */
class CreateReportActions(
    val onClose: () -> Unit,
    val onCategorySelect: (String) -> Unit,
    val onRetryCategories: () -> Unit,
    val onTitleChange: (String) -> Unit,
    val onDescriptionChange: (String) -> Unit,
    val onAddressChange: (String) -> Unit,
    val onTakePhoto: () -> Unit,
    val onPickPhotos: () -> Unit,
    val onRemovePhoto: (Uri) -> Unit,
    val onRetryLocation: () -> Unit,
    val onAllowLocation: () -> Unit,
    val onSubmit: () -> Unit,
)

@Composable
fun CreateReportRoute(
    viewModel: CreateReportViewModel,
    onClose: () -> Unit,
    onSubmitted: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(state.isSubmitted) { if (state.isSubmitted) onSubmitted() }
    val locationAccess = rememberLocationAccess { granted -> viewModel.resolveLocation(granted) }

    LaunchedEffect(Unit) {
        if (!viewModel.claimInitialLoad()) return@LaunchedEffect
        viewModel.loadCategories()
        if (locationAccess.isGranted) viewModel.resolveLocation(permissionGranted = true) else locationAccess.request()
    }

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

    val actions = CreateReportActions(
        onClose = onClose,
        onCategorySelect = viewModel::onCategoryChange,
        onRetryCategories = viewModel::loadCategories,
        onTitleChange = viewModel::onTitleChange,
        onDescriptionChange = viewModel::onDescriptionChange,
        onAddressChange = viewModel::onAddressChange,
        onTakePhoto = {
            val uri = viewModel.newCameraPhoto()
            pendingCameraPhoto = uri
            takePhoto.launch(uri)
        },
        onPickPhotos = {
            pickPhotos.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        },
        onRemovePhoto = viewModel::removePhoto,
        onRetryLocation = { viewModel.resolveLocation(locationAccess.isGranted) },
        onAllowLocation = locationAccess::request,
        onSubmit = viewModel::submit,
    )
    CreateReportScreen(state = state, actions = actions, modifier = modifier)
}

@Composable
fun CreateReportScreen(
    state: CreateReportUiState,
    actions: CreateReportActions,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(Dimens.ScreenPadding),
        verticalArrangement = Arrangement.spacedBy(Dimens.SectionSpacing),
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(R.string.create_title),
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.weight(1f),
            )
            TextButton(onClick = actions.onClose) { Text(stringResource(R.string.action_close)) }
        }
        if (state.isSubmitted) SubmittedContent(onClose = actions.onClose) else ReportForm(state, actions)
    }
}

@Composable
private fun SubmittedContent(onClose: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(Dimens.FieldSpacing)) {
        Text(text = stringResource(R.string.create_success_title), style = MaterialTheme.typography.titleLarge)
        Text(text = stringResource(R.string.create_success_message))
        TextButton(onClick = onClose) { Text(stringResource(R.string.action_back_to_list)) }
    }
}
