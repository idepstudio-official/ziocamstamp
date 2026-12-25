package com.idepstudio.ziocamstamp.feature.camera

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material.icons.rounded.Thunderstorm
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.idepstudio.ziocamstamp.core.designsystem.theme.ZioColors
import com.idepstudio.ziocamstamp.core.i18n.currentAppLocale
import com.idepstudio.ziocamstamp.domain.model.ActivityBadgeStyle
import com.idepstudio.ziocamstamp.domain.model.LocationSnapshot
import com.idepstudio.ziocamstamp.domain.model.LogoOverlayConfig
import com.idepstudio.ziocamstamp.domain.model.MapCardShape
import com.idepstudio.ziocamstamp.domain.model.MapOverlayConfig
import com.idepstudio.ziocamstamp.domain.model.TimestampOverlayConfig
import com.idepstudio.ziocamstamp.domain.model.TimestampPosition
import com.idepstudio.ziocamstamp.rendering.map.MapSnapshotEngine
import com.idepstudio.ziocamstamp.rendering.timestamp.TimestampFormatter
import kotlinx.coroutines.delay
import java.io.File
import java.time.ZoneId
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.roundToInt

@Composable
fun RuleOfThirdsGridOverlay(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.fillMaxSize()) {
        val stroke = 1.dp.toPx()
        val lineColor = Color.White.copy(alpha = 0.24f)
        val thirdW = size.width / 3f
        val thirdH = size.height / 3f

        drawLine(lineColor, Offset(thirdW, 0f), Offset(thirdW, size.height), stroke)
        drawLine(lineColor, Offset(thirdW * 2f, 0f), Offset(thirdW * 2f, size.height), stroke)
        drawLine(lineColor, Offset(0f, thirdH), Offset(size.width, thirdH), stroke)
        drawLine(lineColor, Offset(0f, thirdH * 2f), Offset(size.width, thirdH * 2f), stroke)
    }
}

@Composable
fun HorizontalLevelOverlay(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    var rawRollDegrees by remember { mutableFloatStateOf(0f) }

    DisposableEffect(context) {
        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val accel = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        if (sensorManager == null || accel == null) {
            onDispose { }
        } else {
            val listener = object : SensorEventListener {
                override fun onSensorChanged(event: SensorEvent) {
                    val x = event.values[0]
                    val y = event.values[1]
                    val angle = Math.toDegrees(atan2(x.toDouble(), y.toDouble())).toFloat()
                    rawRollDegrees = angle.coerceIn(-45f, 45f)
                }

                override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
            }
            sensorManager.registerListener(listener, accel, SensorManager.SENSOR_DELAY_UI)
            onDispose { sensorManager.unregisterListener(listener) }
        }
    }

    val smoothRoll by animateFloatAsState(targetValue = rawRollDegrees, label = "level_roll")
    val isLevel = abs(smoothRoll) <= 1.8f
    val color = if (isLevel) ZioColors.PrimaryYellow else Color.White.copy(alpha = 0.65f)

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(22.dp)
                    .height(1.5.dp)
                    .background(Color.White.copy(alpha = 0.35f))
            )
            Box(
                modifier = Modifier
                    .width(56.dp)
                    .height(2.dp)
                    .rotate(-smoothRoll)
                    .background(color)
            )
            Box(
                modifier = Modifier
                    .width(22.dp)
                    .height(1.5.dp)
                    .background(Color.White.copy(alpha = 0.35f))
            )
        }
    }
}

