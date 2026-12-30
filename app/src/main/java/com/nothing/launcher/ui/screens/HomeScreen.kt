package com.nothing.launcher.ui.screens

import android.graphics.Rect
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.nothing.launcher.R
import com.nothing.launcher.data.AppInfo
import com.nothing.launcher.data.BatteryState
import com.nothing.launcher.data.HomeDropZone
import com.nothing.launcher.data.LauncherSettings
import com.nothing.launcher.data.SystemToggleState
import com.nothing.launcher.ui.components.AppIconItem
import com.nothing.launcher.ui.components.EnlargedFolderCard
import com.nothing.launcher.ui.components.ExpandedFolderOverlay
import com.nothing.launcher.ui.components.NothingCard
import com.nothing.launcher.ui.theme.LocalNothingColors
import com.nothing.launcher.ui.theme.NothingRed
import com.nothing.launcher.ui.theme.NothingTypography
import com.nothing.launcher.ui.widgets.BatteryWidget
import com.nothing.launcher.ui.widgets.DateWeatherWidget
import com.nothing.launcher.ui.widgets.NothingClockWidget
import com.nothing.launcher.ui.widgets.QuickSettingsWidget
import com.nothing.launcher.util.SystemActions
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt
import androidx.compose.ui.geometry.Rect as ComposeRect

private data class ActiveDrag(
    val app: AppInfo,
    val sourceZone: HomeDropZone,
    val sourceIndex: Int
)

private data class DropTarget(
    val zone: HomeDropZone,
    val index: Int = -1
)

