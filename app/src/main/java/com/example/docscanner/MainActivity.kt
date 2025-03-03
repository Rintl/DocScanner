package com.example.docscanner

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.docscanner.ui.camera.CameraActivity
import com.example.docscanner.ui.documents.DocumentListScreen
import com.example.docscanner.ui.favorites.FavoritesScreen
import com.example.docscanner.ui.recent.RecentDocumentsScreen
import com.example.docscanner.ui.search.SearchScreen
import com.example.docscanner.ui.settings.SettingsActivity
import com.example.docscanner.ui.theme.DocScannerTheme
import com.example.docscanner.viewmodel.MainViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val viewModel: MainViewModel = viewModel()
            DocScannerTheme(darkTheme = viewModel.darkMode.value) {
                MainScreen(
                    onScanClick = { startActivity(Intent(this, CameraActivity::class.java)) },
                    onSettingsClick = { startActivity(Intent(this, SettingsActivity::class.java)) },
                    onExitClick = { finish() }
                )
            }
        }
    }
}

sealed class Screen(val route: String, val icon: androidx.compose.ui.graphics.vector.ImageVector, val resourceId: Int) {
    object Home : Screen("home", Icons.Filled.Home, R.string.home)
    object Documents : Screen("documents", Icons.Filled.Description, R.string.documents)
    object Recent : Screen("recent", Icons.Filled.History, R.string.recent)
    object Favorites : Screen("favorites", Icons.Filled.Favorite, R.string.favorites)
    object Search : Screen("search", Icons.Filled.Search, R.string.search)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    onScanClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onExitClick: () -> Unit
) {
    val navController = rememberNavController()
    val items = listOf(
        Screen.Home,
        Screen.Documents,
        Screen.Recent,
        Screen.Favorites,
        Screen.Search
    )

    var showFab by remember { mutableStateOf(true) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(id = R.string.app_name)) },
                actions = {
                    IconButton(onClick = onSettingsClick) {
                        Icon(Icons.Filled.Settings, contentDescription = "Settings")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            )
        },
        bottomBar = {
            NavigationBar {
                val navBackStackEntry by navController.currentBackStackEntryAsState()
                val currentDestination = navBackStackEntry?.destination

                items.forEach { screen ->
                    NavigationBarItem(
                        icon = { Icon(screen.icon, contentDescription = null) },
                        label = { Text(stringResource(screen.resourceId)) },
                        selected = currentDestination?.hierarchy?.any { it.route == screen.route } == true,
                        onClick = {
                            navController.navigate(screen.route) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                            showFab = screen.route == "home"
                        }
                    )
                }
            }
        },
        floatingActionButton = {
            AnimatedVisibility(
                visible = showFab,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                FloatingActionButton(
                    onClick = onScanClick,
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Icon(Icons.Filled.CameraAlt, "Scan Document")
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Screen.Home.route,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(Screen.Home.route) {
                HomeScreen(
                    onScanClick = onScanClick,
                    onDocumentsClick = { navController.navigate(Screen.Documents.route) },
                    onSearchClick = { navController.navigate(Screen.Search.route) },
                    onRecentClick = { navController.navigate(Screen.Recent.route) },
                    onFavoritesClick = { navController.navigate(Screen.Favorites.route) },
                    onExitClick = onExitClick
                )
            }
            composable(Screen.Documents.route) { DocumentListScreen() }
            composable(Screen.Recent.route) { RecentDocumentsScreen() }
            composable(Screen.Favorites.route) { FavoritesScreen() }
            composable(Screen.Search.route) { SearchScreen() }
        }
    }
}

@Composable
fun HomeScreen(
    onScanClick: () -> Unit,
    onDocumentsClick: () -> Unit,
    onSearchClick: () -> Unit,
    onRecentClick: () -> Unit,
    onFavoritesClick: () -> Unit,
    onExitClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        HomeButton(
            text = stringResource(R.string.scan_document),
            icon = Icons.Filled.CameraAlt,
            onClick = onScanClick
        )

        HomeButton(
            text = stringResource(R.string.document_list),
            icon = Icons.Filled.Description,
            onClick = onDocumentsClick
        )

        HomeButton(
            text = stringResource(R.string.recent_documents),
            icon = Icons.Filled.History,
            onClick = onRecentClick
        )

        HomeButton(
            text = stringResource(R.string.favorites),
            icon = Icons.Filled.Favorite,
            onClick = onFavoritesClick
        )

        HomeButton(
            text = stringResource(R.string.search),
            icon = Icons.Filled.Search,
            onClick = onSearchClick
        )

        HomeButton(
            text = stringResource(R.string.exit),
            icon = Icons.Filled.ExitToApp,
            onClick = onExitClick
        )
    }
}

@Composable
fun HomeButton(
    text: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth(0.8f)
            .padding(vertical = 8.dp),
        contentPadding = PaddingValues(16.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Start,
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.padding(end = 16.dp)
            )
            Text(text = text)
        }
    }
}