package com.tyretrack.app.services

import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Order
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class SupabaseTyre(
    val id: String,
    @SerialName("vehicle_id") val vehicleId: String,
    val position: String,
    val brand: String? = null,
    val model: String? = null,
    @SerialName("install_date") val installDate: String? = null,
    @SerialName("replacement_date") val replacementDate: String? = null,
    @SerialName("replacement_info") val replacementInfo: String? = null,
    val status: String = "active"
)

@Serializable
private data class TyreInsertPayload(
    @SerialName("vehicle_id") val vehicleId: String,
    val position: String,
    val brand: String? = null,
    val model: String? = null,
    @SerialName("install_date") val installDate: String? = null,
    @SerialName("replacement_date") val replacementDate: String? = null,
    @SerialName("replacement_info") val replacementInfo: String? = null,
    val status: String = "active"
)

@Serializable
private data class TyreUpdatePayload(
    val position: String,
    val brand: String? = null,
    val model: String? = null,
    @SerialName("install_date") val installDate: String? = null,
    @SerialName("replacement_date") val replacementDate: String? = null,
    @SerialName("replacement_info") val replacementInfo: String? = null,
    val status: String = "active"
)

data class TyreInput(
    val vehicleId: String,
    val position: String,
    val brand: String,
    val model: String,
    val installDate: String,
    val replacementDate: String = "",
    val replacementInfo: String,
    val status: String = "active"
)

interface TyreService {
    suspend fun getTyres(): List<SupabaseTyre>
    suspend fun addTyre(input: TyreInput): SupabaseTyre
    suspend fun updateTyre(id: String, input: TyreInput): SupabaseTyre
    suspend fun deleteTyre(id: String)
}

class SupabaseTyreService(
    private val client: SupabaseClient?
) : TyreService {

    private fun requireAuthenticatedClient(): SupabaseClient {
        val supabase = client ?: throw IllegalStateException(
            "Supabase is not configured. Set SUPABASE_URL and SUPABASE_PUBLISHABLE_KEY."
        )
        supabase.auth.currentSessionOrNull()
            ?: throw IllegalStateException("Sign in with your Supabase account to manage tyres.")
        return supabase
    }

    override suspend fun getTyres(): List<SupabaseTyre> {
        val supabase = requireAuthenticatedClient()
        return supabase.from("tyres")
            .select {
                order("created_at", Order.DESCENDING)
            }
            .decodeList<SupabaseTyre>()
    }

    override suspend fun addTyre(input: TyreInput): SupabaseTyre {
        val supabase = requireAuthenticatedClient()
        val payload = TyreInsertPayload(
            vehicleId = input.vehicleId,
            position = input.position,
            brand = input.brand.trim().ifBlank { null },
            model = input.model.trim().ifBlank { null },
            installDate = input.installDate.trim().ifBlank { null },
            replacementDate = input.replacementDate.trim().ifBlank { null },
            replacementInfo = input.replacementInfo.trim().ifBlank { null },
            status = input.status
        )
        return supabase.from("tyres")
            .insert(payload) {
                select()
            }
            .decodeSingle<SupabaseTyre>()
    }

    override suspend fun updateTyre(id: String, input: TyreInput): SupabaseTyre {
        val supabase = requireAuthenticatedClient()
        val payload = TyreUpdatePayload(
            position = input.position,
            brand = input.brand.trim().ifBlank { null },
            model = input.model.trim().ifBlank { null },
            installDate = input.installDate.trim().ifBlank { null },
            replacementDate = input.replacementDate.trim().ifBlank { null },
            replacementInfo = input.replacementInfo.trim().ifBlank { null },
            status = input.status
        )
        return supabase.from("tyres")
            .update(payload) {
                filter { eq("id", id) }
                select()
            }
            .decodeSingle<SupabaseTyre>()
    }

    override suspend fun deleteTyre(id: String) {
        val supabase = requireAuthenticatedClient()
        supabase.from("tyres")
            .delete {
                filter { eq("id", id) }
            }
    }
}
