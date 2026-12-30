package com.tyretrack.app.services

import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.auth.status.SessionStatus
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put

data class RegistrationResult(
    val userId: String?,
    val requiresEmailConfirmation: Boolean
)

data class LoginResult(
    val userId: String,
    val email: String,
    val fullName: String?
)

interface AuthService {
    suspend fun register(fullName: String, email: String, password: String): RegistrationResult
    suspend fun login(email: String, password: String): LoginResult
    suspend fun sendPasswordResetEmail(email: String)
    suspend fun logout()
    fun isAuthenticated(): Boolean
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

    override suspend fun login(email: String, password: String): LoginResult {
        val supabase = client ?: throw IllegalStateException(
            "Supabase is not configured. Set SUPABASE_URL and SUPABASE_PUBLISHABLE_KEY."
        )
        supabase.auth.signInWith(Email) {
            this.email = email
            this.password = password
        }
        val session = (supabase.auth.sessionStatus.value as? SessionStatus.Authenticated)?.session
            ?: throw IllegalStateException("Authentication session was not created.")
        val user = session.user ?: throw IllegalStateException("Authenticated user was not returned.")
        return LoginResult(
            userId = user.id,
            email = user.email ?: email,
            fullName = user.userMetadata?.get("full_name")
                ?.jsonPrimitive?.contentOrNull
        )
    }

    override suspend fun sendPasswordResetEmail(email: String) {
        val supabase = client ?: throw IllegalStateException(
            "Supabase is not configured. Set SUPABASE_URL and SUPABASE_PUBLISHABLE_KEY."
        )
        supabase.auth.resetPasswordForEmail(email)
    }

    override suspend fun logout() {
        client?.auth?.signOut()
    }

    override fun isAuthenticated(): Boolean =
        client?.auth?.currentSessionOrNull() != null
}
