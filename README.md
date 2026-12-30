# TyreTrack

TyreTrack is an Android fleet and tyre management application built with **Kotlin**, **Jetpack Compose**, and **Supabase** (Authentication + PostgreSQL with Row-Level Security).

---

## Project Overview

TyreTrack helps vehicle owners and fleet managers track vehicles, individual tyre installations, tyre pressure readings, rotation history, maintenance reminders, and vehicle-wise maintenance reports in one place.

## Problem Statement

Vehicle owners often track tyre pressure checks, rotations, and replacements manually or across scattered notes, making it easy to miss maintenance intervals, overlook abnormal pressure readings, or lose track of tyre age.

## Objectives

- Provide a centralized mobile interface for managing vehicles and individual tyre records (`Front Left`, `Front Right`, `Rear Left`, `Rear Right`, `Spare`).
- Record and monitor tyre pressure readings in `PSI` or `BAR` against user-configured per-vehicle recommended pressures.
- Automate tyre rotation reminder calculations based on user-configured time (days) and mileage intervals.
- Secure user data with Supabase Authentication and PostgreSQL Row-Level Security (RLS).

---

## Features

- **Authentication & Password Recovery**: Email/password registration, sign-in, session persistence, sign-out, and Supabase password recovery emails (`LoginScreen`, `RegistrationScreen`, `AuthService`).
- **Live Dashboard**: Displays total vehicles, registered tyres, maintenance status counts (`pending`, `overdue`, `snoozed`, `completed`), latest pressure readings, upcoming rotation dates, and prioritized maintenance alerts (`High`, `Medium`, `Low`).
- **Vehicle Management**: Create, view, edit, and delete vehicles with name, registration number, model, vehicle type, manufacturing year, recommended pressure (`PSI`/`BAR`), and rotation intervals.
- **Tyre Management**: Per-vehicle tyre records storing position, brand, model, installation date, calculated tyre age (years and months), replacement date, replacement notes, and status (`active`, `spare`, `removed`).
- **Pressure Recording & Monitoring**: Log `PSI` or `BAR` readings with date and time for all four tyre positions, with range validation (`1–150 PSI` / `0.1–10.3 BAR`) and `Low` / `Normal` / `High` / `Not configured` status comparison.
- **Pressure History**: Filterable history by date range (`All Time`, `Last 7 Days`, `Last 30 Days`, `Last 90 Days`), vehicle, and tyre position, with a Compose `Canvas` trend chart.
- **Rotation Management & Reminders**: Log rotation date, mileage, rotation pattern, and tyre positions; automatically calculate upcoming and overdue rotation reminders; edit schedules per vehicle.
- **Local Notifications**: Android `AlarmManager` + `NotificationCompat` + `NotificationChannel` reminders for pressure checks and rotations, with `POST_NOTIFICATIONS` runtime permission handling and `BOOT_COMPLETED` rescheduling.
- **Maintenance Reports**: Vehicle-wise summaries, tyre ages, upcoming maintenance, and an activity bar chart.

---

## Technologies Used

- **Language**: Kotlin
- **UI**: Jetpack Compose & Material 3
- **Navigation**: AndroidX Navigation Compose
- **Backend & Database**: Supabase (`Auth`, `Postgrest`, PostgreSQL)
- **Notifications**: Android `AlarmManager`, `NotificationCompat`, `BroadcastReceiver`
- **Build System**: Gradle Wrapper (`gradlew.bat`)

---

## Architecture

TyreTrack follows a layered MVVM architecture:
- **UI Layer (`presentation/screens/`)**: Stateless/state-driven Jetpack Compose screens.
- **State Layer (`presentation/`)**: `ViewModel` classes managing `StateFlow` UI states, validation, loading, and retry states.
- **Repository & Service Layer (`repositories/`, `services/`)**: `SupabaseRepository` (`RepoResult.Success` / `RepoResult.Error`) and dedicated Supabase services (`AuthService`, `VehicleService`, `TyreService`, `PressureService`, `RotationService`, `MaintenanceReminderService`, `DashboardService`).
- **Utilities (`utils/`, `notifications/`)**: `ErrorHandler`, `PressureStatusHelper`, `TyreAgeHelper`, `RotationReminderCalculator`, `NotificationHelper`, `ReminderScheduler`.

---

## Backend & PostgreSQL Database Setup (Supabase)

