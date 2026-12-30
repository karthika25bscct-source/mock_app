package com.tyretrack.app.data

import androidx.room.withTransaction
import java.time.LocalDate

class TyreTrackRepository(private val database: TyreTrackDatabase) {
    fun vehicles() = database.dao().vehicles()
    fun tyres() = database.dao().tyres()
    fun maintenance() = database.dao().maintenance()

    suspend fun addVehicle(name: String, registration: String, make: String, model: String) {
        database.withTransaction {
            val vehicleId = database.dao().insertVehicle(
                Vehicle(name = name, registration = registration, make = make, model = model)
            )
            val today = LocalDate.now().toString()
            val positions = listOf("Front Left", "Front Right", "Rear Left", "Rear Right")
            database.dao().insertTyres(positions.map {
                Tyre(vehicleId = vehicleId, position = it, brand = "Unspecified", installDate = today, pressurePsi = 32.0)
            })
        }
    }

    suspend fun addMaintenance(vehicleId: Long, type: String, date: String, notes: String) {
        database.dao().insertMaintenance(Maintenance(vehicleId = vehicleId, type = type, date = date, notes = notes))
    }

    suspend fun deleteMaintenance(id: Long) = database.dao().deleteMaintenance(id)
}
