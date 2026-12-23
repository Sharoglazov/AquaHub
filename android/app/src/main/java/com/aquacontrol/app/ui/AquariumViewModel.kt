package com.aquacontrol.app.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aquacontrol.app.BuildConfig
import com.aquacontrol.app.data.ActuatorState
import com.aquacontrol.app.data.Alert
import com.aquacontrol.app.data.ApiService
import com.aquacontrol.app.data.FeedCommand
import com.aquacontrol.app.data.FeedingSchedule
import com.aquacontrol.app.data.FilterCommand
import com.aquacontrol.app.data.HeaterCommand
import com.aquacontrol.app.data.LightCommand
import com.aquacontrol.app.data.LightScenario
import com.aquacontrol.app.data.Network
import com.aquacontrol.app.data.PumpCommand
import com.aquacontrol.app.data.TelemetrySocket
import com.aquacontrol.app.data.Threshold
import com.aquacontrol.app.data.ThresholdUpdate
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.json.jsonPrimitive
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneOffset

// SQLite may return UTC without an offset, while WebSocket frames include it.
internal fun measurementTime(ts: String?): Instant? = ts?.let {
    runCatching { Instant.parse(it) }.getOrNull()
        ?: runCatching { LocalDateTime.parse(it).toInstant(ZoneOffset.UTC) }.getOrNull()
}

/** Snapshot of everything the UI renders. */
data class UiState(
    val deviceId: String = BuildConfig.DEVICE_ID,
    val online: Boolean = false,
    val connected: Boolean = false,        // WebSocket connected
    val metrics: Map<String, Double> = emptyMap(),
    val measuredAt: Instant? = null,
    val actuators: Map<String, ActuatorState> = emptyMap(),
    val thresholds: List<Threshold> = emptyList(),
    val alerts: List<Alert> = emptyList(),
    val feeding: List<FeedingSchedule> = emptyList(),
    val lightScenarios: List<LightScenario> = emptyList(),
    val error: String? = null,
    val loading: Boolean = true,
)

