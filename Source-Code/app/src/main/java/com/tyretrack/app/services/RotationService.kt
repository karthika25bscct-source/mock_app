package com.tyretrack.app.services

import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Order
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class SupabaseRotationRecord(
    val id: String,
    @SerialName("tyre_id") val tyreId: String,
    @SerialName("vehicle_id") val vehicleId: String,
    @SerialName("from_position") val fromPosition: String,
    @SerialName("to_position") val toPosition: String,
    @SerialName("performed_at") val performedAt: String,
    val mileage: Int? = null,
    @SerialName("rotation_pattern") val rotationPattern: String? = null,
    val notes: String? = null
)

@Serializable
private data class RotationInsertPayload(
    @SerialName("tyre_id") val tyreId: String,
    @SerialName("vehicle_id") val vehicleId: String,
    @SerialName("from_position") val fromPosition: String,
    @SerialName("to_position") val toPosition: String,
    @SerialName("performed_at") val performedAt: String,
    val mileage: Int? = null,
    @SerialName("rotation_pattern") val rotationPattern: String? = null,
    val notes: String? = null
)

data class RotationRecordInput(
    val vehicleId: String,
    val tyreId: String,
    val fromPosition: String,
    val toPosition: String,
    val performedAtIso: String,
    val mileage: Int? = null,
    val rotationPattern: String,
    val notes: String
)

interface RotationService {
    suspend fun getRotationRecords(): List<SupabaseRotationRecord>
    suspend fun addRotationRecord(input: RotationRecordInput): SupabaseRotationRecord
    suspend fun updateRotationRecord(id: String, input: RotationRecordInput): SupabaseRotationRecord
    suspend fun deleteRotationRecord(id: String)
}

class SupabaseRotationService(
    private val client: SupabaseClient?
) : RotationService {

    private fun requireAuthenticatedClient(): SupabaseClient {
        val supabase = client ?: throw IllegalStateException(
            "Supabase is not configured. Set SUPABASE_URL and SUPABASE_PUBLISHABLE_KEY."
        )
        supabase.auth.currentSessionOrNull()
            ?: throw IllegalStateException("Sign in with your Supabase account to manage rotation records.")
        return supabase
    }

    override suspend fun getRotationRecords(): List<SupabaseRotationRecord> {
        val supabase = requireAuthenticatedClient()
        return supabase.from("rotation_records")
            .select {
                order("performed_at", Order.DESCENDING)
            }
            .decodeList<SupabaseRotationRecord>()
    }

    override suspend fun addRotationRecord(input: RotationRecordInput): SupabaseRotationRecord {
        val supabase = requireAuthenticatedClient()
        val payload = RotationInsertPayload(
            tyreId = input.tyreId,
            vehicleId = input.vehicleId,
            fromPosition = input.fromPosition,
            toPosition = input.toPosition,
            performedAt = input.performedAtIso,
            mileage = input.mileage,
            rotationPattern = input.rotationPattern.trim().ifBlank { null },
            notes = input.notes.trim().ifBlank { null }
        )
        return supabase.from("rotation_records")
            .insert(payload) {
                select()
            }
            .decodeSingle<SupabaseRotationRecord>()
    }

    override suspend fun updateRotationRecord(
        id: String,
        input: RotationRecordInput
    ): SupabaseRotationRecord {
        val supabase = requireAuthenticatedClient()
        val payload = RotationInsertPayload(
            tyreId = input.tyreId,
            vehicleId = input.vehicleId,
            fromPosition = input.fromPosition,
            toPosition = input.toPosition,
            performedAt = input.performedAtIso,
            mileage = input.mileage,
            rotationPattern = input.rotationPattern.trim().ifBlank { null },
            notes = input.notes.trim().ifBlank { null }
        )
        return supabase.from("rotation_records")
            .update(payload) {
                filter { eq("id", id) }
                select()
            }
            .decodeSingle<SupabaseRotationRecord>()
    }

    override suspend fun deleteRotationRecord(id: String) {
        val supabase = requireAuthenticatedClient()
        supabase.from("rotation_records")
            .delete {
                filter { eq("id", id) }
            }
    }
}
