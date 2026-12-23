package app.project.nugaskuy.ui.navigation

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.*
import androidx.navigation.navArgument
import app.project.nugaskuy.R
import app.project.nugaskuy.ui.asisten.AsistenAction
import app.project.nugaskuy.ui.asisten.AsistenScreen
import app.project.nugaskuy.ui.asisten.AsistenViewModel
import app.project.nugaskuy.ui.components.*
import app.project.nugaskuy.ui.screens.auth.LoginScreen
import app.project.nugaskuy.ui.screens.auth.RegisterScreen
import app.project.nugaskuy.ui.screens.beranda.BerandaScreen
import app.project.nugaskuy.ui.screens.fokus.FokusScreen
import app.project.nugaskuy.ui.screens.kelasku.CatatanDetailScreen
import app.project.nugaskuy.ui.screens.kelasku.CatatanEditorScreen
import app.project.nugaskuy.ui.screens.kelasku.DetailKelasScreen
import app.project.nugaskuy.ui.screens.kelasku.KelaskuScreen
import app.project.nugaskuy.ui.screens.notifikasi.NotifikasiScreen
import app.project.nugaskuy.ui.screens.profil.ProfilScreen
import app.project.nugaskuy.ui.screens.riwayat.RiwayatScreen

sealed class Screen(val route: String) {
    data object Login : Screen("login")
    data object Register : Screen("register")
    data object Main : Screen("main")
    data object Notifikasi : Screen("notifikasi")
    data object Asisten : Screen("asisten")
    data object DetailKelas : Screen("detail_kelas/{kelasId}") {
        fun createRoute(kelasId: Int) = "detail_kelas/$kelasId"
    }
    data object CatatanDetail : Screen("catatan_detail/{kelasId}/{catatanId}") {
        fun createRoute(kelasId: Int, catatanId: Int) = "catatan_detail/$kelasId/$catatanId"
    }
    data object CatatanEditor : Screen("catatan_editor/{kelasId}?catatanId={catatanId}") {
        fun createRoute(kelasId: Int, catatanId: Int? = null): String {
            return if (catatanId != null) {
                "catatan_editor/$kelasId?catatanId=$catatanId"
            } else {
                "catatan_editor/$kelasId?catatanId=-1"
            }
        }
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
    var pendingBottomTabRoute by remember { mutableStateOf<String?>(null) }
    var pendingOpenAddKelas by remember { mutableStateOf(false) }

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
                pendingTabRoute = pendingBottomTabRoute,
                pendingOpenAddKelas = pendingOpenAddKelas,
                onPendingTabConsumed = {
                    pendingBottomTabRoute = null
                    pendingOpenAddKelas = false
                },
                onNavigateToDetailKelas = { kelasId ->
                    rootNavController.navigate(Screen.DetailKelas.createRoute(kelasId))
                },
                onOpenNotifikasi = {
                    rootNavController.navigate(Screen.Notifikasi.route)
                },
                onOpenAsisten = {
                    rootNavController.navigate(Screen.Asisten.route)
                },
                onOpenCatatanDetail = { kelasId, catatanId ->
                    rootNavController.navigate(Screen.CatatanDetail.createRoute(kelasId, catatanId))
                },
                onOpenCatatanEditor = { kelasId, catatanId ->
                    rootNavController.navigate(Screen.CatatanEditor.createRoute(kelasId, catatanId))
                },
                onLogout = {
                    rootNavController.navigate(Screen.Login.route) {
                        popUpTo(Screen.Main.route) { inclusive = true }
                    }
                }
            )
        }

        composable(Screen.Notifikasi.route) {
            NotifikasiScreen(
                onBack = { rootNavController.popBackStack() },
                onNavigateToDetailKelas = { kelasId ->
                    rootNavController.navigate(Screen.DetailKelas.createRoute(kelasId))
                },
                onNavigateToRiwayat = {
                    pendingBottomTabRoute = BottomNavItem.Riwayat.route
                    rootNavController.popBackStack()
                }
            )
        }

        composable(Screen.Asisten.route) {
            val vm: AsistenViewModel = hiltViewModel()
            AsistenScreen(
                viewModel = vm,
                onBack = { rootNavController.popBackStack() },
                onNavigateAction = { action ->
                    when (action) {
                        is AsistenAction.BukaCatatan -> {
                            rootNavController.navigate(
                                Screen.CatatanDetail.createRoute(action.kelasId, action.catatanId)
                            )
                        }
                        is AsistenAction.BukaKelas -> {
                            rootNavController.navigate(Screen.DetailKelas.createRoute(action.kelasId))
                        }
                        is AsistenAction.BukaTugas -> {
                            rootNavController.navigate(Screen.DetailKelas.createRoute(action.kelasId))
                        }
                        is AsistenAction.TambahCatatan -> {
                            if (action.kelasId != null) {
                                rootNavController.navigate(
                                    Screen.CatatanEditor.createRoute(action.kelasId)
                                )
                            } else {
                                pendingBottomTabRoute = BottomNavItem.Kelasku.route
                                rootNavController.popBackStack()
                            }
                        }
                        is AsistenAction.TambahTugas -> {
                            if (action.kelasId != null) {
                                rootNavController.navigate(
                                    Screen.DetailKelas.createRoute(action.kelasId)
                                )
                            } else {
                                pendingBottomTabRoute = BottomNavItem.Kelasku.route
                                rootNavController.popBackStack()
                            }
                        }
                        AsistenAction.TambahKelas -> {
                            pendingOpenAddKelas = true
                            pendingBottomTabRoute = BottomNavItem.Kelasku.route
                            rootNavController.popBackStack()
                        }
                        AsistenAction.MulaiFokus -> {
                            pendingBottomTabRoute = BottomNavItem.Fokus.route
                            rootNavController.popBackStack()
                        }
                        AsistenAction.BukaNotifikasi -> {
                            rootNavController.navigate(Screen.Notifikasi.route)
                        }
                        AsistenAction.TandaiSemuaNotifDibaca -> Unit
                    }
                }
            )
        }

        composable(
            route = Screen.DetailKelas.route,
            arguments = listOf(navArgument("kelasId") { type = NavType.IntType })
        ) {
            DetailKelasScreen(
                onBack = { rootNavController.popBackStack() },
                onOpenCatatanDetail = { kelasId, catatanId ->
                    rootNavController.navigate(Screen.CatatanDetail.createRoute(kelasId, catatanId))
                },
                onOpenCatatanEditor = { kelasId, catatanId ->
                    rootNavController.navigate(Screen.CatatanEditor.createRoute(kelasId, catatanId))
                }
            )
        }

        composable(
            route = Screen.CatatanDetail.route,
            arguments = listOf(
                navArgument("kelasId") { type = NavType.IntType },
                navArgument("catatanId") { type = NavType.IntType }
            )
        ) {
            CatatanDetailScreen(
                onBack = { rootNavController.popBackStack() },
                onEditCatatan = { kelasId, catatanId ->
                    rootNavController.navigate(Screen.CatatanEditor.createRoute(kelasId, catatanId))
                }
            )
        }

        composable(
            route = Screen.CatatanEditor.route,
            arguments = listOf(
                navArgument("kelasId") { type = NavType.IntType },
                navArgument("catatanId") {
                    type = NavType.IntType
                    defaultValue = -1
                }
            )
        ) {
            CatatanEditorScreen(onBack = { rootNavController.popBackStack() })
        }
    }
}

