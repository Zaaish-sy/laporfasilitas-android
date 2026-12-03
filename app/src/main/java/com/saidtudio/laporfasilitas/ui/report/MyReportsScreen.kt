package com.saidtudio.laporfasilitas.ui.report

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
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.saidtudio.laporfasilitas.R
import com.saidtudio.laporfasilitas.data.model.Report
import com.saidtudio.laporfasilitas.ui.common.asMessage
import com.saidtudio.laporfasilitas.ui.theme.Dimens

/** The report timestamps are ISO 8601, so the date is its first ten characters (2026-12-02). */
private const val ISO_DATE_LENGTH = 10

@Composable
fun MyReportsRoute(
    viewModel: MyReportsViewModel,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { if (viewModel.claimInitialLoad()) viewModel.load() }
    MyReportsScreen(state = state, onRefresh = viewModel::load, onClose = onClose, modifier = modifier)
}

@Composable
fun MyReportsScreen(
    state: MyReportsUiState,
    onRefresh: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val error = state.error
    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Dimens.ScreenPadding),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.my_reports_title),
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.weight(1f),
            )
            TextButton(onClick = onRefresh, enabled = !state.isLoading) {
                Text(stringResource(R.string.action_refresh))
            }
            TextButton(onClick = onClose) { Text(stringResource(R.string.action_close)) }
        }
        when {
            state.isLoading -> Centered { CircularProgressIndicator() }
            error != null -> Centered {
                Text(text = error.asMessage(), color = MaterialTheme.colorScheme.error)
                OutlinedButton(onClick = onRefresh) { Text(stringResource(R.string.action_retry)) }
            }
            state.reports.isEmpty() -> Centered { Text(stringResource(R.string.my_reports_empty)) }
            else -> LazyColumn(
                contentPadding = PaddingValues(Dimens.ScreenPadding),
                verticalArrangement = Arrangement.spacedBy(Dimens.FieldSpacing),
            ) {
                items(items = state.reports, key = { it.id }) { report -> MyReportCard(report) }
            }
        }
    }
}

@Composable
private fun Centered(content: @Composable () -> Unit) {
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
private fun MyReportCard(report: Report) {
    val stage = reportStage(report.moderationStatus, report.publicationStatus)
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
            Text(text = stage.label(report.resolutionStatus), style = MaterialTheme.typography.labelLarge)
            if (stage == ReportStage.NEEDS_REVISION) {
                Text(text = stringResource(R.string.stage_needs_revision_hint), style = MaterialTheme.typography.bodySmall)
            }
            Text(
                text = stringResource(R.string.my_reports_submitted_on, report.createdAt.take(ISO_DATE_LENGTH)),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun ReportStage.label(resolutionStatus: String): String = when (this) {
    ReportStage.PENDING_REVIEW -> stringResource(R.string.stage_pending_review)
    ReportStage.NEEDS_REVISION -> stringResource(R.string.stage_needs_revision)
    ReportStage.REJECTED -> stringResource(R.string.stage_rejected)
    ReportStage.PUBLISHED ->
        stringResource(R.string.stage_published_with_resolution, resolutionStatusLabel(resolutionStatus))
    ReportStage.HIDDEN -> stringResource(R.string.stage_hidden)
    ReportStage.ARCHIVED -> stringResource(R.string.stage_archived)
    ReportStage.UNKNOWN -> stringResource(R.string.stage_unknown)
}
