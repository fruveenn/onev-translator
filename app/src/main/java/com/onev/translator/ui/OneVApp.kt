package com.onev.translator.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.onev.translator.ui.history.HistoryScreen
import com.onev.translator.ui.home.HomeScreen
import com.onev.translator.ui.onboarding.OnboardingScreen
import com.onev.translator.ui.settings.LanguagePickerScreen
import com.onev.translator.ui.settings.SettingsScreen
import com.onev.translator.ui.theme.OneVTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OneVApp(
    viewModel: MainViewModel,
    overlayGranted: Boolean,
    notificationGranted: Boolean,
    captureGranted: Boolean,
    showNotificationPermission: Boolean,
    incomingRoute: String?,
    onRequestOverlay: () -> Unit,
    onRequestNotification: () -> Unit,
    onRequestCapture: () -> Unit,
    onStartBubble: () -> Unit,
    onStopBubble: () -> Unit,
    onSelectArea: () -> Unit,
    onSelectText: () -> Unit,
    onFullScreen: () -> Unit,
) {
    val settings by viewModel.settings.collectAsState()
    val navController = rememberNavController()
    val backStack by navController.currentBackStackEntryAsState()
    val route = backStack?.destination?.route.orEmpty()

    val startDestination = if (settings.onboardingComplete) "home" else "onboarding"

    LaunchedEffect(settings.onboardingComplete) {
        if (settings.onboardingComplete && route == "onboarding") {
            navController.navigate("home") {
                popUpTo("onboarding") { inclusive = true }
            }
        }
    }

    LaunchedEffect(incomingRoute) {
        val target = incomingRoute ?: return@LaunchedEffect
        if (target in setOf("home", "history", "favorites", "settings", "capture")) {
            navController.navigate(target) {
                popUpTo(navController.graph.startDestinationId) { saveState = true }
                launchSingleTop = true
            }
        }
    }

    val showBottomBar = route in setOf("home", "history", "favorites", "settings")
    val showBack = route !in setOf("home", "history", "favorites", "settings", "onboarding")

    OneVTheme(theme = settings.theme) {
        Scaffold(
            topBar = {
                if (showBack) {
                    TopAppBar(
                        title = { Text(titleFor(route)) },
                        navigationIcon = {
                            IconButton(onClick = { navController.popBackStack() }) {
                                Icon(Icons.Default.ArrowBack, contentDescription = "Kembali")
                            }
                        },
                    )
                }
            },
            bottomBar = {
                if (showBottomBar) {
                    NavigationBar {
                        NavigationBarItem(
                            selected = route == "home",
                            onClick = { navController.navigate("home") { popUpTo(navController.graph.startDestinationId) { saveState = true }; launchSingleTop = true } },
                            icon = { Icon(Icons.Default.Home, null) },
                            label = { Text("Beranda") },
                        )
                        NavigationBarItem(
                            selected = route == "history",
                            onClick = { navController.navigate("history") { popUpTo(navController.graph.startDestinationId) { saveState = true }; launchSingleTop = true } },
                            icon = { Icon(Icons.Default.History, null) },
                            label = { Text("Riwayat") },
                        )
                        NavigationBarItem(
                            selected = route == "favorites",
                            onClick = { navController.navigate("favorites") { popUpTo(navController.graph.startDestinationId) { saveState = true }; launchSingleTop = true } },
                            icon = { Icon(Icons.Default.Star, null) },
                            label = { Text("Favorit") },
                        )
                        NavigationBarItem(
                            selected = route == "settings",
                            onClick = { navController.navigate("settings") { popUpTo(navController.graph.startDestinationId) { saveState = true }; launchSingleTop = true } },
                            icon = { Icon(Icons.Default.Settings, null) },
                            label = { Text("Setelan") },
                        )
                    }
                }
            },
        ) { padding ->
            NavHost(
                navController = navController,
                startDestination = startDestination,
                modifier = Modifier.padding(padding),
            ) {
                composable("onboarding") {
                    OnboardingScreen(
                        viewModel = viewModel,
                        overlayGranted = overlayGranted,
                        notificationGranted = notificationGranted,
                        captureGranted = captureGranted,
                        showNotificationPermission = showNotificationPermission,
                        onRequestOverlay = onRequestOverlay,
                        onRequestNotification = onRequestNotification,
                        onRequestCapture = onRequestCapture,
                        onFinish = {
                            viewModel.setOnboardingComplete(true)
                            navController.navigate("home") { popUpTo("onboarding") { inclusive = true } }
                        },
                    )
                }

                composable("home") {
                    HomeScreen(
                        viewModel = viewModel,
                        overlayGranted = overlayGranted,
                        captureGranted = captureGranted,
                        onRequestOverlay = onRequestOverlay,
                        onRequestCapture = onRequestCapture,
                        onStartBubble = onStartBubble,
                        onStopBubble = onStopBubble,
                        onSelectArea = onSelectArea,
                        onSelectText = onSelectText,
                        onFullScreen = onFullScreen,
                        onLanguagePicker = { kind -> navController.navigate("language/$kind") },
                    )
                }

                composable("history") {
                    HistoryScreen(viewModel = viewModel)
                }

                composable("favorites") {
                    HistoryScreen(viewModel = viewModel, favoritesOnly = true)
                }

                composable("settings") {
                    SettingsScreen(
                        viewModel = viewModel,
                        overlayGranted = overlayGranted,
                        captureGranted = captureGranted,
                        onRequestOverlay = onRequestOverlay,
                        onRequestCapture = onRequestCapture,
                        onStartBubble = onStartBubble,
                        onStopBubble = onStopBubble,
                        onNavigate = { navController.navigate(it) },
                    )
                }

                composable(
                    "language/{kind}",
                    arguments = listOf(navArgument("kind") { type = NavType.StringType }),
                ) { entry ->
                    val kind = entry.arguments?.getString("kind").orEmpty()
                    LanguagePickerScreen(
                        viewModel = viewModel,
                        kind = kind,
                        onSelect = { code ->
                            if (kind == "source") viewModel.setSource(code) else viewModel.setTarget(code)
                            navController.popBackStack()
                        },
                    )
                }

                composable("capture") {
                    SettingsScreen(
                        viewModel = viewModel,
                        overlayGranted = overlayGranted,
                        captureGranted = captureGranted,
                        onRequestOverlay = onRequestOverlay,
                        onRequestCapture = onRequestCapture,
                        onStartBubble = onStartBubble,
                        onStopBubble = onStopBubble,
                        onNavigate = { navController.navigate(it) },
                    )
                }
            }
        }
    }
}

private fun titleFor(route: String): String = when {
    route.startsWith("language/") -> if (route.endsWith("source")) "Bahasa asal" else "Bahasa tujuan"
    route == "capture" -> "Akses layar"
    else -> "OneV Translator"
}
