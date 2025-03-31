package com.example.docscanner.data.model

import android.os.Parcelable
import kotlinx.parcelize.Parcelize

/**
 * Модель данных категории для представления в UI
 */
@Parcelize
data class Category(
    val id: Long = 0,
    val name: String,
    val color: String = "#607D8B",
    val isSystem: Boolean = false,
    val position: Int = 999,
    val icon: String = "",
    val description: String = "",
    // Дополнительные данные, не хранящиеся в БД
    val documentCount: Int = 0
) : Parcelable {

    /**
     * Проверяет, является ли категория системной
     */
    fun isDefault(): Boolean {
        return id == 1L
    }

    companion object {
        /**
         * Создает категорию "Все"
         */
        fun createAllCategory(): Category {
            return Category(
                id = -1L,
                name = "Все",
                color = "#607D8B",
                isSystem = true,
                position = 0
            )
        }

        /**
         * Создает новую категорию
         */
        fun createNew(name: String, color: String): Category {
            return Category(
                id = 0,
                name = name,
                color = color,
                isSystem = false
            )
        }

        /**
         * Получает список стандартных категорий
         */
        fun getDefaultCategories(): List<Category> {
            return listOf(
                Category(
                    id = 1,
                    name = "Документ",
                    color = "#607D8B", // Blue Grey
                    isSystem = true,
                    position = 1
                ),
                Category(
                    id = 2,
                    name = "Счет",
                    color = "#4CAF50", // Green
                    isSystem = true,
                    position = 2
                ),
                Category(
                    id = 3,
                    name = "Договор",
                    color = "#2196F3", // Blue
                    isSystem = true,
                    position = 3
                ),
                Category(
                    id = 4,
                    name = "Письмо",
                    color = "#9C27B0", // Purple
                    isSystem = true,
                    position = 4
                ),
                Category(
                    id = 5,
                    name = "Чек",
                    color = "#FF9800", // Orange
                    isSystem = true,
                    position = 5
                )
            )
        }
    }
}