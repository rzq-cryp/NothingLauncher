package com.nothing.launcher.ui.widgets

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.CellTower
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nothing.launcher.data.BatteryState
import com.nothing.launcher.data.ClockStyle
import com.nothing.launcher.data.SystemToggleState
import com.nothing.launcher.ui.components.NothingCard
import com.nothing.launcher.ui.components.nothingPressScale
import com.nothing.launcher.ui.theme.LocalNothingColors
import com.nothing.launcher.ui.theme.NothingRed
import com.nothing.launcher.ui.theme.NothingTypography
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun NothingClockWidget(
    clockStyle: ClockStyle,
    animationsEnabled: Boolean,
    onToggleClockStyle: () -> Unit,
    modifier: Modifier = Modifier
) {
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(Unit) {
        while (true) {
            nowMillis = System.currentTimeMillis()
            delay(1000L)
        }
    }

    val colors = LocalNothingColors.current
    val cal = remember(nowMillis) {
        Calendar.getInstance().apply { timeInMillis = nowMillis }
    }
    val timeText = remember(nowMillis / 60000L) {
        SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(nowMillis))
    }
    val seconds = cal.get(Calendar.SECOND)

    NothingCard(
        modifier = modifier.nothingPressScale(
            animationsEnabled = animationsEnabled,
            onClick = onToggleClockStyle
        ),
        shape = RoundedCornerShape(26.dp)
    ) {
        if (clockStyle == ClockStyle.DIGITAL_DOT) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = timeText,
                        style = NothingTypography.clockLarge,
                        color = colors.textPrimary
                    )
                    // Pulsing dot-matrix seconds indicator
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(if (seconds % 2 == 0) NothingRed else colors.border)
                    )
                }
                Text(
                    text = "NOTHING OS • TAP TO SWITCH",
                    style = NothingTypography.widgetMonoSmall,
                    color = colors.textSecondary
                )
            }
        } else {
            // Minimalist Analog Clock
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(126.dp)
                    .padding(14.dp),
                contentAlignment = Alignment.Center
            ) {
                val hours = cal.get(Calendar.HOUR)
                val minutes = cal.get(Calendar.MINUTE)
                Canvas(modifier = Modifier.size(98.dp)) {
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val radius = size.minDimension / 2f

                    // 12 dot-matrix hour markers
                    for (i in 0 until 12) {
                        val angle = (i * 30.0 - 90.0) * PI / 180.0
                        val dotPos = Offset(
                            x = center.x + (radius * 0.86f * cos(angle)).toFloat(),
                            y = center.y + (radius * 0.86f * sin(angle)).toFloat()
                        )
                        drawCircle(
                            color = if (i % 3 == 0) colors.textPrimary else colors.textSecondary,
                            radius = if (i % 3 == 0) 3.dp.toPx() else 1.8.dp.toPx(),
                            center = dotPos
                        )
                    }

                    // Hour hand
                    val hourAngle = ((hours + minutes / 60f) * 30.0 - 90.0) * PI / 180.0
                    drawLine(
                        color = colors.textPrimary,
                        start = center,
                        end = Offset(
                            x = center.x + (radius * 0.48f * cos(hourAngle)).toFloat(),
                            y = center.y + (radius * 0.48f * sin(hourAngle)).toFloat()
                        ),
                        strokeWidth = 3.5.dp.toPx(),
                        cap = StrokeCap.Round
                    )

                    // Minute hand
                    val minAngle = (minutes * 6.0 - 90.0) * PI / 180.0
                    drawLine(
                        color = colors.textPrimary,
                        start = center,
                        end = Offset(
                            x = center.x + (radius * 0.72f * cos(minAngle)).toFloat(),
                            y = center.y + (radius * 0.72f * sin(minAngle)).toFloat()
                        ),
                        strokeWidth = 2.5.dp.toPx(),
                        cap = StrokeCap.Round
                    )

                    // Second hand in Nothing Red
                    val secAngle = (seconds * 6.0 - 90.0) * PI / 180.0
                    drawLine(
                        color = NothingRed,
                        start = center,
                        end = Offset(
                            x = center.x + (radius * 0.78f * cos(secAngle)).toFloat(),
                            y = center.y + (radius * 0.78f * sin(secAngle)).toFloat()
                        ),
                        strokeWidth = 1.5.dp.toPx(),
                        cap = StrokeCap.Round
                    )

                    drawCircle(
                        color = NothingRed,
                        radius = 3.5.dp.toPx(),
                        center = center
                    )
                }
            }
        }
    }
}

