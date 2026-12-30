package com.gviq.space

import com.gviq.space.data.AppItem
import com.gviq.space.data.isVisible
import kotlin.math.roundToInt
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GviqCoreTest {

    @Test
    fun appVisibility_respectsHideOverShowOverAuto() {
        val autoGame = AppItem("com.example.game", "Game", autoGame = true, stamp = 1L)
        val regularApp = AppItem("com.example.app", "App", autoGame = false, stamp = 1L)

        // Default rules
        assertTrue(autoGame.isVisible(emptySet(), emptySet()))
        assertFalse(regularApp.isVisible(emptySet(), emptySet()))

        // Manual show promotes non-game app
        assertTrue(regularApp.isVisible(setOf(regularApp.packageName), emptySet()))

        // Manual hide always wins over auto and show
        assertFalse(autoGame.isVisible(setOf(autoGame.packageName), setOf(autoGame.packageName)))
    }

    @Test
    fun fpsDeltaCalculation_accuracyCheck() {
        // 60 FPS: 16.666667ms spacing
        val ts60 = (0L..60L).map { it * 16_666_667L }
        val span60 = ts60.last() - ts60.first()
        val fps60 = ((ts60.size - 1) * 1_000_000_000.0 / span60).roundToInt()
        assertEquals(60, fps60)

        // 120 FPS: 8.333333ms spacing
        val ts120 = (0L..120L).map { it * 8_333_333L }
        val span120 = ts120.last() - ts120.first()
        val fps120 = ((ts120.size - 1) * 1_000_000_000.0 / span120).roundToInt()
        assertEquals(120, fps120)
    }

    @Test
    fun gpuBusyDelta_handles64BitCounters() {
        val prevBusy = 5_000_000_000L
        val prevTotal = 10_000_000_000L
        val curBusy = 5_750_000_000L
        val curTotal = 11_000_000_000L

        val pct = (((curBusy - prevBusy) * 100.0) / (curTotal - prevTotal)).toInt()
        assertEquals(75, pct)
    }
}
