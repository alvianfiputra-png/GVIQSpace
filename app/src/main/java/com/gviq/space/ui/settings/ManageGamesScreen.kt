package com.gviq.space.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gviq.space.audio.LocalSoundFx
import com.gviq.space.audio.Sfx
import com.gviq.space.data.AppItem
import com.gviq.space.data.AppSettings
import com.gviq.space.data.isVisible
import com.gviq.space.i18n.LocalStrings
import com.gviq.space.ui.common.AppIcon
import com.gviq.space.ui.common.ScreenTopBar
import com.gviq.space.ui.common.SectionLabel
import com.gviq.space.ui.common.StaticBackground
import com.gviq.space.ui.theme.BlueLight
import com.gviq.space.ui.theme.BlueMid
import com.gviq.space.ui.theme.TextSecondary

/** Tambah (aplikasi apa pun) atau sembunyikan game dari daftar GVIQ Space. */
@Composable
fun ManageGamesScreen(
    apps: List<AppItem>,
    settings: AppSettings,
    onSetVisible: (String, Boolean) -> Unit,
    onBack: () -> Unit,
) {
    val s = LocalStrings.current
    var query by remember { mutableStateOf("") }
    val filtered = remember(apps, query) { apps.filter { it.label.contains(query, ignoreCase = true) } }
    val detected = remember(filtered) { filtered.filter { it.autoGame } }
    val others = remember(filtered) { filtered.filterNot { it.autoGame } }

    Box(Modifier.fillMaxSize()) {
        StaticBackground()
        Column(Modifier.fillMaxSize().displayCutoutPadding().imePadding()) {
            ScreenTopBar(s.manageGames, onBack)
            SearchField(query, s.searchHint, s.clear) { query = it }

            LazyColumn(
                Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 22.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                if (detected.isNotEmpty()) {
                    item(key = "header_detected") {
                        Column(Modifier.widthIn(max = 700.dp).fillMaxWidth()) {
                            SectionLabel("${s.secDetected} (${detected.size})")
                        }
                    }
                    items(detected, key = { it.packageName }) { app ->
                        val visible = app.isVisible(settings.forceShow, settings.forceHide)
                        val badge = if (!visible) s.hiddenManual else null
                        AppRow(app, visible, badge, Color(0xFFFFB74D)) {
                            onSetVisible(app.packageName, it)
                        }
                    }
                }
                if (others.isNotEmpty()) {
                    item(key = "header_others") {
                        Column(Modifier.widthIn(max = 700.dp).fillMaxWidth()) {
                            SectionLabel("${s.secOthers} (${others.size})")
                        }
                    }
                    items(others, key = { it.packageName }) { app ->
                        val visible = app.isVisible(settings.forceShow, settings.forceHide)
                        val badge = if (visible) s.addedManual else null
                        AppRow(app, visible, badge, Color(0xFF69F0AE)) {
                            onSetVisible(app.packageName, it)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchField(
    value: String,
    hint: String,
    clearLabel: String,
    onValueChange: (String) -> Unit,
) {
    val shape = RoundedCornerShape(50)
    Box(Modifier.fillMaxWidth().padding(horizontal = 22.dp, vertical = 4.dp), contentAlignment = Alignment.Center) {
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            textStyle = TextStyle(color = Color.White, fontSize = 14.sp),
            cursorBrush = SolidColor(BlueLight),
            modifier = Modifier.widthIn(max = 700.dp).fillMaxWidth(),
            decorationBox = { inner ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(shape)
                        .background(Color.White.copy(alpha = 0.08f))
                        .border(1.dp, Color.White.copy(alpha = 0.14f), shape)
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.weight(1f)) {
                        if (value.isEmpty()) Text(hint, color = TextSecondary, fontSize = 14.sp)
                        inner()
                    }
                    if (value.isNotEmpty()) {
                        val sfx = LocalSoundFx.current
                        Icon(
                            Icons.Filled.Close,
                            contentDescription = clearLabel,
                            tint = TextSecondary,
                            modifier = Modifier
                                .size(18.dp)
                                .clickable {
                                    sfx?.play(Sfx.CLICK)
                                    onValueChange("")
                                },
                        )
                    }
                }
            },
        )
    }
}

@Composable
private fun AppRow(
    app: AppItem,
    visible: Boolean,
    statusBadge: String?,
    badgeColor: Color,
    onToggle: (Boolean) -> Unit,
) {
    val sfx = LocalSoundFx.current
    val shape = RoundedCornerShape(14.dp)
    Row(
        Modifier
            .widthIn(max = 700.dp)
            .fillMaxWidth()
            .clip(shape)
            .background(Color.White.copy(alpha = if (visible) 0.06f else 0.03f))
            .border(
                1.dp,
                if (visible) Color.White.copy(alpha = 0.10f) else Color.White.copy(alpha = 0.05f),
                shape,
            )
            .clickable {
                sfx?.play(Sfx.CLICK)
                onToggle(!visible)
            }
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AppIcon(app.packageName, 38.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    app.label,
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (statusBadge != null) {
                    Spacer(Modifier.width(8.dp))
                    Text(
                        statusBadge,
                        color = badgeColor,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(badgeColor.copy(alpha = 0.14f))
                            .padding(horizontal = 7.dp, vertical = 2.dp),
                    )
                }
            }
            Text(
                app.packageName,
                color = TextSecondary.copy(alpha = 0.65f),
                fontSize = 10.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.width(10.dp))
        Switch(
            checked = visible,
            onCheckedChange = {
                sfx?.play(Sfx.CLICK)
                onToggle(it)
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
