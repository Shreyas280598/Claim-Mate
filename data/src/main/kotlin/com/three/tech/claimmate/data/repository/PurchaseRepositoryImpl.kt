package com.three.tech.claimmate.data.repository

import com.three.tech.claimmate.core.common.AppClock
import com.three.tech.claimmate.core.common.AppDispatchers
import com.three.tech.claimmate.core.common.AppResult
import com.three.tech.claimmate.core.common.DomainError
import com.three.tech.claimmate.core.common.runCatchingDomain
import com.three.tech.claimmate.core.database.dao.PurchaseDao
import com.three.tech.claimmate.core.model.Purchase
import com.three.tech.claimmate.data.mapper.toDomain
import com.three.tech.claimmate.data.mapper.toEntity
import com.three.tech.claimmate.domain.repository.PurchaseRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.time.Instant
import javax.inject.Inject

class PurchaseRepositoryImpl @Inject constructor(
    private val purchaseDao: PurchaseDao,
    private val appClock: AppClock,
    private val dispatchers: AppDispatchers,
) : PurchaseRepository {

    override fun observePurchases(includeArchived: Boolean): Flow<List<Purchase>> {
        val source = if (includeArchived) {
            purchaseDao.observeAllPurchases()
        } else {
            purchaseDao.observeActivePurchases()
        }
        return source
            .map { entities -> entities.map { it.toDomain() } }
            .flowOn(dispatchers.default)
    }

    override fun observePurchase(id: String): Flow<Purchase?> =
        purchaseDao.observeById(id)
            .map { it?.toDomain() }
            .flowOn(dispatchers.default)

    override suspend fun getPurchase(id: String): Purchase? = withContext(dispatchers.io) {
        purchaseDao.getById(id)?.toDomain()
    }

    override suspend fun createPurchase(purchase: Purchase): AppResult<Purchase> =
        withContext(dispatchers.io) {
            runCatchingDomain {
                purchaseDao.insert(purchase.toEntity())
                purchase
            }
        }

    override suspend fun updatePurchase(purchase: Purchase): AppResult<Purchase> =
        withContext(dispatchers.io) {
            val existingResult = runCatchingDomain { purchaseDao.getById(purchase.id) }
            val existing = when (existingResult) {
                is AppResult.Success -> existingResult.value
                is AppResult.Error -> return@withContext existingResult
            } ?: return@withContext AppResult.Error(DomainError.NotFound)

            runCatchingDomain {
                val updated = purchase.copy(
                    createdAt = existing.createdAt,
                    updatedAt = appClock.now(),
                )
                purchaseDao.update(updated.toEntity())
                updated
            }
        }

    override suspend fun archivePurchase(id: String, archivedAt: Instant?): AppResult<Unit> =
        withContext(dispatchers.io) {
            runCatchingDomain {
                purchaseDao.setArchived(id = id, archivedAt = archivedAt, updatedAt = appClock.now())
            }
        }

    override suspend fun deletePurchase(id: String): AppResult<Unit> =
        withContext(dispatchers.io) {
            runCatchingDomain {
                purchaseDao.deleteById(id)
            }
        }
}
