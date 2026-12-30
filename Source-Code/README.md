# TyreTrack

TyreTrack is a Kotlin Multiplatform and Compose Multiplatform mobile application for managing vehicle tyres and recording maintenance history.

The Tyres area stores brand and installation dates per wheel, records PSI or Bar pressure readings, and lets users configure pressure ranges without assumed recommendations. History displays server records and pressure trends. Reminders include scheduled rotations, configurable pressure-check intervals, and user-selected tyre-age thresholds. Android and iOS local notifications use the platform permission system.

## Projects

- `shared/` - shared UI, models, repository and API service interfaces
- `androidApp/` - Android application entry point and resources
- `iosApp/TyreTrack/` - SwiftUI entry point, XcodeGen project configuration and branded app icon

## Android

```powershell
cd Source-Code
.\gradlew.bat :androidApp:assembleDebug
```

The Android debug build talks to a FastAPI server on the host at `http://10.0.2.2:8000/api`. Release builds default to a placeholder HTTPS URL; supply `-PtyreTrackApiBaseUrl=https://your-api-host/api`.

## iOS

The iOS target expects the generated Shared XCFramework. Build it on macOS, then generate/open the TyreTrack Xcode project from `iosApp/TyreTrack/project.yml` with XcodeGen.

```shell
cd Source-Code
sh ./gradlew :shared:assembleSharedXCFramework
cd iosApp/TyreTrack
xcodegen generate
```

## Backend

Configure and run the FastAPI/PostgreSQL service using [backend/README.md](../backend/README.md). The iOS XcodeGen project uses localhost for Debug and a placeholder HTTPS URL for Release; set `TYRETRACK_API_BASE_URL` in the Xcode build configuration for deployment.

