package com.tyretrack.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import com.tyretrack.app.presentation.theme.TyreTrackTheme
import com.tyretrack.app.navigation.AppRoot
import com.tyretrack.app.services.ProfileStore
import com.tyretrack.app.services.SupabaseAuthService
import com.tyretrack.app.services.SupabaseDashboardService
import com.tyretrack.app.services.SupabasePressureService
import com.tyretrack.app.services.SupabaseRotationService
import com.tyretrack.app.services.SupabaseTyreService
import com.tyretrack.app.services.SupabaseVehicleService

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val repository = (application as TyreTrackApplication).repository
        val supabaseService = (application as TyreTrackApplication).supabaseService
        setContent {
            TyreTrackTheme {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    AppRoot(
                        repository,
                        supabaseService.isConfigured,
                        SupabaseAuthService(supabaseService.client),
                        ProfileStore(applicationContext),
                        SupabaseDashboardService(supabaseService.client),
                        SupabaseVehicleService(supabaseService.client),
                        SupabaseTyreService(supabaseService.client),
                        SupabasePressureService(supabaseService.client),
                        SupabaseRotationService(supabaseService.client)
                    )
                }
            }
        }
    }
}
