package com.three.tech.claimmate.data.di

import com.three.tech.claimmate.data.repository.PurchaseRepositoryImpl
import com.three.tech.claimmate.data.repository.SettingsRepositoryImpl
import com.three.tech.claimmate.domain.repository.PurchaseRepository
import com.three.tech.claimmate.domain.repository.SettingsRepository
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
}
