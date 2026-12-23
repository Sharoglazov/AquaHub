package com.aquacontrol.app.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.aquacontrol.app.data.Metrics
import com.aquacontrol.app.data.Network
import com.aquacontrol.app.ui.UiState
import com.aquacontrol.app.ui.components.LineChart

@Composable
fun ChartsScreen(state: UiState) {
    // metric -> series values, refreshed periodically
    var series by remember { mutableStateOf<Map<String, List<Double>>>(emptyMap()) }

    LaunchedEffect(state.deviceId) {
        while (true) {
            val result = runCatching {
                Network.api.history(state.deviceId, metric = null, maxPoints = 200)
            }.getOrNull()
            if (result != null) {
                series = result.associate { s -> s.metric to s.points.map { it.value } }
            }
            kotlinx.coroutines.delay(5000)
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(12.dp),
    ) {
        Metrics.ORDER.forEach { metric ->
            val values = series[metric].orEmpty()
            val threshold = state.thresholds.firstOrNull { it.metric == metric }
            Card(
                Modifier
                    .fillMaxSize()
                    .padding(vertical = 6.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            ) {
                Column(Modifier.padding(12.dp)) {
                    val latest = values.lastOrNull()
                    Text(
                        buildString {
                            append("${Metrics.icon(metric)}  ${Metrics.label(metric)}")
                            if (latest != null) {
                                append("   ${Metrics.format(metric, latest)} ${Metrics.unit(metric)}")
                            }
                        },
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    LineChart(
                        values = values,
                        minThreshold = threshold?.takeIf { it.enabled }?.minValue,
                        maxThreshold = threshold?.takeIf { it.enabled }?.maxValue,
                    )
                }
            }
        }
    }
}
