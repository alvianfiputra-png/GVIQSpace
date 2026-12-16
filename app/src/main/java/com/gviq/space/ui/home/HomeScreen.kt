package com.gviq.space.ui.home

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.rememberPagerState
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
import com.gviq.space.audio.rememberSoundFx
import com.gviq.space.ui.common.GviqLogo
import com.gviq.space.ui.common.WaveBackground
import com.gviq.space.ui.theme.BlueLight
import com.gviq.space.ui.theme.BlueMid
import com.gviq.space.ui.theme.TextSecondary
import com.gviq.space.util.launchGame
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch

@Composable
fun HomeScreen(state: HomeUiState) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val sfx = rememberSoundFx()
    val scope = rememberCoroutineScope()
    val pagerState = rememberPagerState(pageCount = { state.games.size })
    var launching by remember { mutableStateOf(false) }

    // Geser atau pindah kartu: getar halus + suara "tik" (kartu pertama dilewati)
    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.currentPage }.drop(1).collect {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            sfx.play(Sfx.TICK)
        }
    }

    val startGame: (String) -> Unit = { pkg ->
        if (!launching) {
            launching = true
            scope.launch {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                sfx.play(Sfx.LAUNCH)
                delay(180) // beri waktu suara terdengar sebelum pindah ke game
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
            Header()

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
private fun Header() {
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
    }
}
