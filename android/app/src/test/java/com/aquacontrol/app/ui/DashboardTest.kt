package com.aquacontrol.app.ui

import com.aquacontrol.app.data.Alert
import com.aquacontrol.app.data.Threshold
import com.aquacontrol.app.ui.screens.summary
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Instant

class DashboardTest {
    private val now = Instant.parse("2026-12-23T12:00:00Z")
    private val range = Threshold("ph", 6.5, 7.8)
    private val state = UiState(
        loading = false, online = true, connected = true, measuredAt = now,
        metrics = mapOf("ph" to 6.5), thresholds = listOf(range),
    )

    @Test fun restAndSocketUseTheSameInstant() {
        assertEquals(now, measurementTime("2026-12-23T12:00:00"))
        assertEquals(now, measurementTime("2026-12-23T17:00:00+05:00"))
        assertNull(measurementTime(null))
        assertNull(measurementTime("invalid"))
    }

    @Test fun staleReadingsAreNotReportedAsNormal() {
        assertEquals("Всё в норме", state.summary(now.plusSeconds(29)))
        assertEquals("Данные устарели", state.summary(now.plusSeconds(30)))
    }

    @Test fun activeAlertOrBreachRequiresAttention() {
        val alert = Alert(id = 1, deviceId = state.deviceId, message = "pH", createdAt = now.toString())
        assertEquals("Требуется внимание", state.copy(alerts = listOf(alert)).summary(now))
        assertEquals("Всё в норме", state.copy(alerts = listOf(alert.copy(active = false))).summary(now))
        for (ph in listOf(6.4, 7.9)) {
            assertEquals("Требуется внимание", state.copy(metrics = mapOf("ph" to ph)).summary(now))
        }
    }

    @Test fun unavailableReadingsAndDisabledThresholdsAreExplicit() {
        assertEquals("Нет показаний", state.copy(measuredAt = null).summary(now))
        assertEquals("Нет связи с аквариумом", state.copy(online = false).summary(now))
        assertEquals("Ожидание обновлений", state.copy(connected = false).summary(now))
        assertEquals("Неполные данные", state.copy(metrics = mapOf("tds_ppm" to 150.0)).summary(now))
        assertEquals("Контроль порогов отключён",
            state.copy(thresholds = listOf(range.copy(enabled = false))).summary(now))
    }
}