@Composable
fun FocusReticleOverlay(
    focusPoint: Offset?,
    exposureSupported: Boolean = false,
    exposureIndex: Int = 0,
    exposureMin: Int = 0,
    exposureMax: Int = 0,
    exposureStepEv: Float = 0f,
    onExposureChange: (Int) -> Unit = {},
    modifier: Modifier = Modifier
) {
    if (focusPoint == null) return
    val density = LocalDensity.current
    val reticleSizePx = with(density) { 68.dp.toPx() }

    Box(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .offset {
                    IntOffset(
                        x = (focusPoint.x - reticleSizePx / 2f).roundToInt(),
                        y = (focusPoint.y - reticleSizePx / 2f).roundToInt()
                    )
                },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(68.dp)
                    .border(1.8.dp, ZioColors.PrimaryYellow, RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(5.dp)
                        .clip(RoundedCornerShape(50))
                        .background(ZioColors.PrimaryYellow)
                )
            }

            if (exposureSupported && exposureMax > exposureMin) {
                val range = (exposureMax - exposureMin).toFloat()
                val progress = ((exposureIndex - exposureMin) / range).coerceIn(0f, 1f)
                Column(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0x99090909))
                        .border(1.dp, ZioColors.PrimaryYellow.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                        .padding(horizontal = 7.dp, vertical = 8.dp)
                        .pointerInput(exposureMin, exposureMax, exposureIndex) {
                            detectVerticalDragGestures { change, dragAmount ->
                                change.consume()
                                val deltaSteps = (-dragAmount / 12f).roundToInt()
                                if (deltaSteps != 0) {
                                    onExposureChange((exposureIndex + deltaSteps).coerceIn(exposureMin, exposureMax))
                                }
                            }
                        },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WbSunny,
                        contentDescription = "EV",
                        tint = ZioColors.PrimaryYellow,
                        modifier = Modifier.size(14.dp)
                    )
                    Box(
                        modifier = Modifier
                            .width(4.dp)
                            .height(74.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(Color.White.copy(alpha = 0.25f)),
                        contentAlignment = Alignment.BottomCenter
                    ) {
                        Box(
                            modifier = Modifier
                                .width(4.dp)
                                .height((74f * progress).dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(ZioColors.PrimaryYellow)
                        )
                    }
                    Text(
                        text = String.format(java.util.Locale.US, "%+.1f", exposureIndex * exposureStepEv),
                        style = TextStyle(
                            fontFamily = FontFamily.Monospace,
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = Color.White
                    )
                }
            }
        }
    }
}

/**
 * Live viewfinder preview matching StampedPhotoRenderer's authentic, understated typography.
 */
@Composable
fun LiveTimestampHudPreview(
    config: TimestampOverlayConfig,
    location: LocationSnapshot?,
    isLandscape: Boolean = false,
    modifier: Modifier = Modifier
) {
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            nowMillis = System.currentTimeMillis()
            delay(1_000L)
        }
    }

    val locale = currentAppLocale()
    val block = remember(nowMillis, config, location, locale) {
        TimestampFormatter.format(
            captureInstantUtc = nowMillis,
            captureZoneId = ZoneId.systemDefault(),
            config = config,
            location = location,
            locale = locale
        )
    }

    val isRight = config.position == TimestampPosition.BOTTOM_RIGHT ||
        config.position == TimestampPosition.TOP_RIGHT
    val textAlign = if (isRight) TextAlign.End else TextAlign.Start
    val textShadow = Shadow(
        color = Color.Black.copy(alpha = 0.78f),
        offset = Offset(0f, 1.5f),
        blurRadius = 4f
    )

    val containerBg = if (config.showScrimBackground) {
        Color(0x7A0A0A0A)
    } else {
        Color.Transparent
    }

    Row(
        modifier = modifier
            .widthIn(max = if (isLandscape) 380.dp else 235.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(containerBg)
            .padding(
                horizontal = if (config.showScrimBackground) 10.dp else 2.dp,
                vertical = if (config.showScrimBackground) 7.dp else 2.dp
            )
            .height(IntrinsicSize.Min),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (config.showAccentBar && !isRight) {
            Box(
                modifier = Modifier
                    .width(2.5.dp)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(2.dp))
                    .background(ZioColors.PrimaryYellow)
            )
        }

        Column(
            horizontalAlignment = if (isRight) Alignment.End else Alignment.Start,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            block.modeTag?.let { tag ->
                Text(
                    text = tag,
                    style = TextStyle(
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 9.sp,
                        letterSpacing = 0.8.sp,
                        shadow = textShadow
                    ),
                    color = ZioColors.PrimaryYellow,
                    textAlign = textAlign
                )
            }

            Text(
                text = block.primaryDateTimeLine,
                style = TextStyle(
                    fontFamily = FontFamily.SansSerif,
                    fontWeight = FontWeight.Bold,
                    fontSize = if (isLandscape) 15.sp else 13.sp,
                    lineHeight = if (isLandscape) 19.sp else 16.sp,
                    shadow = textShadow
                ),
                color = Color.White,
                textAlign = textAlign
            )

            block.addressLine?.let { addr ->
                Text(
                    text = addr,
                    style = TextStyle(
                        fontFamily = FontFamily.SansSerif,
                        fontWeight = FontWeight.Normal,
                        fontSize = if (isLandscape) 12.sp else 10.5.sp,
                        lineHeight = if (isLandscape) 16.sp else 14.sp,
                        shadow = textShadow
                    ),
                    color = Color(0xEEF5F5F5),
                    textAlign = textAlign
                )
            }

            block.telemetryLine?.let { tel ->
                Text(
                    text = tel,
                    style = TextStyle(
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Normal,
                        fontSize = if (isLandscape) 11.sp else 9.5.sp,
                        lineHeight = if (isLandscape) 15.sp else 13.sp,
                        shadow = textShadow
                    ),
                    color = Color(0xDCE8E8E8),
                    textAlign = textAlign
                )
            }

            block.weatherLine?.let { weather ->
                val weatherIcon = when (block.weatherCode) {
                    0 -> Icons.Rounded.WbSunny
                    1, 2, 3, 45, 48 -> Icons.Rounded.Cloud
                    51, 53, 55, 56, 57, 61, 63, 65, 66, 67, 80, 81, 82 -> Icons.Rounded.WaterDrop
                    95, 96, 99 -> Icons.Rounded.Thunderstorm
                    else -> Icons.Rounded.Thermostat
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Thermostat,
                        contentDescription = null,
                        tint = ZioColors.PrimaryYellow,
                        modifier = Modifier.size(if (isLandscape) 13.dp else 11.dp)
                    )
                    Icon(
                        imageVector = weatherIcon,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(if (isLandscape) 13.dp else 11.dp)
                    )
                    Text(
                        text = weather,
                        style = TextStyle(
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Medium,
                            fontSize = if (isLandscape) 11.sp else 9.5.sp,
                            lineHeight = if (isLandscape) 15.sp else 13.sp,
                            shadow = textShadow
                        ),
                        color = Color(0xFFF5F5F5),
                        textAlign = textAlign
                    )
                }
            }

            block.metadataLine?.let { meta ->
                Text(
                    text = meta,
                    style = TextStyle(
                        fontFamily = FontFamily.SansSerif,
                        fontWeight = FontWeight.Normal,
                        fontSize = 10.sp,
                        lineHeight = 13.sp,
                        shadow = textShadow
                    ),
                    color = Color(0xE0F0F0F0),
                    textAlign = textAlign
                )
            }
        }

        if (config.showAccentBar && isRight) {
            Box(
                modifier = Modifier
                    .width(2.5.dp)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(2.dp))
                    .background(ZioColors.PrimaryYellow)
            )
        }
    }
}

