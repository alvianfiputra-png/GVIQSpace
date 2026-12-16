package com.gviq.space.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val Scheme = darkColorScheme(
    primary = BlueLight,
    onPrimary = NavyDeep,
    secondary = BlueMid,
    background = NavyDeep,
    onBackground = TextPrimary,
    surface = BlueDark,
    onSurface = TextPrimary,
)

@Composable
fun GVIQSpaceTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = Scheme, content = content)
}
