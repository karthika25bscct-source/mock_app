package com.tyretrack.app.services

import com.tyretrack.app.BuildConfig
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.postgrest.Postgrest

class SupabaseService(
    url: String = BuildConfig.SUPABASE_URL,
    publishableKey: String = BuildConfig.SUPABASE_PUBLISHABLE_KEY
) {
    val isConfigured = url.isNotBlank() && publishableKey.isNotBlank()

    val client: SupabaseClient? = if (isConfigured) {
        createSupabaseClient(
            supabaseUrl = url.trim(),
            supabaseKey = publishableKey.trim()
        ) {
            install(Auth)
            install(Postgrest)
        }
    } else {
        null
    }

    fun requireClient(): SupabaseClient =
        client ?: throw IllegalStateException(
            "Supabase is not configured. Set SUPABASE_URL and SUPABASE_PUBLISHABLE_KEY."
        )
}
