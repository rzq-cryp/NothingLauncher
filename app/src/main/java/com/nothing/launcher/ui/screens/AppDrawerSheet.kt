package com.nothing.launcher.ui.screens

import android.graphics.Rect
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nothing.launcher.R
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
    drawerProgress: Animatable<Float, *>,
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
    val colors = LocalNothingColors.current
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    var activeLetter by remember { mutableStateOf<Char?>(null) }
    var scrollerHeightPx by remember { mutableIntStateOf(1) }

    val animDuration = if (animationsEnabled) 200 else 0

    // Nested scroll connection lets the user swipe down smoothly ANYWHERE on the list when at top
    val dismissConnection = remember(listState, animationsEnabled) {
        object : NestedScrollConnection {
            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                if (source == NestedScrollSource.Drag && available.y > 0f &&
                    listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset == 0
                ) {
                    val deltaProgress = available.y / 700f
                    val next = (drawerProgress.value - deltaProgress).coerceIn(0f, 1f)
                    scope.launch { drawerProgress.snapTo(next) }
                    return Offset(0f, available.y)
                }
                return Offset.Zero
            }

            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (source == NestedScrollSource.Drag && available.y < 0f && drawerProgress.value < 1f) {
                    val deltaProgress = available.y / 700f
                    val next = (drawerProgress.value - deltaProgress).coerceIn(0f, 1f)
                    scope.launch { drawerProgress.snapTo(next) }
                    return Offset(0f, available.y)
                }
                return Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (drawerProgress.value < 0.99f) {
                    val shouldClose = drawerProgress.value < 0.72f || available.y > 900f
                    drawerProgress.animateTo(
                        targetValue = if (shouldClose) 0f else 1f,
                        animationSpec = tween(animDuration, easing = FastOutSlowInEasing)
                    )
                    return available
                }
                return Velocity.Zero
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                if (drawerProgress.value < 0.99f) {
                    val shouldClose = drawerProgress.value < 0.72f || available.y > 900f
                    drawerProgress.animateTo(
                        targetValue = if (shouldClose) 0f else 1f,
                        animationSpec = tween(animDuration, easing = FastOutSlowInEasing)
                    )
                }
                return Velocity.Zero
            }
        }
    }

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
            .graphicsLayer {
                alpha = drawerProgress.value
            }
            .background(colors.drawerScrim)
            .nestedScroll(dismissConnection)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    translationY = (1f - drawerProgress.value) * size.height * 0.25f
                }
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
        ) {
            // Subtle drag handle pill at top to indicate swipe-down gesture
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .pointerInput(animationsEnabled) {
                        detectVerticalDragGestures(
                            onVerticalDrag = { change, dragAmount ->
                                change.consume()
                                val next = (drawerProgress.value - dragAmount / 700f).coerceIn(0f, 1f)
                                scope.launch { drawerProgress.snapTo(next) }
                            },
                            onDragEnd = {
                                if (drawerProgress.value < 0.78f) onClose()
                                else scope.launch {
                                    drawerProgress.animateTo(
                                        1f,
                                        tween(animDuration, easing = FastOutSlowInEasing)
                                    )
                                }
                            }
                        )
                    }
                    .padding(top = 8.dp, bottom = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .width(36.dp)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(colors.border)
                )
            }

            // Minimal header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp, bottom = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "APPS // ${apps.size}",
                    style = NothingTypography.drawerHeader,
                    color = colors.textPrimary
                )
                IconButton(onClick = onOpenSettings) {
                    Icon(
                        painter = painterResource(R.drawable.ic_settings),
                        contentDescription = "Pengaturan Launcher",
                        tint = colors.textPrimary,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            // Monochrome Search Bar
            NothingCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp),
                shape = RoundedCornerShape(23.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_search),
                        contentDescription = null,
                        tint = colors.textSecondary,
                        modifier = Modifier.size(19.dp)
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
                            painter = painterResource(R.drawable.ic_close),
                            contentDescription = "Hapus",
                            tint = colors.textSecondary,
                            modifier = Modifier
                                .size(19.dp)
                                .clickable { onSearchQueryChange("") }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // App list + Right A-Z Fast Scroller
            Box(modifier = Modifier.weight(1f)) {
                LazyColumn(
                    state = listState,
                    contentPadding = PaddingValues(bottom = 24.dp, end = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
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
                .size(42.dp)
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
