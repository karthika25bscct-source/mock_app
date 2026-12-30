package com.tyretrack.app.repositories

import androidx.room.withTransaction
import com.tyretrack.app.data.TyreTrackDatabase
import com.tyretrack.app.models.Maintenance
import com.tyretrack.app.models.Vehicle
import com.tyretrack.app.services.DefaultTyreService
import java.time.LocalDate

class RoomTyreTrackRepository(
    private val database: TyreTrackDatabase,
    private val tyreService: DefaultTyreService = DefaultTyreService()
) : TyreTrackRepository {
    override fun vehicles() = database.dao().vehicles()
    override fun tyres() = database.dao().tyres()
    override fun maintenance() = database.dao().maintenance()

    override suspend fun addVehicle(vehicle: Vehicle) {
        database.withTransaction {
            val id = database.dao().insertVehicle(vehicle)
            database.dao().insertTyres(tyreService.defaultTyres(id, LocalDate.now()))
        }
    }

    override suspend fun addMaintenance(item: Maintenance) {
        database.dao().insertMaintenance(item)
    }
}
