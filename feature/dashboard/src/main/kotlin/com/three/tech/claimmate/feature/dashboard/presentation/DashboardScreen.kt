package com.three.tech.claimmate.feature.dashboard.presentation

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.AddShoppingCart
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import com.three.tech.claimmate.core.designsystem.component.VaultStatusStrip
import com.three.tech.claimmate.core.designsystem.component.formatMedium
import com.three.tech.claimmate.core.designsystem.theme.ClaimMateTheme
import com.three.tech.claimmate.core.model.ThemePreference
import com.three.tech.claimmate.domain.usecase.AttentionType
import com.three.tech.claimmate.domain.usecase.DashboardSummary
import com.three.tech.claimmate.feature.dashboard.R

@Composable
fun DashboardRouteScreen(
    onAddPurchase: () -> Unit,
    onAddRefund: () -> Unit,
    onPrepareFollowUp: () -> Unit = {},
    onOpenMaintenance: () -> Unit = {},
    onOpenPurchase: (String) -> Unit = {},
    onOpenRefund: (String) -> Unit = {},
    viewModel: DashboardViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    DashboardScreen(
        uiState = uiState,
        onEvent = { event ->
            when (event) {
                DashboardUiEvent.AddPurchaseClicked -> onAddPurchase()
                DashboardUiEvent.AddRefundClicked -> onAddRefund()
            }
        },
        onPrepareFollowUp = onPrepareFollowUp,
        onOpenMaintenance = onOpenMaintenance,
        onOpenPurchase = onOpenPurchase,
        onOpenRefund = onOpenRefund,
    )
}

