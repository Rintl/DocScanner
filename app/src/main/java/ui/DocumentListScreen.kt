package com.example.docscanner.ui.documents

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.docscanner.R
import com.example.docscanner.data.Document
import com.example.docscanner.ui.components.DocumentListItem
import com.example.docscanner.ui.theme.getColorFromHex
import com.example.docscanner.viewmodel.MainViewModel
import kotlinx.coroutines.flow.collectLatest

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DocumentListScreen(viewModel: MainViewModel = viewModel()) {
    val context = LocalContext.current
    val documents by viewModel.documents.collectAsState()
    val categories by viewModel.categories.collectAsState()
    val selectedCategoryId by viewModel.selectedCategoryId.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()

    var showSortMenu by remember { mutableStateOf(false) }
    var showFilterDialog by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf<Document?>(null) }
    var showRenameDialog by remember { mutableStateOf<Document?>(null) }

    // Сортировка по умолчанию (по дате изменения, по убыванию)
    var sortOrder by remember { mutableStateOf(SortOrder.DATE_DESC) }

    // Отсортированный список документов
    val sortedDocuments = remember(documents, sortOrder, selectedCategoryId) {
        var filteredDocs = documents

        // Применяем фильтрацию по категории, если выбрана
        if (selectedCategoryId != null) {
            val categoryName = categories.find { it.id == selectedCategoryId }?.name
            filteredDocs = filteredDocs.filter { it.category == categoryName }
        }

        // Применяем сортировку
        when (sortOrder) {
            SortOrder.TITLE_ASC -> filteredDocs.sortedBy { it.title }
            SortOrder.TITLE_DESC -> filteredDocs.sortedByDescending { it.title }
            SortOrder.DATE_ASC -> filteredDocs.sortedBy { it.dateModified }
            SortOrder.DATE_DESC -> filteredDocs.sortedByDescending { it.dateModified }
            SortOrder.CATEGORY -> filteredDocs.sortedBy { it.category }
        }
    }

    // Запоминаем новое название для диалога переименования
    var newTitle by remember { mutableStateOf("") }

    // Слушаем изменения в данных
    LaunchedEffect(Unit) {
        viewModel.loadAllData()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.documents)) },
                actions = {
                    // Кнопка фильтра
                    IconButton(onClick = { showFilterDialog = true }) {
                        Icon(
                            imageVector = Icons.Default.FilterList,
                            contentDescription = stringResource(R.string.filter)
                        )
                    }

                    // Кнопка сортировки
                    IconButton(onClick = { showSortMenu = true }) {
                        Icon(
                            imageVector = Icons.Default.Sort,
                            contentDescription = stringResource(R.string.sort)
                        )
                    }

                    // Выпадающее меню сортировки
                    DropdownMenu(
                        expanded = showSortMenu,
                        onDismissRequest = { showSortMenu = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.sort_by_name_asc)) },
                            onClick = {
                                sortOrder = SortOrder.TITLE_ASC
                                showSortMenu = false
                            }
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.sort_by_name_desc)) },
                            onClick = {
                                sortOrder = SortOrder.TITLE_DESC
                                showSortMenu = false
                            }
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.sort_by_date_asc)) },
                            onClick = {
                                sortOrder = SortOrder.DATE_ASC
                                showSortMenu = false
                            }
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.sort_by_date_desc)) },
                            onClick = {
                                sortOrder = SortOrder.DATE_DESC
                                showSortMenu = false
                            }
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.sort_by_category)) },
                            onClick = {
                                sortOrder = SortOrder.CATEGORY
                                showSortMenu = false
                            }
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            )
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.align(Alignment.Center)
                )
            } else if (sortedDocuments.isEmpty()) {
                // Показываем сообщение, если документов нет
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Default.Description,
                        contentDescription = null,
                        modifier = Modifier.size(64.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = stringResource(R.string.no_documents),
                        style = MaterialTheme.typography.headlineMedium
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = stringResource(R.string.scan_document_to_get_started),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp)
                ) {
                    // Показываем информацию о текущем фильтре, если выбран
                    if (selectedCategoryId != null) {
                        val categoryName = categories.find { it.id == selectedCategoryId }?.name ?: ""
                        item {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = stringResource(R.string.filtered_by, categoryName),
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(onClick = { viewModel.setSelectedCategory(null) }) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = stringResource(R.string.clear_filter)
                                    )
                                }
                            }
                            Divider()
                        }
                    }

                    // Отображаем список документов
                    items(sortedDocuments) { document ->
                        DocumentListItem(
                            document = document,
                            onRenameClick = {
                                newTitle = document.title
                                showRenameDialog = document
                            },
                            onDeleteClick = { showDeleteDialog = document },
                            onFavoriteToggle = { viewModel.toggleFavorite(document.id) },
                            onShareClick = { /* Реализация шаринга */ },
                            onClick = { /* Переход к просмотру документа */ }
                        )
                    }
                }
            }

            // Диалог удаления
            if (showDeleteDialog != null) {
                AlertDialog(
                    onDismissRequest = { showDeleteDialog = null },
                    title = { Text(stringResource(R.string.delete_document)) },
                    text = { Text(stringResource(R.string.delete_document_confirmation, showDeleteDialog!!.title)) },
                    confirmButton = {
                        TextButton(
                            onClick = {
                                viewModel.deleteDocument(showDeleteDialog!!.id)
                                showDeleteDialog = null
                            }
                        ) {
                            Text(stringResource(R.string.delete))
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { showDeleteDialog = null }) {
                            Text(stringResource(R.string.cancel))
                        }
                    }
                )
            }

            // Диалог переименования
            if (showRenameDialog != null) {
                AlertDialog(
                    onDismissRequest = { showRenameDialog = null },
                    title = { Text(stringResource(R.string.rename_document)) },
                    text = {
                        TextField(
                            value = newTitle,
                            onValueChange = { newTitle = it },
                            label = { Text(stringResource(R.string.new_title)) }
                        )
                    },
                    confirmButton = {
                        TextButton(
                            onClick = {
                                if (newTitle.isNotBlank()) {
                                    viewModel.updateDocumentTitle(showRenameDialog!!.id, newTitle)
                                }
                                showRenameDialog = null
                            }
                        ) {
                            Text(stringResource(R.string.save))
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { showRenameDialog = null }) {
                            Text(stringResource(R.string.cancel))
                        }
                    }
                )
            }

            // Диалог выбора категории для фильтрации
            if (showFilterDialog) {
                AlertDialog(
                    onDismissRequest = { showFilterDialog = false },
                    title = { Text(stringResource(R.string.filter_by_category)) },
                    text = {
                        Column {
                            categories.forEach { category ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            viewModel.setSelectedCategory(category.id)
                                            showFilterDialog = false
                                        }
                                        .padding(vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(16.dp)
                                            .background(
                                                color = getColorFromHex(category.color),
                                                shape = RoundedCornerShape(4.dp)
                                            )
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Text(text = category.name)
                                }
                            }
                        }
                    },
                    confirmButton = {
                        TextButton(onClick = { showFilterDialog = false }) {
                            Text(stringResource(R.string.close))
                        }
                    }
                )
            }
        }
    }
}

// Перечисление для вариантов сортировки
enum class SortOrder {
    TITLE_ASC,
    TITLE_DESC,
    DATE_ASC,
    DATE_DESC,
    CATEGORY
}