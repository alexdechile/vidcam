package com.vidcam.desktop

import com.vidcam.app.audio.VoiceoverProcessor
import com.vidcam.app.audio.WavFile
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.atomic.AtomicBoolean
import javax.sound.sampled.AudioFormat
import javax.sound.sampled.AudioSystem
import javax.sound.sampled.DataLine
import javax.sound.sampled.TargetDataLine
import kotlin.math.sqrt

/**
 * Grabador de voz en off para Linux usando `javax.sound.sampled.TargetDataLine`
 * a 48 kHz PCM mono 16-bit (mismo formato que Android para compartir `VoiceoverProcessor`).
 */
class DesktopVoiceRecorder {
    private val recording = AtomicBoolean(false)
    private var line: TargetDataLine? = null
    private var worker: Thread? = null
    private val pcmBuffer = ByteArrayOutputStream()

    val isRecording: Boolean
        get() = recording.get()

    fun start(onLevel: (Float) -> Unit): Result<Unit> {
        if (recording.get()) return Result.success(Unit)
        val format = AudioFormat(
            VoiceoverProcessor.SAMPLE_RATE.toFloat(),
            16,
            1,
            true,
            false,
        )
        val info = DataLine.Info(TargetDataLine::class.java, format)
        if (!AudioSystem.isLineSupported(info)) {
            return Result.failure(IllegalStateException("No se detectó un micrófono compatible (48 kHz mono)"))
        }
        return try {
            val targetLine = (AudioSystem.getLine(info) as TargetDataLine).apply {
                open(format)
                start()
            }
            line = targetLine
            pcmBuffer.reset()
            recording.set(true)

            worker = Thread({
                val chunk = ByteArray(1920) // ~20 ms a 48 kHz mono 16-bit
                while (recording.get()) {
                    val read = targetLine.read(chunk, 0, chunk.size)
                    if (read > 0) {
                        synchronized(pcmBuffer) {
                            pcmBuffer.write(chunk, 0, read)
                        }
                        onLevel(computeRmsLevel(chunk, read))
                    }
                }
                onLevel(0f)
            }, "vidcam-desktop-voice").apply {
                isDaemon = true
                start()
            }
            Result.success(Unit)
        } catch (e: Exception) {
            recording.set(false)
            Result.failure(e)
        }
    }

    fun stopAndSave(outWav: File): Long {
        if (!recording.getAndSet(false)) return 0L
        runCatching { line?.stop() }
        runCatching { line?.close() }
        runCatching { worker?.join(1_000L) }
        line = null
        worker = null

        val rawBytes = synchronized(pcmBuffer) { pcmBuffer.toByteArray() }
        val sampleCount = rawBytes.size / 2
        if (sampleCount <= 0) return 0L

        val samples = ShortArray(sampleCount)
        ByteBuffer.wrap(rawBytes).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer().get(samples)
        WavFile.write(outWav, samples, VoiceoverProcessor.SAMPLE_RATE)
        return (sampleCount * 1000L) / VoiceoverProcessor.SAMPLE_RATE
    }

    fun cancel() {
        recording.set(false)
        runCatching { line?.stop() }
        runCatching { line?.close() }
        line = null
        worker = null
    }

    private fun computeRmsLevel(bytes: ByteArray, length: Int): Float {
        val samples = length / 2
        if (samples <= 0) return 0f
        var sumSq = 0.0
        var i = 0
        while (i + 1 < length) {
            val lo = bytes[i].toInt() and 0xFF
            val hi = bytes[i + 1].toInt()
            val sample = ((hi shl 8) or lo).toShort().toDouble() / 32768.0
            sumSq += sample * sample
            i += 2
        }
        val rms = sqrt(sumSq / samples)
        return (rms * 3.5).toFloat().coerceIn(0f, 1f)
    }
}
