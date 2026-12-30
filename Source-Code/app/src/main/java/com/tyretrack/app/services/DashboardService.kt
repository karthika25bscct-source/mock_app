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
    val status: String = "active",
    @SerialName("replacement_date") val replacementDate: String? = null,
    @SerialName("replacement_info") val replacementInfo: String? = null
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

enum class AlertSeverity(val label: String) {
    HIGH("High"),
    MEDIUM("Medium"),
    LOW("Low")
}

data class DashboardAlert(
    val id: String,
    val title: String,
    val subtitle: String,
    val severity: AlertSeverity,
    val maintenanceStatus: String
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
            // 1. Overdue pressure checks & maintenance reminders
            overdueReminders.forEach { reminder ->
                val vehicleName = vehicleById[reminder.vehicleId]?.name ?: "Vehicle"
                val typeLabel = when (reminder.reminderType) {
                    "pressure_check" -> "Overdue Pressure Check"
                    "rotation" -> "Overdue Tyre Rotation"
                    "tyre_replacement" -> "Overdue Tyre Replacement"
                    else -> "Overdue: ${reminder.reminderType.replace('_', ' ')}"
                }
                add(
                    DashboardAlert(
                        id = "overdue-${reminder.id}",
                        title = typeLabel,
                        subtitle = "$vehicleName • Due ${reminder.dueAt.take(10)}",
                        severity = AlertSeverity.HIGH,
                        maintenanceStatus = "Overdue"
                    )
                )
            }

            // 2. Upcoming tyre rotations & tyre replacement reminders
            reminders
                .filter {
                    (it.reminderType == "rotation" || it.reminderType == "tyre_replacement") &&
                        (it.status == "pending" || it.status == "snoozed") &&
                        overdueReminders.none { ov -> ov.id == it.id }
                }
                .take(4)
                .forEach { reminder ->
                    val vehicleName = vehicleById[reminder.vehicleId]?.name ?: "Vehicle"
                    val title = if (reminder.reminderType == "rotation") {
                        "Upcoming Tyre Rotation"
                    } else {
                        "Upcoming Tyre Replacement"
                    }
                    add(
                        DashboardAlert(
                            id = "upcoming-${reminder.id}",
                            title = title,
                            subtitle = "$vehicleName • Due ${reminder.dueAt.take(10)}",
                            severity = AlertSeverity.MEDIUM,
                            maintenanceStatus = if (reminder.status == "snoozed") "Snoozed" else "Upcoming"
                        )
                    )
                }

            // 3. Tyre replacement records from tyres table
            val todayStr = java.time.LocalDate.now().toString()
            tyres.filter { it.status != "removed" && (!it.replacementDate.isNullOrBlank() || !it.replacementInfo.isNullOrBlank()) }
                .take(4)
                .forEach { tyre ->
                    val vehicleName = vehicleById[tyre.vehicleId]?.name ?: "Vehicle"
                    val isOverdueReplace = tyre.replacementDate?.let { it < todayStr } == true
                    val detail = tyre.replacementDate?.let { "Target $it" } ?: tyre.replacementInfo.orEmpty()
                    add(
                        DashboardAlert(
                            id = "replace-${tyre.id}",
                            title = "Tyre Replacement: ${tyre.position}",
                            subtitle = "$vehicleName • $detail",
                            severity = if (isOverdueReplace) AlertSeverity.HIGH else AlertSeverity.LOW,
                            maintenanceStatus = if (isOverdueReplace) "Overdue" else "Scheduled"
                        )
                    )
                }

            // 4. Abnormal pressure readings
            pressureLogs.forEach { log ->
                val isAbnormal = (log.unit == "PSI" && (log.pressure < 28.0 || log.pressure > 45.0)) ||
                    (log.unit == "BAR" && (log.pressure < 1.9 || log.pressure > 3.1))
                if (isAbnormal) {
                    val vehicleName = vehicleById[log.vehicleId]?.name ?: "Vehicle"
                    val position = tyreById[log.tyreId]?.position ?: "Tyre"
                    add(
                        DashboardAlert(
                            id = "pressure-${log.id}",
                            title = "Pressure Alert: ${log.pressure} ${log.unit}",
                            subtitle = "$vehicleName ($position) • ${log.loggedAt.take(10)}",
                            severity = AlertSeverity.MEDIUM,
                            maintenanceStatus = "Attention"
                        )
                    )
                }
            }
        }.sortedBy { it.severity.ordinal }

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
