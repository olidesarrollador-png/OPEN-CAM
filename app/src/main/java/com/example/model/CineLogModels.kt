package com.example.model

import android.graphics.Bitmap
import android.net.Uri
import androidx.camera.core.DynamicRange
import androidx.camera.video.Quality
import androidx.compose.ui.graphics.ColorMatrix

enum class CameraMode(val badge: String, val stripLabel: String, val indicatorLabel: String) {
    AUTO("AUTO", "AUTOMÁTICO / ESTÁNDAR", "MODO: AUTOMÁTICO"),
    LOG3("LOG 3", "LOG 3 (BMD Gen 5)", "LOG 3 ACTIVADO"),
    HDR10("HLG 10", "HDR 10-BIT (HLG)", "HDR 10-BIT ACTIVADO"),
}

enum class VideoCodec(val label: String, val shortLabel: String) {
    H265_HEVC("H.265 / HEVC (Alta eficiencia)", "HEVC"),
    H264_AVC("H.264 / AVC (Compatibilidad)", "H.264"),
}

data class VideoResolutionOption(
    val quality: Quality,
    val label: String,
    val shortLabel: String,
    val width: Int,
    val height: Int,
) {
    companion object {
        val FALLBACK = VideoResolutionOption(
            quality = Quality.FHD,
            label = "1080p FHD (1920x1080)",
            shortLabel = "1080p",
            width = 1920,
            height = 1080,
        )
    }
}

enum class ColorGamut(val label: String, val shortLabel: String) {
    BMD_GEN5_REC2020("BMD Gen 5 / Rec.2020", "Rec.2020"),
    REC709_STANDARD("Rec.709 / Estándar", "Rec.709"),
    HLG_BT2020("HLG / BT.2020", "BT.2020"),
}

enum class LutPreset(val displayName: String, val description: String) {
    LOG3_TO_REC709("Log 3 to Rec.709 (CineLog Standard)", "Conversión limpia de contraste y color"),
    FILMIC_CONTRAST("Filmic Contrast v2", "Negros profundos y altas luces suaves"),
    VINTAGE_WARM("Vintage Cinema Warm", "Tonos cálidos analógicos de película"),
    TEAL_ORANGE("Teal & Orange Pro", "Separación cinematográfica fría/cálida"),
    NOIR_MONO("Monochrome Noir", "Alto contraste en blanco y negro"),
    CUSTOM("Custom LUT (.cube)", "Archivo .cube importado por el usuario"),
    NONE("Sin LUT (Imagen plana)", "Monitorización directa del sensor"),
}

data class CubeLutData(
    val title: String,
    val size: Int,
    val matrixValues: FloatArray,
    val fileName: String,
) {
    fun toComposeColorMatrix(): ColorMatrix = ColorMatrix(matrixValues)

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is CubeLutData) return false
        return title == other.title && size == other.size &&
            fileName == other.fileName && matrixValues.contentEquals(other.matrixValues)
    }

    override fun hashCode(): Int {
        var result = title.hashCode()
        result = 31 * result + size
        result = 31 * result + matrixValues.contentHashCode()
        result = 31 * result + fileName.hashCode()
        return result
    }
}

enum class WhiteBalancePreset(val label: String, val kelvin: Int, val tint: String) {
    AUTO("AUTO", 5400, "0"),
    DAYLIGHT("Luz día", 5600, "+2"),
    CLOUDY("Nublado", 6500, "+1"),
    SHADE("Sombra", 7500, "+2"),
    TUNGSTEN("Tungsteno", 3200, "-1"),
    FLUORESCENT("Fluorescente", 4000, "+4"),
}

enum class StreamPlatform(
    val displayName: String,
    val subtitle: String,
    val defaultUrl: String,
) {
    YOUTUBE("YouTube Live", "RTMPS Directo", "rtmps://a.rtmps.youtube.com/live2"),
    TWITCH("Twitch", "Ingesta RTMP", "rtmp://live.twitch.tv/app"),
    KICK("Kick", "Ingesta RTMPS", "rtmps://fa723fc1b171.global-contribute.live-video.net/app"),
    CUSTOM("RTMP Personalizado (Custom)", "Servidor SRT / RTMP", "rtmp://"),
}

enum class StreamQualityPreset(val label: String, val resolution: String, val fps: Int, val mbps: Int) {
    UHD_30("4K 30fps (18 Mbps) • Transcodificación H.265", "4K", 30, 18),
    FHD_60("1080p 60fps (8 Mbps) • Transcodificación H.264", "1080p60", 60, 8),
    FHD_30("1080p 30fps (6 Mbps) • Transcodificación H.264", "1080p30", 30, 6),
    HD_30("720p 30fps (4 Mbps) • Bajo ancho de banda", "720p30", 30, 4),
}

enum class OrientationLockMode(val label: String) {
    FREE("Automática (Libre)"),
    LANDSCAPE("Horizontal (16:9)"),
    PORTRAIT("Vertical (9:16)"),
}

