package com.example.docscanner

import android.app.Application
import androidx.appcompat.app.AppCompatDelegate
import data.AppPreferences
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltAndroidApp
class DocScannerApplication : Application() {

    @Inject
    lateinit var appPreferences: AppPreferences

    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    override fun onCreate() {
        super.onCreate()

        // Инициализация зависимостей и настроек приложения
        initializeApp()
    }

    private fun initializeApp() {
        // Устанавливаем тему в зависимости от сохранённых настроек
        setAppTheme()

        // Предварительная инициализация базы данных
        applicationScope.launch(Dispatchers.IO) {
            // Будет выполнена автоматически через Hilt
        }
    }

    private fun setAppTheme() {
        if (appPreferences.getDarkMode()) {
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES)
        } else {
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO)
        }
    }
}