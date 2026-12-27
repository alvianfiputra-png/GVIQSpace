package com.gviq.space.ui.home

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.gviq.space.data.AppItem
import com.gviq.space.data.AppSettings
import com.gviq.space.data.GameApp
import com.gviq.space.data.GameRepository
import com.gviq.space.data.GameSort
import com.gviq.space.data.GameStat
import com.gviq.space.data.PlayStats
import com.gviq.space.data.Prefs
import com.gviq.space.data.SystemMonitor
import com.gviq.space.data.SystemStats
import com.gviq.space.data.isVisible
import com.gviq.space.system.ShortcutHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class HomeUiState(
    val loading: Boolean = true,
    val games: List<GameApp> = emptyList(),
)

class HomeViewModel(app: Application) : AndroidViewModel(app) {

    private val repo = GameRepository(app)
    private val monitor = SystemMonitor(app)
    private val prefs = Prefs.get(app)
    private val statsStore = PlayStats.get(app)

    val settings: StateFlow<AppSettings> = prefs.settings
    val playStats: StateFlow<Map<String, GameStat>> = statsStore.data

    private val _apps = MutableStateFlow<List<AppItem>>(emptyList())
    private val scanned = MutableStateFlow(false)

    val apps: StateFlow<List<AppItem>> = _apps.asStateFlow()

    /** Daftar game yang tampil: deteksi otomatis + tambahan manual - yang disembunyikan, diurutkan sesuai preferensi. */
    val uiState: StateFlow<HomeUiState> = combine(
        _apps,
        scanned,
        prefs.settings.map { Triple(it.forceShow, it.forceHide, it.gameSort) }.distinctUntilChanged(),
        statsStore.data,
    ) { list, done, cfg, pStats ->
        val (show, hide, sort) = cfg
        val visible = list.filter { it.isVisible(show, hide) }
        val sorted = when (sort) {
            GameSort.NAME -> visible.sortedBy { it.label.lowercase() }
            GameSort.LAST_PLAYED -> visible.sortedWith(
                compareByDescending<AppItem> { pStats[it.packageName]?.last ?: 0L }
                    .thenBy { it.label.lowercase() },
            )
            GameSort.MOST_PLAYED -> visible.sortedWith(
                compareByDescending<AppItem> { pStats[it.packageName]?.total ?: 0L }
                    .thenBy { it.label.lowercase() },
            )
        }
        HomeUiState(loading = !done, games = repo.toGames(sorted))
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState())

    /** Dibaca tiap 2 detik, hanya saat layar terlihat. */
    val stats: StateFlow<SystemStats> = flow {
        while (true) {
            emit(monitor.read())
            delay(2_000)
        }
    }
        .flowOn(Dispatchers.IO)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(3_000), SystemStats())

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            _apps.value = repo.scanApps()
            scanned.value = true
        }
    }

    fun updateSettings(transform: (AppSettings) -> AppSettings) = prefs.update(transform)

    fun resetSettings() = prefs.resetPreferences()

    fun clearPlayStats() {
        statsStore.clear()
        ShortcutHelper.update(getApplication())
    }

    fun setGameVisible(pkg: String, visible: Boolean) {
        val auto = _apps.value.firstOrNull { it.packageName == pkg }?.autoGame ?: false
        prefs.update { s ->
            var show = s.forceShow - pkg
            var hide = s.forceHide - pkg
            if (visible && !auto) show = show + pkg
            if (!visible && auto) hide = hide + pkg
            s.copy(forceShow = show, forceHide = hide)
        }
    }
}
