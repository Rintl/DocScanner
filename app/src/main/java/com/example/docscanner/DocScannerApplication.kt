package com.example.docscanner

import android.app.Application
import androidx.appcompat.app.AppCompatDelegate
import com.example.docscanner.data.AppPreferences
import org.opencv.android.OpenCVLoader

class DocScannerApplication : Application() {

    init {
        // Инициализация OpenCV при создании приложения
        if (!OpenCVLoader.initDebug()) {
            // Если инициализация не удалась, можно добавить обработку ошибки
            android.util.Log.e("OpenCV", "Ошибка инициализации OpenCV")
        } else {
            android.util.Log.d("OpenCV", "OpenCV успешно инициализирован")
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