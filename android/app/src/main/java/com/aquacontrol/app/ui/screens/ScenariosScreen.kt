package com.aquacontrol.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.text.KeyboardOptions
import com.aquacontrol.app.data.FeedingSchedule
import com.aquacontrol.app.data.LightScenario
import com.aquacontrol.app.ui.AquariumViewModel
import com.aquacontrol.app.ui.UiState

private fun hhmm(h: Int, m: Int) = String.format("%02d:%02d", h, m)

@Composable
fun ScenariosScreen(state: UiState, vm: AquariumViewModel) {
    Column(
        Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        FeedingSection(state, vm)
        LightSection(state, vm)
        ThresholdSection(state, vm)
    }
}

@Composable
private fun Section(title: String, content: @Composable () -> Unit) {
    Card(Modifier.fillMaxWidth(), elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)) {
        Column(Modifier.padding(16.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            content()
        }
    }
}

@Composable
private fun FeedingSection(state: UiState, vm: AquariumViewModel) {
    var hour by remember { mutableStateOf("8") }
    var minute by remember { mutableStateOf("0") }
    var portions by remember { mutableStateOf("2") }
    Section("🍽 Расписание автокормления") {
        state.feeding.forEach { fs ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically) {
                Text("${hhmm(fs.hour, fs.minute)} · ${fs.portions} порц." +
                    if (!fs.enabled) " (выкл.)" else "")
                IconButton(onClick = { vm.deleteFeeding(fs.id) }) {
                    Icon(Icons.Default.Delete, contentDescription = "удалить")
                }
            }
        }
        if (state.feeding.isEmpty()) {
            Text("Нет расписаний", style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NumberField("Час", hour, { hour = it }, Modifier.weight(1f))
            NumberField("Мин", minute, { minute = it }, Modifier.weight(1f))
            NumberField("Порц.", portions, { portions = it }, Modifier.weight(1f))
        }
        Button(
            onClick = {
                vm.addFeeding(hour.toIntOrNull() ?: 8, minute.toIntOrNull() ?: 0,
                    portions.toIntOrNull() ?: 1)
            },
            Modifier.fillMaxWidth().padding(top = 8.dp),
        ) { Text("Добавить кормление") }
    }
}

@Composable
private fun LightSection(state: UiState, vm: AquariumViewModel) {
    var onH by remember { mutableStateOf("9") }
    var onM by remember { mutableStateOf("0") }
    var offH by remember { mutableStateOf("21") }
    var offM by remember { mutableStateOf("0") }
    var bright by remember { mutableStateOf("80") }
    Section("💡 Сценарии освещения") {
        state.lightScenarios.forEach { ls ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically) {
                Text("${hhmm(ls.onHour, ls.onMinute)} → ${hhmm(ls.offHour, ls.offMinute)} · ${ls.brightness}%")
                IconButton(onClick = { vm.deleteLightScenario(ls.id) }) {
                    Icon(Icons.Default.Delete, contentDescription = "удалить")
                }
            }
        }
        if (state.lightScenarios.isEmpty()) {
            Text("Нет сценариев", style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            NumberField("Вкл ч", onH, { onH = it }, Modifier.weight(1f))
            NumberField("Вкл м", onM, { onM = it }, Modifier.weight(1f))
            NumberField("Выкл ч", offH, { offH = it }, Modifier.weight(1f))
            NumberField("Выкл м", offM, { offM = it }, Modifier.weight(1f))
        }
        NumberField("Яркость %", bright, { bright = it }, Modifier.fillMaxWidth())
        Button(
            onClick = {
                vm.addLightScenario(onH.toIntOrNull() ?: 9, onM.toIntOrNull() ?: 0,
                    offH.toIntOrNull() ?: 21, offM.toIntOrNull() ?: 0, bright.toIntOrNull() ?: 80)
            },
            Modifier.fillMaxWidth().padding(top = 8.dp),
        ) { Text("Добавить сценарий") }
    }
}

@Composable
private fun ThresholdSection(state: UiState, vm: AquariumViewModel) {
    Section("⚙ Пороговые значения") {
        state.thresholds.forEach { th ->
            ThresholdRow(th.metric, th.minValue, th.maxValue, th.enabled, vm)
        }
    }
}

@Composable
private fun ThresholdRow(
    metric: String, min: Double?, max: Double?, enabled: Boolean, vm: AquariumViewModel,
) {
    var minStr by remember(metric) { mutableStateOf(min?.toString() ?: "") }
    var maxStr by remember(metric) { mutableStateOf(max?.toString() ?: "") }
    Column(Modifier.padding(vertical = 6.dp)) {
        Text(com.aquacontrol.app.data.Metrics.label(metric),
            style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically) {
            NumberField("min", minStr, { minStr = it }, Modifier.weight(1f), decimal = true)
            NumberField("max", maxStr, { maxStr = it }, Modifier.weight(1f), decimal = true)
            Button(onClick = {
                vm.updateThreshold(metric, minStr.toDoubleOrNull(), maxStr.toDoubleOrNull(), enabled)
            }) { Text("OK") }
        }
    }
}

@Composable
private fun NumberField(
    label: String, value: String, onChange: (String) -> Unit,
    modifier: Modifier = Modifier, decimal: Boolean = false,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(
            keyboardType = if (decimal) KeyboardType.Decimal else KeyboardType.Number),
        modifier = modifier,
    )
}
