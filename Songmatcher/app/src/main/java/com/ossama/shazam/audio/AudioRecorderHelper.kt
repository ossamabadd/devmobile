package com.ossama.shazam.audio

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.util.Log
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.abs

/**
 * ═══════════════════════════════════════════════════════════════════
 * AudioRecorderHelper — Microphone Recording Utility
 * ═══════════════════════════════════════════════════════════════════
 *
 * Encapsulates the Android AudioRecord API for capturing raw
 * audio snippets (5-7 seconds) suitable for Shazam RapidAPI.
 *
 * Architecture decisions:
 * • AudioRecord over MediaRecorder — Shazam API requires raw
 *   PCM data (44100Hz, 1 channel Mono, signed 16 bit PCM little endian).
 *   MediaRecorder only outputs encoded formats like AAC/AMR.
 */
class AudioRecorderHelper(private val context: Context) {

    companion object {
        private const val TAG = "AudioRecorderHelper"
        private const val RECORDING_FILE_NAME = "shazam_recording.raw"

        // Audio configuration required by Shazam RapidAPI
        private const val SAMPLE_RATE = 44100
        private const val CHANNEL_CONFIG = AudioFormat.CHANNEL_IN_MONO
        private const val AUDIO_FORMAT = AudioFormat.ENCODING_PCM_16BIT
    }

    private var outputFile: File? = null

    /**
     * Records audio from the device microphone for the specified duration.
     *
     * @param durationMs Recording duration in milliseconds (default: 6000ms = 6 seconds)
     * @return The recorded audio file in raw PCM format
     * @throws AudioRecordingException if recording fails to start or encounters an error
     */
    suspend fun recordAudio(
        durationMs: Long = 6000L,
        onAmplitudeChanged: (Int) -> Unit = {}
    ): File = withContext(Dispatchers.IO) {
        outputFile = File(context.cacheDir, RECORDING_FILE_NAME).also {
            if (it.exists()) it.delete()
        }

        if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            throw AudioRecordingException("Microphone permission not granted")
        }

        val minBufferSize = AudioRecord.getMinBufferSize(SAMPLE_RATE, CHANNEL_CONFIG, AUDIO_FORMAT)
        if (minBufferSize == AudioRecord.ERROR || minBufferSize == AudioRecord.ERROR_BAD_VALUE) {
            throw AudioRecordingException("Invalid audio configuration or min buffer size")
        }

        val audioRecord = AudioRecord(
            MediaRecorder.AudioSource.MIC,
            SAMPLE_RATE,
            CHANNEL_CONFIG,
            AUDIO_FORMAT,
            minBufferSize * 2 // Use a slightly larger buffer
        )

        if (audioRecord.state != AudioRecord.STATE_INITIALIZED) {
            audioRecord.release()
            throw AudioRecordingException("AudioRecord initialization failed")
        }

        try {
            audioRecord.startRecording()
            Log.d(TAG, "Recording started — capturing raw PCM audio")

            FileOutputStream(outputFile).use { outputStream ->
                val buffer = ByteArray(minBufferSize)
                val startTime = System.currentTimeMillis()

                // Keep recording until duration is reached or coroutine is cancelled
                while (isActive && (System.currentTimeMillis() - startTime) < durationMs) {
                    val readResult = audioRecord.read(buffer, 0, buffer.size)
                    if (readResult > 0) {
                        outputStream.write(buffer, 0, readResult)
                        
                        // Calculate max amplitude in this buffer
                        var maxAmplitude = 0
                        for (i in 0 until readResult step 2) {
                            if (i + 1 < readResult) {
                                val sample = (buffer[i].toInt() and 0xFF) or (buffer[i + 1].toInt() shl 8)
                                val amplitude = abs(sample.toShort().toInt())
                                if (amplitude > maxAmplitude) {
                                    maxAmplitude = amplitude
                                }
                            }
                        }
                        onAmplitudeChanged(maxAmplitude)
                    } else {
                        Log.w(TAG, "AudioRecord read error: $readResult")
                    }
                }
            }

            Log.d(TAG, "Recording complete — file size: ${outputFile!!.length()} bytes")
            return@withContext outputFile!!

        } catch (e: Exception) {
            Log.e(TAG, "Recording failed", e)
            throw AudioRecordingException("Failed to record audio: ${e.message}", e)
        } finally {
            try {
                audioRecord.stop()
            } catch (e: Exception) {
                // Ignore
            }
            audioRecord.release()
        }
    }

    /**
     * Deletes the temporary recording file from cache.
     */
    fun cleanup() {
        outputFile?.let { file ->
            if (file.exists()) {
                file.delete()
            }
        }
        outputFile = null
    }
}

class AudioRecordingException(
    message: String,
    cause: Throwable? = null
) : Exception(message, cause)
