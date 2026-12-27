package com.gviq.space.data

import android.content.Context
import java.time.LocalDate
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

data class DayStat(val ms: Long, val sessions: Int)

data class GameStat(
    val total: Long,
    val sessions: Int,
    val last: Long,
    val days: Map<Long, DayStat>, // kunci = hari (epoch day)
)

/** Statistik durasi bermain per game, disimpan sebagai JSON kecil di SharedPreferences. */
class PlayStats private constructor(context: Context) {

    private val sp = context.getSharedPreferences("gviq_stats", Context.MODE_PRIVATE)
    private val _data = MutableStateFlow(load())
    val data: StateFlow<Map<String, GameStat>> = _data.asStateFlow()

    @Synchronized
    fun addSession(pkg: String, startMs: Long, durationMs: Long) {
        if (durationMs < MIN_SESSION_MS) return
        val old = _data.value[pkg]
        val day = LocalDate.now().toEpochDay()
        val prev = old?.days?.get(day)
        val days = ((old?.days ?: emptyMap()) +
            (day to DayStat((prev?.ms ?: 0L) + durationMs, (prev?.sessions ?: 0) + 1)))
            .filterKeys { it >= day - KEEP_DAYS }
        val updated = GameStat(
            total = (old?.total ?: 0L) + durationMs,
            sessions = (old?.sessions ?: 0) + 1,
            last = startMs + durationMs,
            days = days,
        )
        _data.value = _data.value + (pkg to updated)
        save()
    }

    @Synchronized
    fun clear() {
        _data.value = emptyMap()
        sp.edit().remove("data").apply()
    }

    private fun save() {
        val root = JSONObject()
        for ((pkg, st) in _data.value) {
            val days = JSONObject()
            for ((k, v) in st.days) days.put(k.toString(), JSONArray().put(v.ms).put(v.sessions))
            root.put(
                pkg,
                JSONObject().put("t", st.total).put("n", st.sessions).put("l", st.last).put("d", days),
            )
        }
        sp.edit().putString("data", root.toString()).apply()
    }

    private fun load(): Map<String, GameStat> = runCatching {
        val root = JSONObject(sp.getString("data", "{}") ?: "{}")
        val out = HashMap<String, GameStat>()
        for (pkg in root.keys()) {
            val o = root.getJSONObject(pkg)
            val days = HashMap<Long, DayStat>()
            val dObj = o.optJSONObject("d")
            if (dObj != null) {
                for (k in dObj.keys()) {
                    val a = dObj.getJSONArray(k)
                    days[k.toLong()] = DayStat(a.getLong(0), a.getInt(1))
                }
            }
            out[pkg] = GameStat(o.getLong("t"), o.getInt("n"), o.getLong("l"), days)
        }
        out
    }.getOrDefault(emptyMap())

    companion object {
        private const val MIN_SESSION_MS = 10_000L   // sesi < 10 detik diabaikan
        private const val KEEP_DAYS = 60L

        @Volatile private var instance: PlayStats? = null

        fun get(context: Context): PlayStats =
            instance ?: synchronized(this) {
                instance ?: PlayStats(context.applicationContext).also { instance = it }
            }
    }
}
