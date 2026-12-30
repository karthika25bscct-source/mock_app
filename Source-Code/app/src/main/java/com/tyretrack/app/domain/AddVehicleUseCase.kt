package com.tyretrack.app.domain

import com.tyretrack.app.models.Vehicle
import com.tyretrack.app.repositories.TyreTrackRepository

class AddVehicleUseCase(private val repository: TyreTrackRepository) {
    suspend operator fun invoke(name: String, registration: String, make: String, model: String) {
        require(name.isNotBlank()) { "Vehicle name is required" }
        repository.addVehicle(Vehicle(name = name.trim(), registration = registration.trim(), make = make.trim(), model = model.trim()))
    }
}
