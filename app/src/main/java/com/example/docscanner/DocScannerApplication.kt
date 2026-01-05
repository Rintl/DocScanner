package com.example.docscanner

import android.app.Application
import dagger.hilt.android.HiltAndroidApp
import timber.log.Timber

/**
 * Главный класс приложения DocScanner
 * Инициализирует Hilt для dependency injection и настраивает логирование
 */
@HiltAndroidApp
class DocScannerApplication : Application() {

    override fun onCreate() {
        super.onCreate()

        // Инициализация Timber для логирования
        if (BuildConfig.DEBUG) {
            Timber.plant(Timber.DebugTree())
            Timber.d("DocScanner Application создан (DEBUG режим)")
        } else {
            // В release версии можем использовать crashlytics или другие решения
            Timber.plant(ReleaseTree())
            Timber.d("DocScanner Application создан (RELEASE режим)")
        }

        Timber.i("Инициализация приложения завершена успешно")
    }

    /**
     * Дерево логирования для release версии
     * Логирует только ошибки и важные события
     */
    private class ReleaseTree : Timber.Tree() {
        override fun log(priority: Int, tag: String?, message: String, t: Throwable?) {
            if (priority == android.util.Log.ERROR || priority == android.util.Log.WARN) {
                // Здесь можно добавить отправку в crashlytics или другую систему аналитики
                // Например: FirebaseCrashlytics.getInstance().log(message)
            }
        }
    }
}