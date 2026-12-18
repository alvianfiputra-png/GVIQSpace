package com.gviq.space.system

import android.content.Context
import android.os.SystemClock
import android.view.InputDevice
import android.view.KeyEvent
import android.view.MotionEvent
import com.gviq.space.data.Prefs
import kotlin.math.abs
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

enum class ControllerAction { LEFT, RIGHT, CONFIRM, BACK, SETTINGS, STATS }

/** Menerjemahkan tombol dan stik controller menjadi aksi navigasi GVIQ Space. */
object ControllerInput {

    private val _events = MutableSharedFlow<ControllerAction>(extraBufferCapacity = 8)
    val events: SharedFlow<ControllerAction> = _events.asSharedFlow()

    private var axisDir = 0
    private var axisAt = 0L

    private fun enabled(c: Context) = Prefs.get(c).settings.value.controllerEnabled

    private fun fromPad(source: Int): Boolean =
        (source and InputDevice.SOURCE_GAMEPAD) == InputDevice.SOURCE_GAMEPAD ||
            (source and InputDevice.SOURCE_JOYSTICK) == InputDevice.SOURCE_JOYSTICK

    /** Mengembalikan true jika tombol ini milik controller dan sudah ditangani. */
    fun handleKey(context: Context, event: KeyEvent): Boolean {
        if (!enabled(context) || !fromPad(event.source)) return false
        val action = when (event.keyCode) {
            KeyEvent.KEYCODE_DPAD_LEFT, KeyEvent.KEYCODE_BUTTON_L1 -> ControllerAction.LEFT
            KeyEvent.KEYCODE_DPAD_RIGHT, KeyEvent.KEYCODE_BUTTON_R1 -> ControllerAction.RIGHT
            KeyEvent.KEYCODE_BUTTON_A, KeyEvent.KEYCODE_DPAD_CENTER -> ControllerAction.CONFIRM
            KeyEvent.KEYCODE_BUTTON_B -> ControllerAction.BACK
            KeyEvent.KEYCODE_BUTTON_START -> ControllerAction.SETTINGS
            KeyEvent.KEYCODE_BUTTON_SELECT, KeyEvent.KEYCODE_BUTTON_Y -> ControllerAction.STATS
            else -> return false
        }
        if (event.action == KeyEvent.ACTION_DOWN) {
            val repeatable = action == ControllerAction.LEFT || action == ControllerAction.RIGHT
            if (event.repeatCount == 0 || repeatable) _events.tryEmit(action)
        }
        return true
    }

    /** Stik analog kiri: geser kiri atau kanan untuk memilih game. */
    fun handleMotion(context: Context, event: MotionEvent): Boolean {
        if (!enabled(context) || !fromPad(event.source)) return false
        if (event.actionMasked != MotionEvent.ACTION_MOVE) return false

        val x = event.getAxisValue(MotionEvent.AXIS_X)
        val dir = when {
            x > 0.6f -> 1
            x < -0.6f -> -1
            else -> 0
        }
        if (dir == 0) {
            axisDir = 0
            return abs(x) > 0.05f
        }
        val now = SystemClock.uptimeMillis()
        if (dir != axisDir || now - axisAt > 280L) {
            axisDir = dir
            axisAt = now
            _events.tryEmit(if (dir > 0) ControllerAction.RIGHT else ControllerAction.LEFT)
        }
        return true
    }
}
