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
import com.tyretrack.app.navigation.TyreTrackNavigation

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val repository = (application as TyreTrackApplication).repository
        val supabaseService = (application as TyreTrackApplication).supabaseService
        setContent {
            TyreTrackTheme {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    TyreTrackNavigation(repository, supabaseService.isConfigured)
                }
            }
        }
    }
}
