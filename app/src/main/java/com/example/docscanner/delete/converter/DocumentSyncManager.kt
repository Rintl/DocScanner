package com.example.docscanner.enterprise.sync

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import androidx.work.*
import com.example.docscanner.data.repositories.DocumentRepository
import com.example.docscanner.delete.converter.EnterpriseAuthManager
import com.example.docscanner.enterprise.sync.workers.DocumentSyncWorker
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Статус синхронизации документов
 */
enum class SyncStatus {
    IDLE,           // Нет активной синхронизации
    SYNCING,        // Идет синхронизация
    SUCCESS,        // Синхронизация успешно завершена
    ERROR,          // Ошибка при синхронизации
    NO_CONNECTION   // Нет соединения с сетью
}

/**
 * Менеджер для синхронизации документов с корпоративным хранилищем
 */
@Singleton
class DocumentSyncManager @Inject constructor(
    private val context: Context,
    private val coroutineScope: CoroutineScope,
    private val authManager: EnterpriseAuthManager,
    private val syncEndpoint: String = "https://api.company.com/sync",
    private val enableBackgroundSync: Boolean = true
) {
    companion object {
        private const val SYNC_WORK_NAME = "document_sync_work"
        private const val SYNC_INTERVAL_HOURS = 1L
    }

    private val _syncStatus = MutableStateFlow(SyncStatus.IDLE)
    val syncStatus: StateFlow<SyncStatus> = _syncStatus.asStateFlow()

    private val _lastSyncTime = MutableStateFlow<Long?>(null)
    val lastSyncTime: StateFlow<Long?> = _lastSyncTime.asStateFlow()

    private val _syncProgress = MutableStateFlow(0f)
    val syncProgress: StateFlow<Float> = _syncProgress.asStateFlow()

    @Inject
    lateinit var documentRepository: DocumentRepository

    /**
     * Инициализация менеджера и настройка периодической синхронизации
     */
    fun init() {
        if (enableBackgroundSync) {
            setupPeriodicSync()
        }
    }

    /**
     * Настройка периодической синхронизации через WorkManager
     */
    private fun setupPeriodicSync() {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .setRequiresBatteryNotLow(true)
            .build()

        val syncRequest = PeriodicWorkRequestBuilder<DocumentSyncWorker>(
            SYNC_INTERVAL_HOURS, TimeUnit.HOURS
        )
            .setConstraints(constraints)
            .setBackoffCriteria(
                BackoffPolicy.LINEAR,
                PeriodicWorkRequest.MIN_BACKOFF_MILLIS,
                TimeUnit.MILLISECONDS
            )
            .build()

        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            SYNC_WORK_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            syncRequest
        )
    }

    /**
     * Запуск синхронизации вручную
     */
    fun syncNow() {
        coroutineScope.launch {
            // Проверяем соединение с сетью
            if (!isNetworkAvailable()) {
                _syncStatus.update { SyncStatus.NO_CONNECTION }
                return@launch
            }

            try {
                _syncStatus.update { SyncStatus.SYNCING }
                _syncProgress.update { 0f }

                // Получаем токен авторизации
                val token = authManager.getAuthToken()
                if (token.isNullOrEmpty()) {
                    _syncStatus.update { SyncStatus.ERROR }
                    return@launch
                }

                // Получаем список несинхронизированных документов
                val unsyncedDocs = documentRepository.getUnsyncedDocuments()

                // Имитация синхронизации с отображением прогресса
                val totalDocs = unsyncedDocs.size
                if (totalDocs == 0) {
                    _syncStatus.update { SyncStatus.SUCCESS }
                    _lastSyncTime.update { System.currentTimeMillis() }
                    return@launch
                }

                // Синхронизируем каждый документ
                unsyncedDocs.forEachIndexed { index, document ->
                    // Здесь должен быть реальный API запрос к серверу
                    // simulateUploadToServer(document)

                    // Обновляем прогресс
                    _syncProgress.update { (index + 1).toFloat() / totalDocs }

                    // Обновляем статус синхронизации документа
                    documentRepository.updateSyncStatus(document.id, SyncStatus.SUCCESS.ordinal)
                }

                // Успешное завершение
                _syncStatus.update { SyncStatus.SUCCESS }
                _lastSyncTime.update { System.currentTimeMillis() }
            } catch (e: Exception) {
                _syncStatus.update { SyncStatus.ERROR }
            }
        }
    }

    /**
     * Отмена текущей синхронизации
     */
    fun cancelSync() {
        if (_syncStatus.value == SyncStatus.SYNCING) {
            WorkManager.getInstance(context).cancelUniqueWork(SYNC_WORK_NAME)
            _syncStatus.update { SyncStatus.IDLE }
        }
    }

    /**
     * Проверка доступности сети
     */
    private fun isNetworkAvailable(): Boolean {
        val connectivityManager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            val network = connectivityManager.activeNetwork ?: return false
            val activeNetwork = connectivityManager.getNetworkCapabilities(network) ?: return false

            return when {
                activeNetwork.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> true
                activeNetwork.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> true
                activeNetwork.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> true
                else -> false
            }
        } else {
            @Suppress("DEPRECATION")
            val networkInfo = connectivityManager.activeNetworkInfo
            @Suppress("DEPRECATION")
            return networkInfo != null && networkInfo.isConnected
        }
    }
}