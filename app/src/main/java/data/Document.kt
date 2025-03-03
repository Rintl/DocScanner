package com.example.docscanner.data

data class Document(
    val id: Long,
    val title: String,
    val category: String,
    val textContent: String,
    val imagePath: String,
    val date: String,
    val dateModified: String,
    val keywords: String,
    val isFavorite: Boolean = false,
    val isArchived: Boolean = false,
    val categoryColor: String = "#607D8B"
)

data class Category(
    val id: Long,
    val name: String,
    val color: String
)

data class Tag(
    val id: Long,
    val name: String
)