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
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.saidtudio.laporfasilitas.R
import com.saidtudio.laporfasilitas.data.model.Report
import com.saidtudio.laporfasilitas.ui.common.CenteredContent
import com.saidtudio.laporfasilitas.ui.common.ScreenHeader
import com.saidtudio.laporfasilitas.ui.common.asMessage
import com.saidtudio.laporfasilitas.ui.theme.Dimens

@Composable
fun MyReportsRoute(
    viewModel: MyReportsViewModel,
    onOpenReport: (String) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    refreshKey: Int = 0,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    // Loads on first entry, and again when a report was changed elsewhere (refreshKey moved on).
    LaunchedEffect(refreshKey) { if (viewModel.claimInitialLoad() || refreshKey > 0) viewModel.load() }
    MyReportsScreen(
        state = state,
        onRefresh = viewModel::load,
        onOpenReport = onOpenReport,
        onClose = onClose,
        modifier = modifier,
    )
}

@Composable
fun MyReportsScreen(
    state: MyReportsUiState,
    onRefresh: () -> Unit,
    onOpenReport: (String) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val error = state.error
    Column(modifier = modifier.fillMaxSize()) {
        ScreenHeader(title = stringResource(R.string.my_reports_title)) {
            TextButton(onClick = onRefresh, enabled = !state.isLoading) { Text(stringResource(R.string.action_refresh)) }
            TextButton(onClick = onClose) { Text(stringResource(R.string.action_close)) }
        }
        when {
            state.isLoading -> CenteredContent { CircularProgressIndicator() }
            error != null -> CenteredContent {
                Text(text = error.asMessage(), color = MaterialTheme.colorScheme.error)
                OutlinedButton(onClick = onRefresh) { Text(stringResource(R.string.action_retry)) }
            }
            state.reports.isEmpty() -> CenteredContent { Text(stringResource(R.string.my_reports_empty)) }
            else -> LazyColumn(
                contentPadding = PaddingValues(Dimens.ScreenPadding),
                verticalArrangement = Arrangement.spacedBy(Dimens.FieldSpacing),
            ) {
                items(items = state.reports, key = { it.id }) { report ->
                    MyReportCard(report = report, onClick = { onOpenReport(report.id) })
                }
            }
        }
    }
}

@Composable
private fun MyReportCard(report: Report, onClick: () -> Unit) {
    val stage = reportStage(report.moderationStatus, report.publicationStatus)
    Card(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(Dimens.CardPadding),
            horizontalArrangement = Arrangement.spacedBy(Dimens.FieldSpacing),
        ) {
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
                Text(text = stageLabel(stage, report.resolutionStatus), style = MaterialTheme.typography.labelLarge)
                if (stage == ReportStage.NEEDS_REVISION) {
                    Text(
                        text = stringResource(R.string.stage_needs_revision_hint),
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                Text(
                    text = stringResource(R.string.my_reports_submitted_on, isoDate(report.createdAt)),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
