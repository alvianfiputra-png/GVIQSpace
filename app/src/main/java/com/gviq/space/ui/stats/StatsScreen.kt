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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import com.gviq.space.ui.common.GlassCard
import com.gviq.space.ui.common.ScreenTopBar
import com.gviq.space.ui.common.SegmentRow
import com.gviq.space.ui.common.StaticBackground
import com.gviq.space.ui.theme.BlueLight
import com.gviq.space.ui.theme.BlueMid
import com.gviq.space.ui.theme.TextSecondary
import java.time.LocalDate
import java.time.format.TextStyle as DayStyle

private data class StatRow(val pkg: String, val ms: Long, val sessions: Int, val last: Long)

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
        LocalDate.now().minusDays((6 - i).toLong()).dayOfWeek.getDisplayName(DayStyle.SHORT, s.locale)
    }

    val rows = remember(stats, range) {
        stats.map { (pkg, st) ->
            if (range == 0) {
                val inRange = (0..6).map { i -> st.days[today - 6 + i] }
                StatRow(
                    pkg,
                    inRange.fold(0L) { acc, d -> acc + (d?.ms ?: 0L) },
                    inRange.fold(0) { acc, d -> acc + (d?.sessions ?: 0) },
                    st.last,
                )
            } else {
                StatRow(pkg, st.total, st.sessions, st.last)
            }
        }.filter { it.ms > 0L }.sortedByDescending { it.ms }
    }
    val totalMs = rows.fold(0L) { acc, r -> acc + r.ms }
    val totalSessions = rows.fold(0) { acc, r -> acc + r.sessions }
    val topName = rows.firstOrNull()?.let { labels[it.pkg] ?: it.pkg } ?: "—"
    val maxMs = (rows.firstOrNull()?.ms ?: 1L).coerceAtLeast(1L)

    Box(Modifier.fillMaxSize()) {
        StaticBackground()
        Column(Modifier.fillMaxSize().displayCutoutPadding()) {
            ScreenTopBar(s.statsTitle, onBack)

            Row(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                // ---- kiri: ringkasan dan grafik ----
                Column(
                    Modifier
                        .weight(0.43f)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState()),
                ) {
                    SegmentRow(listOf(s.range7, s.rangeAll), range) { range = it }
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SummaryCard(s.totalTime, s.duration(totalMs), Modifier.weight(1f))
                        SummaryCard(s.sessionsLabel, totalSessions.toString(), Modifier.weight(1f))
                    }
                    Spacer(Modifier.height(8.dp))
                    SummaryCard(s.topGame, topName, Modifier.fillMaxWidth(), accent = true)
                    Spacer(Modifier.height(10.dp))
                    GlassCard(Modifier.padding(bottom = 12.dp)) {
                        Text(
                            s.last7Days.uppercase(),
                            color = BlueLight,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.2.sp,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                        )
                        WeekChart(dayTotals, dayLabels)
                    }
                    if (!usageOk) {
                        Text(
                            s.statsNote,
                            color = Color(0xFFFFB74D),
                            fontSize = 11.sp,
                            modifier = Modifier.padding(bottom = 12.dp),
                        )
                    }
                }

                // ---- kanan: daftar game ----
                Box(Modifier.weight(0.57f).fillMaxHeight()) {
                    if (rows.isEmpty()) {
                        GlassCard(Modifier.align(Alignment.Center).padding(horizontal = 16.dp)) {
                            Text(
                                s.noStats,
                                color = TextSecondary,
                                fontSize = 13.5.sp,
                                modifier = Modifier.padding(20.dp),
                            )
                        }
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(bottom = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            itemsIndexed(rows, key = { _, it -> it.pkg }) { index, row ->
                                GameRow(
                                    rank = index + 1,
                                    name = labels[row.pkg] ?: row.pkg,
                                    pkg = row.pkg,
                                    duration = s.duration(row.ms),
                                    detail = s.sessionsCount(row.sessions) + " · " + s.ago(row.last),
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

@Composable
private fun SummaryCard(title: String, value: String, modifier: Modifier, accent: Boolean = false) {
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier
            .clip(shape)
            .background(
                if (accent) BlueMid.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.055f),
            )
            .border(
                1.dp,
                if (accent) BlueLight.copy(alpha = 0.35f) else Color.White.copy(alpha = 0.10f),
                shape,
            )
            .padding(horizontal = 12.dp, vertical = 9.dp),
    ) {
        Text(title, color = TextSecondary, fontSize = 10.5.sp)
        Spacer(Modifier.height(1.dp))
        Text(
            value,
            color = if (accent) BlueLight else Color.White,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun WeekChart(values: List<Long>, labels: List<String>) {
    val maxValue = (values.maxOrNull() ?: 0L).coerceAtLeast(1L)
    val lastIdx = values.lastIndex
    Row(
        Modifier
            .fillMaxWidth()
            .height(104.dp)
            .padding(horizontal = 12.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        values.forEachIndexed { i, v ->
            val isToday = i == lastIdx
            val targetH = maxOf(4.dp, 68.dp * (v.toFloat() / maxValue))
            val barH by animateDpAsState(targetH, tween(350), label = "bar$i")
            Column(
                Modifier.weight(1f).fillMaxHeight(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Bottom,
            ) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(barH)
                        .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp, bottomStart = 3.dp, bottomEnd = 3.dp))
                        .background(
                            if (v <= 0L) {
                                Brush.verticalGradient(
                                    listOf(Color.White.copy(alpha = 0.10f), Color.White.copy(alpha = 0.06f)),
                                )
                            } else if (isToday) {
                                Brush.verticalGradient(listOf(Color.White, BlueLight))
                            } else {
                                Brush.verticalGradient(listOf(BlueLight.copy(alpha = 0.85f), BlueMid))
                            },
                        ),
                )
                Spacer(Modifier.height(5.dp))
                Text(
                    labels[i],
                    color = if (isToday) BlueLight else TextSecondary,
                    fontSize = 10.sp,
                    fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun GameRow(
    rank: Int,
    name: String,
    pkg: String,
    duration: String,
    detail: String,
    fraction: Float,
) {
    val isTop = rank == 1
    val shape = RoundedCornerShape(16.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(if (isTop) BlueMid.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.045f))
            .border(
                1.dp,
                if (isTop) BlueLight.copy(alpha = 0.28f) else Color.White.copy(alpha = 0.08f),
                shape,
            )
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            "#$rank",
            color = if (isTop) BlueLight else TextSecondary,
            fontSize = 12.sp,
            fontWeight = FontWeight.Black,
            modifier = Modifier.width(24.dp),
        )
        AppIcon(pkg, 40.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    name,
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(8.dp))
                Text(duration, color = BlueLight, fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(5.dp))
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(5.dp)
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
            Spacer(Modifier.height(4.dp))
            Text(detail, color = TextSecondary, fontSize = 10.5.sp)
        }
    }
}