@Composable
fun DateWeatherWidget(
    animationsEnabled: Boolean,
    modifier: Modifier = Modifier
) {
    val colors = LocalNothingColors.current
    val now = remember { Date() }
    val dayStr = remember {
        SimpleDateFormat("EEE, dd MMM", Locale("id", "ID")).format(now).uppercase()
    }
    val hour = remember { Calendar.getInstance().get(Calendar.HOUR_OF_DAY) }
    val isDaytime = hour in 6..17
    val weatherTemp = if (isDaytime) "29°C" else "24°C"
    val weatherDesc = if (isDaytime) "CERAH" else "MALAM"

    NothingCard(
        modifier = modifier.nothingPressScale(
            animationsEnabled = animationsEnabled,
            onClick = {}
        ),
        shape = RoundedCornerShape(24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = dayStr,
                    style = NothingTypography.widgetMonoSmall,
                    color = colors.textSecondary
                )
                // Dot-matrix weather icon
                Canvas(modifier = Modifier.size(26.dp)) {
                    val c = Offset(size.width / 2f, size.height / 2f)
                    if (isDaytime) {
                        // Sun core + 8 dot rays
                        drawCircle(color = NothingRed, radius = 4.5.dp.toPx(), center = c)
                        for (i in 0 until 8) {
                            val a = (i * 45.0) * PI / 180.0
                            drawCircle(
                                color = colors.textPrimary,
                                radius = 1.6.dp.toPx(),
                                center = Offset(
                                    c.x + (9.5.dp.toPx() * cos(a)).toFloat(),
                                    c.y + (9.5.dp.toPx() * sin(a)).toFloat()
                                )
                            )
                        }
                    } else {
                        // Dot-matrix crescent / stars
                        val starOffsets = listOf(
                            Offset(0.3f, 0.3f), Offset(0.7f, 0.25f),
                            Offset(0.55f, 0.55f), Offset(0.25f, 0.7f), Offset(0.75f, 0.7f)
                        )
                        starOffsets.forEachIndexed { idx, rel ->
                            drawCircle(
                                color = if (idx == 2) NothingRed else colors.textPrimary,
                                radius = if (idx == 2) 3.dp.toPx() else 1.8.dp.toPx(),
                                center = Offset(size.width * rel.x, size.height * rel.y)
                            )
                        }
                    }
                }
            }

            Column {
                Text(
                    text = weatherTemp,
                    style = NothingTypography.widgetTitle.copy(fontSize = 30.sp),
                    color = colors.textPrimary
                )
                Text(
                    text = weatherDesc,
                    style = NothingTypography.widgetMonoSmall,
                    color = colors.textSecondary
                )
            }
        }
    }
}

