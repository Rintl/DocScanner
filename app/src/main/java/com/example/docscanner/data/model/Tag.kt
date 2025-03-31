package com.example.docscanner.data.model

import android.os.Parcelable
import kotlinx.parcelize.Parcelize

/**
 * Модель данных тега для представления в UI
 */
@Parcelize
data class Tag(
    val id: Long = 0,
    val name: String,
    val color: String = "#2196F3",
    val usageCount: Int = 0,
    val isSelected: Boolean = false
) : Parcelable {

    /**
     * Возвращает тег с инвертированным состоянием выбора
     */
    fun toggleSelected(): Tag {
        return this.copy(isSelected = !isSelected)
    }

    /**
     * Возвращает тег с указанным состоянием выбора
     */
    fun withSelected(selected: Boolean): Tag {
        return this.copy(isSelected = selected)
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is Tag) return false

        return id == other.id
    }

    override fun hashCode(): Int {
        return id.hashCode()
    }

    companion object {
        /**
         * Создает новый тег
         */
        fun create(name: String, color: String = "#2196F3"): Tag {
            return Tag(
                id = 0,
                name = name,
                color = color
            )
        }
    }
}