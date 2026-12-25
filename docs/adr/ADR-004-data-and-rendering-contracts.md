# ADR-004: Core Data, Timestamp Integrity & Canonical Rendering Contracts

**Status:** Proposed (Baseline Contract for All Phases)  
**Date:** 2026-12-22

---

## 1. Immutable Original & Non-Destructive Storage Contract
- **Original media is strictly immutable.** Its URI/file is never overwritten or reused as an export target.
- Every capture saves the original photo first (or via atomic temp-file -> commit/rename), then produces a separate stamped output file linked via `Project(sourceAssetId, outputAssetId)`.
- Editing an existing photo creates or updates a `Project` and exports a **new** output file to MediaStore / app storage.
- Deleting an edited output NEVER cascade-deletes the original asset unless the user explicitly confirms deleting the original.

## 2. Truthful Timestamp Separation Contract
Capture metadata and display timestamp are stored in **separate structures**:
- **`CaptureMetadata` (immutable capture facts):**
  - `captureInstantUtc: Long` (epoch millis)
  - `captureZoneId: String` (e.g., `Asia/Jakarta`)
  - `deviceLocalDateTime: String` (ISO-8601 local string at shutter time)
  - `locationFixTimeUtc: Long?` (explicitly separate from shutter time!)
  - `latitude: Double?`, `longitude: Double?`, `accuracyMeters: Float?`, `altitudeMeters: Double?`, `headingDegrees: Float?`
  - `cameraId: String?`, `lensFacing: String?`, `resolutionWidth: Int`, `resolutionHeight: Int`
- **`TimestampConfig` (display overlay configuration):**
  - `mode: TimestampMode` (`LIVE`, `MANUAL`, `HISTORICAL`)
  - `displayInstantUtc: Long?`, `displayZoneId: String`
  - `dateFormatPattern: String`, `timeFormatPattern: String`, `is24Hour: Boolean`
  - `customLabel: String?`, `editedAtUtc: Long?`
  - Individual visibility flags for every field (date, day, time, seconds, timezone, street, village, district, city, province, country, coordinates, accuracy, altitude, compass, user, company, project, docNumber, note, customText, photoId, qrCode).
- **Integrity Rules:**
  - Original EXIF on the source file is NEVER silently rewritten.
  - When `mode` is `MANUAL` or `HISTORICAL`, project metadata and edit history explicitly record `timestampMode` and `editedAtUtc`, and a configurable trust indicator (`Manual Timestamp` / `Edited`) is available on the overlay and always visible in Metadata Viewer.

## 3. Canonical Normalized Canvas & Layer Contract
Preview (Compose UI) and Export (`Bitmap`/`Canvas` renderer) share **one canonical serializable document model** (`RenderDocument`):

```kotlin
data class RenderDocument(
    val schemaVersion: Int = 1,
    val canvasWidth: Int,
    val canvasHeight: Int,
    val layers: List<CanvasLayer>
)

data class CanvasLayer(
    val id: String,
    val type: LayerType,      // TIMESTAMP, LOCATION_TEXT, MAP, LOGO, CUSTOM_TEXT, QR_CODE, DECORATION
    val normalizedX: Float,   // 0f..1f relative to canvas width (top-left or center pivot documented consistently)
    val normalizedY: Float,   // 0f..1f relative to canvas height
    val normalizedWidth: Float,  // 0f..1f
    val normalizedHeight: Float, // 0f..1f
    val rotationDegrees: Float = 0f, // around layer center pivot
    val opacity: Float = 1f,  // 0f..1f
    val zIndex: Int,          // ascending render order; tie-break by id
    val visible: Boolean = true,
    val locked: Boolean = false,
    val payloadJson: String   // versioned type-specific payload
)
```

- Screen viewport transforms (zoom/pan in Studio) are **never persisted** into `CanvasLayer`.
- Export pipeline normalizes EXIF orientation and aspect ratio BEFORE compositing layers, and uses bounded memory (sampled preview decode; controlled full-res export allocation) to prevent OOM on low-end devices.

## 4. Runtime Camera Capability Contract
- UI never hardcodes device model assumptions.
- `CameraCapabilityRepository` queries `CameraInfo` + `Camera2CameraInfo` at runtime and exposes `CameraCapabilities` where every optional capability (flash, zoom range, EV range, manual ISO, manual shutter, manual focus, white balance, RAW/DNG, HDR/Night extensions, dual camera, video stabilization) has status: `SUPPORTED`, `UNSUPPORTED`, `UNKNOWN`, or `TEMPORARILY_UNAVAILABLE`.
- Unsupported controls are hidden or explicitly marked unavailable — never falsely presented as active.
