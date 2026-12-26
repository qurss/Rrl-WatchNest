package com.example.data

import android.content.Context
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Build
import android.util.Base64
import java.io.File

data class RecordedVoiceClip(
    val base64: String,
    val durationMs: Long
)

/**
 * Records tiny low-bitrate mono AAC voice clips (max 10s, ~18-24 KB) so short push-to-talk
 * messages sync directly over Firestore without requiring an external storage bucket.
 */
class VoiceClipHelper(private val context: Context) {
    private var recorder: MediaRecorder? = null
    private var tempFile: File? = null
    private var recordStartMs: Long = 0L

    private var player: MediaPlayer? = null
    private var activePlayFile: File? = null

    fun startRecording(): Result<Unit> = runCatching {
        stopRecordingInternal()
        val file = File(context.cacheDir, "wn_voice_${System.currentTimeMillis()}.m4a")
        tempFile = file
        val rec = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            MediaRecorder(context)
        } else {
            @Suppress("DEPRECATION")
            MediaRecorder()
        }
        rec.apply {
            setAudioSource(MediaRecorder.AudioSource.MIC)
            setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            setAudioSamplingRate(16000)
            setAudioEncodingBitRate(16000)
            setAudioChannels(1)
            setMaxDuration(MAX_DURATION_MS)
            setOutputFile(file.absolutePath)
            prepare()
            start()
        }
        recorder = rec
        recordStartMs = System.currentTimeMillis()
    }

    fun stopRecording(): Result<RecordedVoiceClip> = runCatching {
        val elapsed = (System.currentTimeMillis() - recordStartMs).coerceIn(0L, MAX_DURATION_MS.toLong())
        val file = tempFile ?: error("Ses kaydı bulunamadı.")
        stopRecordingInternal()
        require(elapsed >= 400L && file.exists() && file.length() > 100L) {
            file.delete()
            "Sesli mesaj çok kısa (en az 0.5 sn basılı tutun)."
        }
        val bytes = file.readBytes()
        file.delete()
        val encoded = Base64.encodeToString(bytes, Base64.NO_WRAP)
        require(encoded.length <= MAX_BASE64_LENGTH) {
            "Sesli mesaj boyutu sınırı aştı; daha kısa kaydedin."
        }
        RecordedVoiceClip(base64 = encoded, durationMs = elapsed)
    }

    fun cancelRecording() {
        stopRecordingInternal()
        tempFile?.delete()
        tempFile = null
    }

    private fun stopRecordingInternal() {
        recorder?.let { rec ->
            runCatching { rec.stop() }
            runCatching { rec.release() }
        }
        recorder = null
    }

    fun playBase64Clip(clipBase64: String, onFinished: () -> Unit): Result<Unit> = runCatching {
        stopPlayback()
        val bytes = Base64.decode(clipBase64, Base64.DEFAULT)
        val file = File(context.cacheDir, "wn_play_${System.currentTimeMillis()}.m4a")
        file.writeBytes(bytes)
        activePlayFile = file
        player = MediaPlayer().apply {
            setDataSource(file.absolutePath)
            setOnCompletionListener {
                stopPlayback()
                onFinished()
            }
            setOnErrorListener { _, _, _ ->
                stopPlayback()
                onFinished()
                true
            }
            prepare()
            start()
        }
    }

    fun stopPlayback() {
        player?.let { mp ->
            runCatching { mp.stop() }
            runCatching { mp.release() }
        }
        player = null
        activePlayFile?.delete()
        activePlayFile = null
    }

    fun releaseAll() {
        cancelRecording()
        stopPlayback()
    }

    companion object {
        const val MAX_DURATION_MS = 10_000
        const val MAX_BASE64_LENGTH = 78_000
    }
}
