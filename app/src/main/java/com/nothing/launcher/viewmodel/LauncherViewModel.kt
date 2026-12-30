package com.nothing.launcher.viewmodel

import android.app.Application
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Build
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.nothing.launcher.data.AppInfo
import com.nothing.launcher.data.AppRepository
import com.nothing.launcher.data.BatteryState
import com.nothing.launcher.data.ClockStyle
import com.nothing.launcher.data.GridSize
import com.nothing.launcher.data.HomeDropZone
import com.nothing.launcher.data.LauncherSettings
import com.nothing.launcher.data.SettingsRepository
import com.nothing.launcher.data.SystemToggleState
import com.nothing.launcher.data.ThemeMode
import com.nothing.launcher.util.SystemActions
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class LauncherViewModel(application: Application) : AndroidViewModel(application) {

    private val appRepository = AppRepository(application)
    private val settingsRepository = SettingsRepository(application)

    val settings: StateFlow<LauncherSettings> = settingsRepository.settingsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, LauncherSettings())

    val allApps: StateFlow<List<AppInfo>> = appRepository.observeInstalledApps()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    val drawerApps: StateFlow<List<AppInfo>> = combine(
        allApps,
        settings,
        _searchQuery
    ) { apps, cfg, query ->
        val visible = apps.filter { it.packageName !in cfg.hiddenPackages }
        if (query.isBlank()) visible
        else visible.filter { it.label.contains(query.trim(), ignoreCase = true) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val pinnedApps: StateFlow<List<AppInfo>> = combine(allApps, settings) { apps, cfg ->
        val byPkg = apps.associateBy { it.packageName }
        val configured = cfg.pinnedPackages.mapNotNull { byPkg[it] }
        if (configured.isNotEmpty()) configured
        else apps.filter { it.packageName !in cfg.hiddenPackages }.take(cfg.gridSize.columns)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val homeGridApps: StateFlow<List<AppInfo>> = combine(allApps, settings) { apps, cfg ->
        val byPkg = apps.associateBy { it.packageName }
        val configured = cfg.homeGridApps.mapNotNull { byPkg[it] }
        if (configured.isNotEmpty()) configured
        else apps.filter { it.packageName !in cfg.hiddenPackages }.drop(10).take(4)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val folderApps: StateFlow<List<AppInfo>> = combine(allApps, settings) { apps, cfg ->
        val byPkg = apps.associateBy { it.packageName }
        val configured = cfg.folderApps.mapNotNull { byPkg[it] }
        if (configured.isNotEmpty()) configured
        else apps.filter { it.packageName !in cfg.hiddenPackages }.drop(4).take(6)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _batteryState = MutableStateFlow(BatteryState())
    val batteryState: StateFlow<BatteryState> = _batteryState.asStateFlow()

    private val _toggleState = MutableStateFlow(SystemToggleState())
    val toggleState: StateFlow<SystemToggleState> = _toggleState.asStateFlow()

    private val batteryReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent == null) return
            val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
            val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100)
            val pct = if (level >= 0 && scale > 0) (level * 100) / scale else 100
            val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
            val charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
                status == BatteryManager.BATTERY_STATUS_FULL
            _batteryState.value = BatteryState(level = pct, isCharging = charging)
        }
    }

    init {
        val ctx = getApplication<Application>()
        val filter = IntentFilter(Intent.ACTION_BATTERY_CHANGED)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ctx.registerReceiver(batteryReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            ctx.registerReceiver(batteryReceiver, filter)
        }
        refreshSystemToggles()
    }

    override fun onCleared() {
        runCatching { getApplication<Application>().unregisterReceiver(batteryReceiver) }
        super.onCleared()
    }

    fun refreshSystemToggles() {
        val ctx = getApplication<Application>()
        _toggleState.update { current ->
            current.copy(
                wifiEnabled = SystemActions.isWifiEnabled(ctx),
                bluetoothEnabled = SystemActions.isBluetoothEnabled(ctx),
                mobileDataEnabled = SystemActions.isMobileDataActive(ctx)
            )
        }
    }

    fun onToggleFlashlight() {
        val ctx = getApplication<Application>()
        val next = !_toggleState.value.flashlightEnabled
        if (SystemActions.setFlashlight(ctx, next)) {
            _toggleState.update { it.copy(flashlightEnabled = next) }
        }
    }

    fun onSearchQueryChanged(query: String) {
        _searchQuery.value = query
    }

    fun setThemeMode(mode: ThemeMode) = viewModelScope.launch {
        settingsRepository.setThemeMode(mode)
    }

    fun setGridSize(size: GridSize) = viewModelScope.launch {
        settingsRepository.setGridSize(size)
    }

    fun setShowAppLabels(show: Boolean) = viewModelScope.launch {
        settingsRepository.setShowAppLabels(show)
    }

    fun setMonochromeIcons(enabled: Boolean) = viewModelScope.launch {
        settingsRepository.setMonochromeIcons(enabled)
    }

    fun setAnimationsEnabled(enabled: Boolean) = viewModelScope.launch {
        settingsRepository.setAnimationsEnabled(enabled)
    }

    fun setClockStyle(style: ClockStyle) = viewModelScope.launch {
        settingsRepository.setClockStyle(style)
    }

    fun toggleHiddenPackage(packageName: String) = viewModelScope.launch {
        settingsRepository.toggleHiddenPackage(packageName)
    }

    fun togglePinToDock(packageName: String) = viewModelScope.launch {
        val current = pinnedApps.value.map { it.packageName }.toMutableList()
        if (current.contains(packageName)) {
            current.remove(packageName)
        } else {
            val max = settings.value.gridSize.columns
            if (current.size >= max) current.removeAt(0)
            current.add(packageName)
        }
        settingsRepository.setPinnedPackages(current)
    }

    fun toggleAppOnHomeGrid(packageName: String) = viewModelScope.launch {
        val current = homeGridApps.value.map { it.packageName }.toMutableList()
        if (current.contains(packageName)) {
            current.remove(packageName)
        } else {
            if (current.size >= 4) current.removeAt(0)
            current.add(packageName)
        }
        settingsRepository.setHomeGridApps(current)
    }

    fun toggleAppInFolder(packageName: String) = viewModelScope.launch {
        val current = folderApps.value.map { it.packageName }.toMutableList()
        if (current.contains(packageName)) current.remove(packageName)
        else current.add(packageName)
        settingsRepository.setFolderApps(current)
    }

    /**
     * Handles drag-and-drop between Home Grid, Dock, Enlarged Folder, and Remove zone.
     */
    fun handleDrop(
        pkg: String,
        sourceZone: HomeDropZone,
        targetZone: HomeDropZone,
        targetIndex: Int = -1
    ) = viewModelScope.launch {
        val dock = pinnedApps.value.map { it.packageName }.toMutableList()
        val grid = homeGridApps.value.map { it.packageName }.toMutableList()
        val folder = folderApps.value.map { it.packageName }.toMutableList()
        val maxDock = settings.value.gridSize.columns

        if (targetZone == HomeDropZone.REMOVE) {
            when (sourceZone) {
                HomeDropZone.DOCK -> dock.remove(pkg)
                HomeDropZone.HOME_GRID -> grid.remove(pkg)
                HomeDropZone.FOLDER -> folder.remove(pkg)
                HomeDropZone.REMOVE -> Unit
            }
            settingsRepository.setPinnedPackages(dock)
            settingsRepository.setHomeGridApps(grid)
            settingsRepository.setFolderApps(folder)
            return@launch
        }

        if (sourceZone == targetZone) {
            val list = when (sourceZone) {
                HomeDropZone.DOCK -> dock
                HomeDropZone.HOME_GRID -> grid
                HomeDropZone.FOLDER -> folder
                HomeDropZone.REMOVE -> return@launch
            }
            val fromIdx = list.indexOf(pkg)
            if (fromIdx != -1 && targetIndex in list.indices && fromIdx != targetIndex) {
                val moved = list.removeAt(fromIdx)
                list.add(targetIndex, moved)
            }
        } else {
            // Remove from source
            when (sourceZone) {
                HomeDropZone.DOCK -> dock.remove(pkg)
                HomeDropZone.HOME_GRID -> grid.remove(pkg)
                HomeDropZone.FOLDER -> folder.remove(pkg)
                HomeDropZone.REMOVE -> Unit
            }
            // Add/swap into target
            when (targetZone) {
                HomeDropZone.DOCK -> {
                    if (!dock.contains(pkg)) {
                        val insertIdx = if (targetIndex in 0..dock.size) targetIndex else dock.size
                        dock.add(insertIdx, pkg)
                        if (dock.size > maxDock) {
                            val displaced = dock.removeAt(dock.lastIndex)
                            if (sourceZone == HomeDropZone.HOME_GRID && !grid.contains(displaced)) {
                                grid.add(displaced)
                            } else if (sourceZone == HomeDropZone.FOLDER && !folder.contains(displaced)) {
                                folder.add(displaced)
                            }
                        }
                    }
                }
                HomeDropZone.HOME_GRID -> {
                    if (!grid.contains(pkg)) {
                        val insertIdx = if (targetIndex in 0..grid.size) targetIndex else grid.size
                        grid.add(insertIdx, pkg)
                        if (grid.size > 4) {
                            val displaced = grid.removeAt(grid.lastIndex)
                            if (sourceZone == HomeDropZone.DOCK && !dock.contains(displaced)) {
                                dock.add(displaced)
                            } else if (sourceZone == HomeDropZone.FOLDER && !folder.contains(displaced)) {
                                folder.add(displaced)
                            }
                        }
                    }
                }
                HomeDropZone.FOLDER -> {
                    if (!folder.contains(pkg)) {
                        folder.add(pkg)
                    }
                }
                HomeDropZone.REMOVE -> Unit
            }
        }

        settingsRepository.setPinnedPackages(dock)
        settingsRepository.setHomeGridApps(grid)
        settingsRepository.setFolderApps(folder)
    }
}
