package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Compress
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.AdvisorySeverity
import com.example.data.model.CityWeather
import com.example.data.model.PakistanCity
import com.example.data.model.TemperatureUnit
import com.example.data.model.WindUnit
import com.example.data.model.compassDirection
import com.example.data.model.formatTemp
import com.example.data.model.formatWind
import com.example.data.repository.WeatherRepository
import com.example.ui.components.AdvisoryBannerCard
import com.example.ui.components.AqiPillBadge
import com.example.ui.components.DailyTempRangeBar
import com.example.ui.components.GlassWeatherCard
import com.example.ui.components.HourlyTemperatureChart
import com.example.ui.components.MetricDetailTile
import com.example.ui.components.SectionHeader
import com.example.ui.components.SunPathArc
import com.example.ui.components.WeatherLoadingView
import com.example.ui.components.aqiColorFor
import com.example.ui.components.atmosphericPaletteFor
import com.example.ui.components.uvLabelFor
import com.example.ui.components.weatherIconFor
import com.example.ui.components.weatherIconTintFor
import com.example.ui.theme.CrescentAmber
import com.example.ui.theme.GlassStroke
import com.example.ui.theme.IndusCerulean
import com.example.ui.theme.IvoryPrimary
import com.example.ui.theme.MargallaEmerald
import com.example.ui.theme.MistSecondary
import com.example.ui.theme.NightCanvas
import com.example.ui.theme.SaffronWarm
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.SlateTertiary
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.SubtleDivider
import com.example.ui.viewmodel.ForecastUiState
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ForecastScreen(
    selectedCity: PakistanCity,
    forecastState: ForecastUiState,
    isRefreshing: Boolean,
    isPinned: Boolean,
    tempUnit: TemperatureUnit,
    windUnit: WindUnit,
    onRefresh: () -> Unit,
    onOpenCities: () -> Unit,
    onOpenAirTab: () -> Unit,
    onOpenAdvisor: () -> Unit,
    onTogglePin: () -> Unit,
    onRequestLocation: () -> Unit,
    onOpenPreferences: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeCondition = (forecastState as? ForecastUiState.Success)?.weather?.current?.condition
        ?: com.example.data.model.WeatherCondition.CLEAR
    val isDay = (forecastState as? ForecastUiState.Success)?.weather?.current?.isDay ?: true
    val palette = atmosphericPaletteFor(activeCondition, isDay)

    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = onRefresh,
        modifier = modifier
            .fillMaxSize()
            .background(palette.backgroundBrush)
    ) {
        when (forecastState) {
            is ForecastUiState.Loading -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .padding(top = 8.dp)
                ) {
                    ForecastTopBar(
                        city = selectedCity,
                        isPinned = isPinned,
                        onOpenCities = onOpenCities,
                        onTogglePin = onTogglePin,
                        onRequestLocation = onRequestLocation,
                        onOpenPreferences = onOpenPreferences
                    )
                    WeatherLoadingView()
                }
            }

            is ForecastUiState.Error -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .padding(top = 8.dp)
                ) {
                    ForecastTopBar(
                        city = selectedCity,
                        isPinned = isPinned,
                        onOpenCities = onOpenCities,
                        onTogglePin = onTogglePin,
                        onRequestLocation = onRequestLocation,
                        onOpenPreferences = onOpenPreferences
                    )
                    ForecastErrorState(
                        cityName = forecastState.city.name,
                        message = forecastState.message,
                        onRetry = onRefresh,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            is ForecastUiState.Success -> {
                val weather = forecastState.weather
                ForecastContent(
                    weather = weather,
                    isPinned = isPinned,
                    tempUnit = tempUnit,
                    windUnit = windUnit,
                    onOpenCities = onOpenCities,
                    onOpenAirTab = onOpenAirTab,
                    onOpenAdvisor = onOpenAdvisor,
                    onTogglePin = onTogglePin,
                    onRequestLocation = onRequestLocation,
                    onOpenPreferences = onOpenPreferences,
                    onRefresh = onRefresh
                )
            }
        }
    }
}

