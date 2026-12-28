package com.example.ui.sheets

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ColorLens
import androidx.compose.material.icons.filled.CropFree
import androidx.compose.material.icons.filled.FilterCenterFocus
import androidx.compose.material.icons.filled.Gradient
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.CineLogUiState
import com.example.model.ColorGamut
import com.example.model.LutPreset
import com.example.model.SettingsTab
import com.example.model.VideoCodec
import com.example.model.VideoResolutionOption
import com.example.model.WhiteBalancePreset
import com.example.ui.components.SettingsCardGroup
import com.example.ui.components.SettingsToggleRow
import com.example.ui.components.SheetHeader
import com.example.ui.theme.ElevatedControl
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.HudGlassStrong
import com.example.ui.theme.LabelGray
import com.example.ui.theme.LogAmber
import com.example.ui.theme.LogAmberDark
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.StudioGreen
import com.example.ui.theme.TallyRedBright
import com.example.ui.theme.TelemetryWhite

@Composable
fun ImageSettingsSheet(
    state: CineLogUiState,
    onClose: () -> Unit,
    onSelectTab: (SettingsTab) -> Unit,
    onToggleLog3: (Boolean) -> Unit,
    onSelectColorGamut: (ColorGamut) -> Unit,
    onToggleLutMonitoring: (Boolean) -> Unit,
    onSelectLut: (LutPreset) -> Unit,
    onImportCubeLut: () -> Unit,
    onToggleFalseColor: (Boolean) -> Unit,
    onToggleZebra: (Boolean) -> Unit,
    onToggleFocusPeaking: (Boolean) -> Unit,
    onToggleAnamorphic: (Boolean) -> Unit,
    onSelectResolution: (VideoResolutionOption) -> Unit,
    onSelectFps: (Int) -> Unit,
    onSelectCodec: (VideoCodec) -> Unit,
    onToggle10Bit: (Boolean) -> Unit,
    onSelectWb: (WhiteBalancePreset) -> Unit,
    onChangeIso: (Int) -> Unit,
    onChangeShutter: (Int) -> Unit,
    onChangeFocus: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onClose)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClose),
        contentAlignment = Alignment.BottomCenter,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxWidth()
                .heightIn(max = 620.dp)
                .clip(RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp))
                .background(SlateSurface.copy(alpha = 0.96f))
                .border(0.75.dp, HairlineBorder, RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp))
                .clickable(enabled = false) {}
                .navigationBarsPadding(),
        ) {
            SheetHeader(
                title = "AJUSTES DE CÁMARA & LUTs",
                onClose = onClose,
            )

            // Tab Strip: Sensor | Codec | Color | LUTs
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                SettingsTab.entries.forEach { tab ->
                    val selected = state.activeSettingsTab == tab
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onSelectTab(tab) }
                            .padding(vertical = 10.dp)
                            .testTag("tab_${tab.name.lowercase()}"),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            ),
                            color = if (selected) TelemetryWhite else LabelGray,
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.7f)
                                .height(2.5.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(if (selected) LogAmber else Color.Transparent),
                        )
                    }
                }
            }
            HorizontalDivider(color = HairlineBorder, thickness = 0.75.dp)

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                when (state.activeSettingsTab) {
                    SettingsTab.COLOR -> ColorTabContent(
                        state = state,
                        onToggleLog3 = onToggleLog3,
                        onSelectColorGamut = onSelectColorGamut,
                        onToggleLutMonitoring = onToggleLutMonitoring,
                        onSelectLut = onSelectLut,
                        onImportCubeLut = onImportCubeLut,
                        onToggleFalseColor = onToggleFalseColor,
                        onToggleZebra = onToggleZebra,
                        onToggleFocusPeaking = onToggleFocusPeaking,
                        onToggleAnamorphic = onToggleAnamorphic,
                    )
                    SettingsTab.LUTS -> LutTabContent(
                        state = state,
                        onToggleLutMonitoring = onToggleLutMonitoring,
                        onSelectLut = onSelectLut,
                        onImportCubeLut = onImportCubeLut,
                        onToggleFalseColor = onToggleFalseColor,
                        onToggleZebra = onToggleZebra,
                        onToggleFocusPeaking = onToggleFocusPeaking,
                        onToggleAnamorphic = onToggleAnamorphic,
                    )
                    SettingsTab.SENSOR -> SensorTabContent(
                        state = state,
                        onSelectWb = onSelectWb,
                        onChangeIso = onChangeIso,
                        onChangeShutter = onChangeShutter,
                        onChangeFocus = onChangeFocus,
                    )
                    SettingsTab.CODEC -> CodecTabContent(
                        state = state,
                        onSelectResolution = onSelectResolution,
                        onSelectFps = onSelectFps,
                        onSelectCodec = onSelectCodec,
                        onToggle10Bit = onToggle10Bit,
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
            }
        }
    }
}

