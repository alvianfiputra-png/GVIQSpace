package com.gviq.space.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
        Column(Modifier.fillMaxSize().safeDrawingPadding()) {
            ScreenTopBar(s.manageGames, onBack)
            SearchField(query, s.searchHint) { query = it }

            LazyColumn(
                Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 24.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                if (detected.isNotEmpty()) {
                    item(key = "header_detected") {
                        Column(Modifier.widthIn(max = 640.dp).fillMaxWidth()) { SectionLabel(s.secDetected) }
                    }
                    items(detected, key = { it.packageName }) { app ->
                        AppRow(app, app.isVisible(settings.forceShow, settings.forceHide)) {
                            onSetVisible(app.packageName, it)
                        }
                    }
                }
                if (others.isNotEmpty()) {
                    item(key = "header_others") {
                        Column(Modifier.widthIn(max = 640.dp).fillMaxWidth()) { SectionLabel(s.secOthers) }
                    }
                    items(others, key = { it.packageName }) { app ->
                        AppRow(app, app.isVisible(settings.forceShow, settings.forceHide)) {
                            onSetVisible(app.packageName, it)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchField(value: String, hint: String, onValueChange: (String) -> Unit) {
    val shape = RoundedCornerShape(50)
    Box(Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 4.dp), contentAlignment = Alignment.Center) {
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            textStyle = TextStyle(color = Color.White, fontSize = 14.sp),
            cursorBrush = SolidColor(BlueLight),
            modifier = Modifier.widthIn(max = 640.dp).fillMaxWidth(),
            decorationBox = { inner ->
                Box(
                    Modifier
                        .fillMaxWidth()
                        .clip(shape)
                        .background(Color.White.copy(alpha = 0.08f))
                        .border(1.dp, Color.White.copy(alpha = 0.12f), shape)
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                ) {
                    if (value.isEmpty()) Text(hint, color = TextSecondary, fontSize = 14.sp)
                    inner()
                }
            },
        )
    }
}

@Composable
private fun AppRow(app: AppItem, visible: Boolean, onToggle: (Boolean) -> Unit) {
    Row(
        Modifier
            .widthIn(max = 640.dp)
            .fillMaxWidth()
            .clickable { onToggle(!visible) }
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AppIcon(app.packageName, 40.dp)
        Spacer(Modifier.width(14.dp))
        Text(
            app.label,
            color = Color.White,
            fontSize = 15.sp,
            maxLines = 1,
            modifier = Modifier.weight(1f),
        )
        Switch(
            checked = visible,
            onCheckedChange = onToggle,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = BlueMid,
                uncheckedThumbColor = TextSecondary,
                uncheckedTrackColor = Color.White.copy(alpha = 0.10f),
                uncheckedBorderColor = Color.White.copy(alpha = 0.25f),
            ),
        )
    }
}
