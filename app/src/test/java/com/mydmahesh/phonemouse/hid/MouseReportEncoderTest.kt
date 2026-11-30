package com.mydmahesh.phonemouse.hid

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MouseReportEncoderTest {
    @Test
    fun `movement report includes sensitivity and signed relative axes`() {
        val encoder = MouseReportEncoder(sensitivity = 1f)

        assertArrayEquals(byteArrayOf(0, 12, -7, 0), encoder.move(12f, -7f))
    }

    @Test
    fun `fractional movement accumulates instead of disappearing`() {
        val encoder = MouseReportEncoder(sensitivity = 1f)

        assertNull(encoder.move(0.4f, 0.4f))
        assertArrayEquals(byteArrayOf(0, 1, 1, 0), encoder.move(0.7f, 0.7f))
    }

    @Test
    fun `large movement is split into reports rather than discarded`() {
        val encoder = MouseReportEncoder(sensitivity = 1f)

        assertArrayEquals(byteArrayOf(0, 127, -127, 0), encoder.move(250f, -250f))
        assertArrayEquals(byteArrayOf(0, 123, -123, 0), encoder.move(0f, 0f))
    }

    @Test
    fun `large wheel movement is split across reports without being discarded`() {
        val encoder = MouseReportEncoder()

        assertArrayEquals(byteArrayOf(0, 0, 0, -127), encoder.scroll(1_524f))
        assertArrayEquals(byteArrayOf(0, 0, 0, -127), encoder.scroll(0f))
        assertNull(encoder.scroll(0f))
    }

    @Test
    fun `button reports retain simultaneously pressed button state`() {
        val encoder = MouseReportEncoder()

        encoder.setButton(MouseButton.LEFT, true)
        assertArrayEquals(byteArrayOf(0x05, 0, 0, 0), encoder.setButton(MouseButton.MIDDLE, true))
        assertArrayEquals(byteArrayOf(0x04, 0, 0, 0), encoder.setButton(MouseButton.LEFT, false))
        assertArrayEquals(byteArrayOf(0, 0, 0, 0), encoder.releaseAllButtons())
        assertNull(encoder.releaseAllButtons())
    }

    @Test
    fun `scroll direction and fractional deltas are preserved`() {
        val encoder = MouseReportEncoder()

        assertNull(encoder.scroll(3f))
        assertArrayEquals(byteArrayOf(0, 0, 0, -1), encoder.scroll(3f))
        assertArrayEquals(byteArrayOf(0, 0, 0, 1), encoder.scroll(6f, reversed = true))
    }
}
