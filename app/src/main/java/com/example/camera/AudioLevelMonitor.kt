package com.example.camera

import android.annotation.SuppressLint
import android.content.Context
import android.media.AudioDeviceInfo
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioRecord
import android.media.MediaRecorder
import com.example.model.AudioDeviceStatus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.log10
import kotlin.math.sqrt

class AudioLevelMonitor(private val context: Context) {

    private var monitorJob: Job? = null
    private var audioRecord: AudioRecord? = null

    fun queryAudioDevices(): AudioDeviceStatus {
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val inputs = audioManager.getDevices(AudioManager.GET_DEVICES_INPUTS)
        val outputs = audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS)

        val btInput = inputs.firstOrNull {
            it.type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO ||
                it.type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP ||
                it.type == AudioDeviceInfo.TYPE_BLE_HEADSET
        }
        val usbInput = inputs.firstOrNull {
            it.type == AudioDeviceInfo.TYPE_USB_DEVICE ||
                it.type == AudioDeviceInfo.TYPE_USB_HEADSET
        }
        val wiredInput = inputs.firstOrNull {
            it.type == AudioDeviceInfo.TYPE_WIRED_HEADSET
        }

        val activeName = when {
            btInput != null -> btInput.productName?.toString()?.takeIf { it.isNotBlank() } ?: "Micrófono Bluetooth"
            usbInput != null -> usbInput.productName?.toString()?.takeIf { it.isNotBlank() } ?: "Micrófono USB"
            wiredInput != null -> "Micrófono cableado"
            else -> "Micrófono interno"
        }

        val headsetOut = outputs.any {
            it.type == AudioDeviceInfo.TYPE_WIRED_HEADPHONES ||
                it.type == AudioDeviceInfo.TYPE_WIRED_HEADSET ||
                it.type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP ||
                it.type == AudioDeviceInfo.TYPE_USB_HEADSET ||
                it.type == AudioDeviceInfo.TYPE_BLE_HEADSET
        }

        return AudioDeviceStatus(
            activeInputName = activeName,
            isBluetoothConnected = btInput != null,
            isHeadsetMonitorConnected = headsetOut,
        )
    }

    @SuppressLint("MissingPermission")
    fun startStandbyMonitoring(
        scope: CoroutineScope,
        stereo: Boolean,
        gainDb: Int,
        onLevels: (left: Float, right: Float) -> Unit,
    ) {
        stop()
        val channelConfig = if (stereo) AudioFormat.CHANNEL_IN_STEREO else AudioFormat.CHANNEL_IN_MONO
        val sampleRate = 44100
        val minBuf = AudioRecord.getMinBufferSize(sampleRate, channelConfig, AudioFormat.ENCODING_PCM_16BIT)
        val bufferSize = maxOf(minBuf, 2048)

        monitorJob = scope.launch(Dispatchers.IO) {
            val record = runCatching {
                AudioRecord(
                    MediaRecorder.AudioSource.CAMCORDER,
                    sampleRate,
                    channelConfig,
                    AudioFormat.ENCODING_PCM_16BIT,
                    bufferSize,
                )
            }.getOrNull() ?: return@launch

            if (record.state != AudioRecord.STATE_INITIALIZED) {
                record.release()
                return@launch
            }

            audioRecord = record
            val buffer = ShortArray(bufferSize / 2)
            val gainMultiplier = Math.pow(10.0, gainDb / 20.0).toFloat()

            try {
                record.startRecording()
                while (isActive) {
                    val read = record.read(buffer, 0, buffer.size)
                    if (read > 0) {
                        var sumL = 0.0
                        var sumR = 0.0
                        var countL = 0
                        var countR = 0
                        if (stereo) {
                            var i = 0
                            while (i + 1 < read) {
                                val l = buffer[i].toDouble() / Short.MAX_VALUE
                                val r = buffer[i + 1].toDouble() / Short.MAX_VALUE
                                sumL += l * l
                                sumR += r * r
                                countL++
                                countR++
                                i += 2
                            }
                        } else {
                            for (i in 0 until read) {
                                val s = buffer[i].toDouble() / Short.MAX_VALUE
                                sumL += s * s
                                countL++
                            }
                            sumR = sumL
                            countR = countL
                        }
                        val rmsL = if (countL > 0) sqrt(sumL / countL).toFloat() * gainMultiplier else 0f
                        val rmsR = if (countR > 0) sqrt(sumR / countR).toFloat() * gainMultiplier else 0f
                        onLevels(rmsToMeter(rmsL), rmsToMeter(rmsR))
                    }
                }
            } catch (_: Throwable) {
                // Mic released or busy during transition to recording
            } finally {
                runCatching {
                    record.stop()
                    record.release()
                }
                if (audioRecord === record) audioRecord = null
            }
        }
    }

    fun stop() {
        monitorJob?.cancel()
        monitorJob = null
        runCatching {
            audioRecord?.stop()
            audioRecord?.release()
        }
        audioRecord = null
    }

    private fun rmsToMeter(rms: Float): Float {
        if (rms <= 0.0008f) return 0f
        val db = 20f * log10(abs(rms))
        // Map -54 dB .. 0 dB onto 0f .. 1f
        return ((db + 54f) / 54f).coerceIn(0f, 1f)
    }
}
