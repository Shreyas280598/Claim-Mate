package com.three.tech.claimmate.data.repository

import androidx.room.withTransaction
import com.three.tech.claimmate.core.common.AppClock
import com.three.tech.claimmate.core.common.AppDispatchers
import com.three.tech.claimmate.core.common.AppResult
import com.three.tech.claimmate.core.common.DomainError
import com.three.tech.claimmate.core.common.runCatchingDomain
import com.three.tech.claimmate.core.database.ClaimMateDatabase
import com.three.tech.claimmate.core.database.dao.ActivityDao
import com.three.tech.claimmate.core.database.dao.AttachmentDao
import com.three.tech.claimmate.core.database.dao.FollowUpDao
import com.three.tech.claimmate.core.database.dao.MaintenanceDao
import com.three.tech.claimmate.core.database.dao.RefundDao
import com.three.tech.claimmate.core.database.dao.ReminderDao
import com.three.tech.claimmate.core.database.dao.ReturnDao
import com.three.tech.claimmate.core.database.dao.WarrantyDao
import com.three.tech.claimmate.core.model.ActivityEntry
import com.three.tech.claimmate.core.model.ActivityOwnerType
import com.three.tech.claimmate.core.model.Attachment
import com.three.tech.claimmate.core.model.AttachmentLink
import com.three.tech.claimmate.core.model.AttachmentOwnerType
import com.three.tech.claimmate.core.model.FollowUpRecord
import com.three.tech.claimmate.core.model.MaintenanceSchedule
import com.three.tech.claimmate.core.model.Refund
import com.three.tech.claimmate.core.model.RefundReceipt
import com.three.tech.claimmate.core.model.ReminderOwnerType
import com.three.tech.claimmate.core.model.ReminderRule
import com.three.tech.claimmate.core.model.ReminderScheduleState
import com.three.tech.claimmate.core.model.ReturnRecord
import com.three.tech.claimmate.core.model.ServiceRecord
import com.three.tech.claimmate.core.model.Warranty
import com.three.tech.claimmate.data.mapper.toDomain
import com.three.tech.claimmate.data.mapper.toEntity
import com.three.tech.claimmate.domain.repository.ActivityRepository
import com.three.tech.claimmate.domain.repository.AttachmentRepository
import com.three.tech.claimmate.domain.repository.DataMaintenanceRepository
import com.three.tech.claimmate.domain.repository.FollowUpRepository
import com.three.tech.claimmate.domain.repository.MaintenanceRepository
import com.three.tech.claimmate.domain.repository.RefundRepository
import com.three.tech.claimmate.domain.repository.ReminderRepository
import com.three.tech.claimmate.domain.repository.ReturnRepository
import com.three.tech.claimmate.domain.repository.SettingsRepository
import com.three.tech.claimmate.domain.repository.WarrantyRepository
import com.three.tech.claimmate.domain.service.PrivateFileStorage
import com.three.tech.claimmate.domain.service.ReminderScheduler
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.time.Instant
import javax.inject.Inject

class WarrantyRepositoryImpl @Inject constructor(
    private val warrantyDao: WarrantyDao,
    private val dispatchers: AppDispatchers,
) : WarrantyRepository {
    override fun observeWarrantiesForPurchase(purchaseId: String): Flow<List<Warranty>> =
        warrantyDao.observeForPurchase(purchaseId).map { list -> list.map { it.toDomain() } }.flowOn(dispatchers.default)

    override fun observeAllWarranties(): Flow<List<Warranty>> =
        warrantyDao.observeAll().map { list -> list.map { it.toDomain() } }.flowOn(dispatchers.default)

    override suspend fun saveWarranty(warranty: Warranty): AppResult<Warranty> = withContext(dispatchers.io) {
        runCatchingDomain {
            warrantyDao.upsert(warranty.toEntity())
            warranty
        }
    }

    override suspend fun deleteWarranty(id: String): AppResult<Unit> = withContext(dispatchers.io) {
        runCatchingDomain { warrantyDao.deleteById(id) }
    }
}

class ReturnRepositoryImpl @Inject constructor(
    private val returnDao: ReturnDao,
    private val dispatchers: AppDispatchers,
) : ReturnRepository {
    override fun observeReturnsForPurchase(purchaseId: String): Flow<List<ReturnRecord>> =
        returnDao.observeForPurchase(purchaseId).map { list -> list.map { it.toDomain() } }.flowOn(dispatchers.default)

    override fun observeAllReturns(): Flow<List<ReturnRecord>> =
        returnDao.observeAll().map { list -> list.map { it.toDomain() } }.flowOn(dispatchers.default)

    override suspend fun saveReturn(returnRecord: ReturnRecord): AppResult<ReturnRecord> = withContext(dispatchers.io) {
        runCatchingDomain {
            returnDao.upsert(returnRecord.toEntity())
            returnRecord
        }
    }

    override suspend fun deleteReturn(id: String): AppResult<Unit> = withContext(dispatchers.io) {
        runCatchingDomain { returnDao.deleteById(id) }
    }
}

