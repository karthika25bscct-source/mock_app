package com.tyretrack.app.services

import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Order
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
private data class MaintenanceReminderInsertPayload(
    @SerialName("vehicle_id") val vehicleId: String,
    @SerialName("tyre_id") val tyreId: String? = null,
    @SerialName("reminder_type") val reminderType: String,
    @SerialName("due_at") val dueAt: String,
    @SerialName("snoozed_until") val snoozedUntil: String? = null,
    val status: String = "pending",
    @SerialName("completed_at") val completedAt: String? = null,
    val notes: String? = null
)

data class MaintenanceReminderInput(
    val vehicleId: String,
    val tyreId: String? = null,
    val reminderType: String,
    val dueAtIso: String,
    val snoozedUntilIso: String? = null,
    val status: String = "pending",
    val completedAtIso: String? = null,
    val notes: String? = null
)

interface MaintenanceReminderService {
    suspend fun getReminders(): List<RemoteMaintenanceReminder>
    suspend fun addReminder(input: MaintenanceReminderInput): RemoteMaintenanceReminder
    suspend fun updateReminder(id: String, input: MaintenanceReminderInput): RemoteMaintenanceReminder
    suspend fun deleteReminder(id: String)
}

class SupabaseMaintenanceReminderService(
    private val client: SupabaseClient?
) : MaintenanceReminderService {

    private fun requireAuthenticatedClient(): SupabaseClient {
        val supabase = client ?: throw IllegalStateException(
            "Supabase is not configured. Set SUPABASE_URL and SUPABASE_PUBLISHABLE_KEY."
        )
        supabase.auth.currentSessionOrNull()
            ?: throw IllegalStateException("Sign in with your Supabase account to manage reminders.")
        return supabase
    }

    override suspend fun getReminders(): List<RemoteMaintenanceReminder> {
        val supabase = requireAuthenticatedClient()
        return supabase.from("maintenance_reminders")
            .select {
                order("due_at", Order.ASCENDING)
            }
            .decodeList<RemoteMaintenanceReminder>()
    }

    override suspend fun addReminder(input: MaintenanceReminderInput): RemoteMaintenanceReminder {
        val supabase = requireAuthenticatedClient()
        val payload = MaintenanceReminderInsertPayload(
            vehicleId = input.vehicleId,
            tyreId = input.tyreId,
            reminderType = input.reminderType,
            dueAt = input.dueAtIso,
            snoozedUntil = input.snoozedUntilIso,
            status = input.status,
            completedAt = input.completedAtIso,
            notes = input.notes?.trim()?.ifBlank { null }
        )
        return supabase.from("maintenance_reminders")
            .insert(payload) {
                select()
            }
            .decodeSingle<RemoteMaintenanceReminder>()
    }

    override suspend fun updateReminder(
        id: String,
        input: MaintenanceReminderInput
    ): RemoteMaintenanceReminder {
        val supabase = requireAuthenticatedClient()
        val payload = MaintenanceReminderInsertPayload(
            vehicleId = input.vehicleId,
            tyreId = input.tyreId,
            reminderType = input.reminderType,
            dueAt = input.dueAtIso,
            snoozedUntil = input.snoozedUntilIso,
            status = input.status,
            completedAt = input.completedAtIso,
            notes = input.notes?.trim()?.ifBlank { null }
        )
        return supabase.from("maintenance_reminders")
            .update(payload) {
                filter { eq("id", id) }
                select()
            }
            .decodeSingle<RemoteMaintenanceReminder>()
    }

    override suspend fun deleteReminder(id: String) {
        val supabase = requireAuthenticatedClient()
        supabase.from("maintenance_reminders")
            .delete {
                filter { eq("id", id) }
            }
    }
}
