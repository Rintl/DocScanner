package com.example.docscanner.data.daos

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.docscanner.data.entities.CategoryEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface CategoryDao {
    /**
     * Получить все категории
     */
    @Query("SELECT * FROM categories ORDER BY name ASC")
    fun getAllCategories(): Flow<List<CategoryEntity>>

    /**
     * Получить категорию по ID
     */
    @Query("SELECT * FROM categories WHERE id = :id")
    suspend fun getCategoryById(id: Long): CategoryEntity?

    /**
     * Получить категорию по имени
     */
    @Query("SELECT * FROM categories WHERE name = :name")
    suspend fun getCategoryByName(name: String): CategoryEntity?

    /**
     * Добавить категорию
     */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertCategory(category: CategoryEntity): Long

    /**
     * Вставить несколько категорий сразу
     */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAllCategories(categories: List<CategoryEntity>)

    /**
     * Обновить категорию
     */
    @Update
    suspend fun updateCategory(category: CategoryEntity): Int

    /**
     * Обновить категорию по ID
     */
    @Query("UPDATE categories SET name = :name, color = :color WHERE id = :id")
    suspend fun updateCategoryById(id: Long, name: String, color: String): Int

    /**
     * Удалить категорию по ID
     */
    @Query("DELETE FROM categories WHERE id = :id")
    suspend fun deleteCategoryById(id: Long): Int

    /**
     * Проверить, существует ли категория с таким ID
     */
    @Query("SELECT EXISTS(SELECT 1 FROM categories WHERE id = :id)")
    suspend fun categoryExists(id: Long): Boolean
}

@Dao
interface TagDao {
    /**
     * Получить все теги
     */
    @Query("SELECT * FROM tags ORDER BY name ASC")
    fun getAllTags(): Flow<List<com.example.docscanner.data.entities.TagEntity>>

    /**
     * Найти теги по фрагменту имени
     */
    @Query("SELECT * FROM tags WHERE name LIKE '%' || :query || '%' ORDER BY name ASC")
    suspend fun searchTags(query: String): List<com.example.docscanner.data.entities.TagEntity>

    /**
     * Добавить тег
     */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertTag(tag: com.example.docscanner.data.entities.TagEntity): Long

    /**
     * Удалить тег
     */
    @Query("DELETE FROM tags WHERE id = :id")
    suspend fun deleteTag(id: Long): Int
}

@Dao
interface DocumentTagDao {
    /**
     * Получить все теги для документа
     */
    @Query("""
        SELECT t.* FROM tags t 
        JOIN document_tags dt ON t.id = dt.tag_id 
        WHERE dt.document_id = :documentId 
        ORDER BY t.name ASC
    """)
    suspend fun getTagsForDocument(documentId: Long): List<com.example.docscanner.data.entities.TagEntity>

    /**
     * Добавить связь документ-тег
     */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun addTagToDocument(documentTagCrossRef: com.example.docscanner.data.entities.DocumentTagCrossRef)

    /**
     * Удалить связь документ-тег
     */
    @Query("DELETE FROM document_tags WHERE document_id = :documentId AND tag_id = :tagId")
    suspend fun removeTagFromDocument(documentId: Long, tagId: Long): Int

    /**
     * Удалить все теги у документа
     */
    @Query("DELETE FROM document_tags WHERE document_id = :documentId")
    suspend fun removeAllTagsFromDocument(documentId: Long): Int
}