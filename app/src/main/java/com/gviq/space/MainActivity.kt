package com.gviq.space

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Color as AndroidColor
import android.os.Bundle
import android.view.KeyEvent
import android.view.MotionEvent
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.gviq.space.audio.rememberSoundFx
import com.gviq.space.data.Lang
import com.gviq.space.i18n.LocalStrings
import com.gviq.space.i18n.Strings
import com.gviq.space.system.ActiveSession
import com.gviq.space.system.AppState
import com.gviq.space.system.ControllerAction
import com.gviq.space.system.ControllerInput
import com.gviq.space.system.ControllerMonitor
import com.gviq.space.system.DndController
import com.gviq.space.system.GameLauncher
import com.gviq.space.system.ShortcutHelper
import com.gviq.space.ui.home.HomeScreen
import com.gviq.space.ui.home.HomeViewModel
import com.gviq.space.ui.settings.ManageGamesScreen
import com.gviq.space.ui.settings.SettingsScreen
import com.gviq.space.ui.splash.SplashScreen
import com.gviq.space.ui.stats.StatsScreen
import com.gviq.space.ui.theme.BlueDark
import com.gviq.space.ui.theme.BlueLight
import com.gviq.space.ui.theme.GVIQSpaceTheme
import com.gviq.space.ui.theme.NavyDeep
import com.gviq.space.ui.theme.TextSecondary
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
        addOnNewIntentListener { handleLaunchIntent(it) }
        if (savedInstanceState == null) handleLaunchIntent(intent)
    }

    override fun onStart() {
        super.onStart()
        AppState.gvIqVisible = true
        ActiveSession.finalizeStale(this)   // selesaikan sesi game yang tertinggal
        DndController.sync(this)            // DND otomatis saat masuk GVIQ Space
        ShortcutHelper.update(this)         // 3 game terlama dimainkan -> shortcut ikon
    }

    override fun onStop() {
        AppState.gvIqVisible = false
        DndController.sync(this)            // kembalikan DND jika tidak ada game berjalan
        super.onStop()
    }

    // Controller: tombol dan stik ditangani sebelum Compose memprosesnya
    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (ControllerInput.handleKey(this, event)) return true
        return super.dispatchKeyEvent(event)
    }

    override fun dispatchGenericMotionEvent(ev: MotionEvent): Boolean {
        if (ControllerInput.handleMotion(this, ev)) return true
        return super.dispatchGenericMotionEvent(ev)
    }

    /** Shortcut ikon app: langsung membuka game lewat alur GVIQ Space (overlay, durasi, DND). */
    private fun handleLaunchIntent(i: Intent?) {
        val incoming = i ?: return
        if (incoming.action != ShortcutHelper.ACTION_LAUNCH_GAME) return
        val pkg = incoming.getStringExtra(ShortcutHelper.EXTRA_PKG) ?: return
        intent = Intent(Intent.ACTION_MAIN) // jangan diulang jika activity dibuat ulang
        window.decorView.post { GameLauncher.start(this, pkg) }
    }
}

private enum class Page { HOME, STATS, SETTINGS, MANAGE }

