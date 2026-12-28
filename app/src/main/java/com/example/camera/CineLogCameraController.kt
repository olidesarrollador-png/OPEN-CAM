package com.example.camera

import android.annotation.SuppressLint
import android.content.ContentValues
import android.content.Context
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CaptureRequest
import android.hardware.camera2.params.TonemapCurve
import android.hardware.display.DisplayManager
import android.location.Location
import android.os.Build
import android.provider.MediaStore
import android.util.Range
import android.view.Display
import android.view.Surface
import androidx.annotation.OptIn
import androidx.camera.camera2.interop.Camera2CameraControl
import androidx.camera.camera2.interop.Camera2CameraInfo
import androidx.camera.camera2.interop.Camera2Interop
import androidx.camera.camera2.interop.CaptureRequestOptions
import androidx.camera.camera2.interop.ExperimentalCamera2Interop
import androidx.camera.core.Camera
import androidx.camera.core.CameraInfo
import androidx.camera.core.CameraSelector
import androidx.camera.core.DynamicRange
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.MeteringPointFactory
import androidx.camera.core.Preview
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.video.FallbackStrategy
import androidx.camera.video.MediaStoreOutputOptions
import androidx.camera.video.Quality
import androidx.camera.video.QualitySelector
import androidx.camera.video.Recorder
import androidx.camera.video.Recording
import androidx.camera.video.VideoCapture
import androidx.camera.video.VideoRecordEvent
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import com.example.model.CameraMode
import com.example.model.DeviceCameraCapabilities
import com.example.model.FrameAnalysisData
import com.example.model.VideoResolutionOption
import com.example.model.WhiteBalancePreset
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import kotlin.math.pow
import kotlin.math.roundToInt

