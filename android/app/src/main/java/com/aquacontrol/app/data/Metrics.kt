package com.aquacontrol.app.data

/** Display metadata for each telemetry metric (labels, units, formatting). */
object Metrics {
    val ORDER = listOf("temperature_c", "ph", "water_level_pct", "illuminance_lux", "tds_ppm")

    val labels = mapOf(
        "temperature_c" to "Температура",
        "ph" to "Кислотность",
        "water_level_pct" to "Уровень воды",
        "illuminance_lux" to "Освещённость",
        "tds_ppm" to "TDS",
    )

    val units = mapOf(
        "temperature_c" to "°C",
        "ph" to "pH",
        "water_level_pct" to "%",
        "illuminance_lux" to "лк",
        "tds_ppm" to "ppm",
    )

    val icons = mapOf(
        "temperature_c" to "🌡",
        "ph" to "⚗",
        "water_level_pct" to "💧",
        "illuminance_lux" to "💡",
        "tds_ppm" to "🧪",
    )

    fun label(metric: String) = labels[metric] ?: metric
    fun unit(metric: String) = units[metric] ?: ""
    fun icon(metric: String) = icons[metric] ?: "•"

    fun format(metric: String, value: Double): String = when (metric) {
        "ph" -> String.format("%.2f", value)
        "temperature_c" -> String.format("%.1f", value)
        "illuminance_lux", "tds_ppm" -> String.format("%.0f", value)
        else -> String.format("%.1f", value)
    }
}
