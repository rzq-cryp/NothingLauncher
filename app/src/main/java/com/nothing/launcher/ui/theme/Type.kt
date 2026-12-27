package com.nothing.launcher.ui.theme

import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.nothing.launcher.R

val DotMatrixFontFamily = FontFamily(
    Font(R.font.vt323_regular, FontWeight.Normal)
)

val SpaceMonoFontFamily = FontFamily(
    Font(R.font.space_mono_regular, FontWeight.Normal),
    Font(R.font.space_mono_bold, FontWeight.Bold)
)

val CleanSansFontFamily = FontFamily.SansSerif

object NothingTypography {
    val clockLarge = TextStyle(
        fontFamily = DotMatrixFontFamily,
        fontSize = 68.sp,
        lineHeight = 68.sp,
        letterSpacing = 2.sp
    )

    val widgetTitle = TextStyle(
        fontFamily = DotMatrixFontFamily,
        fontSize = 22.sp,
        lineHeight = 24.sp,
        letterSpacing = 1.2.sp
    )

    val widgetMono = TextStyle(
        fontFamily = SpaceMonoFontFamily,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        letterSpacing = 0.5.sp
    )

    val widgetMonoSmall = TextStyle(
        fontFamily = SpaceMonoFontFamily,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.4.sp
    )

    val appLabel = TextStyle(
        fontFamily = CleanSansFontFamily,
        fontSize = 12.sp,
        lineHeight = 15.sp,
        fontWeight = FontWeight.Normal
    )

    val drawerHeader = TextStyle(
        fontFamily = DotMatrixFontFamily,
        fontSize = 26.sp,
        lineHeight = 28.sp,
        letterSpacing = 1.5.sp
    )

    val settingsTitle = TextStyle(
        fontFamily = DotMatrixFontFamily,
        fontSize = 28.sp,
        lineHeight = 32.sp,
        letterSpacing = 1.sp
    )
}
