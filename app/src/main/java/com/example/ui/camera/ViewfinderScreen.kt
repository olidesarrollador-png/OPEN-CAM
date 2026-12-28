package com.example.ui.camera

import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.RenderEffect
import android.os.Build
import android.view.ViewGroup
import androidx.camera.core.MeteringPointFactory
import androidx.camera.core.Preview
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.Equalizer
import androidx.compose.material.icons.filled.FlashOff
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SettingsInputAntenna
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.camera.CubeLutParser
import com.example.model.AspectGuide
import com.example.model.CameraMode
import com.example.model.CineLogUiState
import com.example.model.StreamConnectionState
import com.example.model.WhiteBalancePreset
import com.example.ui.components.CinemaRecordButton
import com.example.ui.components.DualVuMeter
import com.example.ui.components.LuminanceHistogramCard
import com.example.ui.components.RecordingDot
import com.example.ui.components.RgbParadeCard
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.HudGlass
import com.example.ui.theme.HudGlassStrong
import com.example.ui.theme.LabelGray
import com.example.ui.theme.LogAmber
import com.example.ui.theme.LogAmberDark
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.StudioGreen
import com.example.ui.theme.TallyRed
import com.example.ui.theme.TallyRedBright
import com.example.ui.theme.TelemetryTextStyle
import com.example.ui.theme.TelemetryWhite
import com.example.ui.theme.TimecodeTextStyle
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun ViewfinderScreen(
    state: CineLogUiState,
    onBindCamera: (LifecycleOwner, Preview.SurfaceProvider) -> Unit,
    onToggleRecord: () -> Unit,
    onFlipCamera: () -> Unit,
    onSelectMode: (CameraMode) -> Unit,
    onSetZoom: (Float) -> Unit,
    onTapToFocus: (MeteringPointFactory, Float, Float) -> Unit,
    onToggleAeLock: () -> Unit,
    onToggleMute: () -> Unit,
    onToggleTorch: () -> Unit,
    onToggleGrid: () -> Unit,
    onCycleAspectGuide: () -> Unit,
    onToggleHorizonLevel: () -> Unit,
    onToggleScopes: () -> Unit,
    onCycleOrientation: () -> Unit,
    onOpenImageSettings: () -> Unit,
    onOpenStreaming: () -> Unit,
    onOpenGeneralSettings: () -> Unit,
    onOpenGallery: () -> Unit,
    onSetActiveManualControl: (String?) -> Unit,
    onChangeIso: (Int) -> Unit,
    onChangeShutter: (Int) -> Unit,
    onChangeFocus: (Float) -> Unit,
    onSelectWb: (WhiteBalancePreset) -> Unit,
    onRequestCameraPermission: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    var previewViewRef by remember { mutableStateOf<PreviewView?>(null) }

    val lutMatrixArray = remember(
        state.cameraMode,
        state.enableLutMonitoring,
        state.selectedLut,
        state.customLut,
    ) {
        CubeLutParser.getPreviewMatrix(
            cameraMode = state.cameraMode,
            lutEnabled = state.enableLutMonitoring,
            preset = state.selectedLut,
            customLut = state.customLut,
        )
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianVoid),
    ) {
        val isLandscape = maxWidth > maxHeight

        // 1) Full-screen live camera viewfinder layer
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(state.capabilities.minZoomRatio, state.capabilities.maxZoomRatio) {
                    detectTransformGestures { _, _, zoom, _ ->
                        if (zoom != 1f) {
                            onSetZoom(state.zoomRatio * zoom)
                        }
                    }
                }
                .pointerInput(Unit) {
                    detectTapGestures { offset ->
                        previewViewRef?.let { pv ->
                            onTapToFocus(pv.meteringPointFactory, offset.x, offset.y)
                        }
                    }
                },
        ) {
            if (state.permissions.cameraGranted) {
                AndroidView(
                    factory = { ctx ->
                        PreviewView(ctx).apply {
                            layoutParams = ViewGroup.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT,
                            )
                            scaleType = PreviewView.ScaleType.FILL_CENTER
                            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
                            previewViewRef = this
                            onBindCamera(lifecycleOwner, this.surfaceProvider)
                        }
                    },
                    update = { pv ->
                        previewViewRef = pv
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            pv.setRenderEffect(
                                lutMatrixArray?.let { arr ->
                                    RenderEffect.createColorFilterEffect(
                                        ColorMatrixColorFilter(ColorMatrix(arr)),
                                    )
                                },
                            )
                        }
                    },
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            if (state.anamorphicDesqueeze) {
                                scaleX = 1.33f
                            }
                        },
                )
            } else {
                // Clean permission prompt backdrop when camera isn't granted yet
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.radialGradient(
                                colors = listOf(Color(0xFF1A1D26), ObsidianVoid),
                            ),
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .background(HudGlassStrong)
                            .border(0.75.dp, HairlineBorder, RoundedCornerShape(16.dp))
                            .clickable(onClick = onRequestCameraPermission)
                            .padding(horizontal = 24.dp, vertical = 20.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Videocam,
                            contentDescription = null,
                            tint = LogAmber,
                            modifier = Modifier.size(34.dp),
                        )
                        Text(
                            text = "Activar cámara para grabar",
                            style = MaterialTheme.typography.titleMedium,
                            color = TelemetryWhite,
                        )
                        Text(
                            text = "Toca aquí para conceder permisos",
                            style = MaterialTheme.typography.bodySmall,
                            color = LabelGray,
                        )
                    }
                }
            }

            // Real-time Zebra / False Color / Focus Peaking overlay bitmap
            val overlayBmp = state.frameAnalysis.overlayBitmap
            if ((state.zebraEnabled || state.falseColorEnabled || state.focusPeakingEnabled) && overlayBmp != null) {
                Image(
                    bitmap = overlayBmp.asImageBitmap(),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            if (state.anamorphicDesqueeze) scaleX = 1.33f
                        },
                )
            }

            // Rule-of-thirds grid & cinema aspect guide mattes
            if (state.showGrid || state.aspectGuide != AspectGuide.NONE) {
                ViewfinderGuidesCanvas(
                    showGrid = state.showGrid,
                    aspectGuide = state.aspectGuide,
                    modifier = Modifier.fillMaxSize(),
                )
            }

            // Live accelerometer Horizon Level bar
            if (state.showHorizonLevel) {
                HorizonLevelOverlay(
                    rollDegrees = state.horizonRollDegrees,
                    isAligned = state.isLevelAligned,
                    modifier = Modifier.align(Alignment.Center),
                )
            }

            // Tap-to-focus reticle
            state.focusReticle?.let { reticle ->
                Box(
                    modifier = Modifier
                        .offset {
                            IntOffset(
                                x = (reticle.x - 32.dp.toPx()).roundToInt(),
                                y = (reticle.y - 32.dp.toPx()).roundToInt(),
                            )
                        }
                        .size(64.dp)
                        .border(1.5.dp, LogAmber, RoundedCornerShape(8.dp)),
                ) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(LogAmber),
                    )
                }
            }
        }

        // Subtle top & bottom readability gradients so HUD always pops sharply
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(if (isLandscape) 96.dp else 170.dp)
                .align(Alignment.TopCenter)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color(0xD908090C), Color.Transparent),
                    ),
                ),
        )
        if (!isLandscape) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(250.dp)
                    .align(Alignment.BottomCenter)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Transparent, Color(0xE608090C)),
                        ),
                    ),
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .width(140.dp)
                    .align(Alignment.CenterEnd)
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(Color.Transparent, Color(0xD908090C)),
                        ),
                    ),
            )
        }

        // 2) Adaptive HUD Overlay: Portrait (Capturas 1 & 2) vs Landscape Cinema Rig
        if (isLandscape) {
            LandscapeHudOverlay(
                state = state,
                onToggleRecord = onToggleRecord,
                onFlipCamera = onFlipCamera,
                onSelectMode = onSelectMode,
                onSetZoom = onSetZoom,
                onToggleAeLock = onToggleAeLock,
                onToggleMute = onToggleMute,
                onToggleTorch = onToggleTorch,
                onToggleGrid = onToggleGrid,
                onCycleAspectGuide = onCycleAspectGuide,
                onToggleHorizonLevel = onToggleHorizonLevel,
                onToggleScopes = onToggleScopes,
                onCycleOrientation = onCycleOrientation,
                onOpenImageSettings = onOpenImageSettings,
                onOpenStreaming = onOpenStreaming,
                onOpenGeneralSettings = onOpenGeneralSettings,
                onOpenGallery = onOpenGallery,
                onSetActiveManualControl = onSetActiveManualControl,
                onChangeIso = onChangeIso,
                onChangeShutter = onChangeShutter,
                onChangeFocus = onChangeFocus,
                onSelectWb = onSelectWb,
            )
        } else {
            PortraitHudOverlay(
                state = state,
                onToggleRecord = onToggleRecord,
                onFlipCamera = onFlipCamera,
                onSelectMode = onSelectMode,
                onSetZoom = onSetZoom,
                onToggleAeLock = onToggleAeLock,
                onToggleMute = onToggleMute,
                onToggleTorch = onToggleTorch,
                onToggleGrid = onToggleGrid,
                onCycleAspectGuide = onCycleAspectGuide,
                onToggleHorizonLevel = onToggleHorizonLevel,
                onToggleScopes = onToggleScopes,
                onCycleOrientation = onCycleOrientation,
                onOpenImageSettings = onOpenImageSettings,
                onOpenStreaming = onOpenStreaming,
                onOpenGeneralSettings = onOpenGeneralSettings,
                onOpenGallery = onOpenGallery,
                onSetActiveManualControl = onSetActiveManualControl,
                onChangeIso = onChangeIso,
                onChangeShutter = onChangeShutter,
                onChangeFocus = onChangeFocus,
                onSelectWb = onSelectWb,
            )
        }
    }

    DisposableEffect(Unit) {
        onDispose { previewViewRef = null }
    }
}

