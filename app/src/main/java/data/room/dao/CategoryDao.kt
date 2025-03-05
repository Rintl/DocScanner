package com.example.docscanner.data.room.dao

import androidx.room.*
import com.example.docscanner.data.room.entity.CategoryEntity
import com.example.docscanner.data.room.relation.CategoryWithDocuments
import kotlinx.coroutines.flow.Flow

/**
 * DAO для работы с категориями в базе данных.
 */
@Dao
interface CategoryDao {

    /**
     * Получить все категории.
     */
    @Query("SELECT * FROM categories ORDER BY position ASC, name ASC")
    fun getAllCategories(): Flow<List<CategoryEntity>>

    /**
     * Получить все системные категории.
     */
    @Query("SELECT * FROM categories WHERE is_system = 1 ORDER BY position ASC, name ASC")
    fun getSystemCategories(): Flow<List<CategoryEntity>>

    /**
     * Получить все пользовательские категории.
     */
    @Query("SELECT * FROM categories WHERE is_system = 0 ORDER BY position ASC, name ASC")
    fun getUserCategories(): Flow<List<CategoryEntity>>

    /**
     * Получить категорию по ID.
     */
    @Query("SELECT * FROM categories WHERE id = :categoryId")
    suspend fun getCategoryById(categoryId: Long): CategoryEntity?

    /**
     * Получить категорию по имени.
     */
    @Query("SELECT * FROM categories WHERE name = :name LIMIT 1")
    suspend fun getCategoryByName(name: String): CategoryEntity?

    /**
     * Получить категорию с документами.
     */
    @Transaction
    @Query("SELECT * FROM categories WHERE id = :categoryId")
    suspend fun getCategoryWithDocuments(categoryId: Long): CategoryWithDocuments

    /**
     * Получить категорию по умолчанию.
     */
    @Query("SELECT * FROM categories WHERE id = 1 LIMIT 1")
    suspend fun getDefaultCategory(): CategoryEntity

    /**
     * Добавить новую категорию.
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCategory(category: CategoryEntity): Long

    /**
     * Добавить несколько категорий.
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCategories(vararg categories: CategoryEntity): List<Long>

    /**
     * Обновить категорию.
     */
    @Update
    suspend fun updateCategory(category: CategoryEntity): Int

    /**
     * Обновить название и цвет категории.
     */
    @Query("UPDATE categories SET name = :name, color = :color WHERE id = :categoryId")
    suspend fun updateCategoryNameAndColor(categoryId: Long, name: String, color: String): Int

    /**
     * Удалить категорию. Перед удалением необходимо перенести все документы в другую категорию.
     */
    @Delete
    suspend fun deleteCategory(category: CategoryEntity): Int

    /**
     * Удалить категорию по ID.
     */
    @Query("DELETE FROM categories WHERE id = :categoryId")
    suspend fun deleteCategoryById(categoryId: Long): Int

    /**
     * Обновить позицию категории.
     */
    @Query("UPDATE categories SET position = :position WHERE id = :categoryId")
    suspend fun updateCategoryPosition(categoryId: Long, position: Int): Int

    /**
     * Обновить позиции категорий.
     * @param idToPositionMap Map с ID категории и новой позицией
     */
    @Transaction
    suspend fun updateCategoryPositions(idToPositionMap: Map<Long, Int>) {
        for ((id, position) in idToPositionMap) {
            updateCategoryPosition(id, position)
        }
    }

    /**
     * Проверить существование категории по имени.
     */
    @Query("SELECT COUNT(*) FROM categories WHERE name = :name")
    suspend fun categoryExists(name: String): Boolean

    /**
     * Получить количество документов в категории.
     */
    @Query("SELECT COUNT(*) FROM documents WHERE category_id = :categoryId AND is_archived = 0")
    suspend fun getDocumentCountInCategory(categoryId: Long): Int
}