@Composable
private fun ForecastTopBar(
    city: PakistanCity,
    isPinned: Boolean,
    onOpenCities: () -> Unit,
    onTogglePin: () -> Unit,
    onRequestLocation: () -> Unit,
    onOpenPreferences: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Surface(
            modifier = Modifier
                .weight(1f, fill = false)
                .clip(RoundedCornerShape(50))
                .clickable(onClick = onOpenCities)
                .testTag("city_selector_button"),
            shape = RoundedCornerShape(50),
            color = NightCanvas.copy(alpha = 0.42f),
            border = BorderStroke(1.dp, GlassStroke.copy(alpha = 0.22f))
        ) {
            Row(
                modifier = Modifier
                    .height(48.dp)
                    .padding(start = 12.dp, end = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.LocationOn,
                    contentDescription = null,
                    tint = CrescentAmber,
                    modifier = Modifier.size(18.dp)
                )
                Column(modifier = Modifier.weight(1f, fill = false)) {
                    Text(
                        text = city.name,
                        style = MaterialTheme.typography.titleMedium.copy(
                            color = IvoryPrimary,
                            fontWeight = FontWeight.Bold
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = stringResource(R.string.tab_cities),
                    tint = MistSecondary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
                onClick = onRequestLocation,
                modifier = Modifier.testTag("use_location_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.MyLocation,
                    contentDescription = stringResource(R.string.use_location),
                    tint = IvoryPrimary,
                    modifier = Modifier.size(20.dp)
                )
            }
            IconButton(
                onClick = onTogglePin,
                modifier = Modifier.testTag("pin_city_button")
            ) {
                Icon(
                    imageVector = if (isPinned) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                    contentDescription = stringResource(if (isPinned) R.string.unpin_city else R.string.pin_city),
                    tint = if (isPinned) CrescentAmber else IvoryPrimary,
                    modifier = Modifier.size(21.dp)
                )
            }
            IconButton(
                onClick = onOpenPreferences,
                modifier = Modifier.testTag("open_preferences_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Tune,
                    contentDescription = stringResource(R.string.open_settings),
                    tint = IvoryPrimary,
                    modifier = Modifier.size(21.dp)
                )
            }
        }
    }
}

@Composable
private fun ForecastContent(
    weather: CityWeather,
    isPinned: Boolean,
    tempUnit: TemperatureUnit,
    windUnit: WindUnit,
    onOpenCities: () -> Unit,
    onOpenAirTab: () -> Unit,
    onOpenAdvisor: () -> Unit,
    onTogglePin: () -> Unit,
    onRequestLocation: () -> Unit,
    onOpenPreferences: () -> Unit,
    onRefresh: () -> Unit
) {
    val today = weather.daily.firstOrNull()
    val weekMin = remember(weather.daily) { weather.daily.minOfOrNull { it.minTempC } ?: 0.0 }
    val weekMax = remember(weather.daily) { weather.daily.maxOfOrNull { it.maxTempC } ?: 1.0 }
    val heroDrawable = weather.city.heroDrawableForCondition(weather.current.condition)

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Full-bleed atmospheric regional hero
            item(key = "hero") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(412.dp)
                ) {
                    Image(
                        painter = painterResource(id = heroDrawable),
                        contentDescription = "${weather.city.name} sky backdrop",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                    // Smooth editorial scrim blending photo into midnight canvas
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colorStops = arrayOf(
                                        0.0f to NightCanvas.copy(alpha = 0.56f),
                                        0.42f to NightCanvas.copy(alpha = 0.25f),
                                        0.76f to NightCanvas.copy(alpha = 0.72f),
                                        1.0f to NightCanvas
                                    )
                                )
                            )
                    )

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .statusBarsPadding()
                            .padding(top = 6.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        ForecastTopBar(
                            city = weather.city,
                            isPinned = isPinned,
                            onOpenCities = onOpenCities,
                            onTogglePin = onTogglePin,
                            onRequestLocation = onRequestLocation,
                            onOpenPreferences = onOpenPreferences
                        )

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 680.dp)
                                .align(Alignment.CenterHorizontally)
                                .padding(horizontal = 22.dp, vertical = 20.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (weather.isFromCache) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = CrescentAmber.copy(alpha = 0.2f),
                                    border = BorderStroke(1.dp, CrescentAmber.copy(alpha = 0.45f))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.CloudOff,
                                            contentDescription = null,
                                            tint = CrescentAmber,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = stringResource(R.string.offline_banner),
                                            style = MaterialTheme.typography.labelSmall.copy(color = IvoryPrimary)
                                        )
                                    }
                                }
                            }

                            // Province + Urdu subtitle
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = weather.city.province.uppercase(),
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        color = CrescentAmber,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 1.4.sp
                                    )
                                )
                                Text(
                                    text = "•  ${weather.city.urduName}",
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        color = IvoryPrimary.copy(alpha = 0.85f)
                                    )
                                )
                            }

                            // Giant hero temperature + weather symbol
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = weather.current.temperatureC.formatTemp(tempUnit),
                                    style = MaterialTheme.typography.displayLarge.copy(
                                        fontFamily = SpaceGroteskFontFamily,
                                        fontSize = 84.sp,
                                        lineHeight = 84.sp,
                                        color = IvoryPrimary
                                    ),
                                    modifier = Modifier.testTag("hero_temperature")
                                )

                                Column(
                                    horizontalAlignment = Alignment.End,
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(56.dp)
                                            .clip(CircleShape)
                                            .background(NightCanvas.copy(alpha = 0.45f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = weatherIconFor(
                                                weather.current.condition,
                                                weather.current.isDay
                                            ),
                                            contentDescription = weather.current.conditionDetail,
                                            tint = weatherIconTintFor(
                                                weather.current.condition,
                                                weather.current.isDay
                                            ),
                                            modifier = Modifier.size(34.dp)
                                        )
                                    }
                                    Text(
                                        text = weather.current.conditionDetail,
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            color = IvoryPrimary,
                                            fontWeight = FontWeight.SemiBold
                                        ),
                                        textAlign = TextAlign.End
                                    )
                                }
                            }

                            // Feels like + H/L + quick AQI chip
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = NightCanvas.copy(alpha = 0.52f),
                                    border = BorderStroke(1.dp, GlassStroke.copy(alpha = 0.18f))
                                ) {
                                    Text(
                                        text = "${stringResource(R.string.feels_like)} ${weather.current.feelsLikeC.formatTemp(tempUnit)}",
                                        style = MaterialTheme.typography.labelMedium.copy(color = IvoryPrimary),
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                                if (today != null) {
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = NightCanvas.copy(alpha = 0.52f),
                                        border = BorderStroke(1.dp, GlassStroke.copy(alpha = 0.18f))
                                    ) {
                                        Text(
                                            text = "${stringResource(R.string.high_label)} ${today.maxTempC.formatTemp(tempUnit)}  ${stringResource(R.string.low_label)} ${today.minTempC.formatTemp(tempUnit)}",
                                            style = MaterialTheme.typography.labelMedium.copy(color = IvoryPrimary),
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                        )
                                    }
                                }
                                weather.airQuality?.let { aqi ->
                                    AqiPillBadge(
                                        aqi = aqi.usAqi,
                                        modifier = Modifier.clickable(onClick = onOpenAirTab)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Gemini AI Weather Advisor spotlight
            item(key = "ai_spotlight") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 680.dp)
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                ) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(22.dp))
                            .clickable(onClick = onOpenAdvisor)
                            .testTag("forecast_ai_advisor_card"),
                        shape = RoundedCornerShape(22.dp),
                        color = CrescentAmber.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, CrescentAmber.copy(alpha = 0.42f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(CrescentAmber.copy(alpha = 0.22f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = stringResource(R.string.advisor_title),
                                    tint = CrescentAmber,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.advisor_title),
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        color = IvoryPrimary,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                                Text(
                                    text = "Get an AI briefing or ask about ${weather.city.name} in English & Urdu",
                                    style = MaterialTheme.typography.bodySmall.copy(color = MistSecondary)
                                )
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = "Open Advisor",
                                tint = CrescentAmber,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            // Highlight advisory if notable
            val priorityAdvisory = weather.advisories.firstOrNull {
                it.severity == AdvisorySeverity.WARNING || it.severity == AdvisorySeverity.CAUTION
            }
            if (priorityAdvisory != null) {
                item(key = "advisory") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 680.dp)
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        AdvisoryBannerCard(
                            advisory = priorityAdvisory,
                            modifier = Modifier.clickable(onClick = onOpenAirTab)
                        )
                    }
                }
            }

            // 24-Hour Outlook Curve
            item(key = "hourly") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 680.dp)
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    GlassWeatherCard {
                        SectionHeader(
                            title = stringResource(R.string.hourly_outlook),
                            icon = Icons.Rounded.Schedule,
                            trailingText = stringResource(R.string.pkt_suffix)
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        HourlyTemperatureChart(
                            hourly = weather.hourly,
                            unit = tempUnit
                        )
                    }
                }
            }

            // 7-Day Forecast
            item(key = "weekly") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 680.dp)
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    GlassWeatherCard {
                        SectionHeader(
                            title = stringResource(R.string.weekly_outlook),
                            icon = Icons.Rounded.CalendarMonth,
                            trailingText = "${weather.daily.size} days"
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        weather.daily.forEachIndexed { idx, day ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Column(modifier = Modifier.weight(0.24f)) {
                                    Text(
                                        text = day.dayLabel,
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            color = if (idx == 0) CrescentAmber else IvoryPrimary,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    )
                                    Text(
                                        text = day.shortDateLabel,
                                        style = MaterialTheme.typography.labelSmall.copy(color = SlateTertiary)
                                    )
                                }

                                Row(
                                    modifier = Modifier.weight(0.2f),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = weatherIconFor(day.condition, isDay = true),
                                        contentDescription = day.condition.label,
                                        tint = weatherIconTintFor(day.condition, isDay = true),
                                        modifier = Modifier.size(20.dp)
                                    )
                                    if (day.precipitationProbMax >= 15) {
                                        Text(
                                            text = "${day.precipitationProbMax}%",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                color = IndusCerulean,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        )
                                    }
                                }

                                Text(
                                    text = day.minTempC.formatTemp(tempUnit),
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontFamily = SpaceGroteskFontFamily,
                                        color = MistSecondary
                                    ),
                                    modifier = Modifier.weight(0.11f),
                                    textAlign = TextAlign.End
                                )

                                DailyTempRangeBar(
                                    dayMin = day.minTempC,
                                    dayMax = day.maxTempC,
                                    weekMin = weekMin,
                                    weekMax = weekMax,
                                    modifier = Modifier.weight(0.32f)
                                )

                                Text(
                                    text = day.maxTempC.formatTemp(tempUnit),
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontFamily = SpaceGroteskFontFamily,
                                        color = IvoryPrimary,
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    modifier = Modifier.weight(0.13f),
                                    textAlign = TextAlign.End
                                )
                            }
                            if (idx != weather.daily.lastIndex) {
                                HorizontalDivider(color = SubtleDivider)
                            }
                        }
                    }
                }
            }

            // Air Quality Spotlight card
            weather.airQuality?.let { aqi ->
                item(key = "aqi_spotlight") {
                    val accent = aqiColorFor(aqi.usAqi)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 680.dp)
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        GlassWeatherCard(
                            modifier = Modifier
                                .clip(RoundedCornerShape(24.dp))
                                .clickable(onClick = onOpenAirTab)
                                .testTag("aqi_spotlight_card")
                        ) {
                            SectionHeader(
                                title = stringResource(R.string.air_quality_title),
                                icon = Icons.Rounded.Air,
                                trailingText = "Details"
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.Bottom,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        text = aqi.usAqi.toString(),
                                        style = MaterialTheme.typography.displayMedium.copy(
                                            fontFamily = SpaceGroteskFontFamily,
                                            color = IvoryPrimary
                                        )
                                    )
                                    Column(modifier = Modifier.padding(bottom = 6.dp)) {
                                        Text(
                                            text = aqi.categoryLabel,
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                color = accent,
                                                fontWeight = FontWeight.Bold
                                            )
                                        )
                                        Text(
                                            text = "PM2.5: ${String.format(Locale.US, "%.1f", aqi.pm25)} µg/m³",
                                            style = MaterialTheme.typography.labelSmall.copy(color = MistSecondary)
                                        )
                                    }
                                }
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                    contentDescription = "View Air Quality",
                                    tint = MistSecondary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = aqi.guidance,
                                style = MaterialTheme.typography.bodyMedium.copy(color = MistSecondary)
                            )
                        }
                    }
                }
            }

            // Daylight & Sun Path Arc
            if (today != null) {
                item(key = "sun_path") {
                    val sunProgress = remember(today.sunriseIso, today.sunsetIso) {
                        WeatherRepository.sunProgress(today.sunriseIso, today.sunsetIso)
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 680.dp)
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        GlassWeatherCard {
                            SectionHeader(
                                title = stringResource(R.string.sun_path_title),
                                icon = Icons.Rounded.WbTwilight,
                                trailingText = stringResource(R.string.pkt_suffix)
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            SunPathArc(
                                progress = sunProgress,
                                isDay = weather.current.isDay
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text(
                                        text = stringResource(R.string.sunrise_label),
                                        style = MaterialTheme.typography.labelSmall.copy(color = SlateTertiary)
                                    )
                                    Text(
                                        text = WeatherRepository.formatTimePkt(today.sunriseIso),
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontFamily = SpaceGroteskFontFamily,
                                            color = SaffronWarm
                                        )
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = stringResource(R.string.sunset_label),
                                        style = MaterialTheme.typography.labelSmall.copy(color = SlateTertiary)
                                    )
                                    Text(
                                        text = WeatherRepository.formatTimePkt(today.sunsetIso),
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontFamily = SpaceGroteskFontFamily,
                                            color = CrescentAmber
                                        )
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Atmospheric Details 2-column grid
            item(key = "details_grid") {
                val c = weather.current
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 680.dp)
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SectionHeader(
                        title = stringResource(R.string.atmospheric_details),
                        icon = Icons.Rounded.Cloud,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        MetricDetailTile(
                            icon = Icons.Rounded.WaterDrop,
                            label = stringResource(R.string.humidity_label),
                            value = "${c.humidityPercent}%",
                            subtitle = if (c.humidityPercent > 70) "Humid air" else if (c.humidityPercent < 30) "Dry conditions" else "Comfortable",
                            accent = IndusCerulean,
                            modifier = Modifier.weight(1f)
                        )
                        MetricDetailTile(
                            icon = Icons.Rounded.Air,
                            label = stringResource(R.string.wind_label),
                            value = c.windSpeedKmh.formatWind(windUnit),
                            subtitle = "From ${c.windDirectionDeg.compassDirection()} (${c.windDirectionDeg}°)",
                            accent = MargallaEmerald,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        MetricDetailTile(
                            icon = Icons.Rounded.WbSunny,
                            label = stringResource(R.string.uv_label),
                            value = String.format(Locale.US, "%.1f", c.uvIndex),
                            subtitle = uvLabelFor(c.uvIndex),
                            accent = CrescentAmber,
                            modifier = Modifier.weight(1f)
                        )
                        MetricDetailTile(
                            icon = Icons.Rounded.Compress,
                            label = stringResource(R.string.pressure_label),
                            value = "${c.pressureHpa.toInt()} hPa",
                            subtitle = if (c.pressureHpa < 1008) "Low pressure" else if (c.pressureHpa > 1018) "High pressure" else "Steady barometric",
                            accent = SaffronWarm,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        MetricDetailTile(
                            icon = Icons.Rounded.Visibility,
                            label = stringResource(R.string.visibility_label),
                            value = "${String.format(Locale.US, "%.1f", c.visibilityKm)} km",
                            subtitle = if (c.visibilityKm >= 8) "Clear horizon" else "Reduced haze",
                            accent = IndusCerulean,
                            modifier = Modifier.weight(1f)
                        )
                        MetricDetailTile(
                            icon = Icons.Rounded.Cloud,
                            label = stringResource(R.string.cloud_cover_label),
                            value = "${c.cloudCoverPercent}%",
                            subtitle = "Gusts ${c.windGustsKmh.formatWind(windUnit)}",
                            accent = MistSecondary,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Footer with live timestamp & refresh
            item(key = "footer") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val updated = WeatherRepository.formatUpdatedTime(weather.fetchedAtMillis)
                    if (updated.isNotBlank()) {
                        Text(
                            text = "${stringResource(R.string.updated_prefix)} $updated ${stringResource(R.string.pkt_suffix)}",
                            style = MaterialTheme.typography.labelMedium.copy(color = MistSecondary)
                        )
                    }
                    Text(
                        text = stringResource(R.string.data_source_footer),
                        style = MaterialTheme.typography.labelSmall.copy(color = SlateTertiary),
                        textAlign = TextAlign.Center
                    )
                    Surface(
                        modifier = Modifier
                            .padding(top = 6.dp)
                            .clip(RoundedCornerShape(50))
                            .clickable(onClick = onRefresh)
                            .testTag("refresh_weather_button"),
                        shape = RoundedCornerShape(50),
                        color = SlateSurface.copy(alpha = 0.7f),
                        border = BorderStroke(1.dp, GlassStroke.copy(alpha = 0.2f))
                    ) {
                        Row(
                            modifier = Modifier
                                .height(48.dp)
                                .padding(horizontal = 18.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = null,
                                tint = CrescentAmber,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = stringResource(R.string.refresh_weather),
                                style = MaterialTheme.typography.labelLarge.copy(color = IvoryPrimary)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ForecastErrorState(
    cityName: String,
    message: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.Rounded.CloudOff,
            contentDescription = null,
            tint = CrescentAmber,
            modifier = Modifier.size(56.dp)
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "Couldn't load weather for $cityName",
            style = MaterialTheme.typography.headlineMedium.copy(color = IvoryPrimary),
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium.copy(color = MistSecondary),
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(24.dp))
        Button(
            onClick = onRetry,
            modifier = Modifier
                .height(48.dp)
                .testTag("retry_weather_button"),
            colors = ButtonDefaults.buttonColors(
                containerColor = CrescentAmber,
                contentColor = NightCanvas
            )
        ) {
            Text(
                text = stringResource(R.string.retry_label),
                fontWeight = FontWeight.Bold
            )
        }
    }
}
