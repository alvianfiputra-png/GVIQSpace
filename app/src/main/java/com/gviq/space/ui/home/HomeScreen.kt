package com.gviq.space.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gviq.space.audio.Sfx
import com.gviq.space.audio.SoundFx
import com.gviq.space.data.AppSettings
import com.gviq.space.data.GameApp
import com.gviq.space.data.SystemStats
import com.gviq.space.i18n.LocalStrings
import com.gviq.space.system.ControllerAction
import com.gviq.space.system.ControllerInfo
import com.gviq.space.system.ControllerInput
import com.gviq.space.system.GameLauncher
import com.gviq.space.system.Permissions
import com.gviq.space.ui.common.BarChartIcon
import com.gviq.space.ui.common.GamepadIcon
import com.gviq.space.ui.common.GlassIconButton
import com.gviq.space.ui.common.GviqLogo
import com.gviq.space.ui.common.WaveBackground
import com.gviq.space.ui.theme.BlueDark
import com.gviq.space.ui.theme.BlueLight
import com.gviq.space.ui.theme.BlueMid
import com.gviq.space.ui.theme.TextSecondary
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun HomeScreen(
    games: List<GameApp>,
    stats: SystemStats,
    settings: AppSettings,
    sfx: SoundFx,
    controllers: List<ControllerInfo>,
    initialPage: Int,
    playEnter: Boolean,
    onEnterPlayed: () -> Unit,
    onPageChanged: (Int) -> Unit,
    onOpenStats: () -> Unit,
    onOpenSettings: () -> Unit,
    onHideGame: (String) -> Unit,
    onIgnoreController: () -> Unit,
) {
    val s = LocalStrings.current
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    val pagerState = rememberPagerState(
        initialPage = initialPage.coerceIn(0, maxOf(games.size - 1, 0)),
        pageCount = { games.size },
    )
    val latestSettings by rememberUpdatedState(settings)
    val latestGames by rememberUpdatedState(games)
    val latestOnPageChanged by rememberUpdatedState(onPageChanged)

    var launching by remember { mutableStateOf(false) }
    var hideTarget by remember { mutableStateOf<GameApp?>(null) }
    var showController by remember { mutableStateOf(false) }

    val startGame: (String) -> Unit = { pkg ->
        if (!launching) {
            launching = true
            scope.launch {
                if (latestSettings.hapticEnabled) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                sfx.play(Sfx.LAUNCH)
                delay(150) // suara tetap berlanjut di latar saat game terbuka
                GameLauncher.start(context, pkg)
                delay(700)
                launching = false
            }
        }
    }
    val latestStart by rememberUpdatedState(startGame)

    // Masuk halaman pilih game (setelah animasi loading): sfx2, sekali saja per sesi aplikasi
    LaunchedEffect(Unit) {
        if (playEnter) {
            sfx.play(Sfx.ENTER)
            onEnterPlayed()
        }
    }

    // Geser atau pindah kartu: simpan posisi, getar halus, dan suara pilih game
    LaunchedEffect(pagerState) {
        var first = true
        snapshotFlow { pagerState.currentPage }.collect { page ->
            latestOnPageChanged(page)
            if (first) {
                first = false
            } else {
                if (latestSettings.hapticEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                sfx.play(Sfx.SWIPE)
            }
        }
    }

    // Controller: kiri/kanan memilih game, A memulai
    LaunchedEffect(Unit) {
        ControllerInput.events.collect { action ->
            val list = latestGames
            when (action) {
                ControllerAction.LEFT -> {
                    if (pagerState.currentPage > 0) pagerState.animateScrollToPage(pagerState.currentPage - 1)
                }
                ControllerAction.RIGHT -> {
                    if (pagerState.currentPage < list.size - 1) {
                        pagerState.animateScrollToPage(pagerState.currentPage + 1)
                    }
                }
                ControllerAction.CONFIRM -> {
                    list.getOrNull(pagerState.currentPage)?.let { latestStart(it.packageName) }
                }
                else -> Unit
            }
        }
    }

    val current = pagerState.currentPage
    val accent = games.getOrNull(current)?.accent ?: BlueMid
    val controller = controllers.firstOrNull().takeIf { settings.controllerEnabled }

    Box(Modifier.fillMaxSize()) {
        WaveBackground(
            accent = accent,
            mode = settings.waveMode,
            scroll = { pagerState.currentPage + pagerState.currentPageOffsetFraction },
        )

        Column(Modifier.fillMaxSize().safeDrawingPadding()) {
            Header(
                stats = stats,
                showStats = settings.headerStats,
                controller = controller,
                onOpenStats = onOpenStats,
                onController = { showController = true },
            )

            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                if (games.isEmpty()) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(s.noGames, color = TextSecondary, fontSize = 15.sp)
                        Spacer(Modifier.height(4.dp))
                        Text(s.noGamesHint, color = TextSecondary.copy(alpha = 0.7f), fontSize = 12.sp)
                    }
                } else {
                    GameCarousel(
                        games = games,
                        pagerState = pagerState,
                        sfx = sfx,
                        tilt = settings.tiltEnabled,
                        onLaunch = startGame,
                        onLongPress = { game ->
                            if (settings.hapticEnabled) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            hideTarget = game
                        },
                    )
                }
            }

            // Bawah: tombol Pengaturan di pojok kiri, indikator halaman di tengah
            Box(
                Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                GlassIconButton(onClick = onOpenSettings, modifier = Modifier.align(Alignment.CenterStart)) {
                    Icon(
                        Icons.Filled.Settings,
                        contentDescription = s.settings,
                        tint = Color.White,
                        modifier = Modifier.size(22.dp),
                    )
                }
                PageIndicator(count = games.size, current = current, accent = accent)
            }
        }
    }

    // ---- dialog sembunyikan game (tekan lama kartu) ----
    hideTarget?.let { game ->
        AlertDialog(
            onDismissRequest = { hideTarget = null },
            containerColor = BlueDark,
            titleContentColor = Color.White,
            textContentColor = TextSecondary,
            title = { Text(s.hideGameTitle) },
            text = { Text(s.hideGameText(game.label)) },
            confirmButton = {
                TextButton(onClick = {
                    onHideGame(game.packageName)
                    hideTarget = null
                }) { Text(s.hide, color = BlueLight) }
            },
            dismissButton = {
                TextButton(onClick = { hideTarget = null }) { Text(s.cancel, color = TextSecondary) }
            },
        )
    }

    // ---- dialog controller (putuskan) ----
    if (showController && controller != null) {
        AlertDialog(
            onDismissRequest = { showController = false },
            containerColor = BlueDark,
            titleContentColor = Color.White,
            textContentColor = TextSecondary,
            title = { Text(s.controllerTitle) },
            text = {
                Column {
                    Text(controller.name, color = Color.White, fontWeight = FontWeight.Bold)
                    controller.battery?.let { Text(s.controllerBattery(it), fontSize = 13.sp) }
                    Spacer(Modifier.height(8.dp))
                    Text(s.controllerBody, fontSize = 12.sp)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    showController = false
                    Permissions.open(context, Permissions.bluetoothIntent())
                }) { Text(s.openBluetooth, color = BlueLight) }
            },
            dismissButton = {
                Row {
                    TextButton(onClick = {
                        showController = false
                        onIgnoreController()
                    }) { Text(s.ignoreController, color = TextSecondary) }
                    TextButton(onClick = { showController = false }) { Text(s.close, color = TextSecondary) }
                }
            },
        )
    }
}

