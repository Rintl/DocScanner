package com.example.docscanner.data.room.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Entity класс для хранения тегов документов в базе данных.
 */
@Entity(
    tableName = "tags",
    indices = [
        Index(value = ["name"], unique = true) // Имя тега должно быть уникальным
    ]
)
data class TagEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,

    @ColumnInfo(name = "name")
    val name: String,

    @ColumnInfo(name = "color", defaultValue = "#2196F3")
    val color: String = "#2196F3", // Цвет тега (по умолчанию синий)

    @ColumnInfo(name = "usage_count", defaultValue = "0")
    val usageCount: Int = 0, // Счетчик использования тега

    @ColumnInfo(name = "is_system", defaultValue = "0")
    val isSystem: Boolean = false, // Является ли тег системным

    @ColumnInfo(name = "created_at")
    val createdAt: Long = System.currentTimeMillis() // Время создания тега
)