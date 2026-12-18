package com.gviq.space.system

import android.content.Context
import com.gviq.space.data.PlayStats

/**
 * Menyimpan sesi yang sedang berjalan agar tidak hilang jika proses dimatikan sistem.
 * Jika service pemantau tidak ada (izin belum diberikan), durasi dihitung sejak game dibuka
 * sampai pengguna kembali ke GVIQ Space.
 */
object ActiveSession {

    private const val MAX_FALLBACK_MS = 6 * 60 * 60 * 1000L

    private fun sp(c: Context) =
        c.applicationContext.getSharedPreferences("gviq_session", Context.MODE_PRIVATE)

    fun save(c: Context, pkg: String, startedAt: Long, playedMs: Long) {
        sp(c).edit()
            .putString("pkg", pkg)
            .putLong("start", startedAt)
            .putLong("played", playedMs)
            .apply()
    }

    fun flush(c: Context, playedMs: Long) {
        sp(c).edit().putLong("played", playedMs).apply()
    }

    fun clear(c: Context) {
        sp(c).edit().clear().apply()
    }

    /** Dipanggil tiap GVIQ Space dibuka: selesaikan sesi yang tertinggal. */
    fun finalizeStale(c: Context) {
        if (AppState.serviceRunning) return
        val store = sp(c)
        val pkg = store.getString("pkg", null) ?: return
        val start = store.getLong("start", 0L)
        val played = store.getLong("played", 0L)
        val duration =
            if (played > 0L) played else minOf(System.currentTimeMillis() - start, MAX_FALLBACK_MS)

        PlayStats.get(c).addSession(pkg, start, duration)
        clear(c)
        AppState.sessionActive = false
        ShortcutHelper.update(c)
    }
}
