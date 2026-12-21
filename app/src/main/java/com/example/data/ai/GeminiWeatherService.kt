package com.example.data.ai

import android.util.Log
import com.example.data.model.CitySummary
import com.example.data.model.CityWeather
import com.example.data.model.TemperatureUnit
import com.example.data.model.WindUnit
import com.example.data.model.compassDirection
import com.example.data.model.formatTemp
import com.example.data.model.formatWind
import com.example.data.repository.WeatherRepository
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import java.util.Locale

private const val TAG = "GeminiWeatherService"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

data class WeatherBriefing(
    val headline: String,
    val summary: String,
    val whatToWear: String,
    val travelNote: String,
    val airAndHealth: String,
    val bestOutdoorWindow: String
)

data class ChatTurn(
    val id: String,
    val isUser: Boolean,
    val text: String
)

class GeminiWeatherService {
    private val briefingSchema = Schema.obj(
        properties = mapOf(
            "headline" to Schema.string(description = "Short 4-8 word weather briefing headline"),
            "summary" to Schema.string(description = "Concise 2-sentence overview tailored to the city in Pakistan"),
            "whatToWear" to Schema.string(description = "Practical clothing advice for the current day and evening"),
            "travelNote" to Schema.string(description = "Local travel, road, highway, or outdoor commute advice"),
            "airAndHealth" to Schema.string(description = "Health, hydration, UV, and air quality/smog advice"),
            "bestOutdoorWindow" to Schema.string(description = "Best time window in PKT to be outdoors today")
        )
    )

    private val sharedSystemInstruction = content {
        text(
            "You are Mausam Advisor, a concise, practical weather assistant dedicated to Pakistan. " +
                "Always ground answers strictly in the live weather and air quality data provided in the prompt. " +
                "Mention times in PKT (Pakistan Standard Time) when relevant. Keep replies clear, warm, " +
                "and actionable. If the user writes in Urdu or Roman Urdu, reply in the same language. " +
                "Do not invent measurements that were not provided."
        )
    }

