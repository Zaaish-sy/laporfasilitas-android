package com.saidtudio.laporfasilitas.ui.report

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.saidtudio.laporfasilitas.R
import com.saidtudio.laporfasilitas.data.model.ModerationStatus
import com.saidtudio.laporfasilitas.data.model.Report
import com.saidtudio.laporfasilitas.data.model.StatusType
import com.saidtudio.laporfasilitas.ui.common.CenteredContent
import com.saidtudio.laporfasilitas.ui.common.ErrorText
import com.saidtudio.laporfasilitas.ui.common.InfoCard
import com.saidtudio.laporfasilitas.ui.common.PrimaryButton
import com.saidtudio.laporfasilitas.ui.common.ScreenHeader
import com.saidtudio.laporfasilitas.ui.common.SecondaryButton
import com.saidtudio.laporfasilitas.ui.common.StatusBadge
import com.saidtudio.laporfasilitas.ui.common.StatusTone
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
        ScreenHeader(title = stringResource(R.string.detail_title), onBack = onClose)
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
        StatusCard(report)
        // Only the author is sent the moderation status, so only the author ever sees this button.
        if (report.moderationStatus == ModerationStatus.NEEDS_REVISION) {
            PrimaryButton(onClick = onResubmit, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.action_revise_report))
            }
        }
        Section(titleRes = R.string.detail_description) {
            Text(text = report.description, style = MaterialTheme.typography.bodyLarge)
        }
        Section(titleRes = R.string.detail_location) { LocationText(report) }
        Section(titleRes = R.string.detail_history) { HistorySection(state, onRetry) }
    }
}

@Composable
private fun Section(titleRes: Int, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(Dimens.FieldSpacing)) {
        Text(text = stringResource(titleRes), style = MaterialTheme.typography.titleMedium)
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
    Column(verticalArrangement = Arrangement.spacedBy(Dimens.TextSpacing)) {
        Text(text = report.title, style = MaterialTheme.typography.headlineMedium)
        report.category?.let { category ->
            Text(
                text = category.name,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Text(
            text = stringResource(R.string.my_reports_submitted_on, isoDate(report.createdAt)),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/**
 * The three statuses, each on its own row: an approved report is not a repaired one. Only the
 * author, admins and volunteers are sent the first two; everyone else sees how the repair stands.
 */
@Composable
private fun StatusCard(report: Report) {
    InfoCard {
        report.moderationStatus?.let { StatusRow(StatusType.MODERATION, it, moderationTone(it)) }
        report.publicationStatus?.let { StatusRow(StatusType.PUBLICATION, it, publicationTone(it)) }
        StatusRow(StatusType.RESOLUTION, report.resolutionStatus, resolutionTone(report.resolutionStatus))
    }
}

@Composable
private fun StatusRow(statusType: String, status: String, tone: StatusTone) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = statusTypeLabel(statusType),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        StatusBadge(text = statusLabel(statusType, status), tone = tone)
    }
}

@Composable
private fun LocationText(report: Report) {
    Column(verticalArrangement = Arrangement.spacedBy(Dimens.TextSpacing)) {
        report.location.address?.takeIf { it.isNotBlank() }?.let { Text(text = it, style = MaterialTheme.typography.bodyLarge) }
        Text(
            text = stringResource(R.string.detail_coordinates, report.location.latitude, report.location.longitude),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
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
        else -> Column {
            entries.forEachIndexed { index, entry ->
                TimelineItem(isLast = index == entries.lastIndex) {
                    when (entry) {
                        is HistoryEntry.Submitted -> SubmittedEntry(entry)
                        is HistoryEntry.Change -> ChangeEntry(entry)
                    }
                }
            }
        }
    }
}

/** One step on the vertical timeline: a dot, and a line down to the next step unless this is the last. */
@Composable
private fun TimelineItem(isLast: Boolean, content: @Composable () -> Unit) {
    val dotColor = MaterialTheme.colorScheme.primary
    val lineColor = MaterialTheme.colorScheme.outlineVariant
    Row(modifier = Modifier.height(IntrinsicSize.Min)) {
        Box(
            modifier = Modifier
                .width(Dimens.TimelineGutter)
                .fillMaxHeight()
                .drawBehind {
                    val centerX = size.width / 2
                    val dotY = Dimens.TimelineDotCenterY.toPx()
                    if (!isLast) {
                        drawLine(
                            color = lineColor,
                            start = Offset(centerX, dotY),
                            end = Offset(centerX, size.height),
                            strokeWidth = Dimens.TimelineLineWidth.toPx(),
                        )
                    }
                    drawCircle(color = dotColor, radius = Dimens.TimelineDotSize.toPx() / 2, center = Offset(centerX, dotY))
                },
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .then(if (isLast) Modifier else Modifier.padding(bottom = Dimens.SectionSpacing)),
        ) {
            content()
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