class RefundRepositoryImpl @Inject constructor(
    private val refundDao: RefundDao,
    private val appClock: AppClock,
    private val dispatchers: AppDispatchers,
) : RefundRepository {
    override fun observeRefunds(): Flow<List<Refund>> =
        refundDao.observeAll().map { list -> list.map { it.toDomain() } }.flowOn(dispatchers.default)

    override fun observeRefund(id: String): Flow<Refund?> =
        refundDao.observeById(id).map { it?.toDomain() }.flowOn(dispatchers.default)

    override fun observeRefundsForPurchase(purchaseId: String): Flow<List<Refund>> =
        refundDao.observeForPurchase(purchaseId).map { list -> list.map { it.toDomain() } }.flowOn(dispatchers.default)

    override fun observeReceiptsForRefund(refundId: String): Flow<List<RefundReceipt>> =
        refundDao.observeReceipts(refundId).map { list -> list.map { it.toDomain() } }.flowOn(dispatchers.default)

    override fun observeAllReceipts(): Flow<List<RefundReceipt>> =
        refundDao.observeAllReceipts().map { list -> list.map { it.toDomain() } }.flowOn(dispatchers.default)

    override suspend fun getRefund(id: String): Refund? = withContext(dispatchers.io) {
        refundDao.getById(id)?.toDomain()
    }

    override suspend fun getReceiptsForRefund(refundId: String): List<RefundReceipt> = withContext(dispatchers.io) {
        refundDao.getReceiptsForRefundOnce(refundId).map { it.toDomain() }
    }

    override suspend fun createRefund(refund: Refund): AppResult<Refund> = withContext(dispatchers.io) {
        runCatchingDomain {
            refundDao.insertRefund(refund.toEntity())
            refund
        }
    }

    override suspend fun updateRefund(refund: Refund): AppResult<Refund> = withContext(dispatchers.io) {
        val existing = refundDao.getById(refund.id) ?: return@withContext AppResult.Error(DomainError.NotFound)
        runCatchingDomain {
            val updated = refund.copy(createdAt = existing.createdAt, updatedAt = appClock.now())
            refundDao.updateRefund(updated.toEntity())
            updated
        }
    }

    override suspend fun recordReceipt(receipt: RefundReceipt): AppResult<RefundReceipt> = withContext(dispatchers.io) {
        runCatchingDomain {
            refundDao.insertReceipt(receipt.toEntity())
            receipt
        }
    }

    override suspend fun reverseReceipt(receiptId: String, reversedAt: Instant): AppResult<Unit> =
        withContext(dispatchers.io) {
            runCatchingDomain {
                refundDao.reverseReceipt(receiptId, reversedAt, appClock.now())
            }
        }

    override suspend fun unlinkPurchase(purchaseId: String): AppResult<Unit> = withContext(dispatchers.io) {
        runCatchingDomain {
            refundDao.unlinkPurchase(purchaseId, appClock.now())
        }
    }

    override suspend fun deleteRefund(id: String): AppResult<Unit> = withContext(dispatchers.io) {
        runCatchingDomain { refundDao.deleteById(id) }
    }
}

