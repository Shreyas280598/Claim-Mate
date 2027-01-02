package com.three.tech.claimmate.feature.purchases.presentation

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.AttachFile
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Unarchive
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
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
import com.three.tech.claimmate.core.model.DerivedReturnDisplayStatus
import com.three.tech.claimmate.core.model.ReturnLifecycleStatus
import com.three.tech.claimmate.core.model.WarrantyCoverageType
import com.three.tech.claimmate.core.model.WarrantyStatus
import java.time.LocalDate

@Composable
fun PurchaseDetailRouteScreen(
    onBack: () -> Unit,
    onEditPurchase: (String) -> Unit,
    onCreateLinkedRefund: (purchaseId: String, returnId: String?, merchant: String?) -> Unit,
    onOpenRefund: (String) -> Unit,
    onDraftComplaint: (purchaseId: String) -> Unit,
    onOpenMaintenance: (purchaseId: String) -> Unit,
    viewModel: PurchaseDetailViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    var showDeleteDialog by remember { mutableStateOf(false) }
    var showAddWarrantyDialog by remember { mutableStateOf(false) }
    var showAddReturnDialog by remember { mutableStateOf(false) }

    val docPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri -> uri?.let { viewModel.attachDocumentFromUri(it.toString()) } }

    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                PurchaseDetailEffect.Deleted -> onBack()
                is PurchaseDetailEffect.Message -> snackbarHostState.showSnackbar(effect.text)
                is PurchaseDetailEffect.ShareAttachment -> {
                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                        type = effect.mimeType
                        putExtra(Intent.EXTRA_STREAM, effect.contentUri.toUri())
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    context.startActivity(Intent.createChooser(shareIntent, effect.displayName))
                }
            }
        }
    }

    ExpressiveBackdrop {
        val purchase = uiState.purchase
        when {
            uiState.isLoading -> LoadingStateView(contentDescription = "Loading product")
            purchase == null -> {
                Column(modifier = Modifier.fillMaxSize()) {
                    ExpressiveBackHeader(
                        title = "Not found",
                        subtitle = "This purchase may have been deleted.",
                        backContentDescription = "Back",
                        onBack = onBack,
                    )
                }
            }
            else -> {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .navigationBarsPadding(),
                    contentPadding = PaddingValues(bottom = 40.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    item {
                        ExpressiveBackHeader(
                            title = purchase.name,
                            subtitle = buildString {
                                append(purchase.purchaseDate.formatMedium())
                                purchase.retailer?.takeIf { it.isNotBlank() }?.let { append(" • $it") }
                            },
                            backContentDescription = "Back",
                            onBack = onBack,
                        )
                    }

                    // Hero summary + actions
                    item {
                        VaultHeroCard(modifier = Modifier.padding(horizontal = 20.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = purchase.amount?.format() ?: "No price recorded",
                                    style = MaterialTheme.typography.headlineMedium,
                                )
                                if (purchase.isArchived) {
                                    StatusBadge("Archived", StatusTone.NEUTRAL)
                                }
                            }
                            purchase.orderReference?.let {
                                Text("Order: $it", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f))
                            }
                            purchase.invoiceNumber?.let {
                                Text("Invoice: $it", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f))
                            }
                            Spacer(Modifier.height(14.dp))
                            ReceiptDivider(color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.3f))
                            Spacer(Modifier.height(12.dp))
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                OutlinedButton(
                                    shape = CircleShape,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.5f)),
                                    onClick = { onEditPurchase(purchase.id) },
                                ) {
                                    Icon(Icons.Outlined.Edit, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Edit", color = MaterialTheme.colorScheme.onPrimary)
                                }
                                OutlinedButton(
                                    shape = CircleShape,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.5f)),
                                    onClick = viewModel::toggleArchive,
                                ) {
                                    Icon(
                                        if (purchase.isArchived) Icons.Outlined.Unarchive else Icons.Outlined.Archive,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(if (purchase.isArchived) "Restore" else "Archive", color = MaterialTheme.colorScheme.onPrimary)
                                }
                                OutlinedButton(
                                    shape = CircleShape,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.5f)),
                                    onClick = { onDraftComplaint(purchase.id) },
                                ) {
                                    Icon(Icons.Outlined.Description, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Follow-up", color = MaterialTheme.colorScheme.onPrimary)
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

                    // Metadata card if present
                    val hasMeta = listOf(purchase.category, purchase.brand, purchase.model, purchase.serialNumber, purchase.notes)
                        .any { !it.isNullOrBlank() }
                    if (hasMeta) {
                        item {
                            DetailSectionCard(title = "Details") {
                                purchase.category?.let { Text("Category: $it", style = MaterialTheme.typography.bodyMedium) }
                                purchase.brand?.let { Text("Brand: $it", style = MaterialTheme.typography.bodyMedium) }
                                purchase.model?.let { Text("Model: $it", style = MaterialTheme.typography.bodyMedium) }
                                purchase.serialNumber?.let { Text("Serial: $it", style = MaterialTheme.typography.bodyMedium) }
                                purchase.notes?.let { Text("Notes: $it", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                            }
                        }
                    }

                    // Attachments section
                    item {
                        DetailSectionCard(
                            title = "Invoices & attachments (${uiState.attachments.size})",
                            actionLabel = "Attach",
                            onAction = { docPicker.launch(arrayOf("application/pdf", "image/*")) },
                        ) {
                            if (uiState.attachments.isEmpty()) {
                                Text("No documents attached yet.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            } else {
                                uiState.attachments.forEach { attachment ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Icon(Icons.Outlined.AttachFile, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(8.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(attachment.originalName, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodyMedium)
                                            Text("${(attachment.byteSize / 1024).coerceAtLeast(1)} KB • ${attachment.mimeType}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        IconButton(onClick = { viewModel.shareAttachment(attachment) }) {
                                            Icon(Icons.Outlined.Share, contentDescription = "Share attachment")
                                        }
                                        IconButton(onClick = { viewModel.removeAttachment(attachment.id) }) {
                                            Icon(Icons.Outlined.DeleteOutline, contentDescription = "Remove attachment")
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Warranties section
                    item {
                        DetailSectionCard(
                            title = "Warranties (${uiState.warranties.size})",
                            actionLabel = "Add",
                            onAction = { showAddWarrantyDialog = true },
                        ) {
                            if (uiState.warranties.isEmpty()) {
                                Text("No confirmed warranty recorded. Add only dates from your bill or warranty card.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            } else {
                                uiState.warranties.forEach { item ->
                                    val w = item.warranty
                                    val tone = when (item.status) {
                                        WarrantyStatus.ACTIVE -> StatusTone.POSITIVE
                                        WarrantyStatus.EXPIRING_SOON -> StatusTone.WARNING
                                        WarrantyStatus.EXPIRED -> StatusTone.CRITICAL
                                        else -> StatusTone.NEUTRAL
                                    }
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Text(w.coverageType.name.lowercase().replaceFirstChar { it.uppercase() }, style = MaterialTheme.typography.titleMedium)
                                            StatusBadge(item.status.name.lowercase().replace('_', ' '), tone)
                                        }
                                        Text(
                                            text = "Expiry: ${w.confirmedEndDate?.formatMedium() ?: "Unknown"}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                                            TextButton(onClick = { viewModel.deleteWarranty(w.id) }) { Text("Remove") }
                                        }
                                    }
                                    ReceiptDivider()
                                }
                            }
                        }
                    }

                    // Returns section
                    item {
                        DetailSectionCard(
                            title = "Returns (${uiState.returns.size})",
                            actionLabel = "Add",
                            onAction = { showAddReturnDialog = true },
                        ) {
                            if (uiState.returns.isEmpty()) {
                                Text("No return window tracked.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            } else {
                                uiState.returns.forEach { item ->
                                    val r = item.record
                                    val tone = when (item.derivedStatus) {
                                        DerivedReturnDisplayStatus.COMPLETED -> StatusTone.POSITIVE
                                        DerivedReturnDisplayStatus.MISSED_DEADLINE,
                                        DerivedReturnDisplayStatus.REJECTED,
                                        -> StatusTone.CRITICAL
                                        DerivedReturnDisplayStatus.CANCELLED -> StatusTone.NEUTRAL
                                        else -> StatusTone.WARNING
                                    }
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Text("Return deadline: ${r.eligibilityDeadline?.formatMedium() ?: "Unset"}", style = MaterialTheme.typography.bodyMedium)
                                            StatusBadge(item.derivedStatus.name.lowercase().replace('_', ' '), tone)
                                        }
                                        if (item.nextAllowed.isNotEmpty()) {
                                            Row(
                                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            ) {
                                                item.nextAllowed.forEach { next ->
                                                    FilterChip(
                                                        selected = false,
                                                        onClick = { viewModel.transitionReturn(r, next) },
                                                        label = { Text("Mark ${next.name.lowercase().replace('_', ' ')}") },
                                                    )
                                                }
                                            }
                                        }
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            if (r.lifecycleStatus == ReturnLifecycleStatus.COMPLETED) {
                                                TextButton(onClick = {
                                                    onCreateLinkedRefund(purchase.id, r.id, purchase.retailer)
                                                }) {
                                                    Text("Create linked refund")
                                                }
                                            }
                                            TextButton(onClick = { viewModel.deleteReturn(r.id) }) { Text("Remove") }
                                        }
                                    }
                                    ReceiptDivider()
                                }
                            }
                        }
                    }

                    // Linked refunds
                    item {
                        DetailSectionCard(
                            title = "Linked refunds (${uiState.linkedRefunds.size})",
                            actionLabel = "Add",
                            onAction = { onCreateLinkedRefund(purchase.id, null, purchase.retailer) },
                        ) {
                            if (uiState.linkedRefunds.isEmpty()) {
                                Text("No refunds linked to this purchase.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            } else {
                                uiState.linkedRefunds.forEach { refund ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Icon(Icons.Outlined.AccountBalanceWallet, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(8.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(refund.merchant, style = MaterialTheme.typography.bodyMedium)
                                            Text("Expected ${refund.expectedAmount.format()}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        TextButton(onClick = { onOpenRefund(refund.id) }) { Text("Open") }
                                    }
                                }
                            }
                        }
                    }

                    // Maintenance shortcut
                    item {
                        DetailSectionCard(
                            title = "Maintenance (${uiState.maintenanceSchedules.size})",
                            actionLabel = "Manage",
                            onAction = { onOpenMaintenance(purchase.id) },
                        ) {
                            if (uiState.maintenanceSchedules.isEmpty()) {
                                Text("Track service dates and recurring upkeep.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            } else {
                                uiState.maintenanceSchedules.forEach { s ->
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Icon(Icons.Outlined.Build, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Text("${s.title} • ${s.nextScheduledDate?.formatMedium() ?: "Unscheduled"}", style = MaterialTheme.typography.bodyMedium)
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

    if (showDeleteDialog) {
        val hasRefunds = uiState.linkedRefunds.isNotEmpty()
        ConfirmationDialog(
            title = if (hasRefunds) "Delete purchase & unlink refunds?" else "Delete purchase?",
            message = if (hasRefunds) {
                "This purchase has ${uiState.linkedRefunds.size} linked refund(s). Deleting will unlink those refunds (keeping your refund records) and remove dependent warranties, returns, and unshared attachments."
            } else {
                "This will remove the purchase along with its warranties, returns, reminders, and unshared attachments."
            },
            confirmLabel = "Delete",
            dismissLabel = "Cancel",
            isDestructive = true,
            onConfirm = {
                showDeleteDialog = false
                viewModel.deletePurchase(unlinkRefundsFirst = hasRefunds)
            },
            onDismiss = { showDeleteDialog = false },
        )
    }

    if (showAddWarrantyDialog) {
        AddWarrantyDialog(
            defaultStart = uiState.purchase?.purchaseDate,
            onDismiss = { showAddWarrantyDialog = false },
            onSave = { type, start, months, end, notes ->
                showAddWarrantyDialog = false
                viewModel.addWarranty(type, start, months, end, notes)
            },
        )
    }

    if (showAddReturnDialog) {
        AddReturnDialog(
            onDismiss = { showAddReturnDialog = false },
            onSave = { deadline, note ->
                showAddReturnDialog = false
                viewModel.addReturn(deadline, note)
            },
        )
    }
}

@Composable
private fun DetailSectionCard(
    title: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.96f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.42f)),
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                if (actionLabel != null && onAction != null) {
                    TextButton(onClick = onAction) { Text(actionLabel) }
                }
            }
            content()
        }
    }
}

@Composable
private fun AddWarrantyDialog(
    defaultStart: LocalDate?,
    onDismiss: () -> Unit,
    onSave: (WarrantyCoverageType, LocalDate?, Int?, LocalDate?, String?) -> Unit,
) {
    var selectedType by remember { mutableStateOf(WarrantyCoverageType.MANUFACTURER) }
    var startDate by remember { mutableStateOf(defaultStart) }
    var durationText by remember { mutableStateOf("12") }
    var explicitEnd by remember { mutableStateOf<LocalDate?>(null) }
    var notes by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add warranty") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    WarrantyCoverageType.entries.forEach { type ->
                        FilterChip(
                            selected = selectedType == type,
                            onClick = { selectedType = type },
                            label = { Text(type.name.lowercase().replaceFirstChar { it.uppercase() }) },
                        )
                    }
                }
                DatePickerField("Start date", startDate, { startDate = it }, clearable = true)
                OutlinedTextField(
                    value = durationText,
                    onValueChange = { durationText = it.filter(Char::isDigit) },
                    label = { Text("Duration (months)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                )
                DatePickerField("Override expiry date", explicitEnd, { explicitEnd = it }, placeholder = "Auto from duration", clearable = true)
                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Coverage notes") }, singleLine = true)
            }
        },
        confirmButton = {
            Button(onClick = { onSave(selectedType, startDate, durationText.toIntOrNull(), explicitEnd, notes) }) {
                Text("Save")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
private fun AddReturnDialog(
    onDismiss: () -> Unit,
    onSave: (LocalDate?, String?) -> Unit,
) {
    var deadline by remember { mutableStateOf<LocalDate?>(null) }
    var note by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add return window") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                DatePickerField("Confirmed return deadline", deadline, { deadline = it }, clearable = true)
                OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("Merchant policy note") }, singleLine = true)
            }
        },
        confirmButton = {
            Button(onClick = { onSave(deadline, note) }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
