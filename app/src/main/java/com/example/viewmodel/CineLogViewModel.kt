package com.example.viewmodel

import android.Manifest
import android.app.Application
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.camera.core.MeteringPointFactory
import androidx.camera.core.Preview
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.viewModelScope
import com.example.camera.AudioLevelMonitor
import com.example.camera.CineLogCameraController
import com.example.camera.CubeLutParser
import com.example.camera.HorizonSensor
import com.example.camera.LocationHelper
import com.example.camera.MediaGalleryRepository
import com.example.camera.RtmpConnectionTester
import com.example.camera.RtmpProbeResult
import com.example.data.CineLogPreferences
import com.example.model.AspectGuide
import com.example.model.AudioChannelMode
import com.example.model.CameraMode
import com.example.model.CineLogUiState
import com.example.model.ColorGamut
import com.example.model.DeviceCameraCapabilities
import com.example.model.FocusReticleState
import com.example.model.LutPreset
import com.example.model.OrientationLockMode
import com.example.model.PermissionStatus
import com.example.model.RecordedClip
import com.example.model.SettingsTab
import com.example.model.StreamConnectionState
import com.example.model.StreamPlatform
import com.example.model.StreamQualityPreset
import com.example.model.TimecodeMode
import com.example.model.VideoCodec
import com.example.model.VideoResolutionOption
import com.example.model.WhiteBalancePreset
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.abs

class CineLogViewModel(application: Application) : AndroidViewModel(application) {

    private val preferences = CineLogPreferences(application)
    private val audioMonitor = AudioLevelMonitor(application)
    private val locationHelper = LocationHelper(application)
    private val galleryRepo = MediaGalleryRepository(application)

    private val _uiState = MutableStateFlow(CineLogUiState())
    val uiState: StateFlow<CineLogUiState> = _uiState.asStateFlow()

    private var lastLifecycleOwner: LifecycleOwner? = null
    private var lastSurfaceProvider: Preview.SurfaceProvider? = null
    private var timecodeJob: Job? = null
    private var lastRecordedBytes: Long = 0L
    private var lastStatsTimeMs: Long = 0L

    private val horizonSensor = HorizonSensor(application) { rawRoll ->
        val offset = _uiState.value.horizonCalibrationOffset
        val calibrated = rawRoll - offset
        _uiState.update {
            it.copy(
                horizonRollDegrees = calibrated,
                isLevelAligned = abs(calibrated) < 1.2f,
            )
        }
    }

    val cameraController = CineLogCameraController(
        context = application,
        onCapabilitiesUpdated = ::handleCapabilitiesUpdated,
        onAnalysisUpdate = { data ->
            _uiState.update { it.copy(frameAnalysis = data) }
        },
        onRecordingEvent = ::handleRecordingEvent,
        onZoomRatioChanged = { zoom ->
            _uiState.update { it.copy(zoomRatio = zoom) }
        },
        onError = { msg ->
            _uiState.update { it.copy(userMessage = msg) }
        },
    )

