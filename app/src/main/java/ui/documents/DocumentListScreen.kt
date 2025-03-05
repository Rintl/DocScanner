package com.example.docscanner.ui.documents

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Sort
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.docscanner.R
import com.example.docscanner.data.models.DocumentUiModel
import com.example.docscanner.ui.MainViewModel
import com.example.docscanner.ui.components.CategoryFilterDialog
import com.example.docscanner.ui.components.DocumentListItem

enum class SortOrder {
    TITLE_ASC,
    TITLE_DESC,
    DATE_ASC,
    DATE_DESC,
    CATEGORY
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DocumentListScreen(
    viewModel: MainViewModel = hiltViewModel(),
    onDocumentClick: (Long) -> Unit = {}
) {
    val documents by viewModel.documents.collectAsState()
    val selectedCategoryId by viewModel.selectedCategoryId.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()

    var showSortMenu by remember { mutableStateOf(false) }
    var showFilterDialog by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf<DocumentUiModel?>(null) }
    var showRenameDialog by remember { mutableStateOf<DocumentUiModel?>(null) }

    // Default sort (by modification date, descending)
    var sortOrder by remember { mutableStateOf(SortOrder.DATE_DESC) }

    // Sorted document list
    val sortedDocuments = remember(documents, sortOrder, selectedCategoryId) {
        var filteredDocs = documents

        // Apply category filter if selected
        if (selectedCategoryId != null) {
            val categoryId = selectedCategoryId.toString()
            filteredDocs = filteredDocs.filter { it.category == categoryId }
        }

        // Apply sorting
        when (sortOrder) {
            SortOrder.TITLE_ASC -> filteredDocs.sortedBy { it.title }
            SortOrder.TITLE_DESC -> filteredDocs.sortedByDescending { it.title }
            SortOrder.DATE_ASC -> filteredDocs.sortedBy { it.dateModified }
            SortOrder.DATE_DESC -> filteredDocs.sortedByDescending { it.dateModified }
            SortOrder.CATEGORY -> filteredDocs.sortedBy { it.category }
        }
    }

    // Remember new title for rename dialog
    var newTitle by remember { mutableStateOf("") }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.documents)) },
                actions = {
                    // Filter button
                    IconButton(onClick = { showFilterDialog = true }) {
                        Icon(
                            imageVector = Icons.Default.FilterList,
                            contentDescription = stringResource(R.string.filter_options)
                        )
                    }

                    // Sort button
                    IconButton(onClick = { showSortMenu = true }) {
                        Icon(
                            imageVector = Icons.Default.Sort,
                            contentDescription = stringResource(R.string.sort_by)
                        )
                    }

                    // Sort dropdown menu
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
                // Show message if no documents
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
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                Column(
                    modifier = Modifier.fillMaxSize()
                ) {
                    // Show current filter info if selected
                    AnimatedVisibility(
                        visible = selectedCategoryId != null,
                        enter = fadeIn() + slideInVertically(),
                        exit = fadeOut() + slideOutVertically()
                    ) {
                        val categoryName = "Категория" // Из справочника категорий
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 8.dp),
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
                        }
                    }

                    // Show document list
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp)
                            .semantics {
                                contentDescription = "Список документов"
                            }
                    ) {
                        items(
                            items = sortedDocuments,
                            key = { it.id }
                        ) { document ->
                            DocumentListItem(
                                document = document,
                                onRenameClick = {
                                    newTitle = document.title
                                    showRenameDialog = document
                                },
                                onDeleteClick = { showDeleteDialog = document },
                                onFavoriteToggle = { viewModel.toggleFavorite(document.id) },
                                onItemClick = { onDocumentClick(document.id) },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }

            // Delete dialog
            if (showDeleteDialog != null) {
                AlertDialog(
                    onDismissRequest = { showDeleteDialog = null },
                    title = { Text(stringResource(R.string.delete_document)) },
                    text = {
                        Text(stringResource(
                            R.string.delete_document_confirmation,
                            showDeleteDialog!!.title
                        ))
                    },
                    confirmButton = {
                        TextButton(
                            onClick = {
                                viewModel.deleteDocument(showDeleteDialog!!.id)
                                showDeleteDialog = null
                            },
                            colors = ButtonDefaults.textButtonColors(
                                contentColor = MaterialTheme.colorScheme.error
                            )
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

            // Rename dialog
            if (showRenameDialog != null) {
                AlertDialog(
                    onDismissRequest = { showRenameDialog = null },
                    title = { Text(stringResource(R.string.rename_document)) },
                    text = {
                        TextField(
                            value = newTitle,
                            onValueChange = { newTitle = it },
                            label = { Text(stringResource(R.string.new_title)) },
                            singleLine = true,
                            shape = RoundedCornerShape(8.dp)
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

            // Category filter dialog
            if (showFilterDialog) {
                CategoryFilterDialog(
                    onDismiss = { showFilterDialog = false },
                    onCategorySelected = { categoryId ->
                        viewModel.setSelectedCategory(categoryId)
                        showFilterDialog = false
                    }
                )
            }
        }
    }
}