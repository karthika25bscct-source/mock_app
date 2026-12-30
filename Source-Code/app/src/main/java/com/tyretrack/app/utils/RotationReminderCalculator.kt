package com.tyretrack.app.utils

import com.tyretrack.app.services.SupabaseRotationRecord
import com.tyretrack.app.services.SupabaseVehicle
import java.time.LocalDate

data class CalculatedRotationReminder(
    val vehicleId: String,
    val vehicleName: String,
    val nextDueDate: LocalDate?,
    val nextDueMileage: Int?,
    val intervalDays: Int?,
    val intervalMileage: Int?,
    val isOverdue: Boolean,
    val lastRotatedDate: LocalDate?
)

object RotationReminderCalculator {
    fun calculate(
        vehicles: List<SupabaseVehicle>,
        records: List<SupabaseRotationRecord>,
        today: LocalDate = LocalDate.now()
    ): List<CalculatedRotationReminder> {
        val latestByVehicle = records
            .groupBy { it.vehicleId }
            .mapValues { (_, list) -> list.maxByOrNull { it.performedAt } }

        return vehicles.mapNotNull { vehicle ->
            val days = vehicle.rotationIntervalDays
            val mileageInterval = vehicle.rotationIntervalMileage
            if (days == null && mileageInterval == null) return@mapNotNull null

            val latest = latestByVehicle[vehicle.id]
            val lastDate = latest?.performedAt?.take(10)?.let {
                runCatching { LocalDate.parse(it) }.getOrNull()
            }
            val nextDueDate = days?.let { interval ->
                (lastDate ?: today).plusDays(interval.toLong())
            }
            val nextDueMileage = mileageInterval?.let { interval ->
                (latest?.mileage ?: 0) + interval
            }
            val isOverdue = nextDueDate?.isBefore(today) == true

            CalculatedRotationReminder(
                vehicleId = vehicle.id,
                vehicleName = vehicle.name,
                nextDueDate = nextDueDate,
                nextDueMileage = nextDueMileage,
                intervalDays = days,
                intervalMileage = mileageInterval,
                isOverdue = isOverdue,
                lastRotatedDate = lastDate
            )
        }.sortedWith(
            compareByDescending<CalculatedRotationReminder> { it.isOverdue }
                .thenBy { it.nextDueDate ?: LocalDate.MAX }
        )
    }
}
