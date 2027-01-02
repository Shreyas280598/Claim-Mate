package com.three.tech.claimmate.data.di

import com.three.tech.claimmate.data.export.ZipExportServiceImpl
import com.three.tech.claimmate.data.repository.ActivityRepositoryImpl
import com.three.tech.claimmate.data.repository.AttachmentRepositoryImpl
import com.three.tech.claimmate.data.repository.DataMaintenanceRepositoryImpl
import com.three.tech.claimmate.data.repository.FollowUpRepositoryImpl
import com.three.tech.claimmate.data.repository.MaintenanceRepositoryImpl
import com.three.tech.claimmate.data.repository.PurchaseRepositoryImpl
import com.three.tech.claimmate.data.repository.RefundRepositoryImpl
import com.three.tech.claimmate.data.repository.ReminderRepositoryImpl
import com.three.tech.claimmate.data.repository.ReturnRepositoryImpl
import com.three.tech.claimmate.data.repository.SettingsRepositoryImpl
import com.three.tech.claimmate.data.repository.WarrantyRepositoryImpl
import com.three.tech.claimmate.domain.repository.ActivityRepository
import com.three.tech.claimmate.domain.repository.AttachmentRepository
import com.three.tech.claimmate.domain.repository.DataMaintenanceRepository
import com.three.tech.claimmate.domain.repository.FollowUpRepository
import com.three.tech.claimmate.domain.repository.MaintenanceRepository
import com.three.tech.claimmate.domain.repository.PurchaseRepository
import com.three.tech.claimmate.domain.repository.RefundRepository
import com.three.tech.claimmate.domain.repository.ReminderRepository
import com.three.tech.claimmate.domain.repository.ReturnRepository
import com.three.tech.claimmate.domain.repository.SettingsRepository
import com.three.tech.claimmate.domain.repository.WarrantyRepository
import com.three.tech.claimmate.domain.service.ExportService
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class DataModule {

    @Binds
    @Singleton
    abstract fun bindSettingsRepository(impl: SettingsRepositoryImpl): SettingsRepository

    @Binds
    @Singleton
    abstract fun bindPurchaseRepository(impl: PurchaseRepositoryImpl): PurchaseRepository

    @Binds
    @Singleton
    abstract fun bindWarrantyRepository(impl: WarrantyRepositoryImpl): WarrantyRepository

    @Binds
    @Singleton
    abstract fun bindReturnRepository(impl: ReturnRepositoryImpl): ReturnRepository

    @Binds
    @Singleton
    abstract fun bindRefundRepository(impl: RefundRepositoryImpl): RefundRepository

    @Binds
    @Singleton
    abstract fun bindAttachmentRepository(impl: AttachmentRepositoryImpl): AttachmentRepository

    @Binds
    @Singleton
    abstract fun bindMaintenanceRepository(impl: MaintenanceRepositoryImpl): MaintenanceRepository

    @Binds
    @Singleton
    abstract fun bindFollowUpRepository(impl: FollowUpRepositoryImpl): FollowUpRepository

    @Binds
    @Singleton
    abstract fun bindReminderRepository(impl: ReminderRepositoryImpl): ReminderRepository

    @Binds
    @Singleton
    abstract fun bindActivityRepository(impl: ActivityRepositoryImpl): ActivityRepository

    @Binds
    @Singleton
    abstract fun bindDataMaintenanceRepository(impl: DataMaintenanceRepositoryImpl): DataMaintenanceRepository

    @Binds
    @Singleton
    abstract fun bindExportService(impl: ZipExportServiceImpl): ExportService
}
