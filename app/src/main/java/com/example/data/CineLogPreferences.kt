package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.AspectGuide
import com.example.model.AudioChannelMode
import com.example.model.CameraMode
import com.example.model.ColorGamut
import com.example.model.LutPreset
import com.example.model.OrientationLockMode
import com.example.model.StreamPlatform
import com.example.model.StreamQualityPreset
import com.example.model.TimecodeMode
import com.example.model.VideoCodec
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.cineLogDataStore by preferencesDataStore(name = "cinelog_preferences")

data class PersistedSettings(
    val cameraMode: CameraMode = CameraMode.AUTO,
    val codec: VideoCodec = VideoCodec.H265_HEVC,
    val preferredQualityName: String = "UHD",
    val selectedFps: Int = 24,
    val colorGamut: ColorGamut = ColorGamut.BMD_GEN5_REC2020,
    val selectedLut: LutPreset = LutPreset.LOG3_TO_REC709,
    val enableLutMonitoring: Boolean = true,
    val use10Bit: Boolean = true,
    val universalCompatibility: Boolean = true,
    val hardwareAcceleration: Boolean = true,
    val lowPowerMode: Boolean = false,
    val orientationLockMode: OrientationLockMode = OrientationLockMode.FREE,
    val gpsTaggingEnabled: Boolean = true,
    val showGrid: Boolean = true,
    val aspectGuide: AspectGuide = AspectGuide.NONE,
    val showHorizonLevel: Boolean = false,
    val showScopes: Boolean = true,
    val anamorphicDesqueeze: Boolean = false,
    val horizonCalibrationOffset: Float = 0f,
    val audioChannelMode: AudioChannelMode = AudioChannelMode.STEREO,
    val audioGainDb: Int = 6,
    val headphoneMonitorEnabled: Boolean = false,
    val timecodeMode: TimecodeMode = TimecodeMode.REC_RUN,
    val reelNumber: Int = 1,
    val clipNumber: Int = 1,
    val streamPlatform: StreamPlatform = StreamPlatform.YOUTUBE,
    val streamServerUrl: String = StreamPlatform.YOUTUBE.defaultUrl,
    val streamTitle: String = "Rodaje en Directo - CineLog Mobile",
    val streamQuality: StreamQualityPreset = StreamQualityPreset.FHD_60,
    val recordLocalLogSimultaneously: Boolean = true,
    val permissionsIntroSeen: Boolean = false,
)

class CineLogPreferences(private val context: Context) {

    private object Keys {
        val CAMERA_MODE = stringPreferencesKey("camera_mode")
        val CODEC = stringPreferencesKey("codec")
        val QUALITY = stringPreferencesKey("preferred_quality")
        val FPS = intPreferencesKey("selected_fps")
        val COLOR_GAMUT = stringPreferencesKey("color_gamut")
        val LUT = stringPreferencesKey("selected_lut")
        val LUT_MONITOR = booleanPreferencesKey("lut_monitor")
        val USE_10BIT = booleanPreferencesKey("use_10bit")
        val UNIVERSAL_COMPAT = booleanPreferencesKey("universal_compat")
        val HW_ACCEL = booleanPreferencesKey("hw_accel")
        val LOW_POWER = booleanPreferencesKey("low_power")
        val ORIENTATION = stringPreferencesKey("orientation_mode")
        val GPS_TAGGING = booleanPreferencesKey("gps_tagging")
        val SHOW_GRID = booleanPreferencesKey("show_grid")
        val ASPECT_GUIDE = stringPreferencesKey("aspect_guide")
        val SHOW_LEVEL = booleanPreferencesKey("show_level")
        val SHOW_SCOPES = booleanPreferencesKey("show_scopes")
        val ANAMORPHIC = booleanPreferencesKey("anamorphic_133")
        val HORIZON_OFFSET = floatPreferencesKey("horizon_offset")
        val AUDIO_CHANNEL = stringPreferencesKey("audio_channel")
        val AUDIO_GAIN = intPreferencesKey("audio_gain_db")
        val HEADPHONE_MONITOR = booleanPreferencesKey("headphone_monitor")
        val TIMECODE_MODE = stringPreferencesKey("timecode_mode")
        val REEL_NUMBER = intPreferencesKey("reel_number")
        val CLIP_NUMBER = intPreferencesKey("clip_number")
        val STREAM_PLATFORM = stringPreferencesKey("stream_platform")
        val STREAM_URL = stringPreferencesKey("stream_url")
        val STREAM_TITLE = stringPreferencesKey("stream_title")
        val STREAM_QUALITY = stringPreferencesKey("stream_quality")
        val STREAM_LOCAL_LOG = booleanPreferencesKey("stream_local_log")
        val PERMISSIONS_SEEN = booleanPreferencesKey("permissions_intro_seen")
    }

