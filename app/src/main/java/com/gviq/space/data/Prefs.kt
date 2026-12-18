package com.gviq.space.data

import android.content.Context
import java.util.Locale
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

enum class Lang(val tag: String) { ID("id"), EN("en") }

/** filter = NotificationManager.INTERRUPTION_FILTER_* (PRIORITY=2, NONE=3, ALARMS=4) */
enum class DndLevel(val filter: Int) { PRIORITY(2), ALARMS(4), SILENT(3) }

enum class WaveMode { OFF, CALM, NORMAL }

enum class OverlayItem { TEMP, FPS, GPU, BATTERY, RAM, CLOCK }

fun defaultLanguage(): Lang =
    if (Locale.getDefault().language in setOf("id", "in")) Lang.ID else Lang.EN

data class AppSettings(
    val language: Lang = defaultLanguage(),
    val overlayEnabled: Boolean = true,
    val overlayItems: Set<OverlayItem> = setOf(
        OverlayItem.TEMP, OverlayItem.FPS, OverlayItem.GPU, OverlayItem.BATTERY,
    ),
    val overlayAtTop: Boolean = true,
    val overlayCollapsed: Boolean = false,
    val dndEnabled: Boolean = true,
    val dndLevel: DndLevel = DndLevel.PRIORITY,
    val waveMode: WaveMode = WaveMode.NORMAL,
    val tiltEnabled: Boolean = true,
    val headerStats: Boolean = true,
    val soundEnabled: Boolean = true,
    val hapticEnabled: Boolean = true,
    val controllerEnabled: Boolean = true,
    val forceShow: Set<String> = emptySet(),   // aplikasi yang dipaksa tampil sebagai game
    val forceHide: Set<String> = emptySet(),   // game yang disembunyikan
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

    private inline fun <reified T : Enum<T>> enumOf(name: String?, default: T): T =
        enumValues<T>().firstOrNull { it.name == name } ?: default

    private fun load(): AppSettings {
        val d = AppSettings()
        return AppSettings(
            language = enumOf(sp.getString("lang", null), d.language),
            overlayEnabled = sp.getBoolean("ov_on", d.overlayEnabled),
            overlayItems = sp.getStringSet("ov_items", null)
                ?.mapNotNull { n -> OverlayItem.values().firstOrNull { it.name == n } }
                ?.toSet()
                ?: d.overlayItems,
            overlayAtTop = sp.getBoolean("ov_top", d.overlayAtTop),
            overlayCollapsed = sp.getBoolean("ov_collapsed", d.overlayCollapsed),
            dndEnabled = sp.getBoolean("dnd_on", d.dndEnabled),
            dndLevel = enumOf(sp.getString("dnd_level", null), d.dndLevel),
            waveMode = enumOf(sp.getString("wave", null), d.waveMode),
            tiltEnabled = sp.getBoolean("tilt", d.tiltEnabled),
            headerStats = sp.getBoolean("header_stats", d.headerStats),
            soundEnabled = sp.getBoolean("sound", d.soundEnabled),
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
            .putBoolean("ov_on", s.overlayEnabled)
            .putStringSet("ov_items", s.overlayItems.map { it.name }.toSet())
            .putBoolean("ov_top", s.overlayAtTop)
            .putBoolean("ov_collapsed", s.overlayCollapsed)
            .putBoolean("dnd_on", s.dndEnabled)
            .putString("dnd_level", s.dndLevel.name)
            .putString("wave", s.waveMode.name)
            .putBoolean("tilt", s.tiltEnabled)
            .putBoolean("header_stats", s.headerStats)
            .putBoolean("sound", s.soundEnabled)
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
