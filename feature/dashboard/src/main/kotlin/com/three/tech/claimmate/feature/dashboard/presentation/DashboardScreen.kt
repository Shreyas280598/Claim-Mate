package com.three.tech.claimmate.feature.dashboard.presentation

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.AddShoppingCart
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.rounded.Add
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
import com.three.tech.claimmate.core.designsystem.component.VaultHeroCard
import com.three.tech.claimmate.core.designsystem.component.VaultStatusStrip
import com.three.tech.claimmate.core.designsystem.theme.ClaimMateTheme
import com.three.tech.claimmate.core.model.ThemePreference
import com.three.tech.claimmate.feature.dashboard.R

@Composable
fun DashboardRouteScreen(
    onAddPurchase: () -> Unit,
    onAddRefund: () -> Unit,
    onPrepareFollowUp: () -> Unit = {},
    onOpenMaintenance: () -> Unit = {},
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
    )
}

@Composable
fun DashboardScreen(
    uiState: DashboardUiState,
    onEvent: (DashboardUiEvent) -> Unit,
    onPrepareFollowUp: () -> Unit = {},
    onOpenMaintenance: () -> Unit = {},
) {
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

                item {
                    VaultHeroCard(
                        modifier = Modifier.padding(horizontal = 20.dp),
                        usePrimaryGradient = true,
                    ) {
                        if (uiState.purchaseCount == 0) {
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
                            Text(
                                text = stringResource(R.string.dashboard_products_label),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.82f),
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = uiState.purchaseCount.toString(),
                                style = MaterialTheme.typography.displaySmall,
                            )
                            Text(
                                text = stringResource(
                                    R.string.dashboard_active_summary,
                                    uiState.purchaseCount,
                                ),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f),
                            )
                        }

                        Spacer(modifier = Modifier.height(18.dp))
                        ReceiptDivider(
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.28f),
                        )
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
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.dashboard_add_purchase),
                                    maxLines = 1,
                                )
                            }
                            OutlinedButton(
                                modifier = Modifier.weight(1f),
                                shape = CircleShape,
                                colors = ButtonDefaults.outlinedButtonColors(
                                    contentColor = MaterialTheme.colorScheme.onPrimary,
                                ),
                                border = androidx.compose.foundation.BorderStroke(
                                    width = 1.dp,
                                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.45f),
                                ),
                                onClick = { onEvent(DashboardUiEvent.AddRefundClicked) },
                            ) {
                                Text(
                                    text = stringResource(R.string.dashboard_add_refund),
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }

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

@Preview(name = "Dashboard Expressive Light")
@Composable
private fun DashboardEmptyPreview() {
    ClaimMateTheme(themePreference = ThemePreference.LIGHT, dynamicColor = false) {
        DashboardScreen(
            uiState = DashboardUiState(isLoading = false, purchaseCount = 0),
            onEvent = {},
        )
    }
}

@Preview(name = "Dashboard Expressive Dark")
@Composable
private fun DashboardDarkPreview() {
    ClaimMateTheme(themePreference = ThemePreference.DARK, dynamicColor = false) {
        Surface {
            DashboardScreen(
                uiState = DashboardUiState(isLoading = false, purchaseCount = 3),
                onEvent = {},
            )
        }
    }
}
