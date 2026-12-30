package com.tyretrack.app.utils

enum class PressureStatus(val label: String) {
    LOW("Low"),
    NORMAL("Normal"),
    HIGH("High"),
    NOT_CONFIGURED("Not configured")
}

object PressureStatusHelper {
    private const val BAR_TO_PSI = 14.5038
    private const val TOLERANCE_PSI = 2.0

    fun evaluate(
        recordedPressure: Double,
        recordedUnit: String,
        recommendedPressure: Double?,
        recommendedUnit: String?
    ): PressureStatus {
        if (recommendedPressure == null || recommendedUnit == null) {
            return PressureStatus.NOT_CONFIGURED
        }
        val recordedPsi = toPsi(recordedPressure, recordedUnit)
        val recommendedPsi = toPsi(recommendedPressure, recommendedUnit)
        return when {
            recordedPsi < recommendedPsi - TOLERANCE_PSI -> PressureStatus.LOW
            recordedPsi > recommendedPsi + TOLERANCE_PSI -> PressureStatus.HIGH
            else -> PressureStatus.NORMAL
        }
    }

    private fun toPsi(value: Double, unit: String): Double =
        if (unit.equals("BAR", ignoreCase = true)) value * BAR_TO_PSI else value
}
