package com.three.tech.claimmate.feature.refunds.presentation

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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.three.tech.claimmate.core.designsystem.component.ConfirmationDialog
import com.three.tech.claimmate.core.designsystem.component.DatePickerField
import com.three.tech.claimmate.core.designsystem.component.ExpressiveBackHeader
import com.three.tech.claimmate.core.designsystem.component.ExpressiveBackdrop
import com.three.tech.claimmate.core.designsystem.component.LoadingStateView
import com.three.tech.claimmate.core.designsystem.component.ReceiptDivider
import com.three.tech.claimmate.core.designsystem.component.StatusBadge
import com.three.tech.claimmate.core.designsystem.component.StatusTone
import com.three.tech.claimmate.core.designsystem.component.VaultHeroCard
import com.three.tech.claimmate.core.designsystem.component.formatMedium
import com.three.tech.claimmate.core.model.RefundLifecycleOverride
import com.three.tech.claimmate.core.model.RefundLifecycleStatus
import java.time.LocalDate

@Composable
fun RefundDetailRouteScreen(
    onBack: () -> Unit,
    onEditRefund: (String) -> Unit,
    onDraftFollowUp: (refundId: String, purchaseId: String?) -> Unit,
    viewModel: RefundDetailViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var showReceiptDialog by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var pendingOverride by remember { mutableStateOf<RefundLifecycleOverride?>(null) }

    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                RefundDetailEffect.Deleted -> onBack()
                is RefundDetailEffect.Message -> snackbarHostState.showSnackbar(effect.text)
            }
        }
    }

    ExpressiveBackdrop {
        val refund = uiState.refund
        when {
            uiState.isLoading -> LoadingStateView(contentDescription = "Loading refund")
            refund == null -> {
                ExpressiveBackHeader("Not found", "Back", onBack, subtitle = "This refund may have been deleted.")
            }
            else -> {
                val progress = if (refund.expectedAmount.amountMinor > 0L) {
                    ((uiState.received?.amountMinor ?: 0L).toFloat() / refund.expectedAmount.amountMinor.toFloat()).coerceIn(0f, 1f)
                } else {
                    0f
                }
                val tone = when {
                    uiState.isOverdue -> StatusTone.CRITICAL
                    uiState.status == RefundLifecycleStatus.RECEIVED -> StatusTone.POSITIVE
                    uiState.status == RefundLifecycleStatus.REJECTED || uiState.status == RefundLifecycleStatus.CANCELLED -> StatusTone.NEUTRAL
                    else -> StatusTone.WARNING
                }
                val isActive = uiState.status == RefundLifecycleStatus.PENDING ||
                    uiState.status == RefundLifecycleStatus.PROCESSING ||
                    uiState.status == RefundLifecycleStatus.PARTIALLY_RECEIVED

                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .navigationBarsPadding(),
                    contentPadding = PaddingValues(bottom = 40.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    item {
                        ExpressiveBackHeader(
                            title = refund.merchant,
                            subtitle = "Requested ${refund.requestDate.formatMedium()}" +
                                (refund.expectedDate?.let { " • Expected ${it.formatMedium()}" } ?: ""),
                            backContentDescription = "Back",
                            onBack = onBack,
                        )
                    }

                    item {
                        VaultHeroCard(modifier = Modifier.padding(horizontal = 20.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "Outstanding",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f),
                                )
                                StatusBadge(
                                    label = if (uiState.isOverdue) "Overdue" else uiState.status.name.lowercase().replace('_', ' '),
                                    tone = tone,
                                )
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = uiState.outstanding?.format() ?: refund.expectedAmount.format(),
                                style = MaterialTheme.typography.displaySmall,
                            )
                            Text(
                                text = "Received ${uiState.received?.format() ?: "0"} of ${refund.expectedAmount.format()}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f),
                            )
                            Spacer(Modifier.height(10.dp))
                            LinearProgressIndicator(
                                progress = { progress },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(CircleShape),
                                color = MaterialTheme.colorScheme.onPrimary,
                                trackColor = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.25f),
                            )
                            Spacer(Modifier.height(14.dp))
                            ReceiptDivider(color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.28f))
                            Spacer(Modifier.height(14.dp))
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                if (isActive) {
                                    Button(
                                        shape = CircleShape,
                                        onClick = { showReceiptDialog = true },
                                    ) {
                                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Record receipt")
                                    }
                                }
                                OutlinedButton(
                                    shape = CircleShape,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.5f)),
                                    onClick = { onDraftFollowUp(refund.id, refund.purchaseId) },
                                ) {
                                    Icon(Icons.Outlined.Description, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Follow-up", color = MaterialTheme.colorScheme.onPrimary)
                                }
                                OutlinedButton(
                                    shape = CircleShape,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.5f)),
                                    onClick = { onEditRefund(refund.id) },
                                ) {
                                    Icon(Icons.Outlined.Edit, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Edit", color = MaterialTheme.colorScheme.onPrimary)
                                }
                                OutlinedButton(
                                    shape = CircleShape,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.5f)),
                                    onClick = { showDeleteDialog = true },
                                ) {
                                    Icon(Icons.Outlined.DeleteOutline, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Delete", color = MaterialTheme.colorScheme.onPrimary)
                                }
                            }
                        }
                    }

                    // Lifecycle override chips
                    item {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp),
                            shape = RoundedCornerShape(24.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.96f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.42f)),
                        ) {
                            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("Status actions", style = MaterialTheme.typography.titleMedium)
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    FilterChip(
                                        selected = refund.lifecycleOverride == RefundLifecycleOverride.NONE,
                                        onClick = { viewModel.updateLifecycleOverride(RefundLifecycleOverride.NONE) },
                                        label = { Text("Active") },
                                    )
                                    FilterChip(
                                        selected = refund.lifecycleOverride == RefundLifecycleOverride.PROCESSING,
                                        onClick = { viewModel.updateLifecycleOverride(RefundLifecycleOverride.PROCESSING) },
                                        label = { Text("Processing") },
                                    )
                                    FilterChip(
                                        selected = refund.lifecycleOverride == RefundLifecycleOverride.REJECTED,
                                        onClick = { pendingOverride = RefundLifecycleOverride.REJECTED },
                                        label = { Text("Rejected") },
                                    )
                                    FilterChip(
                                        selected = refund.lifecycleOverride == RefundLifecycleOverride.CANCELLED,
                                        onClick = { pendingOverride = RefundLifecycleOverride.CANCELLED },
                                        label = { Text("Cancelled") },
                                    )
                                }
                                refund.orderReference?.let { Text("Order ref: $it", style = MaterialTheme.typography.bodyMedium) }
                                refund.refundReference?.let { Text("Refund ref: $it", style = MaterialTheme.typography.bodyMedium) }
                                refund.notes?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                            }
                        }
                    }

                    // Receipts list
                    item {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp),
                            shape = RoundedCornerShape(24.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.96f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.42f)),
                        ) {
                            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text("Verified receipts (${uiState.receipts.size})", style = MaterialTheme.typography.titleMedium)
                                    if (isActive) {
                                        TextButton(onClick = { showReceiptDialog = true }) { Text("Add") }
                                    }
                                }
                                if (uiState.receipts.isEmpty()) {
                                    Text("No payments recorded yet. Log each payment only after you confirm receipt.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                } else {
                                    uiState.receipts.forEach { r ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = r.receivedAmount.format(),
                                                    style = MaterialTheme.typography.titleMedium,
                                                    textDecoration = if (r.isReversed) TextDecoration.LineThrough else TextDecoration.None,
                                                )
                                                Text(
                                                    text = "${r.receiptDate.formatMedium()}" + (if (r.isReversed) " • Reversed" else "") + (r.note?.let { " • $it" } ?: ""),
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                            if (!r.isReversed) {
                                                TextButton(onClick = { viewModel.reverseReceipt(r.id) }) { Text("Reverse") }
                                            }
                                        }
                                        ReceiptDivider()
                                    }
                                }
                            }
                        }
                    }

                    // Follow-up history
                    if (uiState.followUps.isNotEmpty()) {
                        item {
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp),
                                shape = RoundedCornerShape(24.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.96f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.42f)),
                            ) {
                                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("Follow-up log (${uiState.followUps.size})", style = MaterialTheme.typography.titleMedium)
                                    uiState.followUps.forEach { f ->
                                        Text("${f.contactDate.formatMedium()} • ${f.contactStatus.name.lowercase().replace('_', ' ')}", style = MaterialTheme.typography.labelLarge)
                                        Text(f.subject, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(16.dp),
        )
    }

    if (showReceiptDialog) {
        RecordReceiptDialog(
            currencyCode = uiState.refund?.expectedAmount?.currencyCode ?: "INR",
            maxHint = uiState.outstanding?.format(),
            onDismiss = { showReceiptDialog = false },
            onSave = { amount, date, note ->
                showReceiptDialog = false
                viewModel.recordReceipt(amount, date, note)
            },
        )
    }

    pendingOverride?.let { override ->
        ConfirmationDialog(
            title = "Mark refund ${override.name.lowercase()}?",
            message = "This removes it from active outstanding totals while preserving your receipt history. Pending reminders will be cancelled.",
            confirmLabel = "Confirm",
            dismissLabel = "Cancel",
            onConfirm = {
                pendingOverride = null
                viewModel.updateLifecycleOverride(override)
            },
            onDismiss = { pendingOverride = null },
        )
    }

    if (showDeleteDialog) {
        ConfirmationDialog(
            title = "Delete refund?",
            message = "This deletes the refund record, its receipt entries, and any pending reminders.",
            confirmLabel = "Delete",
            dismissLabel = "Cancel",
            isDestructive = true,
            onConfirm = {
                showDeleteDialog = false
                viewModel.deleteRefund()
            },
            onDismiss = { showDeleteDialog = false },
        )
    }
}

@Composable
private fun RecordReceiptDialog(
    currencyCode: String,
    maxHint: String?,
    onDismiss: () -> Unit,
    onSave: (String, LocalDate, String) -> Unit,
) {
    var amount by remember { mutableStateOf("") }
    var date by remember { mutableStateOf(LocalDate.now()) }
    var note by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Record received amount") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                maxHint?.let {
                    Text("Remaining outstanding: $it", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                OutlinedTextField(
                    value = amount,
                    onValueChange = { amount = it },
                    label = { Text("Amount ($currencyCode) *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                )
                DatePickerField("Receipt date", date, { d -> if (d != null) date = d })
                OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("Note (optional)") }, singleLine = true)
            }
        },
        confirmButton = {
            Button(onClick = { onSave(amount, date, note) }) { Text("Confirm receipt") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
