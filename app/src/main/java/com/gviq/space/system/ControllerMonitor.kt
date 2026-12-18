package com.gviq.space.system

import android.content.Context
import android.hardware.input.InputManager
import android.os.Handler
import android.os.Looper
import android.view.InputDevice
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class ControllerInfo(val id: Int, val name: String, val battery: Int?)

/** Mendeteksi controller (kabel maupun nirkabel) yang terhubung ke HP. */
class ControllerMonitor(context: Context) : InputManager.InputDeviceListener {

    private val im = context.getSystemService(InputManager::class.java)
    private val _controllers = MutableStateFlow<List<ControllerInfo>>(emptyList())
    val controllers: StateFlow<List<ControllerInfo>> = _controllers.asStateFlow()

    fun start() {
        im.registerInputDeviceListener(this, Handler(Looper.getMainLooper()))
        refresh()
    }

    fun stop() {
        im.unregisterInputDeviceListener(this)
    }

    override fun onInputDeviceAdded(deviceId: Int) = refresh()
    override fun onInputDeviceRemoved(deviceId: Int) = refresh()
    override fun onInputDeviceChanged(deviceId: Int) = refresh()

    private fun refresh() {
        _controllers.value = im.inputDeviceIds.toList().mapNotNull { id ->
            val d = InputDevice.getDevice(id) ?: return@mapNotNull null
            if (d.isVirtual || !isController(d)) return@mapNotNull null
            ControllerInfo(id, d.name ?: "Controller", battery(d))
        }
    }

    private fun isController(d: InputDevice): Boolean {
        val s = d.sources
        return (s and InputDevice.SOURCE_GAMEPAD) == InputDevice.SOURCE_GAMEPAD ||
            (s and InputDevice.SOURCE_JOYSTICK) == InputDevice.SOURCE_JOYSTICK
    }

    private fun battery(d: InputDevice): Int? {
        val b = d.batteryState
        if (!b.isPresent) return null
        val c = b.capacity
        return if (c.isNaN()) null else (c * 100).toInt()
    }
}