@Composable
private fun ColorTabContent(
    state: CineLogUiState,
    onToggleLog3: (Boolean) -> Unit,
    onSelectColorGamut: (ColorGamut) -> Unit,
    onToggleLutMonitoring: (Boolean) -> Unit,
    onSelectLut: (LutPreset) -> Unit,
    onImportCubeLut: () -> Unit,
    onToggleFalseColor: (Boolean) -> Unit,
    onToggleZebra: (Boolean) -> Unit,
    onToggleFocusPeaking: (Boolean) -> Unit,
    onToggleAnamorphic: (Boolean) -> Unit,
) {
    SectionMiniLabel("COLOR & LOG")
    SettingsCardGroup {
        SettingsToggleRow(
            title = "Grabar en LOG 3",
            subtitle = if (state.capabilities.supportsContrastCurve) {
                "Curva logarítmica nativa en sensor ISP"
            } else {
                "Perfil plano optimizado para etalonaje"
            },
            checked = state.recordInLog3,
            onCheckedChange = onToggleLog3,
            icon = Icons.Default.Palette,
            iconTint = LogAmber,
            modifier = Modifier.testTag("toggle_record_log3"),
        )
        HorizontalDivider(color = HairlineBorder, thickness = 0.75.dp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Default.ColorLens, contentDescription = null, tint = Color(0xFFB388FF), modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text("Gama de color", style = MaterialTheme.typography.bodyMedium, color = TelemetryWhite)
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ColorGamut.entries.forEach { gamut ->
                        val selected = state.colorGamut == gamut
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (selected) LogAmber.copy(alpha = 0.22f) else HudGlassStrong)
                                .border(0.75.dp, if (selected) LogAmber else HairlineBorder, RoundedCornerShape(6.dp))
                                .clickable { onSelectColorGamut(gamut) }
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                        ) {
                            Text(
                                text = gamut.shortLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) LogAmber else LabelGray,
                            )
                        }
                    }
                }
            }
        }
        HorizontalDivider(color = HairlineBorder, thickness = 0.75.dp)
        SettingsToggleRow(
            title = "Monitorización LUT en pantalla (LUT 3D)",
            subtitle = "Solo afecta a la vista previa, no quema el clip",
            checked = state.enableLutMonitoring,
            onCheckedChange = onToggleLutMonitoring,
            icon = Icons.Default.Gradient,
            iconTint = StudioGreen,
        )
    }

    LutListSection(
        state = state,
        onSelectLut = onSelectLut,
        onImportCubeLut = onImportCubeLut,
    )

    MonitoringOverlaysSection(
        state = state,
        onToggleFalseColor = onToggleFalseColor,
        onToggleZebra = onToggleZebra,
        onToggleFocusPeaking = onToggleFocusPeaking,
        onToggleAnamorphic = onToggleAnamorphic,
    )
}

