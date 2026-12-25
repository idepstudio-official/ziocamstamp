# Phase 0 — Repository & Environment Audit

**Project:** ZioCamStamp (IDEP Studio)  
**Date:** 2026-12-22  
**Workspace:** `e:\File Indra\project all aplikasi android\camera timestamp`

---

## 1. Repository Status

| Item | Status | Notes |
| --- | --- | --- |
| Existing source code | None | Workspace directory is completely empty (clean greenfield setup). |
| Git repository | Not initialized | Ready to initialize in Phase 1 (`git init` + `.gitignore`). |
| Build system / Gradle | Not scaffolded yet | Global `gradle` is not installed; Phase 1 will bootstrap standard Gradle Wrapper (`gradlew.bat` / `gradlew`). |
| Existing dependencies / signing | None | Clean baseline; debug signing for development, release signing deferred to release phase. |

---

## 2. Local Android Toolchain Audit

| Component | Detected Version / Path | Readiness |
| --- | --- | --- |
| OS | Windows 10/11 (PowerShell 5.1) | Ready |
| JDK | OpenJDK `21.0.13.1` LTS (Temurin) | Ready (ideal for AGP 8.x & Kotlin 2.x) |
| `ANDROID_HOME` | `C:\Users\Admin\AppData\Local\Android\Sdk` | Ready |
| Android Platforms | `android-35` (Android 15) | Ready (`compileSdk = 35`, `targetSdk = 35`) |
| Build Tools | `34.0.0`, `35.0.0` | Ready |
| Platform Tools (`adb`) | `1.0.41` (Version `37.0.3-16887417`) | Ready |
| Emulator & AVDs | `KPopify_Pixel_API_35` | Ready |
| Connected Devices | `emulator-5554` (device), `127.0.0.1:21503` (device) | Ready for instrumentation & visual QA |
| Git | `2.54.0.windows.1` | Ready |
| Android CLI (`android`) | Not in PATH | Optional; `gradlew` + `adb` cover all build & test needs |

---

## 3. Product Owner Decisions Confirmed (Baseline Overrides)

1. **Minimum Android Version:** `minSdk = 26` (Android 8.0 Oreo), `compileSdk = 35`, `targetSdk = 35`.
2. **Map Studio Provider:** MapLibre Android SDK with verified free/open-source tile sources, commercial-safe & export-compatible, with mandatory attribution and zero uncontrolled operational cost (details in [ADR-002](../adr/ADR-002-map-provider-and-licensing.md)).
3. **App Monetization Policy — Full Free:** No Premium paywall, no subscription, no IAP, no Google Play Billing SDK. All features (Manual Timestamp, Historical Timestamp, Free Drag & Drop Logo, Multi-layer Editor, All Map Studio styles, Custom Templates, Batch Editing, Advanced Export) are 100% unlocked and free (details in [ADR-003](../adr/ADR-003-full-free-policy.md)).
4. **Cost Control:** Never integrate paid APIs or services with potential uncontrolled operational costs without explicit Product Owner approval.
