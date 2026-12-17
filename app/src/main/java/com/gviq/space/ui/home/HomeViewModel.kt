package com.gviq.space.ui.home

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.gviq.space.data.GameApp
import com.gviq.space.data.GameRepository
import com.gviq.space.data.SystemMonitor
import com.gviq.space.data.SystemStats
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class HomeUiState(
    val loading: Boolean = true,
    val games: List<GameApp> = emptyList(),
)

class HomeViewModel(app: Application) : AndroidViewModel(app) {

    private val repo = GameRepository(app)
    private val monitor = SystemMonitor(app)

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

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
        viewModelScope.launch {
            _uiState.value = HomeUiState(loading = false, games = repo.loadGames())
        }
    }
}