/**
 * Crash-proof WYSIWYG MapLibre Mini Map Card rendered via MapSnapshotEngine as a pure Compose Image.
 * Avoids running a second OpenGL MapView on top of CameraX PreviewView (zero EGL/GPU conflicts on
 * real ARM64 Android 12-15 phones) while matching the final exported stamped photo 1:1.
 */
@Composable
fun LiveCameraMiniMapOverlay(
    mapSnapshotEngine: MapSnapshotEngine,
    config: MapOverlayConfig,
    location: LocationSnapshot?,
    cardWidth: Dp,
    modifier: Modifier = Modifier
) {
    if (!config.enabled) return
    val lat = location?.latitude ?: -6.2000
    val lon = location?.longitude ?: 106.8167
    // Quantize to ~35m so tiny GPS jitter does not thrash snapshot rendering
    val qLat = (lat * 3000.0).roundToInt() / 3000.0
    val qLon = (lon * 3000.0).roundToInt() / 3000.0

    val cardHeight = cardWidth / config.shape.aspectWidthOverHeight
    val cornerDp = if (config.shape == MapCardShape.ROUNDED) 18.dp else 10.dp

    var renderedMap by remember { mutableStateOf<ImageBitmap?>(null) }

    LaunchedEffect(
        qLat,
        qLon,
        config.style,
        config.zoomLevel,
        config.pinColor,
        config.opacity,
        config.showMiniCompass,
        config.showScaleBar,
        config.customSatelliteTileUrl
    ) {
        val targetLoc = (location ?: LocationSnapshot(latitude = qLat, longitude = qLon))
            .copy(latitude = qLat, longitude = qLon)
        val bmp = runCatching {
            mapSnapshotEngine.captureMapCard(
                location = targetLoc,
                config = config,
                widthPx = 220,
                heightPx = 220,
                drawHeadingCone = false // Drawn smoothly at 60fps in Compose below
            )
        }.getOrNull()
        if (bmp != null) {
            renderedMap = bmp.asImageBitmap()
        }
    }

    val liveHeading by animateFloatAsState(
        targetValue = location?.headingDegrees ?: 0f,
        label = "map_heading_cone"
    )

    Box(
        modifier = modifier
            .width(cardWidth)
            .height(cardHeight)
            .clip(RoundedCornerShape(cornerDp))
            .background(Color(0xCC0E1014))
            .border(1.dp, Color.White.copy(alpha = 0.38f), RoundedCornerShape(cornerDp))
    ) {
        val mapImg = renderedMap
        if (mapImg != null) {
            Image(
                bitmap = mapImg,
                contentDescription = "Live Map Preview",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            // Subtle architectural placeholder while MapLibre snapshot loads (no OpenGL conflict)
            Canvas(modifier = Modifier.fillMaxSize()) {
                val grid = Color.White.copy(alpha = 0.08f)
                val step = size.width / 4f
                for (i in 1..3) {
                    drawLine(grid, Offset(step * i, 0f), Offset(step * i, size.height), 1f)
                    drawLine(grid, Offset(0f, step * i), Offset(size.width, step * i), 1f)
                }
            }
            if (config.showMiniCompass) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(5.dp)
                        .size(20.dp)
                        .clip(androidx.compose.foundation.shape.CircleShape)
                        .background(Color(0xB3090909)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Explore,
                        contentDescription = "Compass",
                        tint = ZioColors.PrimaryYellow,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }

        // Smooth 60fps Live Directional Camera Heading Spotlight Cone ("sorot arah kamera")
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            val coneRadius = kotlin.math.min(size.width, size.height) * 0.32f
            val sweepDeg = 62f
            val startAngle = (liveHeading - 90f) - sweepDeg / 2f
            drawArc(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xB836C98F),
                        Color(0x5A36C98F),
                        Color(0x0036C98F)
                    ),
                    center = Offset(cx, cy),
                    radius = coneRadius
                ),
                startAngle = startAngle,
                sweepAngle = sweepDeg,
                useCenter = true,
                topLeft = Offset(cx - coneRadius, cy - coneRadius),
                size = Size(coneRadius * 2f, coneRadius * 2f)
            )
        }

        // Crisp center location pin above the directional beam
        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .size(18.dp)
                .clip(androidx.compose.foundation.shape.CircleShape)
                .background(Color(config.pinColor.argbHex).copy(alpha = 0.28f)),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(9.dp)
                    .clip(androidx.compose.foundation.shape.CircleShape)
                    .background(Color.White)
                    .padding(1.5.dp)
                    .clip(androidx.compose.foundation.shape.CircleShape)
                    .background(Color(config.pinColor.argbHex))
            )
        }
    }
}

