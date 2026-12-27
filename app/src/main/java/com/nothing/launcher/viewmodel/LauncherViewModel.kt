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

    fun toggleAppInFolder(packageName: String) = viewModelScope.launch {
        val current = folderApps.value.map { it.packageName }.toMutableList()
        if (current.contains(packageName)) current.remove(packageName)
        else current.add(packageName)
        settingsRepository.setFolderApps(current)
    }
}
