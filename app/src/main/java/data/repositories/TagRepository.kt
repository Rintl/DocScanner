package com.example.docscanner.data.repository

import com.example.docscanner.data.model.Document
import com.example.docscanner.data.model.Tag
import com.example.docscanner.data.room.AppDatabase
import com.example.docscanner.data.room.entity.DocumentTagCrossRef
import com.example.docscanner.data.room.entity.TagEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Репозиторий для работы с тегами документов
 */
@Singleton
class TagRepository @Inject constructor(
    private val database: AppDatabase
) {
    private val tagDao = database.tagDao()

    /**
     * Получить все теги
     */
    fun getAllTags(): Flow<List<Tag>> {
        return tagDao.getAllTags().map { tags ->
            tags.map { it.toTag() }
        }
    }

    /**
     * Получить популярные теги
     */
    fun getPopularTags(limit: Int = 10): Flow<List<Tag>> {
        return tagDao.getPopularTags(limit).map { tags ->
            tags.map { it.toTag() }
        }
    }

    /**
     * Получить тег по ID
     */
    suspend fun getTagById(id: Long): Tag? {
        return tagDao.getTagById(id)?.toTag()
    }

    /**
     * Получить или создать тег по имени
     */
    suspend fun getOrCreateTag(name: String): Tag {
        // Проверяем существует ли тег
        val existingTag = tagDao.getTagByName(name)
        if (existingTag != null) {
            tagDao.incrementTagUsage(existingTag.id)
            return existingTag.toTag()
        }

        // Создаем новый тег
        val newTag = TagEntity(name = name)
        val tagId = tagDao.insertTag(newTag)
        return Tag(
            id = tagId,
            name = name,
            color = "#2196F3",
            usageCount = 1
        )
    }

    /**
     * Получить теги для документа
     */
    fun getTagsForDocument(documentId: Long): Flow<List<Tag>> {
        return tagDao.getTagsForDocument(documentId).map { tags ->
            tags.map { it.toTag() }
        }
    }

    /**
     * Добавить тег к документу
     */
    suspend fun addTagToDocument(documentId: Long, tagName: String) {
        val tag = getOrCreateTag(tagName)
        val crossRef = DocumentTagCrossRef(documentId = documentId, tagId = tag.id)
        tagDao.addTagToDocument(crossRef)
    }

    /**
     * Добавить несколько тегов к документу
     */
    suspend fun addTagsToDocument(documentId: Long, tagNames: List<String>) {
        // Очищаем текущие теги
        tagDao.removeAllTagsFromDocument(documentId)

        // Добавляем новые теги
        for (tagName in tagNames) {
            if (tagName.isBlank()) continue
            addTagToDocument(documentId, tagName)
        }
    }

    /**
     * Удалить тег у документа
     */
    suspend fun removeTagFromDocument(documentId: Long, tagId: Long): Boolean {
        val crossRef = DocumentTagCrossRef(documentId = documentId, tagId = tagId)
        val result = tagDao.removeTagFromDocument(crossRef)
        return result > 0
    }

    /**
     * Создать новый тег
     */
    suspend fun createTag(name: String, color: String = "#2196F3"): Long {
        // Проверяем существует ли тег
        if (tagDao.isTagExists(name)) {
            return -1
        }

        val tag = TagEntity(
            name = name,
            color = color
        )

        return tagDao.insertTag(tag)
    }

    /**
     * Обновить тег
     */
    suspend fun updateTag(id: Long, name: String, color: String): Boolean {
        // Проверяем существует ли тег
        val existingTag = tagDao.getTagById(id) ?: return false

        // Проверяем уникальность имени
        val tagWithSameName = tagDao.getTagByName(name)
        if (tagWithSameName != null && tagWithSameName.id != id) {
            return false
        }

        // Обновляем тег
        val updatedTag = existingTag.copy(
            name = name,
            color = color
        )

        val result = tagDao.updateTag(updatedTag)
        return result > 0
    }

    /**
     * Удалить тег
     */
    suspend fun deleteTag(id: Long): Boolean {
        val tag = tagDao.getTagById(id) ?: return false
        val result = tagDao.deleteTag(tag)
        return result > 0
    }

    /**
     * Получить документы с определенным тегом
     */
    fun getDocumentsWithTag(tagId: Long): Flow<List<Document>> {
        return tagDao.getDocumentsWithTag(tagId).map { documents ->
            documents.map {
                Document(
                    id = it.id,
                    title = it.title,
                    category = "", // Заполняется позже через join
                    textContent = it.textContent,
                    imagePath = it.imagePath,
                    date = it.dateCreated.toString(),
                    dateModified = it.dateModified.toString(),
                    keywords = it.keywords,
                    isFavorite = it.isFavorite,
                    isArchived = it.isArchived,
                    categoryColor = "#607D8B", // Заполняется позже через join
                    ocrConfidence = it.ocrConfidence
                )
            }
        }
    }

    /**
     * Преобразует TagEntity в Tag
     */
    private fun TagEntity.toTag(): Tag {
        return Tag(
            id = this.id,
            name = this.name,
            color = this.color,
            usageCount = this.usageCount
        )
    }
}