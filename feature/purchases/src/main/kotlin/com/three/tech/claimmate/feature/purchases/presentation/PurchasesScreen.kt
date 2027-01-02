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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.AssignmentReturn
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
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
import com.three.tech.claimmate.core.designsystem.component.StatusBadge
import com.three.tech.claimmate.core.designsystem.component.StatusTone
import com.three.tech.claimmate.core.designsystem.component.formatMedium
import com.three.tech.claimmate.core.designsystem.theme.ClaimMateTheme
import com.three.tech.claimmate.core.model.WarrantyStatus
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
                else -> viewModel.onEvent(event)
            }
        },
    )
}

@Composable
fun PurchasesScreen(
    uiState: PurchasesUiState,
    onEvent: (PurchasesUiEvent) -> Unit,
) {
    val filters = listOf(
        PurchaseFilter.ALL to R.string.purchases_filter_all,
        PurchaseFilter.WARRANTY to R.string.purchases_filter_warranty,
        PurchaseFilter.RETURNS to R.string.purchases_filter_returns,
        PurchaseFilter.ARCHIVED to R.string.purchases_filter_archived,
    )

    ExpressiveBackdrop {
        if (uiState.isLoading) {
            LoadingStateView(contentDescription = stringResource(R.string.purchases_title))
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = FloatingDockBottomPadding),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                item {
                    EditorialHeader(
                        title = stringResource(R.string.purchases_title),
                        subtitle = stringResource(R.string.purchases_subtitle),
                        badgeLabel = stringResource(R.string.purchases_count_badge, uiState.totalCount),
                    )
                }

                if (uiState.totalCount > 0 || uiState.query.isNotEmpty()) {
                    item {
                        OutlinedTextField(
                            value = uiState.query,
                            onValueChange = { onEvent(PurchasesUiEvent.QueryChanged(it)) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp),
                            singleLine = true,
                            shape = CircleShape,
                            placeholder = { Text("Search name, store, model, invoice...") },
                            leadingIcon = {
                                Icon(Icons.Outlined.Search, contentDescription = null)
                            },
                            trailingIcon = {
                                if (uiState.query.isNotEmpty()) {
                                    IconButton(onClick = { onEvent(PurchasesUiEvent.QueryChanged("")) }) {
                                        Icon(Icons.Outlined.Close, contentDescription = "Clear search")
                                    }
                                }
                            },
                        )
                    }
                }

                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        filters.forEach { (filter, labelRes) ->
                            FilterChip(
                                selected = uiState.filter == filter,
                                onClick = { onEvent(PurchasesUiEvent.FilterSelected(filter)) },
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

                if (uiState.items.isEmpty()) {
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
                                        text = if (uiState.query.isNotBlank() || uiState.filter != PurchaseFilter.ALL) {
                                            "No matching products"
                                        } else {
                                            stringResource(R.string.purchases_empty_title)
                                        },
                                        style = MaterialTheme.typography.headlineMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        text = if (uiState.query.isNotBlank() || uiState.filter != PurchaseFilter.ALL) {
                                            "Try clearing your search or choosing another filter pill."
                                        } else {
                                            stringResource(R.string.purchases_empty_body)
                                        },
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }

                                if (uiState.query.isBlank() && uiState.filter == PurchaseFilter.ALL) {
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
                    }
                } else {
                    items(uiState.items, key = { it.purchase.id }) { item ->
                        PurchaseItemCard(
                            item = item,
                            onClick = { onEvent(PurchasesUiEvent.PurchaseClicked(item.purchase.id)) },
                            modifier = Modifier.padding(horizontal = 20.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PurchaseItemCard(
    item: PurchaseListItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val purchase = item.purchase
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
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = purchase.name,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = buildString {
                            append(purchase.purchaseDate.formatMedium())
                            purchase.retailer?.takeIf { it.isNotBlank() }?.let { append(" • $it") }
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                purchase.amount?.let { money ->
                    Text(
                        text = money.format(),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            if (item.bestWarrantyStatus != WarrantyStatus.UNKNOWN || item.activeReturnStatus != null || purchase.isArchived) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (purchase.isArchived) {
                        StatusBadge("Archived", StatusTone.NEUTRAL)
                    }
                    when (item.bestWarrantyStatus) {
                        WarrantyStatus.ACTIVE -> StatusBadge("Warranty active", StatusTone.POSITIVE)
                        WarrantyStatus.EXPIRING_SOON -> StatusBadge("Warranty expiring", StatusTone.WARNING)
                        WarrantyStatus.EXPIRED -> StatusBadge("Warranty expired", StatusTone.CRITICAL)
                        WarrantyStatus.UPCOMING -> StatusBadge("Upcoming warranty", StatusTone.NEUTRAL)
                        WarrantyStatus.UNKNOWN -> Unit
                    }
                    item.activeReturnStatus?.let {
                        StatusBadge("Return: ${it.name.lowercase().replace('_', ' ')}", StatusTone.WARNING)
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
