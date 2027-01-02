package com.three.tech.claimmate.feature.refunds.presentation

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.three.tech.claimmate.core.designsystem.component.CurrencySelectorRow
import com.three.tech.claimmate.core.designsystem.component.DatePickerField
import com.three.tech.claimmate.core.designsystem.component.ExpressiveBackHeader
import com.three.tech.claimmate.core.designsystem.component.ExpressiveBackdrop
import com.three.tech.claimmate.core.designsystem.component.LoadingStateView

@Composable
fun AddEditRefundRouteScreen(
    onSaved: (String) -> Unit,
    onBack: () -> Unit,
    viewModel: AddEditRefundViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is AddEditRefundEffect.Saved -> onSaved(effect.refundId)
            }
        }
    }

    ExpressiveBackdrop {
        if (uiState.isLoading) {
            LoadingStateView(contentDescription = "Loading refund")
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
                        title = if (uiState.isEditing) "Edit refund" else "Add refund",
                        subtitle = "Manual recordkeeping only — update received amounts after you verify them.",
                        backContentDescription = "Back",
                        onBack = onBack,
                    )
                }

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
                                value = uiState.merchant,
                                onValueChange = viewModel::updateMerchant,
                                label = { Text("Merchant *") },
                                isError = uiState.merchantError != null,
                                supportingText = uiState.merchantError?.let { { Text(it) } },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(18.dp),
                            )
                            OutlinedTextField(
                                value = uiState.amountText,
                                onValueChange = viewModel::updateAmount,
                                label = { Text("Expected refund amount *") },
                                isError = uiState.amountError != null,
                                supportingText = uiState.amountError?.let { { Text(it) } },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(18.dp),
                            )
                            CurrencySelectorRow(
                                selectedCurrency = uiState.currencyCode,
                                onCurrencySelected = viewModel::updateCurrency,
                            )
                            DatePickerField(
                                label = "Request date *",
                                selectedDate = uiState.requestDate,
                                onDateSelected = viewModel::updateRequestDate,
                            )
                            DatePickerField(
                                label = "Expected refund date (optional)",
                                selectedDate = uiState.expectedDate,
                                onDateSelected = viewModel::updateExpectedDate,
                                placeholder = "Only if promised by merchant",
                                clearable = true,
                            )
                            OutlinedTextField(
                                value = uiState.orderReference,
                                onValueChange = viewModel::updateOrderRef,
                                label = { Text("Order reference") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(18.dp),
                            )
                            OutlinedTextField(
                                value = uiState.refundReference,
                                onValueChange = viewModel::updateRefundRef,
                                label = { Text("Refund / case reference") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(18.dp),
                            )
                            OutlinedTextField(
                                value = uiState.notes,
                                onValueChange = viewModel::updateNotes,
                                label = { Text("Notes") },
                                minLines = 2,
                                maxLines = 4,
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(18.dp),
                            )
                        }
                    }
                }

                uiState.errorMessage?.let { msg ->
                    item {
                        Text(msg, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(horizontal = 24.dp))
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
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                        } else {
                            Text(if (uiState.isEditing) "Save changes" else "Save refund")
                        }
                    }
                }
            }
        }
    }
}
