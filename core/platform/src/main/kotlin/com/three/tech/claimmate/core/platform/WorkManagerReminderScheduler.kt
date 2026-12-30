package com.three.tech.claimmate.core.platform

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.WorkManager
import com.three.tech.claimmate.core.common.AppResult
import com.three.tech.claimmate.core.common.DomainError
import com.three.tech.claimmate.core.common.runCatchingDomain
import com.three.tech.claimmate.core.model.ReminderRule
import com.three.tech.claimmate.domain.service.ReminderScheduler
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

/**
 * WorkManager-backed reminder scheduler foundation.
 * Full rule scheduling and notification channel handling are implemented in Phase 4.
 */
class WorkManagerReminderScheduler @Inject constructor(
    @ApplicationContext private val context: Context,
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

    override suspend fun reconcile(rules: List<ReminderRule>): AppResult<Unit> =
        if (!hasNotificationPermission()) {
            AppResult.Error(DomainError.PermissionRequired)
        } else {
            AppResult.Success(Unit)
        }

    override suspend fun cancelForOwner(ownerId: String): AppResult<Unit> = runCatchingDomain {
        WorkManager.getInstance(context).cancelAllWorkByTag("owner:$ownerId")
        Unit
    }

    override suspend fun cancelAll(): AppResult<Unit> = runCatchingDomain {
        WorkManager.getInstance(context).cancelAllWorkByTag(REMINDER_WORK_TAG)
        Unit
    }

    companion object {
        const val REMINDER_WORK_TAG = "claimmate_reminder"
    }
}
