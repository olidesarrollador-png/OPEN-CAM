package com.example

import android.Manifest
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.OrientationLockMode
import com.example.ui.camera.ViewfinderScreen
import com.example.ui.permissions.PermissionsGateOverlay
import com.example.ui.sheets.GallerySheet
import com.example.ui.sheets.ImageSettingsSheet
import com.example.ui.sheets.SettingsScreen
import com.example.ui.sheets.StreamingSheet
import com.example.ui.theme.CineLogTheme
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.HudGlassStrong
import com.example.ui.theme.LogAmber
import com.example.viewmodel.CineLogViewModel
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {

    private val viewModel: CineLogViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        applyImmersiveFullscreen()

        setContent {
            CineLogTheme {
                val state by viewModel.uiState.collectAsStateWithLifecycle()

                // Apply user-selected orientation preference (FREE allows vertical & horizontal recording!)
                LaunchedEffect(state.orientationLockMode) {
                    requestedOrientation = when (state.orientationLockMode) {
                        OrientationLockMode.FREE -> ActivityInfo.SCREEN_ORIENTATION_FULL_USER
                        OrientationLockMode.LANDSCAPE -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                        OrientationLockMode.PORTRAIT -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT
                    }
                }

                // Auto-dismiss transient toast banner
                LaunchedEffect(state.userMessage) {
                    if (state.userMessage != null) {
                        delay(2600L)
                        viewModel.clearMessage()
                    }
                }

                // Runtime Permissions Launcher: Camera, Microphone, Location, Bluetooth
                val permissionLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.RequestMultiplePermissions(),
                ) {
                    viewModel.refreshPermissions()
                }

                val launchAllPermissions = {
                    val perms = buildList {
                        add(Manifest.permission.CAMERA)
                        add(Manifest.permission.RECORD_AUDIO)
                        add(Manifest.permission.ACCESS_COARSE_LOCATION)
                        add(Manifest.permission.ACCESS_FINE_LOCATION)
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            add(Manifest.permission.BLUETOOTH_CONNECT)
                        }
                    }.toTypedArray()
                    permissionLauncher.launch(perms)
                }

                // Zero-permission Android Photo Picker (Play Policy compliant gallery access!)
                val galleryPickerLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.PickVisualMedia(),
                ) { uri ->
                    if (uri != null) {
                        runCatching {
                            val viewIntent = Intent(Intent.ACTION_VIEW).apply {
                                setDataAndType(uri, contentResolver.getType(uri) ?: "video/*")
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            }
                            startActivity(Intent.createChooser(viewIntent, "Abrir clip"))
                        }
                    }
                }

                // Real .cube 3D LUT importer via SAF
                val cubeLutPickerLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.OpenDocument(),
                ) { uri ->
                    if (uri != null) {
                        viewModel.importCubeLut(uri)
                    }
                }

                Box(modifier = Modifier.fillMaxSize()) {
                    // Main Full-Screen Camera Viewfinder
                    ViewfinderScreen(
                        state = state,
                        onBindCamera = { lo, sp -> viewModel.bindCamera(lo, sp) },
                        onToggleRecord = viewModel::toggleRecording,
                        onFlipCamera = viewModel::flipCamera,
                        onSelectMode = viewModel::setCameraMode,
                        onSetZoom = viewModel::setZoom,
                        onTapToFocus = viewModel::tapToFocus,
                        onToggleAeLock = viewModel::toggleAeLock,
                        onToggleMute = viewModel::toggleAudioMute,
                        onToggleTorch = viewModel::toggleTorch,
                        onToggleGrid = viewModel::toggleGrid,
                        onCycleAspectGuide = viewModel::cycleAspectGuide,
                        onToggleHorizonLevel = viewModel::toggleHorizonLevel,
                        onToggleScopes = viewModel::toggleScopes,
                        onCycleOrientation = viewModel::cycleOrientationMode,
                        onOpenImageSettings = { viewModel.setShowImageSettingsSheet(true) },
                        onOpenStreaming = { viewModel.setShowStreamingSheet(true) },
                        onOpenGeneralSettings = { viewModel.setShowGeneralSettings(true) },
                        onOpenGallery = { viewModel.setShowGallerySheet(true) },
                        onSetActiveManualControl = viewModel::setActiveManualControl,
                        onChangeIso = viewModel::setIso,
                        onChangeShutter = viewModel::setShutterDenominator,
                        onChangeFocus = viewModel::setManualFocusMeters,
                        onSelectWb = viewModel::setWbPreset,
                        onRequestCameraPermission = launchAllPermissions,
                    )

                    // Captura 3: Image Settings & LUTs Bottom Sheet
                    AnimatedVisibility(
                        visible = state.showImageSettingsSheet,
                        enter = slideInVertically { it } + fadeIn(),
                        exit = slideOutVertically { it } + fadeOut(),
                        modifier = Modifier.align(Alignment.BottomCenter),
                    ) {
                        ImageSettingsSheet(
                            state = state,
                            onClose = { viewModel.setShowImageSettingsSheet(false) },
                            onSelectTab = viewModel::setActiveSettingsTab,
                            onToggleLog3 = viewModel::toggleRecordInLog3,
                            onSelectColorGamut = viewModel::setColorGamut,
                            onToggleLutMonitoring = viewModel::setLutMonitoringEnabled,
                            onSelectLut = viewModel::setLutPreset,
                            onImportCubeLut = {
                                cubeLutPickerLauncher.launch(arrayOf("*/*"))
                            },
                            onToggleFalseColor = viewModel::toggleFalseColor,
                            onToggleZebra = viewModel::toggleZebra,
                            onToggleFocusPeaking = viewModel::toggleFocusPeaking,
                            onToggleAnamorphic = viewModel::toggleAnamorphic,
                            onSelectResolution = viewModel::setResolution,
                            onSelectFps = viewModel::setFps,
                            onSelectCodec = viewModel::setCodec,
                            onToggle10Bit = viewModel::setUse10Bit,
                            onSelectWb = viewModel::setWbPreset,
                            onChangeIso = viewModel::setIso,
                            onChangeShutter = viewModel::setShutterDenominator,
                            onChangeFocus = viewModel::setManualFocusMeters,
                        )
                    }

                    // Captura 4: Streaming Bottom Sheet
                    AnimatedVisibility(
                        visible = state.showStreamingSheet,
                        enter = slideInVertically { it } + fadeIn(),
                        exit = slideOutVertically { it } + fadeOut(),
                        modifier = Modifier.align(Alignment.BottomCenter),
                    ) {
                        StreamingSheet(
                            state = state,
                            onClose = { viewModel.setShowStreamingSheet(false) },
                            onSelectPlatform = viewModel::selectStreamPlatform,
                            onUpdateServerUrl = viewModel::updateStreamServerUrl,
                            onUpdateStreamKey = viewModel::updateStreamKey,
                            onToggleShowStreamKey = viewModel::toggleShowStreamKey,
                            onUpdateStreamTitle = viewModel::updateStreamTitle,
                            onSelectQuality = viewModel::setStreamQuality,
                            onToggleLocalLog = viewModel::toggleStreamLocalLog,
                            onStartOrTestStream = viewModel::startOrTestStream,
                            onStopStream = viewModel::stopStream,
                        )
                    }

                    // Gallery Sheet (Movies/CineLog + System Photo Picker)
                    AnimatedVisibility(
                        visible = state.showGallerySheet,
                        enter = slideInVertically { it } + fadeIn(),
                        exit = slideOutVertically { it } + fadeOut(),
                        modifier = Modifier.align(Alignment.BottomCenter),
                    ) {
                        GallerySheet(
                            clips = state.recordedClips,
                            onClose = { viewModel.setShowGallerySheet(false) },
                            onPlayClip = { clip ->
                                runCatching {
                                    val intent = Intent(Intent.ACTION_VIEW).apply {
                                        setDataAndType(clip.uri, "video/mp4")
                                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                    }
                                    startActivity(Intent.createChooser(intent, "Reproducir vídeo"))
                                }
                            },
                            onShareClip = { clip ->
                                runCatching {
                                    val intent = Intent(Intent.ACTION_SEND).apply {
                                        type = "video/mp4"
                                        putExtra(Intent.EXTRA_STREAM, clip.uri)
                                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                    }
                                    startActivity(Intent.createChooser(intent, "Compartir clip"))
                                }
                            },
                            onDeleteClip = viewModel::deleteClip,
                            onOpenSystemPhotoPicker = {
                                galleryPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo),
                                )
                            },
                        )
                    }

                    // Captura 5: Full-Screen General Settings
                    AnimatedVisibility(
                        visible = state.showGeneralSettings,
                        enter = fadeIn(),
                        exit = fadeOut(),
                    ) {
                        SettingsScreen(
                            state = state,
                            onBack = { viewModel.setShowGeneralSettings(false) },
                            onUpdateCompatibility = viewModel::setCompatibilityToggles,
                            onSelectOrientation = viewModel::setOrientationMode,
                            onSelectResolution = viewModel::setResolution,
                            onSelectFps = viewModel::setFps,
                            onSelectCodec = viewModel::setCodec,
                            onToggle10Bit = viewModel::setUse10Bit,
                            onToggleGps = viewModel::setGpsTagging,
                            onUpdateAudio = viewModel::setAudioSettings,
                            onOpenStreaming = {
                                viewModel.setShowGeneralSettings(false)
                                viewModel.setShowStreamingSheet(true)
                            },
                            onSelectTimecodeMode = viewModel::setTimecodeMode,
                            onJamResetTimecode = viewModel::jamResetTimecode,
                            onCalibrateHorizon = viewModel::calibrateHorizon,
                            onOpenPermissions = {
                                viewModel.setShowGeneralSettings(false)
                                viewModel.openPermissionsIntro()
                            },
                            onOpenGallery = {
                                viewModel.setShowGeneralSettings(false)
                                viewModel.setShowGallerySheet(true)
                            },
                        )
                    }

                    // Permissions Onboarding Gate (Cámara, Micrófono, Ubicación, Bluetooth, Galería)
                    AnimatedVisibility(
                        visible = state.showPermissionsIntro,
                        enter = fadeIn(),
                        exit = fadeOut(),
                    ) {
                        PermissionsGateOverlay(
                            status = state.permissions,
                            onRequestPermissions = launchAllPermissions,
                            onOpenGalleryPicker = {
                                galleryPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo),
                                )
                            },
                            onContinue = { viewModel.dismissPermissionsIntro() },
                        )
                    }

                    // Transient status toast banner
                    AnimatedVisibility(
                        visible = state.userMessage != null,
                        enter = fadeIn(),
                        exit = fadeOut(),
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .safeDrawingPadding()
                            .padding(top = 64.dp, start = 20.dp, end = 20.dp),
                    ) {
                        state.userMessage?.let { message ->
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(HudGlassStrong)
                                    .border(0.75.dp, HairlineBorder, RoundedCornerShape(10.dp))
                                    .padding(horizontal = 16.dp, vertical = 10.dp),
                            ) {
                                Text(
                                    text = message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = LogAmber,
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        applyImmersiveFullscreen()
        viewModel.refreshPermissions()
        viewModel.refreshAudioDevices()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) applyImmersiveFullscreen()
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        viewModel.onDisplayConfigurationChanged()
        applyImmersiveFullscreen()
    }

    private fun applyImmersiveFullscreen() {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        val controller = WindowInsetsControllerCompat(window, window.decorView)
        controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.systemBars())
    }
}
