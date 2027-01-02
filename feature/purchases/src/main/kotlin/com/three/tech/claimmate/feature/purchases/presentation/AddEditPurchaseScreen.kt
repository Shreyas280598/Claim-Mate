package com.three.tech.claimmate.feature.purchases.presentation

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.three.tech.claimmate.core.designsystem.component.CurrencySelectorRow
import com.three.tech.claimmate.core.designsystem.component.DatePickerField
import com.three.tech.claimmate.core.designsystem.component.ExpressiveBackHeader
import com.three.tech.claimmate.core.designsystem.component.ExpressiveBackdrop
import com.three.tech.claimmate.core.designsystem.component.LoadingStateView
import com.three.tech.claimmate.core.designsystem.component.ReceiptDivider
import kotlinx.coroutines.launch

@Composable
fun AddEditPurchaseRouteScreen(
    onSaved: (String) -> Unit,
    onBack: () -> Unit,
    viewModel: AddEditPurchaseViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri -> uri?.let { viewModel.importFromUri(it.toString()) } }

    val pdfPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri -> uri?.let { viewModel.importFromUri(it.toString()) } }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture(),
    ) { success -> viewModel.onCameraCaptureResult(success) }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            scope.launch {
                val uriString = viewModel.prepareCameraCaptureUri() ?: return@launch
                cameraLauncher.launch(Uri.parse(uriString))
            }
        }
    }

    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is AddEditPurchaseEffect.Saved -> onSaved(effect.purchaseId)
                AddEditPurchaseEffect.Cancelled -> onBack()
            }
        }
    }

    ExpressiveBackdrop {
        if (uiState.isLoading) {
            LoadingStateView(contentDescription = "Loading purchase")
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .imePadding()
                    .navigationBarsPadding(),
                contentPadding = PaddingValues(bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                item {
                    ExpressiveBackHeader(
                        title = if (uiState.isEditing) "Edit purchase" else "Add purchase",
                        subtitle = "Import a bill for on-device OCR or enter details manually.",
                        backContentDescription = "Back",
                        onBack = viewModel::cancelAndCleanup,
                    )
                }

                // Document import actions
                item {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp),
                        shape = RoundedCornerShape(26.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.96f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Text(
                                text = "Attach invoice (on-device OCR)",
                                style = MaterialTheme.typography.titleMedium,
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                OutlinedButton(
                                    modifier = Modifier.weight(1f),
                                    shape = CircleShape,
                                    onClick = {
                                        photoPicker.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                        )
                                    },
                                ) {
                                    Icon(Icons.Outlined.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Photo", maxLines = 1)
                                }
                                OutlinedButton(
                                    modifier = Modifier.weight(1f),
                                    shape = CircleShape,
                                    onClick = {
                                        pdfPicker.launch(arrayOf("application/pdf", "image/*"))
                                    },
                                ) {
                                    Icon(Icons.Outlined.Description, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("PDF", maxLines = 1)
                                }
                                OutlinedButton(
                                    modifier = Modifier.weight(1f),
                                    shape = CircleShape,
                                    onClick = {
                                        val granted = ContextCompat.checkSelfPermission(
                                            context,
                                            Manifest.permission.CAMERA,
                                        ) == PackageManager.PERMISSION_GRANTED
                                        if (granted) {
                                            scope.launch {
                                                val uriString = viewModel.prepareCameraCaptureUri() ?: return@launch
                                                cameraLauncher.launch(Uri.parse(uriString))
                                            }
                                        } else {
                                            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                                        }
                                    },
                                ) {
                                    Icon(Icons.Outlined.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Scan", maxLines = 1)
                                }
                            }

                            uiState.stagedFiles.forEach { file ->
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Icon(Icons.Outlined.Description, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = "${file.originalName} (${(file.byteSize / 1024).coerceAtLeast(1)} KB)",
                                            style = MaterialTheme.typography.bodyMedium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f),
                                        )
                                        IconButton(onClick = { viewModel.removeStagedFile(file) }) {
                                            Icon(Icons.Outlined.Close, contentDescription = "Remove file", modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                            }

                            if (uiState.isScanningOcr) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                    Text("Scanning text locally...", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                                    TextButton(onClick = viewModel::cancelOcr) { Text("Cancel") }
                                }
                            }

                            uiState.duplicateWarning?.let { warning ->
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = MaterialTheme.colorScheme.tertiaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Icon(Icons.Outlined.WarningAmber, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Text(warning, style = MaterialTheme.typography.bodyMedium)
                                    }
                                }
                            }

                            uiState.ocrErrorMessage?.let { msg ->
                                Text(msg, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
                            }

                            uiState.ocrResult?.let { ocr ->
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Text("OCR candidates found — confirm before saving", style = MaterialTheme.typography.labelLarge)
                                        }
                                        ocr.candidateMerchant?.let { Text("Store: $it", style = MaterialTheme.typography.bodyMedium) }
                                        ocr.candidatePurchaseDate?.let { Text("Date: $it", style = MaterialTheme.typography.bodyMedium) }
                                        ocr.candidateAmountText?.let { Text("Total: ${ocr.candidateCurrencyCode.orEmpty()} $it", style = MaterialTheme.typography.bodyMedium) }
                                        ocr.candidateInvoiceNumber?.let { Text("Invoice #: $it", style = MaterialTheme.typography.bodyMedium) }
                                        ocr.candidateOrderReference?.let { Text("Order #: $it", style = MaterialTheme.typography.bodyMedium) }
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Button(shape = CircleShape, onClick = viewModel::applyOcrSuggestions) {
                                                Text("Apply to blank fields")
                                            }
                                            TextButton(onClick = viewModel::dismissOcrSuggestions) {
                                                Text("Dismiss")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Core purchase fields
                item {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp),
                        shape = RoundedCornerShape(26.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.96f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            OutlinedTextField(
                                value = uiState.name,
                                onValueChange = viewModel::updateName,
                                label = { Text("Product or service name *") },
                                isError = uiState.nameError != null,
                                supportingText = uiState.nameError?.let { { Text(it) } },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true,
                                shape = RoundedCornerShape(18.dp),
                            )

                            DatePickerField(
                                label = "Purchase date *",
                                selectedDate = uiState.purchaseDate,
                                onDateSelected = viewModel::updateDate,
                            )

                            OutlinedTextField(
                                value = uiState.amountText,
                                onValueChange = viewModel::updateAmount,
                                label = { Text("Amount (optional)") },
                                isError = uiState.amountError != null,
                                supportingText = uiState.amountError?.let { { Text(it) } },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true,
                                shape = RoundedCornerShape(18.dp),
                            )

                            CurrencySelectorRow(
                                selectedCurrency = uiState.currencyCode,
                                onCurrencySelected = viewModel::updateCurrency,
                            )

                            ReceiptDivider()

                            OutlinedTextField(
                                value = uiState.retailer,
                                onValueChange = viewModel::updateRetailer,
                                label = { Text("Retailer / store") },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true,
                                shape = RoundedCornerShape(18.dp),
                            )

                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedTextField(
                                    value = uiState.category,
                                    onValueChange = viewModel::updateCategory,
                                    label = { Text("Category") },
                                    modifier = Modifier.weight(1f),
                                    singleLine = true,
                                    shape = RoundedCornerShape(18.dp),
                                )
                                OutlinedTextField(
                                    value = uiState.brand,
                                    onValueChange = viewModel::updateBrand,
                                    label = { Text("Brand") },
                                    modifier = Modifier.weight(1f),
                                    singleLine = true,
                                    shape = RoundedCornerShape(18.dp),
                                )
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedTextField(
                                    value = uiState.model,
                                    onValueChange = viewModel::updateModel,
                                    label = { Text("Model") },
                                    modifier = Modifier.weight(1f),
                                    singleLine = true,
                                    shape = RoundedCornerShape(18.dp),
                                )
                                OutlinedTextField(
                                    value = uiState.serialNumber,
                                    onValueChange = viewModel::updateSerial,
                                    label = { Text("Serial number") },
                                    modifier = Modifier.weight(1f),
                                    singleLine = true,
                                    shape = RoundedCornerShape(18.dp),
                                )
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedTextField(
                                    value = uiState.orderReference,
                                    onValueChange = viewModel::updateOrderRef,
                                    label = { Text("Order ID") },
                                    modifier = Modifier.weight(1f),
                                    singleLine = true,
                                    shape = RoundedCornerShape(18.dp),
                                )
                                OutlinedTextField(
                                    value = uiState.invoiceNumber,
                                    onValueChange = viewModel::updateInvoiceNo,
                                    label = { Text("Invoice #") },
                                    modifier = Modifier.weight(1f),
                                    singleLine = true,
                                    shape = RoundedCornerShape(18.dp),
                                )
                            }

                            if (!uiState.isEditing) {
                                ReceiptDivider()
                                Text(
                                    text = "Confirmed deadlines (optional)",
                                    style = MaterialTheme.typography.titleMedium,
                                )
                                DatePickerField(
                                    label = "Warranty expiry date",
                                    selectedDate = uiState.confirmedWarrantyEndDate,
                                    onDateSelected = viewModel::updateWarrantyEnd,
                                    placeholder = "Only if confirmed on bill",
                                    clearable = true,
                                )
                                DatePickerField(
                                    label = "Return eligibility deadline",
                                    selectedDate = uiState.confirmedReturnDeadline,
                                    onDateSelected = viewModel::updateReturnDeadline,
                                    placeholder = "Only if confirmed by merchant",
                                    clearable = true,
                                )
                            }

                            OutlinedTextField(
                                value = uiState.notes,
                                onValueChange = viewModel::updateNotes,
                                label = { Text("Notes") },
                                modifier = Modifier.fillMaxWidth(),
                                minLines = 2,
                                maxLines = 4,
                                shape = RoundedCornerShape(18.dp),
                            )
                        }
                    }
                }

                uiState.errorMessage?.let { error ->
                    item {
                        Text(
                            text = error,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(horizontal = 24.dp),
                        )
                    }
                }

                item {
                    Button(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp)
                            .height(56.dp),
                        shape = CircleShape,
                        enabled = !uiState.isSaving,
                        onClick = viewModel::save,
                    ) {
                        if (uiState.isSaving) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary,
                            )
                        } else {
                            Text(if (uiState.isEditing) "Save changes" else "Save purchase")
                        }
                    }
                }
            }
        }
    }
}
