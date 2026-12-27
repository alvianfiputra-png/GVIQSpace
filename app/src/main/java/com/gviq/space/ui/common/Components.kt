package com.gviq.space.ui.common

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import com.gviq.space.audio.LocalSoundFx
import com.gviq.space.audio.Sfx
import com.gviq.space.i18n.LocalStrings
import com.gviq.space.ui.theme.BlueLight
import com.gviq.space.ui.theme.BlueMid
import com.gviq.space.ui.theme.NavyDeep
import com.gviq.space.ui.theme.TextSecondary
import kotlin.math.roundToInt

/** Latar statis premium dengan ambient glow halus untuk Pengaturan, Statistik, dan Kelola game. */
@Composable
fun StaticBackground() {
    Canvas(Modifier.fillMaxSize()) {
        drawRect(Brush.verticalGradient(listOf(Color(0xFF071120), Color(0xFF0B1F3F), NavyDeep)))
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(BlueMid.copy(alpha = 0.18f), Color.Transparent),
                center = Offset(size.width * 0.14f, size.height * 0.08f),
                radius = size.maxDimension * 0.46f,
            ),
            radius = size.maxDimension * 0.46f,
            center = Offset(size.width * 0.14f, size.height * 0.08f),
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(BlueLight.copy(alpha = 0.09f), Color.Transparent),
                center = Offset(size.width * 0.88f, size.height * 0.92f),
                radius = size.maxDimension * 0.42f,
            ),
            radius = size.maxDimension * 0.42f,
            center = Offset(size.width * 0.88f, size.height * 0.92f),
        )
    }
}

@Composable
fun GlassIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    playClick: Boolean = true,
    content: @Composable () -> Unit,
) {
    val sfx = LocalSoundFx.current
    Box(
        modifier
            .size(38.dp)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.08f))
            .border(
                1.dp,
                Brush.linearGradient(
                    listOf(Color.White.copy(alpha = 0.24f), Color.White.copy(alpha = 0.06f)),
                ),
                CircleShape,
            )
            .clickable {
                if (playClick) sfx?.play(Sfx.CLICK)
                onClick()
            },
        contentAlignment = Alignment.Center,
    ) { content() }
}

@Composable
fun ScreenTopBar(title: String, onBack: () -> Unit, trailing: (@Composable () -> Unit)? = null) {
    val s = LocalStrings.current
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        GlassIconButton(onClick = onBack) {
            Icon(
                Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = s.back,
                tint = Color.White,
                modifier = Modifier.size(19.dp),
            )
        }
        Spacer(Modifier.width(12.dp))
        Text(
            title,
            color = Color.White,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.3.sp,
            modifier = Modifier.weight(1f),
        )
        trailing?.invoke()
    }
}

@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text.uppercase(),
        color = BlueLight,
        fontSize = 10.5.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 1.5.sp,
        modifier = modifier.padding(start = 4.dp, top = 12.dp, bottom = 5.dp),
    )
}

@Composable
fun GlassCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val shape = RoundedCornerShape(18.dp)
    Column(
        modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Color.White.copy(alpha = 0.055f))
            .border(
                1.dp,
                Brush.linearGradient(
                    listOf(Color.White.copy(alpha = 0.14f), Color.White.copy(alpha = 0.04f)),
                ),
                shape,
            )
            .padding(vertical = 4.dp),
        content = content,
    )
}

@Composable
fun CardDivider() {
    Box(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp)
            .height(0.5.dp)
            .background(Color.White.copy(alpha = 0.08f)),
    )
}

@Composable
fun SmallLabel(text: String) {
    Text(
        text = text,
        color = TextSecondary,
        fontSize = 11.5.sp,
        fontWeight = FontWeight.Medium,
        modifier = Modifier.padding(start = 14.dp, top = 10.dp, bottom = 2.dp),
    )
}

@Composable
fun ToggleRow(
    title: String,
    subtitle: String? = null,
    checked: Boolean,
    onChange: (Boolean) -> Unit,
) {
    val sfx = LocalSoundFx.current
    Row(
        Modifier
            .fillMaxWidth()
            .clickable {
                sfx?.play(Sfx.CLICK)
                onChange(!checked)
            }
            .padding(horizontal = 14.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium)
            if (subtitle != null) {
                Spacer(Modifier.height(1.dp))
                Text(subtitle, color = TextSecondary, fontSize = 11.5.sp, lineHeight = 15.sp)
            }
        }
        Spacer(Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = {
                sfx?.play(Sfx.CLICK)
                onChange(it)
            },
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = BlueMid,
                uncheckedThumbColor = TextSecondary,
                uncheckedTrackColor = Color.White.copy(alpha = 0.08f),
                uncheckedBorderColor = Color.White.copy(alpha = 0.22f),
            ),
        )
    }
}

