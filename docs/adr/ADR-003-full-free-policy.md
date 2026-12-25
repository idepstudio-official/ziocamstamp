# ADR-003: Full Free Application Policy (No Billing / No Paywalls)

**Status:** Approved by Product Owner  
**Date:** 2026-12-22

---

## Context

The initial Master Blueprint included a Free vs. Premium matrix (Section 15) and Google Play Billing integration (Phase 6 & Phase 9). The Product Owner has explicitly overridden this policy for ZioCamStamp.

## Decision

ZioCamStamp will be developed and shipped as a **100% Full Free** application:
1. **No Google Play Billing SDK** will be added to Gradle dependencies.
2. **No `Entitlement` table, no paywall screens, no subscription flows, no purchase/restore UI.**
3. **Every feature in the blueprint is unlocked and directly usable for free**, including:
   - Camera HD capture + hardware-discovered advanced controls
   - Live Timestamp, **Manual Timestamp**, and **Historical Timestamp** (with full audit/truthful metadata separation preserved)
   - **Map Studio** (all 7 styles + full customization)
   - **Logo Studio** (upload, crop, Free Drag & Drop, multi-logo, multi-layer, opacity, rotation, snap guides, undo/redo)
   - **Text Studio** (all 8 typography presets + full custom styling)
   - **Template Studio** (all built-in templates + unlimited custom templates)
   - **Gallery, Compare View, Batch Editing, and Advanced Export**
   - **Video Timestamp** (when implemented in Phase 8)

## Architectural Cleanliness
- Remove `core/billing` and `feature/premium` from the codebase so there is zero dead code or unnecessary SDK bloat.
- Settings screen omits the "Premium / Subscription" section and focuses cleanly on Camera, Timestamp, Location, Storage, Appearance, Privacy, and About (IDEP Studio).

## Consequences
- Faster delivery (Phase 9 Billing work is eliminated; Phase 6 focuses purely on Manual & Historical Timestamp quality and audit integrity).
- Simpler privacy policy and Play Store Data Safety declaration (no payment/billing SDK data flows).
- All user assets and features remain permanently accessible without entitlement checks.
