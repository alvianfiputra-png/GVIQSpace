package com.gviq.space.ui.settings

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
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
import com.gviq.space.data.DndLevel
import com.gviq.space.data.Lang
import com.gviq.space.data.OverlayItem
import com.gviq.space.data.WaveMode
import com.gviq.space.i18n.LocalStrings
import com.gviq.space.i18n.Strings
import com.gviq.space.system.Permissions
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

private val Warning = Color(0xFFFFB74D)
private val Good = Color(0xFF69F0AE)

@Suppress("DEPRECATION")
@Composable
fun SettingsScreen(
    settings: AppSettings,
    onChange: ((AppSettings) -> AppSettings) -> Unit,
    onManageGames: () -> Unit,
    onBack: () -> Unit,
) {
    val s = LocalStrings.current
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current

    // Status izin disegarkan setiap kembali dari layar pengaturan sistem
    var tick by remember { mutableIntStateOf(0) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { tick++ }
    val overlayOk = remember(tick) { Permissions.canDrawOverlays(context) }
    val usageOk = remember(tick) { Permissions.hasUsageAccess(context) }
    val dndOk = remember(tick) { Permissions.hasDndAccess(context) }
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
        Column(Modifier.fillMaxSize().safeDrawingPadding()) {
            ScreenTopBar(s.settings, onBack)

            Column(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Column(Modifier.widthIn(max = 640.dp).fillMaxWidth()) {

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

                        SmallLabel(s.overlayItems)
                        OverlayItem.values().toList().chunked(3).forEach { rowItems ->
                            Row(
                                Modifier.padding(horizontal = 14.dp, vertical = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                rowItems.forEach { item ->
                                    ChipToggle(itemLabel(item, s), item in settings.overlayItems) {
                                        onChange { cur ->
                                            cur.copy(
                                                overlayItems = if (item in cur.overlayItems) {
                                                    cur.overlayItems - item
                                                } else {
                                                    cur.overlayItems + item
                                                },
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        SmallLabel(s.overlayPos)
                        SegmentRow(listOf(s.posTop, s.posBottom), if (settings.overlayAtTop) 0 else 1) { i ->
                            onChange { it.copy(overlayAtTop = i == 0) }
                        }
                        ToggleRow(
                            title = s.overlayCollapsedStart,
                            checked = settings.overlayCollapsed,
                        ) { v -> onChange { it.copy(overlayCollapsed = v) } }
                    }

                    // ---- DND ----
                    SectionLabel(s.secDnd)
                    GlassCard {
                        ToggleRow(
                            title = s.dndAuto,
                            subtitle = s.dndAutoSub,
                            checked = settings.dndEnabled,
                        ) { v -> onChange { it.copy(dndEnabled = v) } }
                        if (settings.dndEnabled && !dndOk) {
                            Text(
                                s.dndNeedPerm,
                                color = Warning,
                                fontSize = 12.sp,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp),
                            )
                        }
                        SmallLabel(s.dndLevel)
                        SegmentRow(
                            listOf(s.dndPriority, s.dndAlarms, s.dndSilent),
                            settings.dndLevel.ordinal,
                        ) { i -> onChange { it.copy(dndLevel = DndLevel.values()[i]) } }
                    }

                    // ---- Tampilan ----
                    SectionLabel(s.secDisplay)
                    GlassCard {
                        SmallLabel(s.waveMode)
                        SegmentRow(
                            listOf(s.waveOff, s.waveCalm, s.waveNormal),
                            settings.waveMode.ordinal,
                        ) { i -> onChange { it.copy(waveMode = WaveMode.values()[i]) } }
                        ToggleRow(title = s.tilt, checked = settings.tiltEnabled) { v ->
                            onChange { it.copy(tiltEnabled = v) }
                        }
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
                        PermissionRow(s.permUsage, s.permUsageDesc, usageOk) {
                            Permissions.open(context, Permissions.usageIntent())
                        }
                        PermissionRow(s.permDnd, s.permDndDesc, dndOk) {
                            Permissions.open(context, Permissions.dndIntent())
                        }
                        PermissionRow(s.permNotif, s.permNotifDesc, notifOk) {
                            if (Build.VERSION.SDK_INT >= 33) {
                                notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                        }
                    }

                    // ---- FPS ----
                    SectionLabel(s.secFps)
                    GlassCard {
                        Text(
                            s.fpsInfo,
                            color = TextSecondary,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        )
                        Text(
                            adbCommand,
                            color = BlueLight,
                            fontSize = 12.sp,
                            fontFamily = FontFamily.Monospace,
                            modifier = Modifier.padding(horizontal = 14.dp),
                        )
                        Row(
                            Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            ChipToggle(if (copied) s.copied else s.copyCommand, false) {
                                clipboard.setText(AnnotatedString(adbCommand))
                                copied = true
                            }
                            Text(
                                if (dumpOk) s.granted else s.notGranted,
                                color = if (dumpOk) Good else Warning,
                                fontSize = 12.sp,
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
                    Spacer(Modifier.height(28.dp))
                }
            }
        }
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
            Text(title, color = Color.White, fontSize = 15.sp)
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
            Text(title, color = Color.White, fontSize = 15.sp)
            Text(desc, color = TextSecondary, fontSize = 12.sp)
        }
        Spacer(Modifier.width(12.dp))
        if (granted) {
            Text(s.granted, color = Good, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        } else {
            Text(
                s.grant,
                color = Color.White,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(Color(0xFF1565C0))
                    .clickable(onClick = onGrant)
                    .padding(horizontal = 14.dp, vertical = 7.dp),
            )
        }
    }
}
