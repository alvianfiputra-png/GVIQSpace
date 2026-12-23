package com.gviq.space.ui.settings

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.gviq.space.data.AppSettings
import com.gviq.space.data.Lang
import com.gviq.space.data.OverlayItem
import com.gviq.space.data.SystemStats
import com.gviq.space.data.WaveMode
import com.gviq.space.i18n.LocalStrings
import com.gviq.space.i18n.Strings
import com.gviq.space.system.Permissions
import com.gviq.space.ui.common.CardDivider
import com.gviq.space.ui.common.ChipToggle
import com.gviq.space.ui.common.GlassCard
import com.gviq.space.ui.common.ScreenTopBar
import com.gviq.space.ui.common.SectionLabel
import com.gviq.space.ui.common.SegmentRow
import com.gviq.space.ui.common.SmallLabel
import com.gviq.space.ui.common.StaticBackground
import com.gviq.space.ui.common.ToggleRow
import com.gviq.space.ui.theme.BlueLight
import com.gviq.space.ui.theme.TextSecondary
import java.util.Locale
import kotlin.math.roundToInt

private val Warning = Color(0xFFFFB74D)
private val Good = Color(0xFF69F0AE)

@OptIn(ExperimentalLayoutApi::class)
@Suppress("DEPRECATION")
@Composable
fun SettingsScreen(
    settings: AppSettings,
    sysStats: SystemStats,
    onChange: ((AppSettings) -> AppSettings) -> Unit,
    onManageGames: () -> Unit,
    onBack: () -> Unit,
) {
    val s = LocalStrings.current
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current

    var tick by remember { mutableIntStateOf(0) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { tick++ }
    val overlayOk = remember(tick) { Permissions.canDrawOverlays(context) }
    val usageOk = remember(tick) { Permissions.hasUsageAccess(context) }
    val notifOk = remember(tick) { Permissions.hasNotifications(context) }
    val dumpOk = remember(tick) { Permissions.hasDump(context) }
    val notifLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { tick++ }

    var copied by remember { mutableStateOf(false) }
    val adbCommand = "adb shell pm grant ${context.packageName} android.permission.DUMP"
    val version = remember {
        runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }
            .getOrNull() ?: ""
    }

    Box(Modifier.fillMaxSize()) {
        StaticBackground()
        Column(Modifier.fillMaxSize().displayCutoutPadding()) {
            ScreenTopBar(s.settings, onBack)

            Column(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Column(Modifier.widthIn(max = 700.dp).fillMaxWidth()) {

                    // ---- Bahasa ----
                    SectionLabel(s.secLanguage)
                    GlassCard {
                        SegmentRow(listOf(s.langId, s.langEn), settings.language.ordinal) { i ->
                            onChange { it.copy(language = Lang.values()[i]) }
                        }
                    }

                    // ---- Game ----
                    SectionLabel(s.secGames)
                    GlassCard {
                        ActionRow(s.manageGames, s.manageGamesSub, onManageGames)
                    }

                    // ---- Overlay ----
                    SectionLabel(s.secOverlay)
                    GlassCard {
                        ToggleRow(
                            title = s.overlayEnable,
                            subtitle = s.overlayEnableSub,
                            checked = settings.overlayEnabled,
                        ) { v -> onChange { it.copy(overlayEnabled = v) } }

                        if (settings.overlayEnabled && (!overlayOk || !usageOk)) {
                            Text(
                                s.overlayNeedPerm,
                                color = Warning,
                                fontSize = 12.sp,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp),
                            )
                        }

                        CardDivider()
                        SmallLabel(s.overlayPreview)
                        OverlayPreviewPill(settings.overlayItems, sysStats, dumpOk)

                        SmallLabel(s.overlayItems)
                        FlowRow(
                            Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            OverlayItem.values().forEach { item ->
                                ChipToggle(itemLabel(item, s), item in settings.overlayItems) {
                                    onChange { cur ->
                                        val next = if (item in cur.overlayItems) {
                                            cur.overlayItems - item
                                        } else {
                                            cur.overlayItems + item
                                        }
                                        cur.copy(overlayItems = if (next.isEmpty()) setOf(item) else next)
                                    }
                                }
                            }
                        }

                        CardDivider()
                        SmallLabel(s.overlayPos)
                        SegmentRow(listOf(s.posTop, s.posBottom), if (settings.overlayAtTop) 0 else 1) { i ->
                            onChange { it.copy(overlayAtTop = i == 0) }
                        }
                        CardDivider()
                        ToggleRow(
                            title = s.overlayCollapsedStart,
                            checked = settings.overlayCollapsed,
                        ) { v -> onChange { it.copy(overlayCollapsed = v) } }
                    }

                    // ---- Tampilan ----
                    SectionLabel(s.secDisplay)
                    GlassCard {
                        SmallLabel(s.waveMode)
                        SegmentRow(
                            listOf(s.waveOff, s.waveCalm, s.waveNormal),
                            settings.waveMode.ordinal,
                        ) { i -> onChange { it.copy(waveMode = WaveMode.values()[i]) } }
                        CardDivider()
                        ToggleRow(title = s.tilt, checked = settings.tiltEnabled) { v ->
                            onChange { it.copy(tiltEnabled = v) }
                        }
                        CardDivider()
                        ToggleRow(title = s.headerStats, checked = settings.headerStats) { v ->
                            onChange { it.copy(headerStats = v) }
                        }
                    }

                    // ---- Suara dan getar ----
                    SectionLabel(s.secSound)
                    GlassCard {
                        ToggleRow(title = s.soundFx, checked = settings.soundEnabled) { v ->
                            onChange { it.copy(soundEnabled = v) }
                        }
                        CardDivider()
                        ToggleRow(title = s.haptic, checked = settings.hapticEnabled) { v ->
                            onChange { it.copy(hapticEnabled = v) }
                        }
                    }

                    // ---- Controller ----
                    SectionLabel(s.secController)
                    GlassCard {
                        ToggleRow(
                            title = s.controllerEnable,
                            subtitle = s.controllerEnableSub,
                            checked = settings.controllerEnabled,
                        ) { v -> onChange { it.copy(controllerEnabled = v) } }
                    }

                    // ---- Izin ----
                    SectionLabel(s.secPermissions)
                    GlassCard {
                        PermissionRow(s.permOverlay, s.permOverlayDesc, overlayOk) {
                            Permissions.open(context, Permissions.overlayIntent(context))
                        }
                        CardDivider()
                        PermissionRow(s.permUsage, s.permUsageDesc, usageOk) {
                            Permissions.open(context, Permissions.usageIntent())
                        }
                        CardDivider()
                        PermissionRow(s.permNotif, s.permNotifDesc, notifOk) {
                            if (Build.VERSION.SDK_INT >= 33) {
                                notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                        }
                    }

                    // ---- Sensor & FPS akurat ----
                    SectionLabel(s.secFps)
                    GlassCard {
                        DiagnosticRow(
                            label = s.diagDisplay,
                            value = "${sysStats.displayRefreshHz} Hz",
                            color = Good,
                        )
                        CardDivider()
                        val gpuText = when {
                            sysStats.gpuPercent != null && sysStats.gpuClockMhz != null ->
                                "${sysStats.gpuPercent}% (${sysStats.gpuClockMhz} MHz)"
                            sysStats.gpuPercent != null -> "${sysStats.gpuPercent}%"
                            sysStats.gpuClockMhz != null -> "${sysStats.gpuClockMhz} MHz"
                            else -> s.diagUnavailable
                        }
                        DiagnosticRow(
                            label = s.diagGpu,
                            value = gpuText,
                            color = if (sysStats.gpuPercent != null || sysStats.gpuClockMhz != null) BlueLight else Warning,
                        )
                        CardDivider()
                        DiagnosticRow(
                            label = s.diagTemp,
                            value = sysStats.tempC?.let { "${it.roundToInt()}°C (${sysStats.tempSource})" } ?: "—",
                            color = Good,
                        )
                        CardDivider()
                        DiagnosticRow(
                            label = s.diagCpu,
                            value = sysStats.cpuPercent?.let { "$it%" } ?: s.diagUnavailable,
                            color = if (sysStats.cpuPercent != null) BlueLight else TextSecondary,
                        )
                        CardDivider()
                        val ramText = if (sysStats.ramFreeGb != null && sysStats.ramTotalGb != null) {
                            String.format(Locale.US, "%.1f / %.1f GB", sysStats.ramFreeGb, sysStats.ramTotalGb)
                        } else {
                            "—"
                        }
                        DiagnosticRow(label = s.diagRam, value = ramText, color = Color.White)
                        CardDivider()

                        Text(
                            s.fpsInfo,
                            color = TextSecondary,
                            fontSize = 12.sp,
                            lineHeight = 17.sp,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        )
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color.Black.copy(alpha = 0.28f))
                                .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(10.dp))
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                        ) {
                            Text(
                                adbCommand,
                                color = BlueLight,
                                fontSize = 11.5.sp,
                                fontFamily = FontFamily.Monospace,
                                maxLines = 1,
                            )
                        }
                        Row(
                            Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            ChipToggle(if (copied) s.copied else s.copyCommand, copied) {
                                clipboard.setText(AnnotatedString(adbCommand))
                                copied = true
                            }
                            Text(
                                if (dumpOk) "DUMP: ${s.granted}" else "DUMP: ${s.notGranted}",
                                color = if (dumpOk) Good else Warning,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                            )
                        }
                    }

                    // ---- Tentang ----
                    SectionLabel(s.secAbout)
                    Text(
                        s.aboutText(version),
                        color = TextSecondary,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(horizontal = 6.dp),
                    )
                    Spacer(Modifier.height(26.dp))
                }
            }
        }
    }
}

