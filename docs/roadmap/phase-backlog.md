# ZioCamStamp — Delivery Roadmap & Phase Backlog (Full Free Edition)

**Developer:** IDEP Studio  
**Baseline:** Master Blueprint v1.0 + Product Owner Full-Free & MapLibre Overrides

---

## Phase 0 — Repository Audit & Planning *(Current — Completed)*
- **Objective:** Audit workspace & local Android SDK, verify map provider licenses, lock ADRs and phase contracts.
- **Deliverables:** `docs/audit/phase0-environment-audit.md`, `docs/adr/ADR-001..004`, `docs/roadmap/phase-backlog.md`.
- **Definition of Done:** Audit complete; minSdk 26 / targetSdk 35 confirmed; MapLibre + free providers verified; Full Free policy documented; contracts ready for Phase 1.

---

## Phase 1 — Foundation, Design System & Navigation Shell
- **Objective:** Bootstrap buildable Android Gradle project (Kotlin 2.x, Compose, Hilt, Room, DataStore) with ZioCamStamp Black & Yellow design system and 5-tab navigation.
- **Owned Packages:** `build.gradle.kts`, `settings.gradle.kts`, `gradle/libs.versions.toml`, `core/designsystem`, `core/navigation`, `core/database`, `core/datastore`, `core/permissions`, `feature/home`, `feature/settings`, plus clean empty/entry states for `camera`, `gallery`, `studio`.
- **Acceptance Criteria:**
  - `./gradlew assembleDebug` succeeds cleanly on JDK 21 / Android SDK 35.
  - Design tokens (`#090909`, `#171717`, `#222222`, `#F5C400`, `#FFD84D`, `#FFFFFF`, `#A3A3A3`, `#303030`, `#36C98F`, `#FF4545`) and typography (Inter/Manrope + IBM Plex Mono) implemented.
  - 5-tab bottom navigation (`Home`, `Camera`, `Gallery`, `Studio`, `Settings`) works smoothly with no dead/fake placeholder actions.
  - Home Dashboard shows brand header, Open Camera, Quick Capture, GPS status card (honest no-fix/permission state), recent photo empty state, storage stats, and Studio shortcuts.
  - Settings persists preferences via DataStore (Camera, Timestamp, Location, Storage, Appearance, About IDEP Studio — no Premium section).
  - Room database schema v1 initialized with entities (`MediaAsset`, `CaptureMetadata`, `Project`, `Layer`, `Template`, `LogoAsset`, `EditHistory`, `ExportJob`).
- **Test Commands:** `./gradlew testDebugUnitTest`, `./gradlew assembleDebug`, `./gradlew lintDebug`.

---

## Phase 2 — Camera Engine & Capability Discovery
- **Objective:** Real CameraX + Camera2 Interop capture engine with runtime capability discovery and immutable original saving.
- **Owned Packages:** `feature/camera`, `core/media`, `domain/model/CameraCapabilities`.
- **Acceptance Criteria:**
  - Runtime camera permission flow with clear rationale & retry.
  - Front/back camera switch, live preview, tap-to-focus, zoom slider/buttons (clamped to actual range), flash (Auto/On/Off when supported), EV slider (actual range), aspect ratio (4:3, 16:9, 1:1, full), timer (0/3/5/10s), grid, level indicator, volume shutter, mirror selfie toggle.
  - `CameraCapabilityRepository` hides/disables unsupported controls (manual ISO/shutter/RAW/dual-cam).
  - Capture state machine prevents double-capture; saves immutable original JPEG to MediaStore/app storage with EXIF intact.
- **Test Commands:** `./gradlew testDebugUnitTest`, `./gradlew connectedDebugAndroidTest` (on `emulator-5554`).

---

## Phase 3 — Timestamp Engine & Deterministic Overlay Export
- **Objective:** Live Timestamp, optional GPS/location/compass, individual field toggles, and canonical render/export pipeline.
- **Owned Packages:** `core/location`, `rendering/document`, `rendering/timestamp`, `rendering/layers`, `rendering/export`, `domain/usecase/timestamp`.
- **Acceptance Criteria:**
  - Location permission optional; capture & export succeed cleanly without GPS.
  - Accurate display of GPS fix status, accuracy radius (`±Xm`), freshness, altitude, compass heading, and reverse-geocoded address (never fabricating missing fields).
  - All timestamp fields individually toggleable & formattable (12/24h, timezone, date format, user/company/project/doc ID/notes/QR code).
  - Capture automatically produces immutable original + separate stamped output file; preview and export share canonical `RenderDocument`.
- **Test Commands:** `./gradlew testDebugUnitTest` (time/timezone/coordinate/formatter/renderer tests), `./gradlew assembleDebug`.

---

