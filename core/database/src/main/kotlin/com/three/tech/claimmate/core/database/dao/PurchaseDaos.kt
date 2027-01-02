package com.three.tech.claimmate.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.three.tech.claimmate.core.database.entity.PurchaseEntity
import com.three.tech.claimmate.core.database.entity.ReturnEntity
import com.three.tech.claimmate.core.database.entity.WarrantyEntity
import kotlinx.coroutines.flow.Flow
import java.time.Instant

@Dao
interface PurchaseDao {
    @Query("SELECT * FROM purchases WHERE archivedAt IS NULL ORDER BY purchaseDate DESC, createdAt DESC")
    fun observeActivePurchases(): Flow<List<PurchaseEntity>>

    @Query("SELECT * FROM purchases ORDER BY purchaseDate DESC, createdAt DESC")
    fun observeAllPurchases(): Flow<List<PurchaseEntity>>

    @Query("SELECT * FROM purchases ORDER BY purchaseDate DESC, createdAt DESC")
    suspend fun getAllOnce(): List<PurchaseEntity>

    @Query("SELECT * FROM purchases WHERE id = :id LIMIT 1")
    fun observeById(id: String): Flow<PurchaseEntity?>

    @Query("SELECT * FROM purchases WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): PurchaseEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(entity: PurchaseEntity)

    @Update
    suspend fun update(entity: PurchaseEntity)

    @Query("UPDATE purchases SET archivedAt = :archivedAt, updatedAt = :updatedAt WHERE id = :id")
    suspend fun setArchived(id: String, archivedAt: Instant?, updatedAt: Instant)

    @Query("DELETE FROM purchases WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM purchases")
    suspend fun deleteAll()
}

@Dao
interface WarrantyDao {
    @Query("SELECT * FROM warranties WHERE purchaseId = :purchaseId ORDER BY confirmedEndDate ASC")
    fun observeForPurchase(purchaseId: String): Flow<List<WarrantyEntity>>

    @Query("SELECT * FROM warranties ORDER BY confirmedEndDate ASC")
    fun observeAll(): Flow<List<WarrantyEntity>>

    @Query("SELECT * FROM warranties ORDER BY confirmedEndDate ASC")
    suspend fun getAllOnce(): List<WarrantyEntity>

    @Query("SELECT * FROM warranties WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): WarrantyEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: WarrantyEntity)

    @Query("DELETE FROM warranties WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM warranties")
    suspend fun deleteAll()
}

@Dao
interface ReturnDao {
    @Query("SELECT * FROM returns WHERE purchaseId = :purchaseId ORDER BY eligibilityDeadline ASC")
    fun observeForPurchase(purchaseId: String): Flow<List<ReturnEntity>>

    @Query("SELECT * FROM returns ORDER BY eligibilityDeadline ASC")
    fun observeAll(): Flow<List<ReturnEntity>>

    @Query("SELECT * FROM returns ORDER BY eligibilityDeadline ASC")
    suspend fun getAllOnce(): List<ReturnEntity>

    @Query("SELECT * FROM returns WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): ReturnEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: ReturnEntity)

    @Query("DELETE FROM returns WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM returns")
    suspend fun deleteAll()
}
