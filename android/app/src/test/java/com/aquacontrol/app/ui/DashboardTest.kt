package com.aquacontrol.app.ui

import com.aquacontrol.app.data.Alert
import com.aquacontrol.app.data.Threshold
import com.aquacontrol.app.ui.screens.summary
import com.aquacontrol.app.ui.screens.HistoryPeriod
import com.aquacontrol.app.ui.screens.Reading
import com.aquacontrol.app.ui.screens.reading
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Instant

class DashboardTest {
    private val now = Instant.parse("2026-12-23T12:00:00Z")
    private val range = Threshold("ph", 6.5, 7.8)

    @Test fun indicatorRespectsLimitsAndFreshness() {
        assertEquals(Reading.NORMAL, range.reading(6.5))
        assertEquals(Reading.NORMAL, range.reading(7.8))
        assertEquals(Reading.LOW, range.reading(6.4))
        assertEquals(Reading.HIGH, range.reading(7.9))
        assertEquals(Reading.MISSING, range.reading(null))
        assertEquals(Reading.STALE, range.reading(7.0, fresh = false))
        assertEquals(Reading.DISABLED, range.copy(enabled = false).reading(7.9))
    }

    @Test fun historyRangesAreRelativeToTheRequestTime() {
        assertEquals(Instant.parse("2026-12-23T11:00:00Z"), HistoryPeriod.HOUR.start(now))
        assertEquals(Instant.parse("2026-12-23T06:00:00Z"), HistoryPeriod.SIX_HOURS.start(now))
        assertEquals(Instant.parse("2026-12-22T12:00:00Z"), HistoryPeriod.DAY.start(now))
        assertEquals(Instant.parse("2026-12-16T12:00:00Z"), HistoryPeriod.WEEK.start(now))
    }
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
