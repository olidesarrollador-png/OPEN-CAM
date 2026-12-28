package com.example.ui.permissions

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.PermissionStatus
import com.example.ui.theme.ElevatedControl
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.LabelGray
import com.example.ui.theme.LogAmber
import com.example.ui.theme.LogAmberDark
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.StudioGreen
import com.example.ui.theme.TelemetryWhite

@Composable
fun PermissionsGateOverlay(
    status: PermissionStatus,
    onRequestPermissions: () -> Unit,
    onOpenGalleryPicker: () -> Unit,
    onContinue: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF10131A), ObsidianVoid),
                ),
            )
            .safeDrawingPadding()
            .padding(20.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(SlateSurface)
                .border(1.dp, HairlineBorder, RoundedCornerShape(22.dp))
                .verticalScroll(rememberScrollState())
                .padding(22.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(LogAmber.copy(alpha = 0.16f))
                        .border(1.dp, LogAmber.copy(alpha = 0.55f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Default.Videocam,
                        contentDescription = null,
                        tint = LogAmber,
                        modifier = Modifier.size(24.dp),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.permissions_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = TelemetryWhite,
                    )
                    Text(
                        text = stringResource(R.string.studio_title),
                        style = MaterialTheme.typography.labelMedium,
                        color = LogAmber,
                    )
                }
            }

            Text(
                text = stringResource(R.string.permissions_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = LabelGray,
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(ElevatedControl)
                    .border(0.75.dp, HairlineBorder, RoundedCornerShape(14.dp))
                    .padding(vertical = 4.dp),
            ) {
                PermissionRow(
                    icon = Icons.Default.CameraAlt,
                    title = "Cámara",
                    subtitle = "Vista previa a pantalla completa y grabación 4K/LOG",
                    granted = status.cameraGranted,
                )
                PermissionRow(
                    icon = Icons.Default.Mic,
                    title = "Micrófono",
                    subtitle = "Captura de audio y medidores VU en tiempo real",
                    granted = status.microphoneGranted,
                )
                PermissionRow(
                    icon = Icons.Default.LocationOn,
                    title = "Ubicación",
                    subtitle = "Etiquetado GPS opcional en los metadatos de cada clip",
                    granted = status.locationGranted,
                )
                PermissionRow(
                    icon = Icons.Default.Bluetooth,
                    title = "Bluetooth",
                    subtitle = "Detección de micrófonos y monitores inalámbricos",
                    granted = status.bluetoothGranted,
                )
                PermissionRow(
                    icon = Icons.Default.PhotoLibrary,
                    title = "Galería",
                    subtitle = "Acceso seguro con Selector de Fotos y Movies/CineLog",
                    granted = status.galleryReady,
                )
            }

            Spacer(modifier = Modifier.height(2.dp))

            Button(
                onClick = onRequestPermissions,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("grant_permissions_button"),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = LogAmber,
                    contentColor = LogAmberDark,
                ),
            ) {
                Text(
                    text = if (status.allRuntimeGranted) "Todo concedido" else stringResource(R.string.permissions_cta),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = onOpenGalleryPicker,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("permissions_gallery_picker_button"),
                    shape = RoundedCornerShape(12.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, HairlineBorder),
                ) {
                    Text(
                        text = "Galería",
                        color = TelemetryWhite,
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
                OutlinedButton(
                    onClick = onContinue,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("permissions_continue_button"),
                    shape = RoundedCornerShape(12.dp),
                    border = androidx.compose.foundation.BorderStroke(
                        1.dp,
                        if (status.cameraGranted) StudioGreen.copy(alpha = 0.7f) else HairlineBorder,
                    ),
                ) {
                    Text(
                        text = stringResource(R.string.permissions_continue),
                        color = if (status.cameraGranted) StudioGreen else LabelGray,
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }
        }
    }
}

@Composable
private fun PermissionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    granted: Boolean,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (granted) StudioGreen else LogAmber,
            modifier = Modifier.size(22.dp),
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = TelemetryWhite,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = LabelGray,
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        if (granted) {
            Icon(
                imageVector = Icons.Default.CheckCircle,
                contentDescription = "Concedido",
                tint = StudioGreen,
                modifier = Modifier.size(20.dp),
            )
        } else {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(LogAmber.copy(alpha = 0.16f))
                    .padding(horizontal = 8.dp, vertical = 3.dp),
            ) {
                Text(
                    text = "Pendiente",
                    style = MaterialTheme.typography.labelSmall,
                    color = LogAmber,
                )
            }
        }
    }
}
