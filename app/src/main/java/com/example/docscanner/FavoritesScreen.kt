package com.example.docscanner.ui.favorites

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.docscanner.R
import com.example.docscanner.ui.components.DocumentListItem
import com.example.docscanner.viewmodel.MainViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FavoritesScreen(viewModel: MainViewModel = viewModel()) {
    val favoriteDocuments by viewModel.favoriteDocuments.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()

    var showDeleteDialog by remember { mutableStateOf<Long?>(null) }
    var showRenameDialog by remember { mutableStateOf<Long?>(null) }
    var newDocumentTitle by remember { mutableStateOf("") }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.favorites)) },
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
            } else if (favoriteDocuments.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Default.Favorite,
                        contentDescription = null,
                        modifier = Modifier.size(64.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = stringResource(R.string.no_favorite_documents),
                        style = MaterialTheme.typography.headlineMedium,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = stringResource(R.string.mark_documents_as_favorite),
                        style = MaterialTheme.typography.bodyLarge,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp)
                ) {
                    items(favoriteDocuments) { document ->
                        DocumentListItem(
                            document = document,
                            onRenameClick = {
                                newDocumentTitle = document.title
                                showRenameDialog = document.id
                            },
                            onDeleteClick = { showDeleteDialog = document.id },
                            onFavoriteToggle = { viewModel.toggleFavorite(document.id) },
                            onShareClick = { /* Реализация шаринга */ },
                            onClick = { /* Переход к просмотру документа */ }
                        )
                    }
                }
            }

            // Диалог удаления
            if (showDeleteDialog != null) {
                val document = favoriteDocuments.find { it.id == showDeleteDialog }
                if (document != null) {
                    AlertDialog(
                        onDismissRequest = { showDeleteDialog = null },
                        title = { Text(stringResource(R.string.delete_document)) },
                        text = {
                            Text(stringResource(
                                R.string.delete_document_confirmation,
                                document.title
                            ))
                        },
                        confirmButton = {
                            TextButton(
                                onClick = {
                                    viewModel.deleteDocument(document.id)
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
            }

            // Диалог переименования
            if (showRenameDialog != null) {
                AlertDialog(
                    onDismissRequest = { showRenameDialog = null },
                    title = { Text(stringResource(R.string.rename_document)) },
                    text = {
                        TextField(
                            value = newDocumentTitle,
                            onValueChange = { newDocumentTitle = it },
                            label = { Text(stringResource(R.string.new_title)) }
                        )
                    },
                    confirmButton = {
                        TextButton(
                            onClick = {
                                if (newDocumentTitle.isNotBlank()) {
                                    viewModel.updateDocumentTitle(showRenameDialog!!, newDocumentTitle)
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
        }
    }
}