@Composable
private fun LutTabContent(
    state: CineLogUiState,
    onToggleLutMonitoring: (Boolean) -> Unit,
    onSelectLut: (LutPreset) -> Unit,
    onImportCubeLut: () -> Unit,
    onToggleFalseColor: (Boolean) -> Unit,
    onToggleZebra: (Boolean) -> Unit,
    onToggleFocusPeaking: (Boolean) -> Unit,
    onToggleAnamorphic: (Boolean) -> Unit,
) {
    SettingsCardGroup {
        SettingsToggleRow(
            title = "Aplicar LUT en monitor",
            subtitle = state.customLut?.let { "Cargado: ${it.fileName} (${it.size}³)" } ?: "Previsualización en tiempo real",
            checked = state.enableLutMonitoring,
            onCheckedChange = onToggleLutMonitoring,
            icon = Icons.Default.Gradient,
            iconTint = StudioGreen,
        )
    }
    LutListSection(state = state, onSelectLut = onSelectLut, onImportCubeLut = onImportCubeLut)
    MonitoringOverlaysSection(
        state = state,
        onToggleFalseColor = onToggleFalseColor,
        onToggleZebra = onToggleZebra,
        onToggleFocusPeaking = onToggleFocusPeaking,
        onToggleAnamorphic = onToggleAnamorphic,
    )
}

@Composable
private fun LutListSection(
    state: CineLogUiState,
    onSelectLut: (LutPreset) -> Unit,
    onImportCubeLut: () -> Unit,
) {
    SectionMiniLabel("LUTs")
    SettingsCardGroup {
        LutPreset.entries.forEachIndexed { idx, preset ->
            val selected = state.selectedLut == preset
            val label = if (preset == LutPreset.CUSTOM && state.customLut != null) {
                "${state.customLut.title} (${state.customLut.size}³)"
            } else {
                preset.displayName
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onSelectLut(preset) }
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (selected) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = "Seleccionado",
                        tint = LogAmber,
                        modifier = Modifier.size(18.dp),
                    )
                } else {
                    Spacer(modifier = Modifier.size(18.dp))
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                        ),
                        color = if (selected) TelemetryWhite else LabelGray,
                    )
                    Text(
                        text = preset.description,
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                        color = LabelGray.copy(alpha = 0.8f),
                    )
                }
            }
            if (idx < LutPreset.entries.lastIndex) {
                HorizontalDivider(color = HairlineBorder, thickness = 0.6.dp)
            }
        }
        HorizontalDivider(color = HairlineBorder, thickness = 0.75.dp)
        Box(modifier = Modifier.padding(12.dp)) {
            Button(
                onClick = onImportCubeLut,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("import_cube_lut_button"),
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF2B303C),
                    contentColor = TelemetryWhite,
                ),
            ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Importar LUT (.cube)",
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }
    }
}

@Composable
private fun MonitoringOverlaysSection(
    state: CineLogUiState,
    onToggleFalseColor: (Boolean) -> Unit,
    onToggleZebra: (Boolean) -> Unit,
    onToggleFocusPeaking: (Boolean) -> Unit,
    onToggleAnamorphic: (Boolean) -> Unit,
) {
    SectionMiniLabel("HERRAMIENTAS DE MONITORIZACIÓN")
    SettingsCardGroup {
        SettingsToggleRow(
            title = "Falso Color (IRE)",
            subtitle = "Mapa térmico de exposición en tiempo real",
            checked = state.falseColorEnabled,
            onCheckedChange = onToggleFalseColor,
            icon = Icons.Default.Palette,
            iconTint = Color(0xFFFF6B6B),
            modifier = Modifier.testTag("toggle_false_color"),
        )
        HorizontalDivider(color = HairlineBorder, thickness = 0.6.dp)
        SettingsToggleRow(
            title = "Zebra (85%)",
            subtitle = "Franjas diagonales en altas luces",
            checked = state.zebraEnabled,
            onCheckedChange = onToggleZebra,
            icon = Icons.Default.Tune,
            iconTint = TelemetryWhite,
            modifier = Modifier.testTag("toggle_zebra"),
        )
        HorizontalDivider(color = HairlineBorder, thickness = 0.6.dp)
        SettingsToggleRow(
            title = "Focus Peaking (Rojo/Alto)",
            subtitle = "Resalta bordes enfocados en rojo",
            checked = state.focusPeakingEnabled,
            onCheckedChange = onToggleFocusPeaking,
            icon = Icons.Default.FilterCenterFocus,
            iconTint = TallyRedBright,
            modifier = Modifier.testTag("toggle_focus_peaking"),
        )
        HorizontalDivider(color = HairlineBorder, thickness = 0.6.dp)
        SettingsToggleRow(
            title = "Anamórfico: 1.33x Desqueeze",
            subtitle = "Corrige proporción panorámica en monitor",
            checked = state.anamorphicDesqueeze,
            onCheckedChange = onToggleAnamorphic,
            icon = Icons.Default.CropFree,
            iconTint = LogAmber,
            modifier = Modifier.testTag("toggle_anamorphic"),
        )
    }
}

