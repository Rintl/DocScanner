package com.example.docscanner.data.room.converter

import androidx.room.TypeConverter
import java.time.LocalDateTime
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

/**
 * Конвертеры для сохранения типов данных, которые Room не умеет хранить напрямую.
 */
class Converters {
    private val formatter = DateTimeFormatter.ISO_LOCAL_DATE_TIME

    /**
     * Конвертирует LocalDateTime в строку для хранения в БД.
     */
    @TypeConverter
    fun fromLocalDateTime(value: LocalDateTime?): String? {
        return value?.format(formatter)
    }

    /**
     * Конвертирует строку из БД в LocalDateTime.
     */
    @TypeConverter
    fun toLocalDateTime(value: String?): LocalDateTime? {
        return value?.let { LocalDateTime.parse(it, formatter) }
    }

    /**
     * Конвертирует LocalDateTime в Long (epoch milliseconds) для хранения в БД.
     */
    @TypeConverter
    fun fromLocalDateTimeToLong(value: LocalDateTime?): Long? {
        return value?.toInstant(ZoneOffset.UTC)?.toEpochMilli()
    }

    /**
     * Конвертирует Long (epoch milliseconds) из БД в LocalDateTime.
     */
    @TypeConverter
    fun fromLongToLocalDateTime(value: Long?): LocalDateTime? {
        return value?.let { LocalDateTime.ofEpochSecond(it / 1000, 0, ZoneOffset.UTC) }
    }

    /**
     * Конвертирует Boolean в Int для хранения в БД.
     */
    @TypeConverter
    fun fromBoolean(value: Boolean): Int {
        return if (value) 1 else 0
    }

    /**
     * Конвертирует Int из БД в Boolean.
     */
    @TypeConverter
    fun toBoolean(value: Int): Boolean {
        return value != 0
    }

    /**
     * Конвертирует List<String> в строку для хранения в БД.
     */
    @TypeConverter
    fun fromStringList(value: List<String>?): String? {
        return value?.joinToString(separator = ",")
    }

    /**
     * Конвертирует строку из БД в List<String>.
     */
    @TypeConverter
    fun toStringList(value: String?): List<String>? {
        return value?.split(",")?.map { it.trim() }
    }

    /**
     * Конвертирует List<Long> в строку для хранения в БД.
     */
    @TypeConverter
    fun fromLongList(value: List<Long>?): String? {
        return value?.joinToString(separator = ",")
    }

    /**
     * Конвертирует строку из БД в List<Long>.
     */
    @TypeConverter
    fun toLongList(value: String?): List<Long>? {
        return value?.split(",")?.map { it.trim().toLong() }
    }
}