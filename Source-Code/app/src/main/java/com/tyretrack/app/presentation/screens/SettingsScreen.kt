package com.tyretrack.app.presentation.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.tyretrack.app.components.ScreenTitle
import com.tyretrack.app.services.AuthService
import com.tyretrack.app.services.ProfileStore
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(
    supabaseConfigured: Boolean,
    authService: AuthService,
    profileStore: ProfileStore,
    onLoggedOut: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var isLoggingOut by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        ScreenTitle("Settings")
        Text("TyreTrack stores vehicles, tyres, pressure logs, and rotation records in Supabase.")
        Text("Recommended pressure values are configured per vehicle by the user.")
        Text(
            if (supabaseConfigured) {
                "Supabase client configured with Row-Level Security (RLS) enabled."
            } else {
                "Supabase is not configured. Add URL and publishable/anon key to local configuration."
            },
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(Modifier.height(12.dp))

        Button(
            onClick = {
                scope.launch {
                    isLoggingOut = true
                    runCatching { authService.logout() }
                    profileStore.clear()
                    isLoggingOut = false
                    onLoggedOut()
                }
            },
            enabled = !isLoggingOut,
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.error
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(if (isLoggingOut) "Signing out…" else "Sign out")
        }
    }
}