@Composable
fun HomeScreen(
    settings: LauncherSettings,
    pinnedApps: List<AppInfo>,
    homeGridApps: List<AppInfo>,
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
    onDropApp: (pkg: String, sourceZone: HomeDropZone, targetZone: HomeDropZone, targetIndex: Int) -> Unit,
    onOpenSettings: () -> Unit,
    onLongPressApp: (AppInfo) -> Unit
) {
    val colors = LocalNothingColors.current
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    var showLockPrompt by remember { mutableStateOf(false) }

    // Drag-and-drop state
    var activeDrag by remember { mutableStateOf<ActiveDrag?>(null) }
    var dragFingerRoot by remember { mutableStateOf(Offset.Zero) }
    var hoveredTarget by remember { mutableStateOf<DropTarget?>(null) }
    val slotBounds = remember { mutableStateMapOf<DropTarget, ComposeRect>() }
    var folderBounds by remember { mutableStateOf<ComposeRect?>(null) }
    var removeZoneBounds by remember { mutableStateOf<ComposeRect?>(null) }

    val animDuration = if (settings.animationsEnabled) 200 else 0

    fun findDropTarget(pos: Offset): DropTarget? {
        removeZoneBounds?.let { if (it.contains(pos)) return DropTarget(HomeDropZone.REMOVE) }
        folderBounds?.let { if (it.contains(pos)) return DropTarget(HomeDropZone.FOLDER) }
        slotBounds.forEach { (target, rect) ->
            if (rect.contains(pos)) return target
        }
        return null
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            // Full-screen double-tap lock & long-press settings on empty area
            .pointerInput(settings.animationsEnabled) {
                detectTapGestures(
                    onDoubleTap = {
                        if (activeDrag == null) {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            if (!SystemActions.lockScreenOrPrompt(context)) {
                                showLockPrompt = true
                            }
                        }
                    },
                    onLongPress = {
                        if (activeDrag == null) {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onOpenSettings()
                        }
                    }
                )
            }
            // Full-screen vertical swipe gesture (works even starting over widgets/icons!)
            .pointerInput(settings.animationsEnabled, isFolderExpanded) {
                if (isFolderExpanded) return@pointerInput
                val touchSlop = viewConfiguration.touchSlop * 1.4f
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    var totalDx = 0f
                    var totalDy = 0f
                    var gestureClaimed = false
                    var pointerId = down.id

                    while (true) {
                        val event = awaitPointerEvent(pass = PointerEventPass.Initial)
                        val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                        if (!change.pressed) {
                            if (gestureClaimed) {
                                if (totalDy > 100f && drawerProgress.value <= 0.05f) {
                                    SystemActions.expandNotificationPanel(context)
                                    scope.launch { drawerProgress.snapTo(0f) }
                                } else {
                                    val open = drawerProgress.value > 0.22f || totalDy < -140f
                                    scope.launch {
                                        drawerProgress.animateTo(
                                            targetValue = if (open) 1f else 0f,
                                            animationSpec = tween(animDuration, easing = FastOutSlowInEasing)
                                        )
                                    }
                                }
                            }
                            break
                        }

                        // Yield to active icon drag-and-drop
                        if (activeDrag != null) break

                        val delta = change.positionChange()
                        totalDx += delta.x
                        totalDy += delta.y

                        if (!gestureClaimed && abs(totalDy) > touchSlop && abs(totalDy) > abs(totalDx) * 1.3f) {
                            gestureClaimed = true
                        }

                        if (gestureClaimed) {
                            change.consume()
                            if (totalDy < 0f) {
                                val progress = (-totalDy / 650f).coerceIn(0f, 1f)
                                scope.launch { drawerProgress.snapTo(progress) }
                            }
                        }
                    }
                }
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
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                // Top area switches cleanly into a Remove Drop Zone when dragging an icon
                Box(modifier = Modifier.fillMaxWidth()) {
                    NothingClockWidget(
                        clockStyle = settings.clockStyle,
                        animationsEnabled = settings.animationsEnabled,
                        onToggleClockStyle = onToggleClockStyle,
                        modifier = Modifier
                            .fillMaxWidth()
                            .graphicsLayer {
                                alpha = if (activeDrag != null) 0.15f else 1f
                            }
                    )

                    androidx.compose.animation.AnimatedVisibility(
                        visible = activeDrag != null,
                        enter = fadeIn(tween(150)),
                        exit = fadeOut(tween(150)),
                        modifier = Modifier.matchParentSize()
                    ) {
                        val isOverRemove = hoveredTarget?.zone == HomeDropZone.REMOVE
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .onGloballyPositioned { removeZoneBounds = it.boundsInRoot() }
                                .clip(RoundedCornerShape(26.dp))
                                .background(
                                    if (isOverRemove) NothingRed.copy(alpha = 0.2f)
                                    else colors.surface.copy(alpha = 0.92f)
                                )
                                .border(
                                    width = if (isOverRemove) 2.dp else 1.dp,
                                    color = if (isOverRemove) NothingRed else colors.border,
                                    shape = RoundedCornerShape(26.dp)
                                ),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_trash),
                                contentDescription = "Lepas dari Home",
                                tint = if (isOverRemove) NothingRed else colors.textPrimary,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "LEPAS DARI HOME",
                                style = NothingTypography.widgetMono,
                                color = if (isOverRemove) NothingRed else colors.textPrimary
                            )
                        }
                    }
                }

                // 2. Date & Weather + Dot-Matrix Battery Status
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(122.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    DateWeatherWidget(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )
                    BatteryWidget(
                        batteryState = batteryState,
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

                // 4. Enlarged 2x2 Folder + Draggable 2x2 Home App Grid (no bulky APPS/CONFIG buttons!)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(176.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    val isOverFolder = hoveredTarget?.zone == HomeDropZone.FOLDER
                    EnlargedFolderCard(
                        folderName = settings.folderName,
                        apps = folderApps,
                        colorFilter = colorFilter,
                        animationsEnabled = settings.animationsEnabled,
                        onLaunchApp = onLaunchApp,
                        onExpandFolder = { onFolderExpandedChange(true) },
                        modifier = Modifier
                            .weight(1.12f)
                            .fillMaxHeight()
                            .onGloballyPositioned { folderBounds = it.boundsInRoot() }
                            .then(
                                if (isOverFolder) {
                                    Modifier.border(2.dp, NothingRed, RoundedCornerShape(26.dp))
                                } else Modifier
                            )
                    )

                    NothingCard(
                        modifier = Modifier
                            .weight(0.88f)
                            .fillMaxHeight(),
                        shape = RoundedCornerShape(26.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(10.dp),
                            verticalArrangement = Arrangement.SpaceEvenly
                        ) {
                            for (row in 0..1) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceEvenly,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    for (col in 0..1) {
                                        val idx = row * 2 + col
                                        val app = homeGridApps.getOrNull(idx)
                                        val targetKey = DropTarget(HomeDropZone.HOME_GRID, idx)
                                        val isHovered = hoveredTarget == targetKey
                                        val isBeingDragged = activeDrag?.app?.packageName == app?.packageName &&
                                            activeDrag?.sourceZone == HomeDropZone.HOME_GRID

                                        DraggableHomeSlot(
                                            app = app,
                                            iconSize = 48.dp,
                                            showLabel = false,
                                            colorFilter = colorFilter,
                                            isHovered = isHovered,
                                            isBeingDragged = isBeingDragged,
                                            animationsEnabled = settings.animationsEnabled,
                                            onPositioned = { rect -> slotBounds[targetKey] = rect },
                                            onLaunch = onLaunchApp,
                                            onDragStart = { picked, startRoot ->
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                activeDrag = ActiveDrag(picked, HomeDropZone.HOME_GRID, idx)
                                                dragFingerRoot = startRoot
                                                hoveredTarget = findDropTarget(startRoot)
                                            },
                                            onDragMove = { rootPos ->
                                                dragFingerRoot = rootPos
                                                hoveredTarget = findDropTarget(rootPos)
                                            },
                                            onDragEnd = {
                                                val drag = activeDrag
                                                val target = hoveredTarget
                                                if (drag != null && target != null) {
                                                    onDropApp(
                                                        drag.app.packageName,
                                                        drag.sourceZone,
                                                        target.zone,
                                                        target.index
                                                    )
                                                }
                                                activeDrag = null
                                                hoveredTarget = null
                                            },
                                            onDragCancel = {
                                                activeDrag = null
                                                hoveredTarget = null
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Bottom Dock (4 or 5 draggable slots) + subtle gesture indicator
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
                    for (idx in 0 until dockCount) {
                        val app = pinnedApps.getOrNull(idx)
                        val targetKey = DropTarget(HomeDropZone.DOCK, idx)
                        val isHovered = hoveredTarget == targetKey
                        val isBeingDragged = activeDrag?.app?.packageName == app?.packageName &&
                            activeDrag?.sourceZone == HomeDropZone.DOCK

                        Box(
                            modifier = Modifier.weight(1f),
                            contentAlignment = Alignment.Center
                        ) {
                            DraggableHomeSlot(
                                app = app,
                                iconSize = if (dockCount == 5) 46.dp else 52.dp,
                                showLabel = settings.showAppLabels,
                                colorFilter = colorFilter,
                                isHovered = isHovered,
                                isBeingDragged = isBeingDragged,
                                animationsEnabled = settings.animationsEnabled,
                                onPositioned = { rect -> slotBounds[targetKey] = rect },
                                onLaunch = onLaunchApp,
                                onDragStart = { picked, startRoot ->
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    activeDrag = ActiveDrag(picked, HomeDropZone.DOCK, idx)
                                    dragFingerRoot = startRoot
                                    hoveredTarget = findDropTarget(startRoot)
                                },
                                onDragMove = { rootPos ->
                                    dragFingerRoot = rootPos
                                    hoveredTarget = findDropTarget(rootPos)
                                },
                                onDragEnd = {
                                    val drag = activeDrag
                                    val target = hoveredTarget
                                    if (drag != null && target != null) {
                                        onDropApp(
                                            drag.app.packageName,
                                            drag.sourceZone,
                                            target.zone,
                                            target.index
                                        )
                                    }
                                    activeDrag = null
                                    hoveredTarget = null
                                },
                                onDragCancel = {
                                    activeDrag = null
                                    hoveredTarget = null
                                }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))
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

        // Floating dragged icon following the finger via graphicsLayer (60fps, zero relayout)
        activeDrag?.let { drag ->
            Box(
                modifier = Modifier
                    .zIndex(100f)
                    .graphicsLayer {
                        translationX = dragFingerRoot.x - 32.dp.toPx()
                        translationY = dragFingerRoot.y - 32.dp.toPx()
                        scaleX = 1.15f
                        scaleY = 1.15f
                    }
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(colors.surface)
                    .border(2.dp, NothingRed, CircleShape)
                    .padding(10.dp),
                contentAlignment = Alignment.Center
            ) {
                if (drag.app.icon != null) {
                    Image(
                        bitmap = drag.app.icon,
                        contentDescription = drag.app.label,
                        colorFilter = colorFilter,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Text(
                        text = drag.app.firstLetter.toString(),
                        style = NothingTypography.widgetTitle,
                        color = colors.textPrimary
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

@Composable
private fun DraggableHomeSlot(
    app: AppInfo?,
    iconSize: Dp,
    showLabel: Boolean,
    colorFilter: ColorFilter?,
    isHovered: Boolean,
    isBeingDragged: Boolean,
    animationsEnabled: Boolean,
    onPositioned: (ComposeRect) -> Unit,
    onLaunch: (AppInfo, Rect?) -> Unit,
    onDragStart: (AppInfo, Offset) -> Unit,
    onDragMove: (Offset) -> Unit,
    onDragEnd: () -> Unit,
    onDragCancel: () -> Unit
) {
    val colors = LocalNothingColors.current
    var rootBounds by remember { mutableStateOf<ComposeRect?>(null) }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .onGloballyPositioned { coords ->
                val rect = coords.boundsInRoot()
                rootBounds = rect
                onPositioned(rect)
            }
            .graphicsLayer {
                alpha = if (isBeingDragged) 0.25f else 1f
            }
            .pointerInput(app?.packageName, animationsEnabled) {
                if (app == null) return@pointerInput
                detectDragGesturesAfterLongPress(
                    onDragStart = { localOffset ->
                        val origin = rootBounds?.topLeft ?: Offset.Zero
                        onDragStart(app, origin + localOffset)
                    },
                    onDrag = { change, _ ->
                        change.consume()
                        val origin = rootBounds?.topLeft ?: Offset.Zero
                        onDragMove(origin + change.position)
                    },
                    onDragEnd = { onDragEnd() },
                    onDragCancel = { onDragCancel() }
                )
            }
            .padding(vertical = 2.dp, horizontal = 2.dp)
    ) {
        if (app != null) {
            AppIconItem(
                app = app,
                iconSize = iconSize,
                showLabel = showLabel,
                colorFilter = colorFilter,
                animationsEnabled = animationsEnabled,
                onLaunch = onLaunch,
                modifier = if (isHovered) {
                    Modifier
                        .clip(RoundedCornerShape(18.dp))
                        .border(2.dp, NothingRed, RoundedCornerShape(18.dp))
                } else Modifier
            )
        } else {
            Box(
                modifier = Modifier
                    .size(iconSize)
                    .clip(CircleShape)
                    .background(colors.backgroundSecondary.copy(alpha = if (isHovered) 0.9f else 0.35f))
                    .border(
                        width = if (isHovered) 2.dp else 1.dp,
                        color = if (isHovered) NothingRed else colors.border.copy(alpha = 0.5f),
                        shape = CircleShape
                    )
            )
            if (showLabel) {
                Spacer(modifier = Modifier.height(18.dp))
            }
        }
    }
}
