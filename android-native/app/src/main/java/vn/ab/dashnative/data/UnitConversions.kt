package vn.ab.dashnative.data

import kotlin.math.roundToInt

/** Thresholds/logic always stay in the ECU's native units (km/h, Celsius) -- only display text converts. */
object UnitConversions {
    fun speedText(kmh: Int?, unitSpeed: String): String {
        if (kmh == null) return "--"
        return if (unitSpeed == "mph") (kmh * 0.621371).roundToInt().toString() else kmh.toString()
    }

    fun speedUnitLabel(unitSpeed: String): String = if (unitSpeed == "mph") "mph" else "km/h"

    fun tempText(celsius: Int?, unitTemp: String): String {
        if (celsius == null) return "--"
        return if (unitTemp == "f") (celsius * 9 / 5 + 32).toString() else celsius.toString()
    }

    fun tempUnitLabel(unitTemp: String): String = if (unitTemp == "f") "°F" else "°C"
}
