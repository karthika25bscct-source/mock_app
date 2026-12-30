package com.tyretrack.app.repositories

import com.tyretrack.app.services.MaintenanceReminderInput
import com.tyretrack.app.services.MaintenanceReminderService
import com.tyretrack.app.services.PressureLogInput
import com.tyretrack.app.services.PressureService
import com.tyretrack.app.services.RemoteMaintenanceReminder
import com.tyretrack.app.services.RotationRecordInput
import com.tyretrack.app.services.RotationService
import com.tyretrack.app.services.SupabasePressureLog
import com.tyretrack.app.services.SupabaseRotationRecord
import com.tyretrack.app.services.SupabaseTyre
import com.tyretrack.app.services.SupabaseVehicle
import com.tyretrack.app.services.TyreInput
import com.tyretrack.app.services.TyreService
import com.tyretrack.app.services.VehicleInput
import com.tyretrack.app.services.VehicleService
import com.tyretrack.app.utils.ErrorHandler

sealed interface RepoResult<out T> {
    data class Success<T>(val data: T) : RepoResult<T>
    data class Error(val message: String, val cause: Throwable? = null) : RepoResult<Nothing>
}

class SupabaseRepository(
    private val vehicleService: VehicleService,
    private val tyreService: TyreService,
    private val pressureService: PressureService,
    private val rotationService: RotationService,
    private val reminderService: MaintenanceReminderService
) {
    private suspend fun <T> safeCall(block: suspend () -> T): RepoResult<T> = try {
        RepoResult.Success(block())
    } catch (exception: Exception) {
        RepoResult.Error(ErrorHandler.toUserMessage(exception), exception)
    }

    // Vehicles CRUD
    suspend fun getVehicles(): RepoResult<List<SupabaseVehicle>> = safeCall { vehicleService.getVehicles() }
    suspend fun addVehicle(input: VehicleInput): RepoResult<SupabaseVehicle> = safeCall { vehicleService.addVehicle(input) }
    suspend fun updateVehicle(id: String, input: VehicleInput): RepoResult<SupabaseVehicle> = safeCall { vehicleService.updateVehicle(id, input) }
    suspend fun deleteVehicle(id: String): RepoResult<Unit> = safeCall { vehicleService.deleteVehicle(id) }

    // Tyres CRUD
    suspend fun getTyres(): RepoResult<List<SupabaseTyre>> = safeCall { tyreService.getTyres() }
    suspend fun addTyre(input: TyreInput): RepoResult<SupabaseTyre> = safeCall { tyreService.addTyre(input) }
    suspend fun updateTyre(id: String, input: TyreInput): RepoResult<SupabaseTyre> = safeCall { tyreService.updateTyre(id, input) }
    suspend fun deleteTyre(id: String): RepoResult<Unit> = safeCall { tyreService.deleteTyre(id) }

    // Pressure Logs CRUD
    suspend fun getPressureLogs(limit: Int = 200): RepoResult<List<SupabasePressureLog>> = safeCall { pressureService.getRecentLogs(limit) }
    suspend fun addPressureLogs(inputs: List<PressureLogInput>): RepoResult<List<SupabasePressureLog>> = safeCall { pressureService.savePressureLogs(inputs) }
    suspend fun updatePressureLog(id: String, input: PressureLogInput): RepoResult<SupabasePressureLog> = safeCall { pressureService.updatePressureLog(id, input) }
    suspend fun deletePressureLog(id: String): RepoResult<Unit> = safeCall { pressureService.deletePressureLog(id) }

    // Rotation Records CRUD
    suspend fun getRotationRecords(): RepoResult<List<SupabaseRotationRecord>> = safeCall { rotationService.getRotationRecords() }
    suspend fun addRotationRecord(input: RotationRecordInput): RepoResult<SupabaseRotationRecord> = safeCall { rotationService.addRotationRecord(input) }
    suspend fun updateRotationRecord(id: String, input: RotationRecordInput): RepoResult<SupabaseRotationRecord> = safeCall { rotationService.updateRotationRecord(id, input) }
    suspend fun deleteRotationRecord(id: String): RepoResult<Unit> = safeCall { rotationService.deleteRotationRecord(id) }

    // Maintenance Reminders CRUD
    suspend fun getReminders(): RepoResult<List<RemoteMaintenanceReminder>> = safeCall { reminderService.getReminders() }
    suspend fun addReminder(input: MaintenanceReminderInput): RepoResult<RemoteMaintenanceReminder> = safeCall { reminderService.addReminder(input) }
    suspend fun updateReminder(id: String, input: MaintenanceReminderInput): RepoResult<RemoteMaintenanceReminder> = safeCall { reminderService.updateReminder(id, input) }
    suspend fun deleteReminder(id: String): RepoResult<Unit> = safeCall { reminderService.deleteReminder(id) }
}
