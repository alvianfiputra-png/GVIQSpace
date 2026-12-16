package com.gviq.space.ui.common

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import com.gviq.space.ui.theme.BlueLight
import com.gviq.space.ui.theme.BlueMid
import com.gviq.space.ui.theme.NavyDeep
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun GviqLogo(logoSize: Dp, modifier: Modifier = Modifier) {
    Canvas(modifier.size(logoSize)) {
        val w = size.width

        fun hex(radius: Float) = Path().apply {
            for (i in 0..5) {
                val a = Math.toRadians((60 * i - 90).toDouble())
                val x = w / 2 + radius * cos(a).toFloat()
                val y = w / 2 + radius * sin(a).toFloat()
                if (i == 0) moveTo(x, y) else lineTo(x, y)
            }
            close()
        }

        val outer = hex(w * 0.46f)
        val inner = hex(w * 0.37f)
        val diag = Offset(w, w)

        drawPath(
            outer,
            Brush.linearGradient(
                listOf(BlueMid.copy(alpha = 0.55f), NavyDeep.copy(alpha = 0.2f)),
                Offset.Zero,
                diag,
            ),
        )
        drawPath(outer, BlueLight.copy(alpha = 0.18f), style = Stroke(w * 0.12f, join = StrokeJoin.Round))
        drawPath(
            outer,
            Brush.linearGradient(listOf(Color.White, BlueLight, BlueMid), Offset.Zero, diag),
            style = Stroke(w * 0.05f, join = StrokeJoin.Round),
        )
        drawPath(inner, Color.White.copy(alpha = 0.25f), style = Stroke(w * 0.012f, join = StrokeJoin.Round))

        val bolt = Path().apply {
            moveTo(w * 0.56f, w * 0.20f)
            lineTo(w * 0.32f, w * 0.54f)
            lineTo(w * 0.47f, w * 0.54f)
            lineTo(w * 0.42f, w * 0.80f)
            lineTo(w * 0.68f, w * 0.45f)
            lineTo(w * 0.52f, w * 0.45f)
            close()
        }
        drawPath(bolt, BlueLight.copy(alpha = 0.35f), style = Stroke(w * 0.06f, join = StrokeJoin.Round))
        drawPath(bolt, Brush.verticalGradient(listOf(Color.White, BlueLight)))
    }
}
