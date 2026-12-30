package com.nothing.launcher.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nothing.launcher.R
import com.nothing.launcher.data.AppInfo
import com.nothing.launcher.data.ClockStyle
import com.nothing.launcher.data.GridSize
import com.nothing.launcher.data.LauncherSettings
import com.nothing.launcher.data.ThemeMode
import com.nothing.launcher.service.LockAccessibilityService
import com.nothing.launcher.ui.components.NothingCard
import com.nothing.launcher.ui.components.nothingPressScale
import com.nothing.launcher.ui.theme.LocalNothingColors
import com.nothing.launcher.ui.theme.NothingRed
import com.nothing.launcher.ui.theme.NothingTypography
import com.nothing.launcher.util.SystemActions

@Composable
fun SettingsScreen(
    settings: LauncherSettings,
    allApps: List<AppInfo>,
    onBack: () -> Unit,
    onSelectTheme: (ThemeMode) -> Unit,
    onSelectGridSize: (GridSize) -> Unit,
    onSelectClockStyle: (ClockStyle) -> Unit,
    onToggleShowLabels: (Boolean) -> Unit,
    onToggleMonochrome: (Boolean) -> Unit,
    onToggleAnimations: (Boolean) -> Unit,
    onUnhideApp: (String) -> Unit
) {
    val colors = LocalNothingColors.current
    val context = LocalContext.current
    val hiddenApps = allApps.filter { it.packageName in settings.hiddenPackages }
    val accessibilityActive = LockAccessibilityService.isRunning()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    painter = painterResource(R.drawable.ic_arrow_back),
                    contentDescription = "Kembali",
                    tint = colors.textPrimary,
                    modifier = Modifier.size(22.dp)
                )
            }
            Text(
                text = "PENGATURAN",
                style = NothingTypography.settingsTitle,
                color = colors.textPrimary
            )
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Theme Mode Section
            SettingsSectionTitle("TEMA & TAMPILAN")
            NothingCard(shape = RoundedCornerShape(22.dp)) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "MODE TEMA",
                        style = NothingTypography.widgetMonoSmall,
                        color = colors.textSecondary
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ThemeMode.entries.forEach { mode ->
                            val selected = settings.themeMode == mode
                            SelectableChip(
                                label = mode.label,
                                selected = selected,
                                animationsEnabled = settings.animationsEnabled,
                                onClick = { onSelectTheme(mode) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "UKURAN GRID HOME",
                        style = NothingTypography.widgetMonoSmall,
                        color = colors.textSecondary
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        GridSize.entries.forEach { size ->
                            SelectableChip(
                                label = size.label,
                                selected = settings.gridSize == size,
                                animationsEnabled = settings.animationsEnabled,
                                onClick = { onSelectGridSize(size) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "GAYA JAM WIDGET",
                        style = NothingTypography.widgetMonoSmall,
                        color = colors.textSecondary
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ClockStyle.entries.forEach { style ->
                            SelectableChip(
                                label = if (style == ClockStyle.DIGITAL_DOT) "Digital Dot" else "Analog",
                                selected = settings.clockStyle == style,
                                animationsEnabled = settings.animationsEnabled,
                                onClick = { onSelectClockStyle(style) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // Toggles Section
            SettingsSectionTitle("IKON & PERFORMA (60HZ)")
            NothingCard(shape = RoundedCornerShape(22.dp)) {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                    SettingsSwitchRow(
                        title = "Tampilkan Label Aplikasi",
                        subtitle = "Teks nama aplikasi di bawah ikon",
                        checked = settings.showAppLabels,
                        onCheckedChange = onToggleShowLabels
                    )
                    SettingsSwitchRow(
                        title = "Filter Ikon Monokrom",
                        subtitle = "Ubah ikon menjadi grayscale ala Nothing OS",
                        checked = settings.monochromeIcons,
                        onCheckedChange = onToggleMonochrome
                    )
                    SettingsSwitchRow(
                        title = "Animasi Ekstra",
                        subtitle = "Matikan untuk mode hemat daya & baterai",
                        checked = settings.animationsEnabled,
                        onCheckedChange = onToggleAnimations
                    )
                }
            }

            // System & Gestures
            SettingsSectionTitle("SISTEM & GESTUR")
            NothingCard(shape = RoundedCornerShape(22.dp)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(colors.backgroundSecondary)
                            .border(1.dp, colors.border, RoundedCornerShape(14.dp))
                            .nothingPressScale(settings.animationsEnabled) {
                                SystemActions.openDefaultLauncherSettings(context)
                            }
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Launcher Bawaan (MIUI)",
                                style = NothingTypography.appLabel.copy(fontSize = 14.sp),
                                color = colors.textPrimary
                            )
                            Text(
                                text = "Pilih Nothing OS Launcher sebagai Home default",
                                style = NothingTypography.widgetMonoSmall,
                                color = colors.textSecondary
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(colors.backgroundSecondary)
                            .border(1.dp, colors.border, RoundedCornerShape(14.dp))
                            .nothingPressScale(settings.animationsEnabled) {
                                SystemActions.openAccessibilitySettings(context)
                            }
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Double-Tap Kunci Layar",
                                style = NothingTypography.appLabel.copy(fontSize = 14.sp),
                                color = colors.textPrimary
                            )
                            Text(
                                text = if (accessibilityActive) "AKTIF (Aksesibilitas terhubung)" else "BELUM AKTIF — Ketuk untuk aktifkan",
                                style = NothingTypography.widgetMonoSmall,
                                color = if (accessibilityActive) colors.textSecondary else NothingRed
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(if (accessibilityActive) colors.textPrimary else NothingRed)
                        )
                    }
                }
            }

            // Hidden Apps
            SettingsSectionTitle("APLIKASI TERSEMBUNYI (${hiddenApps.size})")
            NothingCard(shape = RoundedCornerShape(22.dp)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (hiddenApps.isEmpty()) {
                        Text(
                            text = "Belum ada aplikasi disembunyikan. Tekan lama ikon di App Drawer untuk menyembunyikan.",
                            style = NothingTypography.widgetMonoSmall,
                            color = colors.textSecondary
                        )
                    } else {
                        hiddenApps.forEach { app ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = app.label,
                                    style = NothingTypography.appLabel.copy(fontSize = 14.sp),
                                    color = colors.textPrimary
                                )
                                IconButton(onClick = { onUnhideApp(app.packageName) }) {
                                    Icon(
                                        painter = painterResource(R.drawable.ic_visibility),
                                        contentDescription = "Tampilkan kembali",
                                        tint = NothingRed,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun SettingsSectionTitle(text: String) {
    Text(
        text = text,
        style = NothingTypography.widgetMonoSmall,
        color = NothingRed,
        modifier = Modifier.padding(start = 6.dp)
    )
}

@Composable
private fun SelectableChip(
    label: String,
    selected: Boolean,
    animationsEnabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalNothingColors.current
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) colors.textPrimary else colors.backgroundSecondary)
            .border(1.dp, if (selected) colors.textPrimary else colors.border, RoundedCornerShape(14.dp))
            .nothingPressScale(animationsEnabled = animationsEnabled, onClick = onClick)
            .padding(vertical = 10.dp, horizontal = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = NothingTypography.widgetMonoSmall.copy(fontSize = 11.sp),
            color = if (selected) colors.background else colors.textPrimary,
            maxLines = 1
        )
    }
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val colors = LocalNothingColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                text = title,
                style = NothingTypography.appLabel.copy(fontSize = 14.sp),
                color = colors.textPrimary
            )
            Text(
                text = subtitle,
                style = NothingTypography.widgetMonoSmall,
                color = colors.textSecondary
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = NothingRed,
                uncheckedThumbColor = colors.textSecondary,
                uncheckedTrackColor = colors.backgroundSecondary,
                uncheckedBorderColor = colors.border
            )
        )
    }
}
