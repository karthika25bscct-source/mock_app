package com.tyretrack.app.services

import com.tyretrack.app.models.Tyre
import java.time.LocalDate

class DefaultTyreService {
    fun defaultTyres(vehicleId: Long, date: LocalDate): List<Tyre> =
        listOf("Front Left", "Front Right", "Rear Left", "Rear Right").map {
            Tyre(
                vehicleId = vehicleId,
                position = it,
                brand = "Unspecified",
                installDate = date.toString(),
                pressurePsi = 32.0
            )
        }
}
