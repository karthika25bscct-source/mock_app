package com.tyretrack.app.navigation

import android.content.Context
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.tyretrack.app.presentation.screens.OnboardingScreen
import com.tyretrack.app.presentation.screens.LoginScreen
import com.tyretrack.app.presentation.screens.RegistrationScreen
import com.tyretrack.app.presentation.screens.SplashScreen
import com.tyretrack.app.repositories.TyreTrackRepository
import com.tyretrack.app.services.AuthService
import com.tyretrack.app.services.DashboardService
import com.tyretrack.app.services.MaintenanceReminderService
import com.tyretrack.app.services.PressureService
import com.tyretrack.app.services.ProfileStore
import com.tyretrack.app.services.RotationService
import com.tyretrack.app.services.TyreService
import com.tyretrack.app.services.VehicleService

private const val ONBOARDING_COMPLETE = "onboarding_complete"
private const val REGISTRATION_COMPLETE = "registration_complete"

@Composable
fun AppRoot(
    repository: TyreTrackRepository,
    supabaseConfigured: Boolean,
    authService: AuthService,
    profileStore: ProfileStore,
    dashboardService: DashboardService,
    vehicleService: VehicleService,
    tyreService: TyreService,
    pressureService: PressureService,
    rotationService: RotationService,
    reminderService: MaintenanceReminderService
) {
    val context = LocalContext.current
    val preferences = remember { context.getSharedPreferences("tyretrack", Context.MODE_PRIVATE) }
    var stage by remember { mutableStateOf(AppStage.Splash) }

    AnimatedContent(
        targetState = stage,
        transitionSpec = {
            fadeIn(tween(450)) togetherWith fadeOut(tween(350))
        },
        label = "app-root"
    ) { current ->
        when (current) {
            AppStage.Splash -> SplashScreen {
                stage = if (!preferences.getBoolean(ONBOARDING_COMPLETE, false)) {
                    AppStage.Onboarding
                } else if (!preferences.getBoolean(REGISTRATION_COMPLETE, false)) {
                    AppStage.Registration
                } else if (supabaseConfigured && !authService.isAuthenticated()) {
                    AppStage.Login
                } else {
                    AppStage.Main
                }
            }
            AppStage.Onboarding -> OnboardingScreen {
                preferences.edit().putBoolean(ONBOARDING_COMPLETE, true).apply()
                stage = AppStage.Registration
            }
            AppStage.Registration -> RegistrationScreen(
                authService = authService,
                profileStore = profileStore,
                onComplete = {
                    preferences.edit().putBoolean(REGISTRATION_COMPLETE, true).apply()
                    stage = AppStage.Main
                },
                onContinueLocal = {
                    preferences.edit().putBoolean(REGISTRATION_COMPLETE, true).apply()
                    stage = AppStage.Main
                },
                onSignIn = {
                    stage = AppStage.Login
                }
            )
            AppStage.Login -> LoginScreen(
                authService = authService,
                profileStore = profileStore,
                onSignedIn = {
                    preferences.edit().putBoolean(REGISTRATION_COMPLETE, true).apply()
                    stage = AppStage.Main
                },
                onBackToRegistration = { stage = AppStage.Registration }
            )
            AppStage.Main -> TyreTrackNavigation(
                repository = repository,
                supabaseConfigured = supabaseConfigured,
                dashboardService = dashboardService,
                vehicleService = vehicleService,
                tyreService = tyreService,
                pressureService = pressureService,
                rotationService = rotationService,
                reminderService = reminderService,
                authService = authService,
                profileStore = profileStore,
                onLoggedOut = {
                    stage = AppStage.Login
                }
            )
        }
    }
}

private enum class AppStage {
    Splash,
    Onboarding,
    Registration,
    Login,
    Main
}
