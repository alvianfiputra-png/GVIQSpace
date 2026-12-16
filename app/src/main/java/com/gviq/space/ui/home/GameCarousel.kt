package com.gviq.space.ui.home

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PageSize
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import com.gviq.space.audio.Sfx
import com.gviq.space.audio.SoundFx
import com.gviq.space.data.GameApp
import kotlin.math.absoluteValue
import kotlinx.coroutines.launch
import androidx.compose.ui.graphics.lerp as lerpColor

// Kemiringan kartu samping. Jika arah miring terlihat terbalik, ganti jadi -36f.
private const val TILT_DEG = 36f

private val Vivid = ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(1.3f) })

@Composable
fun GameCarousel(
    games: List<GameApp>,
    pagerState: PagerState,
    sfx: SoundFx,
    onLaunch: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scope = rememberCoroutineScope()

    // Satu animasi "melayang" dipakai bersama oleh semua kartu
    val bob = rememberInfiniteTransition(label = "bob").animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            tween(3_200, easing = FastOutSlowInEasing),
            RepeatMode.Reverse,
        ),
        label = "bobY",
    )

    BoxWithConstraints(modifier.fillMaxWidth()) {
        val cardHeight = maxHeight * 0.92f
        val cardWidth = cardHeight * 0.78f

        HorizontalPager(
            state = pagerState,
            pageSize = PageSize.Fixed(cardWidth),
            contentPadding = PaddingValues(horizontal = (maxWidth - cardWidth) / 2),
            pageSpacing = 10.dp,
            verticalAlignment = Alignment.CenterVertically,
            key = { games.getOrNull(it)?.packageName ?: it },
            modifier = Modifier.fillMaxSize(),
        ) { page ->
            val game = games.getOrNull(page) ?: return@HorizontalPager

            GameCard(
                game = game,
                // 0 = di tengah, negatif = kiri, positif = kanan
                offset = { (page - pagerState.currentPage) - pagerState.currentPageOffsetFraction },
                bob = { bob.value },
                modifier = Modifier.fillMaxWidth().height(cardHeight),
                onClick = {
                    if (page == pagerState.currentPage) {
                        onLaunch(game.packageName)
                    } else {
                        sfx.play(Sfx.SELECT)
                        scope.launch { pagerState.animateScrollToPage(page) }
                    }
                },
            )
        }
    }
}

@Composable
private fun GameCard(
    game: GameApp,
    offset: () -> Float,
    bob: () -> Float,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(30.dp)
    val iconShape = RoundedCornerShape(22.dp)
    val density = LocalDensity.current.density

    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val press = animateFloatAsState(
        targetValue = if (pressed) 0.95f else 1f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = 500f),
        label = "press",
    )

    Box(
        modifier
            .graphicsLayer {
                val o = offset().coerceIn(-1.5f, 1.5f)
                val d = o.absoluteValue.coerceAtMost(1f)
                val s = lerp(1f, 0.8f, d) * press.value
                scaleX = s
                scaleY = s
                rotationY = o.coerceIn(-1f, 1f) * TILT_DEG
                cameraDistance = 16f * density
                alpha = lerp(1f, 0.55f, d)
                translationY = bob() * (1f - d) * 5f * density // melayang halus
            }
            .drawBehind {
                // Cahaya warna game di belakang kartu
                drawRoundRect(
                    brush = Brush.radialGradient(
                        listOf(game.accent.copy(alpha = 0.45f), Color.Transparent),
                        radius = size.maxDimension * 0.85f,
                    ),
                    topLeft = Offset(-size.width * 0.15f, -size.height * 0.08f),
                    size = Size(size.width * 1.3f, size.height * 1.2f),
                    cornerRadius = CornerRadius(80f),
                )
            }
            .clip(shape)
            .background(game.accent)
            .clickable(interactionSource = interaction, indication = null) { onClick() }
    ) {
        // Latar: logo di-zoom, bergeser pelan (parallax)
        Image(
            bitmap = game.backdrop,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            filterQuality = FilterQuality.High,
            colorFilter = Vivid,
            modifier = Modifier.fillMaxSize().graphicsLayer {
                val s = offset().coerceIn(-1f, 1f)
                scaleX = 1.3f
                scaleY = 1.3f
                translationX = -s * size.width * 0.12f
            },
        )
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(
                    0f to Color.Black.copy(alpha = 0f),
                    0.5f to Color.Black.copy(alpha = 0.15f),
                    1f to Color.Black.copy(alpha = 0.78f),
                )
            )
        )
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(
                    0f to Color.White.copy(alpha = 0.16f),
                    0.4f to Color.Transparent,
                )
            )
        )
        Box(
            Modifier.fillMaxSize().border(
                1.dp,
                Brush.linearGradient(listOf(Color.White.copy(alpha = 0.5f), Color.White.copy(alpha = 0.04f))),
                shape,
            )
        )

        Column(
            Modifier.fillMaxSize().padding(horizontal = 18.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Box(
                Modifier.size(96.dp).drawBehind {
                    val r = size.width * 0.95f
                    drawCircle(
                        brush = Brush.radialGradient(
                            listOf(game.accent.copy(alpha = 0.75f), Color.Transparent),
                            radius = r,
                        ),
                        radius = r,
                    )
                    drawCircle(
                        color = Color.White.copy(alpha = 0.22f),
                        radius = size.width * 0.62f,
                        style = Stroke(width = 1.dp.toPx()),
                    )
                },
                contentAlignment = Alignment.Center,
            ) {
                Image(
                    bitmap = game.icon,
                    contentDescription = game.label,
                    modifier = Modifier
                        .size(80.dp)
                        .shadow(10.dp, iconShape)
                        .clip(iconShape)
                        .border(1.dp, Color.White.copy(alpha = 0.4f), iconShape),
                )
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = game.label,
                    color = Color.White,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Black,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(6.dp).clip(CircleShape).background(Color.White))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = game.genre,
                        color = Color.White.copy(alpha = 0.85f),
                        fontSize = 11.sp,
                        letterSpacing = 0.8.sp,
                    )
                }
            }

            PlayButton(game.accent)
        }
    }
}

@Composable
private fun PlayButton(accent: Color) {
    val ink = lerpColor(accent, Color.Black, 0.5f)
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(50))
            .background(Color.White)
            .padding(vertical = 11.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Canvas(Modifier.size(11.dp)) {
            val p = Path().apply {
                moveTo(0f, 0f)
                lineTo(size.width, size.height / 2f)
                lineTo(0f, size.height)
                close()
            }
            drawPath(p, ink)
        }
        Spacer(Modifier.width(8.dp))
        Text("MULAI", color = ink, fontWeight = FontWeight.Black, fontSize = 13.sp, letterSpacing = 2.sp)
    }
}
