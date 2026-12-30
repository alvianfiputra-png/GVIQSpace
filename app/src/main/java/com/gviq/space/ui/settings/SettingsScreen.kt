package com.gviq.space.ui.settings

import android.Manifest
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.gviq.space.audio.Sfx
import com.gviq.space.audio.SoundFx
import com.gviq.space.data.AppSettings
import com.gviq.space.data.BackupManager
import com.gviq.space.data.GameSort
import com.gviq.space.data.Lang
import com.gviq.space.data.OverlayItem
import com.gviq.space.data.OverlayScale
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
import com.gviq.space.ui.common.SliderRow
import com.gviq.space.ui.common.SmallLabel
import com.gviq.space.ui.common.StaticBackground
import com.gviq.space.ui.common.ToggleRow
import com.gviq.space.ui.theme.BlueDark
import com.gviq.space.ui.theme.BlueLight
import com.gviq.space.ui.theme.BlueMid
import com.gviq.space.ui.theme.TextSecondary
import java.util.Locale
import kotlin.math.roundToInt

private val Warning = Color(0xFFFFB74D)
private val Danger = Color(0xFFFF5252)
private val Good = Color(0xFF69F0AE)

private enum class SettingsTab { GENERAL, OVERLAY, DISPLAY, AUDIO, CONTROLLER, SYSTEM }

