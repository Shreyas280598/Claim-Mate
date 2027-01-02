package com.three.tech.claimmate.feature.claims.presentation

import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoFixHigh
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.three.tech.claimmate.core.designsystem.component.ExpressiveBackHeader
import com.three.tech.claimmate.core.designsystem.component.ExpressiveBackdrop
import com.three.tech.claimmate.core.designsystem.component.ReceiptDivider
import com.three.tech.claimmate.core.model.ContactStatus
import com.three.tech.claimmate.core.model.FollowUpCategory
import com.three.tech.claimmate.feature.claims.R

@Composable
fun ComplaintDraftRouteScreen(
    onBack: () -> Unit,
    viewModel: ComplaintDraftViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is ComplaintDraftEffect.Message -> snackbarHostState.showSnackbar(effect.text)
                is ComplaintDraftEffect.OpenShareSheet -> {
                    val uris = ArrayList<Uri>(effect.attachmentUris.map { it.toUri() })
                    val intent = when {
                        uris.size > 1 -> Intent(Intent.ACTION_SEND_MULTIPLE).apply {
                            type = "*/*"
                            putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                        uris.size == 1 -> Intent(Intent.ACTION_SEND).apply {
                            type = "*/*"
                            putExtra(Intent.EXTRA_STREAM, uris.first())
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                        else -> Intent(Intent.ACTION_SEND).apply {
                            type = if (effect.isEmailPreferred) "message/rfc822" else "text/plain"
                        }
                    }.apply {
                        if (effect.recipientEmail.isNotBlank()) {
                            putExtra(Intent.EXTRA_EMAIL, arrayOf(effect.recipientEmail))
                        }
                        putExtra(Intent.EXTRA_SUBJECT, effect.subject)
                        putExtra(Intent.EXTRA_TEXT, effect.body)
                    }
                    context.startActivity(Intent.createChooser(intent, "Share follow-up draft"))
                }
            }
        }
    }

    ExpressiveBackdrop {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .imePadding()
                .navigationBarsPadding(),
            contentPadding = PaddingValues(bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item {
                ExpressiveBackHeader(
                    title = stringResource(R.string.claims_draft_title),
                    subtitle = "Built from local templates offline. Nothing is sent unless you explicitly send it.",
                    backContentDescription = stringResource(R.string.claims_back),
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
                    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("Issue category", style = MaterialTheme.typography.titleMedium)
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            FollowUpCategory.entries.forEach { cat ->
                                FilterChip(
                                    selected = uiState.category == cat,
                                    onClick = { viewModel.selectCategory(cat) },
                                    shape = CircleShape,
                                    label = { Text(cat.name.lowercase().replace('_', ' ')) },
                                )
                            }
                        }

                        OutlinedTextField(
                            value = uiState.description,
                            onValueChange = viewModel::updateDescription,
                            label = { Text("Describe what happened") },
                            modifier = Modifier.fillMaxWidth(),
                            minLines = 2,
                            shape = RoundedCornerShape(18.dp),
                        )
                        OutlinedTextField(
                            value = uiState.requestedResolution,
                            onValueChange = viewModel::updateResolution,
                            label = { Text("Requested resolution (e.g., full refund)") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            shape = RoundedCornerShape(18.dp),
                        )
                        OutlinedButton(
                            modifier = Modifier.fillMaxWidth(),
                            shape = CircleShape,
                            onClick = viewModel::regenerateDraft,
                        ) {
                            Icon(Icons.Outlined.AutoFixHigh, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Regenerate local template")
                        }
                    }
                }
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
                    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("Editable draft", style = MaterialTheme.typography.titleMedium)
                        OutlinedTextField(
                            value = uiState.recipientEmail,
                            onValueChange = viewModel::updateRecipient,
                            label = { Text("Recipient email (optional)") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            shape = RoundedCornerShape(18.dp),
                        )
                        OutlinedTextField(
                            value = uiState.subject,
                            onValueChange = viewModel::updateSubject,
                            label = { Text("Subject") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            shape = RoundedCornerShape(18.dp),
                        )
                        OutlinedTextField(
                            value = uiState.body,
                            onValueChange = viewModel::updateBody,
                            label = { Text("Message body") },
                            modifier = Modifier.fillMaxWidth(),
                            minLines = 8,
                            shape = RoundedCornerShape(18.dp),
                        )

                        if (uiState.availableAttachments.isNotEmpty()) {
                            ReceiptDivider()
                            Text("Include attachments", style = MaterialTheme.typography.labelLarge)
                            uiState.availableAttachments.forEach { attachment ->
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Checkbox(
                                        checked = attachment.id in uiState.selectedAttachmentIds,
                                        onCheckedChange = { viewModel.toggleAttachment(attachment.id) },
                                    )
                                    Text(attachment.originalName, style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Button(
                                modifier = Modifier.weight(1f).height(50.dp),
                                shape = CircleShape,
                                onClick = { viewModel.shareDraft(preferEmail = true) },
                            ) {
                                Icon(Icons.Outlined.Email, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Email")
                            }
                            OutlinedButton(
                                modifier = Modifier.weight(1f).height(50.dp),
                                shape = CircleShape,
                                onClick = { viewModel.shareDraft(preferEmail = false) },
                            ) {
                                Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Share")
                            }
                        }

                        ReceiptDivider()
                        Text("Log follow-up status (manual confirmation only)", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            FilterChip(
                                selected = false,
                                onClick = { viewModel.logFollowUp(ContactStatus.USER_SENT_EMAIL) },
                                label = { Text("Mark I sent email") },
                            )
                            FilterChip(
                                selected = false,
                                onClick = { viewModel.logFollowUp(ContactStatus.USER_SHARED) },
                                label = { Text("Mark shared") },
                            )
                            FilterChip(
                                selected = false,
                                onClick = { viewModel.logFollowUp(ContactStatus.MERCHANT_REPLIED) },
                                label = { Text("Merchant replied") },
                            )
                            FilterChip(
                                selected = false,
                                onClick = { viewModel.logFollowUp(ContactStatus.RESOLVED) },
                                label = { Text("Resolved") },
                            )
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
}
