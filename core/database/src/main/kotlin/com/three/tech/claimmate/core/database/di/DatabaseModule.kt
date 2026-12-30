package com.three.tech.claimmate.core.database.di

import android.content.Context
import androidx.room.Room
import com.three.tech.claimmate.core.database.ClaimMateDatabase
import com.three.tech.claimmate.core.database.dao.ActivityDao
import com.three.tech.claimmate.core.database.dao.AttachmentDao
import com.three.tech.claimmate.core.database.dao.FollowUpDao
import com.three.tech.claimmate.core.database.dao.MaintenanceDao
import com.three.tech.claimmate.core.database.dao.PurchaseDao
import com.three.tech.claimmate.core.database.dao.RefundDao
import com.three.tech.claimmate.core.database.dao.ReminderDao
import com.three.tech.claimmate.core.database.dao.ReturnDao
import com.three.tech.claimmate.core.database.dao.WarrantyDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideClaimMateDatabase(
        @ApplicationContext context: Context,
    ): ClaimMateDatabase = Room.databaseBuilder(
        context,
        ClaimMateDatabase::class.java,
        ClaimMateDatabase.DATABASE_NAME,
    ).build()

    @Provides
    fun providePurchaseDao(db: ClaimMateDatabase): PurchaseDao = db.purchaseDao()

    @Provides
    fun provideWarrantyDao(db: ClaimMateDatabase): WarrantyDao = db.warrantyDao()

    @Provides
    fun provideReturnDao(db: ClaimMateDatabase): ReturnDao = db.returnDao()

    @Provides
    fun provideRefundDao(db: ClaimMateDatabase): RefundDao = db.refundDao()

    @Provides
    fun provideAttachmentDao(db: ClaimMateDatabase): AttachmentDao = db.attachmentDao()

    @Provides
    fun provideMaintenanceDao(db: ClaimMateDatabase): MaintenanceDao = db.maintenanceDao()

    @Provides
    fun provideReminderDao(db: ClaimMateDatabase): ReminderDao = db.reminderDao()

    @Provides
    fun provideFollowUpDao(db: ClaimMateDatabase): FollowUpDao = db.followUpDao()

    @Provides
    fun provideActivityDao(db: ClaimMateDatabase): ActivityDao = db.activityDao()
}