## Phase 4 — Map Studio (Signature Differentiator #1)
- **Objective:** MapLibre-powered Map Studio with 7 styles, customizable location cards, pins, compass/scale, attribution, and offline fallback.
- **Owned Packages:** `rendering/map`, `feature/studio/map`, `assets/map_styles/`.
- **Acceptance Criteria:**
  - All 7 styles (`Dark Map`, `Light Map`, `Satellite`, `Terrain`, `Street Map`, `Minimal Map`, `Night Grid`) selectable with live preview cards.
  - Customizable map size, aspect ratio/rounded corners, pin color/style, transparency, label, coordinates, mini compass, scale bar.
  - Provider attribution automatically rendered in preview & exported map overlay.
  - Graceful "Map Unavailable" + coordinate card fallback when offline or without GPS fix.
- **Test Commands:** `./gradlew testDebugUnitTest`, `./gradlew assembleDebug`.

---

## Phase 5 — Logo Studio, Text Studio & Layer Editor (Signature Differentiator #2)
- **Objective:** Multi-layer interactive canvas with free drag & drop logo placement, transform handles, snap guides, typography studio, undo/redo, and Template Studio.
- **Owned Packages:** `feature/studio/canvas`, `feature/studio/logo`, `feature/studio/text`, `feature/studio/templates`.
- **Acceptance Criteria:**
  - Import PNG/JPG/WebP logos via Android Photo Picker; crop, resize, rotate, opacity, duplicate, multi-logo, save preset.
  - Free drag & drop anywhere on canvas (normalized `0..1` coordinates), resize handles, rotation handle, snap guides (with toggle), safe margin, lock, bring forward/send backward, atomic undo/redo.
  - Text Studio with 8 presets (`Modern Minimal`, `Professional Report`, `Documentary`, `Travel Journal`, `Industrial`, `Clean White`, `Black Label`, `Yellow Accent`) + full font/color/shadow/outline/background/spacing controls.
  - Template Studio with 9+ built-in templates (Construction, Inspection, Travel, Field Work, Delivery, Survey, Real Estate, Maintenance, Personal) + save/duplicate/rename/delete custom templates.
  - Layer order, visibility, lock, and normalized transforms persist across app restart and match preview/export parity.
- **Test Commands:** `./gradlew testDebugUnitTest` (layer transform & undo/redo unit tests), `./gradlew assembleDebug`.

---

## Phase 6 — Manual & Historical Timestamp Mode (Signature Differentiator #3 — Full Free)
- **Objective:** Full manual control over date, day, month, year, hour, minute, second, timezone, and historical photo timestamping with transparent audit trail.
- **Owned Packages:** `feature/studio/timestamp`, `domain/usecase/manualtimestamp`.
- **Acceptance Criteria:**
  - 3 modes: `Live`, `Manual`, `Historical` (import any existing photo from gallery).
  - Custom timezone, custom date/time formats, saved timestamp presets, and batch timestamp editing.
  - `CaptureMetadata` stays untouched; `TimestampConfig` + `EditHistory` clearly record `MANUAL`/`HISTORICAL` mode and `editedAtUtc`.
  - 100% unlocked for all users (no paywall).
- **Test Commands:** `./gradlew testDebugUnitTest`, `./gradlew assembleDebug`.

---

## Phase 7 — Gallery, Photo Editor, Compare View & Resilient Export
- **Objective:** Organized gallery categories, Original vs. Edited compare slider, metadata viewer, safe deletion, and WorkManager batch export.
- **Owned Packages:** `feature/gallery`, `rendering/export/worker`.
- **Acceptance Criteria:**
  - Categories: All Photos, Timestamp Photos, Original Photos, Edited Photos, Videos, Favorites, Projects.
  - Actions: Preview, Edit (Timestamp/Map/Logo/Text), Compare Original vs. Edited slider, Metadata Viewer (clearly separating file EXIF vs. project vs. overlay), Share via Android Sharesheet, Duplicate, Safe Delete (explicitly distinguishes original vs. stamped vs. project).
  - Batch edit/export reports per-item status and recovers safely across process death; checks low storage before export.
- **Test Commands:** `./gradlew testDebugUnitTest`, `./gradlew connectedDebugAndroidTest`.

---

## Phase 8 — Video Timestamp & Release Hardening
- **Objective:** CameraX video capture with timestamp/location/logo overlay (validated via technical spike first), plus full regression QA, localization (ID + EN), accessibility, and release build verification.
- **Owned Packages:** `feature/camera/video`, `rendering/video`, `docs/qa/`.
- **Acceptance Criteria:**
  - Original video preserved separately; supported resolution/FPS/stabilization discovered from device.
  - Full core acceptance checklist passes on emulator & target devices; zero crashes on permission denial, GPS timeout, or low storage.
  - Clean release APK/AAB build verification and Privacy Policy matching actual SDKs (zero billing/tracking SDKs).
