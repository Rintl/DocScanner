package com.example.docscanner.data

import android.content.Context
import android.content.SharedPreferences

class AppPreferences(context: Context) {

    companion object {
        const val PREFERENCES_NAME = "docscanner_preferences"

        // Theme preferences
        const val KEY_DARK_MODE = "dark_mode"

        // Camera preferences
        const val KEY_AUTO_DETECT_DOCUMENT = "auto_detect_document"
        const val KEY_USE_FLASH = "use_flash"
        const val KEY_HIGH_QUALITY_SCAN = "high_quality_scan"
        const val KEY_USE_GRID = "use_grid"
        const val KEY_AUTO_ENHANCE = "auto_enhance"

        // Document preferences
        const val KEY_DEFAULT_CATEGORY = "default_category"

        // Workflow preferences
        const val KEY_AUTO_SAVE = "auto_save"
        const val KEY_ASK_DOCUMENT_NAME = "ask_document_name"
        const val KEY_ENABLE_OCR = "enable_ocr"

        // Language preferences
        const val KEY_OCR_LANGUAGE = "ocr_language"

        // Security preferences
        const val KEY_APP_LOCK = "app_lock"
        const val KEY_APP_LOCK_PIN = "app_lock_pin"

        // Backup preferences
        const val KEY_AUTO_BACKUP = "auto_backup"
        const val KEY_BACKUP_FREQUENCY = "backup_frequency"
        const val KEY_BACKUP_LOCATION = "backup_location"
    }

    private val preferences: SharedPreferences = context.getSharedPreferences(
        PREFERENCES_NAME, Context.MODE_PRIVATE
    )

    // Theme preferences
    fun setDarkMode(enabled: Boolean) {
        preferences.edit().putBoolean(KEY_DARK_MODE, enabled).apply()
    }

    fun getDarkMode(): Boolean {
        return preferences.getBoolean(KEY_DARK_MODE, false)
    }

    // Camera preferences
    fun setAutoDetectDocument(enabled: Boolean) {
        preferences.edit().putBoolean(KEY_AUTO_DETECT_DOCUMENT, enabled).apply()
    }

    fun getAutoDetectDocument(): Boolean {
        return preferences.getBoolean(KEY_AUTO_DETECT_DOCUMENT, true)
    }

    fun setUseFlash(enabled: Boolean) {
        preferences.edit().putBoolean(KEY_USE_FLASH, enabled).apply()
    }

    fun getUseFlash(): Boolean {
        return preferences.getBoolean(KEY_USE_FLASH, false)
    }

    fun setHighQualityScan(enabled: Boolean) {
        preferences.edit().putBoolean(KEY_HIGH_QUALITY_SCAN, enabled).apply()
    }

    fun getHighQualityScan(): Boolean {
        return preferences.getBoolean(KEY_HIGH_QUALITY_SCAN, true)
    }

    fun setUseGrid(enabled: Boolean) {
        preferences.edit().putBoolean(KEY_USE_GRID, enabled).apply()
    }

    fun getUseGrid(): Boolean {
        return preferences.getBoolean(KEY_USE_GRID, true)
    }

    fun setAutoEnhance(enabled: Boolean) {
        preferences.edit().putBoolean(KEY_AUTO_ENHANCE, enabled).apply()
    }

    fun getAutoEnhance(): Boolean {
        return preferences.getBoolean(KEY_AUTO_ENHANCE, true)
    }

    // Workflow preferences
    fun setAutoSave(enabled: Boolean) {
        preferences.edit().putBoolean(KEY_AUTO_SAVE, enabled).apply()
    }

    fun getAutoSave(): Boolean {
        return preferences.getBoolean(KEY_AUTO_SAVE, false)
    }

    fun setAskDocumentName(enabled: Boolean) {
        preferences.edit().putBoolean(KEY_ASK_DOCUMENT_NAME, enabled).apply()
    }

    fun getAskDocumentName(): Boolean {
        return preferences.getBoolean(KEY_ASK_DOCUMENT_NAME, true)
    }

    fun setEnableOcr(enabled: Boolean) {
        preferences.edit().putBoolean(KEY_ENABLE_OCR, enabled).apply()
    }

    fun getEnableOcr(): Boolean {
        return preferences.getBoolean(KEY_ENABLE_OCR, true)
    }

    fun setOcrLanguage(language: String) {
        preferences.edit().putString(KEY_OCR_LANGUAGE, language).apply()
    }

    fun getOcrLanguage(): String {
        return preferences.getString(KEY_OCR_LANGUAGE, "en") ?: "en"
    }

    // Document preferences
    fun setDefaultCategory(category: String) {
        preferences.edit().putString(KEY_DEFAULT_CATEGORY, category).apply()
    }

    fun getDefaultCategory(): String {
        return preferences.getString(KEY_DEFAULT_CATEGORY, "Документ") ?: "Документ"
    }

    // Security preferences
    fun setAppLock(enabled: Boolean) {
        preferences.edit().putBoolean(KEY_APP_LOCK, enabled).apply()
    }

    fun getAppLock(): Boolean {
        return preferences.getBoolean(KEY_APP_LOCK, false)
    }

    fun setAppLockPin(pin: String) {
        preferences.edit().putString(KEY_APP_LOCK_PIN, pin).apply()
    }

    fun getAppLockPin(): String {
        return preferences.getString(KEY_APP_LOCK_PIN, "") ?: ""
    }

    // Backup preferences
    fun setAutoBackup(enabled: Boolean) {
        preferences.edit().putBoolean(KEY_AUTO_BACKUP, enabled).apply()
    }

    fun getAutoBackup(): Boolean {
        return preferences.getBoolean(KEY_AUTO_BACKUP, false)
    }

    fun setBackupFrequency(days: Int) {
        preferences.edit().putInt(KEY_BACKUP_FREQUENCY, days).apply()
    }

    fun getBackupFrequency(): Int {
        return preferences.getInt(KEY_BACKUP_FREQUENCY, 7) // Default: 7 days
    }

    fun setBackupLocation(location: String) {
        preferences.edit().putString(KEY_BACKUP_LOCATION, location).apply()
    }

    fun getBackupLocation(): String {
        return preferences.getString(KEY_BACKUP_LOCATION, "local") ?: "local"
    }
}