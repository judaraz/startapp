package com.startio.adstudio.ui

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ListAlt
import androidx.compose.material.icons.automirrored.outlined.ListAlt
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.startio.adstudio.R
import com.startio.adstudio.ui.components.FullscreenAdDialog
import com.startio.adstudio.ui.screens.AndroidCodeScreen
import com.startio.adstudio.ui.screens.RequestLogScreen
import com.startio.adstudio.ui.screens.SdkGuideScreen
import com.startio.adstudio.ui.screens.SimulatorScreen
import kotlinx.serialization.Serializable

@Serializable
object SimulatorRoute

@Serializable
object RequestLogRoute

@Serializable
object AndroidCodeRoute

@Serializable
object SdkGuideRoute

private data class TopLevelNavItem<T : Any>(
    val route: T,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StartIoApp(
    widthSizeClass: WindowWidthSizeClass,
    viewModel: StartIoViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    val context = LocalContext.current

    val exportZipLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/zip")
    ) { uri ->
        if (uri != null) {
            val stream = context.contentResolver.openOutputStream(uri)
            if (stream != null) {
                viewModel.exportProjectZip(stream) { success ->
                    Toast.makeText(
                        context,
                        if (success) "Android Studio ZIP exported!" else "Failed to export ZIP.",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }
    }

    val triggerExportZip = {
        val idSuffix = uiState.config.appId.trim().ifEmpty { "template" }
        exportZipLauncher.launch("startio-android-studio-$idSuffix.zip")
    }

    val navItems = listOf(
        TopLevelNavItem(
            route = SimulatorRoute,
            labelRes = R.string.nav_simulator,
            selectedIcon = Icons.Filled.PhoneAndroid,
            unselectedIcon = Icons.Outlined.PhoneAndroid,
            testTag = "nav_simulator"
        ),
        TopLevelNavItem(
            route = RequestLogRoute,
            labelRes = R.string.nav_logs,
            selectedIcon = Icons.AutoMirrored.Filled.ListAlt,
            unselectedIcon = Icons.AutoMirrored.Outlined.ListAlt,
            testTag = "nav_logs"
        ),
        TopLevelNavItem(
            route = AndroidCodeRoute,
            labelRes = R.string.nav_code,
            selectedIcon = Icons.Filled.Code,
            unselectedIcon = Icons.Outlined.Code,
            testTag = "nav_code"
        ),
        TopLevelNavItem(
            route = SdkGuideRoute,
            labelRes = R.string.nav_guide,
            selectedIcon = Icons.Filled.MenuBook,
            unselectedIcon = Icons.Outlined.MenuBook,
            testTag = "nav_guide"
        )
    )

    val useNavRail = widthSizeClass != WindowWidthSizeClass.Compact

    fun navigateTopLevel(route: Any) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Start.io Ad Studio",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                },
                actions = {
                    FilledTonalButton(
                        onClick = triggerExportZip,
                        enabled = !uiState.isExportingZip,
                        modifier = Modifier
                            .padding(end = 8.dp)
                            .testTag("top_bar_export_zip_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Download,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (uiState.isExportingZip) "Exporting..." else "ZIP",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface
                )
            )
        },
        bottomBar = {
            if (!useNavRail) {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface
                ) {
                    navItems.forEach { item ->
                        val selected = currentDestination?.hasRoute(item.route::class) == true
                        val label = stringResource(item.labelRes)
                        NavigationBarItem(
                            selected = selected,
                            onClick = { navigateTopLevel(item.route) },
                            icon = {
                                Icon(
                                    imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                    contentDescription = label
                                )
                            },
                            label = { Text(label, maxLines = 1) },
                            modifier = Modifier.testTag(item.testTag)
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (useNavRail) {
                NavigationRail(
                    containerColor = MaterialTheme.colorScheme.surface
                ) {
                    navItems.forEach { item ->
                        val selected = currentDestination?.hasRoute(item.route::class) == true
                        val label = stringResource(item.labelRes)
                        NavigationRailItem(
                            selected = selected,
                            onClick = { navigateTopLevel(item.route) },
                            icon = {
                                Icon(
                                    imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                    contentDescription = label
                                )
                            },
                            label = { Text(label) },
                            modifier = Modifier.testTag(item.testTag)
                        )
                    }
                }
                HorizontalDivider(
                    modifier = Modifier.width(1.dp)
                )
            }

            NavHost(
                navController = navController,
                startDestination = SimulatorRoute,
                modifier = Modifier.weight(1f).fillMaxSize()
            ) {
                composable<SimulatorRoute> {
                    SimulatorScreen(
                        uiState = uiState,
                        viewModel = viewModel,
                        onNavigateToLogs = { navigateTopLevel(RequestLogRoute) },
                        onNavigateToCode = { navigateTopLevel(AndroidCodeRoute) }
                    )
                }
                composable<RequestLogRoute> {
                    RequestLogScreen(
                        logs = uiState.logs,
                        onClearLogs = { viewModel.clearLogs() }
                    )
                }
                composable<AndroidCodeRoute> {
                    AndroidCodeScreen(
                        appId = uiState.config.appId,
                        files = uiState.generatedFiles,
                        isExportingZip = uiState.isExportingZip,
                        onExportZipClick = triggerExportZip
                    )
                }
                composable<SdkGuideRoute> {
                    SdkGuideScreen()
                }
            }
        }
    }

    uiState.fullscreenAd?.let { activeAd ->
        FullscreenAdDialog(
            ad = activeAd,
            onRewardCompleted = { viewModel.onRewardCompleted() },
            onDismiss = { viewModel.closeFullscreenAd() }
        )
    }
}
// Remove:
// uiState.fullscreenAd?.let { activeAd -> ... }
