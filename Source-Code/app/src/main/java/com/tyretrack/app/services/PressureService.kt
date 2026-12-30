package com.tyretrack.app.services

import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Order
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class SupabasePressureLog(
    val id: String,
    @SerialName("tyre_id") val tyreId: String,
    @SerialName("vehicle_id") val vehicleId: String,
    val pressure: Double,
    val unit: String = "PSI",
    @SerialName("logged_at") val loggedAt: String,
    val notes: String? = null
)

@Serializable
private data class PressureLogInsertPayload(
    @SerialName("tyre_id") val tyreId: String,
    @SerialName("vehicle_id") val vehicleId: String,
    val pressure: Double,
    val unit: String,
    @SerialName("logged_at") val loggedAt: String,
    val notes: String? = null
)

data class PressureLogInput(
    val vehicleId: String,
    val tyreId: String,
    val pressure: Double,
    val unit: String,
    val loggedAtIso: String,
    val notes: String? = null
)

interface PressureService {
    suspend fun getRecentLogs(limit: Int = 20): List<SupabasePressureLog>
    suspend fun savePressureLogs(inputs: List<PressureLogInput>): List<SupabasePressureLog>
    suspend fun updatePressureLog(id: String, input: PressureLogInput): SupabasePressureLog
    suspend fun deletePressureLog(id: String)
}

class SupabasePressureService(
    private val client: SupabaseClient?
) : PressureService {

    private fun requireAuthenticatedClient(): SupabaseClient {
        val supabase = client ?: throw IllegalStateException(
            "Supabase is not configured. Set SUPABASE_URL and SUPABASE_PUBLISHABLE_KEY."
        )
        supabase.auth.currentSessionOrNull()
            ?: throw IllegalStateException("Sign in with your Supabase account to record pressure.")
        return supabase
    }

    override suspend fun getRecentLogs(limit: Int): List<SupabasePressureLog> {
        val supabase = requireAuthenticatedClient()
        return supabase.from("pressure_logs")
            .select {
                order("logged_at", Order.DESCENDING)
                limit(limit.toLong())
            }
            .decodeList<SupabasePressureLog>()
    }

    override suspend fun savePressureLogs(inputs: List<PressureLogInput>): List<SupabasePressureLog> {
        val supabase = requireAuthenticatedClient()
        val payloads = inputs.map {
            PressureLogInsertPayload(
                tyreId = it.tyreId,
                vehicleId = it.vehicleId,
                pressure = it.pressure,
                unit = it.unit,
                loggedAt = it.loggedAtIso,
                notes = it.notes?.trim()?.ifBlank { null }
            )
        }
        return supabase.from("pressure_logs")
            .insert(payloads) {
                select()
            }
            .decodeList<SupabasePressureLog>()
    }

    override suspend fun updatePressureLog(id: String, input: PressureLogInput): SupabasePressureLog {
        val supabase = requireAuthenticatedClient()
        val payload = PressureLogInsertPayload(
            tyreId = input.tyreId,
            vehicleId = input.vehicleId,
            pressure = input.pressure,
            unit = input.unit,
            loggedAt = input.loggedAtIso,
            notes = input.notes?.trim()?.ifBlank { null }
        )
        return supabase.from("pressure_logs")
            .update(payload) {
                filter { eq("id", id) }
                select()
            }
            .decodeSingle<SupabasePressureLog>()
    }

    override suspend fun deletePressureLog(id: String) {
        val supabase = requireAuthenticatedClient()
        supabase.from("pressure_logs")
            .delete {
                filter { eq("id", id) }
            }
    }
}
