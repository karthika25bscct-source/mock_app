package com.tyretrack.app.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.tyretrack.app.models.Maintenance
import com.tyretrack.app.models.Tyre
import com.tyretrack.app.models.Vehicle
import kotlinx.coroutines.flow.Flow

@Dao
interface TyreTrackDao {
    @Query("SELECT * FROM vehicles ORDER BY name")
    fun vehicles(): Flow<List<Vehicle>>

    @Query("SELECT * FROM tyres ORDER BY position")
    fun tyres(): Flow<List<Tyre>>

    @Query("SELECT * FROM maintenance ORDER BY date DESC")
    fun maintenance(): Flow<List<Maintenance>>

    @Insert
    suspend fun insertVehicle(vehicle: Vehicle): Long

    @Insert
    suspend fun insertTyres(tyres: List<Tyre>)

    @Insert
    suspend fun insertMaintenance(item: Maintenance)

    @Query("DELETE FROM maintenance WHERE id = :id")
    suspend fun deleteMaintenance(id: Long)
}
