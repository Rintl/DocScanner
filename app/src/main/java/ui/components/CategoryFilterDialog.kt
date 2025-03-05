package com.example.docscanner.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.docscanner.R
import com.example.docscanner.data.entities.CategoryEntity
import com.example.docscanner.ui.settings.CategoryViewModel

@Composable
fun CategoryFilterDialog(
    onDismiss: () -> Unit,
    onCategorySelected: (Long) -> Unit,
    viewModel: CategoryViewModel = hiltViewModel()
) {
    val categories by viewModel.categories.collectAsState(initial = emptyList())

    // Загрузить категории при запуске
    LaunchedEffect(Unit) {
        viewModel.loadCategories()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(R.string.filter_by_category),
                style = MaterialTheme.typography.headlineSmall
            )
        },
        text = {
            CategoryList(
                categories = categories,
                onCategoryClick = onCategorySelected
            )
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.close))
            }
        }
    )
}

@Composable
fun CategoryList(
    categories: List<CategoryEntity>,
    onCategoryClick: (Long) -> Unit
) {
    Column {
        // Добавляем "Все документы" как первый элемент
        CategoryListItem(
            name = stringResource(R.string.all),
            color = MaterialTheme.colorScheme.primary.toString(),
            onClick = { onCategoryClick(0) } // 0 или null для сброса фильтра
        )

        // Список категорий
        categories.forEach { category ->
            CategoryListItem(
                name = category.name,
                color = category.color,
                onClick = { onCategoryClick(category.id) }
            )
        }
    }
}

@Composable
fun CategoryListItem(
    name: String,
    color: String,
    onClick: () -> Unit
) {
    val categoryColor = try {
        Color(android.graphics.Color.parseColor(color))
    } catch (e: Exception) {
        MaterialTheme.colorScheme.primary
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(16.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(categoryColor)
        )

        Spacer(modifier = Modifier.width(12.dp))

        Text(
            text = name,
            style = MaterialTheme.typography.bodyLarge
        )
    }
}