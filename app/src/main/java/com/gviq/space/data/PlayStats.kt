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
    val avgFps: Int? = null,      // rata-rata FPS historis (jika DUMP aktif)
    val peakTempC: Float? = null, // suhu puncak yang pernah tercatat (°C)
)

/** Statistik durasi & performa bermain per game, disimpan sebagai JSON di SharedPreferences. */
class PlayStats private constructor(context: Context) {

    private val sp = context.getSharedPreferences("gviq_stats", Context.MODE_PRIVATE)
    private val _data = MutableStateFlow(load())
    val data: StateFlow<Map<String, GameStat>> = _data.asStateFlow()

    @Synchronized
    fun addSession(
        pkg: String,
        startMs: Long,
        durationMs: Long,
        sessionAvgFps: Int? = null,
        sessionPeakTempC: Float? = null,
    ) {
        if (durationMs < MIN_SESSION_MS) return
        val old = _data.value[pkg]
        val day = LocalDate.now().toEpochDay()
        val prev = old?.days?.get(day)
        val days = ((old?.days ?: emptyMap()) +
            (day to DayStat((prev?.ms ?: 0L) + durationMs, (prev?.sessions ?: 0) + 1)))
            .filterKeys { it >= day - KEEP_DAYS }

        val mergedAvgFps = when {
            sessionAvgFps == null || sessionAvgFps <= 0 -> old?.avgFps
            old?.avgFps == null -> sessionAvgFps
            else -> ((old.avgFps * old.sessions) + sessionAvgFps) / (old.sessions + 1)
        }
        val mergedPeakTemp = when {
            sessionPeakTempC == null || sessionPeakTempC <= 0f -> old?.peakTempC
            old?.peakTempC == null -> sessionPeakTempC
            else -> maxOf(old.peakTempC, sessionPeakTempC)
        }

        val updated = GameStat(
            total = (old?.total ?: 0L) + durationMs,
            sessions = (old?.sessions ?: 0) + 1,
            last = startMs + durationMs,
            days = days,
            avgFps = mergedAvgFps,
            peakTempC = mergedPeakTemp,
        )
        _data.value = _data.value + (pkg to updated)
        save()
    }

    @Synchronized
    fun clear() {
        _data.value = emptyMap()
        sp.edit().remove("data").apply()
    }

    @Synchronized
    fun toJsonObject(): JSONObject = encode(_data.value)

    @Synchronized
    fun restoreFromJsonObject(obj: JSONObject) {
        val decoded = decode(obj)
        _data.value = decoded
        save()
    }

    private fun save() {
        sp.edit().putString("data", encode(_data.value).toString()).apply()
    }

    private fun load(): Map<String, GameStat> = runCatching {
        val raw = sp.getString("data", "{}") ?: "{}"
        decode(JSONObject(raw))
    }.getOrDefault(emptyMap())

    private fun encode(map: Map<String, GameStat>): JSONObject {
        val root = JSONObject()
        for ((pkg, st) in map) {
            val days = JSONObject()
            for ((k, v) in st.days) days.put(k.toString(), JSONArray().put(v.ms).put(v.sessions))
            val o = JSONObject()
                .put("t", st.total)
                .put("n", st.sessions)
                .put("l", st.last)
                .put("d", days)
            st.avgFps?.let { o.put("f", it) }
            st.peakTempC?.let { o.put("tp", it.toDouble()) }
            root.put(pkg, o)
        }
        return root
    }

    private fun decode(root: JSONObject): Map<String, GameStat> {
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
            val avgFps = if (o.has("f") && !o.isNull("f")) o.optInt("f").takeIf { it > 0 } else null
            val peakTemp = if (o.has("tp") && !o.isNull("tp")) {
                o.optDouble("tp").toFloat().takeIf { it in 5f..120f }
            } else {
                null
            }
            out[pkg] = GameStat(o.getLong("t"), o.getInt("n"), o.getLong("l"), days, avgFps, peakTemp)
        }
        return out
    }

    companion object {
        private const val MIN_SESSION_MS = 10_000L
        private const val KEEP_DAYS = 60L

        @Volatile private var instance: PlayStats? = null

        fun get(context: Context): PlayStats =
            instance ?: synchronized(this) {
                instance ?: PlayStats(context.applicationContext).also { instance = it }
            }
    }
}
