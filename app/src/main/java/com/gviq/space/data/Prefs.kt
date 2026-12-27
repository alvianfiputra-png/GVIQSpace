package com.gviq.space.data

import android.content.Context
import java.util.Locale
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

enum class Lang(val tag: String) { ID("id"), EN("en") }

enum class WaveMode { OFF, CALM, NORMAL }

enum class OverlayItem { TEMP, FPS, GPU, BATTERY, RAM, CLOCK }

enum class OverlayScale(val factor: Float) { COMPACT(0.86f), NORMAL(1.0f), LARGE(1.16f) }

enum class GameSort { NAME, LAST_PLAYED, MOST_PLAYED }

fun defaultLanguage(): Lang =
    if (Locale.getDefault().language in setOf("id", "in")) Lang.ID else Lang.EN

data class AppSettings(
    val language: Lang = defaultLanguage(),
    val gameSort: GameSort = GameSort.LAST_PLAYED,
    val keepScreenOn: Boolean = false,
    val overlayEnabled: Boolean = true,
    val overlayItems: Set<OverlayItem> = setOf(
        OverlayItem.TEMP, OverlayItem.FPS, OverlayItem.GPU, OverlayItem.BATTERY,
    ),
    val overlayAtTop: Boolean = true,
    val overlayCollapsed: Boolean = false,
    val overlayOpacity: Int = 90,        // 40..100 %
    val overlayScale: OverlayScale = OverlayScale.NORMAL,
    val overlayRefreshSec: Int = 1,      // 1, 2, atau 3 detik
    val tempWarningC: Int = 44,          // 0 = mati, selain itu 40 / 44 / 48 °C
    val waveMode: WaveMode = WaveMode.NORMAL,
    val tiltEnabled: Boolean = true,
    val headerStats: Boolean = true,
    val soundEnabled: Boolean = true,
    val soundVolume: Int = 85,           // 10..100 %
    val hapticEnabled: Boolean = true,
    val controllerEnabled: Boolean = true,
    val forceShow: Set<String> = emptySet(),
    val forceHide: Set<String> = emptySet(),
    val setupPromptShown: Boolean = false,
)

/** Pengaturan disimpan di SharedPreferences dan dibagikan ke Activity maupun Service. */
class Prefs private constructor(context: Context) {

    private val sp = context.getSharedPreferences("gviq_settings", Context.MODE_PRIVATE)
    private val _settings = MutableStateFlow(load())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    fun update(transform: (AppSettings) -> AppSettings) {
        _settings.update(transform)
        save(_settings.value)
    }

    /** Kembalikan preferensi ke bawaan sambil menjaga daftar game manual pengguna. */
    fun resetPreferences() {
        update { cur ->
            AppSettings(
                language = cur.language,
                forceShow = cur.forceShow,
                forceHide = cur.forceHide,
                setupPromptShown = true,
            )
        }
    }

    private inline fun <reified T : Enum<T>> enumOf(name: String?, default: T): T =
        enumValues<T>().firstOrNull { it.name == name } ?: default

    private fun load(): AppSettings {
        val d = AppSettings()
        return AppSettings(
            language = enumOf(sp.getString("lang", null), d.language),
            gameSort = enumOf(sp.getString("game_sort", null), d.gameSort),
            keepScreenOn = sp.getBoolean("keep_on", d.keepScreenOn),
            overlayEnabled = sp.getBoolean("ov_on", d.overlayEnabled),
            overlayItems = sp.getStringSet("ov_items", null)
                ?.mapNotNull { n -> OverlayItem.values().firstOrNull { it.name == n } }
                ?.toSet()
                ?.takeIf { it.isNotEmpty() }
                ?: d.overlayItems,
            overlayAtTop = sp.getBoolean("ov_top", d.overlayAtTop),
            overlayCollapsed = sp.getBoolean("ov_collapsed", d.overlayCollapsed),
            overlayOpacity = sp.getInt("ov_alpha", d.overlayOpacity).coerceIn(40, 100),
            overlayScale = enumOf(sp.getString("ov_scale", null), d.overlayScale),
            overlayRefreshSec = sp.getInt("ov_rate", d.overlayRefreshSec).coerceIn(1, 3),
            tempWarningC = sp.getInt("temp_warn", d.tempWarningC),
            waveMode = enumOf(sp.getString("wave", null), d.waveMode),
            tiltEnabled = sp.getBoolean("tilt", d.tiltEnabled),
            headerStats = sp.getBoolean("header_stats", d.headerStats),
            soundEnabled = sp.getBoolean("sound", d.soundEnabled),
            soundVolume = sp.getInt("sound_vol", d.soundVolume).coerceIn(10, 100),
            hapticEnabled = sp.getBoolean("haptic", d.hapticEnabled),
            controllerEnabled = sp.getBoolean("controller", d.controllerEnabled),
            forceShow = sp.getStringSet("force_show", null)?.toSet() ?: emptySet(),
            forceHide = sp.getStringSet("force_hide", null)?.toSet() ?: emptySet(),
            setupPromptShown = sp.getBoolean("setup_shown", d.setupPromptShown),
        )
    }

    private fun save(s: AppSettings) {
        sp.edit()
            .putString("lang", s.language.name)
            .putString("game_sort", s.gameSort.name)
            .putBoolean("keep_on", s.keepScreenOn)
            .putBoolean("ov_on", s.overlayEnabled)
            .putStringSet("ov_items", s.overlayItems.map { it.name }.toSet())
            .putBoolean("ov_top", s.overlayAtTop)
            .putBoolean("ov_collapsed", s.overlayCollapsed)
            .putInt("ov_alpha", s.overlayOpacity)
            .putString("ov_scale", s.overlayScale.name)
            .putInt("ov_rate", s.overlayRefreshSec)
            .putInt("temp_warn", s.tempWarningC)
            .putString("wave", s.waveMode.name)
            .putBoolean("tilt", s.tiltEnabled)
            .putBoolean("header_stats", s.headerStats)
            .putBoolean("sound", s.soundEnabled)
            .putInt("sound_vol", s.soundVolume)
            .putBoolean("haptic", s.hapticEnabled)
            .putBoolean("controller", s.controllerEnabled)
            .putStringSet("force_show", s.forceShow)
            .putStringSet("force_hide", s.forceHide)
            .putBoolean("setup_shown", s.setupPromptShown)
            .apply()
    }

    companion object {
        @Volatile private var instance: Prefs? = null

        fun get(context: Context): Prefs =
            instance ?: synchronized(this) {
                instance ?: Prefs(context.applicationContext).also { instance = it }
            }
    }
}
