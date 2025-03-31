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

/**
 * Entity класс для связи многие-ко-многим между документами и тегами.
 */
@Entity(
    tableName = "document_tag_cross_ref",
    primaryKeys = ["document_id", "tag_id"],
    foreignKeys = [
        androidx.room.ForeignKey(
            entity = DocumentEntity::class,
            parentColumns = ["id"],
            childColumns = ["document_id"],
            onDelete = androidx.room.ForeignKey.CASCADE // Удаление документа удаляет все его связи с тегами
        ),
        androidx.room.ForeignKey(
            entity = TagEntity::class,
            parentColumns = ["id"],
            childColumns = ["tag_id"],
            onDelete = androidx.room.ForeignKey.CASCADE // Удаление тега удаляет все его связи с документами
        )
    ],
    indices = [
        Index("document_id"),
        Index("tag_id")
    ]
)
data class DocumentTagCrossRef(
    @ColumnInfo(name = "document_id")
    val documentId: Long,

    @ColumnInfo(name = "tag_id")
    val tagId: Long,

    @ColumnInfo(name = "added_at")
    val addedAt: Long = System.currentTimeMillis() // Время добавления тега к документу
)