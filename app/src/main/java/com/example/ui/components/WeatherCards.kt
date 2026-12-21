package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.Grain
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Thunderstorm
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbCloudy
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.AdvisorySeverity
import com.example.data.model.WeatherAdvisory
import com.example.data.model.WeatherCondition
import com.example.ui.theme.CrescentAmber
import com.example.ui.theme.ElevatedGlass
import com.example.ui.theme.GlassStroke
import com.example.ui.theme.IndusCerulean
import com.example.ui.theme.IvoryPrimary
import com.example.ui.theme.KarakoramIce
import com.example.ui.theme.MistSecondary
import com.example.ui.theme.MonsoonMist
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.SpaceGroteskFontFamily

@Composable
fun GlassWeatherCard(
    modifier: Modifier = Modifier,
    containerColor: Color = SlateSurface.copy(alpha = 0.72f),
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = containerColor,
        border = BorderStroke(1.dp, GlassStroke)
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            content = content
        )
    }
}

@Composable
fun SectionHeader(
    title: String,
    icon: ImageVector,
    trailingText: String? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = CrescentAmber,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = title.uppercase(),
                style = MaterialTheme.typography.labelMedium.copy(
                    color = MistSecondary,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.1.spOrDefault
                )
            )
        }
        if (!trailingText.isNullOrBlank()) {
            Text(
                text = trailingText,
                style = MaterialTheme.typography.labelMedium.copy(
                    color = CrescentAmber
                )
            )
        }
    }
}

private val Double.spOrDefault get() = androidx.compose.ui.unit.TextUnit(this.toFloat(), androidx.compose.ui.unit.TextUnitType.Sp)

@Composable
fun MetricDetailTile(
    icon: ImageVector,
    label: String,
    value: String,
    subtitle: String,
    accent: Color = CrescentAmber,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        color = ElevatedGlass.copy(alpha = 0.58f),
        border = BorderStroke(1.dp, GlassStroke.copy(alpha = 0.14f))
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = accent,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = label.uppercase(),
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = MistSecondary,
                        fontWeight = FontWeight.SemiBold
                    )
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontFamily = SpaceGroteskFontFamily,
                    color = IvoryPrimary
                ),
                maxLines = 1
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall.copy(color = MistSecondary),
                maxLines = 1
            )
        }
    }
}

@Composable
fun AdvisoryBannerCard(
    advisory: WeatherAdvisory,
    modifier: Modifier = Modifier
) {
    val accent = advisoryColorFor(advisory.severity)
    val icon = when (advisory.severity) {
        AdvisorySeverity.WARNING -> Icons.Rounded.WarningAmber
        AdvisorySeverity.CAUTION -> Icons.Rounded.WarningAmber
        AdvisorySeverity.INFO -> Icons.Rounded.Info
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = accent.copy(alpha = 0.13f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = advisory.category,
                    tint = accent,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = advisory.title,
                        style = MaterialTheme.typography.titleSmall.copy(
                            color = IvoryPrimary,
                            fontWeight = FontWeight.Bold
                        ),
                        modifier = Modifier.weight(1f, fill = false)
                    )
                }
                Text(
                    text = advisory.detail,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        color = MistSecondary
                    )
                )
            }
        }
    }
}

@Composable
fun AqiPillBadge(
    aqi: Int,
    modifier: Modifier = Modifier
) {
    val color = aqiColorFor(aqi)
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = color.copy(alpha = 0.18f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(color)
            )
            Text(
                text = "AQI $aqi",
                style = MaterialTheme.typography.labelSmall.copy(
                    color = IvoryPrimary,
                    fontWeight = FontWeight.Bold
                )
            )
        }
    }
}

@Composable
fun LoadingSkeletonBlock(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(ElevatedGlass.copy(alpha = 0.45f))
    )
}

@Composable
fun WeatherLoadingView(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        LoadingSkeletonBlock(modifier = Modifier.fillMaxWidth().height(280.dp))
        LoadingSkeletonBlock(modifier = Modifier.fillMaxWidth().height(160.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            LoadingSkeletonBlock(modifier = Modifier.weight(1f).height(104.dp))
            LoadingSkeletonBlock(modifier = Modifier.weight(1f).height(104.dp))
        }
        Spacer(modifier = Modifier.height(4.dp))
        LoadingSkeletonBlock(modifier = Modifier.fillMaxWidth().height(200.dp))
    }
}

fun weatherIconFor(condition: WeatherCondition, isDay: Boolean): ImageVector = when (condition) {
    WeatherCondition.CLEAR, WeatherCondition.MAINLY_CLEAR ->
        if (isDay) Icons.Rounded.WbSunny else Icons.Rounded.NightsStay
    WeatherCondition.PARTLY_CLOUDY ->
        if (isDay) Icons.Rounded.WbCloudy else Icons.Rounded.NightsStay
    WeatherCondition.OVERCAST -> Icons.Rounded.Cloud
    WeatherCondition.FOG -> Icons.Rounded.Air
    WeatherCondition.DRIZZLE -> Icons.Rounded.Grain
    WeatherCondition.RAIN -> Icons.Rounded.WaterDrop
    WeatherCondition.SNOW -> Icons.Rounded.AcUnit
    WeatherCondition.THUNDERSTORM -> Icons.Rounded.Thunderstorm
}

fun weatherIconTintFor(condition: WeatherCondition, isDay: Boolean): Color = when (condition) {
    WeatherCondition.CLEAR, WeatherCondition.MAINLY_CLEAR ->
        if (isDay) CrescentAmber else KarakoramIce
    WeatherCondition.PARTLY_CLOUDY ->
        if (isDay) IvoryPrimary else IndusCerulean
    WeatherCondition.OVERCAST -> MonsoonMist
    WeatherCondition.FOG -> MistSecondary
    WeatherCondition.DRIZZLE, WeatherCondition.RAIN -> IndusCerulean
    WeatherCondition.SNOW -> KarakoramIce
    WeatherCondition.THUNDERSTORM -> CrescentAmber
}
