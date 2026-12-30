# TyreTrack

TyreTrack is a Kotlin Multiplatform/Compose Multiplatform mobile application
with a FastAPI/PostgreSQL backend for tyre maintenance records, pressure
monitoring, rotation scheduling, reminders, and vehicle management.

![TyreTrack app icon](Source-Code/iosApp/TyreTrack/Assets.xcassets/AppIcon.appiconset/AppIcon.png)

## Problem and solution

Tyre pressure checks, rotations, tyre changes, and service history are easy to
lose when records are kept across notes and receipts. TyreTrack keeps records
by authenticated user and vehicle, displays tyre age and maintenance history,
and schedules reminders. Pressure alerts compare against ranges supplied by
the user; the app never invents recommended pressure values.

## Features

- Registration, login, JWT session handling, logout, profile editing, forgot
  password/reset, secure token storage, and owner-scoped records.
- Vehicles and four tyre positions: Front Left, Front Right, Rear Left and
  Rear Right.
- Tyre brand, installation date, notes and calculated age.
- PSI/Bar pressure readings with timestamp, history filters, charts, and
  user-configured recommended ranges.
- Rotation scheduling, completion, history and reminders.
- Central notification preferences and Android/iOS local notifications.
- FastAPI REST APIs, SQLAlchemy/PostgreSQL persistence, Alembic migrations,
  idempotent mobile creates, network-failure data retention, and validation.

## Architecture

```text
Source-Code/
  shared/src/commonMain/       shared Compose UI, models, repositories, API
  shared/src/androidMain/      Android secure storage/network/notifications
  shared/src/iosMain/          iOS Keychain/network/notifications
  androidApp/                  Android application and release signing setup
  iosApp/TyreTrack/            XcodeGen project and iOS app resources

backend/
  app/routers/                 REST endpoints
  app/services/                owner-scoped business logic
  app/models.py                SQLAlchemy tables
  app/schemas.py               Pydantic validation
  app/config.py                environment settings
  alembic/                     database migrations
  tests/                       backend tests
```

The mobile app uses shared Ktor networking and JSON serialization. Production
requests use HTTPS. The backend validates inputs, authenticates JWT bearer
tokens, scopes resources to the current account, and persists records through
SQLAlchemy. Alembic applies schema changes; startup does not silently create or
migrate tables.

## Requirements

- JDK 17 and Android Studio/Android SDK.
- Python 3.10+ (3.12 is used by the current Windows test environment).
- PostgreSQL, or Docker Desktop for the included PostgreSQL service.
- macOS, Xcode, XcodeGen and an Apple signing team for iOS release builds.
- A release keystore for a signed Android APK.

## Backend setup

From the repository root:

```powershell
Copy-Item backend\.env.example backend\.env
```

Edit `backend\.env`. Set `JWT_SECRET` to a unique random value of at least 32
characters and configure `DATABASE_URL` for PostgreSQL. Never commit `.env`.
For the included local PostgreSQL service:

```powershell
docker compose up -d postgres
```

Install and run:

```powershell
Set-Location backend
py -3.12 -m venv .venv
.\.venv\Scripts\Activate.ps1
python -m pip install -r requirements-dev.txt
alembic upgrade head
uvicorn app.main:app --reload --host 0.0.0.0
```

Development API: `http://localhost:8000`; health:
`http://localhost:8000/health`; Swagger: `http://localhost:8000/docs`.
Production mode disables Swagger/OpenAPI docs and redirects HTTP to HTTPS.
Deploy behind a trusted TLS proxy that forwards the original HTTPS scheme.

## Mobile setup

Start the backend first. Android emulator debug defaults to
`http://10.0.2.2:8000/api`. A physical device needs a reachable development
host address. Override with `TYRETRACK_DEBUG_API_BASE_URL` or
`-PtyreTrackDebugApiBaseUrl=http://<host>:8000/api`.

```powershell
Set-Location Source-Code
.\gradlew.bat :androidApp:installDebug
```

The iOS simulator Debug configuration uses
`http://localhost:8000/api`. Physical iPhone development requires a reachable
development API URL and transport-security configuration. iOS release must use
the production HTTPS endpoint.

## Tests

Backend tests:

```powershell
Set-Location backend
.\.venv\Scripts\python.exe -m unittest discover -s tests -v
```

Shared Kotlin metadata:

```powershell
Set-Location Source-Code
.\gradlew.bat :shared:compileCommonMainKotlinMetadata --no-daemon
```

Android compile:

```powershell
.\gradlew.bat :androidApp:compileDebugKotlin --no-daemon
```

Actual Android/iOS device checks are required for notification permissions,
scheduled delivery, navigation, layouts, and release behavior. Windows cannot
build or archive an iOS app; macOS/Xcode is required.

## Android release APK

Create a release keystore outside the repository. Set these environment
variables in the build shell from a protected secret store:

```text
TYRETRACK_RELEASE_STORE_FILE
TYRETRACK_RELEASE_STORE_PASSWORD
TYRETRACK_RELEASE_KEY_ALIAS
TYRETRACK_RELEASE_KEY_PASSWORD
TYRETRACK_API_BASE_URL
```

`TYRETRACK_API_BASE_URL` must be the production HTTPS API URL and must not be
the placeholder `https://api.example.com/api`. Then:

```powershell
Set-Location Source-Code
.\gradlew.bat :androidApp:assembleRelease --no-daemon
```

The signed APK is under
`Source-Code/androidApp/build/outputs/apk/release/`. The build explicitly
checks signing credentials and the production API URL.

## iOS release

On macOS:

```bash
cd Source-Code
./gradlew :shared:assembleSharedReleaseXCFramework --no-daemon
cd iosApp/TyreTrack
xcodegen generate
```

In Xcode, select the `TyreTrack` scheme, set the production HTTPS API URL,
select the correct Apple team, archive, sign, and test. Apple certificates,
provisioning, App Store distribution, and device testing remain release-owner
tasks. The checked-in `https://api.example.com/api` value is a placeholder.

## Screenshots and end-user instructions

No approved device screenshots are currently checked into the repository.
Capture Android and iOS screens from running release candidates and add them
under `docs/screenshots/` when available.

End users register/login, add a vehicle, add tyre details for each wheel,
record pressure readings, configure their own recommended range, schedule
rotations, complete maintenance, and review history/reminders. Notification
permissions must be allowed on the device. The app cannot show a pressure
alert against an unknown recommended range.

## Deployment and data safety

- Keep JWT secrets, database passwords, SMTP credentials, signing keys and
  keystores outside source control.
- Use HTTPS, PostgreSQL backups/restores, and a production-grade database.
- Apply Alembic migrations before deploying a new backend.
- Never expose database credentials or rely on client-side ownership checks.
- Test release builds on real devices and verify notification timing.
