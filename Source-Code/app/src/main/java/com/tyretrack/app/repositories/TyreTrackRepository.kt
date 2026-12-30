package com.tyretrack.app.repositories

import com.tyretrack.app.models.Maintenance
import com.tyretrack.app.models.Tyre
import com.tyretrack.app.models.Vehicle
import kotlinx.coroutines.flow.Flow

interface TyreTrackRepository {
    fun vehicles(): Flow<List<Vehicle>>
    fun tyres(): Flow<List<Tyre>>
    fun maintenance(): Flow<List<Maintenance>>
    suspend fun addVehicle(vehicle: Vehicle)
    suspend fun addMaintenance(item: Maintenance)
}
