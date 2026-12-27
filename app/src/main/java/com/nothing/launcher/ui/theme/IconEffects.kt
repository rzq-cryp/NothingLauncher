package com.nothing.launcher.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix

/**
 * Generates a lightweight monochrome ColorFilter tuned for 60fps Compose rendering.
 * In Dark Mode, icons receive a slight brightness/contrast lift so dark app icons stay legible.
 * In Light Mode, icons use neutral/slightly deeper contrast against light surfaces.
 */
@Composable
fun rememberMonochromeColorFilter(isDark: Boolean, enabled: Boolean): ColorFilter? {
    return remember(isDark, enabled) {
        if (!enabled) return@remember null

        val saturation = ColorMatrix().apply { setToSaturation(0f) }

        val contrast = if (isDark) 1.12f else 1.08f
        val brightness = if (isDark) 18f else -10f
        val adjust = ColorMatrix(
            floatArrayOf(
                contrast, 0f, 0f, 0f, brightness,
                0f, contrast, 0f, 0f, brightness,
                0f, 0f, contrast, 0f, brightness,
                0f, 0f, 0f, 1f, 0f
            )
        )
        saturation.timesAssign(adjust)
        ColorFilter.colorMatrix(saturation)
    }
}
