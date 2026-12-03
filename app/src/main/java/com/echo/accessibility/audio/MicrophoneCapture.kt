package com.echo.accessibility.audio

import android.annotation.SuppressLint
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.os.Build
import android.os.SystemClock
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive

internal class MicrophoneUnavailable : Exception()

internal object MicrophoneCapture {
    private const val CHANNELS = AudioFormat.CHANNEL_IN_MONO
    private const val ENCODING = AudioFormat.ENCODING_PCM_16BIT

    @SuppressLint("MissingPermission") // ListeningService verifies the permission before starting capture.
    suspend fun collect(
        onStarted: suspend () -> Unit,
        onWindow: suspend (ShortArray) -> Unit,
    ) {
        val sampleRate = YamnetClassifier.SAMPLE_RATE
        val minimum = AudioRecord.getMinBufferSize(sampleRate, CHANNELS, ENCODING)
        if (minimum <= 0) throw MicrophoneUnavailable()

        val record = AudioRecord(
            MediaRecorder.AudioSource.MIC,
            sampleRate,
            CHANNELS,
            ENCODING,
            maxOf(minimum, YamnetClassifier.WINDOW_SAMPLES * Short.SIZE_BYTES * 2),
        )
        try {
            if (record.state != AudioRecord.STATE_INITIALIZED) throw MicrophoneUnavailable()
            record.startRecording()
            if (record.recordingState != AudioRecord.RECORDSTATE_RECORDING) throw MicrophoneUnavailable()

            onStarted()
            val samples = ShortArray(YamnetClassifier.WINDOW_SAMPLES)
            var filled = 0
            var checkConfigurationAt = SystemClock.elapsedRealtime() + 1_000
            while (true) {
                currentCoroutineContext().ensureActive()
                val now = SystemClock.elapsedRealtime()
                if (now >= checkConfigurationAt) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q &&
                        record.activeRecordingConfiguration?.isClientSilenced == true
                    ) {
                        throw MicrophoneUnavailable()
                    }
                    checkConfigurationAt = now + 1_000
                }

                val read = record.read(samples, filled, samples.size - filled, AudioRecord.READ_NON_BLOCKING)
                if (read < 0) throw MicrophoneUnavailable()
                if (read == 0) {
                    delay(20)
                    continue
                }
                filled += read
                if (filled == samples.size) {
                    onWindow(samples)
                    samples.copyInto(samples, startIndex = YamnetClassifier.HOP_SAMPLES)
                    filled -= YamnetClassifier.HOP_SAMPLES
                }
            }
        } finally {
            try {
                if (record.recordingState == AudioRecord.RECORDSTATE_RECORDING) record.stop()
            } finally {
                record.release()
            }
        }
    }
}
