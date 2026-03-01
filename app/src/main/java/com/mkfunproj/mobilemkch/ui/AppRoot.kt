package com.mkfunproj.mobilemkch.ui

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.mkfunproj.mobilemkch.ui.screens.BoardsScreen
import com.mkfunproj.mobilemkch.ui.screens.ThreadDetailScreen
import com.mkfunproj.mobilemkch.ui.screens.FavoritesScreen
import com.mkfunproj.mobilemkch.ui.screens.SettingsScreen
import com.mkfunproj.mobilemkch.ui.screens.ThreadsScreen
import com.mkfunproj.mobilemkch.ui.screens.AddCommentScreen
import com.mkfunproj.mobilemkch.ui.screens.CreateThreadScreen

@Composable
fun AppRoot() {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: "boards"

    Scaffold(
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = currentRoute.startsWith("favorites"),
                    onClick = {
                        navController.navigate("favorites") {
                            popUpTo(navController.graph.startDestinationId) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                    icon = { Icon(Icons.Default.Favorite, contentDescription = null) },
                    label = { Text("Избранное") }
                )
                NavigationBarItem(
                    selected = currentRoute.startsWith("boards"),
                    onClick = {
                        navController.navigate("boards") {
                            popUpTo(navController.graph.startDestinationId) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                    icon = { Icon(Icons.Default.List, contentDescription = null) },
                    label = { Text("Доски") }
                )
                NavigationBarItem(
                    selected = currentRoute.startsWith("settings"),
                    onClick = {
                        navController.navigate("settings") {
                            popUpTo(navController.graph.startDestinationId) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                    icon = { Icon(Icons.Default.Settings, contentDescription = null) },
                    label = { Text("Настройки") }
                )
            }
        }
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = "boards",
            modifier = Modifier.fillMaxSize().padding(padding)
        ) {
            composable("boards") {
                BoardsScreen(
                    onOpenThreads = { boardCode, boardDesc ->
                        navController.navigate("threads/$boardCode/$boardDesc")
                    }
                )
            }
            composable("favorites") {
                FavoritesScreen(onOpen = { board, id -> navController.navigate("thread/$board/$id") })
            }
            composable("settings") { SettingsScreen() }

            composable("threads/{board}/{desc}") { backStack ->
                val board = backStack.arguments?.getString("board").orEmpty()
                val desc = backStack.arguments?.getString("desc").orEmpty()
                ThreadsScreen(
                    boardCode = board,
                    boardDescription = desc,
                    onOpenThread = { threadId -> navController.navigate("thread/$board/$threadId") },
                    onCreateThread = { navController.navigate("threads/$board/new") },
                    onNavigateToThread = { targetBoard, targetThreadId ->
                        navController.navigate("thread/$targetBoard/$targetThreadId")
                    }
                )
            }

            composable("thread/{board}/{id}") { backStack ->
                val board = backStack.arguments?.getString("board").orEmpty()
                val id = backStack.arguments?.getString("id")?.toIntOrNull() ?: 0
                ThreadDetailScreen(
                    boardCode = board,
                    threadId = id,
                    onAddComment = { navController.navigate("thread/$board/$id/comment") },
                    onNavigateToThread = { targetBoard, targetThreadId ->
                        navController.navigate("thread/$targetBoard/$targetThreadId")
                    }
                )
            }

            composable("thread/{board}/{id}/comment") { backStack ->
                val board = backStack.arguments?.getString("board").orEmpty()
                val id = backStack.arguments?.getString("id")?.toIntOrNull() ?: 0
                AddCommentScreen(boardCode = board, threadId = id, onDone = {
                    navController.popBackStack()
                })
            }

            composable("threads/{board}/new") { backStack ->
                val board = backStack.arguments?.getString("board").orEmpty()
                CreateThreadScreen(boardCode = board, onDone = {
                    navController.popBackStack()
                    navController.popBackStack()
                    navController.navigate("boards")
                })
            }
        }
    }
}