class AttachmentRepositoryImpl @Inject constructor(
    private val database: ClaimMateDatabase,
    private val attachmentDao: AttachmentDao,
    private val fileStorage: PrivateFileStorage,
    private val dispatchers: AppDispatchers,
) : AttachmentRepository {
    override fun observeAttachmentsForOwner(
        ownerType: AttachmentOwnerType,
        ownerId: String,
    ): Flow<List<Attachment>> =
        attachmentDao.observeForOwner(ownerType.name, ownerId)
            .map { list -> list.map { it.toDomain() } }
            .flowOn(dispatchers.default)

    override suspend fun findByContentHash(contentHash: String): List<Attachment> = withContext(dispatchers.io) {
        attachmentDao.findByContentHash(contentHash).map { it.toDomain() }
    }

    override suspend fun getAttachment(attachmentId: String): Attachment? = withContext(dispatchers.io) {
        attachmentDao.getAttachment(attachmentId)?.toDomain()
    }

    override suspend fun saveAttachmentAndLink(
        attachment: Attachment,
        link: AttachmentLink,
    ): AppResult<Attachment> = withContext(dispatchers.io) {
        runCatchingDomain {
            database.withTransaction {
                attachmentDao.insertAttachment(attachment.toEntity())
                attachmentDao.insertLink(link.toEntity())
            }
            attachment
        }
    }

    override suspend fun linkAttachment(link: AttachmentLink): AppResult<Unit> = withContext(dispatchers.io) {
        runCatchingDomain { attachmentDao.insertLink(link.toEntity()) }
    }

    override suspend fun unlinkAttachment(
        attachmentId: String,
        ownerType: AttachmentOwnerType,
        ownerId: String,
    ): AppResult<Unit> = withContext(dispatchers.io) {
        runCatchingDomain {
            val orphanPath = database.withTransaction {
                attachmentDao.deleteLink(attachmentId, ownerType.name, ownerId)
                if (attachmentDao.countLinks(attachmentId) == 0) {
                    val path = attachmentDao.getAttachment(attachmentId)?.relativePath
                    attachmentDao.deleteAttachmentById(attachmentId)
                    path
                } else {
                    null
                }
            }
            if (orphanPath != null) {
                fileStorage.deleteRelativePath(orphanPath)
            }
            Unit
        }
    }

    override suspend fun cleanupOwnerAttachments(
        ownerType: AttachmentOwnerType,
        ownerId: String,
    ): AppResult<Unit> = withContext(dispatchers.io) {
        runCatchingDomain {
            val ids = attachmentDao.getAttachmentIdsForOwner(ownerType.name, ownerId)
            ids.forEach { attachmentId ->
                unlinkAttachment(attachmentId, ownerType, ownerId)
            }
        }
    }
}

class MaintenanceRepositoryImpl @Inject constructor(
    private val maintenanceDao: MaintenanceDao,
    private val dispatchers: AppDispatchers,
) : MaintenanceRepository {
    override fun observeSchedulesForPurchase(purchaseId: String): Flow<List<MaintenanceSchedule>> =
        maintenanceDao.observeSchedulesForPurchase(purchaseId)
            .map { list -> list.map { it.toDomain() } }
            .flowOn(dispatchers.default)

    override fun observeAllActiveSchedules(): Flow<List<MaintenanceSchedule>> =
        maintenanceDao.observeAllActiveSchedules()
            .map { list -> list.map { it.toDomain() } }
            .flowOn(dispatchers.default)

    override fun observeServiceRecordsForPurchase(purchaseId: String): Flow<List<ServiceRecord>> =
        maintenanceDao.observeServiceRecordsForPurchase(purchaseId)
            .map { list -> list.map { it.toDomain() } }
            .flowOn(dispatchers.default)

    override fun observeAllServiceRecords(): Flow<List<ServiceRecord>> =
        maintenanceDao.observeAllServiceRecords()
            .map { list -> list.map { it.toDomain() } }
            .flowOn(dispatchers.default)

    override suspend fun getSchedule(id: String): MaintenanceSchedule? = withContext(dispatchers.io) {
        maintenanceDao.getScheduleById(id)?.toDomain()
    }

    override suspend fun saveSchedule(schedule: MaintenanceSchedule): AppResult<MaintenanceSchedule> =
        withContext(dispatchers.io) {
            runCatchingDomain {
                maintenanceDao.upsertSchedule(schedule.toEntity())
                schedule
            }
        }

    override suspend fun saveServiceRecord(record: ServiceRecord): AppResult<ServiceRecord> =
        withContext(dispatchers.io) {
            runCatchingDomain {
                maintenanceDao.insertServiceRecord(record.toEntity())
                record
            }
        }

    override suspend fun deleteSchedule(id: String): AppResult<Unit> = withContext(dispatchers.io) {
        runCatchingDomain { maintenanceDao.deleteScheduleById(id) }
    }
}

class FollowUpRepositoryImpl @Inject constructor(
    private val followUpDao: FollowUpDao,
    private val dispatchers: AppDispatchers,
) : FollowUpRepository {
    override fun observeFollowUpsForRefund(refundId: String): Flow<List<FollowUpRecord>> =
        followUpDao.observeForRefund(refundId).map { list -> list.map { it.toDomain() } }.flowOn(dispatchers.default)

    override fun observeFollowUpsForPurchase(purchaseId: String): Flow<List<FollowUpRecord>> =
        followUpDao.observeForPurchase(purchaseId).map { list -> list.map { it.toDomain() } }.flowOn(dispatchers.default)

    override fun observeAllFollowUps(): Flow<List<FollowUpRecord>> =
        followUpDao.observeAll().map { list -> list.map { it.toDomain() } }.flowOn(dispatchers.default)

    override suspend fun recordFollowUp(record: FollowUpRecord): AppResult<FollowUpRecord> =
        withContext(dispatchers.io) {
            runCatchingDomain {
                followUpDao.insert(record.toEntity())
                record
            }
        }
}

