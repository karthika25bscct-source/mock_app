package com.tyretrack.app.presentation.screens

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import com.tyretrack.app.components.ScreenTitle

@Composable
fun SettingsScreen(supabaseConfigured: Boolean) {
    ScreenTitle("Settings")
    Text("TyreTrack stores vehicles, tyres and maintenance records locally on this device.")
    Text("Pressure values are entered by the user. TyreTrack does not invent recommended PSI values.")
    Text(
        if (supabaseConfigured) {
            "Supabase client configured with the publishable/anon key."
        } else {
            "Supabase is not configured. Add URL and publishable/anon key to local configuration."
        }
    )
}
