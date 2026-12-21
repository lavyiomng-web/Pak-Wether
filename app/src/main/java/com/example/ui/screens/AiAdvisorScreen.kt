package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Checkroom
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ai.ChatTurn
import com.example.data.ai.WeatherBriefing
import com.example.data.model.CitySummary
import com.example.data.model.CityWeather
import com.example.data.model.PakistanCity
import com.example.data.model.TemperatureUnit
import com.example.data.model.WindUnit
import com.example.data.model.formatTemp
import com.example.ui.components.AqiPillBadge
import com.example.ui.components.GlassWeatherCard
import com.example.ui.components.SectionHeader
import com.example.ui.theme.AqiUnhealthy
import com.example.ui.theme.ClearNightBottom
import com.example.ui.theme.ClearNightMid
import com.example.ui.theme.ClearNightTop
import com.example.ui.theme.CrescentAmber
import com.example.ui.theme.ElevatedGlass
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
import com.example.ui.viewmodel.AiAdvisorUiState
import com.example.ui.viewmodel.BriefingUiState
import com.example.ui.viewmodel.ChatStatus

private val quickPrompts = listOf(
    "Best time to go outside today?",
    "Is road visibility good for travel?",
    "What should I wear tonight?",
    "Is air quality safe for jogging?",
    "Aaj ka mausam Urdu mein batayein"
)