SQL migrations are located in `Source-Code/supabase/migrations/`:
1. `20261230130500_tyretrack_schema.sql` — Core tables (`profiles`, `vehicles`, `tyres`, `pressure_logs`, `rotation_records`, `maintenance_reminders`).
2. `20261230130501_tyretrack_indexes.sql` — Database indexes.
3. `20261230130502_tyretrack_rls.sql` — Row-Level Security (RLS) policies scoping all records to `auth.uid()`.
4. `20261230142000_vehicles_type_year.sql` — `vehicle_type` and `manufacturing_year` on `vehicles`.
5. `20261230142300_tyres_model_replacement.sql` — `model` and `replacement_info` on `tyres`.
6. `20261230143000_vehicles_recommended_pressure.sql` — `recommended_pressure` and `recommended_pressure_unit` on `vehicles`.
7. `20261230143200_rotation_records_mileage_pattern.sql` — `mileage` and `rotation_pattern` on `rotation_records`.
8. `20261230143500_vehicles_rotation_intervals.sql` — `rotation_interval_days` and `rotation_interval_mileage` on `vehicles`.
9. `20261230143800_tyres_replacement_date.sql` — `replacement_date` on `tyres`.

---

## Authentication

- Uses Supabase Email/Password authentication and password recovery (`resetPasswordForEmail`).
- `AppRoot` checks `authService.isAuthenticated()` on startup when Supabase is configured and routes unauthenticated users to `LoginScreen`.
- Signing out from `SettingsScreen` clears `ProfileStore`, calls `authService.logout()`, and returns to `LoginScreen`.

---

## Folder Structure

```text
Source-Code/
├── app/src/main/java/com/tyretrack/app/
│   ├── MainActivity.kt
│   ├── TyreTrackApplication.kt
│   ├── components/          # Shared UI components
│   ├── navigation/          # AppRoot & TyreTrackNavigation
│   ├── notifications/       # NotificationHelper, ReminderScheduler, Receivers
│   ├── presentation/        # ViewModels & Compose screens
│   ├── repositories/        # SupabaseRepository & RepoResult
│   ├── services/            # Supabase Auth & Postgrest services
│   └── utils/               # ErrorHandler, PressureStatusHelper, TyreAgeHelper, RotationReminderCalculator
├── app/src/test/java/com/tyretrack/app/
│   └── UnauthorizedAccessTest.kt
└── supabase/migrations/     # PostgreSQL schema, indexes, and RLS policies
```

---

## Installation Steps

1. Clone the repository and open `Source-Code` in Android Studio.
2. Copy `Source-Code/supabase.properties.example` and configure your `SUPABASE_URL` and `SUPABASE_PUBLISHABLE_KEY`.
3. Apply the SQL migrations in `Source-Code/supabase/migrations/` to your Supabase project.
4. Build and run unit tests:
   ```powershell
   cd Source-Code
   .\gradlew.bat testDebugUnitTest
   ```

## APK Installation

1. Build the release APK:
   ```powershell
   cd Source-Code
   .\gradlew.bat assembleRelease
   ```
2. Install `Source-Code\app\build\outputs\apk\release\app-release.apk` on an Android device via `adb install` or Android Studio.

---

## User Guide

1. **Register / Sign In**: Create an account or sign in (use **Forgot password?** if needed).
2. **Add a Vehicle**: Open **Vehicles**, tap **Add**, and enter vehicle details and recommended pressure.
3. **Register Tyres**: Open **Tyres**, select a vehicle, and add tyre records for each position.
4. **Log Pressure**: Open **Pressure**, select the vehicle and unit (`PSI`/`BAR`), and save readings.
5. **View History & Reports**: Use **History** for filtered trend charts and **Reports** for vehicle-wise summaries.
6. **Manage Rotations & Reminders**: Open **Maintenance** to log rotations and edit reminder intervals.

---

## Screenshots

*No screenshots are included yet. Add captured device/emulator screenshots here after running the app.*

---

## Testing

- Unit tests for unauthorized access are defined in `Source-Code/app/src/test/java/com/tyretrack/app/UnauthorizedAccessTest.kt`.
- *Note: Automated Gradle execution and live device/Supabase end-to-end tests were not run in the offline sandbox environment.*

---

## Limitations

- Requires an active internet connection and configured Supabase project for live data sync.
- End-to-end device testing and release APK signing require running Gradle in an environment with network access and Android SDK/keystore configuration.

## Future Enhancements

- Offline-first sync queue between Room and Supabase.
- Push notifications via Firebase Cloud Messaging (FCM).
- Exportable PDF/CSV maintenance reports.

## Conclusion

TyreTrack provides a structured, secure, and user-friendly Android solution for tracking vehicle tyres, pressure health, rotation schedules, and maintenance history backed by Supabase PostgreSQL.
