package com.nothing.launcher.data

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.ImageBitmap

@Immutable
data class AppInfo(
    val packageName: String,
    val activityName: String,
    val label: String,
    val icon: ImageBitmap?
) {
    val firstLetter: Char
        get() {
            val ch = label.firstOrNull()?.uppercaseChar() ?: '#'
            return if (ch in 'A'..'Z') ch else '#'
        }
}

enum class ThemeMode(val label: String) {
    SYSTEM("Ikuti Sistem"),
    DARK("Mode Gelap"),
    LIGHT("Mode Terang")
}

enum class GridSize(val columns: Int, val rows: Int, val label: String) {
    GRID_4X5(4, 5, "4 × 5"),
    GRID_5X6(5, 6, "5 × 6")
}

enum class ClockStyle(val label: String) {
    DIGITAL_DOT("Jam Digital Dot-Matrix"),
    ANALOG_MINIMAL("Jam Analog Minimalis")
}

@Immutable
data class HomeFolder(
    val id: String,
    val name: String,
    val packageNames: List<String>
)

@Immutable
data class LauncherSettings(
    val themeMode: ThemeMode = ThemeMode.DARK,
    val gridSize: GridSize = GridSize.GRID_4X5,
    val showAppLabels: Boolean = true,
    val monochromeIcons: Boolean = true,
    val animationsEnabled: Boolean = true,
    val clockStyle: ClockStyle = ClockStyle.DIGITAL_DOT,
    val hiddenPackages: Set<String> = emptySet(),
    val pinnedPackages: List<String> = emptyList(),
    val homeGridApps: List<String> = emptyList(),
    val folderApps: List<String> = emptyList(),
    val folderName: String = "ESSENTIALS"
)

@Immutable
data class BatteryState(
    val level: Int = 100,
    val isCharging: Boolean = false
)

@Immutable
data class SystemToggleState(
    val wifiEnabled: Boolean = false,
    val bluetoothEnabled: Boolean = false,
    val flashlightEnabled: Boolean = false,
    val mobileDataEnabled: Boolean = false
)

enum class HomeDropZone {
    HOME_GRID,
    DOCK,
    FOLDER,
    REMOVE
}

