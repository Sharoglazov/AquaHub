package com.aquacontrol.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.aquacontrol.app.data.ActuatorState
import com.aquacontrol.app.ui.AquariumViewModel
import com.aquacontrol.app.ui.UiState
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonPrimitive

@Composable
fun ControlScreen(state: UiState, vm: AquariumViewModel) {
    Column(
        Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        LightControl(state.actuators["light"], vm)
        FilterPumpControl(state.actuators["filter"], state.actuators["pump"], vm)
        HeaterControl(state.actuators["heater"], vm)
        FeederControl(state.actuators["feeder"], vm)
    }
}

private fun ActuatorState?.powerOn(): Boolean =
    this?.state?.get("power")?.jsonPrimitive?.content == "on"

private fun ActuatorState?.intField(key: String, default: Int): Int =
    this?.state?.get(key)?.jsonPrimitive?.intOrNull ?: default

private fun ActuatorState?.doubleField(key: String, default: Double): Double =
    this?.state?.get(key)?.jsonPrimitive?.doubleOrNull ?: default

private fun ActuatorState?.strField(key: String, default: String): String =
    this?.state?.get(key)?.jsonPrimitive?.content ?: default

@Composable
private fun ControlCard(title: String, content: @Composable () -> Unit) {
    Card(
        Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            content()
        }
    }
}

@Composable
private fun ToggleRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodyLarge)
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
private fun LightControl(light: ActuatorState?, vm: AquariumViewModel) {
    val on = light.powerOn()
    var brightness by remember(light) { mutableFloatStateOf(light.intField("brightness", 70).toFloat()) }
    ControlCard("💡 Освещение") {
        ToggleRow(if (on) "Включено" else "Выключено", on) { vm.setLight(it, brightness.toInt()) }
        Text("Яркость: ${brightness.toInt()}%", style = MaterialTheme.typography.bodyMedium)
        Slider(
            value = brightness,
            onValueChange = { brightness = it },
            onValueChangeFinished = { vm.setLightBrightness(brightness.toInt()) },
            valueRange = 0f..100f,
        )
    }
}

@Composable
private fun FilterPumpControl(filter: ActuatorState?, pump: ActuatorState?, vm: AquariumViewModel) {
    val filterOn = filter.powerOn()
    val pumpOn = pump.powerOn()
    var intensity by remember(pump) { mutableFloatStateOf(pump.intField("intensity", 55).toFloat()) }
    ControlCard("🌀 Фильтр и помпа") {
        ToggleRow(if (filterOn) "Фильтр включён" else "Фильтр выключен", filterOn) { vm.setFilter(it) }
        ToggleRow(if (pumpOn) "Помпа включена" else "Помпа выключена", pumpOn) { vm.setPump(it, intensity.toInt()) }
        Text("Интенсивность помпы: ${intensity.toInt()}%", style = MaterialTheme.typography.bodyMedium)
        Slider(
            value = intensity,
            onValueChange = { intensity = it },
            onValueChangeFinished = { vm.setPumpIntensity(intensity.toInt()) },
            valueRange = 0f..100f,
        )
    }
}

@Composable
private fun HeaterControl(heater: ActuatorState?, vm: AquariumViewModel) {
    val on = heater.powerOn()
    val mode = heater.strField("mode", "auto")
    val heating = heater?.state?.get("heating")?.jsonPrimitive?.booleanOrNull ?: false
    var target by remember(heater) { mutableFloatStateOf(heater.doubleField("target_c", 25.5).toFloat()) }
    ControlCard("🔥 Нагреватель") {
        ToggleRow(if (on) "Включён" else "Выключен", on) { vm.setHeater(it, mode, target.toDouble()) }
        Text("Режим: ${if (mode == "auto") "авто" else "ручной"}" +
            if (heating) " · греет" else "",
            style = MaterialTheme.typography.bodyMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilledTonalButton(onClick = { vm.setHeater(on, "auto", target.toDouble()) }) { Text("Авто") }
            FilledTonalButton(onClick = { vm.setHeater(on, "manual") }) { Text("Ручной") }
        }
        Text("Целевая температура: ${String.format("%.1f", target)} °C",
            style = MaterialTheme.typography.bodyMedium)
        Slider(
            value = target,
            onValueChange = { target = it },
            onValueChangeFinished = { vm.setHeaterTarget(target.toDouble()) },
            valueRange = 20f..30f, steps = 19,
        )
    }
}

@Composable
private fun FeederControl(feeder: ActuatorState?, vm: AquariumViewModel) {
    val portionsToday = feeder.intField("portions_today", 0)
    var portions by remember { mutableStateOf(1f) }
    ControlCard("🍽 Кормление") {
        Text("Покормлено сегодня: $portionsToday порц.", style = MaterialTheme.typography.bodyMedium)
        Text("Порций за раз: ${portions.toInt()}", style = MaterialTheme.typography.bodyMedium)
        Slider(value = portions, onValueChange = { portions = it }, valueRange = 1f..5f, steps = 3)
        Button(onClick = { vm.feedNow(portions.toInt()) }, Modifier.fillMaxWidth()) {
            Text("Покормить сейчас")
        }
    }
}
