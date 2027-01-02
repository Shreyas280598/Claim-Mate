package com.three.tech.claimmate.core.platform

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject

/**
 * Deferrable WorkManager notification worker.
 * Uses privacy-safe generic lock-screen wording without sensitive invoice amounts or names.
 */
@HiltWorker
class ReminderWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val ownerType = inputData.getString(KEY_OWNER_TYPE) ?: return Result.failure()
        val ownerId = inputData.getString(KEY_OWNER_ID) ?: return Result.failure()
        val ruleKey = inputData.getString(KEY_RULE_KEY) ?: "reminder"

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                applicationContext,
                Manifest.permission.POST_NOTIFICATIONS,
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return Result.success()
        }

        ensureChannel(applicationContext)

        val (title, body) = when (ownerType) {
            "WARRANTY" -> "Warranty deadline approaching" to "Open Claim Mate to review a confirmed warranty date."
            "RETURN" -> "Return deadline approaching" to "Open Claim Mate to review a confirmed return window."
            "REFUND" -> if (ruleKey == "overdue_followup") {
                "Refund follow-up reminder" to "Open Claim Mate to check an expected refund record."
            } else {
                "Expected refund date" to "Open Claim Mate to review a refund you are tracking."
            }
            "MAINTENANCE" -> "Maintenance reminder" to "Open Claim Mate to check a scheduled service item."
            else -> "Claim Mate reminder" to "Open Claim Mate to review an upcoming deadline."
        }

        val launchIntent = applicationContext.packageManager
            .getLaunchIntentForPackage(applicationContext.packageName)
            ?.apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(EXTRA_OWNER_TYPE, ownerType)
                putExtra(EXTRA_OWNER_ID, ownerId)
            }

        val pendingIntent = launchIntent?.let {
            PendingIntent.getActivity(
                applicationContext,
                "$ownerType:$ownerId:$ruleKey".hashCode(),
                it,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        }

        val notification = NotificationCompat.Builder(applicationContext, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_popup_reminder)
            .setContentTitle(title)
            .setContentText(body)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setAutoCancel(true)
            .apply {
                if (pendingIntent != null) setContentIntent(pendingIntent)
            }
            .build()

        val canNotify = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(
                applicationContext,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
        if (canNotify) {
            try {
                NotificationManagerCompat.from(applicationContext)
                    .notify("$ownerType:$ownerId:$ruleKey".hashCode(), notification)
            } catch (_: SecurityException) {
                return Result.success()
            }
        }

        return Result.success()
    }

    companion object {
        const val CHANNEL_ID = "claimmate_reminders"
        const val KEY_OWNER_TYPE = "owner_type"
        const val KEY_OWNER_ID = "owner_id"
        const val KEY_RULE_KEY = "rule_key"
        const val EXTRA_OWNER_TYPE = "claimmate_deep_link_owner_type"
        const val EXTRA_OWNER_ID = "claimmate_deep_link_owner_id"

        fun ensureChannel(context: Context) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                if (manager.getNotificationChannel(CHANNEL_ID) == null) {
                    val channel = NotificationChannel(
                        CHANNEL_ID,
                        "Claim Mate Reminders",
                        NotificationManager.IMPORTANCE_DEFAULT,
                    ).apply {
                        description = "Local reminders for warranties, returns, refunds, and maintenance."
                    }
                    manager.createNotificationChannel(channel)
                }
            }
        }
    }
}