@Composable
private fun OverlayPreviewPill(items: Set<OverlayItem>, stats: SystemStats, dumpOk: Boolean) {
    val ordered = OverlayItem.values().filter { it in items }
    Row(
        Modifier
            .padding(horizontal = 14.dp, vertical = 6.dp)
            .horizontalScroll(rememberScrollState())
            .clip(RoundedCornerShape(20.dp))
            .background(Color(0xE8071222))
            .border(1.dp, Color(0x4D4FC3F7), RoundedCornerShape(20.dp))
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(Modifier.size(7.dp).clip(CircleShape).background(BlueLight))
        ordered.forEachIndexed { idx, item ->
            if (idx > 0) {
                Box(Modifier.width(1.dp).height(11.dp).background(Color.White.copy(alpha = 0.2f)))
            }
            val (lbl, valText, valColor) = when (item) {
                OverlayItem.TEMP -> Triple(
                    stats.tempSource,
                    stats.tempC?.let { "${it.roundToInt()}°" } ?: "38°",
                    Good,
                )
                OverlayItem.FPS -> Triple(
                    "FPS",
                    if (dumpOk) "${stats.displayRefreshHz}" else "—",
                    if (dumpOk) Good else Color.White,
                )
                OverlayItem.GPU -> Triple(
                    "GPU",
                    when {
                        stats.gpuPercent != null -> "${stats.gpuPercent}%"
                        stats.gpuClockMhz != null -> "${stats.gpuClockMhz}M"
                        else -> "—"
                    },
                    BlueLight,
                )
                OverlayItem.BATTERY -> Triple(
                    if (stats.charging) "BAT+" else "BAT",
                    stats.batteryPercent?.let { "$it%" } ?: "85%",
                    if (stats.charging) Good else Color.White,
                )
                OverlayItem.RAM -> Triple(
                    "RAM",
                    stats.ramFreeGb?.let { String.format(Locale.US, "%.1fG", it) } ?: "4.2G",
                    Color.White,
                )
                OverlayItem.CLOCK -> Triple("", "21:30", Color.White)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (lbl.isNotEmpty()) {
                    Text(lbl, color = TextSecondary, fontSize = 9.5.sp, fontWeight = FontWeight.Medium)
                    Spacer(Modifier.width(4.dp))
                }
                Text(valText, color = valColor, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun DiagnosticRow(label: String, value: String, color: Color) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, color = Color.White, fontSize = 13.5.sp, modifier = Modifier.weight(1f))
        Text(value, color = color, fontSize = 13.sp, fontWeight = FontWeight.Bold)
    }
}

private fun itemLabel(item: OverlayItem, s: Strings): String = when (item) {
    OverlayItem.TEMP -> s.itemTemp
    OverlayItem.FPS -> s.itemFps
    OverlayItem.GPU -> s.itemGpu
    OverlayItem.BATTERY -> s.itemBattery
    OverlayItem.RAM -> s.itemRam
    OverlayItem.CLOCK -> s.itemClock
}

@Composable
private fun ActionRow(title: String, subtitle: String, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, color = Color.White, fontSize = 14.5.sp, fontWeight = FontWeight.Medium)
            Text(subtitle, color = TextSecondary, fontSize = 12.sp)
        }
        Text("›", color = TextSecondary, fontSize = 22.sp)
    }
}

@Composable
private fun PermissionRow(title: String, desc: String, granted: Boolean, onGrant: () -> Unit) {
    val s = LocalStrings.current
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, color = Color.White, fontSize = 14.5.sp, fontWeight = FontWeight.Medium)
            Text(desc, color = TextSecondary, fontSize = 12.sp)
        }
        Spacer(Modifier.width(12.dp))
        if (granted) {
            Text(
                s.granted,
                color = Good,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(Good.copy(alpha = 0.12f))
                    .border(1.dp, Good.copy(alpha = 0.35f), RoundedCornerShape(50))
                    .padding(horizontal = 12.dp, vertical = 5.dp),
            )
        } else {
            Text(
                s.grant,
                color = Color.White,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(Color(0xFF1565C0))
                    .border(1.dp, BlueLight.copy(alpha = 0.45f), RoundedCornerShape(50))
                    .clickable(onClick = onGrant)
                    .padding(horizontal = 14.dp, vertical = 6.dp),
            )
        }
    }
}
