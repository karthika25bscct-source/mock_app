package com.tyretrack.app.services

import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Order
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.time.Instant

@Serializable
data class RemoteVehicle(
    val id: String,
    val name: String,
    val registration: String? = null,
    val make: String? = null,
    val model: String? = null
)

@Serializable
data class RemoteTyre(
    val id: String,
    @SerialName("vehicle_id") val vehicleId: String,
    val position: String,
    val brand: String? = null,
    @SerialName("install_date") val installDate: String? = null,
    val status: String = "active"
)

@Serializable
data class RemotePressureLog(
    val id: String,
    @SerialName("tyre_id") val tyreId: String,
    @SerialName("vehicle_id") val vehicleId: String,
    val pressure: Double,
    val unit: String = "PSI",
    @SerialName("logged_at") val loggedAt: String,
    val notes: String? = null
)

@Serializable
data class RemoteMaintenanceReminder(
    val id: String,
    @SerialName("vehicle_id") val vehicleId: String,
    @SerialName("tyre_id") val tyreId: String? = null,
    @SerialName("reminder_type") val reminderType: String,
    @SerialName("due_at") val dueAt: String,
    val status: String = "pending",
    val notes: String? = null
)

data class PressureReadingItem(
    val id: String,
    val vehicleName: String,
    val tyrePosition: String,
    val pressure: Double,
    val unit: String,
    val loggedAt: String
)

data class MaintenanceStatusSummary(
    val pendingCount: Int,
    val overdueCount: Int,
    val snoozedCount: Int,
    val completedCount: Int
)

data class UpcomingRotationItem(
    val id: String,
    val vehicleName: String,
    val dueAt: String,
    val status: String,
    val notes: String?
)

enum class AlertSeverity {
    HIGH,
    MEDIUM
}

data class DashboardAlert(
    val id: String,
    val title: String,
    val subtitle: String,
    val severity: AlertSeverity
)

data class DashboardData(
    val totalVehicles: Int,
    val registeredTyres: Int,
    val latestPressureReadings: List<PressureReadingItem>,
    val maintenanceStatus: MaintenanceStatusSummary,
    val upcomingRotations: List<UpcomingRotationItem>,
    val recentAlerts: List<DashboardAlert>
)

interface DashboardService {
    suspend fun fetchDashboardData(): DashboardData
}

class SupabaseDashboardService(
    private val client: SupabaseClient?
) : DashboardService {

    override suspend fun fetchDashboardData(): DashboardData {
        val supabase = client ?: throw IllegalStateException(
            "Supabase is not configured. Set SUPABASE_URL and SUPABASE_PUBLISHABLE_KEY."
        )
        supabase.auth.currentSessionOrNull()
            ?: throw IllegalStateException("Sign in with your Supabase account to load live dashboard data.")

        val vehicles = supabase.from("vehicles")
            .select()
            .decodeList<RemoteVehicle>()

        val tyres = supabase.from("tyres")
            .select()
            .decodeList<RemoteTyre>()

        val pressureLogs = supabase.from("pressure_logs")
            .select {
                order("logged_at", Order.DESCENDING)
                limit(10)
            }
            .decodeList<RemotePressureLog>()

        val reminders = supabase.from("maintenance_reminders")
            .select {
                order("due_at", Order.ASCENDING)
            }
            .decodeList<RemoteMaintenanceReminder>()

        val vehicleById = vehicles.associateBy { it.id }
        val tyreById = tyres.associateBy { it.id }
        val now = Instant.now()

        val latestReadings = pressureLogs.take(5).map { log ->
            PressureReadingItem(
                id = log.id,
                vehicleName = vehicleById[log.vehicleId]?.name ?: "Vehicle",
                tyrePosition = tyreById[log.tyreId]?.position ?: "Tyre",
                pressure = log.pressure,
                unit = log.unit,
                loggedAt = log.loggedAt.take(10)
            )
        }

        val pendingReminders = reminders.filter { it.status == "pending" }
        val overdueReminders = pendingReminders.filter { reminder ->
            runCatching { Instant.parse(reminder.dueAt).isBefore(now) }.getOrDefault(false)
        }

        val maintenanceStatus = MaintenanceStatusSummary(
            pendingCount = pendingReminders.size,
            overdueCount = overdueReminders.size,
            snoozedCount = reminders.count { it.status == "snoozed" },
            completedCount = reminders.count { it.status == "completed" }
        )

        val upcomingRotations = reminders
            .filter { it.reminderType == "rotation" && (it.status == "pending" || it.status == "snoozed") }
            .take(5)
            .map { reminder ->
                UpcomingRotationItem(
                    id = reminder.id,
                    vehicleName = vehicleById[reminder.vehicleId]?.name ?: "Vehicle",
                    dueAt = reminder.dueAt.take(10),
                    status = reminder.status,
                    notes = reminder.notes
                )
            }

        val alerts = buildList {
            overdueReminders.take(3).forEach { reminder ->
                val vehicleName = vehicleById[reminder.vehicleId]?.name ?: "Vehicle"
                val typeLabel = reminder.reminderType.replace('_', ' ')
                    .replaceFirstChar { it.uppercase() }
                add(
                    DashboardAlert(
                        id = "overdue-${reminder.id}",
                        title = "Overdue: $typeLabel",
                        subtitle = "$vehicleName • Due ${reminder.dueAt.take(10)}",
                        severity = AlertSeverity.HIGH
                    )
                )
            }

            pressureLogs.forEach { log ->
                val isAbnormal = (log.unit == "PSI" && (log.pressure < 28.0 || log.pressure > 45.0)) ||
                    (log.unit == "BAR" && (log.pressure < 1.9 || log.pressure > 3.1))
                if (isAbnormal && size < 6) {
                    val vehicleName = vehicleById[log.vehicleId]?.name ?: "Vehicle"
                    val position = tyreById[log.tyreId]?.position ?: "Tyre"
                    add(
                        DashboardAlert(
                            id = "pressure-${log.id}",
                            title = "Pressure alert: ${log.pressure} ${log.unit}",
                            subtitle = "$vehicleName ($position) • ${log.loggedAt.take(10)}",
                            severity = AlertSeverity.MEDIUM
                        )
                    )
                }
            }
        }

        return DashboardData(
            totalVehicles = vehicles.size,
            registeredTyres = tyres.count { it.status != "removed" },
            latestPressureReadings = latestReadings,
            maintenanceStatus = maintenanceStatus,
            upcomingRotations = upcomingRotations,
            recentAlerts = alerts
        )
    }
}
