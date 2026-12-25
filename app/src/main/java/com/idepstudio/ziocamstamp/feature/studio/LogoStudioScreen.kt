package com.idepstudio.ziocamstamp.feature.studio

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import coil.compose.AsyncImage
import com.idepstudio.ziocamstamp.core.datastore.LogoOverlayPreferencesRepository
import com.idepstudio.ziocamstamp.core.designsystem.components.BadgeTone
import com.idepstudio.ziocamstamp.core.designsystem.components.ZioCard
import com.idepstudio.ziocamstamp.core.designsystem.components.ZioPrimaryButton
import com.idepstudio.ziocamstamp.core.designsystem.components.ZioSecondaryButton
import com.idepstudio.ziocamstamp.core.designsystem.components.ZioStatusBadge
import com.idepstudio.ziocamstamp.core.designsystem.components.ZioToggleSettingRow
import com.idepstudio.ziocamstamp.core.designsystem.theme.ZioColors
import com.idepstudio.ziocamstamp.core.designsystem.theme.ZioTextStyles
import com.idepstudio.ziocamstamp.core.i18n.tr
import com.idepstudio.ziocamstamp.domain.model.LogoOverlayConfig
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File
import java.util.Locale
import javax.inject.Inject
import kotlin.math.abs
import kotlin.math.roundToInt

@HiltViewModel
class LogoStudioViewModel @Inject constructor(
    private val logoRepository: LogoOverlayPreferencesRepository
) : ViewModel() {

    val config: StateFlow<LogoOverlayConfig> = logoRepository.configFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = LogoOverlayConfig()
        )

    fun importLogo(uri: Uri) = viewModelScope.launch {
        runCatching { logoRepository.importLogoFromUri(uri) }
    }

    fun clearLogo() = viewModelScope.launch {
        logoRepository.clearLogo()
    }

    fun updateConfig(transform: (LogoOverlayConfig) -> LogoOverlayConfig) = viewModelScope.launch {
        logoRepository.update(transform)
    }
}

