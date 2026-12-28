package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.ElevatedControl
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.HudGlassStrong
import com.example.ui.theme.LabelGray
import com.example.ui.theme.LogAmber
import com.example.ui.theme.StudioGreen
import com.example.ui.theme.TallyRed
import com.example.ui.theme.TallyRedBright
import com.example.ui.theme.TelemetryWhite
import com.example.ui.theme.VuPeakRed
import com.example.ui.theme.VuSafeGreen
import com.example.ui.theme.VuWarnAmber

@Composable
fun DualVuMeter(
    leftLevel: Float,
    rightLevel: Float,
    isMuted: Boolean,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        SingleVuRow(label = "L", level = if (isMuted) 0f else leftLevel)
        SingleVuRow(label = "R", level = if (isMuted) 0f else rightLevel)
    }
}

@Composable
private fun SingleVuRow(label: String, level: Float) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
            color = LabelGray,
        )
        Canvas(
            modifier = Modifier
                .width(72.dp)
                .height(6.dp),
        ) {
            val segments = 16
            val gap = 2.dp.toPx()
            val segW = (size.width - gap * (segments - 1)) / segments
            val activeCount = (level.coerceIn(0f, 1f) * segments).toInt()
            for (i in 0 until segments) {
                val baseColor = when {
                    i >= 13 -> VuPeakRed
                    i >= 10 -> VuWarnAmber
                    else -> VuSafeGreen
                }
                val color = if (i < activeCount) baseColor else baseColor.copy(alpha = 0.16f)
                drawRoundRect(
                    color = color,
                    topLeft = Offset(i * (segW + gap), 0f),
                    size = Size(segW, size.height),
                    cornerRadius = CornerRadius(1.5.dp.toPx(), 1.5.dp.toPx()),
                )
            }
        }
    }
}

@Composable
fun LuminanceHistogramCard(
    bins: FloatArray,
    clippedPct: Int,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .width(104.dp)
            .height(54.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(HudGlassStrong)
            .border(0.75.dp, HairlineBorder, RoundedCornerShape(8.dp))
            .padding(horizontal = 6.dp, vertical = 4.dp),
    ) {
        Text(
            text = if (clippedPct > 2) "LUMA • ${clippedPct}%!" else "LUMA",
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
            color = if (clippedPct > 2) TallyRedBright else LabelGray,
            modifier = Modifier.align(Alignment.TopStart),
        )
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 10.dp),
        ) {
            val count = bins.size
            if (count < 2) return@Canvas
            val w = size.width
            val h = size.height

            // Subtle grid
            drawLine(Color.White.copy(alpha = 0.12f), Offset(0f, h * 0.5f), Offset(w, h * 0.5f), strokeWidth = 1f)
            drawLine(Color.White.copy(alpha = 0.10f), Offset(w * 0.5f, 0f), Offset(w * 0.5f, h), strokeWidth = 1f)

            val path = Path().apply {
                moveTo(0f, h)
                for (i in 0 until count) {
                    val x = (i.toFloat() / (count - 1)) * w
                    val y = h - (bins[i].coerceIn(0f, 1f) * h)
                    lineTo(x, y)
                }
                lineTo(w, h)
                close()
            }
            drawPath(
                path = path,
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFFDDE3EF).copy(alpha = 0.85f), Color(0xFF7B8599).copy(alpha = 0.28f)),
                ),
            )
            val strokePath = Path().apply {
                for (i in 0 until count) {
                    val x = (i.toFloat() / (count - 1)) * w
                    val y = h - (bins[i].coerceIn(0f, 1f) * h)
                    if (i == 0) moveTo(x, y) else lineTo(x, y)
                }
            }
            drawPath(
                path = strokePath,
                color = TelemetryWhite.copy(alpha = 0.9f),
                style = Stroke(width = 1.2.dp.toPx(), cap = StrokeCap.Round),
            )
        }
    }
}

