package com.example.camera

import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.Matrix
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import com.example.model.FrameAnalysisData
import kotlin.math.abs

class FrameAnalyzer(
    private val onAnalysisUpdate: (FrameAnalysisData) -> Unit,
) : ImageAnalysis.Analyzer {

    @Volatile
    var computeScopes: Boolean = true

    @Volatile
    var zebraEnabled: Boolean = false

    @Volatile
    var falseColorEnabled: Boolean = false

    @Volatile
    var focusPeakingEnabled: Boolean = false

    @Volatile
    var mirrorHorizontal: Boolean = false

    private var lastProcessedMs = 0L

    override fun analyze(image: ImageProxy) {
        val now = System.currentTimeMillis()
        val needsOverlay = zebraEnabled || falseColorEnabled || focusPeakingEnabled
        if ((!computeScopes && !needsOverlay) || (now - lastProcessedMs) < 95L) {
            image.close()
            return
        }
        lastProcessedMs = now

        try {
            val yPlane = image.planes[0]
            val uPlane = image.planes.getOrNull(1)
            val vPlane = image.planes.getOrNull(2)

            val width = image.width
            val height = image.height
            val yBuffer = yPlane.buffer
            val yRowStride = yPlane.rowStride
            val yPixelStride = yPlane.pixelStride

            val uBuffer = uPlane?.buffer
            val vBuffer = vPlane?.buffer
            val uvRowStride = uPlane?.rowStride ?: 0
            val uvPixelStride = uPlane?.pixelStride ?: 1

            val bins = 48
            val lumaBins = IntArray(bins)
            val redBins = IntArray(bins)
            val greenBins = IntArray(bins)
            val blueBins = IntArray(bins)

            var lumaSum = 0L
            var clippedCount = 0
            var sampleCount = 0

            val step = (minOf(width, height) / 48).coerceAtLeast(4)

            for (row in 0 until height step step) {
                val yRowOffset = row * yRowStride
                val uvRowOffset = (row / 2) * uvRowStride
                for (col in 0 until width step step) {
                    val yIdx = yRowOffset + col * yPixelStride
                    if (yIdx >= yBuffer.limit()) continue
                    val y = yBuffer.get(yIdx).toInt() and 0xFF
                    val bin = (y * bins / 256).coerceIn(0, bins - 1)
                    lumaBins[bin]++
                    lumaSum += y
                    if (y >= 240) clippedCount++
                    sampleCount++

                    if (uBuffer != null && vBuffer != null) {
                        val uvIdx = uvRowOffset + (col / 2) * uvPixelStride
                        if (uvIdx < uBuffer.limit() && uvIdx < vBuffer.limit()) {
                            val u = (uBuffer.get(uvIdx).toInt() and 0xFF) - 128
                            val v = (vBuffer.get(uvIdx).toInt() and 0xFF) - 128
                            val r = (y + 1.402f * v).toInt().coerceIn(0, 255)
                            val g = (y - 0.344136f * u - 0.714136f * v).toInt().coerceIn(0, 255)
                            val b = (y + 1.772f * u).toInt().coerceIn(0, 255)
                            redBins[(r * bins / 256).coerceIn(0, bins - 1)]++
                            greenBins[(g * bins / 256).coerceIn(0, bins - 1)]++
                            blueBins[(b * bins / 256).coerceIn(0, bins - 1)]++
                        }
                    } else {
                        redBins[bin]++
                        greenBins[bin]++
                        blueBins[bin]++
                    }
                }
            }

            val normLuma = normalizeBins(lumaBins)
            val normRed = normalizeBins(redBins)
            val normGreen = normalizeBins(greenBins)
            val normBlue = normalizeBins(blueBins)

            val overlay = if (needsOverlay) {
                buildOverlayBitmap(
                    width = width,
                    height = height,
                    yBuffer = yBuffer,
                    yRowStride = yRowStride,
                    yPixelStride = yPixelStride,
                    rotationDegrees = image.imageInfo.rotationDegrees,
                )
            } else {
                null
            }

            val avgLuma = if (sampleCount > 0) lumaSum.toFloat() / (sampleCount * 255f) else 0.5f
            val clippedPct = if (sampleCount > 0) (clippedCount * 100 / sampleCount) else 0

            onAnalysisUpdate(
                FrameAnalysisData(
                    luminanceBins = normLuma,
                    redBins = normRed,
                    greenBins = normGreen,
                    blueBins = normBlue,
                    averageLuma = avgLuma,
                    clippedHighlightPct = clippedPct,
                    overlayBitmap = overlay,
                ),
            )
        } catch (_: Throwable) {
            // Avoid interrupting camera stream if buffer changes during lens switch
        } finally {
            image.close()
        }
    }

    private fun buildOverlayBitmap(
        width: Int,
        height: Int,
        yBuffer: java.nio.ByteBuffer,
        yRowStride: Int,
        yPixelStride: Int,
        rotationDegrees: Int,
    ): Bitmap {
        val targetW = 128
        val targetH = ((height.toFloat() / width.toFloat()) * targetW).toInt().coerceIn(72, 160)
        val pixels = IntArray(targetW * targetH)
        val limit = yBuffer.limit()

        for (ty in 0 until targetH) {
            val sy = (ty * height / targetH).coerceIn(0, height - 1)
            val rowOff = sy * yRowStride
            val rowPrev = ((sy - 2).coerceAtLeast(0)) * yRowStride
            val rowNext = ((sy + 2).coerceAtMost(height - 1)) * yRowStride
            for (tx in 0 until targetW) {
                val sx = (tx * width / targetW).coerceIn(0, width - 1)
                val idx = rowOff + sx * yPixelStride
                if (idx >= limit) continue
                val y = yBuffer.get(idx).toInt() and 0xFF
                var outColor = Color.TRANSPARENT

                if (falseColorEnabled) {
                    outColor = ireToFalseColor(y)
                } else {
                    if (zebraEnabled && y >= 216 && ((tx + ty) % 5 < 2)) {
                        // 85% Zebra diagonal warning stripe
                        outColor = Color.argb(190, 255, 255, 255)
                    }
                    if (focusPeakingEnabled && tx in 1 until (targetW - 1) && ty in 1 until (targetH - 1)) {
                        val sxLeft = ((tx - 1) * width / targetW).coerceIn(0, width - 1)
                        val sxRight = ((tx + 1) * width / targetW).coerceIn(0, width - 1)
                        val iL = rowOff + sxLeft * yPixelStride
                        val iR = rowOff + sxRight * yPixelStride
                        val iU = rowPrev + sx * yPixelStride
                        val iD = rowNext + sx * yPixelStride
                        if (iL < limit && iR < limit && iU < limit && iD < limit) {
                            val gx = abs((yBuffer.get(iR).toInt() and 0xFF) - (yBuffer.get(iL).toInt() and 0xFF))
                            val gy = abs((yBuffer.get(iD).toInt() and 0xFF) - (yBuffer.get(iU).toInt() and 0xFF))
                            val mag = gx + gy
                            if (mag > 68) {
                                outColor = Color.argb(235, 255, 50, 40)
                            }
                        }
                    }
                }
                pixels[ty * targetW + tx] = outColor
            }
        }

        val rawBitmap = Bitmap.createBitmap(pixels, targetW, targetH, Bitmap.Config.ARGB_8888)
        if (rotationDegrees == 0 && !mirrorHorizontal) return rawBitmap
        val matrix = Matrix().apply {
            postRotate(rotationDegrees.toFloat())
            if (mirrorHorizontal) {
                postScale(-1f, 1f)
            }
        }
        val rotated = Bitmap.createBitmap(rawBitmap, 0, 0, rawBitmap.width, rawBitmap.height, matrix, false)
        rawBitmap.recycle()
        return rotated
    }

    private fun ireToFalseColor(y: Int): Int = when {
        y < 16 -> Color.argb(175, 118, 0, 180)      // Crushed blacks (Purple)
        y < 42 -> Color.argb(150, 0, 90, 255)       // Deep shadows (Blue)
        y in 108..132 -> Color.argb(140, 24, 210, 90) // Middle gray 18% (Green)
        y in 160..186 -> Color.argb(140, 255, 130, 175) // Skin tone (Pink)
        y in 215..238 -> Color.argb(165, 255, 220, 0) // Highlights near clip (Yellow)
        y > 238 -> Color.argb(200, 255, 35, 35)     // Clipped (Red)
        else -> Color.argb(40, y, y, y)
    }

    private fun normalizeBins(counts: IntArray): FloatArray {
        val maxVal = counts.maxOrNull()?.coerceAtLeast(1) ?: 1
        return FloatArray(counts.size) { i ->
            (counts[i].toFloat() / maxVal.toFloat()).coerceIn(0f, 1f)
        }
    }
}
