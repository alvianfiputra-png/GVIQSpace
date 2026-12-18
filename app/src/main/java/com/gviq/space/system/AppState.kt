package com.gviq.space.system

/** Status proses yang dipakai bersama oleh Activity dan Service. */
object AppState {
    @Volatile var gvIqVisible = false     // GVIQ Space sedang terlihat
    @Volatile var sessionActive = false   // ada game yang dibuka dari GVIQ Space dan sedang dipantau
    @Volatile var serviceRunning = false  // service pemantau sesi sedang berjalan
}
