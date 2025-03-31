package com.example.docscanner.data.room.converter

import androidx.room.TypeConverter
import java.util.Date

/**
 * Класс конвертеров для преобразования типов данных при работе с Room
 */
class Converters {

    /**
     * Конвертирует Date в Long для хранения в базе данных
     */
    @TypeConverter
    fun fromDate(date: Date?): Long? {
        return date?.time
    }

    /**
     * Конвертирует Long из базы данных в Date
     */
    @TypeConverter
    fun toDate(timestamp: Long?): Date? {
        return timestamp?.let { Date(it) }
    }

    /**
     * Конвертирует список строк в строку для хранения в базе данных
     */
    @TypeConverter
    fun fromStringList(value: List<String>?): String? {
        return value?.joinToString(",")
    }

    /**
     * Конвертирует строку из базы данных в список строк
     */
    @TypeConverter
    fun toStringList(value: String?): List<String>? {
        return value?.split(",")?.map { it.trim() }
    }

    /**
     * Конвертирует Map<String, String> в строку для хранения в базе данных
     */
    @TypeConverter
    fun fromStringMap(value: Map<String, String>?): String? {
        if (value.isNullOrEmpty()) return null
        return value.entries.joinToString(";") { "${it.key}:${it.value}" }
    }

    /**
     * Конвертирует строку из базы данных в Map<String, String>
     */
    @TypeConverter
    fun toStringMap(value: String?): Map<String, String>? {
        if (value.isNullOrBlank()) return null

        return value.split(";").associate {
            val parts = it.split(":", limit = 2)
            if (parts.size == 2) {
                parts[0] to parts[1]
            } else {
                it to ""
            }
        }
    }

    /**
     * Конвертирует List<Float> в строку для хранения
     */
    @TypeConverter
    fun fromFloatList(value: List<Float>?): String? {
        return value?.joinToString(",")
    }

    /**
     * Конвертирует строку в List<Float>
     */
    @TypeConverter
    fun toFloatList(value: String?): List<Float>? {
        return value?.split(",")?.map { it.toFloat() }
    }
}