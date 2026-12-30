package com.tyretrack.app

import com.tyretrack.app.repositories.RepoResult
import com.tyretrack.app.repositories.SupabaseRepository
import com.tyretrack.app.services.MaintenanceReminderInput
import com.tyretrack.app.services.PressureLogInput
import com.tyretrack.app.services.RotationRecordInput
import com.tyretrack.app.services.SupabaseDashboardService
import com.tyretrack.app.services.SupabaseMaintenanceReminderService
import com.tyretrack.app.services.SupabasePressureService
import com.tyretrack.app.services.SupabaseRotationService
import com.tyretrack.app.services.SupabaseTyreService
import com.tyretrack.app.services.SupabaseVehicleService
import com.tyretrack.app.services.TyreInput
import com.tyretrack.app.services.VehicleInput
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
import org.junit.Test

class UnauthorizedAccessTest {

    private val repository = SupabaseRepository(
        vehicleService = SupabaseVehicleService(null),
        tyreService = SupabaseTyreService(null),
        pressureService = SupabasePressureService(null),
        rotationService = SupabaseRotationService(null),
        reminderService = SupabaseMaintenanceReminderService(null)
    )

    @Test
    fun `unauthenticated vehicle operations return error`() = runBlocking {
        assertTrue(repository.getVehicles() is RepoResult.Error)
        assertTrue(
            repository.addVehicle(
                VehicleInput("Car", "ABC-123", "Civic", "Sedan", 2022)
            ) is RepoResult.Error
        )
        assertTrue(
            repository.updateVehicle(
                "vehicle-1",
                VehicleInput("Car", "ABC-123", "Civic", "Sedan", 2022)
            ) is RepoResult.Error
        )
        assertTrue(repository.deleteVehicle("vehicle-1") is RepoResult.Error)
    }

    @Test
    fun `unauthenticated tyre operations return error`() = runBlocking {
        assertTrue(repository.getTyres() is RepoResult.Error)
        assertTrue(
            repository.addTyre(
                TyreInput("v1", "Front Left", "Michelin", "Pilot", "2024-01-01", "", "")
            ) is RepoResult.Error
        )
        assertTrue(
            repository.updateTyre(
                "t1",
                TyreInput("v1", "Front Left", "Michelin", "Pilot", "2024-01-01", "", "")
            ) is RepoResult.Error
        )
        assertTrue(repository.deleteTyre("t1") is RepoResult.Error)
    }

    @Test
    fun `unauthenticated pressure, rotation, reminder, and dashboard operations return error`() = runBlocking {
        assertTrue(repository.getPressureLogs() is RepoResult.Error)
        assertTrue(
            repository.addPressureLogs(
                listOf(PressureLogInput("v1", "t1", 32.0, "PSI", "2026-12-30T10:00:00Z"))
            ) is RepoResult.Error
        )
        assertTrue(repository.getRotationRecords() is RepoResult.Error)
        assertTrue(
            repository.addRotationRecord(
                RotationRecordInput("v1", "t1", "Front Left", "Rear Left", "2026-12-30T00:00:00Z", 10000, "Front-to-Rear", "")
            ) is RepoResult.Error
        )
        assertTrue(repository.getReminders() is RepoResult.Error)
        assertTrue(
            repository.addReminder(
                MaintenanceReminderInput("v1", null, "rotation", "2026-12-30T00:00:00Z")
            ) is RepoResult.Error
        )

        val dashboardResult = runCatching { SupabaseDashboardService(null).fetchDashboardData() }
        assertTrue(dashboardResult.isFailure)
    }
}
