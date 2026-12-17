package com.gviq.space

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.gviq.space.audio.rememberSoundFx
import com.gviq.space.ui.home.HomeScreen
import com.gviq.space.ui.home.HomeViewModel
import com.gviq.space.ui.splash.SplashScreen
import com.gviq.space.ui.theme.GVIQSpaceTheme
import com.gviq.space.ui.theme.NavyDeep
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
        )
        setContent {
            GVIQSpaceTheme { AppRoot() }
        }
    }
}

@Composable
private fun AppRoot(vm: HomeViewModel = viewModel()) {
    val state by vm.uiState.collectAsStateWithLifecycle()
    val stats by vm.stats.collectAsStateWithLifecycle()
    // Dibuat sejak awal agar semua suara sudah termuat saat animasi loading selesai
    val sfx = rememberSoundFx()

    var minSplashDone by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (!minSplashDone) {
            delay(2_000)
            minSplashDone = true
        }
    }

    Surface(Modifier.fillMaxSize(), color = NavyDeep) {
        Crossfade(
            targetState = !minSplashDone || state.loading,
            animationSpec = tween(500),
            label = "root",
        ) { showSplash ->
            if (showSplash) SplashScreen() else HomeScreen(state = state, stats = stats, sfx = sfx)
        }
    }
}
