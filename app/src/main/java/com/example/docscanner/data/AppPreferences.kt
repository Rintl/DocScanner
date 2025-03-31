package com.example.docscanner.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStoreFile
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Менеджер настроек приложения на основе DataStore
 */
@Singleton
class AppPreferences @Inject constructor(
    private val dataStore: DataStore<Preferences>
) {
    companion object {
        const val PREFERENCES_NAME = "app_preferences"

        // Ключи настроек
        val DARK_MODE = booleanPreferencesKey("dark_mode")
        val AUTO_DETECT_DOCUMENT = booleanPreferencesKey("auto_detect_document")
        val USE_FLASH = booleanPreferencesKey("use_flash")
        val HIGH_QUALITY_SCAN = booleanPreferencesKey("high_quality_scan")
        val USE_GRID = booleanPreferencesKey("use_grid")
        val AUTO_ENHANCE = booleanPreferencesKey("auto_enhance")
        val DEFAULT_CATEGORY = stringPreferencesKey("default_category")
        val AUTO_SAVE = booleanPreferencesKey("auto_save")
        val ASK_DOCUMENT_NAME = booleanPreferencesKey("ask_document_name")
        val ENABLE_OCR = booleanPreferencesKey("enable_ocr")
        val OCR_LANGUAGE = stringPreferencesKey("ocr_language")
        val APP_LOCK = booleanPreferencesKey("app_lock")
        val APP_LOCK_PIN = stringPreferencesKey("app_lock_pin")
        val AUTO_BACKUP = booleanPreferencesKey("auto_backup")
        val BACKUP_FREQUENCY = intPreferencesKey("backup_frequency")
        val BACKUP_LOCATION = stringPreferencesKey("backup_location")

        // Singleton провайдер для удобного создания экземпляра DataStore
        fun create(context: Context): DataStore<Preferences> {
            return androidx.datastore.preferences.core.PreferenceDataStoreFactory.create {
                context.preferencesDataStoreFile(PREFERENCES_NAME)
            }
        }
    }

    // Flow настроек для активного наблюдения
    val darkModeFlow: Flow<Boolean> = dataStore.data.map { it[DARK_MODE] ?: false }
    val autoDetectDocumentFlow: Flow<Boolean> = dataStore.data.map { it[AUTO_DETECT_DOCUMENT] ?: true }
    val useFlashFlow: Flow<Boolean> = dataStore.data.map { it[USE_FLASH] ?: false }
    val highQualityScanFlow: Flow<Boolean> = dataStore.data.map { it[HIGH_QUALITY_SCAN] ?: true }
    val useGridFlow: Flow<Boolean> = dataStore.data.map { it[USE_GRID] ?: true }
    val autoEnhanceFlow: Flow<Boolean> = dataStore.data.map { it[AUTO_ENHANCE] ?: true }
    val defaultCategoryFlow: Flow<String> = dataStore.data.map { it[DEFAULT_CATEGORY] ?: "Документ" }
    val autoSaveFlow: Flow<Boolean> = dataStore.data.map { it[AUTO_SAVE] ?: false }
    val askDocumentNameFlow: Flow<Boolean> = dataStore.data.map { it[ASK_DOCUMENT_NAME] ?: true }
    val enableOcrFlow: Flow<Boolean> = dataStore.data.map { it[ENABLE_OCR] ?: true }
    val ocrLanguageFlow: Flow<String> = dataStore.data.map { it[OCR_LANGUAGE] ?: "ru" }
    val appLockFlow: Flow<Boolean> = dataStore.data.map { it[APP_LOCK] ?: false }
    val autoBackupFlow: Flow<Boolean> = dataStore.data.map { it[AUTO_BACKUP] ?: false }
    val backupFrequencyFlow: Flow<Int> = dataStore.data.map { it[BACKUP_FREQUENCY] ?: 7 }
    val backupLocationFlow: Flow<String> = dataStore.data.map { it[BACKUP_LOCATION] ?: "local" }

    // Theme preferences
    suspend fun setDarkMode(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[DARK_MODE] = enabled
        }
    }

    fun getDarkMode(): Boolean = runBlocking {
        dataStore.data.first()[DARK_MODE] ?: false
    }

    // Camera preferences
    suspend fun setAutoDetectDocument(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[AUTO_DETECT_DOCUMENT] = enabled
        }
    }

    fun getAutoDetectDocument(): Boolean = runBlocking {
        dataStore.data.first()[AUTO_DETECT_DOCUMENT] ?: true
    }

    suspend fun setUseFlash(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[USE_FLASH] = enabled
        }
    }

    fun getUseFlash(): Boolean = runBlocking {
        dataStore.data.first()[USE_FLASH] ?: false
    }

    suspend fun setHighQualityScan(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[HIGH_QUALITY_SCAN] = enabled
        }
    }

    fun getHighQualityScan(): Boolean = runBlocking {
        dataStore.data.first()[HIGH_QUALITY_SCAN] ?: true
    }

    suspend fun setUseGrid(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[USE_GRID] = enabled
        }
    }

    fun getUseGrid(): Boolean = runBlocking {
        dataStore.data.first()[USE_GRID] ?: true
    }

    suspend fun setAutoEnhance(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[AUTO_ENHANCE] = enabled
        }
    }

    fun getAutoEnhance(): Boolean = runBlocking {
        dataStore.data.first()[AUTO_ENHANCE] ?: true
    }

    // Workflow preferences
    suspend fun setAutoSave(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[AUTO_SAVE] = enabled
        }
    }

    fun getAutoSave(): Boolean = runBlocking {
        dataStore.data.first()[AUTO_SAVE] ?: false
    }

    suspend fun setAskDocumentName(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[ASK_DOCUMENT_NAME] = enabled
        }
    }

    fun getAskDocumentName(): Boolean = runBlocking {
        dataStore.data.first()[ASK_DOCUMENT_NAME] ?: true
    }

    suspend fun setEnableOcr(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[ENABLE_OCR] = enabled
        }
    }

    fun getEnableOcr(): Boolean = runBlocking {
        dataStore.data.first()[ENABLE_OCR] ?: true
    }

    suspend fun setOcrLanguage(language: String) {
        dataStore.edit { preferences ->
            preferences[OCR_LANGUAGE] = language
        }
    }

    fun getOcrLanguage(): String = runBlocking {
        dataStore.data.first()[OCR_LANGUAGE] ?: "ru"
    }

    // Document preferences
    suspend fun setDefaultCategory(category: String) {
        dataStore.edit { preferences ->
            preferences[DEFAULT_CATEGORY] = category
        }
    }

    fun getDefaultCategory(): String = runBlocking {
        dataStore.data.first()[DEFAULT_CATEGORY] ?: "Документ"
    }

    // Security preferences
    suspend fun setAppLock(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[APP_LOCK] = enabled
        }
    }

    fun getAppLock(): Boolean = runBlocking {
        dataStore.data.first()[APP_LOCK] ?: false
    }

    suspend fun setAppLockPin(pin: String) {
        dataStore.edit { preferences ->
            preferences[APP_LOCK_PIN] = pin
        }
    }

    fun getAppLockPin(): String = runBlocking {
        dataStore.data.first()[APP_LOCK_PIN] ?: ""
    }

    // Backup preferences
    suspend fun setAutoBackup(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[AUTO_BACKUP] = enabled
        }
    }

    fun getAutoBackup(): Boolean = runBlocking {
        dataStore.data.first()[AUTO_BACKUP] ?: false
    }

    suspend fun setBackupFrequency(days: Int) {
        dataStore.edit { preferences ->
            preferences[BACKUP_FREQUENCY] = days
        }
    }

    fun getBackupFrequency(): Int = runBlocking {
        dataStore.data.first()[BACKUP_FREQUENCY] ?: 7 // Default: 7 days
    }

    suspend fun setBackupLocation(location: String) {
        dataStore.edit { preferences ->
            preferences[BACKUP_LOCATION] = location
        }
    }

    fun getBackupLocation(): String = runBlocking {
        dataStore.data.first()[BACKUP_LOCATION] ?: "local"
    }

    // Сброс настроек к значениям по умолчанию
    suspend fun resetToDefaults() {
        dataStore.edit { preferences ->
            preferences.clear()
        }
    }
}