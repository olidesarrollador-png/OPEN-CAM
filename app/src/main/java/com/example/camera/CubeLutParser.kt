package com.example.camera

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.example.model.CameraMode
import com.example.model.CubeLutData
import com.example.model.LutPreset
import kotlin.math.abs

object CubeLutParser {

    /**
     * Parses a real DaVinci/Adobe .cube 3D LUT file and derives a hardware-accelerated
     * 4x5 ColorMatrix approximation for live viewfinder monitoring.
     */
    fun parseFromUri(context: Context, uri: Uri): Result<CubeLutData> = runCatching {
        val fileName = queryFileName(context, uri) ?: "custom.cube"
        var title = fileName.removeSuffix(".cube")
        var lutSize = 0
        val entries = ArrayList<FloatArray>()

        context.contentResolver.openInputStream(uri)?.bufferedReader()?.useLines { lines ->
            for (raw in lines) {
                val line = raw.trim()
                if (line.isEmpty() || line.startsWith("#")) continue
                when {
                    line.startsWith("TITLE", ignoreCase = true) -> {
                        title = line.substringAfter(" ").trim().trim('"').ifBlank { title }
                    }
                    line.startsWith("LUT_3D_SIZE", ignoreCase = true) -> {
                        lutSize = line.substringAfter(" ").trim().toIntOrNull() ?: 0
                    }
                    line.startsWith("DOMAIN_MIN", ignoreCase = true) ||
                        line.startsWith("DOMAIN_MAX", ignoreCase = true) ||
                        line.startsWith("LUT_1D_SIZE", ignoreCase = true) -> Unit
                    else -> {
                        val parts = line.split(Regex("\\s+"))
                        if (parts.size == 3) {
                            val r = parts[0].toFloatOrNull()
                            val g = parts[1].toFloatOrNull()
                            val b = parts[2].toFloatOrNull()
                            if (r != null && g != null && b != null) {
                                entries.add(floatArrayOf(r, g, b))
                            }
                        }
                    }
                }
            }
        } ?: error("No se pudo abrir el archivo .cube")

        require(entries.size >= 8) { "El archivo .cube no contiene suficientes datos de color" }
        val inferredSize = if (lutSize > 0) lutSize else kotlin.math.cbrt(entries.size.toDouble()).toInt().coerceAtLeast(2)

        val matrix = deriveColorMatrix(entries)
        CubeLutData(
            title = title,
            size = inferredSize,
            matrixValues = matrix,
            fileName = fileName,
        )
    }

    /**
     * Fits a fast affine RGB matrix (scale + offset + saturation cross-term) by sampling
     * shadow/midtone/highlight points along the LUT's neutral diagonal and primary corners.
     */
    private fun deriveColorMatrix(entries: List<FloatArray>): FloatArray {
        val count = entries.size
        val low = entries[(count * 0.1f).toInt().coerceIn(0, count - 1)]
        val mid = entries[(count * 0.5f).toInt().coerceIn(0, count - 1)]
        val high = entries[(count * 0.9f).toInt().coerceIn(0, count - 1)]

        val rGain = ((high[0] - low[0]) / 0.8f).coerceIn(0.6f, 1.5f)
        val gGain = ((high[1] - low[1]) / 0.8f).coerceIn(0.6f, 1.5f)
        val bGain = ((high[2] - low[2]) / 0.8f).coerceIn(0.6f, 1.5f)

        val rOffset = ((mid[0] - 0.5f * rGain) * 180f).coerceIn(-60f, 60f)
        val gOffset = ((mid[1] - 0.5f * gGain) * 180f).coerceIn(-60f, 60f)
        val bOffset = ((mid[2] - 0.5f * bGain) * 180f).coerceIn(-60f, 60f)

        // Subtle cross-channel mix from high-saturation difference
        val spread = (abs(mid[0] - mid[1]) + abs(mid[1] - mid[2])).coerceIn(0f, 0.2f)
        val cross = (spread * 0.25f).coerceIn(0f, 0.08f)

        return floatArrayOf(
            rGain, cross, -cross, 0f, rOffset,
            -cross * 0.5f, gGain, cross * 0.5f, 0f, gOffset,
            -cross, cross * 0.5f, bGain, 0f, bOffset,
            0f, 0f, 0f, 1f, 0f,
        )
    }

