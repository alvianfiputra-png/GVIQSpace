package com.gviq.space.ui.home

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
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
import com.gviq.space.data.GameStat
import com.gviq.space.i18n.LocalStrings
import com.gviq.space.ui.common.rememberPowerSaveMode
import kotlin.math.absoluteValue
import kotlinx.coroutines.launch
import androidx.compose.ui.graphics.lerp as lerpColor

private const val TILT_DEG = 34f
private val Vivid = ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(1.32f) })

@Composable
fun GameCarousel(
    games: List<GameApp>,
    playStats: Map<String, GameStat>,
    pagerState: PagerState,
    sfx: SoundFx,
    tilt: Boolean,
    launchingPkg: String?,
    onLaunch: (String) -> Unit,
    onLongPress: (GameApp) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scope = rememberCoroutineScope()
    val powerSave = rememberPowerSaveMode()

    // Matikan animasi bob saat mode hemat daya aktif agar lebih irit baterai
    val bob: State<Float> = if (powerSave || launchingPkg != null) {
        remember { mutableFloatStateOf(0f) }
    } else {
        rememberInfiniteTransition(label = "bob").animateFloat(
            initialValue = -1f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                tween(3_200, easing = FastOutSlowInEasing),
                RepeatMode.Reverse,
            ),
            label = "bobY",
        )
    }

    BoxWithConstraints(modifier.fillMaxWidth()) {
        val cardHeight = (maxHeight * 0.94f).coerceAtLeast(180.dp)
        val cardWidth = (cardHeight * 0.78f).coerceAtMost(maxWidth * 0.44f)

        HorizontalPager(
            state = pagerState,
            pageSize = PageSize.Fixed(cardWidth),
            contentPadding = PaddingValues(horizontal = (maxWidth - cardWidth) / 2),
            pageSpacing = 12.dp,
            verticalAlignment = Alignment.CenterVertically,
            key = { games.getOrNull(it)?.packageName ?: it },
            modifier = Modifier.fillMaxSize(),
        ) { page ->
            val game = games.getOrNull(page) ?: return@HorizontalPager
            val playedMs = playStats[game.packageName]?.total ?: 0L
            val isLaunching = launchingPkg == game.packageName
            val otherLaunching = launchingPkg != null && !isLaunching

            GameCard(
                game = game,
                playedMs = playedMs,
                peakTempC = playStats[game.packageName]?.peakTempC,
                tilt = tilt,
                isLaunching = isLaunching,
                otherLaunching = otherLaunching,
                offset = { (page - pagerState.currentPage) - pagerState.currentPageOffsetFraction },
                bob = { bob.value },
                modifier = Modifier.fillMaxWidth().height(cardHeight),
                onClick = {
                    if (page == pagerState.currentPage) {
                        onLaunch(game.packageName)
                    } else {
                        sfx.play(Sfx.CLICK)
                        scope.launch { pagerState.animateScrollToPage(page) }
                    }
                },
                onLongPress = { onLongPress(game) },
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun GameCard(
    game: GameApp,
    playedMs: Long,
    peakTempC: Float?,
    tilt: Boolean,
    isLaunching: Boolean,
    otherLaunching: Boolean,
    offset: () -> Float,
    bob: () -> Float,
    modifier: Modifier,
    onClick: () -> Unit,
    onLongPress: () -> Unit,
) {
    val s = LocalStrings.current
    val shape = RoundedCornerShape(28.dp)
    val iconShape = RoundedCornerShape(20.dp)
    val density = LocalDensity.current.density

    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val press = animateFloatAsState(
        targetValue = if (pressed) 0.94f else 1f,
        animationSpec = spring(dampingRatio = 0.58f, stiffness = 500f),
        label = "press",
    )
    val launchScale = animateFloatAsState(
        targetValue = if (isLaunching) 1.14f else if (otherLaunching) 0.88f else 1f,
        animationSpec = tween(260, easing = FastOutSlowInEasing),
        label = "launchScale",
    )
    val launchAlpha = animateFloatAsState(
        targetValue = if (otherLaunching) 0.18f else 1f,
        animationSpec = tween(220),
        label = "launchAlpha",
    )

    Box(
        modifier
            .graphicsLayer {
                val o = offset().coerceIn(-1.5f, 1.5f)
                val d = o.absoluteValue.coerceAtMost(1f)
                val scale = lerp(1f, 0.80f, d) * press.value * launchScale.value
                scaleX = scale
                scaleY = scale
                rotationY = if (tilt && !isLaunching) o.coerceIn(-1f, 1f) * TILT_DEG else 0f
                cameraDistance = 16f * density
                alpha = lerp(1f, 0.52f, d) * launchAlpha.value
                translationY = bob() * (1f - d) * 4.5f * density
                shadowElevation = lerp(24f, 4f, d) * density
                this.shape = shape
                clip = false
            }
            .drawBehind {
                val d = offset().absoluteValue.coerceAtMost(1f)
                if (d < 0.7f || isLaunching) {
                    val glowAlpha = if (isLaunching) 0.65f else (1f - d / 0.7f) * 0.42f
                    drawRoundRect(
                        brush = Brush.radialGradient(
                            colors = listOf(game.accent.copy(alpha = glowAlpha), Color.Transparent),
                            radius = size.maxDimension * (if (isLaunching) 0.82f else 0.68f),
                        ),
                        size = size,
                    )
                }
            }
            .clip(shape)
            .background(game.accent)
            .combinedClickable(
                interactionSource = interaction,
                indication = null,
                onLongClick = onLongPress,
                onClick = onClick,
            ),
    ) {
        Image(
            bitmap = game.backdrop,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            filterQuality = FilterQuality.High,
            colorFilter = Vivid,
            modifier = Modifier.fillMaxSize().graphicsLayer {
                val shift = offset().coerceIn(-1f, 1f)
                scaleX = 1.32f
                scaleY = 1.32f
                translationX = -shift * size.width * 0.12f
            },
        )
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(
                    0f to Color.Black.copy(alpha = 0.08f),
                    0.45f to Color.Black.copy(alpha = 0.18f),
                    1f to Color.Black.copy(alpha = 0.86f),
                ),
            ),
        )
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(
                    0f to Color.White.copy(alpha = 0.18f),
                    0.36f to Color.Transparent,
                ),
            ),
        )
        Box(
            Modifier.fillMaxSize().border(
                if (isLaunching) 1.8.dp else 1.2.dp,
                Brush.linearGradient(
                    listOf(
                        Color.White.copy(alpha = if (isLaunching) 0.85f else 0.58f),
                        game.accent.copy(alpha = if (isLaunching) 0.7f else 0.35f),
                        Color.White.copy(alpha = 0.08f),
                    ),
                ),
                shape,
            ),
        )

        // Badge durasi & suhu puncak di pojok kanan atas
        if (playedMs > 0L) {
            Row(
                Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 12.dp, end = 12.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Color.Black.copy(alpha = 0.44f))
                    .border(0.8.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(50))
                    .padding(horizontal = 8.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Text(
                    text = s.durationShort(playedMs),
                    color = Color.White.copy(alpha = 0.94f),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.4.sp,
                )
                if (peakTempC != null && peakTempC > 0f) {
                    Text(
                        text = "· ${peakTempC.toInt()}°",
                        color = Color(0xFFFFB74D),
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }

        Column(
            Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Box(
                Modifier.size(88.dp).drawBehind {
                    val r = size.width * 0.95f
                    drawCircle(
                        brush = Brush.radialGradient(
                            listOf(game.accent.copy(alpha = 0.80f), Color.Transparent),
                            radius = r,
                        ),
                        radius = r,
                    )
                    drawCircle(
                        color = Color.White.copy(alpha = 0.24f),
                        radius = size.width * 0.60f,
                        style = Stroke(width = 1.dp.toPx()),
                    )
                },
                contentAlignment = Alignment.Center,
            ) {
                Image(
                    bitmap = game.icon,
                    contentDescription = game.label,
                    modifier = Modifier
                        .size(72.dp)
                        .shadow(12.dp, iconShape)
                        .clip(iconShape)
                        .border(1.2.dp, Color.White.copy(alpha = 0.48f), iconShape),
                )
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = game.label,
                    color = Color.White,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Black,
                    textAlign = TextAlign.Center,
                    lineHeight = 21.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(6.dp))
                Row(
                    Modifier
                        .clip(RoundedCornerShape(50))
                        .background(Color.White.copy(alpha = 0.14f))
                        .border(0.6.dp, Color.White.copy(alpha = 0.20f), RoundedCornerShape(50))
                        .padding(horizontal = 9.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        Modifier
                            .size(5.dp)
                            .clip(CircleShape)
                            .background(lerpColor(game.accent, Color.White, 0.55f)),
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = game.genre,
                        color = Color.White.copy(alpha = 0.92f),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.6.sp,
                    )
                }
            }

            PlayButton(game.accent, s.start, isLaunching)
        }
    }
}

@Composable
private fun PlayButton(accent: Color, label: String, launching: Boolean) {
    val ink = lerpColor(accent, Color.Black, 0.55f)
    val tint = lerpColor(accent, Color.White, 0.84f)
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(50))
            .background(
                if (launching) Brush.horizontalGradient(listOf(Color.White, Color(0xFF4FC3F7), Color.White))
                else Brush.horizontalGradient(listOf(Color.White, tint, Color.White)),
            )
            .border(1.dp, Color.White.copy(alpha = 0.92f), RoundedCornerShape(50))
            .padding(vertical = 10.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Canvas(Modifier.size(10.dp)) {
            val p = Path().apply {
                moveTo(0f, 0f)
                lineTo(size.width, size.height / 2f)
                lineTo(0f, size.height)
                close()
            }
            drawPath(p, ink)
        }
        Spacer(Modifier.width(7.dp))
        Text(label, color = ink, fontWeight = FontWeight.Black, fontSize = 12.5.sp, letterSpacing = 2.sp)
    }
}