@Composable
fun DashboardScreen(
    uiState: DashboardUiState,
    onEvent: (DashboardUiEvent) -> Unit,
    onPrepareFollowUp: () -> Unit = {},
    onOpenMaintenance: () -> Unit = {},
    onOpenPurchase: (String) -> Unit = {},
    onOpenRefund: (String) -> Unit = {},
) {
    val summary = uiState.summary

    ExpressiveBackdrop {
        if (uiState.isLoading) {
            LoadingStateView(contentDescription = stringResource(R.string.dashboard_title))
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = FloatingDockBottomPadding),
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                item {
                    EditorialHeader(
                        title = stringResource(R.string.dashboard_title),
                        subtitle = stringResource(R.string.dashboard_subtitle),
                        badgeLabel = stringResource(R.string.dashboard_vault_badge),
                        badgeIcon = Icons.Rounded.Shield,
                    )
                }

                // Live hero card
                item {
                    VaultHeroCard(
                        modifier = Modifier.padding(horizontal = 20.dp),
                        usePrimaryGradient = true,
                    ) {
                        val isEmpty = summary.productCount == 0 && summary.activeRefundCount == 0
                        if (isEmpty) {
                            Text(
                                text = stringResource(R.string.dashboard_empty_title),
                                style = MaterialTheme.typography.headlineMedium,
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = stringResource(R.string.dashboard_empty_body),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.88f),
                            )
                        } else {
                            if (summary.outstandingByCurrency.isNotEmpty()) {
                                Text(
                                    text = "Outstanding refunds",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.82f),
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                summary.outstandingByCurrency.values.forEach { money ->
                                    Text(
                                        text = money.format(),
                                        style = MaterialTheme.typography.displaySmall,
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                            }
                            Text(
                                text = "${summary.productCount} purchases • ${summary.activeWarrantyCount + summary.expiringWarrantyCount} warranties • ${summary.overdueRefundCount} overdue refunds",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.88f),
                            )
                        }

                        Spacer(modifier = Modifier.height(18.dp))
                        ReceiptDivider(color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.28f))
                        Spacer(modifier = Modifier.height(18.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Button(
                                modifier = Modifier.weight(1f),
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.onPrimary,
                                    contentColor = MaterialTheme.colorScheme.primary,
                                ),
                                onClick = { onEvent(DashboardUiEvent.AddPurchaseClicked) },
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(stringResource(R.string.dashboard_add_purchase), maxLines = 1)
                            }
                            OutlinedButton(
                                modifier = Modifier.weight(1f),
                                shape = CircleShape,
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.onPrimary),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.45f)),
                                onClick = { onEvent(DashboardUiEvent.AddRefundClicked) },
                            ) {
                                Text(stringResource(R.string.dashboard_add_refund), maxLines = 1)
                            }
                        }
                    }
                }

                // Deadlines strip when records exist
                if (summary.productCount > 0 || summary.activeRefundCount > 0) {
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            MiniStatPill("Expiring", summary.expiringWarrantyCount.toString(), Modifier.weight(1f))
                            MiniStatPill("Returns", summary.upcomingReturnCount.toString(), Modifier.weight(1f))
                            MiniStatPill("Overdue", summary.overdueRefundCount.toString(), Modifier.weight(1f))
                        }
                    }
                }

                // Attention list
                if (summary.attentionItems.isNotEmpty()) {
                    item {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp),
                            shape = RoundedCornerShape(26.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.96f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.42f)),
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Text("Needs attention", style = MaterialTheme.typography.titleMedium)
                                summary.attentionItems.forEach { item ->
                                    val label = when (item.type) {
                                        AttentionType.OVERDUE_REFUND -> "Overdue refund"
                                        AttentionType.RETURN_DEADLINE -> "Return window"
                                        AttentionType.EXPIRING_WARRANTY -> "Warranty expiring"
                                        AttentionType.MAINTENANCE_DUE -> "Maintenance"
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainer,
                                        onClick = {
                                            if (item.type == AttentionType.OVERDUE_REFUND) {
                                                onOpenRefund(item.targetOwnerId)
                                            } else {
                                                onOpenPurchase(item.targetOwnerId)
                                            }
                                        },
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 12.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                        ) {
                                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                Text(item.title, style = MaterialTheme.typography.titleMedium)
                                                Text("Due ${item.dueDate.formatMedium()}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                            StatusBadge(label, if (item.isOverdue) StatusTone.CRITICAL else StatusTone.WARNING)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Quick actions bento grid
                item {
                    Column(
                        modifier = Modifier.padding(horizontal = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.dashboard_quick_actions),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Max),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            BentoActionTile(
                                title = stringResource(R.string.dashboard_tile_purchase_title),
                                subtitle = stringResource(R.string.dashboard_tile_purchase_sub),
                                icon = Icons.Outlined.AddShoppingCart,
                                onClick = { onEvent(DashboardUiEvent.AddPurchaseClicked) },
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight(),
                                accentContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                accentContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                            BentoActionTile(
                                title = stringResource(R.string.dashboard_tile_refund_title),
                                subtitle = stringResource(R.string.dashboard_tile_refund_sub),
                                icon = Icons.Outlined.AccountBalanceWallet,
                                onClick = { onEvent(DashboardUiEvent.AddRefundClicked) },
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight(),
                                accentContainerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                accentContentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                            )
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Max),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            BentoActionTile(
                                title = stringResource(R.string.dashboard_tile_claim_title),
                                subtitle = stringResource(R.string.dashboard_tile_claim_sub),
                                icon = Icons.Outlined.Description,
                                onClick = onPrepareFollowUp,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight(),
                                accentContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                accentContentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            )
                            BentoActionTile(
                                title = stringResource(R.string.dashboard_tile_maint_title),
                                subtitle = stringResource(R.string.dashboard_tile_maint_sub),
                                icon = Icons.Outlined.Build,
                                onClick = onOpenMaintenance,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight(),
                                accentContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                                accentContentColor = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }

                // Recent purchases
                if (summary.recentPurchases.isNotEmpty()) {
                    item {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp),
                            shape = RoundedCornerShape(26.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.96f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.42f)),
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Text("Recent purchases", style = MaterialTheme.typography.titleMedium)
                                summary.recentPurchases.forEach { p ->
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainer,
                                        onClick = { onOpenPurchase(p.id) },
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 12.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(p.name, style = MaterialTheme.typography.bodyLarge)
                                                Text(p.purchaseDate.formatMedium(), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                            p.amount?.let { Text(it.format(), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary) }
                                            Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                item {
                    VaultStatusStrip(
                        text = stringResource(R.string.dashboard_privacy_strip),
                        modifier = Modifier.padding(horizontal = 20.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun MiniStatPill(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.96f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.42f)),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(value, style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Preview(name = "Dashboard Expressive Light")
@Composable
private fun DashboardEmptyPreview() {
    ClaimMateTheme(themePreference = ThemePreference.LIGHT, dynamicColor = false) {
        DashboardScreen(
            uiState = DashboardUiState(isLoading = false, summary = DashboardSummary()),
            onEvent = {},
        )
    }
}
