package com.three.tech.claimmate.feature.refunds.presentation

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.three.tech.claimmate.core.designsystem.component.BentoActionTile
import com.three.tech.claimmate.core.designsystem.component.EditorialHeader
import com.three.tech.claimmate.core.designsystem.component.ExpressiveBackdrop
import com.three.tech.claimmate.core.designsystem.component.FloatingDockBottomPadding
import com.three.tech.claimmate.core.designsystem.component.LoadingStateView
import com.three.tech.claimmate.core.designsystem.component.ReceiptDivider
import com.three.tech.claimmate.core.designsystem.component.StatusBadge
import com.three.tech.claimmate.core.designsystem.component.StatusTone
import com.three.tech.claimmate.core.designsystem.component.VaultHeroCard
import com.three.tech.claimmate.core.designsystem.component.formatMedium
import com.three.tech.claimmate.core.designsystem.theme.ClaimMateTheme
import com.three.tech.claimmate.core.model.RefundLifecycleStatus
import com.three.tech.claimmate.feature.refunds.R

@Composable
fun RefundsRouteScreen(
    onAddRefund: () -> Unit,
    onOpenRefund: (String) -> Unit,
    onPrepareFollowUp: () -> Unit,
    viewModel: RefundsViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    RefundsScreenContent(
        uiState = uiState,
        onFilterSelected = viewModel::selectFilter,
        onAddRefund = onAddRefund,
        onOpenRefund = onOpenRefund,
        onPrepareFollowUp = onPrepareFollowUp,
    )
}

@Composable
fun RefundsScreenContent(
    uiState: RefundsUiState,
    onFilterSelected: (RefundFilter) -> Unit,
    onAddRefund: () -> Unit,
    onOpenRefund: (String) -> Unit,
    onPrepareFollowUp: () -> Unit,
) {
    ExpressiveBackdrop {
        if (uiState.isLoading) {
            LoadingStateView(contentDescription = stringResource(R.string.claims_title))
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = FloatingDockBottomPadding),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                item {
                    EditorialHeader(
                        title = stringResource(R.string.claims_title),
                        subtitle = stringResource(R.string.claims_subtitle),
                        badgeLabel = if (uiState.overdueCount > 0) {
                            "${uiState.overdueCount} overdue"
                        } else {
                            stringResource(R.string.claims_badge)
                        },
                    )
                }

                // Multi-currency outstanding summary hero
                item {
                    VaultHeroCard(
                        modifier = Modifier.padding(horizontal = 20.dp),
                        usePrimaryGradient = false,
                    ) {
                        if (uiState.outstandingByCurrency.isEmpty()) {
                            Text(
                                text = stringResource(R.string.refunds_hero_title),
                                style = MaterialTheme.typography.headlineMedium,
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = stringResource(R.string.refunds_hero_body),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                            )
                        } else {
                            Text(
                                text = "Outstanding refunds",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            uiState.outstandingByCurrency.values.forEach { total ->
                                Text(
                                    text = total.format(),
                                    style = MaterialTheme.typography.displaySmall,
                                )
                            }
                            if (uiState.overdueCount > 0) {
                                Spacer(modifier = Modifier.height(6.dp))
                                StatusBadge("${uiState.overdueCount} overdue follow-up", StatusTone.CRITICAL)
                            }
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                        ReceiptDivider(
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.25f),
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp),
                            shape = CircleShape,
                            onClick = onAddRefund,
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(text = stringResource(R.string.refunds_add))
                        }
                    }
                }

                if (uiState.totalCount > 0) {
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 20.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            RefundFilter.entries.forEach { filter ->
                                FilterChip(
                                    selected = uiState.filter == filter,
                                    onClick = { onFilterSelected(filter) },
                                    shape = CircleShape,
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    ),
                                    label = { Text(filter.name.lowercase().replaceFirstChar { it.uppercase() }) },
                                )
                            }
                        }
                    }
                }

                if (uiState.items.isEmpty()) {
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Max)
                                .padding(horizontal = 20.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            BentoActionTile(
                                title = stringResource(R.string.refunds_add),
                                subtitle = stringResource(R.string.refunds_tile_add_sub),
                                icon = Icons.Outlined.AccountBalanceWallet,
                                onClick = onAddRefund,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight(),
                                accentContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                accentContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                            BentoActionTile(
                                title = stringResource(R.string.claims_draft_complaint),
                                subtitle = stringResource(R.string.refunds_tile_draft_sub),
                                icon = Icons.Outlined.Description,
                                onClick = onPrepareFollowUp,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight(),
                                accentContainerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                accentContentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                            )
                        }
                    }

                    item {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp),
                            shape = RoundedCornerShape(24.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.94f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Text(stringResource(R.string.refunds_flow_title), style = MaterialTheme.typography.titleMedium)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    FlowStepPill(stringResource(R.string.refunds_step_pending))
                                    Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
                                    FlowStepPill(stringResource(R.string.refunds_step_processing))
                                    Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
                                    FlowStepPill(stringResource(R.string.refunds_step_received))
                                }
                            }
                        }
                    }
                } else {
                    items(uiState.items, key = { it.refund.id }) { item ->
                        RefundCard(
                            item = item,
                            onClick = { onOpenRefund(item.refund.id) },
                            modifier = Modifier.padding(horizontal = 20.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RefundCard(
    item: RefundListItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val refund = item.refund
    val progress = if (refund.expectedAmount.amountMinor > 0L) {
        (item.received.amountMinor.toFloat() / refund.expectedAmount.amountMinor.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }
    val statusTone = when {
        item.isOverdue -> StatusTone.CRITICAL
        item.status == RefundLifecycleStatus.RECEIVED -> StatusTone.POSITIVE
        item.status == RefundLifecycleStatus.REJECTED || item.status == RefundLifecycleStatus.CANCELLED -> StatusTone.NEUTRAL
        else -> StatusTone.WARNING
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.96f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.42f)),
        onClick = onClick,
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(refund.merchant, style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = refund.expectedDate?.let { "Expected ${it.formatMedium()}" } ?: "No expected date set",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = item.outstanding.format(),
                        style = MaterialTheme.typography.titleMedium,
                        color = if (item.isOverdue) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = "of ${refund.expectedAmount.format()}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(CircleShape),
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatusBadge(
                    label = if (item.isOverdue) "Overdue" else item.status.name.lowercase().replace('_', ' '),
                    tone = statusTone,
                )
            }
        }
    }
}

@Composable
private fun FlowStepPill(text: String) {
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
        )
    }
}

@Preview(name = "Claims Expressive")
@Composable
private fun RefundsEmptyPreview() {
    ClaimMateTheme(dynamicColor = false) {
        RefundsScreenContent(
            uiState = RefundsUiState(isLoading = false),
            onFilterSelected = {},
            onAddRefund = {},
            onOpenRefund = {},
            onPrepareFollowUp = {},
        )
    }
}
