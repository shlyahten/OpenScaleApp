package com.openscaleapp.di

import com.openscaleapp.data.ble.BleScaleScanner
import com.openscaleapp.data.local.WeighInRecordJsonSerializer
import com.openscaleapp.data.repository.DataStoreHistoryRepository
import com.openscaleapp.data.repository.DataStoreProfileRepository
import com.openscaleapp.data.repository.DataStoreSettingsRepository
import com.openscaleapp.domain.repository.HistoryRepository
import com.openscaleapp.domain.repository.ProfileRepository
import com.openscaleapp.domain.repository.ScaleScannerRepository
import com.openscaleapp.domain.repository.SettingsRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Qualifier
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.serialization.json.Json

@Retention(AnnotationRetention.RUNTIME)
@Qualifier
annotation class ApplicationScope

@Module
@InstallIn(SingletonComponent::class)
object AppProvidesModule {

    @Provides
    @Singleton
    @ApplicationScope
    fun provideApplicationScope(): CoroutineScope =
        CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Provides
    @Singleton
    fun provideJson(): Json = WeighInRecordJsonSerializer.defaultJson
}

@Module
@InstallIn(SingletonComponent::class)
abstract class AppBindsModule {

    @Binds
    @Singleton
    abstract fun bindScaleScannerRepository(impl: BleScaleScanner): ScaleScannerRepository

    @Binds
    @Singleton
    abstract fun bindProfileRepository(impl: DataStoreProfileRepository): ProfileRepository

    @Binds
    @Singleton
    abstract fun bindHistoryRepository(impl: DataStoreHistoryRepository): HistoryRepository

    @Binds
    @Singleton
    abstract fun bindSettingsRepository(impl: DataStoreSettingsRepository): SettingsRepository
}