@Composable
fun MainScaffold(
    pendingTabRoute: String?,
    pendingOpenAddKelas: Boolean,
    onPendingTabConsumed: () -> Unit,
    onNavigateToDetailKelas: (Int) -> Unit,
    onOpenNotifikasi: () -> Unit,
    onOpenAsisten: () -> Unit,
    onOpenCatatanDetail: (kelasId: Int, catatanId: Int) -> Unit,
    onOpenCatatanEditor: (kelasId: Int, catatanId: Int?) -> Unit,
    onLogout: () -> Unit,
    coachMarkViewModel: CoachMarkViewModel = hiltViewModel()
) {
    val bottomNavController = rememberNavController()
    val navBackStackEntry by bottomNavController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    var openAddKelasTrigger by remember { mutableStateOf(false) }
    var showAsistenBubble by remember { mutableStateOf(true) }

    val shouldShowTutorial by coachMarkViewModel.shouldShowTutorial.collectAsState()
    val coachMarkState = remember { CoachMarkState() }

    LaunchedEffect(shouldShowTutorial) {
        if (shouldShowTutorial && coachMarkState.currentStep == null) {
            coachMarkState.startIntro()
        }
    }

    val navigateToTab: (String) -> Unit = { route ->
        bottomNavController.navigate(route) {
            popUpTo(bottomNavController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    LaunchedEffect(pendingTabRoute, pendingOpenAddKelas) {
        if (pendingTabRoute != null) {
            if (pendingOpenAddKelas) {
                openAddKelasTrigger = true
            }
            navigateToTab(pendingTabRoute)
            onPendingTabConsumed()
        }
    }

    CompositionLocalProvider(LocalCoachMarkState provides coachMarkState) {
        Box(modifier = Modifier.fillMaxSize()) {
            Scaffold(
                floatingActionButton = {
                    if (currentRoute == BottomNavItem.Beranda.route) {
                        Column(
                            horizontalAlignment = Alignment.End,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (showAsistenBubble) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    shadowElevation = 4.dp,
                                    onClick = {
                                        showAsistenBubble = false
                                        onOpenAsisten()
                                    }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = "Butuh bantuan? Tanya aku!",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = "Tutup",
                                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier
                                                .size(16.dp)
                                                .clickable { showAsistenBubble = false }
                                        )
                                    }
                                }
                            }

                            FloatingActionButton(
                                onClick = {
                                    showAsistenBubble = false
                                    onOpenAsisten()
                                },
                                shape = CircleShape,
                                containerColor = MaterialTheme.colorScheme.surface
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.ic_nugasyuk),
                                    contentDescription = "Asisten NugasYuk!",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(56.dp)
                                        .clip(CircleShape)
                                )
                            }
                        }
                    }
                },
                bottomBar = {
                    NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                        BottomNavItem.entries.forEach { item ->
                            val selected = currentRoute == item.route
                            val itemModifier = if (item == BottomNavItem.Kelasku) {
                                Modifier.coachMarkTarget(CoachMarkTargetId.TAB_KELASKU)
                            } else {
                                Modifier
                            }

                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateToTab(item.route) },
                                modifier = itemModifier,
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
                            },
                            onNavigateToDetailKelas = onNavigateToDetailKelas,
                            onOpenNotifikasi = onOpenNotifikasi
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
                        FokusScreen(
                            onOpenCatatanDetail = onOpenCatatanDetail,
                            onOpenCatatanEditor = onOpenCatatanEditor
                        )
                    }
                    composable(BottomNavItem.Riwayat.route) {
                        RiwayatScreen(
                            onNavigateToDetailKelas = onNavigateToDetailKelas
                        )
                    }
                    composable(BottomNavItem.Profil.route) {
                        ProfilScreen(
                            onOpenNotifikasi = onOpenNotifikasi,
                            onLogout = onLogout
                        )
                    }
                }
            }

            // Overlay Asisten Coach Mark (Step 0 - Step 6)
            CoachMarkOverlay(
                state = coachMarkState,
                onStepAction = { step ->
                    when (step) {
                        0 -> {
                            navigateToTab(BottomNavItem.Beranda.route)
                            coachMarkState.startWalkthrough()
                        }
                        1 -> {
                            navigateToTab(BottomNavItem.Kelasku.route)
                            coachMarkState.nextStep()
                        }
                        2 -> {
                            coachMarkState.nextStep()
                        }
                        3 -> {
                            navigateToTab(BottomNavItem.Fokus.route)
                            coachMarkState.nextStep()
                        }
                        4 -> {
                            coachMarkState.nextStep()
                        }
                        5 -> {
                            navigateToTab(BottomNavItem.Profil.route)
                            coachMarkState.nextStep()
                        }
                        6 -> {
                            coachMarkState.dismiss()
                            coachMarkViewModel.markTutorialCompleted()
                            navigateToTab(BottomNavItem.Beranda.route)
                        }
                    }
                },
                onCompleteOrSkip = {
                    coachMarkState.dismiss()
                    coachMarkViewModel.markTutorialCompleted()
                    navigateToTab(BottomNavItem.Beranda.route)
                }
            )
        }
    }
}

@Composable
private fun PlaceholderScreen(title: String) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(text = title, style = MaterialTheme.typography.titleMedium)
    }
}