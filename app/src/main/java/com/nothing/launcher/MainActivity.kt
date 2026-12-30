package com.nothing.launcher

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nothing.launcher.data.AppInfo
import com.nothing.launcher.data.ClockStyle
import com.nothing.launcher.ui.components.AppActionDialog
import com.nothing.launcher.ui.screens.AppDrawerSheet
import com.nothing.launcher.ui.screens.HomeScreen
import com.nothing.launcher.ui.screens.SettingsScreen
import com.nothing.launcher.ui.theme.LocalNothingColors
import com.nothing.launcher.ui.theme.NothingLauncherTheme
import com.nothing.launcher.ui.theme.rememberMonochromeColorFilter
import com.nothing.launcher.util.SystemActions
import com.nothing.launcher.viewmodel.LauncherViewModel
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private val viewModel: LauncherViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val settings by viewModel.settings.collectAsStateWithLifecycle()
            val allApps by viewModel.allApps.collectAsStateWithLifecycle()
            val drawerApps by viewModel.drawerApps.collectAsStateWithLifecycle()
            val pinnedApps by viewModel.pinnedApps.collectAsStateWithLifecycle()
            val homeGridApps by viewModel.homeGridApps.collectAsStateWithLifecycle()
            val folderApps by viewModel.folderApps.collectAsStateWithLifecycle()
            val batteryState by viewModel.batteryState.collectAsStateWithLifecycle()
            val toggleState by viewModel.toggleState.collectAsStateWithLifecycle()
            val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()

            NothingLauncherTheme(
                themeMode = settings.themeMode,
                animationsEnabled = settings.animationsEnabled
            ) {
                val colors = LocalNothingColors.current
                val colorFilter = rememberMonochromeColorFilter(
                    isDark = colors.isDark,
                    enabled = settings.monochromeIcons
                )

                LaunchedEffect(colors.isDark) {
                    val controller = WindowCompat.getInsetsController(window, window.decorView)
                    controller.isAppearanceLightStatusBars = !colors.isDark
                    controller.isAppearanceLightNavigationBars = !colors.isDark
                }

                val scope = rememberCoroutineScope()
                val drawerProgress = remember { Animatable(0f) }
                // Only recompose root when crossing visibility threshold — zero frame drops!
                val isDrawerVisible by remember { derivedStateOf { drawerProgress.value > 0.01f } }
                var isFolderExpanded by remember { mutableStateOf(false) }
                var showSettings by remember { mutableStateOf(false) }
                var selectedAppForMenu by remember { mutableStateOf<AppInfo?>(null) }

                val animDuration = if (settings.animationsEnabled) 200 else 0

                BackHandler(enabled = true) {
                    when {
                        selectedAppForMenu != null -> selectedAppForMenu = null
                        showSettings -> showSettings = false
                        isFolderExpanded -> isFolderExpanded = false
                        drawerProgress.value > 0.05f -> {
                            scope.launch {
                                drawerProgress.animateTo(
                                    0f,
                                    tween(animDuration, easing = FastOutSlowInEasing)
                                )
                            }
                        }
                    }
                }

                Box(modifier = Modifier.fillMaxSize()) {
                    HomeScreen(
                        settings = settings,
                        pinnedApps = pinnedApps,
                        homeGridApps = homeGridApps,
                        folderApps = folderApps,
                        batteryState = batteryState,
                        toggleState = toggleState,
                        colorFilter = colorFilter,
                        drawerProgress = drawerProgress,
                        isFolderExpanded = isFolderExpanded,
                        onFolderExpandedChange = { isFolderExpanded = it },
                        onToggleClockStyle = {
                            val next = if (settings.clockStyle == ClockStyle.DIGITAL_DOT) {
                                ClockStyle.ANALOG_MINIMAL
                            } else {
                                ClockStyle.DIGITAL_DOT
                            }
                            viewModel.setClockStyle(next)
                        },
                        onWifiClick = { SystemActions.toggleWifi(this@MainActivity) },
                        onBluetoothClick = { SystemActions.openBluetoothSettings(this@MainActivity) },
                        onFlashlightClick = { viewModel.onToggleFlashlight() },
                        onMobileDataClick = { SystemActions.openMobileDataPanel(this@MainActivity) },
                        onLaunchApp = { app, bounds ->
                            SystemActions.launchApp(
                                context = this@MainActivity,
                                app = app,
                                sourceBounds = bounds,
                                animationsEnabled = settings.animationsEnabled
                            )
                        },
                        onDropApp = viewModel::handleDrop,
                        onLongPressApp = { app -> selectedAppForMenu = app },
                        onOpenSettings = { showSettings = true }
                    )

                    if (isDrawerVisible) {
                        AppDrawerSheet(
                            drawerProgress = drawerProgress,
                            apps = drawerApps,
                            searchQuery = searchQuery,
                            colorFilter = colorFilter,
                            animationsEnabled = settings.animationsEnabled,
                            onSearchQueryChange = viewModel::onSearchQueryChanged,
                            onLaunchApp = { app, bounds ->
                                SystemActions.launchApp(
                                    context = this@MainActivity,
                                    app = app,
                                    sourceBounds = bounds,
                                    animationsEnabled = settings.animationsEnabled
                                )
                            },
                            onLongPressApp = { app -> selectedAppForMenu = app },
                            onOpenSettings = { showSettings = true },
                            onClose = {
                                scope.launch {
                                    drawerProgress.animateTo(
                                        0f,
                                        tween(animDuration, easing = FastOutSlowInEasing)
                                    )
                                }
                            }
                        )
                    }

                    AnimatedVisibility(
                        visible = showSettings,
                        enter = slideInVertically(
                            initialOffsetY = { it / 6 },
                            animationSpec = tween(animDuration, easing = FastOutSlowInEasing)
                        ) + fadeIn(tween(animDuration)),
                        exit = slideOutVertically(
                            targetOffsetY = { it / 6 },
                            animationSpec = tween(animDuration, easing = FastOutSlowInEasing)
                        ) + fadeOut(tween(animDuration))
                    ) {
                        SettingsScreen(
                            settings = settings,
                            allApps = allApps,
                            onBack = { showSettings = false },
                            onSelectTheme = viewModel::setThemeMode,
                            onSelectGridSize = viewModel::setGridSize,
                            onSelectClockStyle = viewModel::setClockStyle,
                            onToggleShowLabels = viewModel::setShowAppLabels,
                            onToggleMonochrome = viewModel::setMonochromeIcons,
                            onToggleAnimations = viewModel::setAnimationsEnabled,
                            onUnhideApp = viewModel::toggleHiddenPackage
                        )
                    }

                    selectedAppForMenu?.let { app ->
                        AppActionDialog(
                            app = app,
                            isPinned = pinnedApps.any { it.packageName == app.packageName },
                            isOnHomeGrid = homeGridApps.any { it.packageName == app.packageName },
                            isInFolder = folderApps.any { it.packageName == app.packageName },
                            isHidden = app.packageName in settings.hiddenPackages,
                            animationsEnabled = settings.animationsEnabled,
                            onOpenInfo = { SystemActions.openAppInfo(this@MainActivity, app.packageName) },
                            onTogglePin = { viewModel.togglePinToDock(app.packageName) },
                            onToggleHomeGrid = { viewModel.toggleAppOnHomeGrid(app.packageName) },
                            onToggleFolder = { viewModel.toggleAppInFolder(app.packageName) },
                            onToggleHide = { viewModel.toggleHiddenPackage(app.packageName) },
                            onDismiss = { selectedAppForMenu = null }
                        )
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshSystemToggles()
    }
}
