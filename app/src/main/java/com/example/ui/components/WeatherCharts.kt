package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.HourlyPoint
import com.example.data.model.TemperatureUnit
import com.example.data.model.formatTemp
import com.example.ui.theme.AqiGood
import com.example.ui.theme.AqiHazardous
import com.example.ui.theme.AqiModerate
import com.example.ui.theme.AqiSensitive
import com.example.ui.theme.AqiUnhealthy
import com.example.ui.theme.AqiVeryUnhealthy
import com.example.ui.theme.CrescentAmber
import com.example.ui.theme.IndusCerulean
import com.example.ui.theme.IvoryPrimary
import com.example.ui.theme.MargallaEmerald
import com.example.ui.theme.MistSecondary
import com.example.ui.theme.SaffronWarm
import com.example.ui.theme.SlateTertiary
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.SubtleDivider
import com.example.ui.theme.TempCool
import com.example.ui.theme.TempFreezing
import com.example.ui.theme.TempHot
import com.example.ui.theme.TempMild
import com.example.ui.theme.TempWarm
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun HourlyTemperatureChart(
    hourly: List<HourlyPoint>,
    unit: TemperatureUnit,
    modifier: Modifier = Modifier
) {
    if (hourly.isEmpty()) return

    val itemWidthDp = 62.dp
    val totalWidthDp = itemWidthDp * hourly.size
    val scrollState = rememberScrollState()

    val temps = hourly.map { it.temperatureC }
    val minTemp = (temps.minOrNull() ?: 0.0) - 1.5
    val maxTemp = (temps.maxOrNull() ?: 1.0) + 1.5
    val span = (maxTemp - minTemp).coerceAtLeast(1.0)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(scrollState)
    ) {
        // Temperature values row
        Row(modifier = Modifier.width(totalWidthDp)) {
            hourly.forEachIndexed { idx, point ->
                Text(
                    text = point.temperatureC.formatTemp(unit),
                    modifier = Modifier.width(itemWidthDp),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = SpaceGroteskFontFamily,
                        fontWeight = if (idx == 0) FontWeight.Bold else FontWeight.Medium,
                        color = if (idx == 0) CrescentAmber else IvoryPrimary
                    )
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Smooth spline temperature curve + subtle rain bars
        Canvas(
            modifier = Modifier
                .width(totalWidthDp)
                .height(82.dp)
        ) {
            val w = size.width
            val h = size.height
            val slotW = w / hourly.size.toFloat()
            val topPad = 14f
            val bottomPad = 14f
            val usableH = (h - topPad - bottomPad).coerceAtLeast(1f)

            val points = hourly.mapIndexed { idx, hp ->
                val x = slotW * idx + slotW / 2f
                val normalized = ((hp.temperatureC - minTemp) / span).toFloat()
                val y = topPad + (1f - normalized) * usableH
                Offset(x, y)
            }

            // Rain probability bars softly along the bottom
            hourly.forEachIndexed { idx, hp ->
                if (hp.precipitationProb > 5) {
                    val barH = (hp.precipitationProb / 100f) * (usableH * 0.48f)
                    val cx = slotW * idx + slotW / 2f
                    val barW = slotW * 0.24f
                    drawRoundRect(
                        color = IndusCerulean.copy(alpha = 0.26f),
                        topLeft = Offset(cx - barW / 2f, h - barH),
                        size = Size(barW, barH),
                        cornerRadius = CornerRadius(6f, 6f)
                    )
                }
            }

            if (points.size >= 2) {
                val strokePath = Path().apply {
                    moveTo(points.first().x, points.first().y)
                    for (i in 0 until points.lastIndex) {
                        val p0 = points[i]
                        val p1 = points[i + 1]
                        val cx = (p0.x + p1.x) / 2f
                        cubicTo(cx, p0.y, cx, p1.y, p1.x, p1.y)
                    }
                }

                val fillPath = Path().apply {
                    addPath(strokePath)
                    lineTo(points.last().x, h)
                    lineTo(points.first().x, h)
                    close()
                }

                drawPath(
                    path = fillPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            CrescentAmber.copy(alpha = 0.28f),
                            MargallaEmerald.copy(alpha = 0.08f),
                            Color.Transparent
                        ),
                        startY = topPad,
                        endY = h
                    )
                )

                drawPath(
                    path = strokePath,
                    brush = Brush.horizontalGradient(
                        colors = listOf(CrescentAmber, SaffronWarm, IndusCerulean)
                    ),
                    style = Stroke(width = 5f, cap = StrokeCap.Round)
                )
            }

            points.forEachIndexed { idx, pt ->
                if (idx == 0) {
                    drawCircle(
                        color = CrescentAmber.copy(alpha = 0.28f),
                        radius = 15f,
                        center = pt
                    )
                    drawCircle(
                        color = CrescentAmber,
                        radius = 7f,
                        center = pt
                    )
                    drawCircle(
                        color = IvoryPrimary,
                        radius = 3f,
                        center = pt
                    )
                } else {
                    drawCircle(
                        color = IvoryPrimary.copy(alpha = 0.85f),
                        radius = 4f,
                        center = pt
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Icons & precip %
        Row(modifier = Modifier.width(totalWidthDp)) {
            hourly.forEach { point ->
                Column(
                    modifier = Modifier.width(itemWidthDp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Icon(
                        imageVector = weatherIconFor(point.condition, point.isDay),
                        contentDescription = point.condition.label,
                        tint = weatherIconTintFor(point.condition, point.isDay),
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = if (point.precipitationProb >= 15) "${point.precipitationProb}%" else "",
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = IndusCerulean,
                            fontWeight = FontWeight.SemiBold
                        ),
                        maxLines = 1
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(2.dp))

        // Hour labels
        Row(modifier = Modifier.width(totalWidthDp)) {
            hourly.forEachIndexed { idx, point ->
                Text(
                    text = point.hourLabel,
                    modifier = Modifier.width(itemWidthDp),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.labelMedium.copy(
                        color = if (idx == 0) IvoryPrimary else MistSecondary,
                        fontWeight = if (idx == 0) FontWeight.Bold else FontWeight.Medium
                    )
                )
            }
        }
    }
}

@Composable
fun SunPathArc(
    progress: Float,
    isDay: Boolean,
    modifier: Modifier = Modifier
) {
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 700, easing = FastOutSlowInEasing),
        label = "sun_arc_progress"
    )

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(92.dp)
    ) {
        val w = size.width
        val h = size.height
        val horizonY = h - 18f
        val startX = 28f
        val endX = w - 28f
        val radiusX = (endX - startX) / 2f
        val centerX = w / 2f
        val radiusY = (horizonY - 18f).coerceAtLeast(24f)

        // Horizon baseline
        drawLine(
            color = SubtleDivider,
            start = Offset(12f, horizonY),
            end = Offset(w - 12f, horizonY),
            strokeWidth = 2.5f,
            cap = StrokeCap.Round
        )

        // Full dashed daylight track
        val fullArc = Path().apply {
            val steps = 60
            for (i in 0..steps) {
                val t = i.toFloat() / steps
                val angle = PI * (1f - t)
                val x = centerX + radiusX * cos(angle).toFloat()
                val y = horizonY - radiusY * sin(angle).toFloat()
                if (i == 0) moveTo(x, y) else lineTo(x, y)
            }
        }

        drawPath(
            path = fullArc,
            color = MistSecondary.copy(alpha = 0.25f),
            style = Stroke(
                width = 4f,
                cap = StrokeCap.Round,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f))
            )
        )

        // Completed golden path
        if (animatedProgress > 0.01f) {
            val progressArc = Path().apply {
                val steps = 50
                val maxStep = (steps * animatedProgress).toInt().coerceAtLeast(1)
                for (i in 0..maxStep) {
                    val t = i.toFloat() / steps
                    val angle = PI * (1f - t)
                    val x = centerX + radiusX * cos(angle).toFloat()
                    val y = horizonY - radiusY * sin(angle).toFloat()
                    if (i == 0) moveTo(x, y) else lineTo(x, y)
                }
            }
            drawPath(
                path = progressArc,
                brush = Brush.horizontalGradient(
                    colors = listOf(SaffronWarm, CrescentAmber)
                ),
                style = Stroke(width = 6f, cap = StrokeCap.Round)
            )
        }

        // Sunrise & sunset endpoint dots
        drawCircle(color = SaffronWarm, radius = 6f, center = Offset(startX, horizonY))
        drawCircle(color = SaffronWarm.copy(alpha = 0.7f), radius = 6f, center = Offset(endX, horizonY))

        // Active sun/moon marker
        val currentAngle = PI * (1f - animatedProgress)
        val sunX = centerX + radiusX * cos(currentAngle).toFloat()
        val sunY = horizonY - radiusY * sin(currentAngle).toFloat()
        val markerColor = if (isDay) CrescentAmber else IndusCerulean

        drawCircle(
            color = markerColor.copy(alpha = 0.26f),
            radius = 22f,
            center = Offset(sunX, sunY)
        )
        drawCircle(
            color = markerColor,
            radius = 10f,
            center = Offset(sunX, sunY)
        )
        drawCircle(
            color = IvoryPrimary,
            radius = 4f,
            center = Offset(sunX, sunY)
        )
    }
}

@Composable
fun AqiGaugeArc(
    aqi: Int,
    modifier: Modifier = Modifier
) {
    val clamped = aqi.coerceIn(0, 350)
    val fraction = clamped / 350f
    val animatedFraction by animateFloatAsState(
        targetValue = fraction,
        animationSpec = tween(durationMillis = 750, easing = FastOutSlowInEasing),
        label = "aqi_gauge_fraction"
    )
    val badgeColor = aqiColorFor(aqi)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(144.dp),
        contentAlignment = Alignment.BottomCenter
    ) {
        Canvas(
            modifier = Modifier
                .size(width = 230.dp, height = 132.dp)
        ) {
            val stroke = 20f
            val diameter = size.width - stroke
            val topLeft = Offset(stroke / 2f, stroke / 2f + 10f)
            val arcSize = Size(diameter, diameter)

            // Segmented AQI track
            drawArc(
                brush = Brush.sweepGradient(
                    0.0f to AqiHazardous,
                    0.50f to AqiGood,
                    0.62f to AqiModerate,
                    0.75f to AqiSensitive,
                    0.88f to AqiUnhealthy,
                    1.0f to AqiVeryUnhealthy
                ),
                startAngle = 180f,
                sweepAngle = 180f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round),
                alpha = 0.25f
            )

            // Active sweep arc
            drawArc(
                color = badgeColor,
                startAngle = 180f,
                sweepAngle = 180f * animatedFraction,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )

            // Indicator dot
            val angleRad = PI * (1f - animatedFraction)
            val radius = diameter / 2f
            val cx = size.width / 2f
            val cy = topLeft.y + radius
            val dx = cx + radius * cos(angleRad).toFloat()
            val dy = cy - radius * sin(angleRad).toFloat()

            drawCircle(color = IvoryPrimary.copy(alpha = 0.25f), radius = 18f, center = Offset(dx, dy))
            drawCircle(color = IvoryPrimary, radius = 9f, center = Offset(dx, dy))
            drawCircle(color = badgeColor, radius = 4.5f, center = Offset(dx, dy))
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(bottom = 12.dp)
        ) {
            Text(
                text = aqi.toString(),
                style = MaterialTheme.typography.displayMedium.copy(
                    fontFamily = SpaceGroteskFontFamily,
                    color = IvoryPrimary,
                    fontSize = 44.sp,
                    lineHeight = 46.sp
                )
            )
            Text(
                text = aqiLabelFor(aqi).uppercase(),
                style = MaterialTheme.typography.labelMedium.copy(
                    color = badgeColor,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.2.sp
                )
            )
        }
    }
}

