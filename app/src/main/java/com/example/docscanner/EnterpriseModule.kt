package com.example.docscanner.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import com.example.docscanner.BuildConfig
import com.example.docscanner.enterprise.auth.EnterpriseAuthManager
import com.example.docscanner.enterprise.sync.DocumentSyncManager
import com.example.docscanner.enterprise.analytics.AnalyticsManager
import com.example.docscanner.enterprise.config.RemoteConfigManager
import com.example.docscanner.util.SecurityUtils
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import javax.inject.Qualifier
import javax.inject.Singleton

/**
 * Dagger модуль для корпоративных функций приложения
 */
@Module
@InstallIn(SingletonComponent::class)
object EnterpriseModule {

    @Retention(AnnotationRetention.BINARY)
    @Qualifier
    annotation class ApplicationScope

    @ApplicationScope
    @Provides
    @Singleton
    fun provideCoroutineScope() = CoroutineScope(SupervisorJob())

    @Provides
    @Singleton
    fun provideEnterpriseAuthManager(
        context: Context,
        dataStore: DataStore<Preferences>,
        securityUtils: SecurityUtils
    ): EnterpriseAuthManager {
        return EnterpriseAuthManager(context, dataStore, securityUtils)
    }

    @Provides
    @Singleton
    fun provideDocumentSyncManager(
        context: Context,
        @ApplicationScope applicationScope: CoroutineScope,
        authManager: EnterpriseAuthManager
    ): DocumentSyncManager {
        return DocumentSyncManager(
            context = context,
            coroutineScope = applicationScope,
            authManager = authManager,
            syncEndpoint = BuildConfig.SYNC_API_ENDPOINT,
            enableBackgroundSync = BuildConfig.ENABLE_BACKGROUND_SYNC
        )
    }

    @Provides
    @Singleton
    fun provideAnalyticsManager(
        context: Context,
        authManager: EnterpriseAuthManager
    ): AnalyticsManager {
        return AnalyticsManager(
            context = context,
            isAnalyticsEnabled = BuildConfig.ENABLE_ANALYTICS,
            authManager = authManager
        )
    }

    @Provides
    @Singleton
    fun provideRemoteConfigManager(
        context: Context,
        dataStore: DataStore<Preferences>,
        authManager: EnterpriseAuthManager
    ): RemoteConfigManager {
        return RemoteConfigManager(
            context = context,
            dataStore = dataStore,
            authManager = authManager,
            configEndpoint = BuildConfig.CONFIG_API_ENDPOINT
        )
    }
}