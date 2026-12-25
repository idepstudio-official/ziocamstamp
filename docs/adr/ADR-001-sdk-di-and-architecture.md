# ADR-001: Android SDK Baseline, Architecture & Dependency Injection

**Status:** Proposed (Ready for Phase 1)  
**Date:** 2026-12-22

---

## Context

ZioCamStamp is a local-first Android documentation camera and layer-based photo studio built with Kotlin and Jetpack Compose. We need a stable SDK baseline, modular package structure, and a single DI framework before scaffolding Phase 1.

## Decisions

### 1. Android SDK Targets
- **`minSdk = 26`** (Android 8.0 Oreo) — confirmed by Product Owner. Gives native `java.time` (`Instant`, `ZoneId`, `ZonedDateTime`) support without desugaring overhead, adaptive icons, and wide device compatibility.
- **`compileSdk = 35`** and **`targetSdk = 35`** (Android 15) — matches locally installed Android SDK (`android-35`) and current Play Store requirements.
- **JDK / JVM Target:** Java 17 bytecode target running on local OpenJDK 21 LTS.

### 2. Core Tech Stack
- **Language:** Kotlin 2.x + Coroutines & Flow
- **UI:** Jetpack Compose (Material 3 with custom ZioCamStamp Dark-first design tokens: `#090909` Background, `#171717` Surface, `#222222` Elevated Surface, `#F5C400` Primary Yellow)
- **Navigation:** Navigation Compose (5 bottom tabs: `Home`, `Camera`, `Gallery`, `Studio`, `Settings`, plus full-screen sub-routes for Editor/Preview)
- **Camera:** CameraX + Camera2 Interop (runtime `CameraCapabilityRepository` discovery)
- **Persistence:** Room (projects, media assets, capture metadata, layers, templates, logos, edit history, export jobs) + Preferences DataStore (app settings)
- **Location:** Google Play Services Fused Location Provider (with graceful fallback to Android `LocationManager` or no-location path when unavailable/denied)
- **Background Jobs:** WorkManager (resilient export & batch jobs)
- **Maps:** MapLibre Android SDK (`org.maplibre.gl:android-sdk`)
- **Image Loading & Decoding:** Coil 3 (Compose) + Android `BitmapFactory` / `Canvas` / `ExifInterface` for deterministic full-res export pipeline

### 3. Dependency Injection: **Hilt (Dagger Hilt)**
- **Why Hilt:** First-class AndroidX integration (`hilt-navigation-compose`, `hilt-work` for WorkManager export jobs, ViewModel scoping, compile-time dependency graph verification).
- **Rule:** Use Hilt exclusively — never mix Koin or manual service locators with Hilt.

### 4. Module / Package Structure
Start as a **clean single-app Gradle module (`:app`)** with strict package boundaries to keep build times fast while enforcing Clean Architecture layers:

```text
com.idepstudio.ziocamstamp
├── core/
│   ├── common/          # Result types, Dispatchers, Clock, Time/Coord formatters
│   ├── designsystem/    # Color, Typography, Theme, reusable Zio components
│   ├── navigation/      # Routes, BottomNav items, NavHost
│   ├── database/        # Room DB, DAOs, Entities, Migrations
│   ├── datastore/       # Preferences DataStore
│   ├── media/           # MediaStore, FileStorage, Exif reader
│   ├── location/        # LocationProvider, ReverseGeocoder, CompassSensor
│   └── permissions/     # Runtime permission state & rationale helpers
├── domain/
│   ├── model/           # Pure Kotlin models (MediaAsset, CaptureMetadata, Project, Layer, Template, etc.)
│   ├── repository/      # Repository interfaces (no Android UI / Room / CameraX imports)
│   └── usecase/         # Business logic & validation
├── data/
│   ├── repository/      # Repository implementations
│   └── mapper/          # Entity <-> Domain mappers
├── rendering/
│   ├── document/        # Canonical RenderDocument model (normalized 0..1)
│   ├── timestamp/       # Deterministic timestamp text/card renderer
│   ├── map/             # MapLibre snapshot & attribution overlay renderer
│   ├── layers/          # Layer compositor (zIndex-ordered Canvas renderer)
│   └── export/          # Bounded-memory JPEG/PNG export & WorkManager worker
└── feature/
    ├── home/
    ├── camera/
    ├── gallery/
    ├── studio/          # Map Studio, Logo Studio, Text Studio, Template Studio, Manual Timestamp
    └── settings/
```

## Consequences
- Fast Gradle sync and incremental builds in early phases.
- Clean separation allows extracting Gradle sub-modules later if needed without rewriting business logic.
- `domain/` remains pure Kotlin and unit-testable on JVM without Robolectric.