@Composable
private fun PortraitHudOverlay(
    state: CineLogUiState,
    onToggleRecord: () -> Unit,
    onFlipCamera: () -> Unit,
    onSelectMode: (CameraMode) -> Unit,
    onSetZoom: (Float) -> Unit,
    onToggleAeLock: () -> Unit,
    onToggleMute: () -> Unit,
    onToggleTorch: () -> Unit,
    onToggleGrid: () -> Unit,
    onCycleAspectGuide: () -> Unit,
    onToggleHorizonLevel: () -> Unit,
    onToggleScopes: () -> Unit,
    onCycleOrientation: () -> Unit,
    onOpenImageSettings: () -> Unit,
    onOpenStreaming: () -> Unit,
    onOpenGeneralSettings: () -> Unit,
    onOpenGallery: () -> Unit,
    onSetActiveManualControl: (String?) -> Unit,
    onChangeIso: (Int) -> Unit,
    onChangeShutter: (Int) -> Unit,
    onChangeFocus: (Float) -> Unit,
    onSelectWb: (WhiteBalancePreset) -> Unit,
) {
    val isLog = state.cameraMode == CameraMode.LOG3
    val isLive = state.streamState == StreamConnectionState.CONNECTED_LOCAL_RECORD

    Box(
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding(),
    ) {
        // TOP TELEMETRY DECK (Matches Captura 1 & 2)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            // Row 1: Badge + Title/REC timer + LUT/Stream/Settings icons
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(
                                when {
                                    isLive -> TallyRed
                                    isLog -> LogAmber
                                    else -> Color(0xFF282D3A)
                                },
                            )
                            .border(
                                0.75.dp,
                                when {
                                    isLive -> TallyRedBright
                                    isLog -> LogAmber
                                    else -> Color(0xFF474F62)
                                },
                                RoundedCornerShape(6.dp),
                            )
                            .clickable { onOpenImageSettings() }
                            .padding(horizontal = 9.dp, vertical = 4.dp),
                    ) {
                        Text(
                            text = if (isLive) "DIRECTO" else state.cameraMode.badge,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (isLog && !isLive) LogAmberDark else TelemetryWhite,
                        )
                    }

                    if (state.isRecording) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            RecordingDot(active = true)
                            Text(
                                text = state.timecodeText,
                                style = TimecodeTextStyle,
                                color = TelemetryWhite,
                            )
                        }
                    } else {
                        Text(
                            text = stringResource(R.string.studio_title),
                            style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp),
                            color = TelemetryWhite,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onOpenStreaming,
                        modifier = Modifier.testTag("open_streaming_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Default.SettingsInputAntenna,
                            contentDescription = stringResource(R.string.cd_streaming_sheet),
                            tint = if (isLive) TallyRedBright else TelemetryWhite,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    IconButton(
                        onClick = onOpenImageSettings,
                        modifier = Modifier.testTag("open_lut_sheet_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Tune,
                            contentDescription = stringResource(R.string.cd_lut_sheet),
                            tint = if (isLog) LogAmber else TelemetryWhite,
                            modifier = Modifier.size(21.dp),
                        )
                    }
                    IconButton(
                        onClick = onOpenGeneralSettings,
                        modifier = Modifier.testTag("open_settings_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = stringResource(R.string.cd_settings),
                            tint = TelemetryWhite,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }

            // Row 2: FPS | SHUTTER | ISO | WB Telemetry Strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(HudGlass)
                    .border(0.75.dp, HairlineBorder.copy(alpha = 0.7f), RoundedCornerShape(8.dp))
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                TelemetryCell("FPS", "${state.selectedFps}.00") { onOpenImageSettings() }
                TelemetryCell(
                    "SHUTTER",
                    if (state.isManualExposure) "1/${state.shutterDenominator}" else "AUTO",
                    highlighted = state.activeManualControl == "SHUTTER",
                ) { onSetActiveManualControl("SHUTTER") }
                TelemetryCell(
                    "ISO",
                    if (state.isManualExposure) "${state.isoValue}" else "AUTO",
                    highlighted = state.activeManualControl == "ISO",
                ) { onSetActiveManualControl("ISO") }
                TelemetryCell(
                    "WB",
                    if (state.wbPreset == WhiteBalancePreset.AUTO) "AUTO (5400K)" else "${state.wbPreset.kelvin}K",
                    highlighted = state.activeManualControl == "WB",
                ) { onSetActiveManualControl("WB") }
            }

            // Row 3: REC status / format / bitrate + live Dual L/R VU Meter
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        if (state.isRecording) {
                            RecordingDot(active = true, size = 6.dp)
                            Text(
                                text = String.format(Locale.US, "%.1f Mbps • %s", state.currentBitrateMbps, state.selectedResolution.shortLabel),
                                style = MaterialTheme.typography.labelSmall,
                                color = TallyRedBright,
                            )
                        } else {
                            Text(
                                text = "REC ${state.timecodeText}",
                                style = MaterialTheme.typography.labelSmall,
                                color = LabelGray,
                            )
                        }
                    }
                    if (state.audioDeviceStatus.isBluetoothConnected) {
                        Text(
                            text = "BT: ${state.audioDeviceStatus.activeInputName}",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                            color = StudioGreen,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                DualVuMeter(
                    leftLevel = state.vuLeft,
                    rightLevel = state.vuRight,
                    isMuted = state.audioMuted,
                )
            }
        }

        // LEFT FLOATING QUICK-TOOL RAIL
        Column(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = 8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            QuickToolIcon(
                icon = Icons.Default.GridOn,
                active = state.showGrid,
                contentDescription = stringResource(R.string.cd_grid_toggle),
                onClick = onToggleGrid,
            )
            QuickToolIcon(
                icon = Icons.Default.AspectRatio,
                active = state.aspectGuide != AspectGuide.NONE,
                contentDescription = stringResource(R.string.cd_guides_toggle),
                onClick = onCycleAspectGuide,
            )
            QuickToolIcon(
                icon = Icons.Default.Straighten,
                active = state.showHorizonLevel,
                contentDescription = stringResource(R.string.cd_level_toggle),
                onClick = onToggleHorizonLevel,
            )
            QuickToolIcon(
                icon = Icons.Default.Equalizer,
                active = state.showScopes,
                contentDescription = stringResource(R.string.cd_scopes_toggle),
                onClick = onToggleScopes,
            )
            QuickToolIcon(
                icon = Icons.Default.ScreenRotation,
                active = false,
                contentDescription = stringResource(R.string.cd_orientation_toggle),
                onClick = onCycleOrientation,
            )
            if (state.capabilities.hasTorch) {
                QuickToolIcon(
                    icon = if (state.torchEnabled) Icons.Default.FlashOn else Icons.Default.FlashOff,
                    active = state.torchEnabled,
                    contentDescription = stringResource(R.string.cd_torch_toggle),
                    onClick = onToggleTorch,
                )
            }
        }

        // RIGHT FLOATING LIVE SCOPES (Matches Captura 2 Histogram + RGB Parade!)
        if (state.showScopes) {
            Column(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                LuminanceHistogramCard(
                    bins = state.frameAnalysis.luminanceBins,
                    clippedPct = state.frameAnalysis.clippedHighlightPct,
                )
                RgbParadeCard(
                    redBins = state.frameAnalysis.redBins,
                    greenBins = state.frameAnalysis.greenBins,
                    blueBins = state.frameAnalysis.blueBins,
                )
            }
        }

        // Active mode badge centered just above bottom deck
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 224.dp),
        ) {
            ModeIndicatorBadge(mode = state.cameraMode, isLive = isLive)
        }

        // BOTTOM CONTROL DECK (Matches Captura 1 & 2)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            // Expanded manual slider when user taps FOCUS / SHUTTER / ISO / WB
            AnimatedVisibility(
                visible = state.activeManualControl != null,
                enter = fadeIn(),
                exit = fadeOut(),
            ) {
                ManualControlSliderBar(
                    state = state,
                    onChangeIso = onChangeIso,
                    onChangeShutter = onChangeShutter,
                    onChangeFocus = onChangeFocus,
                    onSelectWb = onSelectWb,
                    onClose = { onSetActiveManualControl(null) },
                )
            }

            // Mode selector strip: AUTOMÁTICO / ESTÁNDAR | LOG 3 (BMD Gen 5) | HDR 10-BIT
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            ) {
                CameraMode.entries.forEach { mode ->
                    val selected = state.cameraMode == mode
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(
                                when {
                                    selected && mode == CameraMode.LOG3 -> LogAmber
                                    selected -> TelemetryWhite.copy(alpha = 0.2f)
                                    else -> HudGlass
                                },
                            )
                            .border(
                                0.75.dp,
                                when {
                                    selected && mode == CameraMode.LOG3 -> LogAmber
                                    selected -> TelemetryWhite.copy(alpha = 0.6f)
                                    else -> HairlineBorder
                                },
                                RoundedCornerShape(8.dp),
                            )
                            .clickable { onSelectMode(mode) }
                            .padding(horizontal = 12.dp, vertical = 7.dp)
                            .testTag("mode_${mode.name.lowercase()}"),
                    ) {
                        Text(
                            text = mode.stripLabel,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            ),
                            color = when {
                                selected && mode == CameraMode.LOG3 -> LogAmberDark
                                selected -> TelemetryWhite
                                else -> LabelGray
                            },
                        )
                    }
                }
            }

            // Primary Shutter Row: Gallery thumbnail + Record Button + Flip Camera
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                GalleryThumbnailButton(
                    thumbnail = state.latestClipThumbnail,
                    onClick = onOpenGallery,
                )

                CinemaRecordButton(
                    isRecording = state.isRecording,
                    isLogMode = isLog,
                    onClick = onToggleRecord,
                )

                IconButton(
                    onClick = onFlipCamera,
                    modifier = Modifier
                        .size(50.dp)
                        .clip(CircleShape)
                        .background(HudGlassStrong)
                        .border(0.75.dp, HairlineBorder, CircleShape)
                        .testTag("flip_camera_button"),
                ) {
                    Icon(
                        imageVector = Icons.Default.Cameraswitch,
                        contentDescription = stringResource(R.string.cd_flip_camera),
                        tint = TelemetryWhite,
                        modifier = Modifier.size(24.dp),
                    )
                }
            }

            // Lens zoom pills (0.5x | 1x | 2x | 3x) + AE-L + Mute
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                if (isLog) {
                    // Compact manual quick triggers matching Captura 2
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CompactParamButton(
                            label = "FOCUS",
                            value = if (state.isManualFocus) String.format("%.2fm", state.manualFocusMeters) else "AF",
                            active = state.activeManualControl == "FOCUS",
                            onClick = { onSetActiveManualControl("FOCUS") },
                        )
                        CompactParamButton(
                            label = "SHUTTER",
                            value = "1/${state.shutterDenominator}",
                            active = state.activeManualControl == "SHUTTER",
                            onClick = { onSetActiveManualControl("SHUTTER") },
                        )
                        CompactParamButton(
                            label = "ISO",
                            value = "${state.isoValue}",
                            active = state.activeManualControl == "ISO",
                            onClick = { onSetActiveManualControl("ISO") },
                        )
                    }
                } else {
                    ZoomSelectorStrip(
                        currentZoom = state.zoomRatio,
                        minZoom = state.capabilities.minZoomRatio,
                        maxZoom = state.capabilities.maxZoomRatio,
                        onSelectZoom = onSetZoom,
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onToggleAeLock,
                        modifier = Modifier.testTag("ae_lock_button"),
                    ) {
                        Icon(
                            imageVector = if (state.aeLocked) Icons.Default.Lock else Icons.Default.LockOpen,
                            contentDescription = stringResource(R.string.cd_ael_toggle),
                            tint = if (state.aeLocked) LogAmber else TelemetryWhite,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    IconButton(
                        onClick = onToggleMute,
                        modifier = Modifier.testTag("mute_audio_button"),
                    ) {
                        Icon(
                            imageVector = if (state.audioMuted) Icons.Default.MicOff else Icons.Default.Mic,
                            contentDescription = stringResource(R.string.cd_mute_toggle),
                            tint = if (state.audioMuted) TallyRedBright else TelemetryWhite,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }

            // Bottom format & reel status line
            Text(
                text = if (isLog) {
                    "REEL ${String.format("%03d", state.reelNumber)} • CLIP ${String.format("%03d", state.clipNumber)} • ${state.activeFormatSummary}"
                } else {
                    state.activeFormatSummary
                },
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = LabelGray,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun LandscapeHudOverlay(
    state: CineLogUiState,
    onToggleRecord: () -> Unit,
    onFlipCamera: () -> Unit,
    onSelectMode: (CameraMode) -> Unit,
    onSetZoom: (Float) -> Unit,
    onToggleAeLock: () -> Unit,
    onToggleMute: () -> Unit,
    onToggleTorch: () -> Unit,
    onToggleGrid: () -> Unit,
    onCycleAspectGuide: () -> Unit,
    onToggleHorizonLevel: () -> Unit,
    onToggleScopes: () -> Unit,
    onCycleOrientation: () -> Unit,
    onOpenImageSettings: () -> Unit,
    onOpenStreaming: () -> Unit,
    onOpenGeneralSettings: () -> Unit,
    onOpenGallery: () -> Unit,
    onSetActiveManualControl: (String?) -> Unit,
    onChangeIso: (Int) -> Unit,
    onChangeShutter: (Int) -> Unit,
    onChangeFocus: (Float) -> Unit,
    onSelectWb: (WhiteBalancePreset) -> Unit,
) {
    val isLog = state.cameraMode == CameraMode.LOG3
    val isLive = state.streamState == StreamConnectionState.CONNECTED_LOCAL_RECORD

    Box(
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding(),
    ) {
        // Compact Top Cinema Telemetry Bar across full landscape width
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .padding(horizontal = 14.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (isLive) TallyRed else if (isLog) LogAmber else Color(0xFF282D3A))
                        .padding(horizontal = 9.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = if (isLive) "DIRECTO" else state.cameraMode.badge,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (isLog && !isLive) LogAmberDark else TelemetryWhite,
                    )
                }
                if (state.isRecording) {
                    RecordingDot(active = true)
                }
                Text(
                    text = state.timecodeText,
                    style = TimecodeTextStyle,
                    color = if (state.isRecording) TallyRedBright else TelemetryWhite,
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(HudGlass)
                    .border(0.75.dp, HairlineBorder.copy(alpha = 0.7f), RoundedCornerShape(8.dp))
                    .padding(horizontal = 12.dp, vertical = 5.dp),
            ) {
                TelemetryCell("FPS", "${state.selectedFps}") { onOpenImageSettings() }
                TelemetryCell("SHUTTER", if (state.isManualExposure) "1/${state.shutterDenominator}" else "AUTO") {
                    onSetActiveManualControl("SHUTTER")
                }
                TelemetryCell("ISO", if (state.isManualExposure) "${state.isoValue}" else "AUTO") {
                    onSetActiveManualControl("ISO")
                }
                TelemetryCell("WB", "${state.wbPreset.kelvin}K") {
                    onSetActiveManualControl("WB")
                }
            }

            DualVuMeter(
                leftLevel = state.vuLeft,
                rightLevel = state.vuRight,
                isMuted = state.audioMuted,
            )
        }

        // Left slim quick-tool rail
        Column(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            QuickToolIcon(Icons.Default.GridOn, state.showGrid, stringResource(R.string.cd_grid_toggle), onToggleGrid)
            QuickToolIcon(Icons.Default.AspectRatio, state.aspectGuide != AspectGuide.NONE, stringResource(R.string.cd_guides_toggle), onCycleAspectGuide)
            QuickToolIcon(Icons.Default.Straighten, state.showHorizonLevel, stringResource(R.string.cd_level_toggle), onToggleHorizonLevel)
            QuickToolIcon(Icons.Default.Equalizer, state.showScopes, stringResource(R.string.cd_scopes_toggle), onToggleScopes)
            QuickToolIcon(Icons.Default.ScreenRotation, false, stringResource(R.string.cd_orientation_toggle), onCycleOrientation)
        }

        // Bottom-left mini scopes & format summary in landscape
        if (state.showScopes) {
            Row(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 58.dp, bottom = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Bottom,
            ) {
                LuminanceHistogramCard(state.frameAnalysis.luminanceBins, state.frameAnalysis.clippedHighlightPct)
                RgbParadeCard(state.frameAnalysis.redBins, state.frameAnalysis.greenBins, state.frameAnalysis.blueBins)
                Text(
                    text = state.activeFormatSummary,
                    style = MaterialTheme.typography.labelSmall,
                    color = LabelGray,
                    modifier = Modifier.padding(bottom = 4.dp),
                )
            }
        }

        // Center-bottom zoom + mode switcher + optional manual slider
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = if (state.showScopes) 72.dp else 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            AnimatedVisibility(visible = state.activeManualControl != null) {
                ManualControlSliderBar(
                    state = state,
                    onChangeIso = onChangeIso,
                    onChangeShutter = onChangeShutter,
                    onChangeFocus = onChangeFocus,
                    onSelectWb = onSelectWb,
                    onClose = { onSetActiveManualControl(null) },
                    modifier = Modifier.width(340.dp),
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                ZoomSelectorStrip(
                    currentZoom = state.zoomRatio,
                    minZoom = state.capabilities.minZoomRatio,
                    maxZoom = state.capabilities.maxZoomRatio,
                    onSelectZoom = onSetZoom,
                )
                CameraMode.entries.forEach { mode ->
                    val selected = state.cameraMode == mode
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (selected && mode == CameraMode.LOG3) LogAmber else if (selected) Color.White.copy(0.22f) else HudGlass)
                            .clickable { onSelectMode(mode) }
                            .padding(horizontal = 9.dp, vertical = 6.dp),
                    ) {
                        Text(
                            text = mode.badge,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (selected && mode == CameraMode.LOG3) LogAmberDark else TelemetryWhite,
                        )
                    }
                }
            }
        }

        // Right vertical cinema rig control dock
        Column(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 12.dp, top = 42.dp, bottom = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                IconButton(onClick = onOpenStreaming) {
                    Icon(
                        imageVector = Icons.Default.SettingsInputAntenna,
                        contentDescription = stringResource(R.string.cd_streaming_sheet),
                        tint = if (isLive) TallyRedBright else TelemetryWhite,
                        modifier = Modifier.size(20.dp),
                    )
                }
                IconButton(onClick = onOpenImageSettings) {
                    Icon(
                        imageVector = Icons.Default.Tune,
                        contentDescription = stringResource(R.string.cd_lut_sheet),
                        tint = if (isLog) LogAmber else TelemetryWhite,
                        modifier = Modifier.size(20.dp),
                    )
                }
                IconButton(onClick = onOpenGeneralSettings) {
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = stringResource(R.string.cd_settings),
                        tint = TelemetryWhite,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            CinemaRecordButton(
                isRecording = state.isRecording,
                isLogMode = isLog,
                onClick = onToggleRecord,
                outerSize = 68.dp,
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                GalleryThumbnailButton(thumbnail = state.latestClipThumbnail, onClick = onOpenGallery)
                IconButton(onClick = onFlipCamera) {
                    Icon(
                        imageVector = Icons.Default.Cameraswitch,
                        contentDescription = stringResource(R.string.cd_flip_camera),
                        tint = TelemetryWhite,
                        modifier = Modifier.size(22.dp),
                    )
                }
                IconButton(onClick = onToggleAeLock) {
                    Icon(
                        imageVector = if (state.aeLocked) Icons.Default.Lock else Icons.Default.LockOpen,
                        contentDescription = stringResource(R.string.cd_ael_toggle),
                        tint = if (state.aeLocked) LogAmber else TelemetryWhite,
                        modifier = Modifier.size(19.dp),
                    )
                }
                IconButton(onClick = onToggleMute) {
                    Icon(
                        imageVector = if (state.audioMuted) Icons.Default.MicOff else Icons.Default.Mic,
                        contentDescription = stringResource(R.string.cd_mute_toggle),
                        tint = if (state.audioMuted) TallyRedBright else TelemetryWhite,
                        modifier = Modifier.size(19.dp),
                    )
                }
            }
            if (state.capabilities.hasTorch) {
                IconButton(onClick = onToggleTorch) {
                    Icon(
                        imageVector = if (state.torchEnabled) Icons.Default.FlashOn else Icons.Default.FlashOff,
                        contentDescription = stringResource(R.string.cd_torch_toggle),
                        tint = if (state.torchEnabled) LogAmber else TelemetryWhite,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun TelemetryCell(
    label: String,
    value: String,
    highlighted: Boolean = false,
    onClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 2.dp),
        horizontalAlignment = Alignment.Start,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp, letterSpacing = 0.7.sp),
            color = if (highlighted) LogAmber else LabelGray,
        )
        Text(
            text = value,
            style = TelemetryTextStyle.copy(fontSize = 12.sp),
            color = if (highlighted) LogAmber else TelemetryWhite,
            maxLines = 1,
        )
    }
}

@Composable
private fun QuickToolIcon(
    icon: ImageVector,
    active: Boolean,
    contentDescription: String,
    onClick: () -> Unit,
) {
    IconButton(
        onClick = onClick,
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (active) LogAmber.copy(alpha = 0.22f) else HudGlass)
            .border(
                0.75.dp,
                if (active) LogAmber.copy(alpha = 0.75f) else HairlineBorder.copy(alpha = 0.6f),
                RoundedCornerShape(10.dp),
            ),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (active) LogAmber else TelemetryWhite.copy(alpha = 0.85f),
            modifier = Modifier.size(19.dp),
        )
    }
}

@Composable
private fun ModeIndicatorBadge(mode: CameraMode, isLive: Boolean) {
    val bg = when {
        isLive -> TallyRed
        mode == CameraMode.LOG3 -> LogAmber
        else -> HudGlassStrong
    }
    val fg = when {
        isLive -> TelemetryWhite
        mode == CameraMode.LOG3 -> LogAmberDark
        else -> TelemetryWhite
    }
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(bg)
            .border(0.75.dp, if (mode == CameraMode.LOG3 && !isLive) LogAmber else HairlineBorder, RoundedCornerShape(8.dp))
            .padding(horizontal = 12.dp, vertical = 4.dp),
    ) {
        Text(
            text = if (isLive) "EN DIRECTO" else mode.indicatorLabel,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp),
            color = fg,
        )
    }
}

