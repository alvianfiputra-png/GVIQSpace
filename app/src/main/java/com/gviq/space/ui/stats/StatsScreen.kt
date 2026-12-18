package com.gviq.space.ui.stats

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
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
import com.gviq.space.data.AppItem
import com.gviq.space.data.GameStat
import com.gviq.space.i18n.LocalStrings
import com.gviq.space.system.Permissions
import com.gviq.space.ui.common.AppIcon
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
    val usageOk = remember { Permissions.hasUsageAccess(context) }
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
        Column(Modifier.fillMaxSize().safeDrawingPadding()) {
            ScreenTopBar(s.statsTitle, onBack)

            Row(
                Modifier.weight(1f).fillMaxWidth().padding(horizontal = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                // ---- kiri: ringkasan dan grafik ----
                Column(Modifier.weight(0.42f).fillMaxHeight()) {
                    SegmentRow(listOf(s.range7, s.rangeAll), range) { range = it }
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SummaryCard(s.totalTime, s.duration(totalMs), Modifier.weight(1f))
                        SummaryCard(s.sessionsLabel, totalSessions.toString(), Modifier.weight(1f))
                    }
                    Spacer(Modifier.height(8.dp))
                    SummaryCard(s.topGame, topName, Modifier.fillMaxWidth())
                    Spacer(Modifier.height(14.dp))
                    Text(s.last7Days, color = TextSecondary, fontSize = 12.sp)
                    Spacer(Modifier.height(8.dp))
                    WeekChart(dayTotals, dayLabels)
                    if (!usageOk) {
                        Spacer(Modifier.height(12.dp))
                        Text(s.statsNote, color = Color(0xFFFFB74D), fontSize = 11.sp)
                    }
                }

                // ---- kanan: daftar game ----
                Box(Modifier.weight(0.58f).fillMaxHeight()) {
                    if (rows.isEmpty()) {
                        Text(
                            s.noStats,
                            color = TextSecondary,
                            fontSize = 14.sp,
                            modifier = Modifier.align(Alignment.Center),
                        )
                    } else {
                        LazyColumn(contentPadding = PaddingValues(bottom = 16.dp)) {
                            items(rows, key = { it.pkg }) { row ->
                                GameRow(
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
private fun SummaryCard(title: String, value: String, modifier: Modifier) {
    val shape = RoundedCornerShape(14.dp)
    Column(
        modifier
            .clip(shape)
            .background(Color.White.copy(alpha = 0.06f))
            .border(1.dp, Color.White.copy(alpha = 0.10f), shape)
            .padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
        Text(title, color = TextSecondary, fontSize = 11.sp)
        Text(
            value,
            color = Color.White,
            fontSize = 17.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun WeekChart(values: List<Long>, labels: List<String>) {
    val maxValue = (values.maxOrNull() ?: 0L).coerceAtLeast(1L)
    Row(
        Modifier.fillMaxWidth().height(110.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        values.forEachIndexed { i, v ->
            Column(
                Modifier.weight(1f).fillMaxHeight(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Bottom,
            ) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(maxOf(3.dp, 80.dp * (v.toFloat() / maxValue)))
                        .clip(RoundedCornerShape(6.dp))
                        .background(Brush.verticalGradient(listOf(BlueLight, BlueMid))),
                )
                Spacer(Modifier.height(5.dp))
                Text(labels[i], color = TextSecondary, fontSize = 10.sp, maxLines = 1)
            }
        }
    }
}

@Composable
private fun GameRow(name: String, pkg: String, duration: String, detail: String, fraction: Float) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AppIcon(pkg, 42.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    name,
                    color = Color.White,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(8.dp))
                Text(duration, color = BlueLight, fontSize = 14.sp, fontWeight = FontWeight.Bold)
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
                        .fillMaxWidth(fraction.coerceIn(0.02f, 1f))
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(50))
                        .background(Brush.horizontalGradient(listOf(BlueMid, BlueLight))),
                )
            }
            Spacer(Modifier.height(4.dp))
            Text(detail, color = TextSecondary, fontSize = 11.sp)
        }
    }
}
