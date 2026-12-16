package com.gviq.space.ui.splash

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gviq.space.ui.common.GviqLogo
import com.gviq.space.ui.common.WaveBackground
import com.gviq.space.ui.theme.BlueLight
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun SplashScreen() {
    val logoScale = remember { Animatable(0.55f) }
    val logoAlpha = remember { Animatable(0f) }
    val textAlpha = remember { Animatable(0f) }
    val spacing = remember { Animatable(20f) }

    LaunchedEffect(Unit) {
        launch { logoAlpha.animateTo(1f, tween(450)) }
        launch { logoScale.animateTo(1f, spring(dampingRatio = 0.5f, stiffness = 180f)) }
        delay(420)
        launch { textAlpha.animateTo(1f, tween(600)) }
        launch { spacing.animateTo(8f, tween(900, easing = FastOutSlowInEasing)) }
    }

    val transition = rememberInfiniteTransition(label = "splash")
    val ripple = transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2_400, easing = LinearEasing)),
        label = "ripple",
    )
    val shimmer = transition.animateFloat(
        initialValue = -0.4f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1_400, easing = LinearEasing)),
        label = "shimmer",
    )

    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        WaveBackground(accent = BlueLight)

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.size(150.dp), contentAlignment = Alignment.Center) {
                Canvas(Modifier.fillMaxSize()) {
                    for (i in 0..1) {
                        val p = (ripple.value + i * 0.5f) % 1f
                        drawCircle(
                            color = BlueLight.copy(alpha = (1f - p) * 0.35f),
                            radius = size.minDimension / 2f * (0.55f + 0.45f * p),
                            style = Stroke(width = 2.dp.toPx()),
                        )
                    }
                }
                GviqLogo(
                    logoSize = 96.dp,
                    modifier = Modifier.graphicsLayer {
                        scaleX = logoScale.value
                        scaleY = logoScale.value
                        alpha = logoAlpha.value
                    },
                )
            }

            Spacer(Modifier.height(10.dp))
            Text(
                text = "GVIQ SPACE",
                style = TextStyle(
                    brush = Brush.horizontalGradient(listOf(BlueLight, Color.White)),
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = spacing.value.sp,
                ),
                modifier = Modifier.graphicsLayer { alpha = textAlpha.value },
            )

            Spacer(Modifier.height(16.dp))
            Canvas(Modifier.width(120.dp).height(3.dp).clip(RoundedCornerShape(50))) {
                val r = CornerRadius(size.height / 2f)
                drawRoundRect(Color.White.copy(alpha = 0.10f), cornerRadius = r)
                val barW = size.width * 0.4f
                val x = shimmer.value * size.width
                drawRoundRect(
                    brush = Brush.horizontalGradient(
                        listOf(Color.Transparent, BlueLight, Color.Transparent),
                        startX = x,
                        endX = x + barW,
                    ),
                    topLeft = Offset(x, 0f),
                    size = Size(barW, size.height),
                    cornerRadius = r,
                )
            }
        }
    }
}
