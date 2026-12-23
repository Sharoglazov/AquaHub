package com.aquacontrol.app.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** DTOs mirroring the backend REST schemas (see docs/api.md). */

@Serializable
data class Device(
    val id: String,
    val name: String = "",
    val online: Boolean = false,
    @SerialName("last_seen") val lastSeen: String? = null,
)

@Serializable
data class LatestTelemetry(
    @SerialName("device_id") val deviceId: String,
    val ts: String? = null,
    val metrics: Map<String, Double> = emptyMap(),
)

@Serializable
data class MetricPoint(val ts: String, val value: Double)

@Serializable
data class MetricSeries(val metric: String, val points: List<MetricPoint> = emptyList())

@Serializable
data class ActuatorState(
    val actuator: String,
    val state: Map<String, kotlinx.serialization.json.JsonElement> = emptyMap(),
    @SerialName("updated_at") val updatedAt: String? = null,
)

@Serializable
data class Threshold(
    val metric: String,
    @SerialName("min_value") val minValue: Double? = null,
    @SerialName("max_value") val maxValue: Double? = null,
    val enabled: Boolean = true,
)

@Serializable
data class ThresholdUpdate(
    @SerialName("min_value") val minValue: Double? = null,
    @SerialName("max_value") val maxValue: Double? = null,
    val enabled: Boolean? = null,
)

@Serializable
data class Alert(
    val id: Int,
    @SerialName("device_id") val deviceId: String,
    val metric: String? = null,
    val severity: String = "warning",
    val message: String,
    val value: Double? = null,
    val active: Boolean = true,
    @SerialName("created_at") val createdAt: String,
    @SerialName("resolved_at") val resolvedAt: String? = null,
)

// --- control command bodies ---
@Serializable
data class LightCommand(val power: String? = null, val brightness: Int? = null)

@Serializable
data class FilterCommand(val power: String)

@Serializable
data class PumpCommand(val power: String? = null, val intensity: Int? = null)

@Serializable
data class HeaterCommand(
    val power: String? = null,
    val mode: String? = null,
    @SerialName("target_c") val targetC: Double? = null,
)

@Serializable
data class FeedCommand(val portions: Int = 1)

@Serializable
data class CommandResult(
    val ok: Boolean,
    @SerialName("published_topic") val publishedTopic: String,
)

// --- schedules ---
@Serializable
data class FeedingSchedule(
    val id: Int = 0,
    @SerialName("device_id") val deviceId: String = "",
    val hour: Int,
    val minute: Int,
    val portions: Int = 1,
    val enabled: Boolean = true,
)

@Serializable
data class LightScenario(
    val id: Int = 0,
    @SerialName("device_id") val deviceId: String = "",
    @SerialName("on_hour") val onHour: Int,
    @SerialName("on_minute") val onMinute: Int,
    @SerialName("off_hour") val offHour: Int,
    @SerialName("off_minute") val offMinute: Int,
    val brightness: Int = 80,
    val enabled: Boolean = true,
)

@Serializable
data class PushTokenIn(val token: String, val platform: String = "android")

/** Live WebSocket frame: {"type": "...", "data": {...}}. */
@Serializable
data class WsFrame(
    val type: String,
    val data: kotlinx.serialization.json.JsonObject,
)
