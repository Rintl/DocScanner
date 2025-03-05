package com.example.docscanner.data.room.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Entity класс для хранения категорий документов в базе данных.
 */
@Entity(
    tableName = "categories",
    indices = [
        Index(value = ["name"], unique = true) // Имя категории должно быть уникальным
    ]
)
data class CategoryEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,

    @ColumnInfo(name = "name")
    val name: String,

    @ColumnInfo(name = "color", defaultValue = "#607D8B")
    val color: String = "#607D8B", // Цвет категории (по умолчанию Blue Grey)

    @ColumnInfo(name = "is_system", defaultValue = "0")
    val isSystem: Boolean = false, // Является ли категория системной (встроенной)

    @ColumnInfo(name = "position", defaultValue = "999")
    val position: Int = 999, // Позиция в списке (для пользовательской сортировки)

    @ColumnInfo(name = "icon", defaultValue = "")
    val icon: String = "", // Иконка категории (название ресурса)

    @ColumnInfo(name = "description", defaultValue = "")
    val description: String = "", // Описание категории

    @ColumnInfo(name = "parent_id", defaultValue = "0")
    val parentId: Long = 0 // ID родительской категории (для иерархии)
)