@OptIn(ExperimentalLayoutApi::class)
@Suppress("DEPRECATION")
@Composable
fun SettingsScreen(
    settings: AppSettings,
    sysStats: SystemStats,
    sfx: SoundFx,
    onChange: ((AppSettings) -> AppSettings) -> Unit,
    onManageGames: () -> Unit,
    onClearStats: () -> Unit,
    onResetSettings: () -> Unit,
    onBack: () -> Unit,
) {
    val s = LocalStrings.current
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current

    var tab by rememberSaveable { mutableStateOf(SettingsTab.GENERAL) }
    var tick by remember { mutableIntStateOf(0) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { tick++ }

    val overlayOk = remember(tick) { Permissions.canDrawOverlays(context) }
    val usageOk = remember(tick) { Permissions.hasUsageAccess(context) }
    val notifOk = remember(tick) { Permissions.hasNotifications(context) }
    val dumpOk = remember(tick) { Permissions.hasDump(context) }
    val notifLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { tick++ }
    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri != null) {
            val ok = BackupManager.exportToUri(context, uri)
            Toast.makeText(context, if (ok) s.backupOk else s.backupFail, Toast.LENGTH_SHORT).show()
        }
    }
    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            val ok = BackupManager.importFromUri(context, uri)
            Toast.makeText(context, if (ok) s.restoreOk else s.backupFail, Toast.LENGTH_SHORT).show()
        }
    }

    var copied by remember { mutableStateOf(false) }
    var confirmClearStats by remember { mutableStateOf(false) }
    var confirmResetSettings by remember { mutableStateOf(false) }

    val adbCommand = "adb shell pm grant ${context.packageName} android.permission.DUMP"
    val version = remember {
        runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }
            .getOrNull() ?: ""
    }

    Box(Modifier.fillMaxSize()) {
        StaticBackground()
        Column(Modifier.fillMaxSize().displayCutoutPadding()) {
            ScreenTopBar(
                title = s.settings,
                onBack = onBack,
                trailing = {
                    if (version.isNotEmpty()) {
                        Text(
                            "v$version",
                            color = TextSecondary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(Color.White.copy(alpha = 0.07f))
                                .border(1.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(50))
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                },
            )

            // Layout 2 panel bergaya konsol untuk layar landscape
            Row(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 20.dp, bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                // ---- Sidebar kiri ----
                Column(
                    Modifier
                        .width(190.dp)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color.White.copy(alpha = 0.045f))
                        .border(1.dp, Color.White.copy(alpha = 0.09f), RoundedCornerShape(20.dp))
                        .verticalScroll(rememberScrollState())
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    SettingsTab.values().forEach { item ->
                        SidebarItem(
                            tab = item,
                            label = tabLabel(item, s),
                            selected = tab == item,
                            badge = if (item == SettingsTab.SYSTEM && (!overlayOk || !usageOk)) "!" else null,
                        ) {
                            sfx.play(Sfx.CLICK)
                            tab = item
                        }
                    }
                }

                // ---- Konten kanan ----
                Crossfade(
                    targetState = tab,
                    animationSpec = tween(220),
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    label = "settingsTab",
                ) { currentTab ->
                    Column(
                        Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(end = 2.dp),
                    ) {
                        when (currentTab) {
                            SettingsTab.GENERAL -> {
                                SectionLabel(s.secLanguage, Modifier.padding(top = 0.dp))
                                GlassCard {
                                    SegmentRow(listOf(s.langId, s.langEn), settings.language.ordinal) { i ->
                                        onChange { it.copy(language = Lang.values()[i]) }
                                    }
                                }

                                SectionLabel(s.secGames)
                                GlassCard {
                                    SmallLabel(s.gameSort)
                                    val sortOptions = listOf(s.sortLast, s.sortMost, s.sortName)
                                    val sortIndex = when (settings.gameSort) {
                                        GameSort.LAST_PLAYED -> 0
                                        GameSort.MOST_PLAYED -> 1
                                        GameSort.NAME -> 2
                                    }
                                    SegmentRow(sortOptions, sortIndex) { i ->
                                        val next = when (i) {
                                            0 -> GameSort.LAST_PLAYED
                                            1 -> GameSort.MOST_PLAYED
                                            else -> GameSort.NAME
                                        }
                                        onChange { it.copy(gameSort = next) }
                                    }
                                    CardDivider()
                                    ActionRow(s.manageGames, s.manageGamesSub) {
                                        sfx.play(Sfx.CLICK)
                                        onManageGames()
                                    }
                                    CardDivider()
                                    ToggleRow(
                                        title = s.keepScreenOn,
                                        subtitle = s.keepScreenOnSub,
                                        checked = settings.keepScreenOn,
                                    ) { v -> onChange { it.copy(keepScreenOn = v) } }
                                }

                                SectionLabel(s.secData)
                                GlassCard {
                                    ActionRow(s.exportBackup, s.exportBackupSub, accent = BlueLight) {
                                        sfx.play(Sfx.CLICK)
                                        exportLauncher.launch("gviq-space-backup.json")
                                    }
                                    CardDivider()
                                    ActionRow(s.importBackup, s.importBackupSub, accent = Good) {
                                        sfx.play(Sfx.CLICK)
                                        importLauncher.launch(arrayOf("application/json", "*/*"))
                                    }
                                    CardDivider()
                                    ActionRow(s.resetStats, s.resetStatsSub, accent = Warning) {
                                        sfx.play(Sfx.CLICK)
                                        confirmClearStats = true
                                    }
                                    CardDivider()
                                    ActionRow(s.resetSettings, s.resetSettingsSub, accent = Danger) {
                                        sfx.play(Sfx.CLICK)
                                        confirmResetSettings = true
                                    }
                                }
                            }

                            SettingsTab.OVERLAY -> {
                                SectionLabel(s.secOverlay, Modifier.padding(top = 0.dp))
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
                                            fontSize = 11.5.sp,
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp),
                                        )
                                    }

                                    CardDivider()
                                    SmallLabel(s.overlayPreview)
                                    OverlayPreviewPill(settings, sysStats, dumpOk)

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
                                    SmallLabel(s.overlayScale)
                                    SegmentRow(
                                        listOf(s.scaleCompact, s.scaleNormal, s.scaleLarge),
                                        settings.overlayScale.ordinal,
                                    ) { i -> onChange { it.copy(overlayScale = OverlayScale.values()[i]) } }
                                    CardDivider()
                                    SliderRow(
                                        title = s.overlayOpacity,
                                        value = settings.overlayOpacity,
                                        valueRange = 40..100,
                                        stepSize = 5,
                                        onValueChange = { v -> onChange { it.copy(overlayOpacity = v) } },
                                    )
                                    CardDivider()
                                    SmallLabel(s.overlayRefresh)
                                    val rates = listOf(1, 2, 3)
                                    SegmentRow(
                                        rates.map { "${it}s" },
                                        rates.indexOf(settings.overlayRefreshSec).coerceAtLeast(0),
                                    ) { i -> onChange { it.copy(overlayRefreshSec = rates[i]) } }
                                    CardDivider()
                                    SmallLabel(s.tempWarn)
                                    val warns = listOf(0, 40, 44, 48)
                                    SegmentRow(
                                        warns.map { if (it == 0) s.warnOff else "$it°C" },
                                        warns.indexOf(settings.tempWarningC).coerceAtLeast(2),
                                    ) { i -> onChange { it.copy(tempWarningC = warns[i]) } }
                                    CardDivider()
                                    ToggleRow(
                                        title = s.overlayCollapsedStart,
                                        checked = settings.overlayCollapsed,
                                    ) { v -> onChange { it.copy(overlayCollapsed = v) } }
                                }
                            }

                            SettingsTab.DISPLAY -> {
                                SectionLabel(s.secDisplay, Modifier.padding(top = 0.dp))
                                GlassCard {
                                    SmallLabel(s.waveMode)
                                    SegmentRow(
                                        listOf(s.waveOff, s.waveCalm, s.waveNormal),
                                        settings.waveMode.ordinal,
                                    ) { i -> onChange { it.copy(waveMode = WaveMode.values()[i]) } }
                                    CardDivider()
                                    ToggleRow(
                                        title = s.tilt,
                                        subtitle = s.tiltSub,
                                        checked = settings.tiltEnabled,
                                    ) { v -> onChange { it.copy(tiltEnabled = v) } }
                                    CardDivider()
                                    ToggleRow(
                                        title = s.headerStats,
                                        subtitle = s.headerStatsSub,
                                        checked = settings.headerStats,
                                    ) { v -> onChange { it.copy(headerStats = v) } }
                                }
                            }

                            SettingsTab.AUDIO -> {
                                SectionLabel(s.secSound, Modifier.padding(top = 0.dp))
                                GlassCard {
                                    ToggleRow(
                                        title = s.soundFx,
                                        subtitle = s.soundFxSub,
                                        checked = settings.soundEnabled,
                                    ) { v -> onChange { it.copy(soundEnabled = v) } }
                                    CardDivider()
                                    SliderRow(
                                        title = s.soundVolume,
                                        value = settings.soundVolume,
                                        valueRange = 10..100,
                                        stepSize = 5,
                                        onValueChange = { v -> onChange { it.copy(soundVolume = v) } },
                                        onValueChangeFinished = { sfx.play(Sfx.CLICK, preview = true) },
                                    )
                                    CardDivider()
                                    SmallLabel(s.testSfx)
                                    FlowRow(
                                        Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        ChipToggle(s.sfxEnterLabel, false, playClick = false) {
                                            sfx.play(Sfx.ENTER, preview = true)
                                        }
                                        ChipToggle(s.sfxClickLabel, false, playClick = false) {
                                            sfx.play(Sfx.CLICK, preview = true)
                                        }
                                        ChipToggle(s.sfxSwipeLabel, false, playClick = false) {
                                            sfx.play(Sfx.SWIPE, preview = true)
                                        }
                                        ChipToggle(s.sfxLaunchLabel, false, playClick = false) {
                                            sfx.play(Sfx.LAUNCH, preview = true)
                                        }
                                    }
                                    CardDivider()
                                    ToggleRow(
                                        title = s.haptic,
                                        subtitle = s.hapticSub,
                                        checked = settings.hapticEnabled,
                                    ) { v -> onChange { it.copy(hapticEnabled = v) } }
                                }
                            }

                            SettingsTab.CONTROLLER -> {
                                SectionLabel(s.secController, Modifier.padding(top = 0.dp))
                                GlassCard {
                                    ToggleRow(
                                        title = s.controllerEnable,
                                        subtitle = s.controllerEnableSub,
                                        checked = settings.controllerEnabled,
                                    ) { v -> onChange { it.copy(controllerEnabled = v) } }
                                }

                                SectionLabel(s.controllerMapTitle)
                                GlassCard {
                                    KeyMapRow("D-Pad / L-Stick / L1·R1", s.mapNav)
                                    CardDivider()
                                    KeyMapRow("A", s.mapConfirm)
                                    CardDivider()
                                    KeyMapRow("B", s.mapBack)
                                    CardDivider()
                                    KeyMapRow("Start", s.mapSettings)
                                    CardDivider()
                                    KeyMapRow("Select / Y", s.mapStats)
                                }
                            }

                            SettingsTab.SYSTEM -> {
                                SectionLabel(s.secPermissions, Modifier.padding(top = 0.dp))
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

                                SectionLabel(s.secFps)
                                GlassCard {
                                    DiagnosticRow(s.diagDisplay, "${sysStats.displayRefreshHz} Hz", Good)
                                    CardDivider()
                                    val gpuText = when {
                                        sysStats.gpuPercent != null && sysStats.gpuClockMhz != null ->
                                            "${sysStats.gpuPercent}% (${sysStats.gpuClockMhz} MHz)"
                                        sysStats.gpuPercent != null -> "${sysStats.gpuPercent}%"
                                        sysStats.gpuClockMhz != null -> "${sysStats.gpuClockMhz} MHz"
                                        else -> s.diagUnavailable
                                    }
                                    DiagnosticRow(
                                        s.diagGpu,
                                        gpuText,
                                        if (sysStats.gpuPercent != null || sysStats.gpuClockMhz != null) BlueLight else Warning,
                                    )
                                    CardDivider()
                                    DiagnosticRow(
                                        s.diagTemp,
                                        sysStats.tempC?.let { "${it.roundToInt()}°C (${sysStats.tempSource})" } ?: "—",
                                        Good,
                                    )
                                    CardDivider()
                                    DiagnosticRow(
                                        s.diagCpu,
                                        sysStats.cpuPercent?.let { "$it%" } ?: s.diagUnavailable,
                                        if (sysStats.cpuPercent != null) BlueLight else TextSecondary,
                                    )
                                    CardDivider()
                                    val ramText = if (sysStats.ramFreeGb != null && sysStats.ramTotalGb != null) {
                                        String.format(Locale.US, "%.1f / %.1f GB", sysStats.ramFreeGb, sysStats.ramTotalGb)
                                    } else {
                                        "—"
                                    }
                                    DiagnosticRow(s.diagRam, ramText, Color.White)
                                    CardDivider()
                                    Text(
                                        s.fpsInfo,
                                        color = TextSecondary,
                                        fontSize = 11.5.sp,
                                        lineHeight = 16.sp,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                                    )
                                    Box(
                                        Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(Color.Black.copy(alpha = 0.28f))
                                            .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(10.dp))
                                            .horizontalScroll(rememberScrollState())
                                            .padding(horizontal = 12.dp, vertical = 8.dp),
                                    ) {
                                        Text(
                                            adbCommand,
                                            color = BlueLight,
                                            fontSize = 11.sp,
                                            fontFamily = FontFamily.Monospace,
                                            maxLines = 1,
                                        )
                                    }
                                    Row(
                                        Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        ChipToggle(if (copied) s.copied else s.copyCommand, copied) {
                                            clipboard.setText(AnnotatedString(adbCommand))
                                            copied = true
                                        }
                                        Text(
                                            if (dumpOk) "DUMP: ${s.granted}" else "DUMP: ${s.notGranted}",
                                            color = if (dumpOk) Good else Warning,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Medium,
                                        )
                                    }
                                }

                                SectionLabel(s.secAbout)
                                Text(
                                    s.aboutText(version),
                                    color = TextSecondary,
                                    fontSize = 11.5.sp,
                                    modifier = Modifier.padding(horizontal = 6.dp),
                                )
                            }
                        }
                        Spacer(Modifier.height(16.dp))
                    }
                }
            }
        }
    }

    if (confirmClearStats) {
        AlertDialog(
            onDismissRequest = { confirmClearStats = false },
            shape = RoundedCornerShape(24.dp),
            containerColor = BlueDark,
            titleContentColor = Color.White,
            textContentColor = TextSecondary,
            title = { Text(s.resetStatsTitle) },
            text = { Text(s.resetStatsBody) },
            confirmButton = {
                TextButton(onClick = {
                    sfx.play(Sfx.CLICK)
                    onClearStats()
                    confirmClearStats = false
                }) { Text(s.clear, color = Warning, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = {
                    sfx.play(Sfx.CLICK)
                    confirmClearStats = false
                }) { Text(s.cancel, color = TextSecondary) }
            },
        )
    }

    if (confirmResetSettings) {
        AlertDialog(
            onDismissRequest = { confirmResetSettings = false },
            shape = RoundedCornerShape(24.dp),
            containerColor = BlueDark,
            titleContentColor = Color.White,
            textContentColor = TextSecondary,
            title = { Text(s.resetSettingsTitle) },
            text = { Text(s.resetSettingsBody) },
            confirmButton = {
                TextButton(onClick = {
                    sfx.play(Sfx.CLICK)
                    onResetSettings()
                    confirmResetSettings = false
                }) { Text(s.reset, color = Danger, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = {
                    sfx.play(Sfx.CLICK)
                    confirmResetSettings = false
                }) { Text(s.cancel, color = TextSecondary) }
            },
        )
    }
}

@Composable
private fun SidebarItem(
    tab: SettingsTab,
    label: String,
    selected: Boolean,
    badge: String?,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(14.dp)
    val bg = if (selected) {
        Brush.horizontalGradient(listOf(BlueMid.copy(alpha = 0.52f), BlueLight.copy(alpha = 0.16f)))
    } else {
        Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent))
    }
    Row(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(bg)
            .border(
                1.dp,
                if (selected) BlueLight.copy(alpha = 0.42f) else Color.Transparent,
                shape,
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TabIcon(tab, if (selected) BlueLight else TextSecondary)
        Spacer(Modifier.width(10.dp))
        Text(
            label,
            color = if (selected) Color.White else TextSecondary,
            fontSize = 13.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (badge != null) {
            Box(
                Modifier
                    .size(18.dp)
                    .clip(CircleShape)
                    .background(Warning.copy(alpha = 0.22f))
                    .border(1.dp, Warning.copy(alpha = 0.55f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Text(badge, color = Warning, fontSize = 10.sp, fontWeight = FontWeight.Black)
            }
        }
    }
}

@Composable
private fun TabIcon(tab: SettingsTab, tint: Color) {
    Canvas(Modifier.size(16.dp)) {
        val w = size.width
        val h = size.height
        val sw = 1.6.dp.toPx()
        when (tab) {
            SettingsTab.GENERAL -> {
                drawLine(tint, Offset(w * 0.15f, h * 0.30f), Offset(w * 0.85f, h * 0.30f), sw, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.15f, h * 0.70f), Offset(w * 0.85f, h * 0.70f), sw, StrokeCap.Round)
                drawCircle(tint, w * 0.14f, Offset(w * 0.35f, h * 0.30f))
                drawCircle(tint, w * 0.14f, Offset(w * 0.65f, h * 0.70f))
            }
            SettingsTab.OVERLAY -> {
                drawRoundRect(
                    tint,
                    Offset(w * 0.08f, h * 0.24f),
                    Size(w * 0.84f, h * 0.52f),
                    CornerRadius(h * 0.26f),
                    style = Stroke(sw),
                )
                drawCircle(tint, w * 0.10f, Offset(w * 0.32f, h * 0.50f))
                drawLine(tint, Offset(w * 0.52f, h * 0.50f), Offset(w * 0.74f, h * 0.50f), sw, StrokeCap.Round)
            }
            SettingsTab.DISPLAY -> {
                drawCircle(tint, w * 0.28f, Offset(w / 2f, h / 2f), style = Stroke(sw))
                drawCircle(tint, w * 0.10f, Offset(w / 2f, h / 2f))
                drawLine(tint, Offset(w / 2f, h * 0.04f), Offset(w / 2f, h * 0.14f), sw, StrokeCap.Round)
                drawLine(tint, Offset(w / 2f, h * 0.86f), Offset(w / 2f, h * 0.96f), sw, StrokeCap.Round)
            }
            SettingsTab.AUDIO -> {
                val p = Path().apply {
                    moveTo(w * 0.16f, h * 0.38f)
                    lineTo(w * 0.36f, h * 0.38f)
                    lineTo(w * 0.58f, h * 0.18f)
                    lineTo(w * 0.58f, h * 0.82f)
                    lineTo(w * 0.36f, h * 0.62f)
                    lineTo(w * 0.16f, h * 0.62f)
                    close()
                }
                drawPath(p, tint)
                drawArc(tint, -45f, 90f, false, Offset(w * 0.45f, h * 0.22f), Size(w * 0.40f, h * 0.56f), style = Stroke(sw, cap = StrokeCap.Round))
            }
            SettingsTab.CONTROLLER -> {
                drawRoundRect(
                    tint,
                    Offset(w * 0.06f, h * 0.25f),
                    Size(w * 0.88f, h * 0.50f),
                    CornerRadius(h * 0.22f),
                    style = Stroke(sw),
                )
                drawCircle(tint, w * 0.07f, Offset(w * 0.68f, h * 0.44f))
                drawCircle(tint, w * 0.07f, Offset(w * 0.78f, h * 0.56f))
            }
            SettingsTab.SYSTEM -> {
                val shield = Path().apply {
                    moveTo(w / 2f, h * 0.08f)
                    lineTo(w * 0.86f, h * 0.24f)
                    lineTo(w * 0.80f, h * 0.64f)
                    lineTo(w / 2f, h * 0.92f)
                    lineTo(w * 0.20f, h * 0.64f)
                    lineTo(w * 0.14f, h * 0.24f)
                    close()
                }
                drawPath(shield, tint, style = Stroke(sw))
            }
        }
    }
}

private fun tabLabel(tab: SettingsTab, s: Strings): String = when (tab) {
    SettingsTab.GENERAL -> s.tabGeneral
    SettingsTab.OVERLAY -> s.tabOverlay
    SettingsTab.DISPLAY -> s.tabDisplay
    SettingsTab.AUDIO -> s.tabAudio
    SettingsTab.CONTROLLER -> s.tabController
    SettingsTab.SYSTEM -> s.tabSystem
}

@Composable
private fun OverlayPreviewPill(settings: AppSettings, stats: SystemStats, dumpOk: Boolean) {
    val ordered = OverlayItem.values().filter { it in settings.overlayItems }
    val f = settings.overlayScale.factor
    val alpha = settings.overlayOpacity / 100f
    val warnC = if (settings.tempWarningC > 0) settings.tempWarningC.toFloat() else 45f
    val tempVal = stats.tempC ?: 38f
    val overheat = settings.tempWarningC > 0 && tempVal >= warnC

    Row(
        Modifier
            .padding(horizontal = 14.dp, vertical = 6.dp)
            .horizontalScroll(rememberScrollState())
            .clip(RoundedCornerShape((20f * f).dp))
            .background((if (overheat) Color(0xFF2E0E14) else Color(0xFF071222)).copy(alpha = alpha))
            .border(1.dp, if (overheat) Danger.copy(alpha = 0.8f) else Color(0x4D4FC3F7), RoundedCornerShape((20f * f).dp))
            .padding(horizontal = (12f * f).dp, vertical = (6f * f).dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy((8f * f).dp),
    ) {
        Box(Modifier.size((7f * f).dp).clip(CircleShape).background(if (overheat) Danger else BlueLight))
        ordered.forEachIndexed { idx, item ->
            if (idx > 0) {
                Box(Modifier.width(1.dp).height((11f * f).dp).background(Color.White.copy(alpha = 0.2f)))
            }
            val (lbl, valText, valColor) = when (item) {
                OverlayItem.TEMP -> Triple(
                    stats.tempSource,
                    "${tempVal.roundToInt()}°",
                    when {
                        tempVal >= warnC -> Danger
                        tempVal >= warnC - 4f -> Warning
                        else -> Good
                    },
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
                    Text(lbl, color = TextSecondary, fontSize = (9.5f * f).sp, fontWeight = FontWeight.Medium)
                    Spacer(Modifier.width((4f * f).dp))
                }
                Text(valText, color = valColor, fontSize = (11.5f * f).sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun DiagnosticRow(label: String, value: String, color: Color) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, color = Color.White, fontSize = 13.5.sp, modifier = Modifier.weight(1f))
        Text(value, color = color, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun KeyMapRow(keyLabel: String, action: String) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            keyLabel,
            color = BlueLight,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(BlueLight.copy(alpha = 0.12f))
                .border(1.dp, BlueLight.copy(alpha = 0.25f), RoundedCornerShape(8.dp))
                .padding(horizontal = 9.dp, vertical = 4.dp),
        )
        Spacer(Modifier.weight(1f))
        Text(action, color = Color.White, fontSize = 13.sp)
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
private fun ActionRow(
    title: String,
    subtitle: String,
    accent: Color = Color.White,
    onClick: () -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, color = accent, fontSize = 14.sp, fontWeight = FontWeight.Medium)
            Text(subtitle, color = TextSecondary, fontSize = 11.5.sp)
        }
        Text("›", color = TextSecondary, fontSize = 20.sp)
    }
}

@Composable
private fun PermissionRow(title: String, desc: String, granted: Boolean, onGrant: () -> Unit) {
    val s = LocalStrings.current
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, color = Color.White, fontSize = 13.5.sp, fontWeight = FontWeight.Medium)
            Text(desc, color = TextSecondary, fontSize = 11.5.sp)
        }
        Spacer(Modifier.width(12.dp))
        if (granted) {
            Text(
                s.granted,
                color = Good,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(Good.copy(alpha = 0.12f))
                    .border(1.dp, Good.copy(alpha = 0.35f), RoundedCornerShape(50))
                    .padding(horizontal = 11.dp, vertical = 4.dp),
            )
        } else {
            Text(
                s.grant,
                color = Color.White,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(BlueMid)
                    .border(1.dp, BlueLight.copy(alpha = 0.45f), RoundedCornerShape(50))
                    .clickable(onClick = onGrant)
                    .padding(horizontal = 13.dp, vertical = 5.dp),
            )
        }
    }
}
