package com.saidtudio.laporfasilitas.ui.report

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.saidtudio.laporfasilitas.R
import com.saidtudio.laporfasilitas.data.location.LocationConfig
import com.saidtudio.laporfasilitas.data.model.Report
import com.saidtudio.laporfasilitas.ui.common.LOCATION_PERMISSIONS
import com.saidtudio.laporfasilitas.ui.common.asMessage
import com.saidtudio.laporfasilitas.ui.common.hasLocationPermission
import com.saidtudio.laporfasilitas.ui.theme.Dimens

@Composable
fun ReportListRoute(
    viewModel: ReportListViewModel,
    onLogout: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val state by viewModel.state.collectAsStateWithLifecycle()

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { grants -> viewModel.load(locationGranted = grants.values.any { it }) }

    LaunchedEffect(Unit) {
        if (!viewModel.claimInitialLoad()) return@LaunchedEffect
        if (context.hasLocationPermission()) {
            viewModel.load(locationGranted = true)
        } else {
            permissionLauncher.launch(LOCATION_PERMISSIONS)
        }
    }

    ReportListScreen(
        state = state,
        onRefresh = { viewModel.load(locationGranted = context.hasLocationPermission()) },
        onAllowLocation = { permissionLauncher.launch(LOCATION_PERMISSIONS) },
        onLogout = onLogout,
        modifier = modifier,
    )
}

@Composable
fun ReportListScreen(
    state: ReportListUiState,
    onRefresh: () -> Unit,
    onAllowLocation: () -> Unit,
    onLogout: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val error = state.error
    Column(modifier = modifier.fillMaxSize()) {
        Header(isLoading = state.isLoading, onRefresh = onRefresh, onLogout = onLogout)
        when {
            state.isLoading -> CenteredContent { CircularProgressIndicator() }
            error != null -> CenteredContent {
                Text(text = error.asMessage(), color = MaterialTheme.colorScheme.error)
                OutlinedButton(onClick = onRefresh) { Text(stringResource(R.string.action_retry)) }
            }
            else -> ReportList(state = state, onAllowLocation = onAllowLocation)
        }
    }
}

@Composable
private fun Header(isLoading: Boolean, onRefresh: () -> Unit, onLogout: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Dimens.ScreenPadding),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(R.string.reports_title),
            style = MaterialTheme.typography.headlineSmall,
            modifier = Modifier.weight(1f),
        )
        TextButton(onClick = onRefresh, enabled = !isLoading) { Text(stringResource(R.string.action_refresh)) }
        TextButton(onClick = onLogout) { Text(stringResource(R.string.action_logout)) }
    }
}

@Composable
private fun CenteredContent(content: @Composable () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(Dimens.ScreenPadding),
        verticalArrangement = Arrangement.spacedBy(Dimens.FieldSpacing, alignment = Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        content()
    }
}

@Composable
private fun ReportList(state: ReportListUiState, onAllowLocation: () -> Unit) {
    val fallback = state.fallback
    LazyColumn(
        contentPadding = PaddingValues(Dimens.ScreenPadding),
        verticalArrangement = Arrangement.spacedBy(Dimens.FieldSpacing),
    ) {
        if (fallback != null) {
            item { FallbackBanner(reason = fallback, onAllowLocation = onAllowLocation) }
        }
        if (state.reports.isEmpty()) {
            item { Text(text = stringResource(R.string.reports_empty)) }
        } else {
            items(items = state.reports, key = { it.id }) { report -> ReportCard(report) }
        }
    }
}

@Composable
private fun FallbackBanner(reason: FallbackReason, onAllowLocation: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
    ) {
        Column(
            modifier = Modifier.padding(Dimens.CardPadding),
            verticalArrangement = Arrangement.spacedBy(Dimens.TextSpacing),
        ) {
            Text(text = reason.message(), style = MaterialTheme.typography.bodyMedium)
            if (reason == FallbackReason.PERMISSION_DENIED) {
                TextButton(onClick = onAllowLocation) { Text(stringResource(R.string.action_allow_location)) }
            }
        }
    }
}

@Composable
private fun FallbackReason.message(): String = when (this) {
    FallbackReason.PERMISSION_DENIED -> stringResource(R.string.reports_fallback_permission)
    FallbackReason.LOCATION_UNAVAILABLE -> stringResource(R.string.reports_fallback_location)
    FallbackReason.NOTHING_NEARBY -> stringResource(
        R.string.reports_fallback_nothing_nearby,
        LocationConfig.NEARBY_RADIUS_METERS / LocationConfig.METERS_PER_KILOMETER,
    )
}

@Composable
private fun ReportCard(report: Report) {
    val distance = report.distanceM
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(Dimens.CardPadding),
            verticalArrangement = Arrangement.spacedBy(Dimens.TextSpacing),
        ) {
            Text(text = report.title, style = MaterialTheme.typography.titleMedium)
            report.category?.let { category ->
                Text(
                    text = category.name,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(Dimens.FieldSpacing)) {
                Text(text = resolutionStatusLabel(report.resolutionStatus), style = MaterialTheme.typography.labelLarge)
                if (distance != null) {
                    Text(text = formatDistance(distance), style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}
