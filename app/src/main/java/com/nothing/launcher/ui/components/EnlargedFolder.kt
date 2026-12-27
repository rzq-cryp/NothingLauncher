package com.nothing.launcher.ui.components

import android.graphics.Rect
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nothing.launcher.data.AppInfo
import com.nothing.launcher.ui.theme.LocalNothingColors
import com.nothing.launcher.ui.theme.NothingRed
import com.nothing.launcher.ui.theme.NothingTypography

/**
 * Nothing OS 2x2 Enlarged Folder:
 * First 3 apps are directly tappable without opening the folder.
 * 4th slot either launches the 4th app (if <= 4) or shows "+N" dots to expand the full folder.
 */
@Composable
fun EnlargedFolderCard(
    folderName: String,
    apps: List<AppInfo>,
    colorFilter: ColorFilter?,
    animationsEnabled: Boolean,
    onLaunchApp: (AppInfo, Rect?) -> Unit,
    onExpandFolder: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalNothingColors.current

    NothingCard(
        modifier = modifier,
        shape = RoundedCornerShape(26.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onExpandFolder
                    ),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = folderName,
                    style = NothingTypography.widgetMonoSmall,
                    color = colors.textSecondary
                )
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(NothingRed)
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    FolderSlot(
                        app = apps.getOrNull(0),
                        colorFilter = colorFilter,
                        animationsEnabled = animationsEnabled,
                        onLaunchApp = onLaunchApp,
                        onEmptyClick = onExpandFolder
                    )
                    FolderSlot(
                        app = apps.getOrNull(1),
                        colorFilter = colorFilter,
                        animationsEnabled = animationsEnabled,
                        onLaunchApp = onLaunchApp,
                        onEmptyClick = onExpandFolder
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    FolderSlot(
                        app = apps.getOrNull(2),
                        colorFilter = colorFilter,
                        animationsEnabled = animationsEnabled,
                        onLaunchApp = onLaunchApp,
                        onEmptyClick = onExpandFolder
                    )

                    if (apps.size > 4) {
                        // Mini 2x2 dot-grid expand button
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(colors.backgroundSecondary)
                                .border(1.dp, colors.border, CircleShape)
                                .nothingPressScale(
                                    animationsEnabled = animationsEnabled,
                                    onClick = onExpandFolder
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "+${apps.size - 3}",
                                style = NothingTypography.widgetMonoSmall.copy(fontSize = 12.sp),
                                color = colors.textPrimary
                            )
                        }
                    } else {
                        FolderSlot(
                            app = apps.getOrNull(3),
                            colorFilter = colorFilter,
                            animationsEnabled = animationsEnabled,
                            onLaunchApp = onLaunchApp,
                            onEmptyClick = onExpandFolder
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FolderSlot(
    app: AppInfo?,
    colorFilter: ColorFilter?,
    animationsEnabled: Boolean,
    onLaunchApp: (AppInfo, Rect?) -> Unit,
    onEmptyClick: () -> Unit
) {
    val colors = LocalNothingColors.current
    if (app != null) {
        AppIconItem(
            app = app,
            iconSize = 48.dp,
            showLabel = false,
            colorFilter = colorFilter,
            animationsEnabled = animationsEnabled,
            onLaunch = onLaunchApp
        )
    } else {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(colors.backgroundSecondary.copy(alpha = 0.4f))
                .clickable(onClick = onEmptyClick)
        )
    }
}

@Composable
fun ExpandedFolderOverlay(
    visible: Boolean,
    folderName: String,
    apps: List<AppInfo>,
    colorFilter: ColorFilter?,
    showLabels: Boolean,
    animationsEnabled: Boolean,
    onDismiss: () -> Unit,
    onLaunchApp: (AppInfo, Rect?) -> Unit,
    onLongPressApp: (AppInfo) -> Unit
) {
    val colors = LocalNothingColors.current
    val duration = if (animationsEnabled) 220 else 0

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(duration, easing = FastOutSlowInEasing)),
        exit = fadeOut(tween(duration, easing = FastOutSlowInEasing))
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = if (colors.isDark) 0.72f else 0.45f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                ),
            contentAlignment = Alignment.Center
        ) {
            AnimatedVisibility(
                visible = visible,
                enter = scaleIn(
                    initialScale = 0.86f,
                    animationSpec = tween(duration, easing = FastOutSlowInEasing)
                ) + fadeIn(tween(duration)),
                exit = scaleOut(
                    targetScale = 0.90f,
                    animationSpec = tween(duration, easing = FastOutSlowInEasing)
                ) + fadeOut(tween(duration))
            ) {
                NothingCard(
                    modifier = Modifier
                        .fillMaxWidth(0.86f)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {}
                        ),
                    shape = RoundedCornerShape(30.dp)
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = folderName,
                                style = NothingTypography.drawerHeader,
                                color = colors.textPrimary
                            )
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(NothingRed)
                            )
                        }
                        Spacer(modifier = Modifier.height(16.dp))

                        if (apps.isEmpty()) {
                            Text(
                                text = "Tekan lama ikon aplikasi di App Drawer untuk menambahkannya ke folder ini.",
                                style = NothingTypography.widgetMonoSmall,
                                color = colors.textSecondary
                            )
                        } else {
                            LazyVerticalGrid(
                                columns = GridCells.Fixed(3),
                                contentPadding = PaddingValues(vertical = 4.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.height(260.dp)
                            ) {
                                items(apps, key = { it.packageName }) { app ->
                                    AppIconItem(
                                        app = app,
                                        iconSize = 52.dp,
                                        showLabel = showLabels,
                                        colorFilter = colorFilter,
                                        animationsEnabled = animationsEnabled,
                                        onLaunch = { a, rect ->
                                            onDismiss()
                                            onLaunchApp(a, rect)
                                        },
                                        onLongPress = onLongPressApp
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