class AquariumViewModel(
    private val api: ApiService = Network.api,
    private val socket: TelemetrySocket = TelemetrySocket(),
) : ViewModel() {

    private val deviceId = BuildConfig.DEVICE_ID
    private val _state = MutableStateFlow(UiState())
    val state: StateFlow<UiState> = _state.asStateFlow()

    private var wsJob: Job? = null

    init {
        refreshAll()
        connectLive()
        startActuatorPolling()
    }

    // ------------------------------------------------------------------ loading
    fun refreshAll() {
        _state.update { it.copy(loading = true) }
        viewModelScope.launch {
            try {
                val latest = api.latest(deviceId)
                val measuredAt = measurementTime(latest.ts)
                val device = runCatching { api.getDevice(deviceId) }.getOrNull()
                val actuators = api.actuators(deviceId).associateBy { it.actuator }
                val thresholds = api.thresholds(deviceId)
                val alerts = api.alerts(deviceId, active = null, limit = 50)
                val feeding = api.feedingSchedules(deviceId)
                val light = api.lightScenarios(deviceId)
                _state.update {
                    val keepLive = it.measuredAt != null &&
                        (measuredAt == null || it.measuredAt >= measuredAt)
                    it.copy(
                        online = if (keepLive) it.online else device?.online ?: false,
                        metrics = if (keepLive) it.metrics else latest.metrics,
                        measuredAt = if (keepLive) it.measuredAt else measuredAt,
                        actuators = actuators,
                        thresholds = thresholds,
                        alerts = alerts,
                        feeding = feeding,
                        lightScenarios = light,
                        loading = false,
                        error = null,
                    )
                }
            } catch (e: Exception) {
                _state.update { it.copy(loading = false, error = e.message ?: "Ошибка сети") }
            }
        }
    }

    /** Live updates via WebSocket; keeps metrics/alerts fresh without polling. */
    private fun connectLive() {
        wsJob?.cancel()
        wsJob = viewModelScope.launch {
            while (true) {
                try {
                    socket.frames().collect { frame ->
                        if (frame.data["device_id"]?.jsonPrimitive?.content != deviceId) return@collect
                        when (frame.type) {
                            "telemetry" -> {
                                val measuredAt = measurementTime(frame.data["ts"]?.jsonPrimitive?.content)
                                    ?: return@collect
                                val metrics = frame.data["metrics"]?.let { el ->
                                    runCatching {
                                        Network.json.decodeFromJsonElement(
                                            kotlinx.serialization.serializer<Map<String, Double>>(), el
                                        )
                                    }.getOrNull()
                                } ?: return@collect
                                _state.update {
                                    if (it.measuredAt != null && measuredAt < it.measuredAt) return@update it
                                    it.copy(connected = true, online = true,
                                        metrics = metrics, measuredAt = measuredAt)
                                }
                            }
                            "status" -> {
                                val status = frame.data["status"]?.jsonPrimitive?.content
                                _state.update { it.copy(online = status == "online") }
                            }
                            "alert" -> refreshAlerts()
                            "state" -> refreshActuators()
                        }
                    }
                } catch (_: Exception) {
                    // Retry below on both errors and normal socket closure.
                } finally {
                    _state.update { it.copy(connected = false) }
                }
                delay(3000) // reconnect backoff
            }
        }
    }

    private fun startActuatorPolling() {
        // Safety net if WS state events are missed; light and cheap.
        viewModelScope.launch {
            while (true) {
                delay(15000)
                refreshActuators()
            }
        }
    }

    private fun refreshActuators() {
        viewModelScope.launch {
            runCatching { api.actuators(deviceId).associateBy { it.actuator } }
                .onSuccess { acts -> _state.update { it.copy(actuators = acts) } }
        }
    }

    private fun refreshAlerts() {
        viewModelScope.launch {
            runCatching { api.alerts(deviceId, active = null, limit = 50) }
                .onSuccess { al -> _state.update { it.copy(alerts = al) } }
        }
    }

    // ------------------------------------------------------------------ control
    private fun command(block: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                block()
                delay(400)          // let the device apply + report new state
                refreshActuators()
            } catch (e: Exception) {
                _state.update { it.copy(error = e.message ?: "Команда не отправлена") }
            }
        }
    }

    fun setLight(on: Boolean, brightness: Int? = null) =
        command { api.light(deviceId, LightCommand(if (on) "on" else "off", brightness)) }

    fun setLightBrightness(brightness: Int) =
        command { api.light(deviceId, LightCommand(brightness = brightness)) }

    fun setFilter(on: Boolean) =
        command { api.filter(deviceId, FilterCommand(if (on) "on" else "off")) }

    fun setPump(on: Boolean, intensity: Int? = null) =
        command { api.pump(deviceId, PumpCommand(if (on) "on" else "off", intensity)) }

    fun setPumpIntensity(intensity: Int) =
        command { api.pump(deviceId, PumpCommand(intensity = intensity)) }

    fun setHeater(on: Boolean, mode: String? = null, targetC: Double? = null) =
        command { api.heater(deviceId, HeaterCommand(if (on) "on" else "off", mode, targetC)) }

    fun setHeaterTarget(targetC: Double) =
        command { api.heater(deviceId, HeaterCommand(targetC = targetC)) }

    fun feedNow(portions: Int) = command { api.feed(deviceId, FeedCommand(portions)) }

    // ------------------------------------------------------------- thresholds
    fun updateThreshold(metric: String, min: Double?, max: Double?, enabled: Boolean?) {
        viewModelScope.launch {
            runCatching { api.updateThreshold(deviceId, metric, ThresholdUpdate(min, max, enabled)) }
                .onSuccess { refreshAll() }
                .onFailure { e -> _state.update { it.copy(error = e.message) } }
        }
    }

    // -------------------------------------------------------------- schedules
    fun addFeeding(hour: Int, minute: Int, portions: Int) {
        viewModelScope.launch {
            runCatching {
                api.addFeeding(deviceId, FeedingSchedule(hour = hour, minute = minute, portions = portions))
            }.onSuccess { refreshAll() }.onFailure { e -> _state.update { it.copy(error = e.message) } }
        }
    }

    fun deleteFeeding(id: Int) {
        viewModelScope.launch {
            runCatching { api.deleteFeeding(deviceId, id) }.onSuccess { refreshAll() }
        }
    }

    fun addLightScenario(onH: Int, onM: Int, offH: Int, offM: Int, brightness: Int) {
        viewModelScope.launch {
            runCatching {
                api.addLight(deviceId, LightScenario(
                    onHour = onH, onMinute = onM, offHour = offH, offMinute = offM,
                    brightness = brightness))
            }.onSuccess { refreshAll() }.onFailure { e -> _state.update { it.copy(error = e.message) } }
        }
    }

    fun deleteLightScenario(id: Int) {
        viewModelScope.launch {
            runCatching { api.deleteLight(deviceId, id) }.onSuccess { refreshAll() }
        }
    }

    fun clearError() = _state.update { it.copy(error = null) }
}
