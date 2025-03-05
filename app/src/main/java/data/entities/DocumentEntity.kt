package com.example.docscanner.data.entities

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.util.Date

/**
 * Entity класс для документа
 */
@Entity(
    tableName = "documents",
    foreignKeys = [
        ForeignKey(
            entity = CategoryEntity::class,
            parentColumns = ["id"],
            childColumns = ["category_id"],
            onDelete = ForeignKey.SET_DEFAULT
        )
    ],
    indices = [
        Index("category_id"),
        Index("is_favorite"),
        Index("is_archived"),
        Index("date_modified")
    ]
)
data class DocumentEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,

    val title: String,

    @ColumnInfo(name = "category_id", defaultValue = "1")
    val categoryId: Long,

    @ColumnInfo(name = "text_content")
    val textContent: String?,

    @ColumnInfo(name = "image_path")
    val imagePath: String,

    val date: Date,

    @ColumnInfo(name = "date_modified")
    val dateModified: Date,

    val keywords: String?,

    @ColumnInfo(name = "is_favorite", defaultValue = "0")
    val isFavorite: Boolean = false,

    @ColumnInfo(name = "is_archived", defaultValue = "0")
    val isArchived: Boolean = false
)

/**
 * Entity класс для категории документов
 */
@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,

    val name: String,

    @ColumnInfo(defaultValue = "#607D8B")
    val color: String
)

/**
 * Entity класс для тегов
 */
@Entity(tableName = "tags")
data class TagEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,

    val name: String
)

/**
 * Класс для связи многие-ко-многим между документами и тегами
 */
@Entity(
    tableName = "document_tags",
    primaryKeys = ["document_id", "tag_id"],
    foreignKeys = [
        ForeignKey(
            entity = DocumentEntity::class,
            parentColumns = ["id"],
            childColumns = ["document_id"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = TagEntity::class,
            parentColumns = ["id"],
            childColumns = ["tag_id"],
            onDelete = ForeignKey.CASCADE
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
    val tagId: Long
)