package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.Grain
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.LocationCity
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.CitySummary
import com.example.data.model.PakistanCity
import com.example.ui.components.AdvisoryBannerCard
import com.example.ui.components.AqiGaugeArc
import com.example.ui.components.GlassWeatherCard
import com.example.ui.components.MetricDetailTile
import com.example.ui.components.SectionHeader
import com.example.ui.components.aqiColorFor
import com.example.ui.components.aqiLabelFor
import com.example.ui.theme.ClearNightBottom
import com.example.ui.theme.ClearNightMid
import com.example.ui.theme.ClearNightTop
import com.example.ui.theme.CrescentAmber
import com.example.ui.theme.GlassStroke
import com.example.ui.theme.IndusCerulean
import com.example.ui.theme.IvoryPrimary
import com.example.ui.theme.MargallaEmerald
import com.example.ui.theme.MistSecondary
import com.example.ui.theme.SlateTertiary
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.SubtleDivider
import com.example.ui.viewmodel.ForecastUiState
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AirQualityScreen(
    selectedCity: PakistanCity,
    forecastState: ForecastUiState,
    summaries: List<CitySummary>,
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    onSelectCity: (PakistanCity) -> Unit,
    modifier: Modifier = Modifier
) {
    val activeWeather = (forecastState as? ForecastUiState.Success)?.weather
    val rankedAqi = remember(summaries) {
        summaries.filter { it.usAqi != null }.sortedByDescending { it.usAqi ?: 0 }
    }

    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = onRefresh,
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(ClearNightTop, ClearNightMid, ClearNightBottom)
                )
            )
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding(),
            contentPadding = PaddingValues(top = 12.dp, bottom = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item(key = "header") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 680.dp)
                        .padding(horizontal = 20.dp)
                ) {
                    Text(
                        text = stringResource(R.string.tab_air),
                        style = MaterialTheme.typography.headlineLarge.copy(color = IvoryPrimary)
                    )
                    Text(
                        text = "${selectedCity.name} • Live Air Quality & Advisories",
                        style = MaterialTheme.typography.bodyMedium.copy(color = MistSecondary)
                    )
                }
            }

            // AQI Hero Gauge
            item(key = "aqi_gauge") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 680.dp)
                        .padding(horizontal = 16.dp)
                ) {
                    GlassWeatherCard {
                        SectionHeader(
                            title = "US Air Quality Index",
                            icon = Icons.Rounded.Air,
                            trailingText = selectedCity.name
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        val aqiData = activeWeather?.airQuality
                        if (aqiData != null) {
                            AqiGaugeArc(aqi = aqiData.usAqi)
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = aqiData.guidance,
                                style = MaterialTheme.typography.bodyMedium.copy(color = MistSecondary)
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                MetricDetailTile(
                                    icon = Icons.Rounded.Grain,
                                    label = "PM2.5",
                                    value = String.format(Locale.US, "%.1f", aqiData.pm25),
                                    subtitle = "µg/m³ fine dust",
                                    accent = aqiColorFor(aqiData.usAqi),
                                    modifier = Modifier.weight(1f)
                                )
                                MetricDetailTile(
                                    icon = Icons.Rounded.Air,
                                    label = "PM10",
                                    value = String.format(Locale.US, "%.1f", aqiData.pm10),
                                    subtitle = "µg/m³ coarse dust",
                                    accent = IndusCerulean,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        } else {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(120.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "Air quality readings are updating…",
                                    style = MaterialTheme.typography.bodyMedium.copy(color = MistSecondary)
                                )
                            }
                        }
                    }
                }
            }

            // Live Weather Advisories
            if (activeWeather != null && activeWeather.advisories.isNotEmpty()) {
                item(key = "advisories") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 680.dp)
                            .padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SectionHeader(
                            title = stringResource(R.string.advisories_title),
                            icon = Icons.Rounded.HealthAndSafety,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                        activeWeather.advisories.forEach { advisory ->
                            AdvisoryBannerCard(advisory = advisory)
                        }
                    }
                }
            }

            // Major Pakistani cities live AQI ranking
            item(key = "comparison") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 680.dp)
                        .padding(horizontal = 16.dp)
                ) {
                    GlassWeatherCard {
                        SectionHeader(
                            title = stringResource(R.string.pakistan_aqi_comparison),
                            icon = Icons.Rounded.LocationCity,
                            trailingText = "US AQI"
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        if (rankedAqi.isEmpty()) {
                            Text(
                                text = "Pull down to refresh live air quality readings across Pakistan.",
                                style = MaterialTheme.typography.bodyMedium.copy(color = MistSecondary),
                                modifier = Modifier.padding(vertical = 12.dp)
                            )
                        } else {
                            val maxVal = (rankedAqi.maxOfOrNull { it.usAqi ?: 50 } ?: 100).coerceAtLeast(100)
                            rankedAqi.take(12).forEachIndexed { idx, summary ->
                                val aqi = summary.usAqi ?: 0
                                val barColor = aqiColorFor(aqi)
                                val fraction = (aqi.toFloat() / maxVal.toFloat()).coerceIn(0.06f, 1f)
                                val isCurrent = summary.city.id == selectedCity.id

                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { onSelectCity(summary.city) }
                                        .padding(vertical = 10.dp, horizontal = 4.dp)
                                        .testTag("aqi_rank_${summary.city.id}"),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Text(
                                                text = "${idx + 1}.",
                                                style = MaterialTheme.typography.labelMedium.copy(color = SlateTertiary)
                                            )
                                            Text(
                                                text = summary.city.name,
                                                style = MaterialTheme.typography.titleSmall.copy(
                                                    color = if (isCurrent) CrescentAmber else IvoryPrimary,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                            )
                                            Text(
                                                text = summary.city.province,
                                                style = MaterialTheme.typography.labelSmall.copy(color = SlateTertiary)
                                            )
                                        }
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Text(
                                                text = aqiLabelFor(aqi),
                                                style = MaterialTheme.typography.labelSmall.copy(color = barColor)
                                            )
                                            Text(
                                                text = aqi.toString(),
                                                style = MaterialTheme.typography.titleSmall.copy(
                                                    fontFamily = SpaceGroteskFontFamily,
                                                    color = IvoryPrimary,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            )
                                        }
                                    }
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(7.dp)
                                            .clip(RoundedCornerShape(100))
                                            .background(SlateTertiary.copy(alpha = 0.22f))
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth(fraction)
                                                .height(7.dp)
                                                .clip(RoundedCornerShape(100))
                                                .background(barColor)
                                        )
                                    }
                                }
                                if (idx != rankedAqi.take(12).lastIndex) {
                                    HorizontalDivider(color = SubtleDivider)
                                }
                            }
                        }
                    }
                }
            }

            // AQI scale legend
            item(key = "legend") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 680.dp)
                        .padding(horizontal = 16.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MargallaEmerald.copy(alpha = 0.08f),
                        border = BorderStroke(1.dp, GlassStroke.copy(alpha = 0.16f))
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Understanding US AQI",
                                style = MaterialTheme.typography.titleSmall.copy(color = IvoryPrimary)
                            )
                            Text(
                                text = "0–50 Good  •  51–100 Moderate  •  101–150 Sensitive  •  151–200 Unhealthy  •  201–300 Very Unhealthy  •  301+ Hazardous",
                                style = MaterialTheme.typography.bodySmall.copy(color = MistSecondary)
                            )
                        }
                    }
                }
            }
        }
    }
}
