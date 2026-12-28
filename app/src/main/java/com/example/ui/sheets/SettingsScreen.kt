package com.example.ui.sheets

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.BluetoothAudio
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.HighQuality
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.SettingsInputAntenna
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.AudioChannelMode
import com.example.model.CineLogUiState
import com.example.model.OrientationLockMode
import com.example.model.TimecodeMode
import com.example.model.VideoCodec
import com.example.model.VideoResolutionOption
import com.example.ui.components.SettingsCardGroup
import com.example.ui.components.SettingsSectionHeader
import com.example.ui.components.SettingsToggleRow
import com.example.ui.components.SettingsValueRow
import com.example.ui.theme.ElevatedControl
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.LabelGray
import com.example.ui.theme.LogAmber
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.StudioGreen
import com.example.ui.theme.TelemetryWhite

private enum class ActiveSettingsDialog {
    NONE, RESOLUTION, FPS, CODEC, ORIENTATION, AUDIO_CHANNELS, AUDIO_GAIN, TIMECODE, ABOUT
}

@Composable
fun SettingsScreen(
    state: CineLogUiState,
    onBack: () -> Unit,
    onUpdateCompatibility: (universal: Boolean, hwAccel: Boolean, lowPower: Boolean) -> Unit,
    onSelectOrientation: (OrientationLockMode) -> Unit,
    onSelectResolution: (VideoResolutionOption) -> Unit,
    onSelectFps: (Int) -> Unit,
    onSelectCodec: (VideoCodec) -> Unit,
    onToggle10Bit: (Boolean) -> Unit,
    onToggleGps: (Boolean) -> Unit,
    onUpdateAudio: (AudioChannelMode, Int, Boolean) -> Unit,
    onOpenStreaming: () -> Unit,
    onSelectTimecodeMode: (TimecodeMode) -> Unit,
    onJamResetTimecode: () -> Unit,
    onCalibrateHorizon: () -> Unit,
    onOpenPermissions: () -> Unit,
    onOpenGallery: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBack)
    var dialog by remember { mutableStateOf(ActiveSettingsDialog.NONE) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianVoid)
            .safeDrawingPadding(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Header Bar
        Row(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxWidth()
                .background(SlateSurface)
                .padding(horizontal = 4.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("settings_back_button")) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.cd_back),
                    tint = TelemetryWhite,
                )
            }
            Text(
                text = stringResource(R.string.settings_title),
                style = MaterialTheme.typography.titleSmall.copy(
                    letterSpacing = 1.0.sp,
                    fontWeight = FontWeight.Bold,
                ),
                color = TelemetryWhite,
                modifier = Modifier.weight(1f),
            )
        }
        HorizontalDivider(color = HairlineBorder, thickness = 0.75.dp)

        Column(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState()),
        ) {
            SettingsSectionHeader("DISPOSITIVO & COMPATIBILIDAD")
            SettingsCardGroup {
                SettingsToggleRow(
                    title = "Compatibilidad Universal: ${if (state.universalCompatibility) "ON" else "OFF"}",
                    subtitle = "CameraX API / Camera2Interop adaptativo",
                    checked = state.universalCompatibility,
                    onCheckedChange = {
                        onUpdateCompatibility(it, state.hardwareAcceleration, state.lowPowerMode)
                    },
                    icon = Icons.Default.Language,
                    iconTint = TelemetryWhite,
                )
                HorizontalDivider(color = HairlineBorder, thickness = 0.6.dp)
                SettingsToggleRow(
                    title = "Aceleración por Hardware (GPU)",
                    subtitle = "Procesamiento fluido de LUTs y histogramas",
                    checked = state.hardwareAcceleration,
                    onCheckedChange = {
                        onUpdateCompatibility(state.universalCompatibility, it, state.lowPowerMode)
                    },
                    icon = Icons.Default.Memory,
                    iconTint = LabelGray,
                )
                HorizontalDivider(color = HairlineBorder, thickness = 0.6.dp)
                SettingsToggleRow(
                    title = "Modo Bajo Consumo",
                    subtitle = "Reduce la frecuencia de análisis en reposo",
                    checked = state.lowPowerMode,
                    onCheckedChange = {
                        onUpdateCompatibility(state.universalCompatibility, state.hardwareAcceleration, it)
                    },
                    icon = Icons.Default.BatteryChargingFull,
                    iconTint = LabelGray,
                )
                HorizontalDivider(color = HairlineBorder, thickness = 0.6.dp)
                SettingsValueRow(
                    title = "Orientación de grabación",
                    value = state.orientationLockMode.label,
                    icon = Icons.Default.ScreenRotation,
                    valueColor = LogAmber,
                    onClick = { dialog = ActiveSettingsDialog.ORIENTATION },
                )
            }

            SettingsSectionHeader("FORMATO DE GRABACIÓN")
            SettingsCardGroup {
                SettingsValueRow(
                    title = "Códec",
                    value = state.selectedCodec.label,
                    icon = Icons.Default.Movie,
                    onClick = { dialog = ActiveSettingsDialog.CODEC },
                )
                HorizontalDivider(color = HairlineBorder, thickness = 0.6.dp)
                SettingsValueRow(
                    title = "Resolución",
                    value = state.selectedResolution.label,
                    icon = Icons.Default.HighQuality,
                    valueColor = LogAmber,
                    onClick = { dialog = ActiveSettingsDialog.RESOLUTION },
                )
                HorizontalDivider(color = HairlineBorder, thickness = 0.6.dp)
                SettingsValueRow(
                    title = "Fotogramas",
                    value = "${state.selectedFps}.00 fps (Disponibles: ${state.capabilities.supportedFps.joinToString(", ")})",
                    icon = Icons.Default.Speed,
                    onClick = { dialog = ActiveSettingsDialog.FPS },
                )
                HorizontalDivider(color = HairlineBorder, thickness = 0.6.dp)
                SettingsToggleRow(
                    title = "Muestreo 10-bit HLG / LOG",
                    subtitle = if (state.capabilities.supports10BitHdr) {
                        "Hardware compatible con 10-bit BT.2020"
                    } else {
                        "Usando 8-bit SDR según límites del sensor"
                    },
                    checked = state.use10BitWhenAvailable && state.capabilities.supports10BitHdr,
                    onCheckedChange = onToggle10Bit,
                    icon = Icons.Default.Tune,
                    iconTint = LogAmber,
                )
                HorizontalDivider(color = HairlineBorder, thickness = 0.6.dp)
                SettingsToggleRow(
                    title = "Etiquetado GPS en clips",
                    subtitle = state.lastLocationLabel?.let { "Última coord.: $it" }
                        ?: if (state.permissions.locationGranted) "Esperando señal GPS" else "Requiere permiso de ubicación",
                    checked = state.gpsTaggingEnabled,
                    onCheckedChange = onToggleGps,
                    icon = Icons.Default.LocationOn,
                    iconTint = if (state.permissions.locationGranted) StudioGreen else LogAmber,
                )
            }

            SettingsSectionHeader("AUDIO")
            SettingsCardGroup {
                SettingsValueRow(
                    title = "Canales",
                    value = state.audioChannelMode.label,
                    icon = Icons.Default.GraphicEq,
                    onClick = { dialog = ActiveSettingsDialog.AUDIO_CHANNELS },
                )
                HorizontalDivider(color = HairlineBorder, thickness = 0.6.dp)
                SettingsValueRow(
                    title = "Ganancia",
                    value = "Manual (${if (state.audioGainDb >= 0) "+" else ""}${state.audioGainDb} dB)",
                    icon = Icons.Default.Mic,
                    onClick = { dialog = ActiveSettingsDialog.AUDIO_GAIN },
                )
                HorizontalDivider(color = HairlineBorder, thickness = 0.6.dp)
                SettingsValueRow(
                    title = "Entrada activa",
                    value = state.audioDeviceStatus.activeInputName,
                    icon = Icons.Default.BluetoothAudio,
                    iconTint = if (state.audioDeviceStatus.isBluetoothConnected) StudioGreen else LabelGray,
                    onClick = onOpenPermissions,
                )
                HorizontalDivider(color = HairlineBorder, thickness = 0.6.dp)
                SettingsToggleRow(
                    title = "Monitor de Auriculares",
                    subtitle = if (state.audioDeviceStatus.isHeadsetMonitorConnected) {
                        "Auriculares detectados"
                    } else {
                        "Conecta auriculares cableados o Bluetooth"
                    },
                    checked = state.headphoneMonitorEnabled,
                    onCheckedChange = { onUpdateAudio(state.audioChannelMode, state.audioGainDb, it) },
                    icon = Icons.Default.Headphones,
                    iconTint = LabelGray,
                )
            }

            SettingsSectionHeader("TRANSMISIÓN & RED")
            SettingsCardGroup {
                SettingsValueRow(
                    title = "Plataformas: YouTube, Twitch, Kick, RTMP",
                    value = "Activa: ${state.streamPlatform.displayName}",
                    icon = Icons.Default.SettingsInputAntenna,
                    onClick = onOpenStreaming,
                )
                HorizontalDivider(color = HairlineBorder, thickness = 0.6.dp)
                SettingsValueRow(
                    title = "Galería y clips guardados",
                    value = "${state.recordedClips.size} clips en Movies/CineLog",
                    icon = Icons.Default.Cloud,
                    onClick = onOpenGallery,
                )
            }

            SettingsSectionHeader("SISTEMA")
            SettingsCardGroup {
                SettingsValueRow(
                    title = "Código de tiempo (Timecode JAM)",
                    value = "${state.timecodeMode.label} • ${state.timecodeText}",
                    icon = Icons.Default.Timer,
                    onClick = { dialog = ActiveSettingsDialog.TIMECODE },
                )
                HorizontalDivider(color = HairlineBorder, thickness = 0.6.dp)
                SettingsValueRow(
                    title = "Calibración de sensor (Horizonte)",
                    value = String.format("Offset actual: %.1f° — Tocar para poner a 0°", state.horizonCalibrationOffset),
                    icon = Icons.Default.Straighten,
                    onClick = onCalibrateHorizon,
                )
                HorizontalDivider(color = HairlineBorder, thickness = 0.6.dp)
                SettingsValueRow(
                    title = "Permisos de la aplicación",
                    value = buildString {
                        val grantedCount = listOf(
                            state.permissions.cameraGranted,
                            state.permissions.microphoneGranted,
                            state.permissions.locationGranted,
                            state.permissions.bluetoothGranted,
                            state.permissions.galleryReady,
                        ).count { it }
                        append("$grantedCount/5 activos (Cámara, Audio, GPS, BT, Galería)")
                    },
                    icon = Icons.Default.Security,
                    iconTint = if (state.permissions.allRuntimeGranted) StudioGreen else LogAmber,
                    onClick = onOpenPermissions,
                )
                HorizontalDivider(color = HairlineBorder, thickness = 0.6.dp)
                SettingsValueRow(
                    title = "Acerca de CineLog",
                    value = "v1.0 • Sensor ${state.capabilities.hardwareLevelLabel} (${state.capabilities.sensorMegapixels})",
                    icon = Icons.Default.Info,
                    onClick = { dialog = ActiveSettingsDialog.ABOUT },
                )
            }

            Spacer(modifier = Modifier.height(28.dp))
        }
    }

    // Picker dialogs
    when (dialog) {
        ActiveSettingsDialog.RESOLUTION -> SimpleChoiceDialog(
            title = "Resolución de vídeo",
            options = state.capabilities.supportedResolutions.map { it.label },
            selectedIndex = state.capabilities.supportedResolutions.indexOfFirst { it.quality == state.selectedResolution.quality },
            onSelect = { idx ->
                onSelectResolution(state.capabilities.supportedResolutions[idx])
                dialog = ActiveSettingsDialog.NONE
            },
            onDismiss = { dialog = ActiveSettingsDialog.NONE },
        )
        ActiveSettingsDialog.FPS -> SimpleChoiceDialog(
            title = "Fotogramas por segundo",
            options = state.capabilities.supportedFps.map { "$it.00 fps" },
            selectedIndex = state.capabilities.supportedFps.indexOf(state.selectedFps),
            onSelect = { idx ->
                onSelectFps(state.capabilities.supportedFps[idx])
                dialog = ActiveSettingsDialog.NONE
            },
            onDismiss = { dialog = ActiveSettingsDialog.NONE },
        )
        ActiveSettingsDialog.CODEC -> SimpleChoiceDialog(
            title = "Códec de grabación",
            options = VideoCodec.entries.map { it.label },
            selectedIndex = state.selectedCodec.ordinal,
            onSelect = { idx ->
                onSelectCodec(VideoCodec.entries[idx])
                dialog = ActiveSettingsDialog.NONE
            },
            onDismiss = { dialog = ActiveSettingsDialog.NONE },
        )
        ActiveSettingsDialog.ORIENTATION -> SimpleChoiceDialog(
            title = "Orientación de grabación",
            options = OrientationLockMode.entries.map { it.label },
            selectedIndex = state.orientationLockMode.ordinal,
            onSelect = { idx ->
                onSelectOrientation(OrientationLockMode.entries[idx])
                dialog = ActiveSettingsDialog.NONE
            },
            onDismiss = { dialog = ActiveSettingsDialog.NONE },
        )
        ActiveSettingsDialog.AUDIO_CHANNELS -> SimpleChoiceDialog(
            title = "Canales de audio",
            options = AudioChannelMode.entries.map { it.label },
            selectedIndex = state.audioChannelMode.ordinal,
            onSelect = { idx ->
                onUpdateAudio(AudioChannelMode.entries[idx], state.audioGainDb, state.headphoneMonitorEnabled)
                dialog = ActiveSettingsDialog.NONE
            },
            onDismiss = { dialog = ActiveSettingsDialog.NONE },
        )
        ActiveSettingsDialog.AUDIO_GAIN -> {
            AlertDialog(
                onDismissRequest = { dialog = ActiveSettingsDialog.NONE },
                containerColor = SlateSurface,
                title = { Text("Ganancia manual de micrófono", color = TelemetryWhite) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "${if (state.audioGainDb >= 0) "+" else ""}${state.audioGainDb} dB",
                            style = MaterialTheme.typography.titleLarge,
                            color = LogAmber,
                        )
                        Slider(
                            value = state.audioGainDb.toFloat(),
                            onValueChange = {
                                onUpdateAudio(state.audioChannelMode, it.toInt(), state.headphoneMonitorEnabled)
                            },
                            valueRange = -6f..24f,
                            colors = SliderDefaults.colors(
                                thumbColor = LogAmber,
                                activeTrackColor = LogAmber,
                            ),
                        )
                    }
                },
                confirmButton = {
                    TextButton(onClick = { dialog = ActiveSettingsDialog.NONE }) {
                        Text("Listo", color = LogAmber)
                    }
                },
            )
        }
        ActiveSettingsDialog.TIMECODE -> {
            AlertDialog(
                onDismissRequest = { dialog = ActiveSettingsDialog.NONE },
                containerColor = SlateSurface,
                title = { Text("Timecode JAM", color = TelemetryWhite) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        TimecodeMode.entries.forEach { mode ->
                            val selected = state.timecodeMode == mode
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (selected) LogAmber.copy(alpha = 0.18f) else ElevatedControl)
                                    .clickable {
                                        onSelectTimecodeMode(mode)
                                    }
                                    .padding(12.dp),
                            ) {
                                Text(mode.label, color = if (selected) LogAmber else TelemetryWhite)
                            }
                        }
                    }
                },
                dismissButton = {
                    TextButton(onClick = {
                        onJamResetTimecode()
                        dialog = ActiveSettingsDialog.NONE
                    }) {
                        Text("Reiniciar a 00:00", color = StudioGreen)
                    }
                },
                confirmButton = {
                    TextButton(onClick = { dialog = ActiveSettingsDialog.NONE }) {
                        Text("Cerrar", color = LogAmber)
                    }
                },
            )
        }
        ActiveSettingsDialog.ABOUT -> {
            val caps = state.capabilities
            AlertDialog(
                onDismissRequest = { dialog = ActiveSettingsDialog.NONE },
                containerColor = SlateSurface,
                title = { Text("Acerca de CineLog", color = TelemetryWhite) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("CineLog Camera v1.0", style = MaterialTheme.typography.titleMedium, color = LogAmber)
                        Text("Cámara ID: ${caps.cameraId} (${caps.lensFacingLabel})", color = TelemetryWhite)
                        Text("Cámaras detectadas: ${caps.availableLensCount}", color = LabelGray)
                        Text("Nivel Camera2: ${caps.hardwareLevelLabel}", color = LabelGray)
                        Text("Resolución sensor: ${caps.sensorMegapixels}", color = LabelGray)
                        Text("Rango ISO: ${caps.isoMin} – ${caps.isoMax}", color = LabelGray)
                        Text("HDR 10-bit: ${if (caps.supports10BitHdr) "Compatible" else "No soportado"}", color = LabelGray)
                        Text("Curva LOG ISP: ${if (caps.supportsContrastCurve) "Compatible" else "Simulación suave"}", color = LabelGray)
                    }
                },
                confirmButton = {
                    TextButton(onClick = { dialog = ActiveSettingsDialog.NONE }) {
                        Text("Cerrar", color = LogAmber)
                    }
                },
            )
        }
        ActiveSettingsDialog.NONE -> Unit
    }
}

@Composable
private fun SimpleChoiceDialog(
    title: String,
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SlateSurface,
        title = { Text(title, color = TelemetryWhite, style = MaterialTheme.typography.titleMedium) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                options.forEachIndexed { idx, label ->
                    val selected = idx == selectedIndex
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (selected) LogAmber.copy(alpha = 0.2f) else ElevatedControl)
                            .border(0.75.dp, if (selected) LogAmber else HairlineBorder, RoundedCornerShape(10.dp))
                            .clickable { onSelect(idx) }
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = label,
                            color = if (selected) LogAmber else TelemetryWhite,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar", color = LabelGray)
            }
        },
    )
}
