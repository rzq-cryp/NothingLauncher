package com.nothing.launcher.ui.screens

import android.graphics.Rect
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nothing.launcher.data.AppInfo
import com.nothing.launcher.data.BatteryState
import com.nothing.launcher.data.ClockStyle
import com.nothing.launcher.data.LauncherSettings
import com.nothing.launcher.data.SystemToggleState
import com.nothing.launcher.ui.components.AppIconItem
import com.nothing.launcher.ui.components.EnlargedFolderCard
import com.nothing.launcher.ui.components.ExpandedFolderOverlay
import com.nothing.launcher.ui.components.NothingCard
import com.nothing.launcher.ui.components.nothingPressScale
import com.nothing.launcher.ui.theme.LocalNothingColors
import com.nothing.launcher.ui.theme.NothingRed
import com.nothing.launcher.ui.theme.NothingTypography
import com.nothing.launcher.ui.widgets.BatteryWidget
import com.nothing.launcher.ui.widgets.DateWeatherWidget
import com.nothing.launcher.ui.widgets.NothingClockWidget
import com.nothing.launcher.ui.widgets.QuickSettingsWidget
import com.nothing.launcher.util.SystemActions
import kotlinx.coroutines.launch

@Composable
fun HomeScreen(
    settings: LauncherSettings,
    pinnedApps: List<AppInfo>,
    folderApps: List<AppInfo>,
    batteryState: BatteryState,
    toggleState: SystemToggleState,
    colorFilter: ColorFilter?,
    drawerProgress: Animatable<Float, *>,
    isFolderExpanded: Boolean,
    onFolderExpandedChange: (Boolean) -> Unit,
    onToggleClockStyle: () -> Unit,
    onWifiClick: () -> Unit,
    onBluetoothClick: () -> Unit,
    onFlashlightClick: () -> Unit,
    onMobileDataClick: () -> Unit,
    onLaunchApp: (AppInfo, Rect?) -> Unit,
    onLongPressApp: (AppInfo) -> Unit,
    onOpenSettings: () -> Unit
) {
    val colors = LocalNothingColors.current
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    var showLockPrompt by remember { mutableStateOf(false) }
    var totalDragY by remember { mutableFloatStateOf(0f) }

    val animDuration = if (settings.animationsEnabled) 240 else 0

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .pointerInput(settings.animationsEnabled) {
                detectTapGestures(
                    onDoubleTap = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        val locked = SystemActions.lockScreenOrPrompt(context)
                        if (!locked) {
                            showLockPrompt = true
                        }
                    },
                    onLongPress = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onOpenSettings()
                    }
                )
            }
            .pointerInput(settings.animationsEnabled) {
                detectVerticalDragGestures(
                    onDragStart = { totalDragY = 0f },
                    onVerticalDrag = { change, dragAmount ->
                        change.consume()
                        totalDragY += dragAmount
                        if (totalDragY < 0f) {
                            // Swiping UP -> drive App Drawer interactively
                            val progress = (-totalDragY / 600f).coerceIn(0f, 1f)
                            scope.launch { drawerProgress.snapTo(progress) }
                        }
                    },
                    onDragEnd = {
                        if (totalDragY > 110f && drawerProgress.value <= 0.05f) {
                            // Swiped DOWN on empty home -> Expand notification panel
                            SystemActions.expandNotificationPanel(context)
                            scope.launch { drawerProgress.snapTo(0f) }
                        } else {
                            val target = if (drawerProgress.value > 0.25f || totalDragY < -140f) 1f else 0f
                            scope.launch {
                                drawerProgress.animateTo(
                                    targetValue = target,
                                    animationSpec = tween(animDuration, easing = FastOutSlowInEasing)
                                )
                            }
                        }
                        totalDragY = 0f
                    },
                    onDragCancel = {
                        scope.launch {
                            drawerProgress.animateTo(
                                0f,
                                animationSpec = tween(animDuration, easing = FastOutSlowInEasing)
                            )
                        }
                        totalDragY = 0f
                    }
                )
            }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top & Middle Widgets optimized for 20:9 Redmi Note 9 Pro
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                // 1. Digital Dot-Matrix / Analog Minimal Clock
                NothingClockWidget(
                    clockStyle = settings.clockStyle,
                    animationsEnabled = settings.animationsEnabled,
                    onToggleClockStyle = onToggleClockStyle,
                    modifier = Modifier.fillMaxWidth()
                )

                // 2. Date & Weather + Dot-Matrix Battery Status
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(126.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    DateWeatherWidget(
                        animationsEnabled = settings.animationsEnabled,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )
                    BatteryWidget(
                        batteryState = batteryState,
                        animationsEnabled = settings.animationsEnabled,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )
                }

                // 3. Circular Quick Settings Toggles
                QuickSettingsWidget(
                    toggleState = toggleState,
                    animationsEnabled = settings.animationsEnabled,
                    onWifiClick = onWifiClick,
                    onBluetoothClick = onBluetoothClick,
                    onFlashlightClick = onFlashlightClick,
                    onMobileDataClick = onMobileDataClick,
                    modifier = Modifier.fillMaxWidth()
                )

                // 4. Enlarged 2x2 Folder + Launcher Controls Card
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(170.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    EnlargedFolderCard(
                        folderName = settings.folderName,
                        apps = folderApps,
                        colorFilter = colorFilter,
                        animationsEnabled = settings.animationsEnabled,
                        onLaunchApp = onLaunchApp,
                        onExpandFolder = { onFolderExpandedChange(true) },
                        modifier = Modifier
                            .weight(1.3f)
                            .fillMaxHeight()
                    )

                    Column(
                        modifier = Modifier
                            .weight(0.7f)
                            .fillMaxHeight(),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        NothingCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .nothingPressScale(settings.animationsEnabled) {
                                    scope.launch {
                                        drawerProgress.animateTo(
                                            1f,
                                            tween(animDuration, easing = FastOutSlowInEasing)
                                        )
                                    }
                                },
                            shape = RoundedCornerShape(24.dp)
                        ) {
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                verticalArrangement = Arrangement.Center,
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Apps,
                                    contentDescription = "App Drawer",
                                    tint = colors.textPrimary,
                                    modifier = Modifier.size(24.dp)
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "APPS",
                                    style = NothingTypography.widgetMonoSmall.copy(fontSize = 10.sp),
                                    color = colors.textSecondary
                                )
                            }
                        }

                        NothingCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .nothingPressScale(settings.animationsEnabled) {
                                    onOpenSettings()
                                },
                            shape = RoundedCornerShape(24.dp)
                        ) {
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                verticalArrangement = Arrangement.Center,
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Settings,
                                    contentDescription = "Pengaturan",
                                    tint = colors.textPrimary,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "CONFIG",
                                    style = NothingTypography.widgetMonoSmall.copy(fontSize = 10.sp),
                                    color = colors.textSecondary
                                )
                            }
                        }
                    }
                }
            }

            // Bottom Dock (4 or 5 columns based on GridSize) + Swipe-Up Indicator
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val dockCount = settings.gridSize.columns
                    pinnedApps.take(dockCount).forEach { app ->
                        AppIconItem(
                            app = app,
                            iconSize = if (dockCount == 5) 46.dp else 52.dp,
                            showLabel = settings.showAppLabels,
                            colorFilter = colorFilter,
                            animationsEnabled = settings.animationsEnabled,
                            onLaunch = onLaunchApp,
                            onLongPress = onLongPressApp,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))
                // Subtle Nothing red/neutral swipe-up pill
                Row(
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(bottom = 4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .width(24.dp)
                            .height(3.dp)
                            .clip(CircleShape)
                            .background(colors.border)
                    )
                    Box(
                        modifier = Modifier
                            .size(4.dp)
                            .clip(CircleShape)
                            .background(NothingRed)
                    )
                    Box(
                        modifier = Modifier
                            .width(24.dp)
                            .height(3.dp)
                            .clip(CircleShape)
                            .background(colors.border)
                    )
                }
            }
        }

        // Expanded Folder Overlay
        ExpandedFolderOverlay(
            visible = isFolderExpanded,
            folderName = settings.folderName,
            apps = folderApps,
            colorFilter = colorFilter,
            showLabels = settings.showAppLabels,
            animationsEnabled = settings.animationsEnabled,
            onDismiss = { onFolderExpandedChange(false) },
            onLaunchApp = onLaunchApp,
            onLongPressApp = onLongPressApp
        )
    }

    if (showLockPrompt) {
        AlertDialog(
            onDismissRequest = { showLockPrompt = false },
            containerColor = colors.surface,
            titleContentColor = colors.textPrimary,
            textContentColor = colors.textSecondary,
            title = {
                Text(
                    text = "AKTIFKAN DOUBLE-TAP LOCK",
                    style = NothingTypography.widgetTitle
                )
            },
            text = {
                Text(
                    text = "Untuk mengunci layar dengan ketuk dua kali di area kosong, aktifkan layanan aksesibilitas 'Nothing Launcher Double-Tap Lock' di Pengaturan Aksesibilitas.",
                    style = NothingTypography.appLabel.copy(fontSize = 14.sp)
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showLockPrompt = false
                        SystemActions.openAccessibilitySettings(context)
                    }
                ) {
                    Text("BUKA PENGATURAN", color = NothingRed)
                }
            },
            dismissButton = {
                TextButton(onClick = { showLockPrompt = false }) {
                    Text("NANTI", color = colors.textSecondary)
                }
            }
        )
    }
}
