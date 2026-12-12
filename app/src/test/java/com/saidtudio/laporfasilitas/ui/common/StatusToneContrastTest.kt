package com.saidtudio.laporfasilitas.ui.common

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

/** Badge text has to stay readable: WCAG AA asks for 4.5:1 on small text. */
class StatusToneContrastTest {

    @Test
    fun `every tone keeps its text readable on its own background`() {
        StatusTone.entries.forEach { tone ->
            val ratio = contrast(tone.content, tone.container)
            assertTrue("$tone has contrast $ratio", ratio >= MIN_CONTRAST)
        }
    }

    private fun channel(value: Float): Double =
        if (value <= LINEAR_THRESHOLD) value / 12.92 else ((value + 0.055) / 1.055).pow(2.4)

    private fun luminance(color: Color): Double =
        0.2126 * channel(color.red) + 0.7152 * channel(color.green) + 0.0722 * channel(color.blue)

    private fun contrast(first: Color, second: Color): Double {
        val a = luminance(first)
        val b = luminance(second)
        return (max(a, b) + 0.05) / (min(a, b) + 0.05)
    }

    private companion object {
        const val MIN_CONTRAST = 4.5
        const val LINEAR_THRESHOLD = 0.03928f
    }
}
