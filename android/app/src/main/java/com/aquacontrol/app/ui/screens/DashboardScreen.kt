package com.aquacontrol.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.Alignment
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.aquacontrol.app.data.Alert
import com.aquacontrol.app.data.Metrics
import com.aquacontrol.app.data.Threshold
import com.aquacontrol.app.ui.UiState
import com.aquacontrol.app.ui.components.SectionTitle
import kotlinx.coroutines.delay
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private val timeFormat = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm:ss")
private const val STALE_AFTER_SECONDS = 30L

internal enum class Reading(val label: String) {
    LOW("Ниже нормы"), HIGH("Выше нормы"), NORMAL("В норме"),
    DISABLED("Без контроля"), MISSING("Нет данных"), STALE("Нет свежих данных");

    val breached get() = this == LOW || this == HIGH
}

internal fun Threshold?.reading(value: Double?, fresh: Boolean = true): Reading = when {
    value == null -> Reading.MISSING
    !fresh -> Reading.STALE
    this == null || !enabled || (minValue == null && maxValue == null) -> Reading.DISABLED
    minValue != null && value < minValue -> Reading.LOW
    maxValue != null && value > maxValue -> Reading.HIGH
    else -> Reading.NORMAL
}

internal fun UiState.summary(now: Instant): String = when {
    loading -> "Загрузка показаний…"
    !online -> "Нет связи с аквариумом"
    measuredAt == null || metrics.isEmpty() -> "Нет показаний"
    !now.isBefore(measuredAt.plusSeconds(STALE_AFTER_SECONDS)) -> "Данные устарели"
    alerts.any { it.active } || thresholds.any { it.reading(metrics[it.metric]).breached } ->
        "Требуется внимание"
    !connected -> "Ожидание обновлений"
    thresholds.none { it.enabled } -> "Контроль порогов отключён"
    thresholds.any { it.enabled && it.metric !in metrics } -> "Неполные данные"
    else -> "Всё в норме"
}

@Composable
fun DashboardScreen(state: UiState, onRefresh: () -> Unit) {
    val measuredAt = state.measuredAt
    var now by remember(measuredAt) { mutableStateOf(Instant.now()) }
    LaunchedEffect(measuredAt) {
        if (measuredAt != null) {
            delay(measuredAt.plusSeconds(STALE_AFTER_SECONDS).toEpochMilli() - System.currentTimeMillis() + 1)
            now = Instant.now()
        }
    }
    val timestamp = measuredAt?.atZone(ZoneId.systemDefault())?.format(timeFormat) ?: "—"
    val fresh = state.online && measuredAt != null && now.isBefore(measuredAt.plusSeconds(STALE_AFTER_SECONDS))
    val activeAlerts = state.alerts.filter { it.active }

    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(span = { androidx.compose.foundation.lazy.grid.GridItemSpan(2) }) {
            Column {
                Text(state.summary(now), style = MaterialTheme.typography.titleLarge)
                Text("Последнее измерение: $timestamp", style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        if (activeAlerts.isNotEmpty()) {
            item(span = { androidx.compose.foundation.lazy.grid.GridItemSpan(2) }) {
                AlertBanner(activeAlerts)
            }
        }

        item(span = { androidx.compose.foundation.lazy.grid.GridItemSpan(2) }) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween) {
                SectionTitle("Параметры воды", Modifier.weight(1f))
                TextButton(onClick = onRefresh, enabled = !state.loading) {
                    Text(if (state.loading) "Обновление…" else "Обновить")
                }
            }
        }

        items(Metrics.ORDER) { metric ->
            val value = state.metrics[metric]
            val threshold = state.thresholds.firstOrNull { it.metric == metric }
            MetricCard(metric, value, threshold, fresh)
        }
    }
}

@Composable
private fun MetricCard(metric: String, value: Double?, threshold: Threshold?, fresh: Boolean) {
    val reading = threshold.reading(value, fresh)
    val colors = MaterialTheme.colorScheme
    val accent = when {
        reading.breached -> colors.onErrorContainer
        reading == Reading.NORMAL -> if (isSystemInDarkTheme()) Color(0xFF81C784) else Color(0xFF176734)
        else -> colors.onSurfaceVariant
    }
    val container = if (reading.breached) colors.errorContainer else colors.surface

    Card(
        colors = CardDefaults.cardColors(containerColor = container),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    ) {
        Column(Modifier.padding(16.dp)) {
            Text("${Metrics.icon(metric)}  ${Metrics.label(metric)}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(verticalAlignment = androidx.compose.ui.Alignment.Bottom) {
                Text(
                    value?.let { Metrics.format(metric, it) } ?: "—",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = accent,
                )
                Text("  ${Metrics.unit(metric)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 4.dp))
            }
            Text(reading.label, color = accent, style = MaterialTheme.typography.labelMedium)
            if (threshold != null && threshold.enabled) {
                val lo = threshold.minValue?.let { Metrics.format(metric, it) } ?: "—"
                val hi = threshold.maxValue?.let { Metrics.format(metric, it) } ?: "—"
                Text("норма: $lo … $hi",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun AlertBanner(alerts: List<Alert>) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(16.dp)) {
            Text("⚠ Активные предупреждения (${alerts.size})",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onErrorContainer)
            alerts.take(5).forEach { a ->
                Text("• ${a.message}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onErrorContainer)
            }
        }
    }
}
