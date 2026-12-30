package com.gviq.space.ui.stats

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.gviq.space.data.AppItem
import com.gviq.space.data.GameStat
import com.gviq.space.i18n.LocalStrings
import com.gviq.space.system.Permissions
import com.gviq.space.ui.common.AppIcon
import com.gviq.space.ui.common.ChipToggle
import com.gviq.space.ui.common.GlassCard
import com.gviq.space.ui.common.ScreenTopBar
import com.gviq.space.ui.common.StaticBackground
import com.gviq.space.ui.theme.BlueLight
import com.gviq.space.ui.theme.BlueMid
import com.gviq.space.ui.theme.TextSecondary
import java.time.LocalDate
import java.time.format.TextStyle as DayStyle

private data class SimpleStatRow(
    val pkg: String,
    val ms: Long,
    val avgFps: Int?,
    val peakTempC: Float?,
)

@Composable
fun StatsScreen(
    stats: Map<String, GameStat>,
    apps: List<AppItem>,
    onBack: () -> Unit,
) {
    val s = LocalStrings.current
    val context = LocalContext.current
    var range by remember { mutableIntStateOf(0) } // 0 = 7 hari, 1 = semua
    var tick by remember { mutableIntStateOf(0) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { tick++ }
    val usageOk = remember(tick) { Permissions.hasUsageAccess(context) }

    val labels = remember(apps) { apps.associate { it.packageName to it.label } }
    val today = remember { LocalDate.now().toEpochDay() }

    val dayTotals = (0..6).map { i ->
        stats.values.fold(0L) { acc, st -> acc + (st.days[today - 6 + i]?.ms ?: 0L) }
    }
    val dayLabels = (0..6).map { i ->
        LocalDate.now().minusDays((6 - i).toLong())
            .dayOfWeek.getDisplayName(DayStyle.NARROW, s.locale)
    }

    val rows = remember(stats, range) {
        stats.map { (pkg, st) ->
            val ms = if (range == 0) {
                (0..6).fold(0L) { acc, i -> acc + (st.days[today - 6 + i]?.ms ?: 0L) }
            } else {
                st.total
            }
            SimpleStatRow(pkg, ms, st.avgFps, st.peakTempC)
        }.filter { it.ms > 0L }.sortedByDescending { it.ms }
    }
    val totalMs = rows.fold(0L) { acc, r -> acc + r.ms }
    val totalSessions = remember(stats, range) {
        stats.values.fold(0) { acc, st ->
            acc + if (range == 0) {
                (0..6).fold(0) { dAcc, i -> dAcc + (st.days[today - 6 + i]?.sessions ?: 0) }
            } else {
                st.sessions
            }
        }
    }
    val maxMs = (rows.firstOrNull()?.ms ?: 1L).coerceAtLeast(1L)

    Box(Modifier.fillMaxSize()) {
        StaticBackground()
        Column(Modifier.fillMaxSize().displayCutoutPadding()) {
            // Top bar bersih dengan filter langsung di sisi kanan
            ScreenTopBar(
                title = s.statsTitle,
                onBack = onBack,
                trailing = {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ChipToggle(s.range7, range == 0) { range = 0 }
                        ChipToggle(s.rangeAll, range == 1) { range = 1 }
                    }
                },
            )

            Row(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(start = 22.dp, end = 22.dp, top = 4.dp, bottom = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                // ---- Kiri: ringkas & minimalis (Total + Sesi + 7 bar kecil) ----
                Column(
                    Modifier.weight(0.36f).fillMaxHeight(),
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    GlassCard {
                        Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                            Text(s.totalTime.uppercase(), color = TextSecondary, fontSize = 10.5.sp, letterSpacing = 1.2.sp)
                            Spacer(Modifier.height(2.dp))
                            Text(
                                s.duration(totalMs),
                                color = Color.White,
                                fontSize = 30.sp,
                                fontWeight = FontWeight.Black,
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "$totalSessions ${s.sessionsLabel.lowercase()}",
                                color = BlueLight,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                            )
                        }
                    }

                    GlassCard {
                        Text(
                            s.last7Days.uppercase(),
                            color = TextSecondary,
                            fontSize = 10.sp,
                            letterSpacing = 1.1.sp,
                            modifier = Modifier.padding(start = 14.dp, top = 8.dp, bottom = 4.dp),
                        )
                        MinimalWeekChart(dayTotals, dayLabels)
                    }

                    if (!usageOk) {
                        Text(
                            s.statsNote,
                            color = Color(0xFFFFB74D),
                            fontSize = 11.sp,
                            modifier = Modifier.padding(horizontal = 4.dp),
                        )
                    }
                }

                // ---- Kanan: daftar game bersih & mudah dibaca ----
                Box(Modifier.weight(0.64f).fillMaxHeight()) {
                    if (rows.isEmpty()) {
                        Box(
                            Modifier
                                .fillMaxSize()
                                .clip(RoundedCornerShape(18.dp))
                                .background(Color.White.copy(alpha = 0.04f))
                                .border(1.dp, Color.White.copy(alpha = 0.07f), RoundedCornerShape(18.dp)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(s.noStats, color = TextSecondary, fontSize = 14.sp)
                        }
                    } else {
                        GlassCard(Modifier.fillMaxSize()) {
                            LazyColumn(
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                items(rows, key = { it.pkg }) { row ->
                                    SimpleGameRow(
                                        name = labels[row.pkg] ?: row.pkg,
                                        pkg = row.pkg,
                                        duration = s.duration(row.ms),
                                        avgFps = row.avgFps,
                                        peakTempC = row.peakTempC,
                                        fraction = row.ms.toFloat() / maxMs,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MinimalWeekChart(values: List<Long>, labels: List<String>) {
    val maxValue = (values.maxOrNull() ?: 0L).coerceAtLeast(1L)
    val lastIdx = values.lastIndex
    Row(
        Modifier
            .fillMaxWidth()
            .height(92.dp)
            .padding(horizontal = 14.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        values.forEachIndexed { i, v ->
            val isToday = i == lastIdx
            val targetH = if (v <= 0L) 3.dp else maxOf(6.dp, 58.dp * (v.toFloat() / maxValue))
            val barH by animateDpAsState(targetH, tween(320), label = "bar$i")
            Column(
                Modifier.weight(1f).fillMaxHeight(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Bottom,
            ) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(barH)
                        .clip(RoundedCornerShape(50))
                        .background(
                            when {
                                v <= 0L -> Color.White.copy(alpha = 0.10f)
                                isToday -> BlueLight
                                else -> BlueMid.copy(alpha = 0.85f)
                            },
                        ),
                )
                Spacer(Modifier.height(5.dp))
                Text(
                    labels[i],
                    color = if (isToday) BlueLight else TextSecondary.copy(alpha = 0.8f),
                    fontSize = 10.sp,
                    fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun SimpleGameRow(
    name: String,
    pkg: String,
    duration: String,
    avgFps: Int?,
    peakTempC: Float?,
    fraction: Float,
) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AppIcon(pkg, 36.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    name,
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (avgFps != null) {
                    Spacer(Modifier.width(6.dp))
                    Text(
                        "${avgFps}fps",
                        color = Color(0xFF69F0AE),
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                if (peakTempC != null) {
                    Spacer(Modifier.width(6.dp))
                    Text(
                        "${peakTempC.toInt()}°",
                        color = Color(0xFFFFB74D),
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                Spacer(Modifier.width(10.dp))
                Text(duration, color = BlueLight, fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(6.dp))
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Color.White.copy(alpha = 0.08f)),
            ) {
                Box(
                    Modifier
                        .fillMaxWidth(fraction.coerceIn(0.03f, 1f))
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(50))
                        .background(Brush.horizontalGradient(listOf(BlueMid, BlueLight))),
                )
            }
        }
    }
}
