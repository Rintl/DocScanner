package com.example.docscanner

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ExampleInstrumentedTest {
    @Test
    fun useAppContext() {
        // Context приложения на устройстве
        val appContext = InstrumentationRegistry.getInstrumentation().targetContext
        // Проверяем, что packageName соответствует ожидаемому
        assertEquals("com.example.docscanner", appContext.packageName)
    }
}
