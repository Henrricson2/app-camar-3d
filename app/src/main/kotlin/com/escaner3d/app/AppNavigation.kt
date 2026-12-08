package com.escaner3d.app

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.escaner3d.core.designsystem.InDevelopment
import com.escaner3d.core.designsystem.ThemeMode
import android.net.Uri
import com.escaner3d.feature.ar.ArMeasureScreen
import com.escaner3d.feature.capture.CaptureScreen
import com.escaner3d.feature.capture.ScanSummaryScreen
import com.escaner3d.feature.device.DeviceScreen
import com.escaner3d.feature.home.HomeScreen

private enum class Tab(val route: String, val label: String, val icon: ImageVector) {
    HOME("home", "Inicio", Icons.Filled.Home),
    LIBRARY("library", "Biblioteca", Icons.AutoMirrored.Filled.List),
    DEVICE("device", "Dispositivo", Icons.Filled.Settings),
}

@Composable
fun AppNavigation(themeMode: ThemeMode, onThemeChange: (ThemeMode) -> Unit) {
    val nav = rememberNavController()
    val entry by nav.currentBackStackEntryAsState()
    val current = entry?.destination?.route
    Scaffold(
        bottomBar = {
            if (Tab.entries.any { it.route == current }) {
                NavigationBar {
                    Tab.entries.forEach { tab ->
                        NavigationBarItem(
                            selected = current == tab.route,
                            onClick = {
                                nav.navigate(tab.route) {
                                    popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(tab.icon, contentDescription = null) },
                            label = { Text(tab.label) },
                        )
                    }
                }
            }
        },
    ) { padding ->
        NavHost(nav, startDestination = Tab.HOME.route, modifier = Modifier.padding(padding)) {
            composable(Tab.HOME.route) {
                HomeScreen(
                    onNewScan = { nav.navigate("capture") },
                    onImportGallery = { nav.navigate("capture") },
                    onCalibrationBoard = { nav.navigate("board") },
                    onArMeasure = { nav.navigate("ar_measure") },
                )
            }
            composable("ar_measure") { ArMeasureScreen(onBack = { nav.popBackStack() }) }
            composable(Tab.LIBRARY.route) {
                InDevelopment("Biblioteca", "fase 8", "Aquí se guardarán tus escaneos con nombre, fecha, miniatura y medidas.")
            }
            composable(Tab.DEVICE.route) {
                DeviceScreen(themeMode = themeMode, onThemeChange = onThemeChange)
            }
            composable("capture") {
                CaptureScreen(
                    onBack = { nav.popBackStack() },
                    onFinish = { dir -> nav.navigate("summary?dir=" + Uri.encode(dir)) },
                )
            }
            composable("summary?dir={dir}") { entry ->
                ScanSummaryScreen(
                    sessionDir = entry.arguments?.getString("dir").orEmpty(),
                    onMorePhotos = { nav.popBackStack() },
                    onDone = { nav.popBackStack(Tab.HOME.route, inclusive = false) },
                )
            }
            composable("board") {
                InDevelopment("Tablero de calibración", "fase 3", "Generará un PDF imprimible con el tablero ChArUco y lo detectará automáticamente en las fotos.")
            }
        }
    }
}
