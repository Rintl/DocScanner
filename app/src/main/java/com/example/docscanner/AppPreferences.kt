package com.example.docscanner.data

import android.content.Context
import android.content.SharedPreferences

class AppPreferences(context: Context) {

    companion object {
        private const val PREFERENCES_NAME = "docscanner_preferences"
        private const val KEY_DARK_MODE = "dark_mode"
        private const val KEY_AUTO_DETECT_DOCUMENT = "auto_detect_document"
        private const val KEY_USE_FLASH = "use_flash"
        private const val KEY_HIGH_QUALITY_SCAN = "high_quality_scan"
        private const val KEY_USE_GRID = "use_grid"
        private const val KEY_DEFAULT_CATEGORY = "default_category"
        private const val KEY_AUTO_ENHANCE = "auto_enhance"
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

    // Document preferences
    fun setDefaultCategory(category: String) {
        preferences.edit().putString(KEY_DEFAULT_CATEGORY, category).apply()
    }

    fun getDefaultCategory(): String {
        return preferences.getString(KEY_DEFAULT_CATEGORY, "Документ") ?: "Документ"
    }
}