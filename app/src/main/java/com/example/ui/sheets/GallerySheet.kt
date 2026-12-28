package com.example.ui.sheets

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.RecordedClip
import com.example.ui.components.SheetHeader
import com.example.ui.theme.ElevatedControl
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.LabelGray
import com.example.ui.theme.LogAmber
import com.example.ui.theme.LogAmberDark
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.TallyRedBright
import com.example.ui.theme.TelemetryWhite
import java.util.Locale

@Composable
fun GallerySheet(
    clips: List<RecordedClip>,
    onClose: () -> Unit,
    onPlayClip: (RecordedClip) -> Unit,
    onShareClip: (RecordedClip) -> Unit,
    onDeleteClip: (RecordedClip) -> Unit,
    onOpenSystemPhotoPicker: () -> Unit,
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
                .heightIn(max = 600.dp)
                .clip(RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp))
                .background(SlateSurface.copy(alpha = 0.97f))
                .border(0.75.dp, HairlineBorder, RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp))
                .clickable(enabled = false) {}
                .navigationBarsPadding(),
        ) {
            SheetHeader(
                title = "GALERÍA CINELOG (${clips.size})",
                onClose = onClose,
            )

            Box(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                Button(
                    onClick = onOpenSystemPhotoPicker,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("open_system_gallery_button"),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = LogAmber,
                        contentColor = LogAmberDark,
                    ),
                ) {
                    Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Abrir galería del dispositivo",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    )
                }
            }

            if (clips.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 36.dp, horizontal = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.Videocam,
                        contentDescription = null,
                        tint = LabelGray,
                        modifier = Modifier.size(42.dp),
                    )
                    Text(
                        text = "Aún no hay clips en CineLog",
                        style = MaterialTheme.typography.titleMedium,
                        color = TelemetryWhite,
                    )
                    Text(
                        text = "Los vídeos que grabes se guardarán automáticamente en Movies/CineLog.",
                        style = MaterialTheme.typography.bodySmall,
                        color = LabelGray,
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(clips, key = { it.id }) { clip ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(ElevatedControl)
                                .border(0.75.dp, HairlineBorder, RoundedCornerShape(12.dp))
                                .clickable { onPlayClip(clip) }
                                .padding(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(SlateSurface),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (clip.thumbnail != null) {
                                    Image(
                                        bitmap = clip.thumbnail.asImageBitmap(),
                                        contentDescription = clip.displayName,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.matchParentSize(),
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Default.PlayArrow,
                                    contentDescription = "Reproducir",
                                    tint = TelemetryWhite,
                                    modifier = Modifier.size(26.dp),
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = clip.displayName,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = TelemetryWhite,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "${clip.resolutionLabel} • ${formatDuration(clip.durationMs)} • ${formatSizeMb(clip.sizeBytes)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = LogAmber,
                                )
                            }
                            IconButton(onClick = { onShareClip(clip) }) {
                                Icon(Icons.Default.Share, contentDescription = "Compartir", tint = TelemetryWhite, modifier = Modifier.size(20.dp))
                            }
                            IconButton(onClick = { onDeleteClip(clip) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Eliminar", tint = TallyRedBright, modifier = Modifier.size(20.dp))
                            }
                        }
                    }
                    item { Spacer(modifier = Modifier.height(10.dp)) }
                }
            }
        }
    }
}

private fun formatDuration(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val min = totalSec / 60L
    val sec = totalSec % 60L
    return String.format(Locale.US, "%02d:%02d", min, sec)
}

private fun formatSizeMb(bytes: Long): String {
    val mb = bytes / (1024.0 * 1024.0)
    return String.format(Locale.US, "%.1f MB", mb)
}