@Composable
fun RgbParadeCard(
    redBins: FloatArray,
    greenBins: FloatArray,
    blueBins: FloatArray,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .width(104.dp)
            .height(54.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(HudGlassStrong)
            .border(0.75.dp, HairlineBorder, RoundedCornerShape(8.dp))
            .padding(horizontal = 6.dp, vertical = 4.dp),
    ) {
        Text(
            text = "RGB PARADE",
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
            color = LabelGray,
            modifier = Modifier.align(Alignment.TopStart),
        )
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 10.dp),
        ) {
            val count = redBins.size
            if (count < 2) return@Canvas
            val w = size.width
            val h = size.height

            drawLine(Color.White.copy(alpha = 0.1f), Offset(0f, h * 0.5f), Offset(w, h * 0.5f), strokeWidth = 1f)

            drawChannelFill(redBins, Color(0xFFFF4D4F).copy(alpha = 0.45f), w, h)
            drawChannelFill(greenBins, Color(0xFF39D98A).copy(alpha = 0.42f), w, h)
            drawChannelFill(blueBins, Color(0xFF3B82F6).copy(alpha = 0.48f), w, h)
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawChannelFill(
    bins: FloatArray,
    color: Color,
    w: Float,
    h: Float,
) {
    val path = Path().apply {
        moveTo(0f, h)
        for (i in bins.indices) {
            val x = (i.toFloat() / (bins.size - 1)) * w
            val y = h - (bins[i].coerceIn(0f, 1f) * h)
            lineTo(x, y)
        }
        lineTo(w, h)
        close()
    }
    drawPath(path = path, color = color)
}

@Composable
fun CinemaRecordButton(
    isRecording: Boolean,
    isLogMode: Boolean,
    onClick: () -> Unit,
    outerSize: Dp = 74.dp,
    modifier: Modifier = Modifier,
) {
    val innerSize by animateDpAsState(
        targetValue = if (isRecording) 26.dp else (outerSize - 16.dp),
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 420f),
        label = "rec_inner_size",
    )
    val innerCorner by animateDpAsState(
        targetValue = if (isRecording) 6.dp else 36.dp,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 420f),
        label = "rec_inner_corner",
    )
    val ringColor by animateColorAsState(
        targetValue = when {
            isRecording -> TallyRedBright
            isLogMode -> LogAmber
            else -> TelemetryWhite
        },
        label = "rec_ring_color",
    )
    val pulseTransition = rememberInfiniteTransition(label = "rec_pulse")
    val pulseAlpha by pulseTransition.animateFloat(
        initialValue = 1f,
        targetValue = 0.65f,
        animationSpec = infiniteRepeatable(tween(750), RepeatMode.Reverse),
        label = "rec_pulse_alpha",
    )

    Box(
        modifier = modifier
            .size(outerSize)
            .clip(CircleShape)
            .border(width = 3.dp, color = ringColor.copy(alpha = if (isRecording) pulseAlpha else 0.95f), shape = CircleShape)
            .clickable(onClick = onClick)
            .testTag("record_button"),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(innerSize)
                .clip(RoundedCornerShape(innerCorner))
                .background(if (isRecording) TallyRedBright else TallyRed),
        )
    }
}

@Composable
fun RecordingDot(
    active: Boolean,
    color: Color = TallyRedBright,
    size: Dp = 8.dp,
) {
    val transition = rememberInfiniteTransition(label = "tally_dot")
    val alpha by transition.animateFloat(
        initialValue = 1f,
        targetValue = 0.25f,
        animationSpec = infiniteRepeatable(tween(650), RepeatMode.Reverse),
        label = "tally_alpha",
    )
    Box(
        modifier = Modifier
            .size(size)
            .alpha(if (active) alpha else 1f)
            .clip(CircleShape)
            .background(color),
    )
}

@Composable
fun CineSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Switch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        modifier = modifier,
        colors = SwitchDefaults.colors(
            checkedThumbColor = Color.White,
            checkedTrackColor = StudioGreen,
            checkedBorderColor = StudioGreen,
            uncheckedThumbColor = Color(0xFFD0D5DF),
            uncheckedTrackColor = Color(0xFF2E3340),
            uncheckedBorderColor = Color(0xFF3E4452),
        ),
    )
}

@Composable
fun SheetHeader(
    title: String,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .padding(top = 10.dp, bottom = 6.dp)
                .width(38.dp)
                .height(4.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(Color.White.copy(alpha = 0.22f)),
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 18.dp, end = 6.dp, top = 2.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(
                    letterSpacing = 1.0.sp,
                    fontWeight = FontWeight.Bold,
                ),
                color = TelemetryWhite,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            IconButton(
                onClick = onClose,
                modifier = Modifier.testTag("sheet_close_button"),
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = stringResource(R.string.cd_close),
                    tint = LabelGray,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
        HorizontalDivider(color = HairlineBorder, thickness = 0.75.dp)
    }
}

@Composable
fun SettingsSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelMedium.copy(
            fontSize = 11.sp,
            letterSpacing = 1.1.sp,
            fontWeight = FontWeight.SemiBold,
        ),
        color = LabelGray,
        modifier = modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 8.dp),
    )
}

@Composable
fun SettingsCardGroup(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(ElevatedControl.copy(alpha = 0.85f))
            .border(0.75.dp, HairlineBorder, RoundedCornerShape(14.dp)),
    ) {
        content()
    }
}

@Composable
fun SettingsToggleRow(
    title: String,
    subtitle: String? = null,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    icon: ImageVector? = null,
    iconTint: Color = TelemetryWhite,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.width(12.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                color = TelemetryWhite,
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = LabelGray,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Spacer(modifier = Modifier.width(10.dp))
        CineSwitch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
fun SettingsValueRow(
    title: String,
    value: String,
    icon: ImageVector? = null,
    iconTint: Color = LabelGray,
    valueColor: Color = LabelGray,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.width(12.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                color = TelemetryWhite,
            )
            if (value.isNotBlank()) {
                Text(
                    text = value,
                    style = MaterialTheme.typography.bodySmall,
                    color = valueColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = LabelGray,
            modifier = Modifier.size(18.dp),
        )
    }
}
