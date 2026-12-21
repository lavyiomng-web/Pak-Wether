package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import com.example.R
import com.example.data.model.CitySummary
import com.example.data.model.PakistanCities
import com.example.data.model.PakistanCity
import com.example.data.model.TemperatureUnit
import com.example.data.model.WeatherCondition
import com.example.data.model.formatTemp
import com.example.ui.components.AqiPillBadge
import com.example.ui.components.weatherIconFor
import com.example.ui.components.weatherIconTintFor
import com.example.ui.theme.ClearDayBottom
import com.example.ui.theme.ClearDayMid
import com.example.ui.theme.ClearDayTop
import com.example.ui.theme.CrescentAmber
import com.example.ui.theme.ElevatedGlass
import com.example.ui.theme.GlassStroke
import com.example.ui.theme.IvoryPrimary
import com.example.ui.theme.MistSecondary
import com.example.ui.theme.NightCanvas
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.SlateTertiary
import com.example.ui.theme.SpaceGroteskFontFamily

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CitiesScreen(
    selectedCityId: String,
    summaries: List<CitySummary>,
    pinnedCityIds: Set<String>,
    selectedProvinceFilter: String,
    searchQuery: String,
    searchResults: List<PakistanCity>,
    isSearching: Boolean,
    isBatchLoading: Boolean,
    tempUnit: TemperatureUnit,
    onSelectFilter: (String) -> Unit,
    onSearchQueryChanged: (String) -> Unit,
    onClearSearch: () -> Unit,
    onSelectCity: (PakistanCity) -> Unit,
    onTogglePin: (PakistanCity) -> Unit,
    onRequestLocation: () -> Unit,
    onRefreshAll: () -> Unit,
    modifier: Modifier = Modifier
) {
    val summaryByCityId = remember(summaries) { summaries.associateBy { it.city.id } }

    val filteredCities = remember(selectedProvinceFilter, pinnedCityIds, summaryByCityId) {
        val base = PakistanCities.curated
        when (selectedProvinceFilter) {
            "All" -> base
            "Pinned" -> base.filter { it.id in pinnedCityIds }
            else -> base.filter { it.province == selectedProvinceFilter }
        }
    }

    PullToRefreshBox(
        isRefreshing = isBatchLoading,
        onRefresh = onRefreshAll,
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(ClearDayTop, ClearDayMid, ClearDayBottom)
                )
            )
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding(),
            contentPadding = PaddingValues(top = 12.dp, bottom = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header
            item(key = "header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 680.dp)
                        .padding(horizontal = 20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = stringResource(R.string.tab_cities),
                            style = MaterialTheme.typography.headlineLarge.copy(color = IvoryPrimary)
                        )
                        Text(
                            text = "Pakistan Regional Weather",
                            style = MaterialTheme.typography.bodyMedium.copy(color = MistSecondary)
                        )
                    }
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable(onClick = onRequestLocation)
                            .testTag("cities_location_button"),
                        shape = RoundedCornerShape(50),
                        color = ElevatedGlass.copy(alpha = 0.72f),
                        border = BorderStroke(1.dp, GlassStroke.copy(alpha = 0.25f))
                    ) {
                        Row(
                            modifier = Modifier
                                .height(48.dp)
                                .padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MyLocation,
                                contentDescription = stringResource(R.string.use_location),
                                tint = CrescentAmber,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Locate",
                                style = MaterialTheme.typography.labelLarge.copy(color = IvoryPrimary)
                            )
                        }
                    }
                }
            }

            // Search bar
            item(key = "search") {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchQueryChanged,
                    placeholder = {
                        Text(
                            text = stringResource(R.string.search_cities_hint),
                            color = SlateTertiary
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            tint = CrescentAmber
                        )
                    },
                    trailingIcon = {
                        when {
                            isSearching -> CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                                color = CrescentAmber
                            )
                            searchQuery.isNotEmpty() -> IconButton(onClick = onClearSearch) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = stringResource(R.string.clear_search),
                                    tint = MistSecondary
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(20.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = CrescentAmber,
                        unfocusedBorderColor = GlassStroke,
                        focusedContainerColor = SlateSurface.copy(alpha = 0.85f),
                        unfocusedContainerColor = SlateSurface.copy(alpha = 0.65f),
                        focusedTextColor = IvoryPrimary,
                        unfocusedTextColor = IvoryPrimary,
                        cursorColor = CrescentAmber
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 680.dp)
                        .padding(horizontal = 16.dp)
                        .testTag("city_search_input")
                )
            }

            // Live search results mode
            if (searchQuery.trim().length >= 2) {
                if (searchResults.isEmpty() && !isSearching) {
                    item(key = "empty_search") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(40.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SearchOff,
                                contentDescription = null,
                                tint = SlateTertiary,
                                modifier = Modifier.size(48.dp)
                            )
                            Text(
                                text = stringResource(R.string.no_results_title),
                                style = MaterialTheme.typography.titleMedium.copy(color = IvoryPrimary)
                            )
                            Text(
                                text = stringResource(R.string.no_results_body),
                                style = MaterialTheme.typography.bodyMedium.copy(color = MistSecondary),
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                } else {
                    items(
                        items = searchResults,
                        key = { "search_${it.id}" }
                    ) { city ->
                        val summary = summaryByCityId[city.id]
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 680.dp)
                                .padding(horizontal = 16.dp)
                        ) {
                            CityWeatherRowCard(
                                city = city,
                                summary = summary,
                                isSelected = city.id == selectedCityId,
                                isPinned = city.id in pinnedCityIds,
                                tempUnit = tempUnit,
                                onClick = { onSelectCity(city) },
                                onTogglePin = { onTogglePin(city) }
                            )
                        }
                    }
                }
            } else {
                // Province filter chips
                item(key = "filters") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 680.dp)
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PakistanCities.provinceFilters.forEach { filter ->
                            val selected = selectedProvinceFilter == filter
                            FilterChip(
                                selected = selected,
                                onClick = { onSelectFilter(filter) },
                                label = {
                                    Text(
                                        text = filter,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = SlateSurface.copy(alpha = 0.65f),
                                    labelColor = MistSecondary,
                                    selectedContainerColor = CrescentAmber,
                                    selectedLabelColor = NightCanvas
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = selected,
                                    borderColor = GlassStroke,
                                    selectedBorderColor = CrescentAmber
                                ),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("filter_chip_${filter.lowercase()}")
                            )
                        }
                    }
                }

                if (selectedProvinceFilter == "Pinned" && filteredCities.isEmpty()) {
                    item(key = "empty_pinned") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(40.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.BookmarkBorder,
                                contentDescription = null,
                                tint = CrescentAmber,
                                modifier = Modifier.size(44.dp)
                            )
                            Text(
                                text = stringResource(R.string.empty_saved_tip),
                                style = MaterialTheme.typography.bodyLarge.copy(color = MistSecondary),
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                } else {
                    items(
                        items = filteredCities,
                        key = { it.id }
                    ) { city ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 680.dp)
                                .padding(horizontal = 16.dp)
                        ) {
                            CityWeatherRowCard(
                                city = city,
                                summary = summaryByCityId[city.id],
                                isSelected = city.id == selectedCityId,
                                isPinned = city.id in pinnedCityIds,
                                tempUnit = tempUnit,
                                onClick = { onSelectCity(city) },
                                onTogglePin = { onTogglePin(city) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CityWeatherRowCard(
    city: PakistanCity,
    summary: CitySummary?,
    isSelected: Boolean,
    isPinned: Boolean,
    tempUnit: TemperatureUnit,
    onClick: () -> Unit,
    onTogglePin: () -> Unit
) {
    val condition = summary?.condition ?: WeatherCondition.PARTLY_CLOUDY
    val heroRes = city.heroDrawableForCondition(condition)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onClick)
            .testTag("city_card_${city.id}"),
        shape = RoundedCornerShape(22.dp),
        color = SlateSurface,
        border = BorderStroke(
            width = if (isSelected) 1.5.dp else 1.dp,
            color = if (isSelected) CrescentAmber else GlassStroke
        )
    ) {
        Box(modifier = Modifier.fillMaxWidth().height(98.dp)) {
            Image(
                painter = painterResource(id = heroRes),
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
                alpha = 0.42f
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                NightCanvas.copy(alpha = 0.88f),
                                NightCanvas.copy(alpha = 0.56f),
                                NightCanvas.copy(alpha = 0.80f)
                            )
                        )
                    )
            )

            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(start = 16.dp, end = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Rounded.LocationOn,
                                contentDescription = "Selected city",
                                tint = CrescentAmber,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Text(
                            text = city.name,
                            style = MaterialTheme.typography.titleLarge.copy(color = IvoryPrimary),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = "${city.province}  •  ${city.urduName}",
                        style = MaterialTheme.typography.bodySmall.copy(color = MistSecondary),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (summary != null) {
                            Text(
                                text = summary.condition.label,
                                style = MaterialTheme.typography.labelSmall.copy(color = IvoryPrimary.copy(alpha = 0.86f))
                            )
                            summary.usAqi?.let { aqi ->
                                AqiPillBadge(aqi = aqi)
                            }
                        } else {
                            Text(
                                text = "Tap for live forecast",
                                style = MaterialTheme.typography.labelSmall.copy(color = SlateTertiary)
                            )
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    if (summary != null) {
                        Column(horizontalAlignment = Alignment.End) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = weatherIconFor(summary.condition, summary.isDay),
                                    contentDescription = summary.condition.label,
                                    tint = weatherIconTintFor(summary.condition, summary.isDay),
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = summary.temperatureC.formatTemp(tempUnit),
                                    style = MaterialTheme.typography.headlineMedium.copy(
                                        fontFamily = SpaceGroteskFontFamily,
                                        color = IvoryPrimary
                                    )
                                )
                            }
                            if (summary.highC != null && summary.lowC != null) {
                                Text(
                                    text = "${summary.highC.formatTemp(tempUnit)} / ${summary.lowC.formatTemp(tempUnit)}",
                                    style = MaterialTheme.typography.labelSmall.copy(color = MistSecondary)
                                )
                            }
                        }
                    } else {
                        Text(
                            text = "--°",
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontFamily = SpaceGroteskFontFamily,
                                color = SlateTertiary
                            )
                        )
                    }

                    IconButton(onClick = onTogglePin) {
                        Icon(
                            imageVector = if (isPinned) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                            contentDescription = stringResource(if (isPinned) R.string.unpin_city else R.string.pin_city),
                            tint = if (isPinned) CrescentAmber else MistSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}
