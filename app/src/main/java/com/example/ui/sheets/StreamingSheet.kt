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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SettingsInputAntenna
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.CineLogUiState
import com.example.model.StreamConnectionState
import com.example.model.StreamPlatform
import com.example.model.StreamQualityPreset
import com.example.ui.components.CineSwitch
import com.example.ui.components.SheetHeader
import com.example.ui.theme.ElevatedControl
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.KickGreen
import com.example.ui.theme.LabelGray
import com.example.ui.theme.LogAmber
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.StreamBlue
import com.example.ui.theme.StudioGreen
import com.example.ui.theme.TallyRed
import com.example.ui.theme.TallyRedBright
import com.example.ui.theme.TelemetryWhite
import com.example.ui.theme.TwitchPurple
import com.example.ui.theme.YouTubeRed

@Composable
fun StreamingSheet(
    state: CineLogUiState,
    onClose: () -> Unit,
    onSelectPlatform: (StreamPlatform) -> Unit,
    onUpdateServerUrl: (String) -> Unit,
    onUpdateStreamKey: (String) -> Unit,
    onToggleShowStreamKey: () -> Unit,
    onUpdateStreamTitle: (String) -> Unit,
    onSelectQuality: (StreamQualityPreset) -> Unit,
    onToggleLocalLog: (Boolean) -> Unit,
    onStartOrTestStream: () -> Unit,
    onStopStream: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onClose)

    val isLive = state.streamState == StreamConnectionState.CONNECTED_LOCAL_RECORD
    val isTesting = state.streamState == StreamConnectionState.TESTING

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
                .heightIn(max = 680.dp)
                .clip(RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp))
                .background(SlateSurface.copy(alpha = 0.96f))
                .border(0.75.dp, HairlineBorder, RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp))
                .clickable(enabled = false) {}
                .navigationBarsPadding(),
        ) {
            SheetHeader(
                title = "EMISIÓN EN DIRECTO (STREAMING)",
                onClose = onClose,
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Platform Selector Card
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(ElevatedControl)
                        .border(0.75.dp, HairlineBorder, RoundedCornerShape(14.dp)),
                ) {
                    StreamPlatform.entries.forEachIndexed { index, platform ->
                        val selected = state.streamPlatform == platform
                        val accent = when (platform) {
                            StreamPlatform.YOUTUBE -> YouTubeRed
                            StreamPlatform.TWITCH -> TwitchPurple
                            StreamPlatform.KICK -> KickGreen
                            StreamPlatform.CUSTOM -> LabelGray
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelectPlatform(platform) }
                                .padding(horizontal = 12.dp, vertical = 11.dp)
                                .testTag("platform_${platform.name.lowercase()}"),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = null,
                                tint = if (selected) TelemetryWhite else Color.Transparent,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(RoundedCornerShape(7.dp))
                                    .background(accent.copy(alpha = 0.2f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = when (platform) {
                                        StreamPlatform.YOUTUBE -> Icons.Default.PlayArrow
                                        StreamPlatform.CUSTOM -> Icons.Default.SettingsInputAntenna
                                        else -> Icons.Default.LiveTv
                                    },
                                    contentDescription = null,
                                    tint = accent,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = platform.displayName,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                    ),
                                    color = TelemetryWhite,
                                )
                                Text(
                                    text = platform.subtitle,
                                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                                    color = LabelGray,
                                )
                            }
                        }
                        if (index < StreamPlatform.entries.lastIndex) {
                            HorizontalDivider(color = HairlineBorder, thickness = 0.6.dp)
                        }
                    }
                }

                // Server URL
                StreamInputField(
                    label = "Servidor",
                    value = state.streamServerUrl,
                    onValueChange = onUpdateServerUrl,
                    placeholder = "rtmps://a.rtmps.youtube.com/live2",
                    testTag = "stream_server_input",
                )

                // Stream Key with eye toggle
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Clave de emisión",
                        style = MaterialTheme.typography.labelMedium,
                        color = LabelGray,
                    )
                    OutlinedTextField(
                        value = state.streamKey,
                        onValueChange = onUpdateStreamKey,
                        singleLine = true,
                        placeholder = {
                            Text("Pega tu clave privada RTMP", color = LabelGray.copy(alpha = 0.6f))
                        },
                        visualTransformation = if (state.showStreamKey) {
                            VisualTransformation.None
                        } else {
                            PasswordVisualTransformation()
                        },
                        trailingIcon = {
                            IconButton(onClick = onToggleShowStreamKey) {
                                Icon(
                                    imageVector = if (state.showStreamKey) {
                                        Icons.Default.VisibilityOff
                                    } else {
                                        Icons.Default.Visibility
                                    },
                                    contentDescription = "Mostrar u ocultar clave",
                                    tint = LabelGray,
                                )
                            }
                        },
                        colors = streamFieldColors(),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("stream_key_input"),
                    )
                }

                // Title
                StreamInputField(
                    label = "Título",
                    value = state.streamTitle,
                    onValueChange = onUpdateStreamTitle,
                    placeholder = "Rodaje en Directo - CineLog Mobile",
                    testTag = "stream_title_input",
                )

                // Quality selector
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Calidad",
                        style = MaterialTheme.typography.labelMedium,
                        color = LabelGray,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        StreamQualityPreset.entries.forEach { preset ->
                            val selected = state.streamQuality == preset
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (selected) LogAmber.copy(alpha = 0.2f) else ElevatedControl)
                                    .border(0.75.dp, if (selected) LogAmber else HairlineBorder, RoundedCornerShape(8.dp))
                                    .clickable { onSelectQuality(preset) },
                                contentAlignment = Alignment.Center,
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = preset.resolution,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = if (selected) LogAmber else TelemetryWhite,
                                    )
                                    Text(
                                        text = "${preset.mbps} Mbps",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                        color = LabelGray,
                                    )
                                }
                            }
                        }
                    }
                    Text(
                        text = state.streamQuality.label,
                        style = MaterialTheme.typography.bodySmall,
                        color = LabelGray,
                    )
                }

                // Simultaneous LOG 3 local recording toggle
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(ElevatedControl)
                        .border(0.75.dp, HairlineBorder, RoundedCornerShape(12.dp))
                        .clickable { onToggleLocalLog(!state.recordLocalLogSimultaneously) }
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Grabar copia local en LOG 3 simultáneamente",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TelemetryWhite,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    CineSwitch(
                        checked = state.recordLocalLogSimultaneously,
                        onCheckedChange = onToggleLocalLog,
                    )
                }

                // Connection Status Message
                if (state.streamStatusMessage.isNotBlank()) {
                    val statusColor = when (state.streamState) {
                        StreamConnectionState.CONNECTED_LOCAL_RECORD -> StudioGreen
                        StreamConnectionState.ERROR -> TallyRedBright
                        StreamConnectionState.TESTING -> LogAmber
                        StreamConnectionState.IDLE -> LabelGray
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(statusColor.copy(alpha = 0.14f))
                            .border(0.75.dp, statusColor.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (isTesting) {
                            CircularProgressIndicator(
                                color = LogAmber,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(16.dp),
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(statusColor),
                            )
                        }
                        Text(
                            text = state.streamStatusMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = statusColor,
                        )
                    }
                }

                // Action buttons matching Captura 4 (Blue Finalizar / Red Iniciar)
                Button(
                    onClick = onStopStream,
                    enabled = isLive || isTesting,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("stop_stream_button"),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = StreamBlue,
                        contentColor = Color.White,
                        disabledContainerColor = StreamBlue.copy(alpha = 0.3f),
                        disabledContentColor = Color.White.copy(alpha = 0.5f),
                    ),
                ) {
                    Text(
                        text = "FINALIZAR EMISIÓN",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp,
                        ),
                    )
                }

                Button(
                    onClick = onStartOrTestStream,
                    enabled = !isTesting,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("start_stream_button"),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = TallyRed,
                        contentColor = Color.White,
                    ),
                ) {
                    Text(
                        text = if (isLive) "VERIFICAR CONEXIÓN RTMP" else "INICIAR EMISIÓN",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp,
                        ),
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))
            }
        }
    }
}

@Composable
private fun StreamInputField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    testTag: String,
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = LabelGray,
        )
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            placeholder = { Text(placeholder, color = LabelGray.copy(alpha = 0.6f)) },
            colors = streamFieldColors(),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag(testTag),
        )
    }
}

@Composable
private fun streamFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = TelemetryWhite,
    unfocusedTextColor = TelemetryWhite,
    focusedContainerColor = ElevatedControl,
    unfocusedContainerColor = ElevatedControl,
    focusedBorderColor = LogAmber,
    unfocusedBorderColor = HairlineBorder,
    cursorColor = LogAmber,
)