    init {
        refreshPermissions()
        refreshAudioDevices()
        refreshGallery()
        viewModelScope.launch {
            val saved = preferences.settingsFlow.first()
            _uiState.update { current ->
                current.copy(
                    cameraMode = saved.cameraMode,
                    recordInLog3 = saved.cameraMode == CameraMode.LOG3,
                    selectedCodec = saved.codec,
                    selectedFps = saved.selectedFps,
                    colorGamut = saved.colorGamut,
                    selectedLut = saved.selectedLut,
                    enableLutMonitoring = saved.enableLutMonitoring,
                    use10BitWhenAvailable = saved.use10Bit,
                    universalCompatibility = saved.universalCompatibility,
                    hardwareAcceleration = saved.hardwareAcceleration,
                    lowPowerMode = saved.lowPowerMode,
                    orientationLockMode = saved.orientationLockMode,
                    gpsTaggingEnabled = saved.gpsTaggingEnabled,
                    showGrid = saved.showGrid,
                    aspectGuide = saved.aspectGuide,
                    showHorizonLevel = saved.showHorizonLevel,
                    showScopes = saved.showScopes,
                    anamorphicDesqueeze = saved.anamorphicDesqueeze,
                    horizonCalibrationOffset = saved.horizonCalibrationOffset,
                    audioChannelMode = saved.audioChannelMode,
                    audioGainDb = saved.audioGainDb,
                    headphoneMonitorEnabled = saved.headphoneMonitorEnabled,
                    timecodeMode = saved.timecodeMode,
                    reelNumber = saved.reelNumber,
                    clipNumber = saved.clipNumber,
                    streamPlatform = saved.streamPlatform,
                    streamServerUrl = saved.streamServerUrl,
                    streamTitle = saved.streamTitle,
                    streamQuality = saved.streamQuality,
                    recordLocalLogSimultaneously = saved.recordLocalLogSimultaneously,
                    showPermissionsIntro = !saved.permissionsIntroSeen && !current.permissions.allRuntimeGranted,
                )
            }
            syncAnalyzerFlags()
            startTimecodeTicker()
        }
        horizonSensor.start()
    }

