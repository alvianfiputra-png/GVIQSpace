package com.gviq.space.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gviq.space.audio.Sfx
import com.gviq.space.audio.SoundFx
import com.gviq.space.data.SystemStats
import com.gviq.space.ui.common.GviqLogo
import com.gviq.space.ui.common.WaveBackground
import com.gviq.space.ui.theme.BlueLight
import com.gviq.space.ui.theme.BlueMid
import com.gviq.space.ui.theme.TextSecondary
import com.gviq.space.util.launchGame
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch

@Composable
fun HomeScreen(state: HomeUiState, stats: SystemStats, sfx: SoundFx) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val pagerState = rememberPagerState(pageCount = { state.games.size })
    var launching by remember { mutableStateOf(false) }

    // Masuk halaman pilih game (setelah animasi loading): sfx2
    LaunchedEffect(Unit) { sfx.play(Sfx.ENTER) }

    // Geser atau pindah kartu: getar halus + suara pilih game (kartu pertama dilewati)
    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.currentPage }.drop(1).collect {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            sfx.play(Sfx.SWIPE)
        }
    }

    val startGame: (String) -> Unit = { pkg ->
        if (!launching) {
            launching = true
            scope.launch {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                sfx.play(Sfx.LAUNCH)
                delay(150) // suara tetap berlanjut di latar saat game terbuka
                launchGame(context, pkg)
                delay(600)
                launching = false
            }
        }
    }

    val current = pagerState.currentPage
    val accent = state.games.getOrNull(current)?.accent ?: BlueMid

    Box(Modifier.fillMaxSize()) {
        WaveBackground(
            accent = accent,
            scroll = { pagerState.currentPage + pagerState.currentPageOffsetFraction },
        )

        Column(Modifier.fillMaxSize().safeDrawingPadding()) {
            Header(stats)

            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                if (state.games.isEmpty()) {
                    Text("Tidak ada game terdeteksi.", color = TextSecondary)
                } else {
                    GameCarousel(
                        games = state.games,
                        pagerState = pagerState,
                        sfx = sfx,
                        onLaunch = startGame,
                    )
                }
            }

            PageIndicator(
                count = state.games.size,
                current = current,
                accent = accent,
                modifier = Modifier.align(Alignment.CenterHorizontally).padding(vertical = 10.dp),
            )
        }
    }
}

@Composable
private fun Header(stats: SystemStats) {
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

        Spacer(Modifier.width(18.dp))
        StatChip(
            label = "GPU",
            value = stats.gpuPercent?.let { "$it%" } ?: "—",
        )
        Spacer(Modifier.width(8.dp))
        val temp = stats.tempC
        StatChip(
            label = stats.tempSource,
            value = if (temp != null) "${temp.roundToInt()}°C" else "—",
            dot = temp?.let { tempColor(it) },
        )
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