enum class AspectGuide(val label: String, val ratio: Float) {
    NONE("Sin guías", 0f),
    RATIO_16_9("16:9", 16f / 9f),
    RATIO_2_39_1("2.39:1", 2.39f),
    RATIO_9_16("9:16", 9f / 16f),
}

enum class TimecodeMode(val label: String) {
    REC_RUN("Rec Run (Solo al grabar)"),
    FREE_RUN("Free Run (Continuo)"),
}

enum class AudioChannelMode(val label: String, val shortLabel: String) {
    STEREO("Estéreo (48kHz PCM)", "Estéreo"),
    MONO("Mono (48kHz Voz)", "Mono"),
}

enum class SettingsTab(val label: String) {
    SENSOR("Sensor"),
    CODEC("Codec"),
    COLOR("Color"),
    LUTS("LUTs"),
}

enum class StreamConnectionState {
    IDLE,
    TESTING,
    CONNECTED_LOCAL_RECORD,
    ERROR,
}

data class DeviceCameraCapabilities(
    val cameraId: String = "0",
    val hardwareLevelLabel: String = "FULL",
    val supportedResolutions: List<VideoResolutionOption> = listOf(VideoResolutionOption.FALLBACK),
    val supportedFps: List<Int> = listOf(24, 30),
    val supports10BitHdr: Boolean = false,
    val supportedDynamicRanges: List<DynamicRange> = listOf(DynamicRange.SDR),
    val isoMin: Int = 100,
    val isoMax: Int = 3200,
    val exposureTimeMinNs: Long = 1_000_000L, // 1/1000s
    val exposureTimeMaxNs: Long = 100_000_000L, // 1/10s
    val minFocusDistanceDiopters: Float = 0f,
    val supportsManualSensor: Boolean = false,
    val supportsContrastCurve: Boolean = false,
    val minZoomRatio: Float = 1f,
    val maxZoomRatio: Float = 4f,
    val hasTorch: Boolean = false,
    val lensFacingLabel: String = "Trasera",
    val availableLensCount: Int = 1,
    val sensorMegapixels: String = "—",
)

data class FrameAnalysisData(
    val luminanceBins: FloatArray = FloatArray(48),
    val redBins: FloatArray = FloatArray(48),
    val greenBins: FloatArray = FloatArray(48),
    val blueBins: FloatArray = FloatArray(48),
    val averageLuma: Float = 0.5f,
    val clippedHighlightPct: Int = 0,
    val overlayBitmap: Bitmap? = null,
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is FrameAnalysisData) return false
        return luminanceBins.contentEquals(other.luminanceBins) &&
            redBins.contentEquals(other.redBins) &&
            greenBins.contentEquals(other.greenBins) &&
            blueBins.contentEquals(other.blueBins) &&
            averageLuma == other.averageLuma &&
            clippedHighlightPct == other.clippedHighlightPct &&
            overlayBitmap == other.overlayBitmap
    }

    override fun hashCode(): Int {
        var result = luminanceBins.contentHashCode()
        result = 31 * result + redBins.contentHashCode()
        result = 31 * result + greenBins.contentHashCode()
        result = 31 * result + blueBins.contentHashCode()
        result = 31 * result + averageLuma.hashCode()
        result = 31 * result + clippedHighlightPct
        result = 31 * result + (overlayBitmap?.hashCode() ?: 0)
        return result
    }
}

data class RecordedClip(
    val id: Long,
    val uri: Uri,
    val displayName: String,
    val durationMs: Long,
    val sizeBytes: Long,
    val dateAddedSec: Long,
    val width: Int,
    val height: Int,
    val thumbnail: Bitmap? = null,
) {
    val resolutionLabel: String
        get() = when {
            maxOf(width, height) >= 3800 -> "4K"
            maxOf(width, height) >= 1900 -> "1080p"
            maxOf(width, height) >= 1200 -> "720p"
            width > 0 && height > 0 -> "${width}×${height}"
            else -> "HD"
        }
}

data class PermissionStatus(
    val cameraGranted: Boolean = false,
    val microphoneGranted: Boolean = false,
    val locationGranted: Boolean = false,
    val bluetoothGranted: Boolean = false,
    val galleryReady: Boolean = true, // Android Photo Picker & app MediaStore require zero broad permissions
) {
    val coreCameraReady: Boolean
        get() = cameraGranted
    val allRuntimeGranted: Boolean
        get() = cameraGranted && microphoneGranted && locationGranted && bluetoothGranted
}

data class AudioDeviceStatus(
    val activeInputName: String = "Micrófono interno",
    val isBluetoothConnected: Boolean = false,
    val isHeadsetMonitorConnected: Boolean = false,
)

data class FocusReticleState(
    val x: Float,
    val y: Float,
    val timestampMs: Long,
    val isLocked: Boolean = false,
)