    val settingsFlow: Flow<PersistedSettings> = context.cineLogDataStore.data.map { p ->
        PersistedSettings(
            cameraMode = enumOrDefault(p[Keys.CAMERA_MODE], CameraMode.AUTO),
            codec = enumOrDefault(p[Keys.CODEC], VideoCodec.H265_HEVC),
            preferredQualityName = p[Keys.QUALITY] ?: "UHD",
            selectedFps = p[Keys.FPS] ?: 24,
            colorGamut = enumOrDefault(p[Keys.COLOR_GAMUT], ColorGamut.BMD_GEN5_REC2020),
            selectedLut = enumOrDefault(p[Keys.LUT], LutPreset.LOG3_TO_REC709),
            enableLutMonitoring = p[Keys.LUT_MONITOR] ?: true,
            use10Bit = p[Keys.USE_10BIT] ?: true,
            universalCompatibility = p[Keys.UNIVERSAL_COMPAT] ?: true,
            hardwareAcceleration = p[Keys.HW_ACCEL] ?: true,
            lowPowerMode = p[Keys.LOW_POWER] ?: false,
            orientationLockMode = enumOrDefault(p[Keys.ORIENTATION], OrientationLockMode.FREE),
            gpsTaggingEnabled = p[Keys.GPS_TAGGING] ?: true,
            showGrid = p[Keys.SHOW_GRID] ?: true,
            aspectGuide = enumOrDefault(p[Keys.ASPECT_GUIDE], AspectGuide.NONE),
            showHorizonLevel = p[Keys.SHOW_LEVEL] ?: false,
            showScopes = p[Keys.SHOW_SCOPES] ?: true,
            anamorphicDesqueeze = p[Keys.ANAMORPHIC] ?: false,
            horizonCalibrationOffset = p[Keys.HORIZON_OFFSET] ?: 0f,
            audioChannelMode = enumOrDefault(p[Keys.AUDIO_CHANNEL], AudioChannelMode.STEREO),
            audioGainDb = p[Keys.AUDIO_GAIN] ?: 6,
            headphoneMonitorEnabled = p[Keys.HEADPHONE_MONITOR] ?: false,
            timecodeMode = enumOrDefault(p[Keys.TIMECODE_MODE], TimecodeMode.REC_RUN),
            reelNumber = p[Keys.REEL_NUMBER] ?: 1,
            clipNumber = p[Keys.CLIP_NUMBER] ?: 1,
            streamPlatform = enumOrDefault(p[Keys.STREAM_PLATFORM], StreamPlatform.YOUTUBE),
            streamServerUrl = p[Keys.STREAM_URL] ?: StreamPlatform.YOUTUBE.defaultUrl,
            streamTitle = p[Keys.STREAM_TITLE] ?: "Rodaje en Directo - CineLog Mobile",
            streamQuality = enumOrDefault(p[Keys.STREAM_QUALITY], StreamQualityPreset.FHD_60),
            recordLocalLogSimultaneously = p[Keys.STREAM_LOCAL_LOG] ?: true,
            permissionsIntroSeen = p[Keys.PERMISSIONS_SEEN] ?: false,
        )
    }

    suspend fun saveCameraMode(mode: CameraMode) {
        context.cineLogDataStore.edit { it[Keys.CAMERA_MODE] = mode.name }
    }