    /**
     * Returns an android.graphics.ColorMatrix float array for live preview grading.
     */
    fun getPreviewMatrix(
        cameraMode: CameraMode,
        lutEnabled: Boolean,
        preset: LutPreset,
        customLut: CubeLutData?,
    ): FloatArray? {
        if (!lutEnabled) {
            return if (cameraMode == CameraMode.LOG3) {
                // Flat low-contrast logarithmic monitoring look
                LOG3_FLAT_MATRIX
            } else {
                null
            }
        }

        return when (preset) {
            LutPreset.NONE -> if (cameraMode == CameraMode.LOG3) LOG3_FLAT_MATRIX else null
            LutPreset.LOG3_TO_REC709 -> if (cameraMode == CameraMode.LOG3) LOG3_TO_REC709_MATRIX else REC709_CLEAN_MATRIX
            LutPreset.FILMIC_CONTRAST -> FILMIC_CONTRAST_MATRIX
            LutPreset.VINTAGE_WARM -> VINTAGE_WARM_MATRIX
            LutPreset.TEAL_ORANGE -> TEAL_ORANGE_MATRIX
            LutPreset.NOIR_MONO -> NOIR_MONO_MATRIX
            LutPreset.CUSTOM -> customLut?.matrixValues ?: LOG3_TO_REC709_MATRIX
        }
    }

    private fun queryFileName(context: Context, uri: Uri): String? {
        return runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) cursor.getString(0) else null
                }
        }.getOrNull()
    }

    private val LOG3_FLAT_MATRIX = floatArrayOf(
        0.62f, 0.08f, 0.05f, 0f, 34f,
        0.05f, 0.65f, 0.05f, 0f, 34f,
        0.05f, 0.08f, 0.62f, 0f, 36f,
        0f, 0f, 0f, 1f, 0f,
    )

    private val REC709_CLEAN_MATRIX = floatArrayOf(
        1.06f, 0.0f, 0.0f, 0f, -6f,
        0.0f, 1.05f, 0.0f, 0f, -5f,
        0.0f, 0.0f, 1.04f, 0f, -4f,
        0f, 0f, 0f, 1f, 0f,
    )

    private val LOG3_TO_REC709_MATRIX = floatArrayOf(
        1.14f, 0.03f, -0.02f, 0f, -12f,
        -0.01f, 1.12f, 0.02f, 0f, -10f,
        -0.02f, 0.03f, 1.10f, 0f, -8f,
        0f, 0f, 0f, 1f, 0f,
    )

    private val FILMIC_CONTRAST_MATRIX = floatArrayOf(
        1.22f, 0.04f, -0.04f, 0f, -20f,
        -0.02f, 1.18f, 0.02f, 0f, -18f,
        -0.04f, 0.04f, 1.16f, 0f, -14f,
        0f, 0f, 0f, 1f, 0f,
    )

    private val VINTAGE_WARM_MATRIX = floatArrayOf(
        1.16f, 0.08f, 0.0f, 0f, 8f,
        0.04f, 1.04f, 0.0f, 0f, -2f,
        -0.04f, 0.02f, 0.88f, 0f, 6f,
        0f, 0f, 0f, 1f, 0f,
    )

    private val TEAL_ORANGE_MATRIX = floatArrayOf(
        1.20f, 0.06f, -0.08f, 0f, 4f,
        -0.02f, 1.02f, 0.04f, 0f, -4f,
        -0.10f, 0.12f, 1.14f, 0f, 6f,
        0f, 0f, 0f, 1f, 0f,
    )

    private val NOIR_MONO_MATRIX = floatArrayOf(
        0.36f, 0.72f, 0.14f, 0f, -22f,
        0.36f, 0.72f, 0.14f, 0f, -22f,
        0.36f, 0.72f, 0.14f, 0f, -22f,
        0f, 0f, 0f, 1f, 0f,
    )
}
