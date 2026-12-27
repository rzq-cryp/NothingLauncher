package com.nothing.launcher.ui.screens

import android.graphics.Rect
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nothing.launcher.data.AppInfo
import com.nothing.launcher.ui.components.NothingCard
import com.nothing.launcher.ui.components.nothingPressScale
import com.nothing.launcher.ui.theme.CleanSansFontFamily
import com.nothing.launcher.ui.theme.LocalNothingColors
import com.nothing.launcher.ui.theme.NothingRed
import com.nothing.launcher.ui.theme.NothingTypography
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private val ALPHABET = listOf('#') + ('A'..'Z').toList()

@Composable
fun AppDrawerSheet(
    progress: Float,
    apps: List<AppInfo>,
    searchQuery: String,
    colorFilter: ColorFilter?,
    animationsEnabled: Boolean,
    onSearchQueryChange: (String) -> Unit,
    onLaunchApp: (AppInfo, Rect?) -> Unit,
    onLongPressApp: (AppInfo) -> Unit,
    onOpenSettings: () -> Unit,
    onClose: () -> Unit
) {
    if (progress <= 0.01f) return

    val colors = LocalNothingColors.current
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    var activeLetter by remember { mutableStateOf<Char?>(null) }
    var scrollerHeightPx by remember { mutableIntStateOf(1) }

    val letterIndexMap = remember(apps) {
        val map = mutableMapOf<Char, Int>()
        apps.forEachIndexed { idx, app ->
            val letter = app.firstLetter
            if (!map.containsKey(letter)) {
                map[letter] = idx
            }
        }
        map
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer { alpha = progress }
            .background(colors.drawerScrim)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    translationY = (1f - progress) * 260f
                }
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
        ) {
            // Top bar: Close & Settings
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp, bottom = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "APPS // ${apps.size}",
                    style = NothingTypography.drawerHeader,
                    color = colors.textPrimary
                )
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    IconButton(onClick = onOpenSettings) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = "Pengaturan Launcher",
                            tint = colors.textPrimary
                        )
                    }
                    IconButton(onClick = onClose) {
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowDown,
                            contentDescription = "Tutup App Drawer",
                            tint = colors.textPrimary
                        )
                    }
                }
            }

            // Monochrome Search Bar
            NothingCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = RoundedCornerShape(24.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = colors.textSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Box(modifier = Modifier.weight(1f)) {
                        if (searchQuery.isEmpty()) {
                            Text(
                                text = "Cari aplikasi...",
                                style = NothingTypography.widgetMono,
                                color = colors.textSecondary
                            )
                        }
                        BasicTextField(
                            value = searchQuery,
                            onValueChange = onSearchQueryChange,
                            singleLine = true,
                            textStyle = TextStyle(
                                fontFamily = CleanSansFontFamily,
                                fontSize = 15.sp,
                                color = colors.textPrimary
                            ),
                            cursorBrush = SolidColor(NothingRed),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    if (searchQuery.isNotEmpty()) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Hapus",
                            tint = colors.textSecondary,
                            modifier = Modifier
                                .size(20.dp)
                                .clickable { onSearchQueryChange("") }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // App list + Right A-Z Fast Scroller
            Box(modifier = Modifier.weight(1f)) {
                LazyColumn(
                    state = listState,
                    contentPadding = PaddingValues(bottom = 24.dp, end = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(
                        items = apps,
                        key = { "${it.packageName}/${it.activityName}" },
                        contentType = { "app_row" }
                    ) { app ->
                        DrawerAppRow(
                            app = app,
                            colorFilter = colorFilter,
                            animationsEnabled = animationsEnabled,
                            onLaunch = onLaunchApp,
                            onLongPress = onLongPressApp
                        )
                    }
                }

                // A-Z Fast Scroller
                Column(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .fillMaxHeight(0.92f)
                        .width(24.dp)
                        .onSizeChanged { scrollerHeightPx = it.height.coerceAtLeast(1) }
                        .pointerInput(apps) {
                            detectVerticalDragGestures(
                                onDragStart = { offset ->
                                    val idx = ((offset.y / scrollerHeightPx) * ALPHABET.size)
                                        .toInt()
                                        .coerceIn(0, ALPHABET.lastIndex)
                                    val ch = ALPHABET[idx]
                                    if (activeLetter != ch) {
                                        activeLetter = ch
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        letterIndexMap[ch]?.let { targetIdx ->
                                            scope.launch { listState.scrollToItem(targetIdx) }
                                        }
                                    }
                                },
                                onVerticalDrag = { change, _ ->
                                    change.consume()
                                    val idx = ((change.position.y / scrollerHeightPx) * ALPHABET.size)
                                        .toInt()
                                        .coerceIn(0, ALPHABET.lastIndex)
                                    val ch = ALPHABET[idx]
                                    if (activeLetter != ch) {
                                        activeLetter = ch
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        letterIndexMap[ch]?.let { targetIdx ->
                                            scope.launch { listState.scrollToItem(targetIdx) }
                                        }
                                    }
                                },
                                onDragEnd = { activeLetter = null },
                                onDragCancel = { activeLetter = null }
                            )
                        },
                    verticalArrangement = Arrangement.SpaceBetween,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    ALPHABET.forEach { ch ->
                        val isSelected = activeLetter == ch
                        val hasApps = letterIndexMap.containsKey(ch)
                        Text(
                            text = ch.toString(),
                            style = NothingTypography.widgetMonoSmall.copy(fontSize = 10.sp),
                            color = when {
                                isSelected -> NothingRed
                                hasApps -> colors.textPrimary
                                else -> colors.textSecondary.copy(alpha = 0.4f)
                            },
                            modifier = Modifier.clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) {
                                letterIndexMap[ch]?.let { targetIdx ->
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    scope.launch { listState.scrollToItem(targetIdx) }
                                }
                            }
                        )
                    }
                }

                // Floating Dot-Matrix Letter Preview during scrub
                activeLetter?.let { letter ->
                    NothingCard(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .size(84.dp),
                        shape = RoundedCornerShape(24.dp)
                    ) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = letter.toString(),
                                style = NothingTypography.clockLarge.copy(fontSize = 52.sp),
                                color = NothingRed
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DrawerAppRow(
    app: AppInfo,
    colorFilter: ColorFilter?,
    animationsEnabled: Boolean,
    onLaunch: (AppInfo, Rect?) -> Unit,
    onLongPress: (AppInfo) -> Unit
) {
    val colors = LocalNothingColors.current
    var bounds by remember { mutableStateOf<Rect?>(null) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .onGloballyPositioned { coords ->
                val rect = coords.boundsInWindow()
                bounds = Rect(
                    rect.left.roundToInt(),
                    rect.top.roundToInt(),
                    rect.right.roundToInt(),
                    rect.bottom.roundToInt()
                )
            }
            .nothingPressScale(
                animationsEnabled = animationsEnabled,
                pressedScale = 0.97f,
                onClick = { onLaunch(app, bounds) },
                onLongClick = { onLongPress(app) }
            )
            .padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(colors.surface)
                .border(1.dp, colors.border, CircleShape)
                .padding(6.dp),
            contentAlignment = Alignment.Center
        ) {
            if (app.icon != null) {
                Image(
                    bitmap = app.icon,
                    contentDescription = app.label,
                    colorFilter = colorFilter,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Text(
                    text = app.firstLetter.toString(),
                    style = NothingTypography.widgetTitle,
                    color = colors.textPrimary
                )
            }
        }
        Spacer(modifier = Modifier.width(14.dp))
        Text(
            text = app.label,
            style = NothingTypography.appLabel.copy(fontSize = 15.sp),
            color = colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
