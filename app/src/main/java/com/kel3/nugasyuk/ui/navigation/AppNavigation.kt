package com.kel3.nugasyuk.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.*
import androidx.navigation.navArgument
import com.kel3.nugasyuk.ui.screens.auth.LoginScreen
import com.kel3.nugasyuk.ui.screens.auth.RegisterScreen
import com.kel3.nugasyuk.ui.screens.beranda.BerandaScreen
import com.kel3.nugasyuk.ui.screens.kelasku.DetailKelasScreen
import com.kel3.nugasyuk.ui.screens.kelasku.KelaskuScreen

sealed class Screen(val route: String) {
    data object Login : Screen("login")
    data object Register : Screen("register")
    data object Main : Screen("main")
    data object DetailKelas : Screen("detail_kelas/{kelasId}") {
        fun createRoute(kelasId: Int) = "detail_kelas/$kelasId"
    }
}

enum class BottomNavItem(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    Beranda("beranda", "Beranda", Icons.Rounded.Home, Icons.Outlined.Home),
    Kelasku("kelasku", "Kelasku", Icons.Rounded.Book, Icons.Outlined.Book),
    Fokus("fokus", "Fokus", Icons.Rounded.Timer, Icons.Outlined.Timer),
    Riwayat("riwayat", "Riwayat", Icons.Rounded.History, Icons.Outlined.History),
    Profil("profil", "Profil", Icons.Rounded.Person, Icons.Outlined.Person)
}

@Composable
fun AppNavigation(isLoggedIn: Boolean) {
    val rootNavController = rememberNavController()
    val startDestination = if (isLoggedIn) Screen.Main.route else Screen.Login.route

    NavHost(
        navController = rootNavController,
        startDestination = startDestination
    ) {
        composable(Screen.Login.route) {
            LoginScreen(
                onNavigateToRegister = { rootNavController.navigate(Screen.Register.route) },
                onLoginSuccess = {
                    rootNavController.navigate(Screen.Main.route) {
                        popUpTo(Screen.Login.route) { inclusive = true }
                    }
                }
            )
        }

        composable(Screen.Register.route) {
            RegisterScreen(
                onNavigateToLogin = { rootNavController.popBackStack() },
                onRegisterSuccess = {
                    rootNavController.navigate(Screen.Main.route) {
                        popUpTo(Screen.Login.route) { inclusive = true }
                    }
                }
            )
        }

        composable(Screen.Main.route) {
            MainScaffold(
                onNavigateToDetailKelas = { kelasId ->
                    rootNavController.navigate(Screen.DetailKelas.createRoute(kelasId))
                },
                onLogout = {
                    rootNavController.navigate(Screen.Login.route) {
                        popUpTo(Screen.Main.route) { inclusive = true }
                    }
                }
            )
        }

        composable(
            route = Screen.DetailKelas.route,
            arguments = listOf(navArgument("kelasId") { type = NavType.IntType })
        ) {
            DetailKelasScreen(onBack = { rootNavController.popBackStack() })
        }
    }
}

@Composable
fun MainScaffold(
    onNavigateToDetailKelas: (Int) -> Unit,
    onLogout: () -> Unit
) {
    val bottomNavController = rememberNavController()
    val navBackStackEntry by bottomNavController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    var openAddKelasTrigger by remember { mutableStateOf(false) }

    val navigateToTab: (String) -> Unit = { route ->
        bottomNavController.navigate(route) {
            popUpTo(bottomNavController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    Scaffold(
        bottomBar = {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                BottomNavItem.entries.forEach { item ->
                    val selected = currentRoute == item.route
                    NavigationBarItem(
                        selected = selected,
                        onClick = { navigateToTab(item.route) },
                        icon = {
                            Icon(
                                imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                contentDescription = item.label
                            )
                        },
                        label = {
                            Text(
                                text = item.label,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                            )
                        },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.primary,
                            selectedTextColor = MaterialTheme.colorScheme.primary,
                            indicatorColor = MaterialTheme.colorScheme.primaryContainer
                        )
                    )
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = bottomNavController,
            startDestination = BottomNavItem.Beranda.route,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(BottomNavItem.Beranda.route) {
                BerandaScreen(
                    onNavigateToFokus = { navigateToTab(BottomNavItem.Fokus.route) },
                    onNavigateToKelasku = {
                        openAddKelasTrigger = false
                        navigateToTab(BottomNavItem.Kelasku.route)
                    },
                    onTambahKelas = {
                        openAddKelasTrigger = true
                        navigateToTab(BottomNavItem.Kelasku.route)
                    }
                )
            }
            composable(BottomNavItem.Kelasku.route) {
                KelaskuScreen(
                    openAddSheetInitially = openAddKelasTrigger,
                    onAddSheetConsumed = { openAddKelasTrigger = false },
                    onNavigateToDetailKelas = onNavigateToDetailKelas
                )
            }
            composable(BottomNavItem.Fokus.route) {
                PlaceholderScreen("Halaman Fokus Pomodoro (Dikerjakan Rahman)")
            }
            composable(BottomNavItem.Riwayat.route) {
                PlaceholderScreen("Halaman Riwayat & Statistik (Dikerjakan Naufal)")
            }
            composable(BottomNavItem.Profil.route) {
                PlaceholderScreen("Halaman Profil & Pengaturan (Dikerjakan Rahman)")
            }
        }
    }
}

@Composable
private fun PlaceholderScreen(title: String) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(text = title, style = MaterialTheme.typography.titleMedium)
    }
}