@Composable
private fun SensorTabContent(
    state: CineLogUiState,
    onSelectWb: (WhiteBalancePreset) -> Unit,
    onChangeIso: (Int) -> Unit,
    onChangeShutter: (Int) -> Unit,
    onChangeFocus: (Float) -> Unit,
) {
    val caps = state.capabilities
    SectionMiniLabel("EXPOSICIÓN & ENFOQUE MANUAL")
    SettingsCardGroup {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SliderControlRow(
                label = "ISO",
                valueText = if (state.isManualExposure) "${state.isoValue}" else "AUTO",
                value = state.isoValue.toFloat(),
                range = caps.isoMin.toFloat()..caps.isoMax.toFloat().coerceAtLeast(caps.isoMin + 100f),
                onValueChange = { onChangeIso(it.toInt()) },
            )
            val shutters = listOf(24, 25, 30, 48, 50, 60, 100, 120, 240, 500, 1000)
            val currentIdx = shutters.indexOfFirst { it >= state.shutterDenominator }.takeIf { it >= 0 } ?: 3
            SliderControlRow(
                label = "SHUTTER",
                valueText = if (state.isManualExposure) "1/${state.shutterDenominator}" else "AUTO",
                value = currentIdx.toFloat(),
                range = 0f..(shutters.lastIndex.toFloat()),
                steps = shutters.size - 2,
                onValueChange = { idx ->
                    onChangeShutter(shutters[idx.toInt().coerceIn(0, shutters.lastIndex)])
                },
            )
            SliderControlRow(
                label = "FOCUS",
                valueText = if (state.isManualFocus) String.format("%.2fm", state.manualFocusMeters) else "AF-C",
                value = state.manualFocusMeters,
                range = 0.2f..6.0f,
                onValueChange = onChangeFocus,
            )
        }
    }

    SectionMiniLabel("BALANCE DE BLANCOS (WB)")
    SettingsCardGroup {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                WhiteBalancePreset.entries.take(3).forEach { preset ->
                    WbChip(preset, state.wbPreset == preset, { onSelectWb(preset) }, Modifier.weight(1f))
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                WhiteBalancePreset.entries.drop(3).forEach { preset ->
                    WbChip(preset, state.wbPreset == preset, { onSelectWb(preset) }, Modifier.weight(1f))
                }
            }
        }
    }

    SectionMiniLabel("SENSOR DETECTADO")
    SettingsCardGroup {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = "Cámara ${caps.cameraId} (${caps.lensFacingLabel}) • Nivel ${caps.hardwareLevelLabel}",
                style = MaterialTheme.typography.bodyMedium,
                color = TelemetryWhite,
            )
            Text(
                text = "ISO ${caps.isoMin}–${caps.isoMax} • ${caps.sensorMegapixels} • 10-bit HDR: ${if (caps.supports10BitHdr) "Sí" else "No"}",
                style = MaterialTheme.typography.bodySmall,
                color = LabelGray,
            )
        }
    }
}

