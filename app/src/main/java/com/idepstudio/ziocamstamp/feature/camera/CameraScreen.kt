package com.idepstudio.ziocamstamp.feature.camera

import android.Manifest
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.RenderEffect
import android.media.MediaActionSound
import android.os.Build
import android.view.OrientationEventListener
import android.view.Surface
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.AspectRatio
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Cameraswitch
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FaceRetouchingNatural
import androidx.compose.material.icons.rounded.FlashAuto
import androidx.compose.material.icons.rounded.FlashOff
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.GridOff
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.HistoryToggleOff
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.idepstudio.ziocamstamp.core.designsystem.components.BadgeTone
import com.idepstudio.ziocamstamp.core.designsystem.components.ZioCard
import com.idepstudio.ziocamstamp.core.designsystem.components.ZioPrimaryButton
import com.idepstudio.ziocamstamp.core.designsystem.components.ZioStatusBadge
import com.idepstudio.ziocamstamp.core.designsystem.theme.ZioColors
import com.idepstudio.ziocamstamp.core.designsystem.theme.ZioTextStyles
import com.idepstudio.ziocamstamp.core.i18n.LocalAppLanguage
import com.idepstudio.ziocamstamp.core.i18n.tr
import com.idepstudio.ziocamstamp.domain.model.ActivityBadgeStyle
import com.idepstudio.ziocamstamp.domain.model.AppLanguage
import com.idepstudio.ziocamstamp.domain.model.AspectRatioOption
import com.idepstudio.ziocamstamp.domain.model.CameraCaptureState
import com.idepstudio.ziocamstamp.domain.model.CameraFilterOption
import com.idepstudio.ziocamstamp.domain.model.CameraLensFacing
import com.idepstudio.ziocamstamp.domain.model.DEFAULT_ACTIVITY_LABELS
import com.idepstudio.ziocamstamp.domain.model.DEFAULT_ACTIVITY_LABELS_EN
import com.idepstudio.ziocamstamp.domain.model.FlashOption
import com.idepstudio.ziocamstamp.domain.model.TimestampMode
import com.idepstudio.ziocamstamp.domain.model.TimestampPosition
import com.idepstudio.ziocamstamp.rendering.timestamp.CameraFilterProcessor
import kotlinx.coroutines.delay
import java.util.Locale
import java.util.concurrent.TimeUnit

@Composable
fun CameraScreen(
    onOpenSettings: () -> Unit,
    onOpenGallery: () -> Unit = {},
    onNavigateHome: () -> Unit = {},
    viewModel: CameraViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val requiredPermissions = remember {
        buildList {
            add(Manifest.permission.CAMERA)
            add(Manifest.permission.ACCESS_FINE_LOCATION)
            add(Manifest.permission.ACCESS_COARSE_LOCATION)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                add(Manifest.permission.READ_MEDIA_IMAGES)
            } else {
                add(Manifest.permission.READ_EXTERNAL_STORAGE)
            }
        }.toTypedArray()
    }

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.CAMERA
            ) == PackageManager.PERMISSION_GRANTED
        )
    }

    val multiPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        hasCameraPermission = results[Manifest.permission.CAMERA] == true ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        viewModel.startLocationTracking()
    }

    if (!hasCameraPermission) {
        CameraPermissionRationaleView(
            onRequestPermission = { multiPermissionLauncher.launch(requiredPermissions) }
        )
        return
    }

    LiveCameraXView(
        viewModel = viewModel,
        onOpenSettings = onOpenSettings,
        onOpenGallery = onOpenGallery,
        onNavigateHome = onNavigateHome
    )
}

