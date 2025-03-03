package com.example.docscanner

import android.app.Application
import androidx.appcompat.app.AppCompatDelegate
import com.example.docscanner.data.AppPreferences

class DocScannerApplication : Application() {

    init {
        // Инициализация OpenCV при создании приложения
        try {
            System.loadLibrary("opencv_java4")
            android.util.Log.d("OpenCV", "OpenCV успешно инициализирован")
        } catch (e: Exception) {
            android.util.Log.e("OpenCV", "Ошибка инициализации OpenCV: ${e.message}")
        }
    }

    override fun onCreate() {
        super.onCreate()

        // Initialize preferences
        val preferences = AppPreferences(this)

        // Apply theme based on saved preference
        if (preferences.getDarkMode()) {
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES)
        } else {
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO)
        }
    }
}