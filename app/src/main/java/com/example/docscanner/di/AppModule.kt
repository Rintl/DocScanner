package com.example.docscanner.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStoreFile
import androidx.room.Room
import com.example.docscanner.data.AppPreferences
import com.example.docscanner.data.room.AppDatabase
import com.example.docscanner.data.room.dao.CategoryDao
import com.example.docscanner.data.room.dao.DocumentDao
import com.example.docscanner.data.room.dao.TagDao
import com.example.docscanner.domain.ai.AIDocumentProcessor
import com.example.docscanner.domain.ai.ContentExtractionService
import com.example.docscanner.domain.ai.DocumentUnderstandingService
import com.example.docscanner.domain.ai.LocalAIModelManager
import com.example.docscanner.domain.ocr.DocumentClassifier
import com.example.docscanner.domain.ocr.OcrEngine
import com.example.docscanner.util.ImageProcessor
import com.example.docscanner.util.SecurityUtils
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import net.sqlcipher.database.SQLiteDatabase
import net.sqlcipher.database.SupportFactory
import javax.inject.Qualifier
import javax.inject.Singleton

/**
 * Квалификаторы для корутин
 */
@Retention(AnnotationRetention.BINARY)
@Qualifier
annotation class IoDispatcher

@Retention(AnnotationRetention.BINARY)
@Qualifier
annotation class DefaultDispatcher

@Retention(AnnotationRetention.BINARY)
@Qualifier
annotation class ApplicationScope

/**
 * Основной модуль Hilt для предоставления зависимостей.
 */
@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    /**
     * Предоставляет диспетчер IO для корутин
     */
    @IoDispatcher
    @Provides
    fun providesIoDispatcher(): CoroutineDispatcher = Dispatchers.IO

    /**
     * Предоставляет диспетчер Default для корутин
     */
    @DefaultDispatcher
    @Provides
    fun providesDefaultDispatcher(): CoroutineDispatcher = Dispatchers.Default

    /**
     * Предоставляет корутин скоуп уровня приложения для операций, которые должны выполняться
     * независимо от жизненного цикла компонентов Android
     */
    @Singleton
    @ApplicationScope
    @Provides
    fun providesCoroutineScope(
        @DefaultDispatcher defaultDispatcher: CoroutineDispatcher
    ): CoroutineScope = CoroutineScope(SupervisorJob() + defaultDispatcher)

    /**
     * Предоставляет хранилище настроек DataStore
     */
    @Singleton
    @Provides
    fun providePreferencesDataStore(@ApplicationContext appContext: Context): DataStore<Preferences> {
        return PreferenceDataStoreFactory.create {
            appContext.preferencesDataStoreFile("app_preferences")
        }
    }

    /**
     * Предоставляет класс для работы с настройками приложения
     */
    @Singleton
    @Provides
    fun provideAppPreferences(dataStore: DataStore<Preferences>): AppPreferences {
        return AppPreferences(dataStore)
    }

    /**
     * Предоставляет экземпляр базы данных Room
     */
    @Singleton
    @Provides
    fun provideAppDatabase(
        @ApplicationContext appContext: Context,
        securityUtils: SecurityUtils
    ): AppDatabase {
        val builder = Room.databaseBuilder(
            appContext,
            AppDatabase::class.java,
            "docscanner.db"
        )
            .fallbackToDestructiveMigration() // В продакшене заменить на правильные миграции

        // Добавляем шифрование, если доступен ключ
        val passphrase = securityUtils.getDatabaseEncryptionKey()
        if (!passphrase.isNullOrEmpty()) {
            val factory = SupportFactory(SQLiteDatabase.getBytes(passphrase.toCharArray()))
            builder.openHelperFactory(factory)
        }

        return builder.build()
    }

    /**
     * Предоставляет DAO для работы с документами
     */
    @Singleton
    @Provides
    fun provideDocumentDao(database: AppDatabase): DocumentDao = database.documentDao()

    /**
     * Предоставляет DAO для работы с категориями
     */
    @Singleton
    @Provides
    fun provideCategoryDao(database: AppDatabase): CategoryDao = database.categoryDao()

    /**
     * Предоставляет DAO для работы с тегами
     */
    @Singleton
    @Provides
    fun provideTagDao(database: AppDatabase): TagDao = database.tagDao()

    /**
     * Предоставляет утилиту для работы с безопасностью
     */
    @Singleton
    @Provides
    fun provideSecurityUtils(@ApplicationContext context: Context): SecurityUtils {
        return SecurityUtils(context)
    }

    /**
     * Предоставляет утилиту для обработки изображений
     */
    @Singleton
    @Provides
    fun provideImageProcessor(@ApplicationContext context: Context): ImageProcessor {
        return ImageProcessor(context)
    }

    /**
     * Предоставляет движок OCR для распознавания текста
     */
    @Singleton
    @Provides
    fun provideOcrEngine(
        @ApplicationContext context: Context,
        imageProcessor: ImageProcessor
    ): OcrEngine {
        return OcrEngine(context, imageProcessor)
    }

    /**
     * Предоставляет классификатор документов
     */
    @Singleton
    @Provides
    fun provideDocumentClassifier(): DocumentClassifier {
        return DocumentClassifier()
    }

    /**
     * Предоставляет объект для локальной обработки ИИ
     */
    @Singleton
    @Provides
    fun provideLocalAIModelManager(@ApplicationContext context: Context): LocalAIModelManager {
        return LocalAIModelManager(context)
    }

    /**
     * Предоставляет сервис для получения AI-понимания документов
     */
    @Singleton
    @Provides
    fun provideDocumentUnderstandingService(
        @ApplicationContext context: Context,
        localAIModelManager: LocalAIModelManager
    ): DocumentUnderstandingService {
        return DocumentUnderstandingService(context, localAIModelManager)
    }

    /**
     * Предоставляет сервис для извлечения контента из документов
     */
    @Singleton
    @Provides
    fun provideContentExtractionService(
        @ApplicationContext context: Context,
        localAIModelManager: LocalAIModelManager
    ): ContentExtractionService {
        return ContentExtractionService(context, localAIModelManager)
    }

    /**
     * Предоставляет процессор для AI-обработки документов
     */
    @Singleton
    @Provides
    fun provideAIDocumentProcessor(
        @ApplicationContext context: Context,
        documentUnderstandingService: DocumentUnderstandingService,
        contentExtractionService: ContentExtractionService
    ): AIDocumentProcessor {
        return AIDocumentProcessor(context, documentUnderstandingService, contentExtractionService)
    }
}