    fun refreshPermissions() {
        val ctx = getApplication<Application>()
        val cameraOk = ContextCompat.checkSelfPermission(ctx, Manifest.permission.CAMERA) ==
            PackageManager.PERMISSION_GRANTED
        val micOk = ContextCompat.checkSelfPermission(ctx, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
        val fineLocOk = ContextCompat.checkSelfPermission(ctx, Manifest.permission.ACCESS_FINE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED
        val coarseLocOk = ContextCompat.checkSelfPermission(ctx, Manifest.permission.ACCESS_COARSE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED
        val btOk = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.BLUETOOTH_CONNECT) ==
                PackageManager.PERMISSION_GRANTED
        } else {
            true
        }

        val status = PermissionStatus(
            cameraGranted = cameraOk,
            microphoneGranted = micOk,
            locationGranted = fineLocOk || coarseLocOk,
            bluetoothGranted = btOk,
            galleryReady = true,
        )
        _uiState.update { it.copy(permissions = status) }

        if (fineLocOk || coarseLocOk) {
            val loc = locationHelper.getBestLastKnownLocation(fineLocOk, coarseLocOk)
            _uiState.update { it.copy(lastLocationLabel = locationHelper.formatLocationLabel(loc)) }
        }
        refreshAudioDevices()
        if (micOk && !_uiState.value.isRecording && !_uiState.value.audioMuted) {
            startStandbyAudioMeter()
        }
    }

    fun dismissPermissionsIntro() {
        _uiState.update { it.copy(showPermissionsIntro = false) }
        viewModelScope.launch { preferences.markPermissionsIntroSeen() }
    }

    fun openPermissionsIntro() {
        _uiState.update { it.copy(showPermissionsIntro = true) }
    }

    fun refreshAudioDevices() {
        val info = audioMonitor.queryAudioDevices()
        _uiState.update { it.copy(audioDeviceStatus = info) }
    }

    fun refreshGallery() {
        viewModelScope.launch {
            val clips = galleryRepo.loadCineLogClips()
            _uiState.update {
                it.copy(
                    recordedClips = clips,
                    latestClipThumbnail = clips.firstOrNull()?.thumbnail,
                )
            }
        }
    }

    fun deleteClip(clip: RecordedClip) {
        viewModelScope.launch {
            val deleted = galleryRepo.deleteClip(clip.uri)
            if (deleted) {
                refreshGallery()
                showMessage("Clip eliminado de la galería")
            } else {
                showMessage("No se pudo eliminar el clip")
            }
        }
    }

    fun bindCamera(lifecycleOwner: LifecycleOwner, surfaceProvider: Preview.SurfaceProvider) {
        lastLifecycleOwner = lifecycleOwner
        lastSurfaceProvider = surfaceProvider
        if (!_uiState.value.permissions.cameraGranted) return

        val state = _uiState.value
        cameraController.bindCamera(
            lifecycleOwner = lifecycleOwner,
            surfaceProvider = surfaceProvider,
            isFrontCamera = state.isFrontCamera,
            requestedQuality = state.selectedResolution.quality,
            requestedFps = state.selectedFps,
            cameraMode = state.cameraMode,
            use10BitWhenAvailable = state.use10BitWhenAvailable,
        )
    }

    private fun rebindCameraIfReady() {
        val lo = lastLifecycleOwner ?: return
        val sp = lastSurfaceProvider ?: return
        if (_uiState.value.isRecording) return
        bindCamera(lo, sp)
    }

    fun onDisplayConfigurationChanged() {
        cameraController.updateTargetRotation()
    }

    private fun handleCapabilitiesUpdated(caps: DeviceCameraCapabilities) {
        _uiState.update { current ->
            val validRes = caps.supportedResolutions.firstOrNull {
                it.quality == current.selectedResolution.quality
            } ?: caps.supportedResolutions.firstOrNull() ?: VideoResolutionOption.FALLBACK

            val validFps = if (caps.supportedFps.contains(current.selectedFps)) {
                current.selectedFps
            } else {
                caps.supportedFps.firstOrNull() ?: 30
            }

            current.copy(
                capabilities = caps,
                selectedResolution = validRes,
                selectedFps = validFps,
                isoValue = current.isoValue.coerceIn(caps.isoMin, caps.isoMax),
            )
        }
        applyCurrentCameraControls()
    }

    private fun applyCurrentCameraControls() {
        val s = _uiState.value
        cameraController.applyCameraControls(
            cameraMode = s.cameraMode,
            isManualExposure = s.isManualExposure,
            isoValue = s.isoValue,
            shutterDenominator = s.shutterDenominator,
            isManualFocus = s.isManualFocus,
            focusNormalized = s.manualFocusMeters,
            wbPreset = s.wbPreset,
            aeLocked = s.aeLocked,
            targetFps = s.selectedFps,
        )
    }

    private fun syncAnalyzerFlags() {
        val s = _uiState.value
        cameraController.frameAnalyzer.computeScopes = s.showScopes
        cameraController.frameAnalyzer.zebraEnabled = s.zebraEnabled
        cameraController.frameAnalyzer.falseColorEnabled = s.falseColorEnabled
        cameraController.frameAnalyzer.focusPeakingEnabled = s.focusPeakingEnabled
    }

    private fun startStandbyAudioMeter() {
        val s = _uiState.value
        if (!s.permissions.microphoneGranted || s.isRecording || s.audioMuted) {
            audioMonitor.stop()
            _uiState.update { it.copy(vuLeft = 0f, vuRight = 0f) }
            return
        }
        audioMonitor.startStandbyMonitoring(
            scope = viewModelScope,
            stereo = s.audioChannelMode == AudioChannelMode.STEREO,
            gainDb = s.audioGainDb,
        ) { left, right ->
            _uiState.update { it.copy(vuLeft = left, vuRight = right) }
        }
    }

    fun toggleRecording() {
        if (_uiState.value.isRecording) {
            cameraController.stopRecording()
        } else {
            if (!_uiState.value.permissions.cameraGranted) {
                openPermissionsIntro()
                return
            }
            audioMonitor.stop()
            lastRecordedBytes = 0L
            lastStatsTimeMs = System.currentTimeMillis()
            val s = _uiState.value
            val ctx = getApplication<Application>()
            val hasFine = ContextCompat.checkSelfPermission(ctx, Manifest.permission.ACCESS_FINE_LOCATION) ==
                PackageManager.PERMISSION_GRANTED
            val hasCoarse = ContextCompat.checkSelfPermission(ctx, Manifest.permission.ACCESS_COARSE_LOCATION) ==
                PackageManager.PERMISSION_GRANTED
            val loc = if (s.gpsTaggingEnabled) locationHelper.getBestLastKnownLocation(hasFine, hasCoarse) else null

            cameraController.startRecording(
                enableAudio = s.permissions.microphoneGranted && !s.audioMuted,
                location = loc,
                modeTag = s.cameraMode.name,
            )
        }
    }

    private fun handleRecordingEvent(event: CineLogCameraController.RecordingCallbackEvent) {
        when (event) {
            is CineLogCameraController.RecordingCallbackEvent.Started -> {
                _uiState.update {
                    it.copy(
                        isRecording = true,
                        isPaused = false,
                        recordingElapsedMs = 0L,
                        recordedBytes = 0L,
                        currentBitrateMbps = 0f,
                    )
                }
            }
            is CineLogCameraController.RecordingCallbackEvent.Paused -> {
                _uiState.update { it.copy(isPaused = event.paused) }
            }
            is CineLogCameraController.RecordingCallbackEvent.Status -> {
                val now = System.currentTimeMillis()
                val dtSec = ((now - lastStatsTimeMs) / 1000f).coerceAtLeast(0.1f)
                val deltaBytes = (event.recordedBytes - lastRecordedBytes).coerceAtLeast(0L)
                val instantMbps = ((deltaBytes * 8f) / 1_000_000f) / dtSec
                lastRecordedBytes = event.recordedBytes
                lastStatsTimeMs = now

                val normalizedAmp = (event.audioAmplitude.toFloat()).coerceIn(0f, 1f)
                _uiState.update {
                    it.copy(
                        recordingElapsedMs = event.elapsedMs,
                        recordedBytes = event.recordedBytes,
                        currentBitrateMbps = if (instantMbps > 0.05f) instantMbps else it.currentBitrateMbps,
                        vuLeft = if (it.audioMuted) 0f else (normalizedAmp * 0.96f).coerceIn(0f, 1f),
                        vuRight = if (it.audioMuted) 0f else (normalizedAmp * 0.92f).coerceIn(0f, 1f),
                    )
                }
            }
            is CineLogCameraController.RecordingCallbackEvent.Finalized -> {
                val nextClip = _uiState.value.clipNumber + 1
                _uiState.update {
                    it.copy(
                        isRecording = false,
                        isPaused = false,
                        clipNumber = if (!event.hasError) nextClip else it.clipNumber,
                        userMessage = if (event.hasError) {
                            "Error de grabación: ${event.errorMessage}"
                        } else {
                            "Clip guardado en Movies/CineLog"
                        },
                    )
                }
                if (!event.hasError) {
                    viewModelScope.launch {
                        preferences.saveClipCounter(_uiState.value.reelNumber, nextClip)
                    }
                    refreshGallery()
                }
                startStandbyAudioMeter()
            }
        }
    }

    private fun startTimecodeTicker() {
        timecodeJob?.cancel()
        timecodeJob = viewModelScope.launch {
            while (isActive) {
                val s = _uiState.value
                val ms = if (s.timecodeMode == TimecodeMode.FREE_RUN) {
                    System.currentTimeMillis() - s.freeRunOffsetMs
                } else {
                    s.recordingElapsedMs
                }
                _uiState.update { it.copy(timecodeText = formatTimecode(ms, s.selectedFps)) }
                delay(42L)
            }
        }
    }

    fun jamResetTimecode() {
        _uiState.update {
            it.copy(
                freeRunOffsetMs = System.currentTimeMillis(),
                recordingElapsedMs = 0L,
                userMessage = "Timecode sincronizado a 00:00:00:00",
            )
        }
    }

    fun setCameraMode(mode: CameraMode) {
        val logActive = mode == CameraMode.LOG3
        val shouldRebind = (mode == CameraMode.HDR10 || _uiState.value.cameraMode == CameraMode.HDR10 ||
            mode == CameraMode.LOG3 || _uiState.value.cameraMode == CameraMode.LOG3)
        _uiState.update {
            it.copy(
                cameraMode = mode,
                recordInLog3 = logActive,
                isManualExposure = if (logActive) true else false,
            )
        }
        viewModelScope.launch { preferences.saveCameraMode(mode) }
        if (shouldRebind && !_uiState.value.isRecording) {
            rebindCameraIfReady()
        } else {
            applyCurrentCameraControls()
        }
    }

    fun toggleRecordInLog3(enabled: Boolean) {
        setCameraMode(if (enabled) CameraMode.LOG3 else CameraMode.AUTO)
    }

    fun flipCamera() {
        if (_uiState.value.isRecording) {
            showMessage("Detén la grabación antes de cambiar de lente")
            return
        }
        _uiState.update { it.copy(isFrontCamera = !it.isFrontCamera, torchEnabled = false) }
        rebindCameraIfReady()
    }

    fun setZoom(ratio: Float) {
        cameraController.setZoomRatio(ratio)
        _uiState.update { it.copy(zoomRatio = ratio) }
    }

    fun tapToFocus(factory: MeteringPointFactory, x: Float, y: Float) {
        cameraController.tapToFocus(factory, x, y)
        _uiState.update {
            it.copy(
                isManualFocus = false,
                focusReticle = FocusReticleState(x = x, y = y, timestampMs = System.currentTimeMillis()),
            )
        }
        viewModelScope.launch {
            delay(1800L)
            _uiState.update { current ->
                val curReticle = current.focusReticle
                if (curReticle != null && System.currentTimeMillis() - curReticle.timestampMs >= 1700L) {
                    current.copy(focusReticle = null)
                } else {
                    current
                }
            }
        }
    }

    fun toggleAeLock() {
        _uiState.update { it.copy(aeLocked = !it.aeLocked) }
        applyCurrentCameraControls()
    }

    fun toggleTorch() {
        val next = !_uiState.value.torchEnabled
        cameraController.toggleTorch(next)
        _uiState.update { it.copy(torchEnabled = next) }
    }

    fun toggleAudioMute() {
        val next = !_uiState.value.audioMuted
        _uiState.update { it.copy(audioMuted = next) }
        startStandbyAudioMeter()
    }

    fun setActiveManualControl(control: String?) {
        _uiState.update {
            it.copy(activeManualControl = if (it.activeManualControl == control) null else control)
        }
    }

    fun setIso(iso: Int) {
        val caps = _uiState.value.capabilities
        _uiState.update {
            it.copy(
                isManualExposure = true,
                isoValue = iso.coerceIn(caps.isoMin, caps.isoMax),
            )
        }
        applyCurrentCameraControls()
    }

    fun setShutterDenominator(denom: Int) {
        _uiState.update {
            it.copy(
                isManualExposure = true,
                shutterDenominator = denom.coerceIn(24, 4000),
            )
        }
        applyCurrentCameraControls()
    }

    fun setManualFocusMeters(meters: Float) {
        _uiState.update {
            it.copy(
                isManualFocus = true,
                manualFocusMeters = meters.coerceIn(0.15f, 10f),
            )
        }
        applyCurrentCameraControls()
    }

    fun setWbPreset(preset: WhiteBalancePreset) {
        _uiState.update { it.copy(wbPreset = preset) }
        applyCurrentCameraControls()
    }

    fun setResolution(option: VideoResolutionOption) {
        _uiState.update { it.copy(selectedResolution = option) }
        viewModelScope.launch { preferences.saveQuality(option.shortLabel) }
        rebindCameraIfReady()
    }

    fun setFps(fps: Int) {
        _uiState.update { it.copy(selectedFps = fps) }
        viewModelScope.launch { preferences.saveFps(fps) }
        rebindCameraIfReady()
    }

    fun setCodec(codec: VideoCodec) {
        _uiState.update { it.copy(selectedCodec = codec) }
        viewModelScope.launch { preferences.saveCodec(codec) }
    }

    fun setColorGamut(gamut: ColorGamut) {
        _uiState.update { it.copy(colorGamut = gamut) }
        viewModelScope.launch { preferences.saveColorGamut(gamut) }
    }

    fun setLutPreset(preset: LutPreset) {
        _uiState.update { it.copy(selectedLut = preset, enableLutMonitoring = preset != LutPreset.NONE) }
        viewModelScope.launch { preferences.saveLut(preset, preset != LutPreset.NONE) }
    }

    fun setLutMonitoringEnabled(enabled: Boolean) {
        _uiState.update { it.copy(enableLutMonitoring = enabled) }
        viewModelScope.launch { preferences.saveLut(_uiState.value.selectedLut, enabled) }
    }

    fun importCubeLut(uri: Uri) {
        viewModelScope.launch {
            val result = CubeLutParser.parseFromUri(getApplication(), uri)
            result.onSuccess { lutData ->
                _uiState.update {
                    it.copy(
                        customLut = lutData,
                        selectedLut = LutPreset.CUSTOM,
                        enableLutMonitoring = true,
                        userMessage = "LUT importado: ${lutData.title} (${lutData.size}³)",
                    )
                }
                preferences.saveLut(LutPreset.CUSTOM, true)
            }.onFailure { err ->
                showMessage("Error al importar LUT: ${err.localizedMessage}")
            }
        }
    }

    fun toggleGrid() {
        val next = !_uiState.value.showGrid
        _uiState.update { it.copy(showGrid = next) }
        persistGuides()
    }

    fun cycleAspectGuide() {
        val entries = AspectGuide.entries
        val next = entries[(_uiState.value.aspectGuide.ordinal + 1) % entries.size]
        _uiState.update { it.copy(aspectGuide = next) }
        persistGuides()
    }

    fun toggleHorizonLevel() {
        val next = !_uiState.value.showHorizonLevel
        _uiState.update { it.copy(showHorizonLevel = next) }
        persistGuides()
    }

    fun calibrateHorizon() {
        val currentRaw = _uiState.value.horizonRollDegrees + _uiState.value.horizonCalibrationOffset
        _uiState.update {
            it.copy(
                horizonCalibrationOffset = currentRaw,
                horizonRollDegrees = 0f,
                isLevelAligned = true,
                userMessage = "Nivel del horizonte calibrado a 0.0°",
            )
        }
        viewModelScope.launch { preferences.saveHorizonOffset(currentRaw) }
    }

    fun toggleScopes() {
        val next = !_uiState.value.showScopes
        _uiState.update { it.copy(showScopes = next) }
        syncAnalyzerFlags()
        persistGuides()
    }

    fun toggleFalseColor(enabled: Boolean) {
        _uiState.update {
            it.copy(
                falseColorEnabled = enabled,
                zebraEnabled = if (enabled) false else it.zebraEnabled,
            )
        }
        syncAnalyzerFlags()
    }

    fun toggleZebra(enabled: Boolean) {
        _uiState.update {
            it.copy(
                zebraEnabled = enabled,
                falseColorEnabled = if (enabled) false else it.falseColorEnabled,
            )
        }
        syncAnalyzerFlags()
    }

    fun toggleFocusPeaking(enabled: Boolean) {
        _uiState.update { it.copy(focusPeakingEnabled = enabled) }
        syncAnalyzerFlags()
    }

    fun toggleAnamorphic(enabled: Boolean) {
        _uiState.update { it.copy(anamorphicDesqueeze = enabled) }
        persistGuides()
    }

    fun setOrientationMode(mode: OrientationLockMode) {
        _uiState.update { it.copy(orientationLockMode = mode) }
        viewModelScope.launch { preferences.saveOrientationMode(mode) }
    }

    fun cycleOrientationMode() {
        val next = when (_uiState.value.orientationLockMode) {
            OrientationLockMode.FREE -> OrientationLockMode.LANDSCAPE
            OrientationLockMode.LANDSCAPE -> OrientationLockMode.PORTRAIT
            OrientationLockMode.PORTRAIT -> OrientationLockMode.FREE
        }
        setOrientationMode(next)
        showMessage("Orientación: ${next.label}")
    }

    fun setCompatibilityToggles(universal: Boolean, hwAccel: Boolean, lowPower: Boolean) {
        _uiState.update {
            it.copy(
                universalCompatibility = universal,
                hardwareAcceleration = hwAccel,
                lowPowerMode = lowPower,
            )
        }
        viewModelScope.launch { preferences.saveCompatibility(universal, hwAccel, lowPower) }
    }

    fun setUse10Bit(enabled: Boolean) {
        _uiState.update { it.copy(use10BitWhenAvailable = enabled) }
        viewModelScope.launch { preferences.saveUse10Bit(enabled) }
        rebindCameraIfReady()
    }

    fun setGpsTagging(enabled: Boolean) {
        _uiState.update { it.copy(gpsTaggingEnabled = enabled) }
        viewModelScope.launch { preferences.saveGpsTagging(enabled) }
    }

    fun setAudioSettings(channelMode: AudioChannelMode, gainDb: Int, monitor: Boolean) {
        _uiState.update {
            it.copy(
                audioChannelMode = channelMode,
                audioGainDb = gainDb.coerceIn(-6, 24),
                headphoneMonitorEnabled = monitor,
            )
        }
        viewModelScope.launch { preferences.saveAudio(channelMode, gainDb, monitor) }
        startStandbyAudioMeter()
    }

    fun setTimecodeMode(mode: TimecodeMode) {
        _uiState.update { it.copy(timecodeMode = mode) }
        viewModelScope.launch { preferences.saveTimecodeMode(mode) }
    }

    // Streaming actions
    fun selectStreamPlatform(platform: StreamPlatform) {
        _uiState.update {
            it.copy(
                streamPlatform = platform,
                streamServerUrl = platform.defaultUrl,
                streamState = StreamConnectionState.IDLE,
                streamStatusMessage = "",
            )
        }
        persistStreamConfig()
    }

    fun updateStreamServerUrl(url: String) {
        _uiState.update { it.copy(streamServerUrl = url, streamState = StreamConnectionState.IDLE) }
    }

    fun updateStreamKey(key: String) {
        _uiState.update { it.copy(streamKey = key) }
    }

    fun toggleShowStreamKey() {
        _uiState.update { it.copy(showStreamKey = !it.showStreamKey) }
    }

    fun updateStreamTitle(title: String) {
        _uiState.update { it.copy(streamTitle = title) }
    }

    fun setStreamQuality(quality: StreamQualityPreset) {
        _uiState.update { it.copy(streamQuality = quality) }
        persistStreamConfig()
    }

    fun toggleStreamLocalLog(enabled: Boolean) {
        _uiState.update { it.copy(recordLocalLogSimultaneously = enabled) }
        persistStreamConfig()
    }

    fun startOrTestStream() {
        persistStreamConfig()
        val s = _uiState.value
        _uiState.update {
            it.copy(
                streamState = StreamConnectionState.TESTING,
                streamStatusMessage = "Comprobando conexión con ${s.streamPlatform.displayName}...",
            )
        }
        viewModelScope.launch {
            when (val res = RtmpConnectionTester.testEndpoint(s.streamServerUrl)) {
                is RtmpProbeResult.Reachable -> {
                    _uiState.update {
                        it.copy(
                            streamState = StreamConnectionState.CONNECTED_LOCAL_RECORD,
                            streamLatencyMs = res.latencyMs,
                            streamStatusMessage = "Servidor ${res.host}:${res.port} listo (${res.latencyMs} ms). " +
                                if (it.recordLocalLogSimultaneously) "Grabando copia local en dispositivo." else "Listo para ingesta RTMP.",
                        )
                    }
                    if (s.recordLocalLogSimultaneously && !s.isRecording && s.permissions.cameraGranted) {
                        toggleRecording()
                    }
                }
                is RtmpProbeResult.Failed -> {
                    _uiState.update {
                        it.copy(
                            streamState = StreamConnectionState.ERROR,
                            streamLatencyMs = null,
                            streamStatusMessage = res.reason,
                        )
                    }
                }
            }
        }
    }

    fun stopStream() {
        if (_uiState.value.isRecording && _uiState.value.streamState == StreamConnectionState.CONNECTED_LOCAL_RECORD) {
            cameraController.stopRecording()
        }
        _uiState.update {
            it.copy(
                streamState = StreamConnectionState.IDLE,
                streamStatusMessage = "Emisión finalizada.",
                streamLatencyMs = null,
            )
        }
    }

    // Sheet & navigation visibility
    fun setShowImageSettingsSheet(show: Boolean, tab: SettingsTab? = null) {
        _uiState.update {
            it.copy(
                showImageSettingsSheet = show,
                activeSettingsTab = tab ?: it.activeSettingsTab,
                showStreamingSheet = false,
                showGallerySheet = false,
            )
        }
    }

    fun setActiveSettingsTab(tab: SettingsTab) {
        _uiState.update { it.copy(activeSettingsTab = tab) }
    }

    fun setShowStreamingSheet(show: Boolean) {
        _uiState.update {
            it.copy(
                showStreamingSheet = show,
                showImageSettingsSheet = false,
                showGallerySheet = false,
            )
        }
    }

    fun setShowGeneralSettings(show: Boolean) {
        _uiState.update {
            it.copy(
                showGeneralSettings = show,
                showImageSettingsSheet = false,
                showStreamingSheet = false,
                showGallerySheet = false,
            )
        }
        if (show) {
            refreshAudioDevices()
            refreshPermissions()
        }
    }

    fun setShowGallerySheet(show: Boolean) {
        _uiState.update {
            it.copy(
                showGallerySheet = show,
                showImageSettingsSheet = false,
                showStreamingSheet = false,
            )
        }
        if (show) refreshGallery()
    }

    fun showMessage(msg: String) {
        _uiState.update { it.copy(userMessage = msg) }
    }

    fun clearMessage() {
        _uiState.update { it.copy(userMessage = null) }
    }

    private fun persistGuides() {
        val s = _uiState.value
        viewModelScope.launch {
            preferences.saveGuides(
                grid = s.showGrid,
                aspect = s.aspectGuide,
                level = s.showHorizonLevel,
                scopes = s.showScopes,
                anamorphic = s.anamorphicDesqueeze,
            )
        }
    }

    private fun persistStreamConfig() {
        val s = _uiState.value
        viewModelScope.launch {
            preferences.saveStreamConfig(
                platform = s.streamPlatform,
                url = s.streamServerUrl,
                title = s.streamTitle,
                quality = s.streamQuality,
                localLog = s.recordLocalLogSimultaneously,
            )
        }
    }

    private fun formatTimecode(elapsedMs: Long, fps: Int): String {
        val safeFps = fps.coerceAtLeast(1)
        val totalSeconds = (elapsedMs / 1000L).coerceAtLeast(0L)
        val frames = (((elapsedMs % 1000L) * safeFps) / 1000L).toInt().coerceIn(0, safeFps - 1)
        val hours = (totalSeconds / 3600L) % 100L
        val minutes = (totalSeconds % 3600L) / 60L
        val seconds = totalSeconds % 60L
        return String.format(Locale.US, "%02d:%02d:%02d:%02d", hours, minutes, seconds, frames)
    }

    override fun onCleared() {
        super.onCleared()
        timecodeJob?.cancel()
        audioMonitor.stop()
        horizonSensor.stop()
        cameraController.release()
    }
}