@Composable
fun SliderRow(
    title: String,
    value: Int,
    valueRange: IntRange,
    unit: String = "%",
    stepSize: Int = 5,
    onValueChange: (Int) -> Unit,
    onValueChangeFinished: (() -> Unit)? = null,
) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 6.dp)) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(title, color = Color.White, fontSize = 13.5.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
            Text(
                "$value$unit",
                color = BlueLight,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(BlueLight.copy(alpha = 0.12f))
                    .padding(horizontal = 8.dp, vertical = 2.dp),
            )
        }
        Slider(
            value = value.toFloat(),
            onValueChange = { raw ->
                val snapped = ((raw / stepSize).roundToInt() * stepSize)
                    .coerceIn(valueRange.first, valueRange.last)
                if (snapped != value) onValueChange(snapped)
            },
            onValueChangeFinished = onValueChangeFinished,
            valueRange = valueRange.first.toFloat()..valueRange.last.toFloat(),
            colors = SliderDefaults.colors(
                thumbColor = Color.White,
                activeTrackColor = BlueLight,
                inactiveTrackColor = Color.White.copy(alpha = 0.12f),
            ),
            modifier = Modifier.height(28.dp),
        )
    }
}

@Composable
fun ChipToggle(
    text: String,
    selected: Boolean,
    playClick: Boolean = true,
    onClick: () -> Unit,
) {
    val sfx = LocalSoundFx.current
    val shape = RoundedCornerShape(50)
    val fill = if (selected) {
        Brush.horizontalGradient(listOf(BlueMid, BlueLight.copy(alpha = 0.85f)))
    } else {
        SolidColor(Color.White.copy(alpha = 0.07f))
    }
    Text(
        text = text,
        color = if (selected) Color.White else TextSecondary,
        fontSize = 12.sp,
        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
        modifier = Modifier
            .clip(shape)
            .background(fill)
            .border(
                1.dp,
                if (selected) BlueLight.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.08f),
                shape,
            )
            .clickable {
                if (playClick) sfx?.play(Sfx.CLICK)
                onClick()
            }
            .padding(horizontal = 13.dp, vertical = 6.dp),
    )
}

@Composable
fun SegmentRow(options: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    Row(
        Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        options.forEachIndexed { i, label -> ChipToggle(label, i == selected) { onSelect(i) } }
    }
}

@Composable
fun AppIcon(packageName: String, size: Dp, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val bitmap = remember(packageName) {
        runCatching {
            context.packageManager.getApplicationIcon(packageName).toBitmap(96, 96).asImageBitmap()
        }.getOrNull()
    }
    if (bitmap != null) {
        Image(
            bitmap = bitmap,
            contentDescription = null,
            modifier = modifier
                .size(size)
                .clip(RoundedCornerShape(size * 0.24f))
                .border(0.5.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(size * 0.24f)),
        )
    } else {
        Box(modifier.size(size).clip(RoundedCornerShape(size * 0.24f)).background(Color.White.copy(alpha = 0.1f)))
    }
}

@Composable
fun BarChartIcon(tint: Color, modifier: Modifier = Modifier.size(19.dp)) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val barW = w * 0.24f
        val r = CornerRadius(barW / 2f)
        drawRoundRect(tint, Offset(w * 0.04f, h * 0.55f), Size(barW, h * 0.45f), r)
        drawRoundRect(tint, Offset(w * 0.38f, h * 0.28f), Size(barW, h * 0.72f), r)
        drawRoundRect(tint, Offset(w * 0.72f, h * 0.02f), Size(barW, h * 0.98f), r)
    }
}

@Composable
fun GamepadIcon(tint: Color, modifier: Modifier = Modifier.size(19.dp, 13.dp)) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val stroke = w * 0.07f
        drawRoundRect(
            color = tint,
            topLeft = Offset(stroke / 2f, stroke / 2f),
            size = Size(w - stroke, h - stroke),
            cornerRadius = CornerRadius(h * 0.45f),
            style = Stroke(width = stroke),
        )
        val cx = w * 0.28f
        val cy = h * 0.5f
        val a = h * 0.2f
        drawLine(tint, Offset(cx - a, cy), Offset(cx + a, cy), strokeWidth = stroke, cap = StrokeCap.Round)
        drawLine(tint, Offset(cx, cy - a), Offset(cx, cy + a), strokeWidth = stroke, cap = StrokeCap.Round)
        drawCircle(tint, radius = w * 0.05f, center = Offset(w * 0.68f, cy - h * 0.16f))
        drawCircle(tint, radius = w * 0.05f, center = Offset(w * 0.78f, cy + h * 0.16f))
    }
}