@Composable
private fun AppRoot(vm: HomeViewModel = viewModel()) {
    val context = LocalContext.current

    val state by vm.uiState.collectAsStateWithLifecycle()
    val sysStats by vm.stats.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val apps by vm.apps.collectAsStateWithLifecycle()
    val playStats by vm.playStats.collectAsStateWithLifecycle()

    val strings = remember(settings.language) { Strings(settings.language) }

    // Dibuat sejak awal agar semua suara sudah termuat saat animasi loading selesai
    val sfx = rememberSoundFx()
    SideEffect { sfx.enabled = settings.soundEnabled }

    val controllerMonitor = remember { ControllerMonitor(context) }
    DisposableEffect(controllerMonitor) {
        controllerMonitor.start()
        onDispose { controllerMonitor.stop() }
    }
    val controllers by controllerMonitor.controllers.collectAsStateWithLifecycle()

    var page by rememberSaveable { mutableStateOf(Page.HOME) }
    var minSplashDone by rememberSaveable { mutableStateOf(false) }
    var enterPlayed by rememberSaveable { mutableStateOf(false) }
    var lastPage by rememberSaveable { mutableIntStateOf(0) }
    var showSetup by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        if (!minSplashDone) {
            delay(2_000)
            minSplashDone = true
        }
    }

    // Daftar game diperbarui otomatis: tiap app dibuka dan saat ada instal/hapus aplikasi
    LifecycleEventEffect(Lifecycle.Event.ON_START) { vm.refresh() }
    PackageChangeEffect { vm.refresh() }

    val splash = !minSplashDone || state.loading

    // Dialog sambutan: arahkan pengguna ke izin yang dibutuhkan (sekali saja)
    LaunchedEffect(splash, settings.setupPromptShown) {
        if (!splash && !settings.setupPromptShown) showSetup = true
    }

    // Navigasi lewat controller (B = kembali, Start = pengaturan, Select/Y = statistik)
    val latestPage by rememberUpdatedState(page)
    LaunchedEffect(Unit) {
        ControllerInput.events.collect { action ->
            when (action) {
                ControllerAction.BACK -> {
                    if (latestPage == Page.MANAGE) page = Page.SETTINGS
                    else if (latestPage != Page.HOME) page = Page.HOME
                }
                ControllerAction.SETTINGS -> if (latestPage == Page.HOME) page = Page.SETTINGS
                ControllerAction.STATS -> if (latestPage == Page.HOME) page = Page.STATS
                else -> Unit
            }
        }
    }

    BackHandler(enabled = !splash && page != Page.HOME) {
        page = if (page == Page.MANAGE) Page.SETTINGS else Page.HOME
    }

    CompositionLocalProvider(LocalStrings provides strings) {
        Surface(Modifier.fillMaxSize(), color = NavyDeep) {
            Crossfade(
                targetState = if (splash) null else page,
                animationSpec = tween(350),
                label = "root",
            ) { target ->
                when (target) {
                    null -> SplashScreen()
                    Page.HOME -> HomeScreen(
                        games = state.games,
                        stats = sysStats,
                        settings = settings,
                        sfx = sfx,
                        controllers = controllers,
                        initialPage = lastPage,
                        playEnter = !enterPlayed,
                        onEnterPlayed = { enterPlayed = true },
                        onPageChanged = { lastPage = it },
                        onOpenStats = { page = Page.STATS },
                        onOpenSettings = { page = Page.SETTINGS },
                        onHideGame = { vm.setGameVisible(it, false) },
                        onIgnoreController = { vm.updateSettings { s -> s.copy(controllerEnabled = false) } },
                    )
                    Page.STATS -> StatsScreen(
                        stats = playStats,
                        apps = apps,
                        onBack = { page = Page.HOME },
                    )
                    Page.SETTINGS -> SettingsScreen(
                        settings = settings,
                        onChange = { transform -> vm.updateSettings(transform) },
                        onManageGames = { page = Page.MANAGE },
                        onBack = { page = Page.HOME },
                    )
                    Page.MANAGE -> ManageGamesScreen(
                        apps = apps,
                        settings = settings,
                        onSetVisible = { pkg, visible -> vm.setGameVisible(pkg, visible) },
                        onBack = { page = Page.SETTINGS },
                    )
                }
            }
        }

        if (showSetup) {
            AlertDialog(
                onDismissRequest = {
                    showSetup = false
                    vm.updateSettings { it.copy(setupPromptShown = true) }
                },
                containerColor = BlueDark,
                titleContentColor = Color.White,
                textContentColor = TextSecondary,
                title = { Text(strings.setupTitle) },
                text = { Text(strings.setupBody) },
                confirmButton = {
                    TextButton(onClick = {
                        showSetup = false
                        vm.updateSettings { it.copy(setupPromptShown = true) }
                        page = Page.SETTINGS
                    }) { Text(strings.setupOpen, color = BlueLight) }
                },
                dismissButton = {
                    TextButton(onClick = {
                        showSetup = false
                        vm.updateSettings { it.copy(setupPromptShown = true) }
                    }) { Text(strings.setupLater, color = TextSecondary) }
                },
            )
        }
    }
}

/** Mendengarkan instal/hapus/perbarui aplikasi selama GVIQ Space terbuka. */
@Composable
private fun PackageChangeEffect(onChange: () -> Unit) {
    val context = LocalContext.current
    val latest by rememberUpdatedState(onChange)
    DisposableEffect(context) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(c: Context?, i: Intent?) {
                latest()
            }
        }
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addAction(Intent.ACTION_PACKAGE_REPLACED)
            addDataScheme("package")
        }
        ContextCompat.registerReceiver(context, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
        onDispose { context.unregisterReceiver(receiver) }
    }
}
