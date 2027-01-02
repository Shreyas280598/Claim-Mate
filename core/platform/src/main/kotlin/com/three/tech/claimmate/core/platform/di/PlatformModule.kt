package com.three.tech.claimmate.core.platform.di

import com.three.tech.claimmate.core.common.AppClock
import com.three.tech.claimmate.core.common.AppDispatchers
import com.three.tech.claimmate.core.common.SystemAppClock
import com.three.tech.claimmate.core.platform.AndroidAppDispatchers
import com.three.tech.claimmate.core.platform.MlKitOcrService
import com.three.tech.claimmate.core.platform.PdfDocumentServiceImpl
import com.three.tech.claimmate.core.platform.PrivateFileStorageImpl
import com.three.tech.claimmate.core.platform.WorkManagerReminderScheduler
import com.three.tech.claimmate.domain.service.OcrService
import com.three.tech.claimmate.domain.service.PdfDocumentService
import com.three.tech.claimmate.domain.service.PrivateFileStorage
import com.three.tech.claimmate.domain.service.ReminderScheduler
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class PlatformModule {

    @Binds
    @Singleton
    abstract fun bindAppClock(impl: SystemAppClock): AppClock

    @Binds
    @Singleton
    abstract fun bindAppDispatchers(impl: AndroidAppDispatchers): AppDispatchers

    @Binds
    @Singleton
    abstract fun bindPrivateFileStorage(impl: PrivateFileStorageImpl): PrivateFileStorage

    @Binds
    @Singleton
    abstract fun bindPdfDocumentService(impl: PdfDocumentServiceImpl): PdfDocumentService

    @Binds
    @Singleton
    abstract fun bindOcrService(impl: MlKitOcrService): OcrService

    @Binds
    @Singleton
    abstract fun bindReminderScheduler(impl: WorkManagerReminderScheduler): ReminderScheduler
}