/**
 * Unified single card combining the Activity/Purpose capsule ("[ Absensi ] 16:11") cleanly
 * above the translucent MapLibre thumbnail + Timestamp & Location block.
 * Matches StampedPhotoRenderer 1:1 in both Portrait and Landscape.
 */
@Composable
fun LiveUnifiedStampAndMapHud(
    timestampConfig: TimestampOverlayConfig,
    mapConfig: MapOverlayConfig,
    mapSnapshotEngine: MapSnapshotEngine,
    location: LocationSnapshot?,
    isLandscape: Boolean,
    modifier: Modifier = Modifier
) {
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            nowMillis = System.currentTimeMillis()
            delay(1_000L)
        }
    }
    val locale = currentAppLocale()
    val liveBlock = remember(nowMillis, timestampConfig, location, locale) {
        TimestampFormatter.format(
            captureInstantUtc = nowMillis,
            captureZoneId = ZoneId.systemDefault(),
            config = timestampConfig,
            location = location,
            locale = locale
        )
    }

    val bg = if (timestampConfig.showScrimBackground || mapConfig.enabled) {
        Color(0x9609090B)
    } else {
        Color.Transparent
    }
    val mapSize = if (isLandscape) 110.dp else 92.dp
    val isRight = timestampConfig.position == TimestampPosition.BOTTOM_RIGHT ||
        timestampConfig.position == TimestampPosition.TOP_RIGHT
    val isTop = timestampConfig.position == TimestampPosition.TOP_LEFT ||
        timestampConfig.position == TimestampPosition.TOP_RIGHT

    val activityCapsule: @Composable () -> Unit = {
        val label = liveBlock.activityLabel
        if (!label.isNullOrBlank()) {
            ActivityPurposeBadgeView(
                label = label,
                timeText = liveBlock.compactTimeBadge,
                style = timestampConfig.activityBadgeStyle,
                opacity = timestampConfig.activityBadgeOpacity,
                isLandscape = isLandscape
            )
        }
    }

    Column(
        modifier = modifier,
        horizontalAlignment = if (isRight) Alignment.End else Alignment.Start,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (!isTop) {
            activityCapsule()
        }

        Row(
            modifier = Modifier
                .widthIn(max = if (isLandscape) 520.dp else 372.dp)
                .clip(RoundedCornerShape(13.dp))
                .background(bg)
                .border(
                    width = if (timestampConfig.showScrimBackground || mapConfig.enabled) 1.dp else 0.dp,
                    color = Color.White.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(13.dp)
                )
                .padding(horizontal = if (isLandscape) 11.dp else 9.dp, vertical = if (isLandscape) 9.dp else 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (isLandscape) 11.dp else 9.dp)
        ) {
            if (mapConfig.enabled) {
                LiveCameraMiniMapOverlay(
                    mapSnapshotEngine = mapSnapshotEngine,
                    config = mapConfig.copy(shape = MapCardShape.SQUARE),
                    location = location,
                    cardWidth = mapSize
                )
            }

            LiveTimestampHudPreview(
                config = timestampConfig.copy(showScrimBackground = false),
                location = location,
                isLandscape = isLandscape,
                modifier = Modifier.weight(1f, fill = false)
            )
        }

        if (isTop) {
            activityCapsule()
        }
    }
}

