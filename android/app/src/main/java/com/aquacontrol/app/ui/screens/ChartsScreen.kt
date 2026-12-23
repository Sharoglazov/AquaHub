package com.aquacontrol.app.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.foundation.horizontalScroll
import com.aquacontrol.app.data.MetricSeries
import com.aquacontrol.app.ui.measurementTime
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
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

internal enum class HistoryPeriod(val label: String, val hours: Long) {
    HOUR("1 час", 1), SIX_HOURS("6 часов", 6), DAY("Сутки", 24), WEEK("Неделя", 168);

    fun start(end: Instant): Instant = end.minusSeconds(hours * 3600)
}

private data class History(val end: Instant, val series: List<MetricSeries>)

@Composable
internal fun ChartsScreen(state: UiState, period: HistoryPeriod, select: (HistoryPeriod) -> Unit) {
    var history by remember(state.deviceId, period) { mutableStateOf<History?>(null) }
    var failed by remember(state.deviceId, period) { mutableStateOf(false) }

    LaunchedEffect(state.deviceId, period) {
        while (true) {
            val end = Instant.now()
            try {
                val series = Network.api.history(
                    state.deviceId, start = period.start(end).toString(), end = end.toString(), maxPoints = 200
                )
                history = History(end, series)
                failed = false
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                failed = true
            }
            delay(if (period.hours >= 24) 30_000L else 5_000L)
        }
    }

    Column(Modifier.fillMaxSize().padding(horizontal = 12.dp)) {
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            HistoryPeriod.entries.forEach { option ->
                FilterChip(selected = period == option, onClick = { select(option) },
                    label = { Text(option.label) })
            }
        }
        if (failed) {
            Text("Не удалось обновить историю. Повторим автоматически.", color = MaterialTheme.colorScheme.error)
        }
        val snapshot = history
        if (snapshot == null) {
            if (!failed) LinearProgressIndicator(Modifier.fillMaxWidth())
            return@Column
        }
        val start = period.start(snapshot.end)
        val format = DateTimeFormatter.ofPattern("dd.MM HH:mm").withZone(ZoneId.systemDefault())
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(format.format(start), style = MaterialTheme.typography.labelSmall)
            Text(format.format(snapshot.end), style = MaterialTheme.typography.labelSmall)
        }
        Column(Modifier.verticalScroll(rememberScrollState())) {
            Metrics.ORDER.forEach { metric ->
                val points = snapshot.series.firstOrNull { it.metric == metric }?.points.orEmpty()
                val values = points.map { it.value }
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
                            positions = points.map {
                                val time = measurementTime(it.ts) ?: start
                                (time.toEpochMilli() - start.toEpochMilli()).toFloat() / (period.hours * 3600000)
                            },
                            minThreshold = threshold?.takeIf { it.enabled }?.minValue,
                            maxThreshold = threshold?.takeIf { it.enabled }?.maxValue,
                        )
                    }
                }
            }
        }
    }
}