@Composable
fun BatteryWidget(
    batteryState: BatteryState,
    animationsEnabled: Boolean,
    modifier: Modifier = Modifier
) {
    val colors = LocalNothingColors.current
    val totalDots = 20
    val filledDots = ((batteryState.level / 100f) * totalDots).toInt().coerceIn(0, totalDots)

    NothingCard(
        modifier = modifier.nothingPressScale(
            animationsEnabled = animationsEnabled,
            onClick = {}
        ),
        shape = RoundedCornerShape(24.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(verticalArrangement = Arrangement.Center) {
                Text(
                    text = "BATERAI",
                    style = NothingTypography.widgetMonoSmall,
                    color = colors.textSecondary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "${batteryState.level}%",
                    style = NothingTypography.widgetTitle.copy(fontSize = 32.sp),
                    color = colors.textPrimary
                )
                Text(
                    text = if (batteryState.isCharging) "MENGISI" else "NORMAL",
                    style = NothingTypography.widgetMonoSmall,
                    color = if (batteryState.isCharging || batteryState.level <= 20) NothingRed else colors.textSecondary
                )
            }

            // Dot-matrix circular battery ring
            Canvas(modifier = Modifier.size(56.dp)) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val radius = size.minDimension / 2f - 5.dp.toPx()
                for (i in 0 until totalDots) {
                    val angle = ((i.toFloat() / totalDots) * 360.0 - 90.0) * PI / 180.0
                    val pos = Offset(
                        x = center.x + (radius * cos(angle)).toFloat(),
                        y = center.y + (radius * sin(angle)).toFloat()
                    )
                    val isFilled = i < filledDots
                    val dotColor = when {
                        !isFilled -> colors.border
                        batteryState.isCharging || batteryState.level <= 20 -> NothingRed
                        else -> colors.textPrimary
                    }
                    drawCircle(
                        color = dotColor,
                        radius = if (isFilled) 2.6.dp.toPx() else 1.8.dp.toPx(),
                        center = pos
                    )
                }
            }
        }
    }
}

@Composable
fun QuickSettingsWidget(
    toggleState: SystemToggleState,
    animationsEnabled: Boolean,
    onWifiClick: () -> Unit,
    onBluetoothClick: () -> Unit,
    onFlashlightClick: () -> Unit,
    onMobileDataClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    NothingCard(
        modifier = modifier,
        shape = RoundedCornerShape(26.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            QuickToggleCircle(
                icon = Icons.Rounded.Wifi,
                label = "WI-FI",
                isActive = toggleState.wifiEnabled,
                animationsEnabled = animationsEnabled,
                onClick = onWifiClick
            )
            QuickToggleCircle(
                icon = Icons.Rounded.Bluetooth,
                label = "BT",
                isActive = toggleState.bluetoothEnabled,
                animationsEnabled = animationsEnabled,
                onClick = onBluetoothClick
            )
            QuickToggleCircle(
                icon = Icons.Rounded.FlashlightOn,
                label = "SENTER",
                isActive = toggleState.flashlightEnabled,
                isHighlightRed = true,
                animationsEnabled = animationsEnabled,
                onClick = onFlashlightClick
            )
            QuickToggleCircle(
                icon = Icons.Rounded.CellTower,
                label = "DATA",
                isActive = toggleState.mobileDataEnabled,
                animationsEnabled = animationsEnabled,
                onClick = onMobileDataClick
            )
        }
    }
}

@Composable
private fun QuickToggleCircle(
    icon: ImageVector,
    label: String,
    isActive: Boolean,
    isHighlightRed: Boolean = false,
    animationsEnabled: Boolean,
    onClick: () -> Unit
) {
    val colors = LocalNothingColors.current
    val bgColor = when {
        isActive && isHighlightRed -> NothingRed
        isActive -> colors.textPrimary
        else -> colors.backgroundSecondary
    }
    val iconTint = when {
        isActive && isHighlightRed -> androidx.compose.ui.graphics.Color.White
        isActive -> colors.background
        else -> colors.textPrimary
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.width(64.dp)
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(bgColor)
                .border(1.dp, if (isActive) bgColor else colors.border, CircleShape)
                .nothingPressScale(
                    animationsEnabled = animationsEnabled,
                    onClick = onClick
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = iconTint,
                modifier = Modifier.size(22.dp)
            )
        }
        Spacer(modifier = Modifier.height(5.dp))
        Text(
            text = label,
            style = NothingTypography.widgetMonoSmall.copy(
                fontSize = 10.sp,
                fontWeight = if (isActive) FontWeight.Bold else FontWeight.Normal
            ),
            color = if (isActive) colors.textPrimary else colors.textSecondary
        )
    }
}