/**
 * Reusable 5-Model Activity/Purpose Badge composable shared by Camera Live HUD & Studio Preview.
 * Matches StampedPhotoRenderer 1:1 across all 5 ActivityBadgeStyle models and opacity settings.
 */
@Composable
fun ActivityPurposeBadgeView(
    label: String,
    timeText: String,
    style: ActivityBadgeStyle,
    opacity: Float,
    isLandscape: Boolean = false,
    modifier: Modifier = Modifier
) {
    val clampedOpacity = opacity.coerceIn(0.35f, 1.0f)
    val labelFont = if (isLandscape) 13.sp else 11.5.sp
    val timeFont = if (isLandscape) 15.sp else 13.5.sp
    val shape = when (style) {
        ActivityBadgeStyle.MINIMAL_TAG -> RoundedCornerShape(6.dp)
        ActivityBadgeStyle.GLASS_OUTLINE -> RoundedCornerShape(50)
        else -> RoundedCornerShape(9.dp)
    }

    when (style) {
        ActivityBadgeStyle.CLASSIC_PILL -> {
            Row(
                modifier = modifier
                    .alpha(clampedOpacity)
                    .clip(shape)
                    .background(Color(0xF5FFFFFF))
                    .padding(horizontal = 4.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(ZioColors.PrimaryYellow)
                        .padding(horizontal = if (isLandscape) 9.dp else 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = label,
                        style = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.ExtraBold, fontSize = labelFont),
                        color = Color(0xFF0F0F12),
                        maxLines = 1
                    )
                }
                if (timeText.isNotBlank()) {
                    Text(
                        text = timeText,
                        style = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.ExtraBold, fontSize = timeFont),
                        color = Color(0xFF12234C),
                        modifier = Modifier.padding(end = 5.dp),
                        maxLines = 1
                    )
                }
            }
        }

        ActivityBadgeStyle.DARK_PRO -> {
            Row(
                modifier = modifier
                    .alpha(clampedOpacity)
                    .clip(shape)
                    .background(Color(0xE00E0E12))
                    .border(1.dp, ZioColors.PrimaryYellow.copy(alpha = 0.82f), shape)
                    .padding(horizontal = 4.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(ZioColors.PrimaryYellow.copy(alpha = 0.22f))
                        .padding(horizontal = if (isLandscape) 9.dp else 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = label,
                        style = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.ExtraBold, fontSize = labelFont),
                        color = ZioColors.PrimaryYellow,
                        maxLines = 1
                    )
                }
                if (timeText.isNotBlank()) {
                    Text(
                        text = timeText,
                        style = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.ExtraBold, fontSize = timeFont),
                        color = Color.White,
                        modifier = Modifier.padding(end = 5.dp),
                        maxLines = 1
                    )
                }
            }
        }

        ActivityBadgeStyle.SOLID_YELLOW -> {
            Row(
                modifier = modifier
                    .alpha(clampedOpacity)
                    .clip(shape)
                    .background(ZioColors.PrimaryYellow)
                    .padding(horizontal = 5.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = label,
                    style = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.ExtraBold, fontSize = labelFont),
                    color = Color(0xFF0F0F12),
                    modifier = Modifier.padding(start = 4.dp),
                    maxLines = 1
                )
                if (timeText.isNotBlank()) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color(0xFF0F0F12))
                            .padding(horizontal = 7.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = timeText,
                            style = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.ExtraBold, fontSize = labelFont),
                            color = ZioColors.PrimaryYellow,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        ActivityBadgeStyle.GLASS_OUTLINE -> {
            Row(
                modifier = modifier
                    .alpha(clampedOpacity)
                    .clip(shape)
                    .background(Color(0xA60C0E12))
                    .border(1.dp, Color.White.copy(alpha = 0.78f), shape)
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(androidx.compose.foundation.shape.CircleShape)
                        .background(ZioColors.PrimaryYellow)
                )
                Text(
                    text = label,
                    style = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold, fontSize = labelFont),
                    color = Color.White,
                    maxLines = 1
                )
                if (timeText.isNotBlank()) {
                    Text(
                        text = timeText,
                        style = TextStyle(fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = labelFont),
                        color = ZioColors.PrimaryYellow,
                        maxLines = 1
                    )
                }
            }
        }

        ActivityBadgeStyle.MINIMAL_TAG -> {
            Row(
                modifier = modifier
                    .alpha(clampedOpacity)
                    .clip(shape)
                    .background(Color(0xCC0A0A0E))
                    .padding(horizontal = 7.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .width(3.dp)
                        .height(15.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(ZioColors.PrimaryYellow)
                )
                Text(
                    text = label.uppercase(),
                    style = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold, fontSize = labelFont, letterSpacing = 0.5.sp),
                    color = Color.White,
                    maxLines = 1
                )
                if (timeText.isNotBlank()) {
                    Text(
                        text = timeText,
                        style = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.ExtraBold, fontSize = timeFont),
                        color = ZioColors.PrimaryYellow,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

/**
 * Clean vertical right-edge "Time Verified" shield trust badge watermark
 * (no random code, matches StampedPhotoRenderer 1:1 in both Portrait & Landscape).
 */
@Composable
fun LiveRightEdgeTrustWatermark(
    visible: Boolean,
    modifier: Modifier = Modifier
) {
    if (!visible) return
    val textShadow = Shadow(
        color = Color.Black.copy(alpha = 0.72f),
        offset = Offset(0f, 1f),
        blurRadius = 3f
    )
    Row(
        modifier = modifier
            .layout { measurable, constraints ->
                val placeable = measurable.measure(constraints)
                layout(placeable.height, placeable.width) {
                    placeable.place(
                        x = -(placeable.width - placeable.height) / 2,
                        y = (placeable.width - placeable.height) / 2
                    )
                }
            }
            .rotate(-90f),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            imageVector = Icons.Rounded.VerifiedUser,
            contentDescription = null,
            tint = ZioColors.PrimaryYellow.copy(alpha = 0.90f),
            modifier = Modifier.size(12.dp)
        )
        Text(
            text = "Time Verified",
            style = TextStyle(
                fontFamily = FontFamily.SansSerif,
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp,
                letterSpacing = 0.4.sp,
                shadow = textShadow
            ),
            color = Color.White.copy(alpha = 0.85f),
            maxLines = 1
        )
    }
}

/**
 * WYSIWYG Live Logo Overlay rendered inside the Camera viewfinder using the exact
 * normalized 0..1 coordinates used by StampedPhotoRenderer.
 */
@Composable
fun LiveCameraLogoOverlay(
    logoConfig: LogoOverlayConfig,
    modifier: Modifier = Modifier
) {
    val path = logoConfig.logoFilePath ?: return
    if (!logoConfig.enabled || path.isBlank()) return
    val file = remember(path) { File(path) }
    if (!file.exists()) return

    val cfg = logoConfig.clamped()
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val density = LocalDensity.current
        val canvasW = with(density) { maxWidth.toPx() }
        val canvasH = with(density) { maxHeight.toPx() }
        val logoWidthDp = maxWidth * cfg.widthFraction
        val logoWidthPx = canvasW * cfg.widthFraction
        val cxPx = canvasW * cfg.centerX
        val cyPx = canvasH * cfg.centerY

        AsyncImage(
            model = file,
            contentDescription = "Active Logo",
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .offset {
                    IntOffset(
                        x = (cxPx - logoWidthPx / 2f).roundToInt(),
                        y = (cyPx - logoWidthPx / 2f).roundToInt()
                    )
                }
                .size(logoWidthDp)
                .rotate(cfg.rotationDegrees)
                .alpha(cfg.opacity)
        )
    }
}
