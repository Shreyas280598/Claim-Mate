package com.three.tech.claimmate.core.platform

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.three.tech.claimmate.core.common.AppClock
import com.three.tech.claimmate.core.common.AppResult
import com.three.tech.claimmate.core.common.DomainError
import com.three.tech.claimmate.core.common.runCatchingDomain
import com.three.tech.claimmate.core.model.ReminderRule
import com.three.tech.claimmate.domain.service.ReminderScheduler
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.Duration
import java.time.LocalTime
import java.time.ZonedDateTime
import java.util.concurrent.TimeUnit
import javax.inject.Inject

/**
 * WorkManager-backed reminder scheduler using deterministic unique work identifiers per owner+rule.
 * No exact-alarm permission is requested; WorkManager delivers deferrable local reminders.
 */
class WorkManagerReminderScheduler @Inject constructor(
    @ApplicationContext private val context: Context,
    private val appClock: AppClock,
) : ReminderScheduler {

    override fun hasNotificationPermission(): Boolean {
        val notificationsEnabled = NotificationManagerCompat.from(context).areNotificationsEnabled()
        if (!notificationsEnabled) return false
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    override suspend fun reconcile(rules: List<ReminderRule>): AppResult<Unit> {
        if (!hasNotificationPermission()) {
            return AppResult.Error(DomainError.PermissionRequired)
        }
        ReminderWorker.ensureChannel(context)
        val workManager = WorkManager.getInstance(context)
        val nowZoned = ZonedDateTime.ofInstant(appClock.now(), appClock.zoneId())

        return runCatchingDomain {
            rules.forEach { rule ->
                if (!rule.enabled) {
                    workManager.cancelUniqueWork(rule.platformIdentifier)
                    return@forEach
                }
                val scheduledAt = ZonedDateTime.of(
                    rule.dueDate,
                    LocalTime.of(rule.preferredHour.coerceIn(0, 23), rule.preferredMinute.coerceIn(0, 59)),
                    appClock.zoneId(),
                )
                val delayMillis = Duration.between(nowZoned, scheduledAt).toMillis()
                if (delayMillis <= 0L) {
                    workManager.cancelUniqueWork(rule.platformIdentifier)
                    return@forEach
                }

                val request = OneTimeWorkRequestBuilder<ReminderWorker>()
                    .setInitialDelay(delayMillis, TimeUnit.MILLISECONDS)
                    .addTag(REMINDER_WORK_TAG)
                    .addTag("owner:${rule.ownerId}")
                    .setInputData(
                        workDataOf(
                            ReminderWorker.KEY_OWNER_TYPE to rule.ownerType.name,
                            ReminderWorker.KEY_OWNER_ID to rule.ownerId,
                            ReminderWorker.KEY_RULE_KEY to rule.ruleKey,
                        ),
                    )
                    .build()

                workManager.enqueueUniqueWork(
                    rule.platformIdentifier,
                    ExistingWorkPolicy.REPLACE,
                    request,
                )
            }
        }
    }

    override suspend fun cancelForOwner(ownerId: String): AppResult<Unit> = runCatchingDomain {
        WorkManager.getInstance(context).cancelAllWorkByTag("owner:$ownerId")
    }

    override suspend fun cancelAll(): AppResult<Unit> = runCatchingDomain {
        WorkManager.getInstance(context).cancelAllWorkByTag(REMINDER_WORK_TAG)
    }

    companion object {
        const val REMINDER_WORK_TAG = "claimmate_reminder"
    }
}
