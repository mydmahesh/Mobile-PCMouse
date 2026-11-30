package com.mydmahesh.phonemouse.hid

/** Encodes relative mouse movements using the four-byte Boot Mouse-style HID report. */
class MouseReportEncoder(private val sensitivity: Float = DEFAULT_SENSITIVITY) {
    init {
        require(sensitivity > 0f && sensitivity.isFinite()) { "Sensitivity must be positive and finite." }
    }

    private var buttons = 0
    private var remainderX = 0f
    private var remainderY = 0f
    private var remainderWheel = 0f

    fun setButton(button: MouseButton, pressed: Boolean): ByteArray =
        report(
            buttons = if (pressed) buttons or button.mask else buttons and button.mask.inv(),
            dx = 0,
            dy = 0,
            wheel = 0,
        )

    fun move(deltaX: Float, deltaY: Float): ByteArray? {
        remainderX += deltaX * sensitivity
        remainderY += deltaY * sensitivity
        val dx = remainderX.toInt().coerceIn(MIN_AXIS_VALUE, MAX_AXIS_VALUE)
        val dy = remainderY.toInt().coerceIn(MIN_AXIS_VALUE, MAX_AXIS_VALUE)
        remainderX -= dx
        remainderY -= dy
        return if (dx != 0 || dy != 0) report(buttons, dx, dy, 0) else null
    }

    fun scroll(deltaY: Float, reversed: Boolean = false): ByteArray? {
        val direction = if (reversed) 1f else -1f
        remainderWheel += direction * deltaY / SCROLL_DIVISOR
        val wheel = remainderWheel.toInt().coerceIn(MIN_AXIS_VALUE, MAX_AXIS_VALUE)
        remainderWheel -= wheel
        return if (wheel != 0) report(buttons, 0, 0, wheel) else null
    }

    fun releaseAllButtons(): ByteArray? {
        if (buttons == 0) return null
        buttons = 0
        return report(buttons, 0, 0, 0)
    }

    private fun report(buttons: Int, dx: Int, dy: Int, wheel: Int): ByteArray {
        this.buttons = buttons
        return byteArrayOf(
            buttons.toByte(),
            dx.coerceIn(MIN_AXIS_VALUE, MAX_AXIS_VALUE).toByte(),
            dy.coerceIn(MIN_AXIS_VALUE, MAX_AXIS_VALUE).toByte(),
            wheel.coerceIn(MIN_AXIS_VALUE, MAX_AXIS_VALUE).toByte(),
        )
    }

    companion object {
        const val DEFAULT_SENSITIVITY = 1.6f
        private const val SCROLL_DIVISOR = 6f
        private const val MIN_AXIS_VALUE = -127
        private const val MAX_AXIS_VALUE = 127
    }
}

enum class MouseButton(val mask: Int) {
    LEFT(0x01),
    RIGHT(0x02),
    MIDDLE(0x04),
}