data class CineLogUiState(
    val permissions: PermissionStatus = PermissionStatus(),
    val showPermissionsIntro: Boolean = true,
    val cameraMode: CameraMode = CameraMode.AUTO,
    val isFrontCamera: Boolean = false,
    val capabilities: DeviceCameraCapabilities = DeviceCameraCapabilities(),

    // Recording settings
    val selectedResolution: VideoResolutionOption = VideoResolutionOption.FALLBACK,
    val selectedFps: Int = 24,
    val selectedCodec: VideoCodec = VideoCodec.H265_HEVC,
    val colorGamut: ColorGamut = ColorGamut.BMD_GEN5_REC2020,
    val recordInLog3: Boolean = false,
    val enableLutMonitoring: Boolean = true,
    val selectedLut: LutPreset = LutPreset.LOG3_TO_REC709,
    val customLut: CubeLutData? = null,
    val use10BitWhenAvailable: Boolean = true,
    val universalCompatibility: Boolean = true,
    val hardwareAcceleration: Boolean = true,
    val lowPowerMode: Boolean = false,
    val orientationLockMode: OrientationLockMode = OrientationLockMode.FREE,
    val gpsTaggingEnabled: Boolean = true,

    // Manual camera parameters
    val isManualExposure: Boolean = false,
    val isoValue: Int = 400,
    val shutterDenominator: Int = 48, // e.g., 48 means 1/48s
    val manualFocusMeters: Float = 0.85f, // 0 = macro, 1 = infinity mapped
    val isManualFocus: Boolean = false,
    val wbPreset: WhiteBalancePreset = WhiteBalancePreset.AUTO,
    val aeLocked: Boolean = false,
    val zoomRatio: Float = 1.0f,
    val torchEnabled: Boolean = false,
    val activeManualControl: String? = null, // "FOCUS", "SHUTTER", "ISO", "WB"

    // Viewfinder monitoring tools
    val showGrid: Boolean = true,
    val aspectGuide: AspectGuide = AspectGuide.NONE,
    val showHorizonLevel: Boolean = false,
    val showScopes: Boolean = true,
    val falseColorEnabled: Boolean = false,
    val zebraEnabled: Boolean = false,
    val focusPeakingEnabled: Boolean = false,
    val anamorphicDesqueeze: Boolean = false,
    val horizonRollDegrees: Float = 0f,
    val horizonCalibrationOffset: Float = 0f,
    val isLevelAligned: Boolean = false,
    val focusReticle: FocusReticleState? = null,
    val frameAnalysis: FrameAnalysisData = FrameAnalysisData(),

    // Recording runtime state
    val isRecording: Boolean = false,
    val isPaused: Boolean = false,
    val recordingElapsedMs: Long = 0L,
    val recordedBytes: Long = 0L,
    val currentBitrateMbps: Float = 0f,
    val timecodeText: String = "00:00:00:00",
    val timecodeMode: TimecodeMode = TimecodeMode.REC_RUN,
    val freeRunOffsetMs: Long = 0L,
    val reelNumber: Int = 1,
    val clipNumber: Int = 1,

    // Audio
    val audioMuted: Boolean = false,
    val audioChannelMode: AudioChannelMode = AudioChannelMode.STEREO,
    val audioGainDb: Int = 6,
    val headphoneMonitorEnabled: Boolean = false,
    val vuLeft: Float = 0f,
    val vuRight: Float = 0f,
    val audioDeviceStatus: AudioDeviceStatus = AudioDeviceStatus(),

    // Streaming
    val streamPlatform: StreamPlatform = StreamPlatform.YOUTUBE,
    val streamServerUrl: String = StreamPlatform.YOUTUBE.defaultUrl,
    val streamKey: String = "",
    val streamTitle: String = "Rodaje en Directo - CineLog Mobile",
    val streamQuality: StreamQualityPreset = StreamQualityPreset.FHD_60,
    val recordLocalLogSimultaneously: Boolean = true,
    val streamState: StreamConnectionState = StreamConnectionState.IDLE,
    val streamStatusMessage: String = "",
    val streamLatencyMs: Long? = null,
    val showStreamKey: Boolean = false,

    // Location telemetry
    val lastLocationLabel: String? = null,

    // Gallery
    val recordedClips: List<RecordedClip> = emptyList(),
    val latestClipThumbnail: Bitmap? = null,

    // Overlays & navigation
    val showImageSettingsSheet: Boolean = false,
    val activeSettingsTab: SettingsTab = SettingsTab.COLOR,
    val showStreamingSheet: Boolean = false,
    val showGeneralSettings: Boolean = false,
    val showGallerySheet: Boolean = false,
    val userMessage: String? = null,
) {
    val activeFormatSummary: String
        get() {
            val res = selectedResolution.shortLabel
            val bitDepth = if (use10BitWhenAvailable && capabilities.supports10BitHdr) "10-bit" else "8-bit"
            val profile = when (cameraMode) {
                CameraMode.LOG3 -> "Log 3"
                CameraMode.HDR10 -> "HLG"
                CameraMode.AUTO -> "SDR"
            }
            return "$res ${selectedFps} fps • ${selectedCodec.shortLabel} • $bitDepth $profile"
        }
}
