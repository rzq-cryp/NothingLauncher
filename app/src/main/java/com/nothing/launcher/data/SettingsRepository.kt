package com.nothing.launcher.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "nothing_launcher_prefs")

class SettingsRepository(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val GRID_SIZE = stringPreferencesKey("grid_size")
        val SHOW_LABELS = booleanPreferencesKey("show_labels")
        val MONOCHROME_ICONS = booleanPreferencesKey("monochrome_icons")
        val ANIMATIONS_ENABLED = booleanPreferencesKey("animations_enabled")
        val CLOCK_STYLE = stringPreferencesKey("clock_style")
        val HIDDEN_PACKAGES = stringSetPreferencesKey("hidden_packages")
        val PINNED_PACKAGES = stringPreferencesKey("pinned_packages")
        val HOME_GRID_APPS = stringPreferencesKey("home_grid_apps")
        val FOLDER_APPS = stringPreferencesKey("folder_apps")
        val FOLDER_NAME = stringPreferencesKey("folder_name")
    }

    val settingsFlow: Flow<LauncherSettings> = context.dataStore.data.map { prefs ->
        LauncherSettings(
            themeMode = prefs[Keys.THEME_MODE]?.let {
                runCatching { ThemeMode.valueOf(it) }.getOrNull()
            } ?: ThemeMode.DARK,
            gridSize = prefs[Keys.GRID_SIZE]?.let {
                runCatching { GridSize.valueOf(it) }.getOrNull()
            } ?: GridSize.GRID_4X5,
            showAppLabels = prefs[Keys.SHOW_LABELS] ?: true,
            monochromeIcons = prefs[Keys.MONOCHROME_ICONS] ?: true,
            animationsEnabled = prefs[Keys.ANIMATIONS_ENABLED] ?: true,
            clockStyle = prefs[Keys.CLOCK_STYLE]?.let {
                runCatching { ClockStyle.valueOf(it) }.getOrNull()
            } ?: ClockStyle.DIGITAL_DOT,
            hiddenPackages = prefs[Keys.HIDDEN_PACKAGES] ?: emptySet(),
            pinnedPackages = prefs[Keys.PINNED_PACKAGES]
                ?.split(",")
                ?.filter { it.isNotBlank() }
                ?: emptyList(),
            homeGridApps = prefs[Keys.HOME_GRID_APPS]
                ?.split(",")
                ?.filter { it.isNotBlank() }
                ?: emptyList(),
            folderApps = prefs[Keys.FOLDER_APPS]
                ?.split(",")
                ?.filter { it.isNotBlank() }
                ?: emptyList(),
            folderName = prefs[Keys.FOLDER_NAME] ?: "ESSENTIALS"
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setGridSize(size: GridSize) {
        context.dataStore.edit { it[Keys.GRID_SIZE] = size.name }
    }

    suspend fun setShowAppLabels(show: Boolean) {
        context.dataStore.edit { it[Keys.SHOW_LABELS] = show }
    }

    suspend fun setMonochromeIcons(enabled: Boolean) {
        context.dataStore.edit { it[Keys.MONOCHROME_ICONS] = enabled }
    }

    suspend fun setAnimationsEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.ANIMATIONS_ENABLED] = enabled }
    }

    suspend fun setClockStyle(style: ClockStyle) {
        context.dataStore.edit { it[Keys.CLOCK_STYLE] = style.name }
    }

    suspend fun toggleHiddenPackage(packageName: String) {
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.HIDDEN_PACKAGES]?.toMutableSet() ?: mutableSetOf()
            if (current.contains(packageName)) current.remove(packageName)
            else current.add(packageName)
            prefs[Keys.HIDDEN_PACKAGES] = current
        }
    }

    suspend fun setPinnedPackages(packages: List<String>) {
        context.dataStore.edit { it[Keys.PINNED_PACKAGES] = packages.joinToString(",") }
    }

    suspend fun setHomeGridApps(packages: List<String>) {
        context.dataStore.edit { it[Keys.HOME_GRID_APPS] = packages.joinToString(",") }
    }

    suspend fun setFolderApps(packages: List<String>) {
        context.dataStore.edit { it[Keys.FOLDER_APPS] = packages.joinToString(",") }
    }

    suspend fun setFolderName(name: String) {
        context.dataStore.edit { it[Keys.FOLDER_NAME] = name.ifBlank { "ESSENTIALS" } }
    }
}