@Composable
fun AiAdvisorScreen(
    selectedCity: PakistanCity,
    activeWeather: CityWeather?,
    summaries: List<CitySummary>,
    tempUnit: TemperatureUnit,
    windUnit: WindUnit,
    advisorState: AiAdvisorUiState,
    onGenerateBriefing: (CityWeather) -> Unit,
    onDraftChanged: (String) -> Unit,
    onSendMessage: (String) -> Unit,
    onClearChat: () -> Unit,
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()
    val isBusy = advisorState.chatStatus is ChatStatus.Loading || advisorState.chatStatus is ChatStatus.Streaming

    LaunchedEffect(advisorState.messages.size, advisorState.chatStatus) {
        if (advisorState.messages.isNotEmpty()) {
            val totalItems = listState.layoutInfo.totalItemsCount
            if (totalItems > 0) {
                listState.animateScrollToItem(totalItems - 1)
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(ClearNightTop, ClearNightMid, ClearNightBottom)
                )
            )
            .statusBarsPadding()
    ) {
        // Top header bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 680.dp)
                .align(Alignment.CenterHorizontally)
                .padding(start = 20.dp, end = 8.dp, top = 12.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = CrescentAmber,
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        text = stringResource(R.string.advisor_title),
                        style = MaterialTheme.typography.headlineLarge.copy(color = IvoryPrimary)
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = if (activeWeather != null) {
                            "${selectedCity.name} • ${activeWeather.current.temperatureC.formatTemp(tempUnit)} ${activeWeather.current.conditionDetail}"
                        } else {
                            "${selectedCity.name} • Powered by Gemini"
                        },
                        style = MaterialTheme.typography.bodySmall.copy(color = MistSecondary)
                    )
                    activeWeather?.airQuality?.let { aqi ->
                        AqiPillBadge(aqi = aqi.usAqi)
                    }
                }
            }

            if (advisorState.messages.isNotEmpty()) {
                IconButton(
                    onClick = onClearChat,
                    modifier = Modifier.testTag("clear_ai_chat_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = stringResource(R.string.clear_chat),
                        tint = MistSecondary
                    )
                }
            }
        }

        // Scrollable briefing & chat timeline
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(top = 6.dp, bottom = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "briefing_card") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 680.dp)
                        .padding(horizontal = 16.dp)
                ) {
                    BriefingCard(
                        cityName = selectedCity.name,
                        activeWeather = activeWeather,
                        briefingState = advisorState.briefingState,
                        onGenerate = {
                            if (activeWeather != null) {
                                onGenerateBriefing(activeWeather)
                            }
                        }
                    )
                }
            }

            item(key = "quick_prompts") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 680.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "ASK ABOUT ${selectedCity.name.uppercase()} & PAKISTAN",
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = SlateTertiary,
                            fontWeight = FontWeight.Bold
                        ),
                        modifier = Modifier.padding(horizontal = 20.dp)
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        quickPrompts.forEach { prompt ->
                            Surface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .clickable(enabled = !isBusy) { onSendMessage(prompt) }
                                    .testTag("quick_prompt_chip"),
                                shape = RoundedCornerShape(50),
                                color = ElevatedGlass.copy(alpha = 0.72f),
                                border = BorderStroke(1.dp, GlassStroke.copy(alpha = 0.22f))
                            ) {
                                Row(
                                    modifier = Modifier
                                        .height(48.dp)
                                        .padding(horizontal = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = prompt,
                                        style = MaterialTheme.typography.labelLarge.copy(color = IvoryPrimary)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (advisorState.messages.isEmpty() && advisorState.chatStatus is ChatStatus.Idle) {
                item(key = "chat_intro") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 680.dp)
                            .padding(horizontal = 24.dp, vertical = 14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Ask anything in English, Urdu, or Roman Urdu",
                            style = MaterialTheme.typography.titleSmall.copy(color = MistSecondary)
                        )
                        Text(
                            text = "Questions automatically include live temperatures, wind, UV, rain, and AQI for ${selectedCity.name} plus ${summaries.size} Pakistani cities.",
                            style = MaterialTheme.typography.bodySmall.copy(color = SlateTertiary)
                        )
                    }
                }
            }

            items(
                items = advisorState.messages,
                key = { it.id }
            ) { turn ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 680.dp)
                        .padding(horizontal = 16.dp)
                ) {
                    ChatBubble(turn = turn)
                }
            }

            when (val status = advisorState.chatStatus) {
                is ChatStatus.Loading -> {
                    item(key = "chat_loading") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 680.dp)
                                .padding(horizontal = 20.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = CrescentAmber
                            )
                            Text(
                                text = "Thinking with live Pakistan weather…",
                                style = MaterialTheme.typography.bodySmall.copy(color = MistSecondary)
                            )
                        }
                    }
                }

                is ChatStatus.Streaming -> {
                    item(key = "chat_streaming") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 680.dp)
                                .padding(horizontal = 16.dp)
                        ) {
                            ChatBubble(
                                turn = ChatTurn(
                                    id = "streaming",
                                    isUser = false,
                                    text = status.partialReply
                                )
                            )
                        }
                    }
                }

                is ChatStatus.Error -> {
                    item(key = "chat_error") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 680.dp)
                                .padding(horizontal = 16.dp)
                        ) {
                            ErrorBanner(message = status.message)
                        }
                    }
                }

                is ChatStatus.Idle -> Unit
            }
        }

        // Bottom composer bar
        Surface(
            color = NightCanvas.copy(alpha = 0.85f),
            border = BorderStroke(1.dp, SubtleDivider),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 680.dp)
                    .align(Alignment.CenterHorizontally)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = advisorState.draftInput,
                    onValueChange = onDraftChanged,
                    placeholder = {
                        Text(
                            text = stringResource(R.string.advisor_input_hint),
                            color = SlateTertiary
                        )
                    },
                    maxLines = 3,
                    shape = RoundedCornerShape(24.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = CrescentAmber,
                        unfocusedBorderColor = GlassStroke,
                        focusedContainerColor = SlateSurface.copy(alpha = 0.9f),
                        unfocusedContainerColor = SlateSurface.copy(alpha = 0.7f),
                        focusedTextColor = IvoryPrimary,
                        unfocusedTextColor = IvoryPrimary,
                        cursorColor = CrescentAmber
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("advisor_chat_input")
                )

                val canSend = advisorState.draftInput.isNotBlank() && !isBusy
                IconButton(
                    onClick = { onSendMessage(advisorState.draftInput) },
                    enabled = canSend,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(if (canSend) CrescentAmber else ElevatedGlass)
                        .testTag("advisor_send_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Send,
                        contentDescription = stringResource(R.string.send_message),
                        tint = if (canSend) NightCanvas else SlateTertiary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun BriefingCard(
    cityName: String,
    activeWeather: CityWeather?,
    briefingState: BriefingUiState,
    onGenerate: () -> Unit
) {
    GlassWeatherCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            SectionHeader(
                title = "Daily AI Briefing",
                icon = Icons.Rounded.AutoAwesome,
                modifier = Modifier.weight(1f)
            )
            if (briefingState is BriefingUiState.Success) {
                IconButton(
                    onClick = onGenerate,
                    modifier = Modifier.testTag("refresh_briefing_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "Regenerate briefing",
                        tint = CrescentAmber,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        when (briefingState) {
            is BriefingUiState.Idle -> {
                Text(
                    text = "Generate a tailored outfit, commute, air quality, and outdoor timing briefing for $cityName using live data.",
                    style = MaterialTheme.typography.bodyMedium.copy(color = MistSecondary)
                )
                Spacer(modifier = Modifier.height(14.dp))
                Button(
                    onClick = onGenerate,
                    enabled = activeWeather != null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("generate_briefing_button"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CrescentAmber,
                        contentColor = NightCanvas
                    ),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.size(8.dp))
                    Text(
                        text = if (activeWeather != null) {
                            "Generate $cityName Briefing"
                        } else {
                            "Waiting for live weather…"
                        },
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            is BriefingUiState.Loading -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(22.dp),
                        strokeWidth = 2.5.dp,
                        color = CrescentAmber
                    )
                    Text(
                        text = "Analyzing live weather & AQI for $cityName…",
                        style = MaterialTheme.typography.bodyMedium.copy(color = MistSecondary)
                    )
                }
            }

            is BriefingUiState.Error -> {
                ErrorBanner(message = briefingState.message)
                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = onGenerate,
                    enabled = activeWeather != null,
                    modifier = Modifier.height(48.dp),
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

            is BriefingUiState.Success -> {
                BriefingContent(briefing = briefingState.briefing)
            }
        }
    }
}

@Composable
private fun BriefingContent(briefing: WeatherBriefing) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = briefing.headline,
            style = MaterialTheme.typography.titleLarge.copy(
                fontFamily = SpaceGroteskFontFamily,
                color = IvoryPrimary
            )
        )
        Text(
            text = briefing.summary,
            style = MaterialTheme.typography.bodyMedium.copy(color = MistSecondary)
        )
        HorizontalDivider(color = SubtleDivider)
        BriefingRow(
            icon = Icons.Rounded.Checkroom,
            label = "What to Wear",
            text = briefing.whatToWear,
            tint = CrescentAmber
        )
        BriefingRow(
            icon = Icons.Rounded.DirectionsCar,
            label = "Travel & Commute",
            text = briefing.travelNote,
            tint = IndusCerulean
        )
        BriefingRow(
            icon = Icons.Rounded.HealthAndSafety,
            label = "Air & Health",
            text = briefing.airAndHealth,
            tint = MargallaEmerald
        )
        BriefingRow(
            icon = Icons.Rounded.Schedule,
            label = "Best Outdoor Window",
            text = briefing.bestOutdoorWindow,
            tint = SaffronWarm
        )
    }
}

@Composable
private fun BriefingRow(
    icon: ImageVector,
    label: String,
    text: String,
    tint: Color
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(CircleShape)
                .background(tint.copy(alpha = 0.18f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = tint,
                modifier = Modifier.size(18.dp)
            )
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    color = tint,
                    fontWeight = FontWeight.Bold
                )
            )
            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium.copy(color = IvoryPrimary)
            )
        }
    }
}

@Composable
private fun ChatBubble(turn: ChatTurn) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (turn.isUser) Arrangement.End else Arrangement.Start
    ) {
        Surface(
            modifier = Modifier.widthIn(max = 310.dp),
            shape = RoundedCornerShape(
                topStart = 20.dp,
                topEnd = 20.dp,
                bottomStart = if (turn.isUser) 20.dp else 6.dp,
                bottomEnd = if (turn.isUser) 6.dp else 20.dp
            ),
            color = if (turn.isUser) CrescentAmber.copy(alpha = 0.2f) else ElevatedGlass.copy(alpha = 0.85f),
            border = BorderStroke(
                1.dp,
                if (turn.isUser) CrescentAmber.copy(alpha = 0.45f) else GlassStroke
            )
        ) {
            Text(
                text = turn.text,
                style = MaterialTheme.typography.bodyMedium.copy(color = IvoryPrimary),
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
            )
        }
    }
}

@Composable
private fun ErrorBanner(message: String) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = AqiUnhealthy.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, AqiUnhealthy.copy(alpha = 0.4f))
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.ErrorOutline,
                contentDescription = "Error",
                tint = AqiUnhealthy,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall.copy(color = IvoryPrimary)
            )
        }
    }
}