@Composable
private fun GalleryThumbnailButton(
    thumbnail: android.graphics.Bitmap?,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(HudGlassStrong)
            .border(1.dp, TelemetryWhite.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .testTag("gallery_thumbnail_button"),
        contentAlignment = Alignment.Center,
    ) {
        if (thumbnail != null) {
            Image(
                bitmap = thumbnail.asImageBitmap(),
                contentDescription = stringResource(R.string.cd_gallery),
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Icon(
                imageVector = Icons.Default.PhotoLibrary,
                contentDescription = stringResource(R.string.cd_gallery),
                tint = TelemetryWhite,
                modifier = Modifier.size(22.dp),
            )
        }
    }
}

@Composable
private fun ZoomSelectorStrip(
    currentZoom: Float,
    minZoom: Float,
    maxZoom: Float,
    onSelectZoom: (Float) -> Unit,
) {
    val stops = listOf(0.5f, 1.0f, 2.0f, 3.0f).filter { it >= (minZoom - 0.1f) && it <= maxZoom.coerceAtLeast(3.0f) }
        .ifEmpty { listOf(1.0f) }

    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(20.dp))
            .background(HudGlassStrong)
            .border(0.75.dp, HairlineBorder, RoundedCornerShape(20.dp))
            .padding(horizontal = 4.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        stops.forEach { zoom ->
            val selected = kotlin.math.abs(currentZoom - zoom) < 0.25f
            val label = if (zoom == 0.5f) "0.5x" else "${zoom.toInt()}x"
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(if (selected) TelemetryWhite.copy(alpha = 0.2f) else Color.Transparent)
                    .clickable { onSelectZoom(zoom) }
                    .padding(horizontal = 10.dp, vertical = 7.dp),
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    ),
                    color = if (selected) LogAmber else TelemetryWhite,
                )
            }
        }
    }
}

