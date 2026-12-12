package com.saidtudio.laporfasilitas.ui.report

import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import coil3.compose.AsyncImage
import com.saidtudio.laporfasilitas.R
import com.saidtudio.laporfasilitas.data.model.Report
import com.saidtudio.laporfasilitas.ui.theme.Dimens

/** The main photo of a report as a small square, or nothing when the report has no photo. */
@Composable
fun ReportThumbnail(report: Report, modifier: Modifier = Modifier) {
    val photo = report.primaryImage ?: return
    AsyncImage(
        model = photo.url,
        contentDescription = stringResource(R.string.report_thumbnail_description, report.title),
        contentScale = ContentScale.Crop,
        modifier = modifier
            .size(Dimens.CardThumbnail)
            .clip(MaterialTheme.shapes.medium),
    )
}