@Composable
fun LogoStudioScreen(
    onBack: () -> Unit,
    viewModel: LogoStudioViewModel = hiltViewModel()
) {
    val config by viewModel.config.collectAsStateWithLifecycle()
    val undoStack = remember { mutableStateListOf<LogoOverlayConfig>() }
    val redoStack = remember { mutableStateListOf<LogoOverlayConfig>() }

    var showSnapVertical by remember { mutableStateOf(false) }
    var showSnapHorizontal by remember { mutableStateOf(false) }
    var showSavedToast by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    var isDragging by remember { mutableStateOf(false) }
    var pendingCommitPos by remember { mutableStateOf<Pair<Float, Float>?>(null) }
    var localX by remember { mutableFloatStateOf(config.centerX) }
    var localY by remember { mutableFloatStateOf(config.centerY) }

    LaunchedEffect(config.centerX, config.centerY, isDragging) {
        if (isDragging) return@LaunchedEffect
        val pending = pendingCommitPos
        if (pending != null) {
            if (abs(config.centerX - pending.first) < 0.004f &&
                abs(config.centerY - pending.second) < 0.004f
            ) {
                pendingCommitPos = null
            }
        } else {
            localX = config.centerX
            localY = config.centerY
        }
    }

    fun pushUndoSnapshot() {
        undoStack.add(config)
        if (undoStack.size > 25) undoStack.removeAt(0)
        redoStack.clear()
    }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            pushUndoSnapshot()
            viewModel.importLogo(uri)
        }
    }

    val hasLogo = !config.logoFilePath.isNullOrBlank() && File(config.logoFilePath!!).exists()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
        // Top Header with Undo / Redo
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back",
                    tint = MaterialTheme.colorScheme.onBackground
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Logo Studio",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Free Drag & Drop · Normalized 0..1",
                    style = ZioTextStyles.MonoBadge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(
                enabled = undoStack.isNotEmpty(),
                onClick = {
                    val prev = undoStack.removeAt(undoStack.lastIndex)
                    redoStack.add(config)
                    viewModel.updateConfig { prev }
                }
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Undo,
                    contentDescription = "Undo",
                    tint = if (undoStack.isNotEmpty()) ZioColors.PrimaryYellow else ZioColors.TextTertiary
                )
            }
            IconButton(
                enabled = redoStack.isNotEmpty(),
                onClick = {
                    val next = redoStack.removeAt(redoStack.lastIndex)
                    undoStack.add(config)
                    viewModel.updateConfig { next }
                }
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Redo,
                    contentDescription = "Redo",
                    tint = if (redoStack.isNotEmpty()) ZioColors.PrimaryYellow else ZioColors.TextTertiary
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Interactive Free Drag & Drop 4:3 Photo Canvas
            item {
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(4f / 3f)
                        .clip(RoundedCornerShape(18.dp))
                        .background(Color(0xFF141518))
                        .border(1.dp, ZioColors.PrimaryYellow.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
                ) {
                    val density = LocalDensity.current
                    val canvasW = with(density) { maxWidth.toPx() }
                    val canvasH = with(density) { maxHeight.toPx() }

                    // Subtle safe-margin frame + Snap Guides
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val marginPx = size.minDimension * 0.04f
                        drawRect(
                            color = Color.White.copy(alpha = 0.08f),
                            topLeft = Offset(marginPx, marginPx),
                            size = androidx.compose.ui.geometry.Size(
                                size.width - marginPx * 2f,
                                size.height - marginPx * 2f
                            ),
                            style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.dp.toPx())
                        )
                        if (showSnapVertical) {
                            drawLine(
                                color = ZioColors.PrimaryYellow,
                                start = Offset(size.width / 2f, 0f),
                                end = Offset(size.width / 2f, size.height),
                                strokeWidth = 1.5.dp.toPx()
                            )
                        }
                        if (showSnapHorizontal) {
                            drawLine(
                                color = ZioColors.PrimaryYellow,
                                start = Offset(0f, size.height / 2f),
                                end = Offset(size.width, size.height / 2f),
                                strokeWidth = 1.5.dp.toPx()
                            )
                        }
                    }

                    // Coordinate telemetry pill
                    ZioStatusBadge(
                        label = String.format(
                            Locale.US,
                            "X %.2f · Y %.2f · %d%%",
                            localX,
                            localY,
                            (config.widthFraction * 100).roundToInt()
                        ),
                        tone = BadgeTone.NEUTRAL,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(10.dp)
                    )

                    if (hasLogo) {
                        val logoWidthDp = maxWidth * config.widthFraction
                        val logoWidthPx = canvasW * config.widthFraction
                        val cxPx = canvasW * localX
                        val cyPx = canvasH * localY

                        Box(
                            modifier = Modifier
                                .offset {
                                    IntOffset(
                                        x = (cxPx - logoWidthPx / 2f).roundToInt(),
                                        y = (cyPx - logoWidthPx / 2f).roundToInt()
                                    )
                                }
                                .size(logoWidthDp)
                                .rotate(config.rotationDegrees)
                                .border(
                                    width = 1.2.dp,
                                    color = if (config.locked) ZioColors.Danger else ZioColors.PrimaryYellow,
                                    shape = RoundedCornerShape(6.dp)
                                )
                                .pointerInput(config.locked, config.snapGuidesEnabled, canvasW, canvasH) {
                                    if (config.locked) return@pointerInput
                                    detectDragGestures(
                                        onDragStart = {
                                            isDragging = true
                                            pushUndoSnapshot()
                                        },
                                        onDragEnd = {
                                            val finalX = localX
                                            val finalY = localY
                                            pendingCommitPos = finalX to finalY
                                            isDragging = false
                                            showSnapVertical = false
                                            showSnapHorizontal = false
                                            viewModel.updateConfig {
                                                it.copy(centerX = finalX, centerY = finalY)
                                            }
                                        },
                                        onDragCancel = {
                                            isDragging = false
                                            showSnapVertical = false
                                            showSnapHorizontal = false
                                        }
                                    ) { change, dragAmount ->
                                        change.consume()
                                        var nextX = (localX + dragAmount.x / canvasW).coerceIn(0.04f, 0.96f)
                                        var nextY = (localY + dragAmount.y / canvasH).coerceIn(0.04f, 0.96f)

                                        if (config.snapGuidesEnabled) {
                                            if (abs(nextX - 0.5f) < 0.025f) {
                                                nextX = 0.5f
                                                showSnapVertical = true
                                            } else {
                                                showSnapVertical = false
                                            }
                                            if (abs(nextY - 0.5f) < 0.025f) {
                                                nextY = 0.5f
                                                showSnapHorizontal = true
                                            } else {
                                                showSnapHorizontal = false
                                            }
                                        }

                                        localX = nextX
                                        localY = nextY
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            AsyncImage(
                                model = File(config.logoFilePath!!),
                                contentDescription = "Custom logo",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(4.dp)
                                    .alpha(config.opacity)
                            )
                        }
                    } else {
                        Column(
                            modifier = Modifier.align(Alignment.Center),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AddPhotoAlternate,
                                contentDescription = null,
                                tint = ZioColors.PrimaryYellow,
                                modifier = Modifier.size(36.dp)
                            )
                            Text(
                                text = tr("Unggah Logo (PNG / JPG / WebP)", "Upload Logo (PNG / JPG / WebP)"),
                                style = MaterialTheme.typography.titleSmall,
                                color = Color.White
                            )
                            Text(
                                text = tr(
                                    "Tarik bebas ke titik mana pun di atas foto",
                                    "Drag freely to place anywhere on the photo"
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = ZioColors.TextSecondary
                            )
                        }
                    }
                }
            }

            // Upload / Remove Action Row
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ZioPrimaryButton(
                        text = if (hasLogo) tr("Ganti Logo", "Replace Logo") else tr("Unggah Logo", "Upload Logo"),
                        icon = Icons.Rounded.AddPhotoAlternate,
                        onClick = {
                            photoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        modifier = Modifier.weight(1.4f)
                    )
                    if (hasLogo) {
                        ZioSecondaryButton(
                            text = tr("Hapus", "Remove"),
                            icon = Icons.Rounded.DeleteOutline,
                            onClick = {
                                pushUndoSnapshot()
                                viewModel.clearLogo()
                            },
                            modifier = Modifier.weight(0.8f)
                        )
                    }
                }
            }

            // Transform Sliders (Size, Rotation, Opacity)
            item {
                ZioCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(tr("Ukuran Logo", "Logo Size"), style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = "${(config.widthFraction * 100).roundToInt()}%",
                            style = ZioTextStyles.MonoData,
                            color = ZioColors.PrimaryYellow
                        )
                    }
                    Slider(
                        value = config.widthFraction,
                        onValueChange = { v -> viewModel.updateConfig { it.copy(widthFraction = v) } },
                        valueRange = 0.06f..0.55f,
                        colors = SliderDefaults.colors(
                            thumbColor = ZioColors.PrimaryYellow,
                            activeTrackColor = ZioColors.PrimaryYellow
                        )
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(tr("Rotasi", "Rotation"), style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = "${config.rotationDegrees.roundToInt()}°",
                            style = ZioTextStyles.MonoData,
                            color = ZioColors.PrimaryYellow
                        )
                    }
                    Slider(
                        value = config.rotationDegrees,
                        onValueChange = { v -> viewModel.updateConfig { it.copy(rotationDegrees = v) } },
                        valueRange = -180f..180f,
                        colors = SliderDefaults.colors(
                            thumbColor = ZioColors.PrimaryYellow,
                            activeTrackColor = ZioColors.PrimaryYellow
                        )
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(tr("Transparansi", "Opacity"), style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = "${(config.opacity * 100).roundToInt()}%",
                            style = ZioTextStyles.MonoData,
                            color = ZioColors.PrimaryYellow
                        )
                    }
                    Slider(
                        value = config.opacity,
                        onValueChange = { v -> viewModel.updateConfig { it.copy(opacity = v) } },
                        valueRange = 0.10f..1.0f,
                        colors = SliderDefaults.colors(
                            thumbColor = ZioColors.PrimaryYellow,
                            activeTrackColor = ZioColors.PrimaryYellow
                        )
                    )
                }
            }

            // Quick Anchor Helpers + Toggles
            item {
                ZioCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = tr("Posisi Cepat (Opsional)", "Quick Positions (Optional)"),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                        )
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    pushUndoSnapshot()
                                    viewModel.updateConfig {
                                        it.copy(centerX = 0.5f, centerY = 0.5f, rotationDegrees = 0f)
                                    }
                                }
                                .padding(horizontal = 6.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CenterFocusStrong,
                                contentDescription = null,
                                tint = ZioColors.PrimaryYellow,
                                modifier = Modifier.size(15.dp)
                            )
                            Text("Center", style = ZioTextStyles.MonoBadge, color = ZioColors.PrimaryYellow)
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    val presets = listOf(
                        Triple("TL", 0.14f, 0.14f),
                        Triple("TC", 0.50f, 0.14f),
                        Triple("TR", 0.86f, 0.14f),
                        Triple("BL", 0.14f, 0.86f),
                        Triple("BC", 0.50f, 0.86f),
                        Triple("BR", 0.86f, 0.86f)
                    )
                    presets.chunked(3).forEach { row ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            row.forEach { (label, x, y) ->
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(MaterialTheme.colorScheme.surfaceVariant)
                                        .clickable {
                                            pushUndoSnapshot()
                                            viewModel.updateConfig { it.copy(centerX = x, centerY = y) }
                                        }
                                        .padding(vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(label, style = ZioTextStyles.MonoData)
                                }
                            }
                        }
                    }
                }
            }

            item {
                ZioCard(contentPadding = PaddingValues(vertical = 4.dp)) {
                    ZioToggleSettingRow(
                        title = tr("Tampilkan Logo di Foto", "Show Logo on Photo"),
                        subtitle = tr(
                            "Aktifkan watermark logo saat memotret atau mengekspor",
                            "Enable logo watermark when capturing or exporting"
                        ),
                        icon = Icons.Rounded.AddPhotoAlternate,
                        checked = config.enabled,
                        onCheckedChange = { enabled -> viewModel.updateConfig { it.copy(enabled = enabled) } }
                    )
                    ZioToggleSettingRow(
                        title = "Snap Guides",
                        subtitle = tr(
                            "Garis bantu otomatis saat mendekati titik tengah kanvas",
                            "Auto-snap guidelines when approaching canvas center"
                        ),
                        icon = Icons.Rounded.GridOn,
                        checked = config.snapGuidesEnabled,
                        onCheckedChange = { snap -> viewModel.updateConfig { it.copy(snapGuidesEnabled = snap) } }
                    )
                    ZioToggleSettingRow(
                        title = tr("Kunci Posisi Logo", "Lock Logo Position"),
                        subtitle = tr(
                            "Mencegah logo tergeser tidak sengaja saat disentuh",
                            "Prevent accidental logo drag when touching canvas"
                        ),
                        icon = if (config.locked) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                        checked = config.locked,
                        onCheckedChange = { locked -> viewModel.updateConfig { it.copy(locked = locked) } }
                    )
                }
            }

            item {
                ZioPrimaryButton(
                    text = tr("Simpan Pengaturan Logo", "Save Logo Settings"),
                    icon = Icons.Rounded.Lock,
                    onClick = {
                        scope.launch {
                            showSavedToast = true
                            delay(950L)
                            onBack()
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            item { Spacer(modifier = Modifier.height(20.dp)) }
        }
        }

        AnimatedVisibility(
            visible = showSavedToast,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 62.dp)
        ) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(20.dp))
                    .background(ZioColors.Success)
                    .padding(horizontal = 16.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(tr("Pengaturan Logo Tersimpan!", "Logo Settings Saved!"), style = MaterialTheme.typography.labelLarge, color = Color.Black)
            }
        }
    }
}
