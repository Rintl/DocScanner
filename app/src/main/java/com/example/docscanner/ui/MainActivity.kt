package com.example.docscanner.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.docscanner.ui.camera.CameraActivity
import com.example.docscanner.ui.documents.DocumentsScreen
import com.example.docscanner.ui.favorites.FavoritesScreen
import com.example.docscanner.ui.home.HomeScreen
import com.example.docscanner.ui.navigation.Screen
import com.example.docscanner.ui.search.SearchScreen
import com.example.docscanner.ui.settings.SettingsActivity
import com.example.docscanner.ui.theme.DocScannerTheme
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.rememberPermissionState
import dagger.hilt.android.AndroidEntryPoint
import timber.log.Timber

/**
 * Главная Activity приложения
 * Использует Jetpack Compose для UI и Navigation Component для навигации
 */
@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        Timber.d("MainActivity создана")

        setContent {
            DocScannerTheme {
                MainScreen(
                    onNavigateToCamera = { openCamera() },
                    onNavigateToSettings = { openSettings() }
                )
            }
        }
    }

    /**
     * Открыть камеру для сканирования документа
     */
    private fun openCamera() {
        // Проверяем разрешение на камеру
        when {
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.CAMERA
            ) == PackageManager.PERMISSION_GRANTED -> {
                // Разрешение уже есть, открываем камеру
                val intent = Intent(this, CameraActivity::class.java)
                startActivity(intent)
            }
            shouldShowRequestPermissionRationale(Manifest.permission.CAMERA) -> {
                // Показываем объяснение пользователю
                Timber.d("Показываем объяснение для разрешения камеры")
            }
            else -> {
                // Запрашиваем разрешение
                cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
            }
        }
    }

    /**
     * Launcher для запроса разрешения на камеру
     */
    private val cameraPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            Timber.d("Разрешение на камеру получено")
            openCamera()
        } else {
            Timber.w("Разрешение на камеру отклонено")
            // Можно показать диалог с объяснением
        }
    }

    /**
     * Открыть настройки
     */
    private fun openSettings() {
        val intent = Intent(this, SettingsActivity::class.java)
        startActivity(intent)
    }
}

/**
 * Главный экран приложения с навигацией
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    onNavigateToCamera: () -> Unit,
    onNavigateToSettings: () -> Unit
) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = Screen.fromRoute(currentRoute)?.title ?: "Doc Scanner"
                    )
                },
                actions = {
                    IconButton(onClick = onNavigateToSettings) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = "Настройки"
                        )
                    }
                }
            )
        },
        bottomBar = {
            NavigationBar {
                Screen.mainScreens.forEach { screen ->
                    NavigationBarItem(
                        icon = {
                            screen.icon?.let {
                                Icon(
                                    imageVector = it,
                                    contentDescription = screen.title
                                )
                            }
                        },
                        label = { Text(screen.title) },
                        selected = currentRoute == screen.route,
                        onClick = {
                            navController.navigate(screen.route) {
                                // Pop up to the start destination of the graph to
                                // avoid building up a large stack of destinations
                                popUpTo(navController.graph.startDestinationId) {
                                    saveState = true
                                }
                                // Avoid multiple copies of the same destination when
                                // reselecting the same item
                                launchSingleTop = true
                                // Restore state when reselecting a previously selected item
                                restoreState = true
                            }
                        }
                    )
                }
            }
        },
        floatingActionButton = {
            // Показываем FAB только на определенных экранах
            if (currentRoute in listOf(
                    Screen.Home.route,
                    Screen.Documents.route
                )
            ) {
                FloatingActionButton(
                    onClick = onNavigateToCamera,
                    containerColor = MaterialTheme.colorScheme.primary
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "Сканировать документ"
                    )
                }
            }
        }
    ) { paddingValues ->
        NavigationHost(
            navController = navController,
            modifier = Modifier.padding(paddingValues)
        )
    }
}

/**
 * NavHost для управления навигацией между экранами
 */
@Composable
fun NavigationHost(
    navController: NavHostController,
    modifier: Modifier = Modifier
) {
    NavHost(
        navController = navController,
        startDestination = Screen.Home.route,
        modifier = modifier
    ) {
        // Главная
        composable(Screen.Home.route) {
            HomeScreen(
                onNavigateToDocuments = {
                    navController.navigate(Screen.Documents.route)
                },
                onNavigateToDocument = { documentId ->
                    navController.navigate(Screen.DocumentDetail.createRoute(documentId))
                }
            )
        }

        // Документы
        composable(Screen.Documents.route) {
            DocumentsScreen(
                onNavigateToDocument = { documentId ->
                    navController.navigate(Screen.DocumentDetail.createRoute(documentId))
                }
            )
        }

        // Избранное
        composable(Screen.Favorites.route) {
            FavoritesScreen(
                onNavigateToDocument = { documentId ->
                    navController.navigate(Screen.DocumentDetail.createRoute(documentId))
                }
            )
        }

        // Поиск
        composable(Screen.Search.route) {
            SearchScreen(
                onNavigateToDocument = { documentId ->
                    navController.navigate(Screen.DocumentDetail.createRoute(documentId))
                }
            )
        }

        // TODO: Добавить остальные экраны по мере их создания
        // composable(Screen.DocumentDetail.route) { ... }
        // composable(Screen.Preview.route) { ... }
        // и т.д.
    }
}