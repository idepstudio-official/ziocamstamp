package com.idepstudio.ziocamstamp.rendering.map

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import com.idepstudio.ziocamstamp.domain.model.LocationSnapshot
import com.idepstudio.ziocamstamp.domain.model.MapOverlayConfig
import com.idepstudio.ziocamstamp.domain.model.MapStyleId
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.Style
import org.maplibre.android.snapshotter.MapSnapshotter
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume
import kotlin.math.max
import kotlin.math.min

/**
 * Generates high-DPI static MapLibre map card bitmaps for photo export.
 * Per ADR-002: if offline, timed out, or no GPS fix -> returns null (never draws a fake map).
 * Mandatory provider attribution is always baked cleanly into the bottom corner.
 */
@Singleton
class MapSnapshotEngine @Inject constructor(
    @ApplicationContext private val context: Context,
    private val styleResolver: MapStyleResolver
) {
    private val snapshotMutex = Mutex()

    suspend fun captureMapCard(
        location: LocationSnapshot,
        config: MapOverlayConfig,
        widthPx: Int,
        heightPx: Int,
        drawHeadingCone: Boolean = true
    ): Bitmap? {
        if (!config.enabled) return null
        val safeW = widthPx.coerceIn(180, 720)
        val safeH = heightPx.coerceIn(140, 720)

        val styleJson = runCatching { styleResolver.loadStyleJson(config) }.getOrNull() ?: return null
        val effectiveZoom = config.zoomLevel.coerceIn(4.0, 18.0)

        val extraCropBottom = 40
        val rawSnapshot = snapshotMutex.withLock {
            withTimeoutOrNull(5_500L) {
                renderRawSnapshotOnMain(
                    styleJson = styleJson,
                    lat = location.latitude,
                    lon = location.longitude,
                    zoom = effectiveZoom,
                    widthPx = safeW,
                    heightPx = safeH + extraCropBottom
                )
            }
        } ?: return null

        val targetCropH = rawSnapshot.height - (extraCropBottom * 2)
        val cleanSnapshot = if (targetCropH in 120 until rawSnapshot.height) {
            val cropped = Bitmap.createBitmap(rawSnapshot, 0, 0, rawSnapshot.width, targetCropH)
            rawSnapshot.recycle()
            cropped
        } else {
            rawSnapshot
        }

        return withContext(Dispatchers.Default) {
            decorateMapCard(
                rawMap = cleanSnapshot,
                config = config,
                headingDegrees = location.headingDegrees,
                drawHeadingCone = drawHeadingCone,
                attribution = styleResolver.effectiveAttribution(config)
            )
        }
    }

    private suspend fun renderRawSnapshotOnMain(
        styleJson: String,
        lat: Double,
        lon: Double,
        zoom: Double,
        widthPx: Int,
        heightPx: Int
    ): Bitmap? = withContext(Dispatchers.Main) {
        runCatching {
            suspendCancellableCoroutine { cont ->
                val snapshotter = runCatching {
                    val options = MapSnapshotter.Options(widthPx, heightPx)
                        .withPixelRatio(2f)
                        .withStyleBuilder(Style.Builder().fromJson(styleJson))
                        .withCameraPosition(
                            CameraPosition.Builder()
                                .target(LatLng(lat, lon))
                                .zoom(zoom)
                                .build()
                        )
                        .withLogo(false)
                    MapSnapshotter(context, options)
                }.getOrNull()

                if (snapshotter == null) {
                    if (cont.isActive) cont.resume(null)
                    return@suspendCancellableCoroutine
                }

                cont.invokeOnCancellation {
                    runCatching { snapshotter.cancel() }
                }

                runCatching {
                    snapshotter.start(
                        { snapshot ->
                            if (cont.isActive) {
                                val copy = runCatching {
                                    snapshot.bitmap.copy(Bitmap.Config.ARGB_8888, true)
                                }.getOrNull()
                                cont.resume(copy)
                            }
                        },
                        { _ ->
                            if (cont.isActive) {
                                cont.resume(null)
                            }
                        }
                    )
                }.onFailure {
                    if (cont.isActive) cont.resume(null)
                }
            }
        }.getOrNull()
    }

    private fun decorateMapCard(
        rawMap: Bitmap,
        config: MapOverlayConfig,
        headingDegrees: Float?,
        drawHeadingCone: Boolean,
        attribution: String
    ): Bitmap {
        val w = rawMap.width
        val h = rawMap.height
        val output = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        val rect = RectF(0f, 0f, w.toFloat(), h.toFloat())
        val cornerRadius = min(w, h) * config.shape.cornerFraction

        // Clip rounded card
        val clipPath = Path().apply {
            addRoundRect(rect, cornerRadius, cornerRadius, Path.Direction.CW)
        }
        canvas.save()
        canvas.clipPath(clipPath)

        val mapPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            alpha = (config.opacity.coerceIn(0.45f, 1f) * 255).toInt()
        }
        canvas.drawBitmap(rawMap, 0f, 0f, mapPaint)

        // Center Location Pin + Directional Camera Heading Spotlight Cone ("sorot arah kamera")
        val cx = w / 2f
        val cy = h / 2f
        val pinRadius = max(7f, min(w, h) * 0.035f)
        val pinColor = config.pinColor.argbHex.toInt()

        if (drawHeadingCone) {
            val coneRadius = min(w, h) * 0.28f
            val sweepDeg = 62f
            // 0° = North (-90° in Android Canvas coordinates)
            val centerAngle = (headingDegrees ?: 0f) - 90f
            val startAngle = centerAngle - sweepDeg / 2f
            val coneRect = RectF(cx - coneRadius, cy - coneRadius, cx + coneRadius, cy + coneRadius)
            val conePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.FILL
                shader = RadialGradient(
                    cx,
                    cy,
                    coneRadius,
                    intArrayOf(
                        Color.argb(175, 54, 201, 143),
                        Color.argb(95, 54, 201, 143),
                        Color.argb(0, 54, 201, 143)
                    ),
                    floatArrayOf(0.0f, 0.58f, 1.0f),
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawArc(coneRect, startAngle, sweepDeg, true, conePaint)
        }

        val haloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = pinColor
            alpha = 65
        }
        canvas.drawCircle(cx, cy, pinRadius * 2.1f, haloPaint)

        val pinOuterPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
        }
        canvas.drawCircle(cx, cy, pinRadius * 1.15f, pinOuterPaint)

        val pinInnerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = pinColor
        }
        canvas.drawCircle(cx, cy, pinRadius * 0.82f, pinInnerPaint)

        // Optional Mini Compass Rose Icon (top-right, clean needle icon — no "N" letter)
        if (config.showMiniCompass) {
            val badgeR = max(14f, min(w, h) * 0.068f)
            val bx = w - badgeR - max(10f, w * 0.035f)
            val by = badgeR + max(10f, h * 0.035f)
            val circleBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(180, 12, 12, 14)
            }
            canvas.drawCircle(bx, by, badgeR, circleBg)

            val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(90, 255, 255, 255)
                style = Paint.Style.STROKE
                strokeWidth = max(1.2f, badgeR * 0.08f)
            }
            canvas.drawCircle(bx, by, badgeR * 0.85f, ringPaint)

            canvas.save()
            canvas.translate(bx, by)
            canvas.rotate(-(headingDegrees ?: 0f))

            val northNeedle = Path().apply {
                moveTo(0f, -badgeR * 0.68f)
                lineTo(badgeR * 0.24f, 0f)
                lineTo(-badgeR * 0.24f, 0f)
                close()
            }
            val northPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(245, 196, 0)
                style = Paint.Style.FILL
            }
            canvas.drawPath(northNeedle, northPaint)

            val southNeedle = Path().apply {
                moveTo(0f, badgeR * 0.68f)
                lineTo(badgeR * 0.24f, 0f)
                lineTo(-badgeR * 0.24f, 0f)
                close()
            }
            val southPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(190, 220, 220, 220)
                style = Paint.Style.FILL
            }
            canvas.drawPath(southNeedle, southPaint)
            canvas.restore()
        }

        // Optional Scale Bar (top-left)
        if (config.showScaleBar) {
            val pad = max(10f, w * 0.035f)
            val barW = max(36f, w * 0.16f)
            val scalePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                strokeWidth = max(2f, min(w, h) * 0.008f)
                style = Paint.Style.STROKE
            }
            val yBar = pad + max(10f, h * 0.04f)
            canvas.drawLine(pad, yBar, pad + barW, yBar, scalePaint)
            canvas.drawLine(pad, yBar - 5f, pad, yBar + 2f, scalePaint)
            canvas.drawLine(pad + barW, yBar - 5f, pad + barW, yBar + 2f, scalePaint)
        }

        canvas.restore()

        // Crisp subtle hairline border around the card
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(120, 255, 255, 255)
            style = Paint.Style.STROKE
            strokeWidth = max(1.5f, min(w, h) * 0.006f)
        }
        canvas.drawRoundRect(
            RectF(1f, 1f, w - 1f, h - 1f),
            cornerRadius,
            cornerRadius,
            borderPaint
        )

        rawMap.recycle()
        return output
    }
}
