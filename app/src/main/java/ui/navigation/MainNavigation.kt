package com.example.docscanner.ui.navigation

import android.net.Uri
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.docscanner.ui.documents.DocumentListScreen
import com.example.docscanner.ui.favorites.FavoritesScreen
import com.example.docscanner.ui.home.HomeScreen
import com.example.docscanner.ui.preview.ImagePreviewScreen
import com.example.docscanner.ui.recent.RecentDocumentsScreen
import com.example.docscanner.ui.search.SearchScreen
import com.example.docscanner.ui.viewer.DocumentViewerScreen

/**
 * Основные маршруты навигации в приложении
 */
sealed class Screen(val route: String) {
    object Home : Screen("home")
    object Documents : Screen("documents")
    object Recent : Screen("recent")
    object Favorites : Screen("favorites")
    object Search : Screen("search")
    object Settings : Screen("settings")

    // Экраны с параметрами
    object DocumentViewer : Screen("document/{documentId}") {
        fun createRoute(documentId: Long) = "document/$documentId"
    }

    object ImagePreview : Screen("preview?imageUri={imageUri}") {
        fun createRoute(imageUri: String) = "preview?imageUri=${Uri.encode(imageUri)}"
    }

    object DocumentEditor : Screen("editor/{documentId}") {
        fun createRoute(documentId: Long) = "editor/$documentId"
    }
}

/**
 * Основная настройка навигации в приложении
 */
@Composable
fun MainNavigation(
    startDestination: String = Screen.Home.route,
    onNavigateToCamera: () -> Unit,
    onNavigateToSettings: () -> Unit,
    onNavigateToEditor: (Long) -> Unit
) {
    val navController = rememberNavController()

    NavHost(
        navController = navController,
        startDestination = startDestination
    ) {
        // Главный экран
        composable(
            route = Screen.Home.route,
            enterTransition = { fadeIntoContainer() },
            exitTransition = { fadeOutOfContainer() }
        ) {
            HomeScreen(
                onScanClick = onNavigateToCamera,
                onDocumentsClick = { navController.navigate(Screen.Documents.route) },
                onRecentClick = { navController.navigate(Screen.Recent.route) },
                onFavoritesClick = { navController.navigate(Screen.Favorites.route) },
                onSearchClick = { navController.navigate(Screen.Search.route) },
                onSettingsClick = onNavigateToSettings
            )
        }

        // Список документов
        composable(
            route = Screen.Documents.route,
            enterTransition = { fadeIntoContainer() },
            exitTransition = { fadeOutOfContainer() }
        ) {
            DocumentListScreen(
                onDocumentClick = { documentId ->
                    navController.navigate(Screen.DocumentViewer.createRoute(documentId))
                }
            )
        }

        // Недавние документы
        composable(
            route = Screen.Recent.route,
            enterTransition = { fadeIntoContainer() },
            exitTransition = { fadeOutOfContainer() }
        ) {
            RecentDocumentsScreen(
                onDocumentClick = { documentId ->
                    navController.navigate(Screen.DocumentViewer.createRoute(documentId))
                }
            )
        }

        // Избранные документы
        composable(
            route = Screen.Favorites.route,
            enterTransition = { fadeIntoContainer() },
            exitTransition = { fadeOutOfContainer() }
        ) {
            FavoritesScreen(
                onDocumentClick = { documentId ->
                    navController.navigate(Screen.DocumentViewer.createRoute(documentId))
                }
            )
        }

        // Поиск документов
        composable(
            route = Screen.Search.route,
            enterTransition = { fadeIntoContainer() },
            exitTransition = { fadeOutOfContainer() }
        ) {
            SearchScreen(
                onDocumentClick = { documentId ->
                    navController.navigate(Screen.DocumentViewer.createRoute(documentId))
                }
            )
        }

        // Предпросмотр отсканированного изображения
        composable(
            route = Screen.ImagePreview.route,
            arguments = listOf(
                navArgument("imageUri") {
                    type = NavType.StringType
                    nullable = true
                }
            ),
            enterTransition = { fadeIntoContainer() },
            exitTransition = { fadeOutOfContainer() }
        ) { backStackEntry ->
            val args = backStackEntry.arguments
            val imageUriString = args?.getString("imageUri")

            ImagePreviewScreen(
                onBackPressed = { navController.navigateUp() },
                onEditPressed = {
                    // Временно просто возвращаемся назад
                    // В реальном приложении перешли бы к редактированию
                    navController.navigateUp()
                },
                onSaveComplete = { success, documentId ->
                    if (success && documentId > 0) {
                        // Переходим к просмотру документа
                        navController.navigate(Screen.DocumentViewer.createRoute(documentId)) {
                            // Удаляем экран превью из стека, чтобы нельзя было вернуться
                            popUpTo(Screen.Home.route)
                        }
                    } else {
                        // Если сохранение не удалось, просто возвращаемся на главный экран
                        navController.navigateUp()
                    }
                }
            )
        }

        // Просмотр документа
        composable(
            route = Screen.DocumentViewer.route,
            arguments = listOf(
                navArgument("documentId") {
                    type = NavType.LongType
                }
            ),
            enterTransition = { fadeIntoContainer() },
            exitTransition = { fadeOutOfContainer() }
        ) { backStackEntry ->
            val args = backStackEntry.arguments
            val documentId = args?.getLong("documentId") ?: 0L

            DocumentViewerScreen(
                documentId = documentId,
                onBackPressed = { navController.navigateUp() },
                onEditClick = {
                    onNavigateToEditor(documentId)
                }
            )
        }
    }
}

/**
 * Анимация перехода - затухание при появлении
 */
private fun AnimatedContentTransitionScope<*>.fadeIntoContainer() =
    fadeIn(animationSpec = tween(300))

/**
 * Анимация перехода - затухание при исчезновении
 */
private fun AnimatedContentTransitionScope<*>.fadeOutOfContainer() =
    fadeOut(animationSpec = tween(300))