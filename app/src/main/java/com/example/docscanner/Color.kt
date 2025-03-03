package com.example.docscanner.ui.theme

import androidx.compose.ui.graphics.Color

// Основные цвета
val Purple80 = Color(0xFF6750A4)
val PurpleGrey80 = Color(0xFFCCC2DC)
val Pink80 = Color(0xFFEFB8C8)

val Purple40 = Color(0xFFD0BCFF)
val PurpleGrey40 = Color(0xFF625b71)
val Pink40 = Color(0xFF7D5260)

// Дополнительные цвета
val PurpleLight = Color(0xFFEADDFF)
val PurpleDark = Color(0xFF4F378B)

val DeepPurple = Color(0xFF9F67FF)
val DeepPurpleLight = Color(0xFFB79CFF)
val DeepPurpleVeryLight = Color(0xFFEADDFF)
val DeepPurpleDark = Color(0xFF381E72)

val Teal = Color(0xFF03DAC5)
val TealLight = Color(0xFF4FD8EB)
val TealVeryLight = Color(0xFFCCFBFF)
val TealDark = Color(0xFF018786)

// Цвета ошибок
val RedLight = Color(0xFFEF5350)
val RedDark = Color(0xFFCF6679)

// Цвета фона
val BackgroundDark = Color(0xFF121212)
val SurfaceDark = Color(0xFF1E1E1E)

// Цвета категорий
val CategoryBlue = Color(0xFF2196F3)
val CategoryGreen = Color(0xFF4CAF50)
val CategoryPurple = Color(0xFF9C27B0)
val CategoryOrange = Color(0xFFFF9800)
val CategoryRed = Color(0xFFF44336)
val CategoryBlueGrey = Color(0xFF607D8B)

// Функция для получения цвета из строки
fun getColorFromHex(colorString: String): Color {
    return try {
        Color(android.graphics.Color.parseColor(colorString))
    } catch (e: Exception) {
        Color.Gray
    }
}