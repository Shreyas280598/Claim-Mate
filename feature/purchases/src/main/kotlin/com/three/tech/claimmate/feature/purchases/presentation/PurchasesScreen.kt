package com.three.tech.claimmate.feature.purchases.presentation

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.AssignmentReturn
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.three.tech.claimmate.core.designsystem.component.BlueprintFeatureRow
import com.three.tech.claimmate.core.designsystem.component.EditorialHeader
import com.three.tech.claimmate.core.designsystem.component.ExpressiveBackdrop
import com.three.tech.claimmate.core.designsystem.component.FloatingDockBottomPadding
import com.three.tech.claimmate.core.designsystem.component.LoadingStateView
import com.three.tech.claimmate.core.designsystem.component.ReceiptDivider
import com.three.tech.claimmate.core.designsystem.theme.ClaimMateTheme
import com.three.tech.claimmate.feature.purchases.R

@Composable
fun PurchasesRouteScreen(
    onAddPurchase: () -> Unit,
    onPurchaseSelected: (String) -> Unit,
    viewModel: PurchasesViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    PurchasesScreen(
        uiState = uiState,
        onEvent = { event ->
            when (event) {
                PurchasesUiEvent.AddPurchaseClicked -> onAddPurchase()
                is PurchasesUiEvent.PurchaseClicked -> onPurchaseSelected(event.purchaseId)
            }
        },
    )
}

@Composable
fun PurchasesScreen(
    uiState: PurchasesUiState,
    onEvent: (PurchasesUiEvent) -> Unit,
) {
    var selectedFilterIndex by rememberSaveable { mutableIntStateOf(0) }
    val filters = listOf(
        R.string.purchases_filter_all,
        R.string.purchases_filter_warranty,
        R.string.purchases_filter_returns,
        R.string.purchases_filter_archived,
    )

    ExpressiveBackdrop {
        if (uiState.isLoading) {
            LoadingStateView(contentDescription = stringResource(R.string.purchases_title))
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = FloatingDockBottomPadding),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                item {
                    EditorialHeader(
                        title = stringResource(R.string.purchases_title),
                        subtitle = stringResource(R.string.purchases_subtitle),
                        badgeLabel = stringResource(R.string.purchases_count_badge, uiState.purchases.size),
                    )
                }

                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        filters.forEachIndexed { index, labelRes ->
                            FilterChip(
                                selected = selectedFilterIndex == index,
                                onClick = { selectedFilterIndex = index },
                                shape = CircleShape,
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                ),
                                label = { Text(text = stringResource(labelRes)) },
                            )
                        }
                    }
                }

                if (uiState.purchases.isEmpty()) {
                    item {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp),
                            shape = RoundedCornerShape(28.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.96f),
                            tonalElevation = 3.dp,
                            border = BorderStroke(
                                width = 1.dp,
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                            ),
                        ) {
                            Column(
                                modifier = Modifier.padding(22.dp),
                                verticalArrangement = Arrangement.spacedBy(16.dp),
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = stringResource(R.string.purchases_empty_title),
                                        style = MaterialTheme.typography.headlineMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        text = stringResource(R.string.purchases_empty_body),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }

                                ReceiptDivider()

                                BlueprintFeatureRow(
                                    icon = Icons.AutoMirrored.Outlined.ReceiptLong,
                                    title = stringResource(R.string.purchases_bp_invoice_title),
                                    description = stringResource(R.string.purchases_bp_invoice_desc),
                                )
                                BlueprintFeatureRow(
                                    icon = Icons.Outlined.VerifiedUser,
                                    title = stringResource(R.string.purchases_bp_warranty_title),
                                    description = stringResource(R.string.purchases_bp_warranty_desc),
                                )
                                BlueprintFeatureRow(
                                    icon = Icons.AutoMirrored.Outlined.AssignmentReturn,
                                    title = stringResource(R.string.purchases_bp_return_title),
                                    description = stringResource(R.string.purchases_bp_return_desc),
                                )

                                Spacer(modifier = Modifier.height(2.dp))
                                Button(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(52.dp),
                                    shape = CircleShape,
                                    onClick = { onEvent(PurchasesUiEvent.AddPurchaseClicked) },
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Add,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(text = stringResource(R.string.purchases_add))
                                }
                            }
                        }
                    }
                } else {
                    item {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp),
                            shape = RoundedCornerShape(24.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                        ) {
                            Text(
                                text = stringResource(R.string.purchases_count_badge, uiState.purchases.size),
                                style = MaterialTheme.typography.titleMedium,
                                modifier = Modifier.padding(20.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Preview(name = "Purchases Expressive")
@Composable
private fun PurchasesEmptyPreview() {
    ClaimMateTheme(dynamicColor = false) {
        PurchasesScreen(
            uiState = PurchasesUiState(isLoading = false),
            onEvent = {},
        )
    }
}
