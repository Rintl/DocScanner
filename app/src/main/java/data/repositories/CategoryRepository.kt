package com.example.docscanner.data.repository

import com.example.docscanner.data.model.Category
import com.example.docscanner.data.room.AppDatabase
import com.example.docscanner.data.room.entity.CategoryEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Репозиторий для работы с категориями документов
 */
@Singleton
class CategoryRepository @Inject constructor(
    private val database: AppDatabase
) {
    private val categoryDao = database.categoryDao()
    private val documentDao = database.documentDao()

    /**
     * Получить все категории
     */
    fun getAllCategories(): Flow<List<Category>> {
        return categoryDao.getAllCategories().map { categories ->
            categories.map { it.toCategory() }
        }
    }

    /**
     * Получить системные категории
     */
    fun getSystemCategories(): Flow<List<Category>> {
        return categoryDao.getSystemCategories().map { categories ->
            categories.map { it.toCategory() }
        }
    }

    /**
     * Получить пользовательские категории
     */
    fun getUserCategories(): Flow<List<Category>> {
        return categoryDao.getUserCategories().map { categories ->
            categories.map { it.toCategory() }
        }
    }

    /**
     * Получить категорию по ID
     */
    suspend fun getCategoryById(id: Long): Category? {
        return categoryDao.getCategoryById(id)?.toCategory()
    }

    /**
     * Добавить новую категорию
     */
    suspend fun addCategory(name: String, color: String): Long {
        // Проверяем, существует ли категория с таким именем
        if (categoryDao.categoryExists(name)) {
            return -1
        }

        val category = CategoryEntity(
            name = name,
            color = color,
            isSystem = false
        )

        return categoryDao.insertCategory(category)
    }

    /**
     * Обновить категорию
     */
    suspend fun updateCategory(id: Long, name: String, color: String): Boolean {
        // Проверяем, существует ли категория
        val existingCategory = categoryDao.getCategoryById(id) ?: return false

        // Для системных категорий разрешаем только изменение цвета
        if (existingCategory.isSystem && existingCategory.name != name) {
            return false
        }

        // Проверяем уникальность имени
        val categoryWithSameName = categoryDao.getCategoryByName(name)
        if (categoryWithSameName != null && categoryWithSameName.id != id) {
            return false
        }

        // Обновляем категорию
        val result = categoryDao.updateCategoryNameAndColor(id, name, color)
        return result > 0
    }

    /**
     * Удалить категорию
     */
    suspend fun deleteCategory(id: Long): Boolean {
        // Проверяем, существует ли категория
        val category = categoryDao.getCategoryById(id) ?: return false

        // Нельзя удалить системные категории
        if (category.isSystem) {
            return false
        }

        // Переносим все документы из удаляемой категории в категорию "Документ" (id=1)
        val documentsCount = documentDao.updateCategory(id, 1)

        // Удаляем категорию
        val deleteResult = categoryDao.deleteCategoryById(id)
        return deleteResult > 0
    }

    /**
     * Обновить позиции категорий
     */
    suspend fun updateCategoryPositions(idToPositionMap: Map<Long, Int>) {
        categoryDao.updateCategoryPositions(idToPositionMap)
    }

    /**
     * Получить количество документов в категории
     */
    suspend fun getDocumentCountInCategory(categoryId: Long): Int {
        return categoryDao.getDocumentCountInCategory(categoryId)
    }

    /**
     * Конвертирует CategoryEntity в Category
     */
    private fun CategoryEntity.toCategory(): Category {
        return Category(
            id = this.id,
            name = this.name,
            color = this.color,
            isSystem = this.isSystem,
            position = this.position,
            icon = this.icon,
            description = this.description
        )
    }
}