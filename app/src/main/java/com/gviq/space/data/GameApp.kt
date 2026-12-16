package com.gviq.space.data

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap

@Immutable
data class GameApp(
    val packageName: String,
    val label: String,
    val genre: String,
    val accent: Color,
    val icon: ImageBitmap,
    val backdrop: ImageBitmap, // logo di-zoom + dikecilkan, jadi latar kartu
)
