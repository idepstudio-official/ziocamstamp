# ADR-002: Map Studio Renderer, Tile Providers & Licensing Compliance

**Status:** Proposed (Verified 2026-12-22)  
**Date:** 2026-12-22

---

## Context

Map Studio is a signature differentiator of ZioCamStamp, supporting 7 map styles (`Dark Map`, `Light Map`, `Satellite`, `Terrain`, `Street Map`, `Minimal Map`, `Night Grid`) with custom pins, labels, coordinates, compass, scale bar, and static image export onto photos.

Product Owner requirements:
- Primary renderer: **MapLibre**.
- Must support commercial use and static image export legally.
- **Zero uncontrolled operational cost** — prioritize free, open-source providers without paid API keys.
- Mandatory attribution displayed on interactive previews AND exported map cards.

---

## Verified Provider Matrix

### 1. Renderer: MapLibre Android SDK
- **Artifact:** `org.maplibre.gl:android-sdk` (BSD 3-Clause License).
- **Commercial & Export Use:** 100% free and permitted. Supports offscreen/snapshot rendering (`MapSnapshotter`) for deterministic map card image generation.

### 2. Vector Styles (`Dark Map`, `Light Map`, `Street Map`, `Minimal Map`, `Night Grid`)
- **Provider:** **OpenFreeMap** (`https://tiles.openfreemap.org`)
- **License & Commercial Use:** Verified allowed for commercial use and static image export on the free public tile service. No API key required.
- **Fair Use & Technical Rules:**
  - Must send a unique `User-Agent` header: `ZioCamStamp/1.0 (IDEP Studio)`.
  - Offline caching strictly bounded (never bulk-scrape; use MapLibre default cache limits).
- **Style Implementation:** Bundle 5 custom MapLibre Style JSON files locally in `app/src/main/assets/map_styles/` pointing to OpenFreeMap vector tiles:
  - `dark_map.json` — Charcoal/obsidian dark background (`#0E0E10`), soft muted road hierarchy.
  - `light_map.json` — Clean minimalist neutral light palette, crisp labels.
  - `street_map.json` — Detailed roads, POIs, and clear street labels.
  - `minimal_map.json` — Reduced labels/clutter, focused on geometry and location pin.
  - `night_grid.json` — Dark technical vector map with ZioCamStamp yellow (`#F5C400`) road/accent highlights and subtle coordinate grid overlay (always backed by real map geometry; never pretends to be a live map if offline).
- **Mandatory Attribution:** `OpenFreeMap © OpenMapTiles Data from OpenStreetMap`

### 3. Terrain Style (`Terrain`)
- **Provider:** **OpenFreeMap** vector roads/labels + **AWS Open Data Mapzen Terrarium DEM** (`https://s3.amazonaws.com/elevation-tiles-prod/terrarium/{z}/{x}/{y}.png`) rendered via MapLibre `raster-dem` (`encoding: "terrarium"`) + `hillshade` layer.
- **License & Commercial Use:** Verified free & commercial-friendly (public open government elevation datasets: USGS 3DEP, SRTM, GMTED2010, ETOPO1 hosted on AWS Open Data). No API key required.
- **Mandatory Attribution:** `OpenFreeMap © OpenMapTiles Data from OpenStreetMap · Elevation: Mapzen / AWS Open Data`

### 4. Satellite Style (`Satellite`) — Important Limitation & Transparent Recommendation
During license verification, we confirmed:
- **Esri World Imagery:** Restricts commercial/monetized apps and prohibits bulk/static export without a paid ArcGIS agreement -> **REJECTED**.
- **EOX Sentinel-2 Cloudless (recent layers):** Licensed under CC BY-NC-SA (non-commercial) -> **REJECTED**.
- **NASA GIBS (Global Imagery Browse Services):** Public domain imagery (e.g., `BlueMarble_NextGeneration`, `VIIRS_SNPP_CorrectedReflectance_TrueColor`), free for commercial use with attribution (`Imagery: NASA GIBS`), **HOWEVER** native resolution is regional/macro (best up to zoom ~8–9), NOT high-resolution street-level (zoom 16–19), and NASA requests avoiding heavy uncached traffic.

**Decision for Satellite Style:**
1. **Built-in Free Default:** Use **NASA GIBS** imagery combined with OpenFreeMap road/label overlay, with a clear UI notice at high zoom levels explaining regional satellite resolution limits (honest, zero-cost, 100% legal).
2. **Optional Custom Tile URL (BYOK) in Settings:** Allow power users to optionally enter their own personal MapTiler / custom XYZ satellite tile URL if they want street-level satellite imagery, without ZioCamStamp ever paying for or embedding a paid API key.

---

## Offline & Error Fallback Rule
- If the device is offline, GPS has no fix, or tile loading fails: **never draw a fake map**.
- Render an explicit **Map Unavailable** state on the preview and offer a clean **Coordinates & Location Card** fallback.
- Attribution text is automatically baked into the bottom corner of every exported map card overlay per provider terms.
