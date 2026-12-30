package com.gviq.space.data

import android.content.Context
import android.net.Uri
import org.json.JSONArray
import org.json.JSONObject

/**
 * Backup & restore JSON (pengaturan, daftar game manual, dan statistik bermain)
 * menggunakan Storage Access Framework tanpa izin penyimpanan khusus.
 */
object BackupManager {

    private const val BACKUP_VERSION = 1

    fun exportToUri(context: Context, uri: Uri): Boolean = runCatching {
        val prefs = Prefs.get(context).settings.value
        val statsObj = PlayStats.get(context).toJsonObject()

        val settingsObj = JSONObject().apply {
            put("lang", prefs.language.name)
            put("game_sort", prefs.gameSort.name)
            put("keep_on", prefs.keepScreenOn)
            put("ov_on", prefs.overlayEnabled)
            put("ov_items", JSONArray(prefs.overlayItems.map { it.name }))
            put("ov_top", prefs.overlayAtTop)
            put("ov_collapsed", prefs.overlayCollapsed)
            put("ov_alpha", prefs.overlayOpacity)
            put("ov_scale", prefs.overlayScale.name)
            put("ov_rate", prefs.overlayRefreshSec)
            put("temp_warn", prefs.tempWarningC)
            put("wave", prefs.waveMode.name)
            put("tilt", prefs.tiltEnabled)
            put("header_stats", prefs.headerStats)
            put("sound", prefs.soundEnabled)
            put("sound_vol", prefs.soundVolume)
            put("haptic", prefs.hapticEnabled)
            put("controller", prefs.controllerEnabled)
            put("force_show", JSONArray(prefs.forceShow.toList()))
            put("force_hide", JSONArray(prefs.forceHide.toList()))
        }

        val root = JSONObject().apply {
            put("version", BACKUP_VERSION)
            put("app", "GVIQ Space")
            put("exportedAt", System.currentTimeMillis())
            put("settings", settingsObj)
            put("stats", statsObj)
        }

        context.contentResolver.openOutputStream(uri)?.use { out ->
            out.write(root.toString(2).toByteArray(Charsets.UTF_8))
        } ?: return@runCatching false
        true
    }.getOrDefault(false)

    fun importFromUri(context: Context, uri: Uri): Boolean = runCatching {
        val text = context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)
            ?.use { it.readText() } ?: return@runCatching false
        val root = JSONObject(text)
        if (!root.has("settings") && !root.has("stats")) return@runCatching false

        root.optJSONObject("settings")?.let { sObj ->
            Prefs.get(context).update { cur ->
                val items = sObj.optJSONArray("ov_items")?.toStringSet()
                    ?.mapNotNull { n -> OverlayItem.values().firstOrNull { it.name == n } }
                    ?.toSet()
                    ?.takeIf { it.isNotEmpty() }
                    ?: cur.overlayItems

                cur.copy(
                    language = enumOr(sObj.optString("lang"), cur.language),
                    gameSort = enumOr(sObj.optString("game_sort"), cur.gameSort),
                    keepScreenOn = sObj.optBoolean("keep_on", cur.keepScreenOn),
                    overlayEnabled = sObj.optBoolean("ov_on", cur.overlayEnabled),
                    overlayItems = items,
                    overlayAtTop = sObj.optBoolean("ov_top", cur.overlayAtTop),
                    overlayCollapsed = sObj.optBoolean("ov_collapsed", cur.overlayCollapsed),
                    overlayOpacity = sObj.optInt("ov_alpha", cur.overlayOpacity).coerceIn(40, 100),
                    overlayScale = enumOr(sObj.optString("ov_scale"), cur.overlayScale),
                    overlayRefreshSec = sObj.optInt("ov_rate", cur.overlayRefreshSec).coerceIn(1, 3),
                    tempWarningC = sObj.optInt("temp_warn", cur.tempWarningC),
                    waveMode = enumOr(sObj.optString("wave"), cur.waveMode),
                    tiltEnabled = sObj.optBoolean("tilt", cur.tiltEnabled),
                    headerStats = sObj.optBoolean("header_stats", cur.headerStats),
                    soundEnabled = sObj.optBoolean("sound", cur.soundEnabled),
                    soundVolume = sObj.optInt("sound_vol", cur.soundVolume).coerceIn(10, 100),
                    hapticEnabled = sObj.optBoolean("haptic", cur.hapticEnabled),
                    controllerEnabled = sObj.optBoolean("controller", cur.controllerEnabled),
                    forceShow = sObj.optJSONArray("force_show")?.toStringSet() ?: cur.forceShow,
                    forceHide = sObj.optJSONArray("force_hide")?.toStringSet() ?: cur.forceHide,
                    setupPromptShown = true,
                )
            }
        }

        root.optJSONObject("stats")?.let { stObj ->
            PlayStats.get(context).restoreFromJsonObject(stObj)
        }
        true
    }.getOrDefault(false)

    private inline fun <reified T : Enum<T>> enumOr(name: String, fallback: T): T =
        enumValues<T>().firstOrNull { it.name == name } ?: fallback

    private fun JSONArray.toStringSet(): Set<String> {
        val out = LinkedHashSet<String>(length())
        for (i in 0 until length()) {
            val v = optString(i)
            if (v.isNotEmpty()) out.add(v)
        }
        return out
    }
}
