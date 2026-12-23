package com.gviq.space.system

/** Status proses yang dipakai bersama oleh Activity dan Service. */
object AppState {
    @Volatile var serviceRunning = false  // service pemantau sesi sedang berjalan
}
