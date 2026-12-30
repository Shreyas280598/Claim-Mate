# ClaimMate (LifeClaim Android)

Native, free, offline-first Android application for storing purchase invoices, tracking confirmed warranties and return deadlines, tracking expected refunds manually, logging maintenance, and drafting follow-ups locally.

## Tech Stack

- **Language & UI:** Kotlin, Jetpack Compose, Material 3
- **Architecture:** MVVM + Clean Architecture across modular Gradle targets (`:app`, `:core:*`, `:domain`, `:data`, `:feature:*`)
- **DI:** Hilt + KSP
- **Persistence:** Room (SQLite with exported schemas) + Jetpack DataStore (Preferences)
- **Navigation:** Navigation Compose with Kotlin Serialization typed routes
- **Background Scheduling:** WorkManager + HiltWorker (Phase 4)
- **Build System:** AGP 9.5.3, Gradle 9.6.0, Java 11 target, Core Library Desugaring (`minSdk = 24`, `compileSdk = 37`, `targetSdk = 37`)

## Module Layout

- `:app` — Application entry, Hilt composition root, `MainActivity`, bottom navigation shell
- `:core:common` — Pure Kotlin `AppClock`, `AppDispatchers`, `AppResult`, `Money` (integer minor units)
- `:core:model` — Framework-free domain models
- `:core:designsystem` — Material 3 theme (emerald `#125C49`, pale mint `#DFF3E7`, amber `#E5A23C`, red `#D94A4A`) and reusable components
- `:core:database` — Room database, entities, DAOs, converters, exported schemas
- `:core:platform` — Android clock, dispatchers, WorkManager scheduler adapters
- `:domain` — Repository/service contracts and domain use cases
- `:data` — Repository implementations, DataStore preferences, Room mappers
- `:feature:*` — `onboarding`, `dashboard`, `purchases`, `refunds`, `claims`, `maintenance`, `settings`

## Build & Test Commands

```bash
# Assemble debug APK
./gradlew :app:assembleDebug

# Run all JVM unit tests
./gradlew testDebugUnitTest :core:common:test :core:model:test :domain:test

# Run Android Lint across all Android modules
./gradlew lintDebug

# Run instrumented tests on a connected device/emulator
ANDROID_SERIAL=emulator-5554 ./gradlew :app:connectedDebugAndroidTest :core:database:connectedDebugAndroidTest
```

## Documentation

- Specification: `/Users/sshreyas/Downloads/LIFECLAIM_SPEC.md`
- Implementation Plan: `IMPLEMENTATION_PLAN.md`
- Current Progress: `PROGRESS.md`
