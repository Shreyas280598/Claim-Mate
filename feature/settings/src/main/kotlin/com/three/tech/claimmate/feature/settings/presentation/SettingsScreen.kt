package com.three.tech.claimmate.feature.settings.presentation

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BrightnessAuto
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.three.tech.claimmate.core.common.Money
import com.three.tech.claimmate.core.designsystem.component.ConfirmationDialog
import com.three.tech.claimmate.core.designsystem.component.CurrencySelectorRow
import com.three.tech.claimmate.core.designsystem.component.EditorialHeader
import com.three.tech.claimmate.core.designsystem.component.ExpressiveBackdrop
import com.three.tech.claimmate.core.designsystem.component.FloatingDockBottomPadding
import com.three.tech.claimmate.core.designsystem.component.ReceiptDivider
import com.three.tech.claimmate.core.designsystem.component.StatusBadge
import com.three.tech.claimmate.core.designsystem.component.StatusTone
import com.three.tech.claimmate.core.designsystem.theme.ClaimMateTheme
import com.three.tech.claimmate.core.designsystem.theme.ClaimMateThemeExtras
import com.three.tech.claimmate.core.model.ThemePreference
import com.three.tech.claimmate.feature.settings.R
import java.util.Locale

@Composable
fun SettingsRouteScreen(
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.onEvent(SettingsUiEvent.RefreshPermissionStatus)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(viewModel) {
        viewModel.messages.collect { snackbarHostState.showSnackbar(it) }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        SettingsScreen(
            uiState = uiState,
            onEvent = viewModel::onEvent,
        )
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = FloatingDockBottomPadding, start = 16.dp, end = 16.dp),
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    uiState: SettingsUiState,
    onEvent: (SettingsUiEvent) -> Unit,
) {
    val dynamicSupported = ClaimMateThemeExtras.supportsDynamicColor()
    val context = LocalContext.current

    var showTimePicker by remember { mutableStateOf(false) }
    var showExportWarning by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) {
        onEvent(SettingsUiEvent.RefreshPermissionStatus)
    }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/zip"),
    ) { uri ->
        uri?.let { onEvent(SettingsUiEvent.ExportToUri(it.toString())) }
    }

    ExpressiveBackdrop {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = FloatingDockBottomPadding),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            item {
                EditorialHeader(
                    title = stringResource(R.string.settings_title),
                    subtitle = stringResource(R.string.settings_subtitle),
                )
            }

            // Theme Studio card
            item {
                SettingsCard {
                    CardHeader(Icons.Outlined.Palette, stringResource(R.string.settings_appearance_section))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        ThemePreference.entries.forEach { option ->
                            val (labelRes, icon) = when (option) {
                                ThemePreference.SYSTEM -> R.string.settings_theme_system to Icons.Outlined.BrightnessAuto
                                ThemePreference.LIGHT -> R.string.settings_theme_light to Icons.Outlined.LightMode
                                ThemePreference.DARK -> R.string.settings_theme_dark to Icons.Outlined.DarkMode
                            }
                            ThemeModePill(
                                label = stringResource(labelRes),
                                icon = icon,
                                selected = uiState.preferences.themePreference == option,
                                onClick = { onEvent(SettingsUiEvent.ThemeSelected(option)) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }

                    ReceiptDivider()

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(stringResource(R.string.settings_dynamic_color_title), style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = stringResource(
                                    if (dynamicSupported) R.string.settings_dynamic_color_sub else R.string.settings_dynamic_color_unavailable,
                                ),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(
                            checked = uiState.preferences.dynamicColorEnabled && dynamicSupported,
                            enabled = dynamicSupported,
                            onCheckedChange = { onEvent(SettingsUiEvent.DynamicColorToggled(it)) },
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(stringResource(R.string.settings_palette_label), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            PaletteSwatch(MaterialTheme.colorScheme.primary, Modifier.weight(1f))
                            PaletteSwatch(MaterialTheme.colorScheme.secondary, Modifier.weight(1f))
                            PaletteSwatch(MaterialTheme.colorScheme.tertiary, Modifier.weight(1f))
                            PaletteSwatch(MaterialTheme.colorScheme.primaryContainer, Modifier.weight(1f))
                        }
                    }
                }
            }

            // Currency & Reminders card
            item {
                SettingsCard {
                    CardHeader(Icons.Outlined.NotificationsActive, "Reminders & Currency")

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Local reminders", style = MaterialTheme.typography.titleMedium)
                            Text("Deferrable WorkManager notices (no exact-alarm permission)", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = uiState.preferences.remindersEnabled,
                            onCheckedChange = { enabled ->
                                onEvent(SettingsUiEvent.RemindersEnabledToggled(enabled))
                                if (enabled && !uiState.hasNotificationPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                }
                            },
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        StatusBadge(
                            label = if (uiState.hasNotificationPermission) "Notifications allowed" else "Permission off",
                            tone = if (uiState.hasNotificationPermission) StatusTone.POSITIVE else StatusTone.WARNING,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            TextButton(onClick = { showTimePicker = true }) {
                                Text(
                                    String.format(
                                        Locale.ROOT,
                                        "Time %02d:%02d",
                                        uiState.preferences.preferredReminderHour,
                                        uiState.preferences.preferredReminderMinute,
                                    ),
                                )
                            }
                            if (!uiState.hasNotificationPermission) {
                                TextButton(onClick = {
                                    val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                        data = Uri.fromParts("package", context.packageName, null)
                                    }
                                    context.startActivity(intent)
                                }) { Text("OS Settings") }
                            }
                        }
                    }

                    ReceiptDivider()
                    Text("Default currency suggestion", style = MaterialTheme.typography.labelLarge)
                    CurrencySelectorRow(
                        selectedCurrency = uiState.preferences.defaultCurrencyCode ?: Money.defaultCurrencyCode(),
                        onCurrencySelected = { onEvent(SettingsUiEvent.DefaultCurrencySelected(it)) },
                    )
                }
            }

            // Data management & export
            item {
                SettingsCard {
                    CardHeader(Icons.Outlined.FileDownload, "Data management")
                    Text(
                        text = "Export all records in JSON plus saved attachments inside a ZIP archive. Exported files leave app-private storage and are not cloud backups.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedButton(
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        shape = CircleShape,
                        enabled = !uiState.isBusy,
                        onClick = { showExportWarning = true },
                    ) {
                        Icon(Icons.Outlined.FileDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Export all data (ZIP)")
                    }
                    Button(
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        shape = CircleShape,
                        enabled = !uiState.isBusy,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.errorContainer,
                            contentColor = MaterialTheme.colorScheme.onErrorContainer,
                        ),
                        onClick = { showDeleteConfirm = true },
                    ) {
                        Icon(Icons.Outlined.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Delete all local data")
                    }
                }
            }

            // Privacy card
            item {
                SettingsCard {
                    CardHeader(Icons.Rounded.VerifiedUser, stringResource(R.string.settings_privacy_section))
                    Text(
                        text = stringResource(R.string.settings_privacy_summary),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }

    if (showTimePicker) {
        val state = rememberTimePickerState(
            initialHour = uiState.preferences.preferredReminderHour,
            initialMinute = uiState.preferences.preferredReminderMinute,
        )
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            title = { Text("Preferred reminder time") },
            text = { TimePicker(state = state) },
            confirmButton = {
                Button(onClick = {
                    showTimePicker = false
                    onEvent(SettingsUiEvent.ReminderTimeChanged(state.hour, state.minute))
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showTimePicker = false }) { Text("Cancel") } },
        )
    }

    if (showExportWarning) {
        ConfirmationDialog(
            title = "Export sensitive data?",
            message = "Your exported ZIP will contain purchase records, refund details, and invoice files. Once saved outside Claim Mate it is no longer app-private. This is not cloud sync.",
            confirmLabel = "Choose location",
            dismissLabel = "Cancel",
            onConfirm = {
                showExportWarning = false
                exportLauncher.launch("claimmate_export.zip")
            },
            onDismiss = { showExportWarning = false },
        )
    }

    if (showDeleteConfirm) {
        ConfirmationDialog(
            title = "Delete ALL local data?",
            message = "This permanently deletes all purchases, warranties, returns, refunds, receipts, invoices, follow-ups, maintenance records, preferences, and cancels all reminders.",
            confirmLabel = "Delete everything",
            dismissLabel = "Cancel",
            isDestructive = true,
            onConfirm = {
                showDeleteConfirm = false
                onEvent(SettingsUiEvent.DeleteAllDataConfirmed)
            },
            onDismiss = { showDeleteConfirm = false },
        )
    }
}

@Composable
private fun SettingsCard(content: @Composable () -> Unit) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.96f),
        tonalElevation = 2.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            content()
        }
    }
}

@Composable
private fun CardHeader(icon: ImageVector, title: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.padding(8.dp).size(20.dp))
        }
        Text(title, style = MaterialTheme.typography.titleMedium)
    }
}

@Composable
private fun ThemeModePill(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val bg by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
        label = "themePillBg",
    )
    val fg by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
        label = "themePillFg",
    )
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = bg,
        contentColor = fg,
        onClick = onClick,
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp))
            Text(label, style = MaterialTheme.typography.labelMedium, maxLines = 1)
        }
    }
}

@Composable
private fun PaletteSwatch(color: Color, modifier: Modifier = Modifier) {
    val animatedColor by animateColorAsState(targetValue = color, label = "swatchColor")
    Box(
        modifier = modifier
            .height(28.dp)
            .clip(CircleShape)
            .background(animatedColor),
    )
}

@Preview(name = "Settings Theme Studio")
@Composable
private fun SettingsScreenPreview() {
    ClaimMateTheme(dynamicColor = false) {
        SettingsScreen(
            uiState = SettingsUiState(),
            onEvent = {},
        )
    }
}