@Composable
private fun WbChip(
    preset: WhiteBalancePreset,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(if (selected) LogAmber.copy(alpha = 0.22f) else HudGlassStrong)
            .border(0.75.dp, if (selected) LogAmber else HairlineBorder, RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            imageVector = Icons.Default.WbSunny,
            contentDescription = null,
            tint = if (selected) LogAmber else LabelGray,
            modifier = Modifier.size(16.dp),
        )
        Text(preset.label, style = MaterialTheme.typography.labelSmall, color = if (selected) LogAmber else TelemetryWhite)
        Text("${preset.kelvin}K", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = LabelGray)
    }
}

@Composable
private fun CodecTabContent(
    state: CineLogUiState,
    onSelectResolution: (VideoResolutionOption) -> Unit,
    onSelectFps: (Int) -> Unit,
    onSelectCodec: (VideoCodec) -> Unit,
    onToggle10Bit: (Boolean) -> Unit,
) {
    SectionMiniLabel("RESOLUCIÓN SOPORTADA POR TU MÓVIL")
    SettingsCardGroup {
        state.capabilities.supportedResolutions.forEachIndexed { idx, res ->
            val selected = state.selectedResolution.quality == res.quality
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onSelectResolution(res) }
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = null,
                    tint = if (selected) LogAmber else Color.Transparent,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = res.label,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                    ),
                    color = if (selected) TelemetryWhite else LabelGray,
                )
            }
            if (idx < state.capabilities.supportedResolutions.lastIndex) {
                HorizontalDivider(color = HairlineBorder, thickness = 0.6.dp)
            }
        }
    }

    SectionMiniLabel("FOTOGRAMAS POR SEGUNDO (FPS)")
    SettingsCardGroup {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            state.capabilities.supportedFps.forEach { fps ->
                val selected = state.selectedFps == fps
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (selected) LogAmber else HudGlassStrong)
                        .border(0.75.dp, if (selected) LogAmber else HairlineBorder, RoundedCornerShape(10.dp))
                        .clickable { onSelectFps(fps) },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "$fps fps",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (selected) LogAmberDark else TelemetryWhite,
                    )
                }
            }
        }
    }

    SectionMiniLabel("CÓDEC Y PROFUNDIDAD DE COLOR")
    SettingsCardGroup {
        VideoCodec.entries.forEach { codec ->
            val selected = state.selectedCodec == codec
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onSelectCodec(codec) }
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = null,
                    tint = if (selected) LogAmber else Color.Transparent,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = codec.label,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (selected) TelemetryWhite else LabelGray,
                )
            }
            HorizontalDivider(color = HairlineBorder, thickness = 0.6.dp)
        }
        SettingsToggleRow(
            title = "Captura 10-bit HLG / HDR",
            subtitle = if (state.capabilities.supports10BitHdr) {
                "Soportado por el hardware de tu dispositivo"
            } else {
                "Tu sensor usa 8-bit SDR en este modo"
            },
            checked = state.use10BitWhenAvailable && state.capabilities.supports10BitHdr,
            onCheckedChange = onToggle10Bit,
        )
    }
}

@Composable
private fun SliderControlRow(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    steps: Int = 0,
    onValueChange: (Float) -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = LabelGray)
            Text(valueText, style = MaterialTheme.typography.labelMedium, color = LogAmber)
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onValueChange,
            valueRange = range,
            steps = steps,
            colors = SliderDefaults.colors(
                thumbColor = LogAmber,
                activeTrackColor = LogAmber,
                inactiveTrackColor = Color(0xFF2D3240),
            ),
        )
    }
}

@Composable
private fun SectionMiniLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium.copy(
            fontSize = 10.sp,
            letterSpacing = 1.0.sp,
        ),
        color = LabelGray,
        modifier = Modifier.padding(horizontal = 18.dp),
    )
}
