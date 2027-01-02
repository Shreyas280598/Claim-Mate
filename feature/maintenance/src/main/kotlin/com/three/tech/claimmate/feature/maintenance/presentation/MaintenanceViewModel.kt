package com.three.tech.claimmate.feature.maintenance.presentation

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.three.tech.claimmate.core.common.AppClock
import com.three.tech.claimmate.core.model.MaintenanceRecurrence
import com.three.tech.claimmate.core.model.MaintenanceSchedule
import com.three.tech.claimmate.core.model.Purchase
import com.three.tech.claimmate.core.model.RecurrenceUnit
import com.three.tech.claimmate.core.model.ReminderOwnerType
import com.three.tech.claimmate.core.model.ServiceRecord
import com.three.tech.claimmate.domain.repository.MaintenanceRepository
import com.three.tech.claimmate.domain.repository.PurchaseRepository
import com.three.tech.claimmate.domain.repository.ReminderRepository
import com.three.tech.claimmate.domain.repository.SettingsRepository
import com.three.tech.claimmate.domain.service.ReminderScheduler
import com.three.tech.claimmate.domain.usecase.BuildReminderRulesUseCase
import com.three.tech.claimmate.domain.usecase.CalculateNextMaintenanceDateUseCase
import com.three.tech.claimmate.feature.maintenance.navigation.MaintenanceListRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.util.UUID
import javax.inject.Inject

data class MaintenanceUiState(
    val isLoading: Boolean = true,
    val purchases: List<Purchase> = emptyList(),
    val schedules: List<MaintenanceSchedule> = emptyList(),
    val history: List<ServiceRecord> = emptyList(),
    val filterPurchaseId: String? = null,
)

@HiltViewModel
class MaintenanceViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val purchaseRepository: PurchaseRepository,
    private val maintenanceRepository: MaintenanceRepository,
    private val reminderRepository: ReminderRepository,
    private val settingsRepository: SettingsRepository,
    private val reminderScheduler: ReminderScheduler,
    private val calculateNextDate: CalculateNextMaintenanceDateUseCase,
    private val buildReminderRules: BuildReminderRulesUseCase,
    private val appClock: AppClock,
) : ViewModel() {

    private val route: MaintenanceListRoute = savedStateHandle.toRoute()
    private val filterPurchaseId: String? = route.purchaseId
    private val completingIds = mutableSetOf<String>()

    private val _messages = MutableSharedFlow<String>()
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    val uiState: StateFlow<MaintenanceUiState> = combine(
        purchaseRepository.observePurchases(includeArchived = false),
        if (filterPurchaseId != null) {
            maintenanceRepository.observeSchedulesForPurchase(filterPurchaseId)
        } else {
            maintenanceRepository.observeAllActiveSchedules()
        },
        if (filterPurchaseId != null) {
            maintenanceRepository.observeServiceRecordsForPurchase(filterPurchaseId)
        } else {
            maintenanceRepository.observeAllServiceRecords()
        },
    ) { purchases, schedules, records ->
        MaintenanceUiState(
            isLoading = false,
            purchases = purchases,
            schedules = schedules,
            history = records,
            filterPurchaseId = filterPurchaseId,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = MaintenanceUiState(filterPurchaseId = filterPurchaseId),
    )

    fun saveSchedule(
        purchaseId: String,
        title: String,
        nextDate: LocalDate?,
        interval: Int?,
        unit: RecurrenceUnit?,
        notes: String?,
    ) {
        if (title.isBlank()) return
        viewModelScope.launch {
            val now = appClock.now()
            val recurrence = if (interval != null && interval > 0 && unit != null) {
                MaintenanceRecurrence(interval = interval, unit = unit)
            } else {
                null
            }
            val schedule = MaintenanceSchedule(
                id = UUID.randomUUID().toString(),
                purchaseId = purchaseId,
                title = title.trim(),
                nextScheduledDate = nextDate,
                recurrence = recurrence,
                active = true,
                notes = notes?.trim()?.ifEmpty { null },
                createdAt = now,
                updatedAt = now,
            )
            maintenanceRepository.saveSchedule(schedule)
            val prefs = settingsRepository.observePreferences().first()
            if (prefs.remindersEnabled) {
                val rules = buildReminderRules.forMaintenance(
                    schedule, appClock.today(), prefs.preferredReminderHour, prefs.preferredReminderMinute, now,
                )
                reminderRepository.replaceRulesForOwner(ReminderOwnerType.MAINTENANCE, schedule.id, rules)
                reminderScheduler.reconcile(rules)
            }
            _messages.emit("Maintenance schedule saved")
        }
    }

    fun completeSchedule(
        schedule: MaintenanceSchedule,
        performedDate: LocalDate,
        provider: String?,
        notes: String?,
    ) {
        if (!completingIds.add(schedule.id)) return
        viewModelScope.launch {
            try {
                val now = appClock.now()
                maintenanceRepository.saveServiceRecord(
                    ServiceRecord(
                        id = UUID.randomUUID().toString(),
                        purchaseId = schedule.purchaseId,
                        maintenanceId = schedule.id,
                        performedDate = performedDate,
                        provider = provider?.trim()?.ifEmpty { null },
                        cost = null,
                        notes = notes?.trim()?.ifEmpty { null },
                        createdAt = now,
                        updatedAt = now,
                    ),
                )
                val recurrence = schedule.recurrence
                val updatedSchedule = if (recurrence != null) {
                    val nextDate = calculateNextDate(performedDate, recurrence)
                    schedule.copy(nextScheduledDate = nextDate, active = true, updatedAt = now)
                } else {
                    schedule.copy(active = false, updatedAt = now)
                }
                maintenanceRepository.saveSchedule(updatedSchedule)
                reminderScheduler.cancelForOwner(schedule.id)
                if (updatedSchedule.active) {
                    val prefs = settingsRepository.observePreferences().first()
                    if (prefs.remindersEnabled) {
                        val rules = buildReminderRules.forMaintenance(
                            updatedSchedule, appClock.today(), prefs.preferredReminderHour, prefs.preferredReminderMinute, now,
                        )
                        reminderRepository.replaceRulesForOwner(ReminderOwnerType.MAINTENANCE, schedule.id, rules)
                        reminderScheduler.reconcile(rules)
                    }
                } else {
                    reminderRepository.disableRulesForOwner(ReminderOwnerType.MAINTENANCE, schedule.id)
                }
                _messages.emit(
                    if (updatedSchedule.active) "Service logged & next date scheduled" else "Service completed",
                )
            } finally {
                completingIds.remove(schedule.id)
            }
        }
    }

    fun deleteSchedule(id: String) {
        viewModelScope.launch {
            reminderRepository.deleteRulesForOwner(ReminderOwnerType.MAINTENANCE, id)
            reminderScheduler.cancelForOwner(id)
            maintenanceRepository.deleteSchedule(id)
            _messages.emit("Schedule removed")
        }
    }
}