@Composable
private fun Header(
    stats: SystemStats,
    showStats: Boolean,
    controller: ControllerInfo?,
    onOpenStats: () -> Unit,
    onController: () -> Unit,
) {
    val s = LocalStrings.current
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        GviqLogo(logoSize = 36.dp)
        Spacer(Modifier.width(10.dp))
        Text(
            text = buildAnnotatedString {
                withStyle(SpanStyle(color = Color.White, fontWeight = FontWeight.Bold)) { append("GVIQ") }
                withStyle(SpanStyle(color = BlueLight, fontWeight = FontWeight.Medium)) { append(" SPACE") }
            },
            fontSize = 18.sp,
            letterSpacing = 4.sp,
        )

        if (showStats) {
            Spacer(Modifier.width(18.dp))
            StatChip(label = "GPU", value = stats.gpuPercent?.let { "$it%" } ?: "—")
            Spacer(Modifier.width(8.dp))
            val temp = stats.tempC
            StatChip(
                label = stats.tempSource,
                value = if (temp != null) "${temp.roundToInt()}°C" else "—",
                dot = temp?.let { tempColor(it) },
            )
        }

        Spacer(Modifier.weight(1f))

        if (controller != null) {
            ControllerChip(controller, onController)
            Spacer(Modifier.width(10.dp))
        }
        GlassIconButton(onClick = onOpenStats) {
            BarChartIcon(Color.White)
        }
    }
}

private fun tempColor(celsius: Float): Color = when {
    celsius >= 45f -> Color(0xFFFF5252)
    celsius >= 40f -> Color(0xFFFFB74D)
    else -> Color(0xFF69F0AE)
}

@Composable
private fun StatChip(label: String, value: String, dot: Color? = null) {
    val shape = RoundedCornerShape(50)
    Row(
        Modifier
            .clip(shape)
            .background(Color.White.copy(alpha = 0.08f))
            .border(1.dp, Color.White.copy(alpha = 0.12f), shape)
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (dot != null) {
            Box(Modifier.size(6.dp).clip(CircleShape).background(dot))
            Spacer(Modifier.width(6.dp))
        }
        Text(label, color = TextSecondary, fontSize = 11.sp, letterSpacing = 1.sp)
        Spacer(Modifier.width(6.dp))
        Text(value, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
    }
}

/** Tampil saat ada controller terhubung. Ketuk untuk melihat opsi memutuskan. */
@Composable
private fun ControllerChip(controller: ControllerInfo, onClick: () -> Unit) {
    val s = LocalStrings.current
    val shape = RoundedCornerShape(50)
    Row(
        Modifier
            .clip(shape)
            .background(Color(0xFF69F0AE).copy(alpha = 0.12f))
            .border(1.dp, Color(0xFF69F0AE).copy(alpha = 0.45f), shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        GamepadIcon(Color(0xFF69F0AE))
        Spacer(Modifier.width(8.dp))
        Text(
            controller.name,
            color = Color.White,
            fontSize = 12.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.widthIn(max = 130.dp),
        )
        controller.battery?.let {
            Spacer(Modifier.width(6.dp))
            Text("$it%", color = Color(0xFF69F0AE), fontSize = 11.sp, fontWeight = FontWeight.Bold)
        }
    }
}
