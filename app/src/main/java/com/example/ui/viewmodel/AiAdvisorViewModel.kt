package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ai.ChatTurn
import com.example.data.ai.GeminiWeatherService
import com.example.data.ai.WeatherBriefing
import com.example.data.model.CitySummary
import com.example.data.model.CityWeather
import com.example.data.model.TemperatureUnit
import com.example.data.model.WindUnit
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

private const val TAG = "AiAdvisorViewModel"

sealed interface BriefingUiState {
    data object Idle : BriefingUiState
    data object Loading : BriefingUiState
    data class Success(val briefing: WeatherBriefing, val cityId: String) : BriefingUiState
    data class Error(val message: String) : BriefingUiState
}

sealed interface ChatStatus {
    data object Idle : ChatStatus
    data object Loading : ChatStatus
    data class Streaming(val partialReply: String) : ChatStatus
    data class Error(val message: String) : ChatStatus
}

data class AiAdvisorUiState(
    val briefingState: BriefingUiState = BriefingUiState.Idle,
    val messages: List<ChatTurn> = emptyList(),
    val chatStatus: ChatStatus = ChatStatus.Idle,
    val draftInput: String = ""
)

class AiAdvisorViewModel : ViewModel() {
    private val service = GeminiWeatherService()

    private val _uiState = MutableStateFlow(AiAdvisorUiState())
    val uiState: StateFlow<AiAdvisorUiState> = _uiState.asStateFlow()

    private var briefingJob: Job? = null
    private var chatJob: Job? = null

    fun onDraftChanged(text: String) {
        _uiState.update { it.copy(draftInput = text) }
    }

    fun generateBriefing(
        weather: CityWeather,
        tempUnit: TemperatureUnit,
        windUnit: WindUnit
    ) {
        briefingJob?.cancel()
        briefingJob = viewModelScope.launch {
            _uiState.update { it.copy(briefingState = BriefingUiState.Loading) }
            try {
                val briefing = service.generateBriefing(weather, tempUnit, windUnit)
                _uiState.update {
                    it.copy(briefingState = BriefingUiState.Success(briefing, weather.city.id))
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Briefing generation timed out", e)
                _uiState.update {
                    it.copy(
                        briefingState = BriefingUiState.Error(
                            "Briefing timed out. Please check your connection and try again."
                        )
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Briefing generation failed", e)
                _uiState.update {
                    it.copy(
                        briefingState = BriefingUiState.Error(
                            e.localizedMessage ?: "Couldn't generate AI briefing right now."
                        )
                    )
                }
            }
        }
    }

    fun sendMessage(
        text: String,
        weather: CityWeather?,
        summaries: List<CitySummary>,
        tempUnit: TemperatureUnit,
        windUnit: WindUnit
    ) {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return

        val previousHistory = _uiState.value.messages
        val userTurn = ChatTurn(
            id = UUID.randomUUID().toString(),
            isUser = true,
            text = trimmed
        )

        _uiState.update {
            it.copy(
                messages = previousHistory + userTurn,
                draftInput = "",
                chatStatus = ChatStatus.Loading
            )
        }

        chatJob?.cancel()
        chatJob = viewModelScope.launch {
            try {
                val fullReply = service.streamChatReply(
                    history = previousHistory,
                    userMessage = trimmed,
                    weather = weather,
                    summaries = summaries,
                    tempUnit = tempUnit,
                    windUnit = windUnit,
                    onChunk = { partial ->
                        _uiState.update { it.copy(chatStatus = ChatStatus.Streaming(partial)) }
                    }
                )
                if (fullReply.isNotBlank()) {
                    val modelTurn = ChatTurn(
                        id = UUID.randomUUID().toString(),
                        isUser = false,
                        text = fullReply
                    )
                    _uiState.update {
                        it.copy(
                            messages = it.messages + modelTurn,
                            chatStatus = ChatStatus.Idle
                        )
                    }
                } else {
                    _uiState.update {
                        it.copy(chatStatus = ChatStatus.Error("Received an empty reply. Please try again."))
                    }
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Chat reply timed out", e)
                _uiState.update {
                    it.copy(chatStatus = ChatStatus.Error("Response timed out. Please try again."))
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Chat request failed", e)
                _uiState.update {
                    it.copy(
                        chatStatus = ChatStatus.Error(
                            e.localizedMessage ?: "Couldn't reach Gemini Advisor right now."
                        )
                    )
                }
            }
        }
    }

    fun clearChat() {
        chatJob?.cancel()
        _uiState.update {
            it.copy(
                messages = emptyList(),
                chatStatus = ChatStatus.Idle,
                draftInput = ""
            )
        }
    }

    fun resetBriefingIfCityChanged(cityId: String) {
        val current = _uiState.value.briefingState
        if (current is BriefingUiState.Success && current.cityId != cityId) {
            _uiState.update { it.copy(briefingState = BriefingUiState.Idle) }
        }
    }
}
