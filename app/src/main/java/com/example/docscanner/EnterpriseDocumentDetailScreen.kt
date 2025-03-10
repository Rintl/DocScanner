package com.example.docscanner.ui.enterprise

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.AsyncImage
import com.example.docscanner.R
import com.example.docscanner.data.model.Document
import com.example.docscanner.data.model.ExtractedField
import com.example.docscanner.enterprise.sync.SyncStatus
import com.example.docscanner.ui.components.EnterpriseTopAppBar
import com.example.docscanner.ui.theme.DocumentTypeColors
import com.example.docscanner.util.formatTimestamp
import java.io.File

/**
 * Экран детального просмотра документа с поддержкой корпоративных функций
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EnterpriseDocumentDetailScreen(
    viewModel: EnterpriseDocumentViewModel = hiltViewModel(),
    documentId: Long,
    onNavigateBack: () -> Unit,
    onEditClick: () -> Unit,
    onShareClick: () -> Unit,
    onPrintClick: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val syncStatus by viewModel.syncStatus.collectAsState()
    val document = uiState.document

    // При первой загрузке экрана загружаем документ
    LaunchedEffect(documentId) {
        viewModel.loadDocument(documentId)
    }

    Scaffold(
        topBar = {
            EnterpriseTopAppBar(
                title = document?.title ?: stringResource(R.string.document_details),
                onNavigateBack = onNavigateBack,
                actions = {
                    // Иконка статуса синхронизации
                    when (syncStatus) {
                        SyncStatus.SYNCING -> {
                            CircularProgressIndicator(
                                modifier = Modifier.size(24.dp),
                                strokeWidth = 2.dp
                            )
                        }
                        SyncStatus.SUCCESS -> {
                            Icon(
                                imageVector = Icons.Default.Done,
                                contentDescription = "Синхронизировано",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        SyncStatus.ERROR -> {
                            IconButton(onClick = { viewModel.syncDocument(documentId) }) {
                                Icon(
                                    imageVector = Icons.Default.Sync,
                                    contentDescription = "Повторить синхронизацию",
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                        SyncStatus.NO_CONNECTION -> {
                            Icon(
                                imageVector = Icons.Default.SignalWifiOff,
                                contentDescription = "Нет подключения",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                        else -> {
                            IconButton(onClick = { viewModel.syncDocument(documentId) }) {
                                Icon(
                                    imageVector = Icons.Default.Sync,
                                    contentDescription = "Синхронизировать"
                                )
                            }
                        }
                    }

                    // Кнопка печати
                    IconButton(onClick = onPrintClick) {
                        Icon(
                            imageVector = Icons.Default.Print,
                            contentDescription = stringResource(R.string.print)
                        )
                    }

                    // Кнопка поделиться
                    IconButton(onClick = onShareClick) {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = stringResource(R.string.share)
                        )
                    }

                    // Кнопка редактирования
                    IconButton(onClick = onEditClick) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = stringResource(R.string.edit)
                        )
                    }

                    // Меню дополнительных опций
                    var showMenu by remember { mutableStateOf(false) }
                    IconButton(onClick = { showMenu = true }) {
                        Icon(
                            imageVector = Icons.Default.MoreVert,
                            contentDescription = stringResource(R.string.more_options)
                        )
                    }

                    DropdownMenu(
                        expanded = showMenu,
                        onDismissRequest = { showMenu = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.export_pdf)) },
                            leadingIcon = { Icon(Icons.Default.PictureAsPdf, null) },
                            onClick = {
                                showMenu = false
                                viewModel.exportToPdf(documentId)
                            }
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.add_to_workflow)) },
                            leadingIcon = { Icon(Icons.Default.AutoAwesome, null) },
                            onClick = {
                                showMenu = false
                                // TODO: Открыть диалог выбора рабочего процесса
                            }
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.archive)) },
                            leadingIcon = { Icon(Icons.Default.Archive, null) },
                            onClick = {
                                showMenu = false
                                viewModel.archiveDocument(documentId)
                                onNavigateBack()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.delete)) },
                            leadingIcon = { Icon(Icons.Default.Delete, null) },
                            onClick = {
                                showMenu = false
                                viewModel.showDeleteConfirmation(documentId)
                            }
                        )
                    }
                }
            )
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            // Основной контент
            if (uiState.isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.align(Alignment.Center)
                )
            } else if (document == null) {
                DocumentNotFound(onBackClick = onNavigateBack)
            } else {
                DocumentContent(document, viewModel)
            }

            // Диалог подтверждения удаления
            if (uiState.showDeleteConfirmation) {
                AlertDialog(
                    onDismissRequest = { viewModel.hideDeleteConfirmation() },
                    title = { Text(stringResource(R.string.confirm_delete)) },
                    text = { Text(stringResource(R.string.delete_document_confirmation)) },
                    confirmButton = {
                        TextButton(
                            onClick = {
                                viewModel.deleteDocument(documentId)
                                onNavigateBack()
                            }
                        ) {
                            Text(stringResource(R.string.delete))
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { viewModel.hideDeleteConfirmation() }) {
                            Text(stringResource(R.string.cancel))
                        }
                    }
                )
            }

            // Сообщение об ошибке
            uiState.errorMessage?.let { error ->
                Snackbar(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(16.dp),
                    action = {
                        TextButton(onClick = { viewModel.clearError() }) {
                            Text(stringResource(R.string.dismiss))
                        }
                    }
                ) {
                    Text(error)
                }
            }
        }
    }
}

@Composable
private fun DocumentNotFound(onBackClick: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.Default.BrokenImage,
            contentDescription = null,
            modifier = Modifier
                .size(96.dp)
                .padding(bottom = 16.dp),
            tint = MaterialTheme.colorScheme.error
        )

        Text(
            text = stringResource(R.string.document_not_found),
            style = MaterialTheme.typography.headlineMedium,
            textAlign = TextAlign.Center
        )

        Text(
            text = stringResource(R.string.document_not_found_message),
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 8.dp, bottom = 24.dp)
        )

        Button(onClick = onBackClick) {
            Icon(
                imageVector = Icons.Default.ArrowBack,
                contentDescription = null,
                modifier = Modifier.padding(end = 8.dp)
            )
            Text(stringResource(R.string.go_back))
        }
    }
}

@Composable
private fun DocumentContent(
    document: Document,
    viewModel: EnterpriseDocumentViewModel
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        // Карточка с типом документа и ключевой информацией
        item {
            DocumentTypeCard(document)
            Spacer(modifier = Modifier.height(16.dp))
        }

        // Изображение документа
        item {
            DocumentImage(document.imagePath)
            Spacer(modifier = Modifier.height(16.dp))
        }

        // Извлеченные поля
        if (document.extractedFields.isNotEmpty()) {
            item {
                Text(
                    text = stringResource(R.string.extracted_information),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(bottom = 8.dp)
                )

                ExtractedFieldsCard(document.extractedFields)
                Spacer(modifier = Modifier.height(16.dp))
            }
        }

        // Распознанный текст
        item {
            Text(
                text = stringResource(R.string.document_text),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(bottom = 8.dp)
            )

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            ) {
                Text(
                    text = document.textContent.ifEmpty { stringResource(R.string.no_text_content) },
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(16.dp)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
        }

        // Теги
        if (document.tags.isNotEmpty()) {
            item {
                Text(
                    text = stringResource(R.string.tags),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(bottom = 8.dp)
                )

                DocumentTags(document.tags)
                Spacer(modifier = Modifier.height(16.dp))
            }
        }

        // Метаданные
        item {
            Text(
                text = stringResource(R.string.metadata),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(bottom = 8.dp)
            )

            DocumentMetadata(document)
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun DocumentTypeCard(document: Document) {
    val documentTypeColor = remember(document.category) {
        DocumentTypeColors.getColorForType(document.category)
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = documentTypeColor.copy(alpha = 0.1f)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Иконка типа документа
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .background(
                        color = documentTypeColor.copy(alpha = 0.2f),
                        shape = RoundedCornerShape(12.dp)
                    )
                    .border(
                        width = 1.dp,
                        color = documentTypeColor.copy(alpha = 0.5f),
                        shape = RoundedCornerShape(12.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = when (document.category) {
                        "invoice" -> Icons.Default.Receipt
                        "contract" -> Icons.Default.Description
                        "act" -> Icons.Default.AssignmentTurnedIn
                        "waybill" -> Icons.Default.LocalShipping
                        "application" -> Icons.Default.Assignment
                        "certificate" -> Icons.Default.VerifiedUser
                        "order" -> Icons.Default.Gavel
                        else -> Icons.Default.InsertDriveFile
                    },
                    contentDescription = null,
                    tint = documentTypeColor,
                    modifier = Modifier.size(24.dp)
                )
            }

            Spacer(modifier = Modifier.width(16.dp))

            // Информация о документе
            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = document.title,
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Text(
                    text = stringResource(
                        R.string.document_type_with_date,
                        document.category.capitalize(),
                        formatTimestamp(document.dateCreated.time)
                    ),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.outline
                )
            }

            // Индикатор избранного
            if (document.isFavorite) {
                Icon(
                    imageVector = Icons.Default.Star,
                    contentDescription = stringResource(R.string.favorite),
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
private fun DocumentImage(imagePath: String) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Box {
            AsyncImage(
                model = File(imagePath),
                contentDescription = stringResource(R.string.document_image),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(300.dp)
                    .clip(RoundedCornerShape(12.dp)),
                contentScale = ContentScale.Fit
            )

            // Кнопка просмотра оригинала
            Row(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(8.dp)
                    .background(
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.8f),
                        shape = RoundedCornerShape(8.dp)
                    )
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.ZoomIn,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = MaterialTheme.colorScheme.primary
                )

                Spacer(modifier = Modifier.width(4.dp))

                Text(
                    text = stringResource(R.string.view_original),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
private fun ExtractedFieldsCard(fields: List<ExtractedField>) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            fields.forEachIndexed { index, field ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = field.getDisplayName(),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.width(120.dp)
                    )

                    Spacer(modifier = Modifier.width(16.dp))

                    Text(
                        text = field.getFormattedValue(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Spacer(modifier = Modifier.weight(1f))

                    // Индикатор уверенности
                    val confidenceColor = when {
                        field.confidence >= 0.8f -> Color.Green
                        field.confidence >= 0.5f -> Color.Yellow
                        else -> Color.Red
                    }

                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .background(confidenceColor, RoundedCornerShape(4.dp))
                    )
                }

                if (index < fields.size - 1) {
                    Divider(
                        modifier = Modifier.padding(vertical = 4.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                    )
                }
            }
        }
    }
}

@Composable
private fun DocumentTags(tags: List<String>) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        tags.forEach { tag ->
            SuggestionChip(
                onClick = { /* Выполнить поиск по тегу */ },
                label = { Text(tag) },
                colors = SuggestionChipDefaults.suggestionChipColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer
                )
            )
        }
    }
}

@Composable
private fun DocumentMetadata(document: Document) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            MetadataRow(
                label = stringResource(R.string.created),
                value = formatTimestamp(document.dateCreated.time)
            )

            MetadataRow(
                label = stringResource(R.string.modified),
                value = formatTimestamp(document.dateModified.time)
            )

            MetadataRow(
                label = stringResource(R.string.file_size),
                value = document.getFormattedFileSize()
            )

            MetadataRow(
                label = stringResource(R.string.ocr_confidence),
                value = if (document.ocrConfidence > 0) {
                    String.format("%.1f%%", document.ocrConfidence * 100)
                } else {
                    stringResource(R.string.not_available)
                }
            )

            document.documentNumber?.let {
                MetadataRow(
                    label = stringResource(R.string.document_number),
                    value = it
                )
            }

            document.documentDate?.let {
                MetadataRow(
                    label = stringResource(R.string.document_date),
                    value = formatTimestamp(it.time)
                )
            }
        }
    }
}

@Composable
private fun MetadataRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(120.dp)
        )

        Spacer(modifier = Modifier.width(16.dp))

        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

// Расширение для капитализации первой буквы строки
private fun String.capitalize(): String {
    return this.replaceFirstChar { it.uppercase() }
}