package com.gviq.space.ui.home

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.layout.ContentScale
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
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
import androidx.compose.ui.graphics.Brush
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
import com.gviq.space.data.GameStat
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
import java.util.Locale
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun HomeScreen(
    games: List<GameApp>,
    stats: SystemStats,
    playStats: Map<String, GameStat>,
    settings: AppSettings,
    sfx: SoundFx,
    controllers: List<ControllerInfo>,
    initialPage: Int,
    playEnter: Boolean,
    onEnterPlayed: () -> Unit,
    onPageChanged: (Int) -> Unit,
    onOpenStats: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenManage: () -> Unit,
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

    var launchingPkg by remember { mutableStateOf<String?>(null) }
    var hideTarget by remember { mutableStateOf<GameApp?>(null) }
    var showController by remember { mutableStateOf(false) }

    val startGame: (String) -> Unit = { pkg ->
        if (launchingPkg == null) {
            launchingPkg = pkg
            scope.launch {
                if (latestSettings.hapticEnabled) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                sfx.play(Sfx.LAUNCH)
                delay(240)
                GameLauncher.start(context, pkg)
                delay(650)
                launchingPkg = null
            }
        }
    }
    val latestStart by rememberUpdatedState(startGame)

    LaunchedEffect(Unit) {
        if (playEnter) {
            sfx.play(Sfx.ENTER)
            onEnterPlayed()
        }
    }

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
    val activeGame = games.getOrNull(current)
    val accent = activeGame?.accent ?: BlueMid
    val controller = controllers.firstOrNull().takeIf { settings.controllerEnabled }

    Box(Modifier.fillMaxSize()) {
        WaveBackground(
            accent = accent,
            mode = settings.waveMode,
            scroll = { pagerState.currentPage + pagerState.currentPageOffsetFraction },
        )

        // Hero Backdrop Dinamis Penuh (artwork blur game aktif dengan transparansi halus)
        Crossfade(
            targetState = activeGame,
            animationSpec = tween(500),
            label = "heroBackdrop",
            modifier = Modifier.fillMaxSize(),
        ) { hero ->
            if (hero != null) {
                Image(
                    bitmap = hero.backdrop,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize().alpha(0.22f),
                )
            }
        }

        Column(
            Modifier
                .fillMaxSize()
                .displayCutoutPadding()
                .padding(vertical = 8.dp),
        ) {
            Header(
                stats = stats,
                showStats = settings.headerStats,
                tempWarningC = settings.tempWarningC,
                controller = controller,
                onOpenStats = onOpenStats,
                onController = {
                    sfx.play(Sfx.CLICK)
                    showController = true
                },
            )

            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                if (games.isEmpty()) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clip(RoundedCornerShape(22.dp))
                            .background(Color.White.copy(alpha = 0.06f))
                            .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(22.dp))
                            .clickable(onClick = onOpenManage)
                            .padding(horizontal = 28.dp, vertical = 22.dp),
                    ) {
                        Text(s.noGames, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(4.dp))
                        Text(s.noGamesHint, color = TextSecondary, fontSize = 12.sp)
                    }
                } else {
                    GameCarousel(
                        games = games,
                        playStats = playStats,
                        pagerState = pagerState,
                        sfx = sfx,
                        tilt = settings.tiltEnabled,
                        launchingPkg = launchingPkg,
                        onLaunch = startGame,
                        onLongPress = { game ->
                            if (settings.hapticEnabled) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            hideTarget = game
                        },
                    )
                }
            }

            // Bawah: Pengaturan (kiri), indikator + counter/hint (tengah), Kelola Game (kanan)
            Box(
                Modifier.fillMaxWidth().padding(horizontal = 22.dp, vertical = 4.dp),
                contentAlignment = Alignment.Center,
            ) {
                GlassIconButton(onClick = onOpenSettings, modifier = Modifier.align(Alignment.CenterStart)) {
                    Icon(
                        Icons.Filled.Settings,
                        contentDescription = s.settings,
                        tint = Color.White,
                        modifier = Modifier.size(20.dp),
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    if (games.size > 1) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            PageIndicator(count = games.size, current = current, accent = accent)
                            Text(
                                "${current + 1}/${games.size}",
                                color = TextSecondary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                    if (controller != null) {
                        Spacer(Modifier.height(2.dp))
                        Text(
                            s.controllerHint,
                            color = TextSecondary.copy(alpha = 0.72f),
                            fontSize = 10.sp,
                            letterSpacing = 0.4.sp,
                        )
                    }
                }

                GlassIconButton(onClick = onOpenManage, modifier = Modifier.align(Alignment.CenterEnd)) {
                    Icon(
                        Icons.Filled.Add,
                        contentDescription = s.manageGames,
                        tint = Color.White,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
        }
    }

    hideTarget?.let { game ->
        AlertDialog(
            onDismissRequest = { hideTarget = null },
            shape = RoundedCornerShape(24.dp),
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

    if (showController && controller != null) {
        AlertDialog(
            onDismissRequest = { showController = false },
            shape = RoundedCornerShape(24.dp),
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
    tempWarningC: Int,
    controller: ControllerInfo?,
    onOpenStats: () -> Unit,
    onController: () -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 22.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        GviqLogo(logoSize = 32.dp)
        Spacer(Modifier.width(9.dp))
        Text(
            text = buildAnnotatedString {
                withStyle(SpanStyle(color = Color.White, fontWeight = FontWeight.Black)) { append("GVIQ") }
                withStyle(SpanStyle(color = BlueLight, fontWeight = FontWeight.Medium)) { append(" SPACE") }
            },
            fontSize = 16.sp,
            letterSpacing = 3.2.sp,
            maxLines = 1,
        )

        if (showStats) {
            Spacer(Modifier.width(12.dp))
            Row(
                Modifier.weight(1f).horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val gpuValue = when {
                    stats.gpuPercent != null -> "${stats.gpuPercent}%"
                    stats.gpuClockMhz != null -> "${stats.gpuClockMhz}M"
                    else -> "—"
                }
                StatChip(
                    label = "GPU",
                    value = gpuValue,
                    dot = stats.gpuPercent?.let { gpuColor(it) },
                )

                val temp = stats.tempC
                StatChip(
                    label = stats.tempSource,
                    value = if (temp != null) "${temp.roundToInt()}°C" else "—",
                    dot = temp?.let { tempColor(it, tempWarningC) },
                )

                stats.ramFreeGb?.let { free ->
                    StatChip(
                        label = "RAM",
                        value = String.format(Locale.US, "%.1fG", free),
                    )
                }

                StatChip(
                    label = "HZ",
                    value = stats.displayRefreshHz.toString(),
                )
            }
            Spacer(Modifier.width(10.dp))
        } else {
            Spacer(Modifier.weight(1f))
        }

        if (controller != null) {
            ControllerChip(controller, onController)
            Spacer(Modifier.width(8.dp))
        }
        GlassIconButton(onClick = onOpenStats) {
            BarChartIcon(Color.White)
        }
    }
}

private fun tempColor(celsius: Float, warningC: Int): Color {
    val warn = if (warningC > 0) warningC.toFloat() else 45f
    return when {
        celsius >= warn -> Color(0xFFFF5252)
        celsius >= warn - 4f -> Color(0xFFFFB74D)
        else -> Color(0xFF69F0AE)
    }
}

private fun gpuColor(percent: Int): Color = when {
    percent >= 90 -> Color(0xFFFF5252)
    percent >= 75 -> Color(0xFFFFB74D)
    else -> Color(0xFF4FC3F7)
}

@Composable
private fun StatChip(label: String, value: String, dot: Color? = null) {
    val shape = RoundedCornerShape(50)
    Row(
        Modifier
            .clip(shape)
            .background(Color.White.copy(alpha = 0.07f))
            .border(
                1.dp,
                Brush.linearGradient(
                    listOf(Color.White.copy(alpha = 0.16f), Color.White.copy(alpha = 0.05f)),
                ),
                shape,
            )
            .padding(horizontal = 9.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (dot != null) {
            Box(Modifier.size(6.dp).clip(CircleShape).background(dot))
            Spacer(Modifier.width(5.dp))
        }
        Text(label, color = TextSecondary, fontSize = 10.sp, letterSpacing = 0.8.sp, maxLines = 1)
        Spacer(Modifier.width(5.dp))
        Text(value, color = Color.White, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}

@Composable
private fun ControllerChip(controller: ControllerInfo, onClick: () -> Unit) {
    val shape = RoundedCornerShape(50)
    Row(
        Modifier
            .clip(shape)
            .background(Color(0xFF69F0AE).copy(alpha = 0.12f))
            .border(1.dp, Color(0xFF69F0AE).copy(alpha = 0.45f), shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        GamepadIcon(Color(0xFF69F0AE))
        Spacer(Modifier.width(7.dp))
        Text(
            controller.name,
            color = Color.White,
            fontSize = 11.5.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.widthIn(max = 120.dp),
        )
        controller.battery?.let {
            Spacer(Modifier.width(5.dp))
            Text("$it%", color = Color(0xFF69F0AE), fontSize = 11.sp, fontWeight = FontWeight.Bold)
        }
    }
}