    suspend fun saveCodec(codec: VideoCodec) {
        context.cineLogDataStore.edit { it[Keys.CODEC] = codec.name }
    }

    suspend fun saveQuality(qualityName: String) {
        context.cineLogDataStore.edit { it[Keys.QUALITY] = qualityName }
    }

    suspend fun saveFps(fps: Int) {
        context.cineLogDataStore.edit { it[Keys.FPS] = fps }
    }

    suspend fun saveColorGamut(gamut: ColorGamut) {
        context.cineLogDataStore.edit { it[Keys.COLOR_GAMUT] = gamut.name }
    }

    suspend fun saveLut(lut: LutPreset, enabled: Boolean) {
        context.cineLogDataStore.edit {
            it[Keys.LUT] = lut.name
            it[Keys.LUT_MONITOR] = enabled
        }
    }

    suspend fun saveUse10Bit(use10Bit: Boolean) {
        context.cineLogDataStore.edit { it[Keys.USE_10BIT] = use10Bit }
    }

    suspend fun saveCompatibility(universal: Boolean, hwAccel: Boolean, lowPower: Boolean) {
        context.cineLogDataStore.edit {
            it[Keys.UNIVERSAL_COMPAT] = universal
            it[Keys.HW_ACCEL] = hwAccel
            it[Keys.LOW_POWER] = lowPower
        }
    }

    suspend fun saveOrientationMode(mode: OrientationLockMode) {
        context.cineLogDataStore.edit { it[Keys.ORIENTATION] = mode.name }
    }

    suspend fun saveGpsTagging(enabled: Boolean) {
        context.cineLogDataStore.edit { it[Keys.GPS_TAGGING] = enabled }
    }

    suspend fun saveGuides(
        grid: Boolean,
        aspect: AspectGuide,
        level: Boolean,
        scopes: Boolean,
        anamorphic: Boolean,
    ) {
        context.cineLogDataStore.edit {
            it[Keys.SHOW_GRID] = grid
            it[Keys.ASPECT_GUIDE] = aspect.name
            it[Keys.SHOW_LEVEL] = level
            it[Keys.SHOW_SCOPES] = scopes
            it[Keys.ANAMORPHIC] = anamorphic
        }
    }

    suspend fun saveHorizonOffset(offset: Float) {
        context.cineLogDataStore.edit { it[Keys.HORIZON_OFFSET] = offset }
    }

    suspend fun saveAudio(channelMode: AudioChannelMode, gainDb: Int, monitor: Boolean) {
        context.cineLogDataStore.edit {
            it[Keys.AUDIO_CHANNEL] = channelMode.name
            it[Keys.AUDIO_GAIN] = gainDb
            it[Keys.HEADPHONE_MONITOR] = monitor
        }
    }

    suspend fun saveTimecodeMode(mode: TimecodeMode) {
        context.cineLogDataStore.edit { it[Keys.TIMECODE_MODE] = mode.name }
    }

    suspend fun saveClipCounter(reel: Int, clip: Int) {
        context.cineLogDataStore.edit {
            it[Keys.REEL_NUMBER] = reel
            it[Keys.CLIP_NUMBER] = clip
        }
    }

    suspend fun saveStreamConfig(
        platform: StreamPlatform,
        url: String,
        title: String,
        quality: StreamQualityPreset,
        localLog: Boolean,
    ) {
        context.cineLogDataStore.edit {
            it[Keys.STREAM_PLATFORM] = platform.name
            it[Keys.STREAM_URL] = url
            it[Keys.STREAM_TITLE] = title
            it[Keys.STREAM_QUALITY] = quality.name
            it[Keys.STREAM_LOCAL_LOG] = localLog
        }
    }

    suspend fun markPermissionsIntroSeen() {
        context.cineLogDataStore.edit { it[Keys.PERMISSIONS_SEEN] = true }
    }

    private inline fun <reified T : Enum<T>> enumOrDefault(raw: String?, default: T): T {
        if (raw == null) return default
        return runCatching { enumValueOf<T>(raw) }.getOrDefault(default)
    }
}
