package com.example.docscanner.viewmodel

import android.content.Context
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.docscanner.data.Category
import com.example.docscanner.delete.converter.DatabaseHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class SettingsViewModel : ViewModel() {

    private val _categories = MutableLiveData<List<Category>>(emptyList())

    /**
     * Получение списка категорий
     */
    fun getCategories(): LiveData<List<Category>> = _categories

    /**
     * Загрузка списка категорий из базы данных
     */
    fun loadCategories(context: Context) {
        viewModelScope.launch {
            val dbHelper = DatabaseHelper(context)

            val categories = withContext(Dispatchers.IO) {
                dbHelper.getAllCategories()
            }

            _categories.value = categories
        }
    }

    /**
     * Добавление новой категории
     */
    fun addCategory(context: Context, name: String, color: String, onComplete: (success: Boolean) -> Unit) {
        viewModelScope.launch {
            val dbHelper = DatabaseHelper(context)

            val result = withContext(Dispatchers.IO) {
                try {
                    val id = dbHelper.addCategory(name, color)
                    id > 0
                } catch (e: Exception) {
                    false
                }
            }

            if (result) {
                loadCategories(context)
            }

            onComplete(result)
        }
    }

    /**
     * Обновление существующей категории
     */
    fun updateCategory(context: Context, id: Long, name: String, color: String, onComplete: (success: Boolean) -> Unit) {
        viewModelScope.launch {
            val dbHelper = DatabaseHelper(context)

            val result = withContext(Dispatchers.IO) {
                try {
                    val rowsAffected = dbHelper.updateCategory(id, name, color)
                    rowsAffected > 0
                } catch (e: Exception) {
                    false
                }
            }

            if (result) {
                loadCategories(context)
            }

            onComplete(result)
        }
    }

    /**
     * Удаление категории
     */
    fun deleteCategory(context: Context, id: Long, onComplete: (success: Boolean) -> Unit) {
        viewModelScope.launch {
            val dbHelper = DatabaseHelper(context)

            val result = withContext(Dispatchers.IO) {
                try {
                    val rowsAffected = dbHelper.deleteCategory(id)
                    rowsAffected > 0
                } catch (e: Exception) {
                    false
                }
            }

            if (result) {
                loadCategories(context)
            }

            onComplete(result)
        }
    }
}