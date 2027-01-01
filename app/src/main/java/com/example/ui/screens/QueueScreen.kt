package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MedicalServices
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.PriorityHigh
import androidx.compose.material.icons.rounded.Undo
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ClinicToken
import com.example.data.TokenPriority
import com.example.data.TokenStatus
import com.example.data.ZamZamClinicInfo
import com.example.ui.ClinicUiState
import com.example.ui.LocalClinicStrings
import com.example.ui.QueueFilter
import com.example.ui.components.ClinicSearchBar
import com.example.ui.components.EmptyClinicState
import com.example.ui.components.StatusPill
import com.example.ui.components.formatClockTime
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.LocalStatusPalette
import com.example.ui.theme.NotoSansBengali

@Composable
fun QueueScreen(
    state: ClinicUiState,
    onCallNext: () -> Unit,
    onSetStatus: (ClinicToken, TokenStatus) -> Unit,
    onEditToken: (ClinicToken) -> Unit,
    onDeleteToken: (ClinicToken) -> Unit,
    onFilterSelected: (QueueFilter) -> Unit,
    onQueryChange: (String) -> Unit,
    onNewToken: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = LocalClinicStrings.current
    val palette = LocalStatusPalette.current
    val filtered = state.filteredTokens

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "hero_now_serving") {
                NowServingCard(
                    activeToken = state.activeCalledToken,
                    waitingCount = state.waitingCount,
                    doneCount = state.doneCount,
                    urgentCount = state.urgentWaitingCount,
                    onCallNext = onCallNext,
                    onComplete = { token -> onSetStatus(token, TokenStatus.DONE) },
                    onReturnToQueue = { token -> onSetStatus(token, TokenStatus.WAITING) },
                )
            }

            item(key = "zamzam_contact_strip") {
                val context = LocalContext.current
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable {
                            val intent = Intent(
                                Intent.ACTION_DIAL,
                                Uri.parse("tel:${ZamZamClinicInfo.PHONE_DIAL}"),
                            )
                            runCatching { context.startActivity(intent) }
                        }
                        .testTag("queue_clinic_info_strip"),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LocationOn,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = ZamZamClinicInfo.ADDRESS_BN,
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = NotoSansBengali),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Call,
                                contentDescription = strings.callClinic,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = ZamZamClinicInfo.PHONE_DISPLAY_BN,
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = NotoSansBengali),
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }

            item(key = "search_tokens") {
                ClinicSearchBar(
                    query = state.tokenQuery,
                    onQueryChange = onQueryChange,
                    placeholder = strings.searchTokensHint,
                    testTag = "token_search_input",
                )
            }

            item(key = "filter_chips") {
                val itemsList = listOf(
                    QueueFilter.ALL to "${strings.all} (${state.tokens.size})",
                    QueueFilter.WAITING to "${strings.waiting} (${state.waitingCount})",
                    QueueFilter.CALLED to "${strings.called} (${state.calledCount})",
                    QueueFilter.DONE to "${strings.done} (${state.doneCount})",
                )
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(itemsList) { (filter, label) ->
                        val selected = state.queueFilter == filter
                        FilterChip(
                            selected = selected,
                            onClick = { onFilterSelected(filter) },
                            label = {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("queue_filter_${filter.name.lowercase()}"),
                        )
                    }
                }
            }

            if (filtered.isEmpty()) {
                item(key = "empty_queue") {
                    EmptyClinicState(
                        title = strings.emptyQueueTitle,
                        subtitle = strings.emptyQueueSubtitle,
                        ctaLabel = strings.issueFirstToken,
                        onCtaClick = onNewToken,
                        testTag = "empty_queue_cta",
                    )
                }
            } else {
                items(
                    items = filtered,
                    key = { it.id },
                ) { token ->
                    val (bg, fg) = when (token.status) {
                        TokenStatus.WAITING -> palette.waitingBg to palette.waitingFg
                        TokenStatus.CALLED -> palette.calledBg to palette.calledFg
                        TokenStatus.DONE -> palette.doneBg to palette.doneFg
                        TokenStatus.CANCELLED -> palette.urgentBg to palette.urgentFg
                    }
                    TokenRowCard(
                        token = token,
                        statusBg = bg,
                        statusFg = fg,
                        onSetStatus = onSetStatus,
                        onEdit = { onEditToken(token) },
                        onDelete = { onDeleteToken(token) },
                    )
                }
            }
        }
    }
}