@Composable
fun DailyTempRangeBar(
    dayMin: Double,
    dayMax: Double,
    weekMin: Double,
    weekMax: Double,
    modifier: Modifier = Modifier
) {
    val totalSpan = (weekMax - weekMin).coerceAtLeast(1.0)
    val startFraction = ((dayMin - weekMin) / totalSpan).toFloat().coerceIn(0f, 1f)
    val endFraction = ((dayMax - weekMin) / totalSpan).toFloat().coerceIn(startFraction + 0.08f, 1f)

    Box(
        modifier = modifier
            .height(6.dp)
            .clip(RoundedCornerShape(100.dp))
            .background(SlateTertiary.copy(alpha = 0.24f))
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val startX = size.width * startFraction
            val endX = (size.width * endFraction).coerceAtLeast(startX + 10f)
            val barBrush = Brush.horizontalGradient(
                colors = listOf(
                    if (dayMin <= 4.0) TempFreezing else TempCool,
                    if (dayMax <= 22.0) TempMild else if (dayMax <= 34.0) TempWarm else TempHot
                ),
                startX = startX,
                endX = endX
            )
            drawRoundRect(
                brush = barBrush,
                topLeft = Offset(startX, 0f),
                size = Size(endX - startX, size.height),
                cornerRadius = CornerRadius(size.height / 2f, size.height / 2f)
            )
        }
    }
}
