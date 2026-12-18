package com.gviq.space.ui.home

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.gviq.space.data.AppItem
import com.gviq.space.data.AppSettings
import com.gviq.space.data.GameApp
import com.gviq.space.data.GameRepository
import com.gviq.space.data.GameStat
import com.gviq.space.data.PlayStats
import com.gviq.space.data.Prefs
import com.gviq.space.data.SystemMonitor
import com.gviq.space.data.SystemStats
import com.gviq.space.data.isVisible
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

    val settings: StateFlow<AppSettings> = prefs.settings
    val playStats: StateFlow<Map<String, GameStat>> = PlayStats.get(app).data

    private val _apps = MutableStateFlow<List<AppItem>>(emptyList())
    private val scanned = MutableStateFlow(false)

    /** Semua aplikasi yang punya ikon peluncur (untuk layar Kelola game dan nama di statistik). */
    val apps: StateFlow<List<AppItem>> = _apps.asStateFlow()

    /** Daftar game yang tampil: deteksi otomatis + tambahan manual - yang disembunyikan. */
    val uiState: StateFlow<HomeUiState> = combine(
        _apps,
        scanned,
        prefs.settings.map { it.forceShow to it.forceHide }.distinctUntilChanged(),
    ) { list, done, overrides ->
        val visible = list.filter { it.isVisible(overrides.first, overrides.second) }
        HomeUiState(loading = !done, games = repo.toGames(visible))
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState())

    /** Dibaca tiap 2 detik, hanya saat layar terlihat (berhenti otomatis di background). */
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

    /** Memindai ulang aplikasi terpasang. Dipanggil tiap GVIQ Space dibuka dan saat ada instal/hapus. */
    fun refresh() {
        viewModelScope.launch {
            _apps.value = repo.scanApps()
            scanned.value = true
        }
    }

    fun updateSettings(transform: (AppSettings) -> AppSettings) = prefs.update(transform)

    /** Menampilkan atau menyembunyikan aplikasi di daftar game, relatif terhadap deteksi otomatis. */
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