@Composable
private fun CompactParamButton(
    label: String,
    value: String,
    active: Boolean,
    onClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(if (active) LogAmber.copy(alpha = 0.2f) else HudGlass)
            .border(0.75.dp, if (active) LogAmber else HairlineBorder, RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 5.dp),
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp), color = if (active) LogAmber else LabelGray)
        Text(value, style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp, fontWeight = FontWeight.Bold), color = TelemetryWhite)
    }
}

@Composable
private fun ManualControlSliderBar(
    state: CineLogUiState,
    onChangeIso: (Int) -> Unit,
    onChangeShutter: (Int) -> Unit,
    onChangeFocus: (Float) -> Unit,
    onSelectWb: (WhiteBalancePreset) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val control = state.activeManualControl ?: return
    val caps = state.capabilities
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(HudGlassStrong)
            .border(0.75.dp, LogAmber.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = when (control) {
                    "ISO" -> "ISO MANUAL: ${state.isoValue}"
                    "SHUTTER" -> "OBTURADOR: 1/${state.shutterDenominator}s"
                    "FOCUS" -> "ENFOQUE MANUAL: ${String.format("%.2fm", state.manualFocusMeters)}"
                    "WB" -> "BALANCE DE BLANCOS: ${state.wbPreset.label} (${state.wbPreset.kelvin}K)"
                    else -> control
                },
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = LogAmber,
            )
            Text(
                text = "Listo",
                style = MaterialTheme.typography.labelSmall,
                color = TelemetryWhite,
                modifier = Modifier
                    .clickable(onClick = onClose)
                    .padding(horizontal = 6.dp, vertical = 2.dp),
            )
        }
        when (control) {
            "ISO" -> Slider(
                value = state.isoValue.toFloat(),
                onValueChange = { onChangeIso(it.toInt()) },
                valueRange = caps.isoMin.toFloat()..caps.isoMax.toFloat().coerceAtLeast(caps.isoMin + 100f),
                colors = SliderDefaults.colors(thumbColor = LogAmber, activeTrackColor = LogAmber),
            )
            "SHUTTER" -> {
                val shutters = listOf(24, 25, 30, 48, 50, 60, 100, 120, 240, 500, 1000)
                val idx = shutters.indexOfFirst { it >= state.shutterDenominator }.takeIf { it >= 0 } ?: 3
                Slider(
                    value = idx.toFloat(),
                    onValueChange = { onChangeShutter(shutters[it.toInt().coerceIn(0, shutters.lastIndex)]) },
                    valueRange = 0f..shutters.lastIndex.toFloat(),
                    steps = shutters.size - 2,
                    colors = SliderDefaults.colors(thumbColor = LogAmber, activeTrackColor = LogAmber),
                )
            }
            "FOCUS" -> Slider(
                value = state.manualFocusMeters,
                onValueChange = onChangeFocus,
                valueRange = 0.2f..6.0f,
                colors = SliderDefaults.colors(thumbColor = LogAmber, activeTrackColor = LogAmber),
            )
            "WB" -> {
                HorizontalDivider(color = HairlineBorder, thickness = 0.5.dp, modifier = Modifier.padding(vertical = 6.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    WhiteBalancePreset.entries.forEach { preset ->
                        val selected = state.wbPreset == preset
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (selected) LogAmber else Color(0xFF262A33))
                                .clickable { onSelectWb(preset) }
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                        ) {
                            Text(
                                text = "${preset.label} ${preset.kelvin}K",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) LogAmberDark else TelemetryWhite,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ViewfinderGuidesCanvas(
    showGrid: Boolean,
    aspectGuide: AspectGuide,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        if (showGrid) {
            val gridColor = Color.White.copy(alpha = 0.26f)
            val stroke = 1.dp.toPx()
            drawLine(gridColor, Offset(w / 3f, 0f), Offset(w / 3f, h), stroke)
            drawLine(gridColor, Offset(w * 2f / 3f, 0f), Offset(w * 2f / 3f, h), stroke)
            drawLine(gridColor, Offset(0f, h / 3f), Offset(w, h / 3f), stroke)
            drawLine(gridColor, Offset(0f, h * 2f / 3f), Offset(w, h * 2f / 3f), stroke)

            // Center crosshair
            val cx = w / 2f
            val cy = h / 2f
            val arm = 8.dp.toPx()
            drawLine(Color.White.copy(alpha = 0.55f), Offset(cx - arm, cy), Offset(cx + arm, cy), stroke)
            drawLine(Color.White.copy(alpha = 0.55f), Offset(cx, cy - arm), Offset(cx, cy + arm), stroke)
        }

        if (aspectGuide != AspectGuide.NONE && aspectGuide.ratio > 0f) {
            val screenRatio = w / h
            val matteColor = Color.Black.copy(alpha = 0.58f)
            val borderColor = LogAmber.copy(alpha = 0.7f)
            if (aspectGuide.ratio > screenRatio) {
                val targetH = w / aspectGuide.ratio
                val barH = (h - targetH) / 2f
                drawRect(matteColor, Offset.Zero, androidx.compose.ui.geometry.Size(w, barH))
                drawRect(matteColor, Offset(0f, h - barH), androidx.compose.ui.geometry.Size(w, barH))
                drawLine(borderColor, Offset(0f, barH), Offset(w, barH), 1.dp.toPx())
                drawLine(borderColor, Offset(0f, h - barH), Offset(w, h - barH), 1.dp.toPx())
            } else {
                val targetW = h * aspectGuide.ratio
                val barW = (w - targetW) / 2f
                drawRect(matteColor, Offset.Zero, androidx.compose.ui.geometry.Size(barW, h))
                drawRect(matteColor, Offset(w - barW, 0f), androidx.compose.ui.geometry.Size(barW, h))
                drawLine(borderColor, Offset(barW, 0f), Offset(barW, h), 1.dp.toPx())
                drawLine(borderColor, Offset(w - barW, 0f), Offset(w - barW, h), 1.dp.toPx())
            }
        }
    }
}

@Composable
private fun HorizonLevelOverlay(
    rollDegrees: Float,
    isAligned: Boolean,
    modifier: Modifier = Modifier,
) {
    val lineColor = if (isAligned) StudioGreen else Color.White.copy(alpha = 0.75f)
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Box(
            modifier = Modifier
                .width(128.dp)
                .height(2.dp)
                .rotate(-rollDegrees.coerceIn(-35f, 35f))
                .background(lineColor),
        )
        Text(
            text = String.format(Locale.US, "%.1f°", rollDegrees),
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
            color = lineColor,
        )
    }
}
