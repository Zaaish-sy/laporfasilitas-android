package com.saidtudio.laporfasilitas.ui.map

import android.content.res.Configuration
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.saidtudio.laporfasilitas.R
import com.saidtudio.laporfasilitas.data.model.Report
import com.saidtudio.laporfasilitas.ui.common.PrimaryButton
import com.saidtudio.laporfasilitas.ui.common.ScreenHeader
import com.saidtudio.laporfasilitas.ui.common.SecondaryButton
import com.saidtudio.laporfasilitas.ui.common.asMessage
import com.saidtudio.laporfasilitas.ui.common.rememberLocationAccess
import com.saidtudio.laporfasilitas.ui.report.ReportThumbnail
import com.saidtudio.laporfasilitas.ui.report.resolutionStatusLabel
import com.saidtudio.laporfasilitas.ui.theme.Dimens

/** Wide enough to read on a phone held upright, narrow enough to leave the map visible when it is turned. */
private val SummaryMaxWidth = 420.dp

@Composable
fun MapRoute(
    viewModel: MapViewModel,
    onOpenReport: (String) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val locationAccess = rememberLocationAccess { granted -> viewModel.load(locationGranted = granted) }

    // The reports are shown with or without the permission; it only adds the user's own dot.
    LaunchedEffect(Unit) {
        if (viewModel.claimInitialLoad()) viewModel.load(locationGranted = locationAccess.isGranted)
    }

    MapScreen(
        state = state,
        canAllowLocation = !locationAccess.isGranted,
        onRefresh = { viewModel.load(locationGranted = locationAccess.isGranted) },
        onAllowLocation = locationAccess::request,
        onSelectCategory = viewModel::selectCategory,
        onSelectStatus = viewModel::selectStatus,
        onSelectReport = viewModel::select,
        onClearSelection = viewModel::clearSelection,
        onOpenReport = onOpenReport,
        onClose = onClose,
        modifier = modifier,
    )
}

@Composable
fun MapScreen(
    state: MapUiState,
    canAllowLocation: Boolean,
    onRefresh: () -> Unit,
    onAllowLocation: () -> Unit,
    onSelectCategory: (String?) -> Unit,
    onSelectStatus: (String?) -> Unit,
    onSelectReport: (String) -> Unit,
    onClearSelection: () -> Unit,
    onOpenReport: (String) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val palette = MapPalette(
        marker = colors.primary.toArgb(),
        selected = colors.tertiary.toArgb(),
        user = MapConfig.USER_DOT_COLOR,
        outline = colors.surface.toArgb(),
    )
    val error = state.error
    val selected = state.selected
    val landscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE

    Column(modifier = modifier.fillMaxSize()) {
        ScreenHeader(title = stringResource(R.string.map_title)) {
            TextButton(onClick = onRefresh, enabled = !state.isLoading) { Text(stringResource(R.string.action_refresh)) }
            TextButton(onClick = onClose) { Text(stringResource(R.string.action_close)) }
        }
        if (landscape) {
            // Turned sideways there is little height left, so both filters share one row.
            AllFilters(state = state, onSelectCategory = onSelectCategory, onSelectStatus = onSelectStatus)
        } else {
            CategoryFilters(state = state, onSelect = onSelectCategory)
            StatusFilters(state = state, onSelect = onSelectStatus)
        }
        if (canAllowLocation) {
            TextButton(
                onClick = onAllowLocation,
                modifier = Modifier.padding(horizontal = Dimens.CardPadding),
            ) { Text(stringResource(R.string.action_allow_location)) }
        }
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            ReportMap(
                reports = state.visible,
                selected = selected,
                userLocation = state.userLocation,
                palette = palette,
                onMarkerTap = onSelectReport,
                onEmptyTap = onClearSelection,
                modifier = Modifier.fillMaxSize(),
            )
            Attribution(modifier = Modifier.align(Alignment.TopStart))
            when {
                state.isLoading -> CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                error != null -> ErrorCard(
                    message = error.asMessage(),
                    onRetry = onRefresh,
                    modifier = Modifier.align(Alignment.Center),
                )
                state.visible.isEmpty() -> Surface(
                    modifier = Modifier.align(Alignment.Center).padding(Dimens.ScreenPadding),
                    color = MaterialTheme.colorScheme.surface,
                    shape = MaterialTheme.shapes.medium,
                ) {
                    Text(
                        text = stringResource(R.string.map_no_matching_reports),
                        modifier = Modifier.padding(Dimens.CardPadding),
                    )
                }
            }
            if (selected != null) {
                SummaryCard(
                    report = selected,
                    onOpen = { onOpenReport(selected.id) },
                    onDismiss = onClearSelection,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(Dimens.FieldSpacing)
                        .widthIn(max = SummaryMaxWidth),
                )
            }
        }
    }
}

