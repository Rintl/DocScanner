package com.example.docscanner.ui.home

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.docscanner.R
import com.example.docscanner.data.model.Document
import com.example.docscanner.viewmodel.MainViewModel

/**
 * Главный экран приложения
 */
@Composable
fun HomeScreen(
    viewModel: MainViewModel = hiltViewModel(),
    onScanClick: () -> Unit,
    onOpenDocuments: () -> Unit,
    onOpenFavorites: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenSettings: () -> Unit,
    onDocumentClick: (Long) -> Unit
) {
    val recentDocuments by viewModel.recentDocuments.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        // Заголовок
        Text(
            text = stringResource(R.string.welcome_to_docscanner),
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = 24.dp)
        )

        // Кнопка сканирования
        ScanButton(onClick = onScanClick)

        Spacer(modifier = Modifier.height(24.dp))

        // Категория "Недавние документы"
        if (recentDocuments.isNotEmpty()) {
            RecentDocumentsSection(
                documents = recentDocuments,
                onDocumentClick = onDocumentClick,
                onSeeAllClick = onOpenDocuments
            )

            Spacer(modifier = Modifier.height(24.dp))
        }

        // Меню основных действий
        ActionsMenu(
            onOpenDocuments = onOpenDocuments,
            onOpenFavorites = onOpenFavorites,
            onOpenSearch = onOpenSearch,
            onOpenSettings = onOpenSettings
        )
    }
}

/**
 * Кнопка сканирования с выделением
 */
@Composable
fun ScanButton(onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.primaryContainer,
        shadowElevation = 4.dp,
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .height(120.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(16.dp)
        ) {
            Icon(
                imageVector = Icons.Default.CameraAlt,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(48.dp)
            )

            Spacer(modifier = Modifier.width(16.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.scan_document),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )

                Text(
                    text = stringResource(R.string.tap_to_scan_document),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f)
                )
            }

            Icon(
                imageVector = Icons.Default.ArrowForward,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        }
    }
}

/**
 * Секция недавних документов
 */
@Composable
fun RecentDocumentsSection(
    documents: List<Document>,
    onDocumentClick: (Long) -> Unit,
    onSeeAllClick: () -> Unit
) {
    Column {
        // Заголовок с кнопкой "Показать все"
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.recent_documents),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.weight(1f)
            )

            TextButton(onClick = onSeeAllClick) {
                Text(text = stringResource(R.string.see_all))
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Список недавних документов (показываем максимум 3)
        documents.take(3).forEach { document ->
            RecentDocumentItem(document = document, onClick = { onDocumentClick(document.id) })
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

/**
 * Элемент недавнего документа
 */
@Composable
fun RecentDocumentItem(document: Document, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 2.dp,
        onClick = onClick,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(12.dp)
        ) {
            // Индикатор категории
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(getCategoryColor(document.categoryColor))
                    .padding(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Description,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.align(Alignment.Center)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = document.title,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1
                )

                Text(
                    text = document.category,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (document.isFavorite) {
                Icon(
                    imageVector = Icons.Default.Star,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

/**
 * Меню основных действий
 */
@Composable
fun ActionsMenu(
    onOpenDocuments: () -> Unit,
    onOpenFavorites: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenSettings: () -> Unit
) {
    Column {
        Text(
            text = stringResource(R.string.quick_actions),
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.padding(bottom = 8.dp)
        )

        // Сетка действий 2x2
        Row(modifier = Modifier.fillMaxWidth()) {
            ActionCard(
                icon = Icons.Default.FolderOpen,
                title = stringResource(R.string.all_documents),
                onClick = onOpenDocuments,
                modifier = Modifier.weight(1f)
            )

            Spacer(modifier = Modifier.width(16.dp))

            ActionCard(
                icon = Icons.Default.Favorite,
                title = stringResource(R.string.favorites),
                onClick = onOpenFavorites,
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        Row(modifier = Modifier.fillMaxWidth()) {
            ActionCard(
                icon = Icons.Default.Search,
                title = stringResource(R.string.search),
                onClick = onOpenSearch,
                modifier = Modifier.weight(1f)
            )

            Spacer(modifier = Modifier.width(16.dp))

            ActionCard(
                icon = Icons.Default.Settings,
                title = stringResource(R.string.settings),
                onClick = onOpenSettings,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

/**
 * Карточка действия
 */
@Composable
fun ActionCard(
    icon: ImageVector,
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        onClick = onClick,
        modifier = modifier.height(100.dp)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(32.dp)
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center
            )
        }
    }
}

/**
 * Получение цвета категории из строки HEX-цвета
 */
@Composable
fun getCategoryColor(colorHex: String): androidx.compose.ui.graphics.Color {
    return try {
        androidx.compose.ui.graphics.Color(android.graphics.Color.parseColor(colorHex))
    } catch (e: Exception) {
        MaterialTheme.colorScheme.primary
    }
}