@Composable
private fun CameraPermissionRationaleView(
    onRequestPermission: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ZioColors.Background)
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        ZioCard(modifier = Modifier.fillMaxWidth(), accentBorder = true) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .background(ZioColors.YellowMuted)
                        .border(1.5.dp, ZioColors.PrimaryYellow, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LockOpen,
                        contentDescription = null,
                        tint = ZioColors.PrimaryYellow,
                        modifier = Modifier.size(34.dp)
                    )
                }

                Text(
                    text = tr(
                        "Izinkan Akses Kamera, Lokasi & Galeri",
                        "Allow Camera, Location & Gallery Access"
                    ),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center
                )

                Text(
                    text = tr(
                        "ZioCamStamp membutuhkan izin Kamera, Lokasi (untuk peta & alamat), serta Galeri agar foto dokumentasi dapat langsung disimpan dan disinkronkan.",
                        "ZioCamStamp requires Camera, Location (for live map & address), and Gallery access so your stamped documentation photos save directly to your device."
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(4.dp))

                ZioPrimaryButton(
                    text = tr("Berikan Izin Akses", "Grant Permissions"),
                    icon = Icons.Rounded.CameraAlt,
                    onClick = onRequestPermission,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun LiveCameraXView(
    viewModel: CameraViewModel,
    onOpenSettings: () -> Unit,
    onOpenGallery: () -> Unit,
    onNavigateHome: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val mapConfig by viewModel.mapOverlayConfig.collectAsStateWithLifecycle()
    val logoConfig by viewModel.logoOverlayConfig.collectAsStateWithLifecycle()
    val locationSnapshot by viewModel.locationSnapshot.collectAsStateWithLifecycle()
    val latestPhotoUri by viewModel.latestPhotoUri.collectAsStateWithLifecycle()

    val shutterSound = remember {
        runCatching {
            MediaActionSound().apply {
                load(MediaActionSound.SHUTTER_CLICK)
            }
        }.getOrNull()
    }

    DisposableEffect(Unit) {
        viewModel.startLocationTracking()
        onDispose {
            viewModel.stopLocationTracking()
            runCatching { shutterSound?.release() }
        }
    }

    val previewView = remember {
        PreviewView(context).apply {
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
            scaleType = PreviewView.ScaleType.FILL_CENTER
        }
    }

    var boundCamera by remember { mutableStateOf<Camera?>(null) }
    var imageCapture by remember { mutableStateOf<ImageCapture?>(null) }
    var previewUseCaseRef by remember { mutableStateOf<Preview?>(null) }
    var focusPoint by remember { mutableStateOf<Offset?>(null) }
    var showShutterFlash by remember { mutableStateOf(false) }
    var showFilterPicker by remember { mutableStateOf(false) }
    var showActivityPicker by remember { mutableStateOf(false) }

    // Keep CameraX capture & preview targetRotation accurate across Portrait, Landscape-Left & Landscape-Right
    DisposableEffect(context) {
        val listener = object : OrientationEventListener(context) {
            override fun onOrientationChanged(orientation: Int) {
                if (orientation == ORIENTATION_UNKNOWN) return
                val rotation = when (orientation) {
                    in 45..134 -> Surface.ROTATION_270
                    in 135..224 -> Surface.ROTATION_180
                    in 225..314 -> Surface.ROTATION_90
                    else -> Surface.ROTATION_0
                }
                imageCapture?.targetRotation = rotation
                previewUseCaseRef?.targetRotation = rotation
            }
        }
        if (listener.canDetectOrientation()) {
            listener.enable()
        }
        onDispose {
            listener.disable()
        }
    }

    val isManualActive = uiState.timestampConfig.mode != TimestampMode.LIVE ||
        uiState.timestampConfig.useManualLocation

    // Apply live real-time ColorMatrix filter to CameraX PreviewView (Android 12+ RenderEffect!)
    LaunchedEffect(uiState.activeFilter, previewView) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            runCatching {
                val values = CameraFilterProcessor.colorMatrixValuesForLivePreview(uiState.activeFilter)
                previewView.setRenderEffect(
                    if (values != null) {
                        RenderEffect.createColorFilterEffect(ColorMatrixColorFilter(ColorMatrix(values)))
                    } else {
                        null
                    }
                )
            }
        }
    }

    LaunchedEffect(showShutterFlash) {
        if (showShutterFlash) {
            delay(130L)
            showShutterFlash = false
        }
    }

    LaunchedEffect(focusPoint, uiState.exposureIndex) {
        if (focusPoint != null) {
            delay(3_200L)
            focusPoint = null
        }
    }

    // Bind CameraX whenever lensFacing, aspectRatio, or orientation changes
    DisposableEffect(lifecycleOwner, uiState.lensFacing, uiState.aspectRatio, isLandscape) {
        val providerFuture = ProcessCameraProvider.getInstance(context)
        val mainExecutor = ContextCompat.getMainExecutor(context)
        var providerRef: ProcessCameraProvider? = null
        var disposed = false

        providerFuture.addListener({
            if (disposed) return@addListener
            runCatching {
                val cameraProvider = providerFuture.get()
                if (disposed) return@addListener
                providerRef = cameraProvider

                val cameraSelector = if (uiState.lensFacing == CameraLensFacing.FRONT) {
                    CameraSelector.DEFAULT_FRONT_CAMERA
                } else {
                    CameraSelector.DEFAULT_BACK_CAMERA
                }

                @Suppress("DEPRECATION")
                val targetAspect = when (uiState.aspectRatio) {
                    AspectRatioOption.RATIO_16_9, AspectRatioOption.FULL -> AspectRatio.RATIO_16_9
                    AspectRatioOption.RATIO_3_4, AspectRatioOption.RATIO_4_5, AspectRatioOption.RATIO_1_1 -> AspectRatio.RATIO_4_3
                }

                val displayRotation = previewView.display?.rotation ?: Surface.ROTATION_0

                @Suppress("DEPRECATION")
                val previewUseCase = Preview.Builder()
                    .setTargetAspectRatio(targetAspect)
                    .setTargetRotation(displayRotation)
                    .build()
                    .also { it.surfaceProvider = previewView.surfaceProvider }

                @Suppress("DEPRECATION")
                val captureUseCase = ImageCapture.Builder()
                    .setCaptureMode(ImageCapture.CAPTURE_MODE_MAXIMIZE_QUALITY)
                    .setTargetAspectRatio(targetAspect)
                    .setTargetRotation(displayRotation)
                    .setJpegQuality(prefs.jpegQuality.coerceIn(70, 100))
                    .build()

                cameraProvider.unbindAll()
                val camera = cameraProvider.bindToLifecycle(
                    lifecycleOwner,
                    cameraSelector,
                    previewUseCase,
                    captureUseCase
                )

                boundCamera = camera
                imageCapture = captureUseCase
                previewUseCaseRef = previewUseCase
                viewModel.onCameraBound(cameraProvider, camera.cameraInfo)
            }.onFailure { err ->
                viewModel.onCameraBindError(err.localizedMessage ?: "Gagal menginisialisasi kamera")
            }
        }, mainExecutor)

        onDispose {
            disposed = true
            runCatching { providerRef?.unbindAll() }
        }
    }

    // Sync Flash, Zoom, and Exposure EV to CameraControl
    LaunchedEffect(uiState.flashOption, imageCapture) {
        val capture = imageCapture ?: return@LaunchedEffect
        capture.flashMode = when (uiState.flashOption) {
            FlashOption.AUTO -> ImageCapture.FLASH_MODE_AUTO
            FlashOption.ON -> ImageCapture.FLASH_MODE_ON
            FlashOption.OFF -> ImageCapture.FLASH_MODE_OFF
        }
    }

    LaunchedEffect(uiState.zoomRatio, boundCamera) {
        runCatching { boundCamera?.cameraControl?.setZoomRatio(uiState.zoomRatio) }
    }

    LaunchedEffect(uiState.exposureIndex, boundCamera) {
        if (uiState.capabilities.isExposureSupported) {
            runCatching { boundCamera?.cameraControl?.setExposureCompensationIndex(uiState.exposureIndex) }
        }
    }

    val performCapture: () -> Unit = {
        val capture = imageCapture
        if (capture == null) {
            viewModel.onCaptureFailed("Kamera belum siap")
        } else {
            showShutterFlash = true
            runCatching { shutterSound?.play(MediaActionSound.SHUTTER_CLICK) }
            val tempFile = viewModel.mediaStorageRepository.createTempCaptureFile()
            val outputOptions = ImageCapture.OutputFileOptions.Builder(tempFile).build()

            capture.takePicture(
                outputOptions,
                ContextCompat.getMainExecutor(context),
                object : ImageCapture.OnImageSavedCallback {
                    override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                        viewModel.onRawPhotoCaptured(tempFile, isLandscape = isLandscape)
                    }

                    override fun onError(exception: ImageCaptureException) {
                        runCatching { tempFile.delete() }
                        viewModel.onCaptureFailed(exception.localizedMessage ?: "Gagal mengambil foto")
                    }
                }
            )
        }
    }

    // Reusable Viewfinder composable used in both Portrait & Landscape (100% WYSIWYG!)
    val viewfinderContent: @Composable (Modifier) -> Unit = { containerModifier ->
        Box(
            modifier = containerModifier
                .clipToBounds()
                .background(Color.Black),
            contentAlignment = Alignment.Center
        ) {
            val ratio = uiState.aspectRatio.ratioForOrientation(isLandscape)
            val previewModifier = if (ratio == null) {
                Modifier.fillMaxSize()
            } else {
                Modifier.aspectRatio(ratio, matchHeightConstraintsFirst = isLandscape)
            }

            Box(
                modifier = previewModifier
                    .clip(RoundedCornerShape(if (ratio == null) 0.dp else 12.dp))
                    .pointerInput(boundCamera) {
                        detectTapGestures { offset ->
                            focusPoint = offset
                            runCatching {
                                val meteringFactory = previewView.meteringPointFactory
                                val point = meteringFactory.createPoint(offset.x, offset.y)
                                val action = FocusMeteringAction.Builder(point)
                                    .setAutoCancelDuration(3, TimeUnit.SECONDS)
                                    .build()
                                boundCamera?.cameraControl?.startFocusAndMetering(action)
                            }
                        }
                    }
                    .pointerInput(uiState.capabilities) {
                        detectTransformGestures { _, _, zoomChange, _ ->
                            if (uiState.capabilities.isZoomSupported && zoomChange != 1f) {
                                viewModel.setZoomRatio(uiState.zoomRatio * zoomChange)
                            }
                        }
                    }
            ) {
                AndroidView(
                    factory = {
                        (previewView.parent as? android.view.ViewGroup)?.removeView(previewView)
                        previewView
                    },
                    modifier = Modifier.fillMaxSize()
                )

                if (uiState.showGrid) {
                    RuleOfThirdsGridOverlay()
                }

                if (uiState.showLevel) {
                    HorizontalLevelOverlay(
                        modifier = Modifier.align(Alignment.Center)
                    )
                }

                // Live WYSIWYG Logo Overlay (exact 0..1 placement matching final exported photo!)
                LiveCameraLogoOverlay(logoConfig = logoConfig)

                // Subtle vertical right-edge "ZioCamStamp Verified" shield watermark (1:1 with export)
                LiveRightEdgeTrustWatermark(
                    visible = uiState.timestampConfig.showTrustWatermark,
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(
                            end = if (isLandscape && ratio == null) 96.dp else 6.dp,
                            bottom = if (isLandscape) 36.dp else 96.dp
                        )
                )

                // Subtle tactile shutter flash feedback
                if (showShutterFlash) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.White.copy(alpha = 0.42f))
                    )
                }

                FocusReticleOverlay(
                    focusPoint = focusPoint,
                    exposureSupported = uiState.capabilities.isExposureSupported,
                    exposureIndex = uiState.exposureIndex,
                    exposureMin = uiState.capabilities.exposureMinIndex,
                    exposureMax = uiState.capabilities.exposureMaxIndex,
                    exposureStepEv = uiState.capabilities.exposureStepEv,
                    onExposureChange = viewModel::setExposureIndex
                )

                // Unified Map + Timestamp Card (1 cohesive card -> ZERO overlap!)
                val stampAlignment = when (uiState.timestampConfig.position) {
                    TimestampPosition.BOTTOM_LEFT -> Alignment.BottomStart
                    TimestampPosition.BOTTOM_RIGHT -> Alignment.BottomEnd
                    TimestampPosition.TOP_LEFT -> Alignment.TopStart
                    TimestampPosition.TOP_RIGHT -> Alignment.TopEnd
                }
                val extraBottomPad = if (!isLandscape && ratio == null) 114.dp else 12.dp
                val extraTopPad = if (!isLandscape && ratio == null) 64.dp else 12.dp

                LiveUnifiedStampAndMapHud(
                    timestampConfig = uiState.timestampConfig,
                    mapConfig = mapConfig,
                    mapSnapshotEngine = viewModel.mapSnapshotEngine,
                    location = if (prefs.includeLocationInOverlay) locationSnapshot else null,
                    isLandscape = isLandscape,
                    modifier = Modifier
                        .align(stampAlignment)
                        .padding(
                            start = 10.dp,
                            end = 10.dp,
                            top = extraTopPad,
                            bottom = extraBottomPad
                        )
                )

                // Countdown Overlay
                if (uiState.captureState == CameraCaptureState.COUNTDOWN && uiState.countdownRemaining > 0) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.4f))
                            .clickable { viewModel.cancelCountdown() },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "${uiState.countdownRemaining}",
                            style = ZioTextStyles.MonoTimestampLarge.copy(fontSize = 76.sp),
                            color = ZioColors.PrimaryYellow
                        )
                    }
                }
            }

            // Status / Error Toast Banner
            val bannerText = uiState.errorMessage ?: uiState.statusMessage
            if (bannerText != null) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 10.dp)
                ) {
                    ZioStatusBadge(
                        label = bannerText,
                        tone = if (uiState.errorMessage != null) BadgeTone.DANGER else BadgeTone.SUCCESS,
                        showDot = true
                    )
                }
            }
        }
    }

    if (isLandscape) {
        // Full-Screen Immersive Landscape Camera with Floating Collapsible Top HUD + Floating Right Shutter
        var showLandscapeHud by remember { mutableStateOf(true) }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
        ) {
            // Full-bleed wide viewfinder
            viewfinderContent(Modifier.fillMaxSize())

            // Floating Top HUD Overlay (collapsible & horizontally scrollable, never overlaps right shutter deck)
            Row(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(start = 12.dp, top = 12.dp, end = 104.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0x99090909))
                    .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(14.dp))
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                IconButton(onClick = onNavigateHome, modifier = Modifier.size(34.dp)) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Home",
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
                if (showLandscapeHud) {
                    HudChipButton(
                        icon = when (uiState.flashOption) {
                            FlashOption.AUTO -> Icons.Rounded.FlashAuto
                            FlashOption.ON -> Icons.Rounded.FlashOn
                            FlashOption.OFF -> Icons.Rounded.FlashOff
                        },
                        label = if (uiState.capabilities.isFlashSupported) uiState.flashOption.label else "N/A",
                        active = uiState.capabilities.isFlashSupported && uiState.flashOption != FlashOption.OFF,
                        enabled = uiState.capabilities.isFlashSupported,
                        onClick = viewModel::cycleFlash
                    )
                    HudChipButton(
                        icon = Icons.Rounded.Timer,
                        label = uiState.timerOption.label,
                        active = uiState.timerOption.seconds > 0,
                        onClick = viewModel::cycleTimer
                    )
                    HudChipButton(
                        icon = Icons.Rounded.AspectRatio,
                        label = uiState.aspectRatio.label,
                        active = false,
                        onClick = viewModel::cycleAspectRatio
                    )
                    HudChipButton(
                        icon = Icons.Rounded.FaceRetouchingNatural,
                        label = uiState.activeFilter.label,
                        active = uiState.activeFilter != CameraFilterOption.NONE,
                        onClick = viewModel::cycleFilter
                    )
                    val badgeOn = uiState.timestampConfig.activityBadgeEnabled && uiState.timestampConfig.activityLabel.isNotBlank()
                    HudChipButton(
                        icon = Icons.Rounded.BookmarkBorder,
                        label = if (badgeOn) uiState.timestampConfig.activityLabel else tr("Kegiatan", "Activity"),
                        active = badgeOn,
                        onClick = { showActivityPicker = true }
                    )
                    HudChipButton(
                        icon = Icons.Rounded.VerifiedUser,
                        label = if (uiState.timestampConfig.showTrustWatermark) "Verified" else tr("Off", "Off"),
                        active = uiState.timestampConfig.showTrustWatermark,
                        onClick = viewModel::toggleTrustWatermark
                    )
                    HudChipButton(
                        icon = if (uiState.showGrid) Icons.Rounded.GridOn else Icons.Rounded.GridOff,
                        label = "Grid",
                        active = uiState.showGrid,
                        onClick = viewModel::toggleGrid
                    )
                    IconButton(onClick = onOpenSettings, modifier = Modifier.size(34.dp)) {
                        Icon(
                            Icons.Rounded.Settings,
                            contentDescription = "Settings",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                IconButton(
                    onClick = { showLandscapeHud = !showLandscapeHud },
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(
                        imageVector = if (showLandscapeHud) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = if (showLandscapeHud) "Hide controls" else "Show controls",
                        tint = ZioColors.PrimaryYellow,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            // Floating Right-Side Shutter Deck (overlay on right edge)
            Column(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 14.dp)
                    .clip(RoundedCornerShape(28.dp))
                    .background(Color(0x99090909))
                    .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(28.dp))
                    .padding(horizontal = 10.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(ZioColors.Surface)
                        .border(1.dp, ZioColors.Border, CircleShape)
                        .clickable(enabled = uiState.capabilities.canSwitchCamera) {
                            viewModel.switchCamera()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Cameraswitch,
                        contentDescription = "Switch Camera",
                        tint = if (uiState.capabilities.canSwitchCamera) Color.White else ZioColors.TextTertiary,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Box(
                    modifier = Modifier
                        .size(68.dp)
                        .clip(CircleShape)
                        .border(3.5.dp, ZioColors.PrimaryYellow, CircleShape)
                        .padding(5.dp)
                        .clip(CircleShape)
                        .background(if (uiState.canCapture) Color.White else ZioColors.ElevatedSurface)
                        .clickable(enabled = uiState.canCapture) {
                            viewModel.requestCapture(performCapture)
                        },
                    contentAlignment = Alignment.Center
                ) {
                    if (uiState.captureState == CameraCaptureState.CAPTURING ||
                        uiState.captureState == CameraCaptureState.PROCESSING
                    ) {
                        CircularProgressIndicator(
                            color = ZioColors.PrimaryYellow,
                            strokeWidth = 3.dp,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(ZioColors.Surface)
                        .border(1.dp, ZioColors.Border, RoundedCornerShape(12.dp))
                        .clickable(onClick = onOpenGallery),
                    contentAlignment = Alignment.Center
                ) {
                    val thumb = uiState.lastCapturedUri ?: latestPhotoUri
                    if (thumb != null) {
                        AsyncImage(
                            model = thumb,
                            contentDescription = "Latest photo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.PhotoLibrary,
                            contentDescription = "Gallery",
                            tint = ZioColors.TextSecondary,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }
        }
    } else {
        // Portrait Camera Mode: Full-screen camera canvas with translucent floating top HUD & bottom shutter
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
        ) {
            // Camera Viewfinder (expands full-bleed on Full, or resizes accurately to 3:4 / 4:5 / 1:1 / 16:9)
            viewfinderContent(Modifier.fillMaxSize())

            // Clean Uncluttered Translucent Top HUD Bar (only essential pills; More expands cleanly below!)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0x94090909))
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    HudChipButton(
                        icon = when (uiState.flashOption) {
                            FlashOption.AUTO -> Icons.Rounded.FlashAuto
                            FlashOption.ON -> Icons.Rounded.FlashOn
                            FlashOption.OFF -> Icons.Rounded.FlashOff
                        },
                        label = if (uiState.capabilities.isFlashSupported) uiState.flashOption.label else "N/A",
                        active = uiState.capabilities.isFlashSupported && uiState.flashOption != FlashOption.OFF,
                        enabled = uiState.capabilities.isFlashSupported,
                        onClick = viewModel::cycleFlash
                    )
                    HudChipButton(
                        icon = Icons.Rounded.AspectRatio,
                        label = uiState.aspectRatio.label,
                        active = false,
                        onClick = viewModel::cycleAspectRatio
                    )
                    HudChipButton(
                        icon = Icons.Rounded.HistoryToggleOff,
                        label = if (isManualActive) "Manual" else "Live",
                        active = isManualActive,
                        onClick = viewModel::toggleManualMode
                    )
                    HudChipButton(
                        icon = Icons.Rounded.FaceRetouchingNatural,
                        label = uiState.activeFilter.label,
                        active = uiState.activeFilter != CameraFilterOption.NONE || showFilterPicker,
                        onClick = { showFilterPicker = !showFilterPicker }
                    )
                    HudChipButton(
                        icon = Icons.Rounded.MoreHoriz,
                        label = tr("Lainnya", "More"),
                        active = uiState.showProPanel,
                        onClick = viewModel::toggleProPanel
                    )
                }

                // Expandable Controls & Pro Drawer (opens cleanly at TOP -> NEVER overlaps bottom Map+Timestamp!)
                if (uiState.showProPanel) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xD8121214))
                            .border(1.dp, ZioColors.BorderSubtle)
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            HudChipButton(
                                icon = Icons.Rounded.Timer,
                                label = "Timer: ${uiState.timerOption.label}",
                                active = uiState.timerOption.seconds > 0,
                                onClick = viewModel::cycleTimer
                            )
                            HudChipButton(
                                icon = if (uiState.showGrid) Icons.Rounded.GridOn else Icons.Rounded.GridOff,
                                label = "Grid",
                                active = uiState.showGrid,
                                onClick = viewModel::toggleGrid
                            )
                            HudChipButton(
                                icon = Icons.Rounded.Settings,
                                label = tr("Pengaturan", "Settings"),
                                active = false,
                                onClick = onOpenSettings
                            )
                        }

                        // Featured Activity / Purpose Selector Button inside More Drawer
                        val badgeActive = uiState.timestampConfig.activityBadgeEnabled &&
                            uiState.timestampConfig.activityLabel.isNotBlank()
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFF1C1A12))
                                .border(1.dp, ZioColors.PrimaryYellow.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                                .clickable {
                                    viewModel.toggleProPanel()
                                    showActivityPicker = true
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.BookmarkBorder,
                                    contentDescription = null,
                                    tint = ZioColors.PrimaryYellow,
                                    modifier = Modifier.size(18.dp)
                                )
                                Column {
                                    Text(
                                        text = tr("Pilihan Kegiatan / Tujuan", "Activity / Purpose Badge"),
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = Color.White
                                    )
                                    Text(
                                        text = if (badgeActive) {
                                            tr(
                                                "Aktif: ${uiState.timestampConfig.activityLabel} · ${uiState.timestampConfig.activityBadgeStyle.displayName}",
                                                "Active: ${uiState.timestampConfig.activityLabel} · ${uiState.timestampConfig.activityBadgeStyle.displayName}"
                                            )
                                        } else {
                                            tr(
                                                "Nonaktif · Ketuk untuk pilih Absensi, Proyek, dll",
                                                "Off · Tap to pick Attendance, Project, Report, etc."
                                            )
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = ZioColors.TextSecondary
                                    )
                                }
                            }
                            ZioStatusBadge(
                                label = if (badgeActive) uiState.timestampConfig.activityLabel else "OFF",
                                tone = if (badgeActive) BadgeTone.YELLOW else BadgeTone.NEUTRAL
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            HudChipButton(
                                icon = Icons.Rounded.AspectRatio,
                                label = "Pos: ${uiState.timestampConfig.position.label}",
                                active = true,
                                onClick = viewModel::cycleStampPosition
                            )
                            HudChipButton(
                                icon = Icons.Rounded.Tune,
                                label = if (uiState.timestampConfig.showScrimBackground) "Bg: Matte" else "Bg: Clean",
                                active = uiState.timestampConfig.showScrimBackground,
                                onClick = viewModel::toggleStampScrim
                            )
                            HudChipButton(
                                icon = Icons.Rounded.VerifiedUser,
                                label = "Verified",
                                active = uiState.timestampConfig.showTrustWatermark,
                                onClick = viewModel::toggleTrustWatermark
                            )
                        }

                        if (uiState.capabilities.isExposureSupported) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("EXPOSURE", style = ZioTextStyles.MonoBadge, color = ZioColors.PrimaryYellow)
                                Text(
                                    text = String.format(
                                        Locale.US,
                                        "EV %+.1f",
                                        uiState.exposureIndex * uiState.capabilities.exposureStepEv
                                    ),
                                    style = ZioTextStyles.MonoData,
                                    color = Color.White
                                )
                            }
                            Slider(
                                value = uiState.exposureIndex.toFloat(),
                                onValueChange = { viewModel.setExposureIndex(it.toInt()) },
                                valueRange = uiState.capabilities.exposureMinIndex.toFloat()..uiState.capabilities.exposureMaxIndex.toFloat(),
                                colors = SliderDefaults.colors(
                                    thumbColor = ZioColors.PrimaryYellow,
                                    activeTrackColor = ZioColors.PrimaryYellow,
                                    inactiveTrackColor = ZioColors.ElevatedSurface
                                )
                            )
                        }
                    }
                }
            }

            // Bottom Floating Controls (Filter Picker Strip + Translucent Shutter Deck)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
            ) {
                // Pop-out Visual Filter Picker Strip
                if (showFilterPicker) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xC80C0C0E))
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CameraFilterOption.entries.forEach { option ->
                            val selected = uiState.activeFilter == option
                            val swatchColor = when (option) {
                                CameraFilterOption.NONE -> Color(0xFF4B5563)
                                CameraFilterOption.BEAUTY -> Color(0xFFF3C6B8)
                                CameraFilterOption.CLEAN_BRIGHT -> Color(0xFFDBEAFE)
                                CameraFilterOption.WARM_FILM -> Color(0xFFF59E0B)
                                CameraFilterOption.MONO -> Color(0xFF1F2937)
                            }
                            Column(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { viewModel.selectFilter(option) }
                                    .padding(horizontal = 6.dp, vertical = 4.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(swatchColor)
                                        .border(
                                            width = if (selected) 2.5.dp else 1.dp,
                                            color = if (selected) ZioColors.PrimaryYellow else Color.White.copy(alpha = 0.4f),
                                            shape = CircleShape
                                        )
                                )
                                Text(
                                    text = option.label,
                                    style = ZioTextStyles.MonoBadge,
                                    color = if (selected) ZioColors.PrimaryYellow else Color.White
                                )
                            }
                        }
                    }
                }

                // Translucent Floating Shutter Deck
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0x88090909))
                        .padding(horizontal = 28.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(50.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0x99171717))
                            .border(1.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(14.dp))
                            .clickable(onClick = onOpenGallery),
                        contentAlignment = Alignment.Center
                    ) {
                        val thumb = uiState.lastCapturedUri ?: latestPhotoUri
                        if (thumb != null) {
                            AsyncImage(
                                model = thumb,
                                contentDescription = "Latest photo",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.PhotoLibrary,
                                contentDescription = "Gallery",
                                tint = Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(CircleShape)
                            .border(3.5.dp, ZioColors.PrimaryYellow, CircleShape)
                            .padding(5.dp)
                            .clip(CircleShape)
                            .background(if (uiState.canCapture) Color.White else ZioColors.ElevatedSurface)
                            .clickable(enabled = uiState.canCapture) {
                                viewModel.requestCapture(performCapture)
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        if (uiState.captureState == CameraCaptureState.CAPTURING ||
                            uiState.captureState == CameraCaptureState.PROCESSING
                        ) {
                            CircularProgressIndicator(
                                color = ZioColors.PrimaryYellow,
                                strokeWidth = 3.dp,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .size(50.dp)
                            .clip(CircleShape)
                            .background(Color(0x99171717))
                            .border(1.dp, Color.White.copy(alpha = 0.25f), CircleShape)
                            .clickable(enabled = uiState.capabilities.canSwitchCamera) {
                                viewModel.switchCamera()
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Cameraswitch,
                            contentDescription = "Switch Camera",
                            tint = if (uiState.capabilities.canSwitchCamera) Color.White else ZioColors.TextTertiary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
        }
    }

    if (showActivityPicker) {
        ActivityPurposePickerDialog(
            enabled = uiState.timestampConfig.activityBadgeEnabled,
            activeLabel = uiState.timestampConfig.activityLabel,
            activeStyle = uiState.timestampConfig.activityBadgeStyle,
            opacity = uiState.timestampConfig.activityBadgeOpacity,
            savedCustomLabels = uiState.timestampConfig.savedCustomActivityLabels,
            onToggleEnabled = viewModel::setActivityBadgeEnabled,
            onSelectStyle = viewModel::selectActivityBadgeStyle,
            onOpacityChange = viewModel::setActivityBadgeOpacity,
            onSelectLabel = { chosen ->
                viewModel.selectActivityLabel(chosen)
                showActivityPicker = false
            },
            onSaveCustomLabel = { custom ->
                viewModel.saveCustomActivityLabel(custom)
                showActivityPicker = false
            },
            onDeleteCustomLabel = viewModel::deleteCustomActivityLabel,
            onDismiss = { showActivityPicker = false }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ActivityPurposePickerDialog(
    enabled: Boolean,
    activeLabel: String,
    activeStyle: ActivityBadgeStyle,
    opacity: Float,
    savedCustomLabels: List<String>,
    onToggleEnabled: (Boolean) -> Unit,
    onSelectStyle: (ActivityBadgeStyle) -> Unit,
    onOpacityChange: (Float) -> Unit,
    onSelectLabel: (String) -> Unit,
    onSaveCustomLabel: (String) -> Unit,
    onDeleteCustomLabel: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var customInput by remember { mutableStateOf("") }
    val appLang = LocalAppLanguage.current
    val presets = if (appLang == AppLanguage.EN) DEFAULT_ACTIVITY_LABELS_EN else DEFAULT_ACTIVITY_LABELS

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 16.dp)
                .widthIn(max = 460.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(Color(0xFF131316))
                .border(1.dp, ZioColors.PrimaryYellow.copy(alpha = 0.35f), RoundedCornerShape(22.dp))
                .padding(18.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Header + Quick ON/OFF pill
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .background(ZioColors.YellowMuted),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.BookmarkBorder,
                                contentDescription = null,
                                tint = ZioColors.PrimaryYellow,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column {
                            Text(
                                text = tr("Kegiatan / Tujuan", "Activity / Purpose"),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = Color.White
                            )
                            Text(
                                text = tr("Pilih label, model & transparansi", "Pick label, model & transparency"),
                                style = MaterialTheme.typography.bodySmall,
                                color = ZioColors.TextSecondary
                            )
                        }
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (enabled) ZioColors.PrimaryYellow else Color(0xFF28282E))
                                .clickable { onToggleEnabled(!enabled) }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = if (enabled) "ON" else "OFF",
                                style = ZioTextStyles.MonoBadge.copy(fontWeight = FontWeight.ExtraBold),
                                color = if (enabled) ZioColors.OnPrimary else ZioColors.TextSecondary
                            )
                        }
                        IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                            Icon(Icons.Rounded.Close, contentDescription = tr("Tutup", "Close"), tint = ZioColors.TextSecondary)
                        }
                    }
                }

                // Live Preview Box
                if (enabled) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0xFF1D222B))
                            .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(14.dp))
                            .padding(horizontal = 14.dp, vertical = 14.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        ActivityPurposeBadgeView(
                            label = activeLabel.ifBlank { tr("Absensi", "Attendance") },
                            timeText = "16:11",
                            style = activeStyle,
                            opacity = opacity,
                            isLandscape = false
                        )
                    }
                }

                // 5 Style Model Quick Selector
                Text(
                    text = tr("MODEL TAMPILAN (5 GAYA)", "BADGE STYLE (5 MODELS)"),
                    style = ZioTextStyles.MonoBadge,
                    color = ZioColors.PrimaryYellow
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ActivityBadgeStyle.entries.forEach { model ->
                        val selected = activeStyle == model
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (selected) ZioColors.PrimaryYellow else ZioColors.Surface)
                                .border(
                                    1.dp,
                                    if (selected) ZioColors.PrimaryYellow else ZioColors.Border,
                                    RoundedCornerShape(10.dp)
                                )
                                .clickable { onSelectStyle(model) }
                                .padding(horizontal = 11.dp, vertical = 7.dp)
                        ) {
                            Text(
                                text = model.displayName,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (selected) ZioColors.OnPrimary else Color.White
                            )
                        }
                    }
                }

                // Transparency Slider
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = tr("TRANSPARANSI LABEL", "BADGE OPACITY"),
                        style = ZioTextStyles.MonoBadge,
                        color = ZioColors.TextSecondary
                    )
                    Text(
                        text = "${(opacity * 100).toInt()}%",
                        style = ZioTextStyles.MonoBadge,
                        color = ZioColors.PrimaryYellow
                    )
                }
                Slider(
                    value = opacity,
                    onValueChange = onOpacityChange,
                    valueRange = 0.35f..1.0f,
                    colors = SliderDefaults.colors(
                        thumbColor = ZioColors.PrimaryYellow,
                        activeTrackColor = ZioColors.PrimaryYellow,
                        inactiveTrackColor = ZioColors.ElevatedSurface
                    )
                )

                // Built-in Quick Presets + Off
                Text(
                    text = tr("PILIHAN CEPAT", "QUICK LABELS"),
                    style = ZioTextStyles.MonoBadge,
                    color = ZioColors.PrimaryYellow
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    val isOff = !enabled || activeLabel.isBlank()
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (isOff) Color(0xFF2D2D34) else ZioColors.Surface)
                            .border(
                                1.dp,
                                if (isOff) Color.White.copy(alpha = 0.7f) else ZioColors.Border,
                                RoundedCornerShape(10.dp)
                            )
                            .clickable { onSelectLabel("") }
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = tr("Tanpa Label", "No Badge"),
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = if (isOff) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = if (isOff) Color.White else ZioColors.TextSecondary
                        )
                    }

                    presets.forEach { preset ->
                        val selected = enabled && activeLabel.equals(preset, ignoreCase = true)
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (selected) ZioColors.PrimaryYellow else ZioColors.Surface)
                                .border(
                                    1.dp,
                                    if (selected) ZioColors.PrimaryYellow else ZioColors.Border,
                                    RoundedCornerShape(10.dp)
                                )
                                .clickable { onSelectLabel(preset) }
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = ZioColors.OnPrimary,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                            Text(
                                text = preset,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (selected) ZioColors.OnPrimary else Color.White
                            )
                        }
                    }
                }

                // Saved Custom Labels Section
                if (savedCustomLabels.isNotEmpty()) {
                    Text(
                        text = tr("TERSIMPAN (CUSTOM ANDA)", "SAVED CUSTOM LABELS"),
                        style = ZioTextStyles.MonoBadge,
                        color = ZioColors.PrimaryYellow
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        savedCustomLabels.forEach { saved ->
                            val selected = enabled && activeLabel.equals(saved, ignoreCase = true)
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (selected) ZioColors.PrimaryYellow else Color(0xFF1E1D15))
                                    .border(
                                        1.dp,
                                        if (selected) ZioColors.PrimaryYellow else ZioColors.PrimaryYellow.copy(alpha = 0.4f),
                                        RoundedCornerShape(10.dp)
                                    )
                                    .clickable { onSelectLabel(saved) }
                                    .padding(start = 12.dp, end = 6.dp, top = 7.dp, bottom = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = saved,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = if (selected) ZioColors.OnPrimary else ZioColors.PrimaryYellow
                                )
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = tr("Hapus $saved", "Delete $saved"),
                                    tint = if (selected) ZioColors.OnPrimary.copy(alpha = 0.75f) else ZioColors.TextSecondary,
                                    modifier = Modifier
                                        .size(16.dp)
                                        .clip(CircleShape)
                                        .clickable { onDeleteCustomLabel(saved) }
                                )
                            }
                        }
                    }
                }

                // Add & Save Custom Label Input
                Text(
                    text = tr("KETIK & SIMPAN LABEL BARU", "TYPE & SAVE CUSTOM LABEL"),
                    style = ZioTextStyles.MonoBadge,
                    color = ZioColors.TextSecondary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = customInput,
                        onValueChange = { if (it.length <= 24) customInput = it },
                        placeholder = { Text(tr("Misal: Patroli, QC, Serah Terima", "e.g. Patrol, QC, Handover")) },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = ZioColors.PrimaryYellow,
                            unfocusedBorderColor = ZioColors.Border,
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White
                        )
                    )
                    Box(
                        modifier = Modifier
                            .height(52.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (customInput.isNotBlank()) ZioColors.PrimaryYellow else ZioColors.ElevatedSurface)
                            .clickable(enabled = customInput.isNotBlank()) {
                                onSaveCustomLabel(customInput)
                            }
                            .padding(horizontal = 14.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = tr("Simpan", "Save"),
                                tint = if (customInput.isNotBlank()) ZioColors.OnPrimary else ZioColors.TextTertiary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = tr("Simpan", "Save"),
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = if (customInput.isNotBlank()) ZioColors.OnPrimary else ZioColors.TextTertiary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HudChipButton(
    icon: ImageVector,
    label: String,
    active: Boolean,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(
                when {
                    !enabled -> ZioColors.Surface.copy(alpha = 0.5f)
                    active -> ZioColors.YellowMuted
                    else -> ZioColors.Surface
                }
            )
            .border(
                1.dp,
                if (active && enabled) ZioColors.PrimaryYellow else ZioColors.BorderSubtle,
                RoundedCornerShape(10.dp)
            )
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = when {
                !enabled -> ZioColors.TextTertiary
                active -> ZioColors.PrimaryYellow
                else -> Color.White
            },
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = label,
            style = ZioTextStyles.MonoBadge.copy(fontWeight = FontWeight.SemiBold),
            color = when {
                !enabled -> ZioColors.TextTertiary
                active -> ZioColors.PrimaryYellow
                else -> Color.White
            }
        )
    }
}
