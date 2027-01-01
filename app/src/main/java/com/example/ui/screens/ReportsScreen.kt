package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Biotech
import androidx.compose.material.icons.rounded.ConfirmationNumber
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.ClinicReport
import com.example.data.ReportStatus
import com.example.ui.ClinicUiState
import com.example.ui.LocalClinicStrings
import com.example.ui.ReportFilter
import com.example.ui.components.ClinicSearchBar
import com.example.ui.components.EmptyClinicState
import com.example.ui.components.MetricPillCard
import com.example.ui.components.StatusPill
import com.example.ui.components.formatDateTime
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.LocalStatusPalette

@Composable
fun ReportsScreen(
    state: ClinicUiState,
    onFilterSelected: (ReportFilter) -> Unit,
    onQueryChange: (String) -> Unit,
    onSetStatus: (ClinicReport, ReportStatus) -> Unit,
    onEditReport: (ClinicReport) -> Unit,
    onDeleteReport: (ClinicReport) -> Unit,
    onNewReport: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = LocalClinicStrings.current
    val palette = LocalStatusPalette.current
    val filtered = state.filteredReports

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "report_summary_metrics") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    MetricPillCard(
                        label = strings.pending,
                        count = state.pendingReportsCount,
                        accentBg = palette.waitingBg,
                        accentFg = palette.waitingFg,
                        selected = state.reportFilter == ReportFilter.PENDING,
                        onClick = {
                            onFilterSelected(
                                if (state.reportFilter == ReportFilter.PENDING) ReportFilter.ALL else ReportFilter.PENDING
                            )
                        },
                        modifier = Modifier.weight(1f),
                        testTag = "metric_pending",
                    )
                    MetricPillCard(
                        label = strings.processing,
                        count = state.processingReportsCount,
                        accentBg = palette.processingBg,
                        accentFg = palette.processingFg,
                        selected = state.reportFilter == ReportFilter.PROCESSING,
                        onClick = {
                            onFilterSelected(
                                if (state.reportFilter == ReportFilter.PROCESSING) ReportFilter.ALL else ReportFilter.PROCESSING
                            )
                        },
                        modifier = Modifier.weight(1f),
                        testTag = "metric_processing",
                    )
                    MetricPillCard(
                        label = strings.ready,
                        count = state.readyReportsCount,
                        accentBg = palette.calledBg,
                        accentFg = palette.calledFg,
                        selected = state.reportFilter == ReportFilter.READY,
                        onClick = {
                            onFilterSelected(
                                if (state.reportFilter == ReportFilter.READY) ReportFilter.ALL else ReportFilter.READY
                            )
                        },
                        modifier = Modifier.weight(1f),
                        testTag = "metric_ready",
                    )
                    MetricPillCard(
                        label = strings.delivered,
                        count = state.deliveredReportsCount,
                        accentBg = palette.doneBg,
                        accentFg = palette.doneFg,
                        selected = state.reportFilter == ReportFilter.DELIVERED,
                        onClick = {
                            onFilterSelected(
                                if (state.reportFilter == ReportFilter.DELIVERED) ReportFilter.ALL else ReportFilter.DELIVERED
                            )
                        },
                        modifier = Modifier.weight(1f),
                        testTag = "metric_delivered",
                    )
                }
            }

            item(key = "report_search") {
                ClinicSearchBar(
                    query = state.reportQuery,
                    onQueryChange = onQueryChange,
                    placeholder = strings.searchReportsHint,
                    testTag = "report_search_input",
                )
            }

            item(key = "report_filters") {
                val options = listOf(
                    ReportFilter.ALL to "${strings.all} (${state.reports.size})",
                    ReportFilter.PENDING to strings.pending,
                    ReportFilter.PROCESSING to strings.processing,
                    ReportFilter.READY to strings.ready,
                    ReportFilter.DELIVERED to strings.delivered,
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(options) { (filter, label) ->
                        val selected = state.reportFilter == filter
                        FilterChip(
                            selected = selected,
                            onClick = { onFilterSelected(filter) },
                            label = {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium,
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("report_filter_${filter.name.lowercase()}"),
                        )
                    }
                }
            }

            if (filtered.isEmpty()) {
                item(key = "empty_reports") {
                    EmptyClinicState(
                        title = strings.emptyReportsTitle,
                        subtitle = strings.emptyReportsSubtitle,
                        ctaLabel = strings.addFirstReport,
                        onCtaClick = onNewReport,
                        testTag = "empty_reports_cta",
                    )
                }
            } else {
                items(
                    items = filtered,
                    key = { it.id },
                ) { report ->
                    val (bg, fg) = when (report.status) {
                        ReportStatus.PENDING -> palette.waitingBg to palette.waitingFg
                        ReportStatus.PROCESSING -> palette.processingBg to palette.processingFg
                        ReportStatus.READY -> palette.calledBg to palette.calledFg
                        ReportStatus.DELIVERED -> palette.doneBg to palette.doneFg
                    }
                    ReportCard(
                        report = report,
                        statusBg = bg,
                        statusFg = fg,
                        onAdvance = { onSetStatus(report, report.status.nextStatus()) },
                        onEdit = { onEditReport(report) },
                        onDelete = { onDeleteReport(report) },
                    )
                }
            }
        }
    }
}

@Composable
private fun ReportCard(
    report: ClinicReport,
    statusBg: Color,
    statusFg: Color,
    onAdvance: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    val strings = LocalClinicStrings.current
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onEdit)
            .testTag("report_card_${report.id}"),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Biotech,
                            contentDescription = null,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = "R-${report.id}",
                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMono),
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        if (report.tokenRef.isNotBlank()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ConfirmationNumber,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(12.dp),
                                )
                                Text(
                                    text = "#${report.tokenRef}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }

                    Text(
                        text = report.testName,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = report.patientName,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        if (report.phone.isNotBlank()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Phone,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(12.dp),
                                )
                                Text(
                                    text = report.phone,
                                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMono),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }

                StatusPill(
                    label = strings.reportStatusLabel(report.status),
                    backgroundColor = statusBg,
                    contentColor = statusFg,
                )
            }

            if (report.resultSummary.isNotBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = report.resultSummary,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    IconButton(
                        onClick = onEdit,
                        modifier = Modifier.testTag("edit_report_${report.id}"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = strings.editReport,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.testTag("delete_report_${report.id}"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = strings.delete,
                            tint = MaterialTheme.colorScheme.error.copy(alpha = 0.85f),
                            modifier = Modifier.size(19.dp),
                        )
                    }
                    Text(
                        text = formatDateTime(report.updatedAt),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                if (report.status != ReportStatus.DELIVERED) {
                    val actionLabel = when (report.status) {
                        ReportStatus.PENDING -> strings.markProcessing
                        ReportStatus.PROCESSING -> strings.markReady
                        ReportStatus.READY -> strings.markDelivered
                        ReportStatus.DELIVERED -> ""
                    }
                    Button(
                        onClick = onAdvance,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = statusFg,
                            contentColor = Color.White,
                        ),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("advance_report_${report.id}"),
                    ) {
                        Text(actionLabel, style = MaterialTheme.typography.labelLarge, maxLines = 1)
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }
        }
    }
}