class CineLogCameraController(
    private val context: Context,
    private val onCapabilitiesUpdated: (DeviceCameraCapabilities) -> Unit,
    private val onAnalysisUpdate: (FrameAnalysisData) -> Unit,
    private val onRecordingEvent: (RecordingCallbackEvent) -> Unit,
    private val onZoomRatioChanged: (Float) -> Unit,
    private val onError: (String) -> Unit,
) {
    sealed class RecordingCallbackEvent {
        data object Started : RecordingCallbackEvent()
        data class Status(val elapsedMs: Long, val recordedBytes: Long, val audioAmplitude: Double) : RecordingCallbackEvent()
        data class Finalized(val hasError: Boolean, val errorMessage: String?) : RecordingCallbackEvent()
        data class Paused(val paused: Boolean) : RecordingCallbackEvent()
    }

    private val analysisExecutor: ExecutorService = Executors.newSingleThreadExecutor()
    private val displayManager = context.getSystemService(DisplayManager::class.java)
    private var cameraProvider: ProcessCameraProvider? = null
    private var activeCamera: Camera? = null
    private var preview: Preview? = null
    private var videoCapture: VideoCapture<Recorder>? = null
    private var imageAnalysis: ImageAnalysis? = null
    private var activeRecording: Recording? = null
    private var lastSurfaceProvider: Preview.SurfaceProvider? = null
    private var lastLifecycleOwner: LifecycleOwner? = null
    private var lastCapabilities: DeviceCameraCapabilities = DeviceCameraCapabilities()

    val frameAnalyzer = FrameAnalyzer(onAnalysisUpdate)

    fun currentDisplayRotation(): Int {
        return displayManager?.getDisplay(Display.DEFAULT_DISPLAY)?.rotation ?: Surface.ROTATION_0
    }

    @OptIn(ExperimentalCamera2Interop::class)
    fun bindCamera(
        lifecycleOwner: LifecycleOwner,
        surfaceProvider: Preview.SurfaceProvider,
        isFrontCamera: Boolean,
        requestedQuality: Quality,
        requestedFps: Int,
        cameraMode: CameraMode,
        use10BitWhenAvailable: Boolean,
    ) {
        lastLifecycleOwner = lifecycleOwner
        lastSurfaceProvider = surfaceProvider
        frameAnalyzer.mirrorHorizontal = isFrontCamera

        val future = ProcessCameraProvider.getInstance(context)
        future.addListener({
            try {
                val provider = future.get()
                cameraProvider = provider

                val cameraSelector = if (isFrontCamera) {
                    if (provider.hasCamera(CameraSelector.DEFAULT_FRONT_CAMERA)) {
                        CameraSelector.DEFAULT_FRONT_CAMERA
                    } else {
                        CameraSelector.DEFAULT_BACK_CAMERA
                    }
                } else {
                    if (provider.hasCamera(CameraSelector.DEFAULT_BACK_CAMERA)) {
                        CameraSelector.DEFAULT_BACK_CAMERA
                    } else {
                        CameraSelector.DEFAULT_FRONT_CAMERA
                    }
                }

                val selectedCameraInfo = cameraSelector.filter(provider.availableCameraInfos).firstOrNull()
                if (selectedCameraInfo == null) {
                    onError("No se encontró una cámara disponible en este dispositivo.")
                    return@addListener
                }

                val capabilities = inspectCapabilities(selectedCameraInfo, isFrontCamera, provider.availableCameraInfos.size)
                lastCapabilities = capabilities
                onCapabilitiesUpdated(capabilities)

                val targetDynamicRange = resolveDynamicRange(capabilities, cameraMode, use10BitWhenAvailable)
                val targetQuality = if (capabilities.supportedResolutions.any { it.quality == requestedQuality }) {
                    requestedQuality
                } else {
                    capabilities.supportedResolutions.firstOrNull()?.quality ?: Quality.HD
                }

                val rotation = currentDisplayRotation()

                val previewBuilder = Preview.Builder()
                    .setTargetRotation(rotation)

                // Apply target FPS range to preview pipeline
                val bestFps = chooseClosestFpsRange(capabilities.supportedFps, requestedFps)
                Camera2Interop.Extender(previewBuilder).apply {
                    setCaptureRequestOption(CaptureRequest.CONTROL_AE_TARGET_FPS_RANGE, bestFps)
                }

                val builtPreview = previewBuilder.build().also {
                    it.setSurfaceProvider(surfaceProvider)
                }

                val qualitySelector = QualitySelector.from(
                    targetQuality,
                    FallbackStrategy.lowerQualityOrHigherThan(Quality.SD),
                )

                val recorder = Recorder.Builder()
                    .setQualitySelector(qualitySelector)
                    .build()

                val builtVideoCapture = VideoCapture.Builder(recorder)
                    .setTargetRotation(rotation)
                    .setDynamicRange(targetDynamicRange)
                    .build()

                val analysisSelector = ResolutionSelector.Builder()
                    .setResolutionStrategy(
                        ResolutionStrategy(
                            android.util.Size(640, 360),
                            ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER,
                        ),
                    )
                    .build()

                val builtAnalysis = ImageAnalysis.Builder()
                    .setTargetRotation(rotation)
                    .setResolutionSelector(analysisSelector)
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    .setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_YUV_420_888)
                    .build()
                    .also {
                        it.setAnalyzer(analysisExecutor, frameAnalyzer)
                    }

                provider.unbindAll()

                val camera = try {
                    provider.bindToLifecycle(
                        lifecycleOwner,
                        cameraSelector,
                        builtPreview,
                        builtVideoCapture,
                        builtAnalysis,
                    )
                } catch (_: Throwable) {
                    // Fallback gracefully on lower-tier hardware that can't bind Analysis + 10-bit simultaneously
                    val sdrVideo = VideoCapture.Builder(recorder)
                        .setTargetRotation(rotation)
                        .setDynamicRange(DynamicRange.SDR)
                        .build()
                    provider.unbindAll()
                    provider.bindToLifecycle(
                        lifecycleOwner,
                        cameraSelector,
                        builtPreview,
                        sdrVideo,
                    )
                }

                preview = builtPreview
                videoCapture = builtVideoCapture
                imageAnalysis = builtAnalysis
                activeCamera = camera

                camera.cameraInfo.zoomState.observe(lifecycleOwner) { zoomState ->
                    if (zoomState != null) {
                        onZoomRatioChanged(zoomState.zoomRatio)
                    }
                }
            } catch (e: Throwable) {
                onError("Error al inicializar la cámara: ${e.localizedMessage ?: "desconocido"}")
            }
        }, ContextCompat.getMainExecutor(context))
    }

    fun updateTargetRotation() {
        val rotation = currentDisplayRotation()
        preview?.targetRotation = rotation
        videoCapture?.targetRotation = rotation
        imageAnalysis?.targetRotation = rotation
    }

    @OptIn(ExperimentalCamera2Interop::class)
    fun applyCameraControls(
        cameraMode: CameraMode,
        isManualExposure: Boolean,
        isoValue: Int,
        shutterDenominator: Int,
        isManualFocus: Boolean,
        focusNormalized: Float,
        wbPreset: WhiteBalancePreset,
        aeLocked: Boolean,
        targetFps: Int,
    ) {
        val camera = activeCamera ?: return
        val control = Camera2CameraControl.from(camera.cameraControl)
        val caps = lastCapabilities

        val optionsBuilder = CaptureRequestOptions.Builder()

        // AE Lock
        optionsBuilder.setCaptureRequestOption(CaptureRequest.CONTROL_AE_LOCK, aeLocked)

        // FPS Range
        val fpsRange = chooseClosestFpsRange(caps.supportedFps, targetFps)
        optionsBuilder.setCaptureRequestOption(CaptureRequest.CONTROL_AE_TARGET_FPS_RANGE, fpsRange)

        // Manual Exposure (ISO + Shutter)
        if (isManualExposure && caps.supportsManualSensor) {
            val safeIso = isoValue.coerceIn(caps.isoMin, caps.isoMax)
            val requestedNs = (1_000_000_000L / shutterDenominator.coerceAtLeast(1))
            val safeExposureNs = requestedNs.coerceIn(caps.exposureTimeMinNs, caps.exposureTimeMaxNs)
            optionsBuilder.setCaptureRequestOption(CaptureRequest.CONTROL_AE_MODE, CaptureRequest.CONTROL_AE_MODE_OFF)
            optionsBuilder.setCaptureRequestOption(CaptureRequest.SENSOR_SENSITIVITY, safeIso)
            optionsBuilder.setCaptureRequestOption(CaptureRequest.SENSOR_EXPOSURE_TIME, safeExposureNs)
        } else {
            optionsBuilder.setCaptureRequestOption(CaptureRequest.CONTROL_AE_MODE, CaptureRequest.CONTROL_AE_MODE_ON)
        }

        // Manual Focus
        if (isManualFocus && caps.minFocusDistanceDiopters > 0f) {
            // Map 0.1m (close) .. 10m (infinity) inversely to diopters
            val meters = focusNormalized.coerceIn(0.15f, 10f)
            val diopters = (1f / meters).coerceIn(0f, caps.minFocusDistanceDiopters)
            optionsBuilder.setCaptureRequestOption(CaptureRequest.CONTROL_AF_MODE, CaptureRequest.CONTROL_AF_MODE_OFF)
            optionsBuilder.setCaptureRequestOption(CaptureRequest.LENS_FOCUS_DISTANCE, diopters)
        } else {
            optionsBuilder.setCaptureRequestOption(
                CaptureRequest.CONTROL_AF_MODE,
                CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_VIDEO,
            )
        }

        // White Balance
        val awbMode = when (wbPreset) {
            WhiteBalancePreset.AUTO -> CaptureRequest.CONTROL_AWB_MODE_AUTO
            WhiteBalancePreset.DAYLIGHT -> CaptureRequest.CONTROL_AWB_MODE_DAYLIGHT
            WhiteBalancePreset.CLOUDY -> CaptureRequest.CONTROL_AWB_MODE_CLOUDY_DAYLIGHT
            WhiteBalancePreset.SHADE -> CaptureRequest.CONTROL_AWB_MODE_SHADE
            WhiteBalancePreset.TUNGSTEN -> CaptureRequest.CONTROL_AWB_MODE_INCANDESCENT
            WhiteBalancePreset.FLUORESCENT -> CaptureRequest.CONTROL_AWB_MODE_FLUORESCENT
        }
        optionsBuilder.setCaptureRequestOption(CaptureRequest.CONTROL_AWB_MODE, awbMode)

        // Real LOG 3 Logarithmic Tonemap Curve when hardware supports contrast curve
        if (cameraMode == CameraMode.LOG3 && caps.supportsContrastCurve) {
            val curve = buildLog3TonemapCurve()
            optionsBuilder.setCaptureRequestOption(CaptureRequest.TONEMAP_MODE, CaptureRequest.TONEMAP_MODE_CONTRAST_CURVE)
            optionsBuilder.setCaptureRequestOption(CaptureRequest.TONEMAP_CURVE, curve)
            optionsBuilder.setCaptureRequestOption(CaptureRequest.EDGE_MODE, CaptureRequest.EDGE_MODE_OFF)
            optionsBuilder.setCaptureRequestOption(CaptureRequest.NOISE_REDUCTION_MODE, CaptureRequest.NOISE_REDUCTION_MODE_FAST)
        } else if (caps.supportsContrastCurve) {
            optionsBuilder.setCaptureRequestOption(CaptureRequest.TONEMAP_MODE, CaptureRequest.TONEMAP_MODE_FAST)
            optionsBuilder.setCaptureRequestOption(CaptureRequest.EDGE_MODE, CaptureRequest.EDGE_MODE_FAST)
        }

        runCatching {
            control.setCaptureRequestOptions(optionsBuilder.build())
        }
    }

    fun setZoomRatio(ratio: Float) {
        val camera = activeCamera ?: return
        val zoomState = camera.cameraInfo.zoomState.value
        val clamped = if (zoomState != null) {
            ratio.coerceIn(zoomState.minZoomRatio, zoomState.maxZoomRatio)
        } else {
            ratio.coerceIn(0.5f, 10f)
        }
        camera.cameraControl.setZoomRatio(clamped)
    }

    fun getCurrentZoomRatio(): Float {
        return activeCamera?.cameraInfo?.zoomState?.value?.zoomRatio ?: 1.0f
    }

    fun toggleTorch(enabled: Boolean) {
        val camera = activeCamera ?: return
        if (camera.cameraInfo.hasFlashUnit()) {
            camera.cameraControl.enableTorch(enabled)
        }
    }

    fun tapToFocus(factory: MeteringPointFactory, x: Float, y: Float) {
        val camera = activeCamera ?: return
        val point = factory.createPoint(x, y)
        val action = FocusMeteringAction.Builder(point, FocusMeteringAction.FLAG_AF or FocusMeteringAction.FLAG_AE)
            .setAutoCancelDuration(4, TimeUnit.SECONDS)
            .build()
        camera.cameraControl.startFocusAndMetering(action)
    }

    @SuppressLint("MissingPermission")
    fun startRecording(
        enableAudio: Boolean,
        location: Location?,
        modeTag: String,
    ) {
        val capture = videoCapture ?: run {
            onError("La cámara aún se está inicializando.")
            return
        }
        if (activeRecording != null) return

        val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val name = "CineLog_${modeTag}_$timestamp"

        val contentValues = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, name)
            put(MediaStore.MediaColumns.MIME_TYPE, "video/mp4")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Video.Media.RELATIVE_PATH, "Movies/CineLog")
            }
        }

        val outputOptions = MediaStoreOutputOptions.Builder(
            context.contentResolver,
            MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
        )
            .setContentValues(contentValues)
            .apply {
                if (location != null) {
                    setLocation(location)
                }
            }
            .build()

        var pending = capture.output.prepareRecording(context, outputOptions)
        if (enableAudio) {
            pending = pending.withAudioEnabled()
        }

        activeRecording = pending.start(ContextCompat.getMainExecutor(context)) { event ->
            when (event) {
                is VideoRecordEvent.Start -> onRecordingEvent(RecordingCallbackEvent.Started)
                is VideoRecordEvent.Pause -> onRecordingEvent(RecordingCallbackEvent.Paused(true))
                is VideoRecordEvent.Resume -> onRecordingEvent(RecordingCallbackEvent.Paused(false))
                is VideoRecordEvent.Status -> {
                    val elapsedMs = event.recordingStats.recordedDurationNanos / 1_000_000L
                    val bytes = event.recordingStats.numBytesRecorded
                    val amp = event.recordingStats.audioStats.audioAmplitude
                    onRecordingEvent(RecordingCallbackEvent.Status(elapsedMs, bytes, amp))
                }
                is VideoRecordEvent.Finalize -> {
                    activeRecording = null
                    val err = if (event.hasError()) event.cause?.localizedMessage ?: "Error código ${event.error}" else null
                    onRecordingEvent(RecordingCallbackEvent.Finalized(event.hasError(), err))
                }
            }
        }
    }

    fun stopRecording() {
        activeRecording?.stop()
        activeRecording = null
    }

    fun pauseRecording() {
        activeRecording?.pause()
    }

    fun resumeRecording() {
        activeRecording?.resume()
    }

    fun isRecording(): Boolean = activeRecording != null

    fun release() {
        runCatching { activeRecording?.stop() }
        activeRecording = null
        runCatching { cameraProvider?.unbindAll() }
        analysisExecutor.shutdown()
    }

    @OptIn(ExperimentalCamera2Interop::class)
    private fun inspectCapabilities(
        cameraInfo: CameraInfo,
        isFrontCamera: Boolean,
        totalCameras: Int,
    ): DeviceCameraCapabilities {
        val c2Info = Camera2CameraInfo.from(cameraInfo)
        val cameraId = c2Info.cameraId
        val videoCaps = Recorder.getVideoCapabilities(cameraInfo)

        val dynamicRanges = videoCaps.supportedDynamicRanges.toList().ifEmpty { listOf(DynamicRange.SDR) }
        val supports10Bit = dynamicRanges.any {
            it == DynamicRange.HLG_10_BIT || it == DynamicRange.HDR10_10_BIT || it == DynamicRange.HDR10_PLUS_10_BIT
        }

        val sdrQualities = videoCaps.getSupportedQualities(DynamicRange.SDR)
        val resolutionOptions = listOf(
            VideoResolutionOption(Quality.UHD, "4K UHD (3840x2160)", "4K", 3840, 2160),
            VideoResolutionOption(Quality.FHD, "1080p FHD (1920x1080)", "1080p", 1920, 1080),
            VideoResolutionOption(Quality.HD, "720p HD (1280x720)", "720p", 1280, 720),
            VideoResolutionOption(Quality.SD, "480p SD (720x480)", "480p", 720, 480),
        ).filter { sdrQualities.contains(it.quality) }
            .ifEmpty { listOf(VideoResolutionOption.FALLBACK) }

        val fpsRanges = c2Info.getCameraCharacteristic(CameraCharacteristics.CONTROL_AE_AVAILABLE_TARGET_FPS_RANGES)
        val supportedFps = buildSet {
            add(24)
            add(30)
            fpsRanges?.forEach { range ->
                if (range.upper >= 25 && range.lower <= 25) add(25)
                if (range.upper >= 60) add(60)
                if (range.upper >= 24 && range.lower <= 24) add(24)
                if (range.upper >= 30 && range.lower <= 30) add(30)
            }
        }.sorted()

        val isoRange = c2Info.getCameraCharacteristic(CameraCharacteristics.SENSOR_INFO_SENSITIVITY_RANGE)
        val exposureRange = c2Info.getCameraCharacteristic(CameraCharacteristics.SENSOR_INFO_EXPOSURE_TIME_RANGE)
        val minFocus = c2Info.getCameraCharacteristic(CameraCharacteristics.LENS_INFO_MINIMUM_FOCUS_DISTANCE) ?: 0f
        val hwLevel = c2Info.getCameraCharacteristic(CameraCharacteristics.INFO_SUPPORTED_HARDWARE_LEVEL)
        val hwLabel = when (hwLevel) {
            CameraCharacteristics.INFO_SUPPORTED_HARDWARE_LEVEL_3 -> "LEVEL 3"
            CameraCharacteristics.INFO_SUPPORTED_HARDWARE_LEVEL_FULL -> "FULL"
            CameraCharacteristics.INFO_SUPPORTED_HARDWARE_LEVEL_LIMITED -> "LIMITED"
            else -> "LEGACY"
        }

        val availCaps = c2Info.getCameraCharacteristic(CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES)
        val supportsManual = availCaps?.contains(CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES_MANUAL_SENSOR) == true

        val toneModes = c2Info.getCameraCharacteristic(CameraCharacteristics.TONEMAP_AVAILABLE_TONE_MAP_MODES)
        val supportsContrastCurve = toneModes?.contains(CaptureRequest.TONEMAP_MODE_CONTRAST_CURVE) == true

        val pixelArray = c2Info.getCameraCharacteristic(CameraCharacteristics.SENSOR_INFO_PIXEL_ARRAY_SIZE)
        val mpLabel = pixelArray?.let {
            val mp = (it.width.toLong() * it.height.toLong()) / 1_000_000.0
            "${((mp * 10).roundToInt() / 10.0)} MP"
        } ?: "—"

        val zoomState = cameraInfo.zoomState.value

        return DeviceCameraCapabilities(
            cameraId = cameraId,
            hardwareLevelLabel = hwLabel,
            supportedResolutions = resolutionOptions,
            supportedFps = supportedFps,
            supports10BitHdr = supports10Bit,
            supportedDynamicRanges = dynamicRanges,
            isoMin = isoRange?.lower ?: 100,
            isoMax = isoRange?.upper ?: 3200,
            exposureTimeMinNs = exposureRange?.lower ?: 1_000_000L,
            exposureTimeMaxNs = exposureRange?.upper ?: 100_000_000L,
            minFocusDistanceDiopters = minFocus,
            supportsManualSensor = supportsManual,
            supportsContrastCurve = supportsContrastCurve,
            minZoomRatio = zoomState?.minZoomRatio ?: 1.0f,
            maxZoomRatio = zoomState?.maxZoomRatio ?: 4.0f,
            hasTorch = cameraInfo.hasFlashUnit(),
            lensFacingLabel = if (isFrontCamera) "Frontal" else "Trasera",
            availableLensCount = totalCameras,
            sensorMegapixels = mpLabel,
        )
    }

    private fun resolveDynamicRange(
        capabilities: DeviceCameraCapabilities,
        cameraMode: CameraMode,
        use10Bit: Boolean,
    ): DynamicRange {
        if (!use10Bit || !capabilities.supports10BitHdr) return DynamicRange.SDR
        return when (cameraMode) {
            CameraMode.HDR10, CameraMode.LOG3 -> {
                capabilities.supportedDynamicRanges.firstOrNull { it == DynamicRange.HLG_10_BIT }
                    ?: capabilities.supportedDynamicRanges.firstOrNull { it == DynamicRange.HDR10_10_BIT }
                    ?: DynamicRange.SDR
            }
            CameraMode.AUTO -> DynamicRange.SDR
        }
    }

    private fun chooseClosestFpsRange(supportedFps: List<Int>, requestedFps: Int): Range<Int> {
        val chosen = supportedFps.minByOrNull { kotlin.math.abs(it - requestedFps) } ?: 30
        return Range(chosen, chosen)
    }

    /**
     * Generates a smooth cinematic logarithmic tone curve (lifted shadows, gentle highlight rolloff)
     * applied directly to the camera ISP pipeline when hardware supports TONEMAP_MODE_CONTRAST_CURVE.
     */
    private fun buildLog3TonemapCurve(): TonemapCurve {
        val points = 16
        val curve = FloatArray(points * 2)
        for (i in 0 until points) {
            val x = i.toFloat() / (points - 1)
            // Soft log-like curve preserving highlight & shadow latitude
            val y = (0.08f + 0.86f * x.pow(0.72f) * (1f - 0.06f * x * x)).coerceIn(0f, 1f)
            curve[i * 2] = x
            curve[i * 2 + 1] = y
        }
        return TonemapCurve(curve, curve, curve)
    }
}