@Composable
private fun AllFilters(state: MapUiState, onSelectCategory: (String?) -> Unit, onSelectStatus: (String?) -> Unit) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = Dimens.ScreenPadding),
        horizontalArrangement = Arrangement.spacedBy(Dimens.TextSpacing * 2),
    ) {
        item(key = "category-all") {
            FilterChip(
                selected = state.categoryId == null,
                onClick = { onSelectCategory(null) },
                label = { Text(stringResource(R.string.map_filter_all_categories)) },
            )
        }
        items(items = state.categories, key = { "category-${it.id}" }) { category ->
            FilterChip(
                selected = state.categoryId == category.id,
                onClick = { onSelectCategory(category.id) },
                label = { Text(category.name) },
            )
        }
        item(key = "status-all") {
            FilterChip(
                selected = state.resolutionStatus == null,
                onClick = { onSelectStatus(null) },
                label = { Text(stringResource(R.string.map_filter_all_statuses)) },
            )
        }
        items(items = state.statuses, key = { "status-$it" }) { status ->
            FilterChip(
                selected = state.resolutionStatus == status,
                onClick = { onSelectStatus(status) },
                label = { Text(resolutionStatusLabel(status)) },
            )
        }
    }
}

@Composable
private fun CategoryFilters(state: MapUiState, onSelect: (String?) -> Unit) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = Dimens.ScreenPadding),
        horizontalArrangement = Arrangement.spacedBy(Dimens.TextSpacing * 2),
    ) {
        item {
            FilterChip(
                selected = state.categoryId == null,
                onClick = { onSelect(null) },
                label = { Text(stringResource(R.string.map_filter_all_categories)) },
            )
        }
        items(items = state.categories, key = { it.id }) { category ->
            FilterChip(
                selected = state.categoryId == category.id,
                onClick = { onSelect(category.id) },
                label = { Text(category.name) },
            )
        }
    }
}

@Composable
private fun StatusFilters(state: MapUiState, onSelect: (String?) -> Unit) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = Dimens.ScreenPadding),
        horizontalArrangement = Arrangement.spacedBy(Dimens.TextSpacing * 2),
    ) {
        item {
            FilterChip(
                selected = state.resolutionStatus == null,
                onClick = { onSelect(null) },
                label = { Text(stringResource(R.string.map_filter_all_statuses)) },
            )
        }
        items(items = state.statuses, key = { it }) { status ->
            FilterChip(
                selected = state.resolutionStatus == status,
                onClick = { onSelect(status) },
                label = { Text(resolutionStatusLabel(status)) },
            )
        }
    }
}

/** The credit the map data requires, always visible, in addition to the library's own info button. */
@Composable
private fun Attribution(modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.padding(Dimens.TextSpacing),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.8f),
        shape = MaterialTheme.shapes.extraSmall,
    ) {
        Text(
            text = stringResource(R.string.map_attribution),
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.padding(horizontal = Dimens.TextSpacing * 2, vertical = Dimens.TextSpacing / 2),
        )
    }
}

@Composable
private fun ErrorCard(message: String, onRetry: () -> Unit, modifier: Modifier = Modifier) {
    Card(modifier = modifier.padding(Dimens.ScreenPadding)) {
        Column(
            modifier = Modifier.padding(Dimens.CardPadding),
            verticalArrangement = Arrangement.spacedBy(Dimens.FieldSpacing),
        ) {
            Text(text = message, color = MaterialTheme.colorScheme.error)
            SecondaryButton(onClick = onRetry) { Text(stringResource(R.string.action_retry)) }
        }
    }
}

/** What a tapped marker shows: enough to recognise the report, and the way to its detail. */
@Composable
private fun SummaryCard(report: Report, onOpen: () -> Unit, onDismiss: () -> Unit, modifier: Modifier = Modifier) {
    Card(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(Dimens.CardPadding),
            verticalArrangement = Arrangement.spacedBy(Dimens.FieldSpacing),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(Dimens.FieldSpacing)) {
                ReportThumbnail(report)
                Column(
                    modifier = Modifier.weight(1f),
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
                    Text(text = resolutionStatusLabel(report.resolutionStatus), style = MaterialTheme.typography.labelLarge)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(Dimens.FieldSpacing)) {
                PrimaryButton(onClick = onOpen) { Text(stringResource(R.string.map_open_detail)) }
                TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_close)) }
            }
        }
    }
}
