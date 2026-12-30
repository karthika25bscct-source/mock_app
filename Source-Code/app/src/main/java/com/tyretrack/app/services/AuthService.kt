package com.tyretrack.app.services

import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.auth.status.SessionStatus
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

data class RegistrationResult(
    val userId: String?,
    val requiresEmailConfirmation: Boolean
)

interface AuthService {
    suspend fun register(fullName: String, email: String, password: String): RegistrationResult
}

class SupabaseAuthService(
    private val client: SupabaseClient?
) : AuthService {
    override suspend fun register(fullName: String, email: String, password: String): RegistrationResult {
        val supabase = client ?: throw IllegalStateException(
            "Supabase is not configured. Set SUPABASE_URL and SUPABASE_PUBLISHABLE_KEY."
        )
        val user = supabase.auth.signUpWith(Email) {
            this.email = email
            this.password = password
            data = buildJsonObject {
                put("full_name", fullName)
            }
        }
        val session = (supabase.auth.sessionStatus.value as? SessionStatus.Authenticated)?.session
        return RegistrationResult(
            userId = user?.id ?: session?.user?.id,
            requiresEmailConfirmation = user != null && session == null
        )
    }
}
