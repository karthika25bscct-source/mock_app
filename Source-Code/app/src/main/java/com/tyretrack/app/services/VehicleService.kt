package com.tyretrack.app.services

import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Order
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class SupabaseVehicle(
    val id: String,
    @SerialName("owner_id") val ownerId: String,
    val name: String,
    val registration: String? = null,
    val model: String? = null,
    @SerialName("vehicle_type") val vehicleType: String? = null,
    @SerialName("manufacturing_year") val manufacturingYear: Int? = null,
    @SerialName("recommended_pressure") val recommendedPressure: Double? = null,
    @SerialName("recommended_pressure_unit") val recommendedPressureUnit: String = "PSI",
    @SerialName("rotation_interval_days") val rotationIntervalDays: Int? = null,
    @SerialName("rotation_interval_mileage") val rotationIntervalMileage: Int? = null
)

@Serializable
private data class VehicleInsertPayload(
    @SerialName("owner_id") val ownerId: String,
    val name: String,
    val registration: String? = null,
    val model: String? = null,
    @SerialName("vehicle_type") val vehicleType: String? = null,
    @SerialName("manufacturing_year") val manufacturingYear: Int? = null,
    @SerialName("recommended_pressure") val recommendedPressure: Double? = null,
    @SerialName("recommended_pressure_unit") val recommendedPressureUnit: String = "PSI",
    @SerialName("rotation_interval_days") val rotationIntervalDays: Int? = null,
    @SerialName("rotation_interval_mileage") val rotationIntervalMileage: Int? = null
)

@Serializable
private data class VehicleUpdatePayload(
    val name: String,
    val registration: String? = null,
    val model: String? = null,
    @SerialName("vehicle_type") val vehicleType: String? = null,
    @SerialName("manufacturing_year") val manufacturingYear: Int? = null,
    @SerialName("recommended_pressure") val recommendedPressure: Double? = null,
    @SerialName("recommended_pressure_unit") val recommendedPressureUnit: String = "PSI",
    @SerialName("rotation_interval_days") val rotationIntervalDays: Int? = null,
    @SerialName("rotation_interval_mileage") val rotationIntervalMileage: Int? = null
)

data class VehicleInput(
    val name: String,
    val registration: String,
    val model: String,
    val vehicleType: String,
    val manufacturingYear: Int?,
    val recommendedPressure: Double? = null,
    val recommendedPressureUnit: String = "PSI",
    val rotationIntervalDays: Int? = null,
    val rotationIntervalMileage: Int? = null
)

interface VehicleService {
    suspend fun getVehicles(): List<SupabaseVehicle>
    suspend fun addVehicle(input: VehicleInput): SupabaseVehicle
    suspend fun updateVehicle(id: String, input: VehicleInput): SupabaseVehicle
    suspend fun deleteVehicle(id: String)
}

class SupabaseVehicleService(
    private val client: SupabaseClient?
) : VehicleService {

    private fun requireAuthenticatedClient(): Pair<SupabaseClient, String> {
        val supabase = client ?: throw IllegalStateException(
            "Supabase is not configured. Set SUPABASE_URL and SUPABASE_PUBLISHABLE_KEY."
        )
        val userId = supabase.auth.currentSessionOrNull()?.user?.id
            ?: throw IllegalStateException("Sign in with your Supabase account to manage vehicles.")
        return supabase to userId
    }

    override suspend fun getVehicles(): List<SupabaseVehicle> {
        val (supabase, _) = requireAuthenticatedClient()
        return supabase.from("vehicles")
            .select {
                order("created_at", Order.DESCENDING)
            }
            .decodeList<SupabaseVehicle>()
    }

    override suspend fun addVehicle(input: VehicleInput): SupabaseVehicle {
        val (supabase, userId) = requireAuthenticatedClient()
        val payload = VehicleInsertPayload(
            ownerId = userId,
            name = input.name.trim(),
            registration = input.registration.trim().ifBlank { null },
            model = input.model.trim().ifBlank { null },
            vehicleType = input.vehicleType.trim().ifBlank { null },
            manufacturingYear = input.manufacturingYear,
            recommendedPressure = input.recommendedPressure,
            recommendedPressureUnit = input.recommendedPressureUnit,
            rotationIntervalDays = input.rotationIntervalDays,
            rotationIntervalMileage = input.rotationIntervalMileage
        )
        return supabase.from("vehicles")
            .insert(payload) {
                select()
            }
            .decodeSingle<SupabaseVehicle>()
    }

    override suspend fun updateVehicle(id: String, input: VehicleInput): SupabaseVehicle {
        val (supabase, _) = requireAuthenticatedClient()
        val payload = VehicleUpdatePayload(
            name = input.name.trim(),
            registration = input.registration.trim().ifBlank { null },
            model = input.model.trim().ifBlank { null },
            vehicleType = input.vehicleType.trim().ifBlank { null },
            manufacturingYear = input.manufacturingYear,
            recommendedPressure = input.recommendedPressure,
            recommendedPressureUnit = input.recommendedPressureUnit,
            rotationIntervalDays = input.rotationIntervalDays,
            rotationIntervalMileage = input.rotationIntervalMileage
        )
        return supabase.from("vehicles")
            .update(payload) {
                filter { eq("id", id) }
                select()
            }
            .decodeSingle<SupabaseVehicle>()
    }

    override suspend fun deleteVehicle(id: String) {
        val (supabase, _) = requireAuthenticatedClient()
        supabase.from("vehicles")
            .delete {
                filter { eq("id", id) }
            }
    }
}