    private fun createBriefingModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = sharedSystemInstruction,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = briefingSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private fun createChatModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = sharedSystemInstruction,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primaryBriefingModel by lazy {
        createBriefingModel(PRIMARY_MODEL, ThinkingLevel.LOW)
    }
    private val fallbackBriefingModel by lazy {
        createBriefingModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL)
    }

    private val primaryChatModel by lazy {
        createChatModel(PRIMARY_MODEL, ThinkingLevel.LOW)
    }
    private val fallbackChatModel by lazy {
        createChatModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL)
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun generateBriefing(
        weather: CityWeather,
        tempUnit: TemperatureUnit,
        windUnit: WindUnit
    ): WeatherBriefing {
        val prompt = buildString {
            appendLine("Create today's practical weather briefing for ${weather.city.name}, ${weather.city.province}, Pakistan.")
            appendLine(buildWeatherContext(weather, emptyList(), tempUnit, windUnit))
        }

        val rawJson = runWithFallback(primaryBriefingModel, fallbackBriefingModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                }
            }
            buffer.toString()
        }

        if (rawJson.isBlank()) {
            throw IllegalStateException("Gemini returned an empty briefing response.")
        }

        val json = JSONObject(rawJson)
        return WeatherBriefing(
            headline = json.getString("headline"),
            summary = json.getString("summary"),
            whatToWear = json.getString("whatToWear"),
            travelNote = json.getString("travelNote"),
            airAndHealth = json.getString("airAndHealth"),
            bestOutdoorWindow = json.getString("bestOutdoorWindow")
        )
    }

    suspend fun streamChatReply(
        history: List<ChatTurn>,
        userMessage: String,
        weather: CityWeather?,
        summaries: List<CitySummary>,
        tempUnit: TemperatureUnit,
        windUnit: WindUnit,
        onChunk: (String) -> Unit
    ): String {
        val contextBlock = buildWeatherContext(weather, summaries, tempUnit, windUnit)
        val sdkHistory: List<Content> = history.map { turn ->
            content(if (turn.isUser) "user" else "model") {
                text(turn.text)
            }
        }
        val contextualUserMessage = buildString {
            if (contextBlock.isNotBlank()) {
                appendLine("[Live Pakistan Weather Snapshot]")
                appendLine(contextBlock)
                appendLine("[User Question]")
            }
            append(userMessage.trim())
        }

        return runWithFallback(primaryChatModel, fallbackChatModel) { model ->
            val chat = model.startChat(history = sdkHistory)
            val accumulated = StringBuilder()
            chat.sendMessageStream(contextualUserMessage).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    accumulated.append(delta)
                    onChunk(accumulated.toString())
                }
            }
            accumulated.toString()
        }
    }

    private fun buildWeatherContext(
        weather: CityWeather?,
        summaries: List<CitySummary>,
        tempUnit: TemperatureUnit,
        windUnit: WindUnit
    ): String = buildString {
        if (weather != null) {
            val c = weather.current
            val today = weather.daily.firstOrNull()
            appendLine("Selected City: ${weather.city.name} (${weather.city.urduName}), ${weather.city.province}")
            appendLine("Current: ${c.temperatureC.formatTemp(tempUnit, withUnit = true)}, feels like ${c.feelsLikeC.formatTemp(tempUnit, withUnit = true)}, ${c.conditionDetail}")
            appendLine("Humidity: ${c.humidityPercent}%, Cloud cover: ${c.cloudCoverPercent}%, Precipitation: ${c.precipitationMm} mm")
            appendLine("Wind: ${c.windSpeedKmh.formatWind(windUnit)} from ${c.windDirectionDeg.compassDirection()}, gusts ${c.windGustsKmh.formatWind(windUnit)}")
            appendLine("UV Index: ${String.format(Locale.US, "%.1f", c.uvIndex)}, Visibility: ${String.format(Locale.US, "%.1f", c.visibilityKm)} km, Pressure: ${c.pressureHpa.toInt()} hPa")
            if (today != null) {
                appendLine(
                    "Today High/Low: ${today.maxTempC.formatTemp(tempUnit, withUnit = true)} / ${today.minTempC.formatTemp(tempUnit, withUnit = true)}, " +
                        "Max rain chance: ${today.precipitationProbMax}%, Max UV: ${String.format(Locale.US, "%.1f", today.uvIndexMax)}, " +
                        "Sunrise: ${WeatherRepository.formatTimePkt(today.sunriseIso)} PKT, Sunset: ${WeatherRepository.formatTimePkt(today.sunsetIso)} PKT"
                )
            }
            weather.airQuality?.let { aqi ->
                appendLine(
                    "Air Quality: US AQI ${aqi.usAqi} (${aqi.categoryLabel}), " +
                        "PM2.5 ${String.format(Locale.US, "%.1f", aqi.pm25)} ug/m3, PM10 ${String.format(Locale.US, "%.1f", aqi.pm10)} ug/m3"
                )
            }
            if (weather.hourly.isNotEmpty()) {
                val upcoming = weather.hourly.take(8).joinToString(" | ") { hp ->
                    "${hp.hourLabel}: ${hp.temperatureC.formatTemp(tempUnit)} (${hp.precipitationProb}% rain)"
                }
                appendLine("Next hours: $upcoming")
            }
            if (weather.daily.size > 1) {
                val nextDays = weather.daily.drop(1).take(5).joinToString(" | ") { d ->
                    "${d.dayLabel}: ${d.minTempC.formatTemp(tempUnit)}-${d.maxTempC.formatTemp(tempUnit)} ${d.condition.label} (${d.precipitationProbMax}% rain)"
                }
                appendLine("Upcoming days: $nextDays")
            }
        }
        if (summaries.isNotEmpty()) {
            val overview = summaries.take(10).joinToString(" | ") { s ->
                val aqiPart = s.usAqi?.let { " AQI $it" } ?: ""
                "${s.city.name}: ${s.temperatureC.formatTemp(tempUnit)} ${s.condition.label}$aqiPart"
            }
            appendLine("Other Pakistan Cities Right Now: $overview")
        }
    }
}
