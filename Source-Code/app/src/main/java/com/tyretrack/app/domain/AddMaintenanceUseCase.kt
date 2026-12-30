package com.tyretrack.app.domain

import com.tyretrack.app.models.Maintenance
import com.tyretrack.app.repositories.TyreTrackRepository
import java.time.LocalDate

class AddMaintenanceUseCase(private val repository: TyreTrackRepository) {
    suspend operator fun invoke(vehicleId: Long, type: String, date: String, notes: String) {
        require(vehicleId > 0) { "Vehicle is required" }
        require(type.isNotBlank()) { "Maintenance type is required" }
        LocalDate.parse(date)
        repository.addMaintenance(Maintenance(vehicleId = vehicleId, type = type.trim(), date = date, notes = notes.trim()))
    }
}
