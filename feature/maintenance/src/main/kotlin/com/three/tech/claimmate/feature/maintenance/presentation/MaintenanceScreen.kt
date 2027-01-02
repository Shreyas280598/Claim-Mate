package com.three.tech.claimmate.feature.maintenance.presentation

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.three.tech.claimmate.core.designsystem.component.BlueprintFeatureRow
import com.three.tech.claimmate.core.designsystem.component.DatePickerField
import com.three.tech.claimmate.core.designsystem.component.ExpressiveBackHeader
import com.three.tech.claimmate.core.designsystem.component.ExpressiveBackdrop
import com.three.tech.claimmate.core.designsystem.component.LoadingStateView
import com.three.tech.claimmate.core.designsystem.component.ReceiptDivider
import com.three.tech.claimmate.core.designsystem.component.formatMedium
import com.three.tech.claimmate.core.model.MaintenanceSchedule
import com.three.tech.claimmate.core.model.Purchase
import com.three.tech.claimmate.core.model.RecurrenceUnit
import com.three.tech.claimmate.feature.maintenance.R
import java.time.LocalDate

@Composable
fun MaintenanceRouteScreen(
    onBack: () -> Unit,
    viewModel: MaintenanceViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var showAddDialog by remember { mutableStateOf(false) }
    var completingSchedule by remember { mutableStateOf<MaintenanceSchedule?>(null) }

    LaunchedEffect(viewModel) {
        viewModel.messages.collect { snackbarHostState.showSnackbar(it) }
    }

    ExpressiveBackdrop {
        if (uiState.isLoading) {
            LoadingStateView(contentDescription = stringResource(R.string.maintenance_title))
        } else {
            val purchasesById = uiState.purchases.associateBy { it.id }
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .navigationBarsPadding(),
                contentPadding = PaddingValues(bottom = 36.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                item {
                    ExpressiveBackHeader(
                        title = stringResource(R.string.maintenance_title),
                        subtitle = "Calendar-accurate recurring upkeep and service logs.",
                        backContentDescription = stringResource(R.string.maintenance_back),
                        onBack = onBack,
                    )
                }

                item {
                    Button(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp)
                            .height(52.dp),
                        shape = CircleShape,
                        enabled = uiState.purchases.isNotEmpty(),
                        onClick = { showAddDialog = true },
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(if (uiState.purchases.isEmpty()) "Add a purchase first" else "Add maintenance schedule")
                    }
                }

                if (uiState.schedules.isEmpty()) {
                    item {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp),
                            shape = RoundedCornerShape(26.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.96f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
                        ) {
                            BlueprintFeatureRow(
                                icon = Icons.Outlined.Build,
                                title = "No active schedules",
                                description = "Set filter changes, AC servicing, or annual checks with calendar-accurate monthly or yearly intervals.",
                                modifier = Modifier.padding(20.dp),
                            )
                        }
                    }
                } else {
                    items(uiState.schedules, key = { it.id }) { schedule ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp),
                            shape = RoundedCornerShape(24.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.96f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.42f)),
                        ) {
                            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(schedule.title, style = MaterialTheme.typography.titleMedium)
                                        Text(
                                            text = purchasesById[schedule.purchaseId]?.name ?: "Purchase",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    IconButton(onClick = { viewModel.deleteSchedule(schedule.id) }) {
                                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete schedule")
                                    }
                                }
                                Text(
                                    text = "Next due: ${schedule.nextScheduledDate?.formatMedium() ?: "Unset"}" +
                                        (schedule.recurrence?.let { " • Every ${it.interval} ${it.unit.name.lowercase()}" } ?: " • One-time"),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Button(
                                    shape = CircleShape,
                                    onClick = { completingSchedule = schedule },
                                ) {
                                    Icon(Icons.Outlined.CheckCircle, contentDescription = null)
                                    Spacer(Modifier.width(6.dp))
                                    Text("Mark completed")
                                }
                            }
                        }
                    }
                }

                if (uiState.history.isNotEmpty()) {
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
                                Text("Service history (${uiState.history.size})", style = MaterialTheme.typography.titleMedium)
                                uiState.history.forEach { rec ->
                                    Text(
                                        text = "${rec.performedDate.formatMedium()} • ${purchasesById[rec.purchaseId]?.name ?: "Product"}",
                                        style = MaterialTheme.typography.labelLarge,
                                    )
                                    rec.provider?.let { Text("Provider: $it", style = MaterialTheme.typography.bodyMedium) }
                                    rec.notes?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                                    ReceiptDivider()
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

    if (showAddDialog) {
        AddScheduleDialog(
            purchases = uiState.purchases,
            defaultPurchaseId = uiState.filterPurchaseId ?: uiState.purchases.firstOrNull()?.id.orEmpty(),
            onDismiss = { showAddDialog = false },
            onSave = { pId, title, date, interval, unit, notes ->
                showAddDialog = false
                viewModel.saveSchedule(pId, title, date, interval, unit, notes)
            },
        )
    }

    completingSchedule?.let { schedule ->
        CompleteServiceDialog(
            scheduleTitle = schedule.title,
            onDismiss = { completingSchedule = null },
            onConfirm = { date, provider, notes ->
                completingSchedule = null
                viewModel.completeSchedule(schedule, date, provider, notes)
            },
        )
    }
}

@Composable
private fun AddScheduleDialog(
    purchases: List<Purchase>,
    defaultPurchaseId: String,
    onDismiss: () -> Unit,
    onSave: (String, String, LocalDate?, Int?, RecurrenceUnit?, String?) -> Unit,
) {
    var selectedPurchaseId by remember { mutableStateOf(defaultPurchaseId) }
    var title by remember { mutableStateOf("") }
    var nextDate by remember { mutableStateOf<LocalDate?>(LocalDate.now().plusMonths(3)) }
    var unit by remember { mutableStateOf<RecurrenceUnit?>(RecurrenceUnit.MONTHS) }
    var intervalText by remember { mutableStateOf("6") }
    var notes by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add maintenance schedule") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    purchases.forEach { p ->
                        FilterChip(
                            selected = selectedPurchaseId == p.id,
                            onClick = { selectedPurchaseId = p.id },
                            label = { Text(p.name) },
                        )
                    }
                }
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Service title *") }, singleLine = true)
                DatePickerField("Next due date", nextDate, { nextDate = it }, clearable = true)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    FilterChip(selected = unit == null, onClick = { unit = null }, label = { Text("One-time") })
                    RecurrenceUnit.entries.forEach { u ->
                        FilterChip(
                            selected = unit == u,
                            onClick = { unit = u },
                            label = { Text(u.name.lowercase().replaceFirstChar { it.uppercase() }) },
                        )
                    }
                }
                if (unit != null) {
                    OutlinedTextField(
                        value = intervalText,
                        onValueChange = { intervalText = it.filter(Char::isDigit) },
                        label = { Text("Repeat every (${unit!!.name.lowercase()})") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                    )
                }
                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Notes") }, singleLine = true)
            }
        },
        confirmButton = {
            Button(
                enabled = title.isNotBlank() && selectedPurchaseId.isNotBlank(),
                onClick = { onSave(selectedPurchaseId, title, nextDate, intervalText.toIntOrNull(), unit, notes) },
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
private fun CompleteServiceDialog(
    scheduleTitle: String,
    onDismiss: () -> Unit,
    onConfirm: (LocalDate, String?, String?) -> Unit,
) {
    var date by remember { mutableStateOf(LocalDate.now()) }
    var provider by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Complete $scheduleTitle") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                DatePickerField("Performed date", date, { d -> if (d != null) date = d })
                OutlinedTextField(value = provider, onValueChange = { provider = it }, label = { Text("Service provider (optional)") }, singleLine = true)
                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Notes (optional)") }, singleLine = true)
            }
        },
        confirmButton = {
            Button(onClick = { onConfirm(date, provider, notes) }) { Text("Log service") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