class ReminderRepositoryImpl @Inject constructor(
    private val database: ClaimMateDatabase,
    private val reminderDao: ReminderDao,
    private val appClock: AppClock,
    private val dispatchers: AppDispatchers,
) : ReminderRepository {
    override fun observeAllRules(): Flow<List<ReminderRule>> =
        reminderDao.observeAll().map { list -> list.map { it.toDomain() } }.flowOn(dispatchers.default)

    override fun observeRulesForOwner(ownerType: ReminderOwnerType, ownerId: String): Flow<List<ReminderRule>> =
        reminderDao.observeForOwner(ownerType.name, ownerId)
            .map { list -> list.map { it.toDomain() } }
            .flowOn(dispatchers.default)

    override suspend fun upsertRules(rules: List<ReminderRule>): AppResult<Unit> = withContext(dispatchers.io) {
        runCatchingDomain { reminderDao.upsertAll(rules.map { it.toEntity() }) }
    }

    override suspend fun updateScheduleState(id: String, state: ReminderScheduleState): AppResult<Unit> =
        withContext(dispatchers.io) {
            runCatchingDomain { reminderDao.updateScheduleState(id, state.name, appClock.now()) }
        }

    override suspend fun disableRulesForOwner(ownerType: ReminderOwnerType, ownerId: String): AppResult<Unit> =
        withContext(dispatchers.io) {
            runCatchingDomain { reminderDao.disableForOwner(ownerType.name, ownerId, appClock.now()) }
        }

    override suspend fun replaceRulesForOwner(
        ownerType: ReminderOwnerType,
        ownerId: String,
        rules: List<ReminderRule>,
    ): AppResult<Unit> = withContext(dispatchers.io) {
        runCatchingDomain {
            database.withTransaction {
                reminderDao.deleteForOwner(ownerType.name, ownerId)
                if (rules.isNotEmpty()) {
                    reminderDao.upsertAll(rules.map { it.toEntity() })
                }
            }
        }
    }

    override suspend fun deleteRulesForOwner(ownerType: ReminderOwnerType, ownerId: String): AppResult<Unit> =
        withContext(dispatchers.io) {
            runCatchingDomain { reminderDao.deleteForOwner(ownerType.name, ownerId) }
        }
}

class ActivityRepositoryImpl @Inject constructor(
    private val activityDao: ActivityDao,
    private val dispatchers: AppDispatchers,
) : ActivityRepository {
    override fun observeActivitiesForOwner(
        ownerType: ActivityOwnerType,
        ownerId: String,
    ): Flow<List<ActivityEntry>> =
        activityDao.observeForOwner(ownerType.name, ownerId)
            .map { list -> list.map { it.toDomain() } }
            .flowOn(dispatchers.default)

    override fun observeRecentActivities(limit: Int): Flow<List<ActivityEntry>> =
        activityDao.observeRecent(limit).map { list -> list.map { it.toDomain() } }.flowOn(dispatchers.default)

    override suspend fun appendActivity(entry: ActivityEntry): AppResult<Unit> = withContext(dispatchers.io) {
        runCatchingDomain { activityDao.insert(entry.toEntity()) }
    }
}

class DataMaintenanceRepositoryImpl @Inject constructor(
    private val database: ClaimMateDatabase,
    private val privateFileStorage: PrivateFileStorage,
    private val reminderScheduler: ReminderScheduler,
    private val settingsRepository: SettingsRepository,
    private val dispatchers: AppDispatchers,
) : DataMaintenanceRepository {
    override suspend fun deleteAllData(): AppResult<Unit> = withContext(dispatchers.io) {
        runCatchingDomain {
            reminderScheduler.cancelAll()
            database.withTransaction {
                database.activityDao().deleteAll()
                database.followUpDao().deleteAll()
                database.reminderDao().deleteAll()
                database.maintenanceDao().deleteAllServiceRecords()
                database.maintenanceDao().deleteAllSchedules()
                database.attachmentDao().deleteAllLinks()
                database.attachmentDao().deleteAll()
                database.refundDao().deleteAll()
                database.returnDao().deleteAll()
                database.warrantyDao().deleteAll()
                database.purchaseDao().deleteAll()
            }
            privateFileStorage.deleteAllManagedFiles()
            settingsRepository.clearAllPreferences()
            Unit
        }
    }
}