@Composable
private fun NowServingCard(
    activeToken: ClinicToken?,
    waitingCount: Int,
    doneCount: Int,
    urgentCount: Int,
    onCallNext: () -> Unit,
    onComplete: (ClinicToken) -> Unit,
    onReturnToQueue: (ClinicToken) -> Unit,
) {
    val strings = LocalClinicStrings.current
    val gradient = Brush.linearGradient(
        colors = listOf(
            Color(0xFF0A5454),
            Color(0xFF0D6E6E),
            Color(0xFF1A847D),
        ),
    )

    Surface(
        shape = RoundedCornerShape(24.dp),
        tonalElevation = 4.dp,
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(gradient)
                .padding(20.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(
                                    if (activeToken != null) Color(0xFF6EE7B7)
                                    else Color.White.copy(alpha = 0.5f)
                                ),
                        )
                        Text(
                            text = strings.nowServing,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.85f),
                            letterSpacing = 1.2.sp,
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MiniGlassStat(label = strings.waiting, value = waitingCount.toString())
                        MiniGlassStat(label = strings.done, value = doneCount.toString())
                        if (urgentCount > 0) {
                            MiniGlassStat(
                                label = strings.urgent,
                                value = urgentCount.toString(),
                                highlight = true,
                            )
                        }
                    }
                }

                if (activeToken != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        Surface(
                            color = Color.White.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(18.dp),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
                        ) {
                            Text(
                                text = activeToken.number,
                                style = MaterialTheme.typography.displayMedium.copy(
                                    fontFamily = JetBrainsMono,
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = activeToken.patientName,
                                style = MaterialTheme.typography.headlineMedium,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = buildString {
                                    append(activeToken.department)
                                    if (activeToken.doctor.isNotBlank()) append(" • ${activeToken.doctor}")
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White.copy(alpha = 0.85f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (activeToken.notes.isNotBlank()) {
                                Text(
                                    text = activeToken.notes,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFFD1FAE5),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Button(
                            onClick = { onComplete(activeToken) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color.White,
                                contentColor = Color(0xFF0A5454),
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("hero_complete_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.complete, maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = { onReturnToQueue(activeToken) },
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.55f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("hero_skip_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Undo,
                                contentDescription = strings.skip,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        OutlinedButton(
                            onClick = onCallNext,
                            enabled = waitingCount > 0,
                            border = BorderStroke(1.dp, Color.White.copy(alpha = if (waitingCount > 0) 0.55f else 0.25f)),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = Color.White,
                                disabledContentColor = Color.White.copy(alpha = 0.45f),
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("hero_call_next_button"),
                        ) {
                            Text(strings.callNext, maxLines = 1)
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.noActiveToken,
                                style = MaterialTheme.typography.headlineMedium,
                                color = Color.White,
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = strings.tapCallNext,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.8f),
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Button(
                            onClick = onCallNext,
                            enabled = waitingCount > 0,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color.White,
                                contentColor = Color(0xFF0A5454),
                                disabledContainerColor = Color.White.copy(alpha = 0.25f),
                                disabledContentColor = Color.White.copy(alpha = 0.7f),
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("hero_call_next_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Campaign,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.callNext, maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniGlassStat(label: String, value: String, highlight: Boolean = false) {
    Surface(
        color = if (highlight) Color(0xFFBE123C).copy(alpha = 0.85f) else Color.White.copy(alpha = 0.14f),
        shape = RoundedCornerShape(10.dp),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMono),
                fontWeight = FontWeight.Bold,
                color = Color.White,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.88f),
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun TokenRowCard(
    token: ClinicToken,
    statusBg: Color,
    statusFg: Color,
    onSetStatus: (ClinicToken, TokenStatus) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    val strings = LocalClinicStrings.current
    val palette = LocalStatusPalette.current
    val isUrgent = token.priority == TokenPriority.URGENT && token.status == TokenStatus.WAITING

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (token.status == TokenStatus.CALLED) 1.5.dp else if (isUrgent) 1.2.dp else 1.dp,
            color = when {
                token.status == TokenStatus.CALLED -> MaterialTheme.colorScheme.primary
                isUrgent -> palette.urgentFg.copy(alpha = 0.55f)
                else -> MaterialTheme.colorScheme.outlineVariant
            },
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onEdit)
            .testTag("token_card_${token.id}"),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = statusBg,
                    contentColor = statusFg,
                ) {
                    Box(
                        modifier = Modifier
                            .widthIn(min = 58.dp)
                            .padding(horizontal = 10.dp, vertical = 10.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = token.number,
                            style = MaterialTheme.typography.titleLarge.copy(fontFamily = JetBrainsMono),
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = token.patientName,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        if (isUrgent) {
                            Surface(
                                color = palette.urgentBg,
                                contentColor = palette.urgentFg,
                                shape = RoundedCornerShape(999.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.PriorityHigh,
                                        contentDescription = strings.urgent,
                                        modifier = Modifier.size(12.dp),
                                    )
                                    Text(
                                        text = strings.urgent,
                                        style = MaterialTheme.typography.labelSmall,
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MedicalServices,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(13.dp),
                            )
                            Text(
                                text = token.department,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                            )
                        }
                        if (token.age.isNotBlank()) {
                            Text(
                                text = "• ${token.age}y",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Text(
                            text = "• ${formatClockTime(token.createdAt)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    if (token.phone.isNotBlank() || token.doctor.isNotBlank()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            if (token.phone.isNotBlank()) {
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
                                        text = token.phone,
                                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMono),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                    )
                                }
                            }
                            if (token.doctor.isNotBlank()) {
                                Text(
                                    text = token.doctor,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }

                StatusPill(
                    label = strings.tokenStatusLabel(token.status),
                    backgroundColor = statusBg,
                    contentColor = statusFg,
                )
            }

            if (token.notes.isNotBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = token.notes,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    IconButton(
                        onClick = onEdit,
                        modifier = Modifier.testTag("edit_token_${token.id}"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = strings.editToken,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.testTag("delete_token_${token.id}"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = strings.delete,
                            tint = MaterialTheme.colorScheme.error.copy(alpha = 0.85f),
                            modifier = Modifier.size(19.dp),
                        )
                    }
                }

                when (token.status) {
                    TokenStatus.WAITING -> {
                        Button(
                            onClick = { onSetStatus(token, TokenStatus.CALLED) },
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("call_token_${token.id}"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.recall, style = MaterialTheme.typography.labelLarge)
                        }
                    }
                    TokenStatus.CALLED -> {
                        Button(
                            onClick = { onSetStatus(token, TokenStatus.DONE) },
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("done_token_${token.id}"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.complete, style = MaterialTheme.typography.labelLarge)
                        }
                    }
                    TokenStatus.DONE, TokenStatus.CANCELLED -> {
                        OutlinedButton(
                            onClick = { onSetStatus(token, TokenStatus.WAITING) },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("requeue_token_${token.id}"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Undo,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.waiting, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }
    }
}
