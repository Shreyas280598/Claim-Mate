package com.three.tech.claimmate.core.database

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.three.tech.claimmate.core.database.entity.PurchaseEntity
import com.three.tech.claimmate.core.database.entity.RefundEntity
import com.three.tech.claimmate.core.database.entity.RefundReceiptEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.Instant
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
class ClaimMateDatabaseTest {

    private lateinit var database: ClaimMateDatabase

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, ClaimMateDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun insertPurchaseAndObserve_persistsAndArchives() = runBlocking {
        val now = Instant.parse("2026-12-30T08:00:00Z")
        val entity = PurchaseEntity(
            id = "purchase-1",
            name = "OLED TV",
            purchaseDate = LocalDate.of(2026, 12, 1),
            amountMinor = 499900L,
            currencyCode = "INR",
            retailer = "Sample Store",
            category = "Electronics",
            brand = null,
            model = null,
            serialNumber = null,
            orderReference = null,
            invoiceNumber = null,
            notes = null,
            archivedAt = null,
            createdAt = now,
            updatedAt = now,
        )

        database.purchaseDao().insert(entity)
        assertEquals(1, database.purchaseDao().observeActivePurchases().first().size)

        database.purchaseDao().setArchived("purchase-1", now, now)
        assertEquals(0, database.purchaseDao().observeActivePurchases().first().size)
        assertEquals(1, database.purchaseDao().observeAllPurchases().first().size)
    }

    @Test
    fun deleteRefund_cascadesReceipts_andPurchaseDeleteSetsNullOnRefund() = runBlocking {
        val now = Instant.parse("2026-12-30T08:00:00Z")
        database.purchaseDao().insert(
            PurchaseEntity(
                id = "p-1",
                name = "Headphones",
                purchaseDate = LocalDate.of(2026, 12, 1),
                amountMinor = 499900L,
                currencyCode = "INR",
                retailer = "Store",
                category = null,
                brand = null,
                model = null,
                serialNumber = null,
                orderReference = null,
                invoiceNumber = null,
                notes = null,
                archivedAt = null,
                createdAt = now,
                updatedAt = now,
            ),
        )
        database.refundDao().insertRefund(
            RefundEntity(
                id = "r-1",
                purchaseId = "p-1",
                returnId = null,
                merchant = "Store",
                expectedAmountMinor = 499900L,
                currencyCode = "INR",
                requestDate = LocalDate.of(2026, 12, 2),
                expectedDate = LocalDate.of(2026, 12, 10),
                lifecycleOverride = "NONE",
                orderReference = null,
                refundReference = null,
                notes = null,
                createdAt = now,
                updatedAt = now,
            ),
        )
        database.refundDao().insertReceipt(
            RefundReceiptEntity(
                id = "rr-1",
                refundId = "r-1",
                receivedAmountMinor = 200000L,
                currencyCode = "INR",
                receiptDate = LocalDate.of(2026, 12, 5),
                note = null,
                reversedAt = null,
                createdAt = now,
                updatedAt = now,
            ),
        )

        database.purchaseDao().deleteById("p-1")
        val remainingRefund = database.refundDao().getById("r-1")
        assertNull(remainingRefund?.purchaseId)
        assertEquals(1, database.refundDao().observeReceipts("r-1").first().size)

        database.refundDao().deleteById("r-1")
        assertEquals(0, database.refundDao().observeReceipts("r-1").first().size)
    }
}
