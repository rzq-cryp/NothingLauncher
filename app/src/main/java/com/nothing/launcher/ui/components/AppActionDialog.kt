package com.nothing.launcher.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nothing.launcher.data.AppInfo
import com.nothing.launcher.ui.theme.LocalNothingColors
import com.nothing.launcher.ui.theme.NothingRed
import com.nothing.launcher.ui.theme.NothingTypography

@Composable
fun AppActionDialog(
    app: AppInfo,
    isPinned: Boolean,
    isOnHomeGrid: Boolean,
    isInFolder: Boolean,
    isHidden: Boolean,
    animationsEnabled: Boolean,
    onOpenInfo: () -> Unit,
    onTogglePin: () -> Unit,
    onToggleHomeGrid: () -> Unit,
    onToggleFolder: () -> Unit,
    onToggleHide: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalNothingColors.current

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.65f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            ),
        contentAlignment = Alignment.Center
    ) {
        NothingCard(
            modifier = Modifier
                .fillMaxWidth(0.82f)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                ),
            shape = RoundedCornerShape(26.dp)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = app.label.uppercase(),
                    style = NothingTypography.widgetTitle,
                    color = colors.textPrimary
                )
                Text(
                    text = app.packageName,
                    style = NothingTypography.widgetMonoSmall,
                    color = colors.textSecondary
                )
                Spacer(modifier = Modifier.height(4.dp))

                ActionRow(
                    label = if (isOnHomeGrid) "Lepas dari Grid Home" else "Tambah ke Grid Home",
                    animationsEnabled = animationsEnabled,
                    onClick = {
                        onToggleHomeGrid()
                        onDismiss()
                    }
                )
                ActionRow(
                    label = if (isPinned) "Lepas dari Dock" else "Sematkan ke Dock",
                    animationsEnabled = animationsEnabled,
                    onClick = {
                        onTogglePin()
                        onDismiss()
                    }
                )
                ActionRow(
                    label = if (isInFolder) "Hapus dari Folder" else "Tambah ke Folder",
                    animationsEnabled = animationsEnabled,
                    onClick = {
                        onToggleFolder()
                        onDismiss()
                    }
                )
                ActionRow(
                    label = "Info Aplikasi",
                    animationsEnabled = animationsEnabled,
                    onClick = {
                        onOpenInfo()
                        onDismiss()
                    }
                )
                ActionRow(
                    label = if (isHidden) "Tampilkan Aplikasi" else "Sembunyikan dari Drawer",
                    isDestructive = !isHidden,
                    animationsEnabled = animationsEnabled,
                    onClick = {
                        onToggleHide()
                        onDismiss()
                    }
                )
            }
        }
    }
}

@Composable
private fun ActionRow(
    label: String,
    isDestructive: Boolean = false,
    animationsEnabled: Boolean,
    onClick: () -> Unit
) {
    val colors = LocalNothingColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(colors.backgroundSecondary)
            .border(1.dp, colors.border, RoundedCornerShape(14.dp))
            .nothingPressScale(animationsEnabled = animationsEnabled, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = NothingTypography.appLabel.copy(fontSize = 14.sp),
            color = if (isDestructive) NothingRed else colors.textPrimary
        )
    }
}
