package com.example.docscanner.ui.search

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.docscanner.R
import com.example.docscanner.data.Category
import com.example.docscanner.ui.components.DocumentListItem
import com.example.docscanner.ui.theme.getColorFromHex
import com.example.docscanner.viewmodel.MainViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalComposeUiApi::class)
@Composable
fun SearchScreen(viewModel: MainViewModel = viewModel()) {
    val context = LocalContext.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val coroutineScope = rememberCoroutineScope()

    val searchResults by viewModel.searchResults.collectAsState()
    val categories by viewModel.categories.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()

    var searchQuery by remember { mutableStateOf("") }
    var previousSearches by remember { mutableStateOf(listOf<String>()) }
    var showFilterOptions by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf<Long?>(null) }
    var showRenameDialog by remember { mutableStateOf<Long?>(null) }

    // Search filters
    var selectedCategoryId by remember { mutableStateOf<Long?>(null) }
    var isFavoriteOnly by remember { mutableStateOf(false) }
    var sortBy by remember { mutableStateOf("date_modified") }
    var sortDirection by remember { mutableStateOf("DESC") }

    // For rename dialog
    var newDocumentTitle by remember { mutableStateOf("") }

    // Function to perform search with filters
    fun performSearch() {
        if (searchQuery.isBlank() && selectedCategoryId == null && !isFavoriteOnly) {
            return
        }

        // Save search query to history
        if (searchQuery.isNotBlank() && !previousSearches.contains(searchQuery)) {
            previousSearches = previousSearches.take(4) + searchQuery
        }

        // Build filter options
        val filterOptions = mutableMapOf<String, Any>()

        if (selectedCategoryId != null) {
            filterOptions["categoryId"] = selectedCategoryId!!
        }

        if (isFavoriteOnly) {
            filterOptions["isFavorite"] = true
        }

        filterOptions["sortBy"] = sortBy
        filterOptions["sortDirection"] = sortDirection

        // Start search
        viewModel.searchDocuments(searchQuery, filterOptions)

        // Hide keyboard
        keyboardController?.hide()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.search)) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(horizontal = 16.dp)
        ) {
            // Search field
            OutlinedTextField(
                value = searchQuery,
                onValueChange = {
                    searchQuery = it
                    // Auto-search after typing (with delay)
                    if (it.length >= 2) {
                        coroutineScope.launch {
                            delay(300) // Small delay to avoid too frequent requests
                            performSearch()
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp, bottom = 8.dp),
                placeholder = { Text(stringResource(R.string.search_documents)) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = null
                    )
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(
                                imageVector = Icons.Default.Clear,
                                contentDescription = stringResource(R.string.clear)
                            )
                        }
                    } else {
                        IconButton(onClick = { showFilterOptions = !showFilterOptions }) {
                            Icon(
                                imageVector = Icons.Default.FilterList,
                                contentDescription = stringResource(R.string.filter_options)
                            )
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(24.dp),
                keyboardOptions = KeyboardOptions.Default.copy(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { performSearch() })
            )

            // Filter options
            AnimatedVisibility(
                visible = showFilterOptions,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp)
                ) {
                    Text(
                        text = stringResource(R.string.filter_options),
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )

                    // Category filter
                    Text(
                        text = stringResource(R.string.category),
                        modifier = Modifier.padding(top = 4.dp, bottom = 2.dp)
                    )

                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(vertical = 4.dp)
                    ) {
                        item {
                            FilterChip(
                                selected = selectedCategoryId == null,
                                onClick = { selectedCategoryId = null },
                                label = { Text(stringResource(R.string.all)) },
                                leadingIcon = if (selectedCategoryId == null) {
                                    { Icon(Icons.Filled.Check, null, Modifier.size(16.dp)) }
                                } else null
                            )
                        }

                        items(categories) { category ->
                            FilterChip(
                                selected = selectedCategoryId == category.id,
                                onClick = { selectedCategoryId = category.id },
                                label = { Text(category.name) },
                                leadingIcon = if (selectedCategoryId == category.id) {
                                    { Icon(Icons.Filled.Check, null, Modifier.size(16.dp)) }
                                } else null
                            )
                        }
                    }

                    // "Favorites only" filter
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(vertical = 4.dp)
                    ) {
                        Checkbox(
                            checked = isFavoriteOnly,
                            onCheckedChange = { isFavoriteOnly = it }
                        )
                        Text(
                            text = stringResource(R.string.favorites_only),
                            modifier = Modifier.padding(start = 8.dp)
                        )
                    }

                    // Sorting
                    Text(
                        text = stringResource(R.string.sort_by),
                        modifier = Modifier.padding(top = 4.dp, bottom = 2.dp)
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(vertical = 4.dp)
                    ) {
                        // Sort options
                        SegmentedButton(
                            options = listOf(
                                stringResource(R.string.date),
                                stringResource(R.string.title),
                                stringResource(R.string.category)
                            ),
                            selectedOptionIndex = when (sortBy) {
                                "title" -> 1
                                "category" -> 2
                                else -> 0
                            },
                            onOptionSelected = { index ->
                                sortBy = when (index) {
                                    1 -> "title"
                                    2 -> "category"
                                    else -> "date_modified"
                                }
                            },
                            modifier = Modifier.weight(1f)
                        )

                        Spacer(modifier = Modifier.width(8.dp))

                        // Sort direction
                        IconButton(
                            onClick = { sortDirection = if (sortDirection == "ASC") "DESC" else "ASC" }
                        ) {
                            Icon(
                                imageVector = if (sortDirection == "ASC")
                                    Icons.Default.ArrowUpward
                                else
                                    Icons.Default.ArrowDownward,
                                contentDescription = stringResource(R.string.sort_direction)
                            )
                        }
                    }

                    // Apply filters button
                    Button(
                        onClick = {
                            showFilterOptions = false
                            performSearch()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp)
                    ) {
                        Text(stringResource(R.string.apply_filters))
                    }
                }
            }

            // Search history (if any)
            if (previousSearches.isNotEmpty() && searchQuery.isEmpty() && searchResults.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp)
                ) {
                    Text(
                        text = stringResource(R.string.recent_searches),
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )

                    previousSearches.forEach { prevQuery ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.History,
                                contentDescription = null,
                                modifier = Modifier.padding(end = 8.dp)
                            )
                            Text(
                                text = prevQuery,
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable {
                                        searchQuery = prevQuery
                                        performSearch()
                                    }
                            )
                            IconButton(
                                onClick = {
                                    previousSearches = previousSearches - prevQuery
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = stringResource(R.string.remove)
                                )
                            }
                        }
                    }
                }
            }

            // Search results
            if (isLoading) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            } else if (searchResults.isNotEmpty()) {
                Text(
                    text = stringResource(R.string.results_count, searchResults.size),
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)
                )

                LazyColumn(
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(searchResults) { document ->
                        DocumentListItem(
                            document = document,
                            onRenameClick = {
                                newDocumentTitle = document.title
                                showRenameDialog = document.id
                            },
                            onDeleteClick = { showDeleteDialog = document.id },
                            onFavoriteToggle = { viewModel.toggleFavorite(document.id) },
                            onShareClick = { /* Share implementation */ },
                            onClick = { /* Navigate to document view */ }
                        )
                    }
                }
            } else if (searchQuery.isNotBlank() || selectedCategoryId != null || isFavoriteOnly) {
                // No search results
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Default.SearchOff,
                            contentDescription = null,
                            modifier = Modifier
                                .size(64.dp)
                                .padding(bottom = 16.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = stringResource(R.string.no_results),
                            style = MaterialTheme.typography.headlineSmall,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = stringResource(R.string.try_different_search),
                            style = MaterialTheme.typography.bodyLarge,
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    }
                }
            }
        }

        // Delete dialog
        if (showDeleteDialog != null) {
            val document = searchResults.find { it.id == showDeleteDialog }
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

        // Rename dialog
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

@Composable
fun SegmentedButton(
    options: List<String>,
    selectedOptionIndex: Int,
    onOptionSelected: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = modifier.height(40.dp)
    ) {
        Row(modifier = Modifier.fillMaxSize()) {
            options.forEachIndexed { index, option ->
                val isSelected = index == selectedOptionIndex
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .background(
                            if (isSelected) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.surfaceVariant
                        )
                        .clickable { onOptionSelected(index) },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = option,
                        style = TextStyle(
                            fontSize = 14.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                            color = if (isSelected)
                                MaterialTheme.colorScheme.onPrimary
                            else
                                MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    )
                }
            }
        }
    }
}