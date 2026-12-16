package com.gviq.space.ui.home

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp

@Composable
fun PageIndicator(count: Int, current: Int, accent: Color, modifier: Modifier = Modifier) {
    if (count <= 1) return
    val window = 7
    val start = (current - window / 2).coerceIn(0, (count - window).coerceAtLeast(0))
    val end = minOf(count, start + window)

    Row(
        modifier,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        for (i in start until end) Dot(active = i == current, accent = accent)
    }
}

@Composable
private fun Dot(active: Boolean, accent: Color) {
    val width by animateDpAsState(if (active) 22.dp else 6.dp, label = "dotWidth")
    Box(
        Modifier
            .height(6.dp)
            .width(width)
            .clip(CircleShape)
            .background(if (active) lerp(accent, Color.White, 0.55f) else Color.White.copy(alpha = 0.25f))
    )
}
