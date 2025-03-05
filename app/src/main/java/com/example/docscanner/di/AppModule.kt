package com.example.docscanner.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStoreFile
import com.example.docscanner.data.AppDatabase
import com.example.docscanner.data.daos.CategoryDao
import com.example.docscanner.data.daos.DocumentDao
import com.example.docscanner.data.daos.DocumentTagDao
import com.example.docscanner.data.daos.TagDao
import com.example.docscanner.data.repositories.DocumentRepository
import com.example.docscanner.data.repositories.DocumentRepositoryImpl
import com.example.docscanner.utils.OcrCache
import com.example.docscanner.utils.OcrProcessor
import com.example.docscanner.utils.SecurityUtils
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    private const val OCR_CACHE_PREFERENCES = "ocr_cache_preferences"

    @Provides
    @Singleton
    fun provideAppDatabase(
        @ApplicationContext context: Context,
        securityUtils: SecurityUtils
    ): AppDatabase {
        // Получаем секретный ключ для шифрования базы данных
        val passphrase = securityUtils.getDatabaseEncryptionKey()
        return AppDatabase.getInstance(context, passphrase)
    }

    @Provides
    @Singleton
    fun provideDocumentDao(database: AppDatabase): DocumentDao {
        return database.documentDao()
    }

    @Provides
    @Singleton
    fun provideCategoryDao(database: AppDatabase): CategoryDao {
        return database.categoryDao()
    }

    @Provides
    @Singleton
    fun provideTagDao(database: AppDatabase): TagDao {
        return database.tagDao()
    }

    @Provides
    @Singleton
    fun provideDocumentTagDao(database: AppDatabase): DocumentTagDao {
        return database.documentTagDao()
    }

    @Provides
    @Singleton
    fun provideDocumentRepository(
        documentDao: DocumentDao,
        documentTagDao: DocumentTagDao
    ): DocumentRepository {
        return DocumentRepositoryImpl(documentDao, documentTagDao)
    }

    @Provides
    @Singleton
    fun provideDataStore(@ApplicationContext context: Context): DataStore<Preferences> {
        return PreferenceDataStoreFactory.create {
            context.preferencesDataStoreFile("app_preferences")
        }
    }

    @Provides
    @Singleton
    fun provideOcrCache(dataStore: DataStore<Preferences>): OcrCache {
        return OcrCache(dataStore)
    }

    @Provides
    @Singleton
    fun provideOcrProcessor(
        @ApplicationContext context: Context,
        ocrCache: OcrCache
    ): OcrProcessor {
        return OcrProcessor(context, ocrCache)
    }

    @Provides
    @Singleton
    fun provideSecurityUtils(@ApplicationContext context: Context): SecurityUtils {
        return SecurityUtils(context)
    }
}