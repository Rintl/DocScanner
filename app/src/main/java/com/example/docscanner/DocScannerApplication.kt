package com.example.docscanner

import android.app.Application
import androidx.appcompat.app.AppCompatDelegate
import com.example.docscanner.data.AppPreferences

class DocScannerApplication : Application() {

    override fun onCreate() {
        super.onCreate()

        // Инициализация настроек
        val preferences = AppPreferences(this)

        // Применяем тему в зависимости от сохранённых настроек
        if (preferences.getDarkMode()) {
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES)
        } else {
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO)
        }
    }
}