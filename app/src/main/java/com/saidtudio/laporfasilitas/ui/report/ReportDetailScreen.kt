package com.saidtudio.laporfasilitas.ui.report

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.saidtudio.laporfasilitas.R
import com.saidtudio.laporfasilitas.data.model.ModerationStatus
import com.saidtudio.laporfasilitas.data.model.Report
import com.saidtudio.laporfasilitas.ui.common.CenteredContent
import com.saidtudio.laporfasilitas.ui.common.ErrorText
import com.saidtudio.laporfasilitas.ui.common.PrimaryButton
import com.saidtudio.laporfasilitas.ui.common.ScreenHeader
import com.saidtudio.laporfasilitas.ui.common.SecondaryButton
import com.saidtudio.laporfasilitas.ui.common.SectionTitle
import com.saidtudio.laporfasilitas.ui.common.asMessage
import com.saidtudio.laporfasilitas.ui.theme.Dimens

@Composable
fun ReportDetailRoute(
    viewModel: ReportDetailViewModel,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    onResubmit: () -> Unit = {},
    refreshKey: Int = 0,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    // Loads on first entry, and again when the report was changed elsewhere (refreshKey moved on).
    LaunchedEffect(refreshKey) { if (viewModel.claimInitialLoad() || refreshKey > 0) viewModel.load() }
    ReportDetailScreen(
        state = state,
        onRetry = viewModel::load,
        onClose = onClose,
        onResubmit = onResubmit,
        modifier = modifier,
    )
}

@Composable
fun ReportDetailScreen(
    state: ReportDetailUiState,
    onRetry: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    onResubmit: () -> Unit = {},
) {
    val report = state.report
    val error = state.error
    Column(modifier = modifier.fillMaxSize()) {
        ScreenHeader(title = stringResource(R.string.detail_title)) {
            TextButton(onClick = onClose) { Text(stringResource(R.string.action_close)) }
        }
        when {
            state.isLoading -> CenteredContent { CircularProgressIndicator() }
            error != null -> CenteredContent {
                Text(text = error.asMessage(), color = MaterialTheme.colorScheme.error)
                SecondaryButton(onClick = onRetry) { Text(stringResource(R.string.action_retry)) }
            }
            report != null -> ReportDetailContent(report = report, state = state, onRetry = onRetry, onResubmit = onResubmit)
        }
    }
}

@Composable
private fun ReportDetailContent(
    report: Report,
    state: ReportDetailUiState,
    onRetry: () -> Unit,
    onResubmit: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(Dimens.ScreenPadding),
        verticalArrangement = Arrangement.spacedBy(Dimens.SectionSpacing),
    ) {
        if (report.images.isNotEmpty()) PhotoStrip(report)
        Summary(report)
        // Only the author is sent the moderation status, so only the author ever sees this button.
        if (report.moderationStatus == ModerationStatus.NEEDS_REVISION) {
            PrimaryButton(onClick = onResubmit, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.action_revise_report))
            }
        }
        Section(titleRes = R.string.detail_description) { Text(text = report.description) }
        Section(titleRes = R.string.detail_location) { LocationText(report) }
        Section(titleRes = R.string.detail_history) { HistorySection(state, onRetry) }
    }
}

@Composable
private fun Section(titleRes: Int, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(Dimens.TextSpacing)) {
        SectionTitle(stringResource(titleRes))
        content()
    }
}

@Composable
private fun PhotoStrip(report: Report) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(Dimens.FieldSpacing)) {
        items(items = report.images.sortedBy { it.displayOrder }, key = { it.id }) { image ->
            AsyncImage(
                model = image.url,
                contentDescription = stringResource(R.string.report_thumbnail_description, report.title),
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(width = Dimens.DetailPhotoWidth, height = Dimens.DetailPhotoHeight)
                    .clip(MaterialTheme.shapes.medium),
            )
        }
    }
}

@Composable
private fun Summary(report: Report) {
    // Only the author, admins and volunteers are sent the moderation status. Others see how the repair stands.
    val status = if (report.moderationStatus != null) {
        stageLabel(reportStage(report.moderationStatus, report.publicationStatus), report.resolutionStatus)
    } else {
        resolutionStatusLabel(report.resolutionStatus)
    }
    Column(verticalArrangement = Arrangement.spacedBy(Dimens.TextSpacing)) {
        Text(text = report.title, style = MaterialTheme.typography.headlineSmall)
        report.category?.let { category ->
            Text(
                text = category.name,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Text(text = status, style = MaterialTheme.typography.labelLarge)
        Text(
            text = stringResource(R.string.my_reports_submitted_on, isoDate(report.createdAt)),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun LocationText(report: Report) {
    Text(text = stringResource(R.string.location_found, report.location.latitude, report.location.longitude))
    report.location.address?.takeIf { it.isNotBlank() }?.let { Text(text = it) }
}

@Composable
private fun HistorySection(state: ReportDetailUiState, onRetry: () -> Unit) {
    val historyError = state.historyError
    val entries = remember(state.history) { historyEntries(state.history) }
    when {
        historyError != null -> {
            ErrorText(historyError.asMessage())
            SecondaryButton(onClick = onRetry) { Text(stringResource(R.string.action_retry)) }
        }
        entries.isEmpty() -> Text(text = stringResource(R.string.history_empty))
        else -> Column(verticalArrangement = Arrangement.spacedBy(Dimens.FieldSpacing)) {
            entries.forEachIndexed { index, entry ->
                if (index > 0) HorizontalDivider()
                when (entry) {
                    is HistoryEntry.Submitted -> SubmittedEntry(entry)
                    is HistoryEntry.Change -> ChangeEntry(entry)
                }
            }
        }
    }
}

@Composable
private fun SubmittedEntry(entry: HistoryEntry.Submitted) {
    Column(verticalArrangement = Arrangement.spacedBy(Dimens.TextSpacing)) {
        Text(text = stringResource(R.string.history_submitted), style = MaterialTheme.typography.titleSmall)
        Byline(createdAt = entry.createdAt, actorName = entry.actor?.name)
    }
}

@Composable
private fun ChangeEntry(entry: HistoryEntry.Change) {
    val event = entry.event
    Column(verticalArrangement = Arrangement.spacedBy(Dimens.TextSpacing)) {
        Text(
            text = stringResource(
                R.string.history_transition,
                statusTypeLabel(event.statusType),
                statusLabel(event.statusType, entry.oldStatus),
                statusLabel(event.statusType, event.newStatus),
            ),
            style = MaterialTheme.typography.titleSmall,
        )
        event.reason?.takeIf { it.isNotBlank() }?.let { reason ->
            Text(text = stringResource(R.string.history_reason, reason), style = MaterialTheme.typography.bodyMedium)
        }
        Byline(createdAt = event.createdAt, actorName = event.actor?.name)
    }
}

/** The date, and who did it when the server told us. */
@Composable
private fun Byline(createdAt: String, actorName: String?) {
    val date = isoDate(createdAt)
    Text(
        text = if (actorName != null) stringResource(R.string.history_by, date, actorName) else date,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}
