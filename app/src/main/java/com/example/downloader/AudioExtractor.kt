package com.example.downloader

import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMuxer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.nio.ByteBuffer

object AudioExtractor {

    /**
     * Extracts the audio track from a local video file into an M4A/AAC audio container
     * using Android's native MediaExtractor and MediaMuxer without re-encoding loss.
     */
    suspend fun extractAudioTrack(
        inputVideoFile: File,
        outputAudioFile: File,
        onProgress: suspend (Int) -> Unit = {}
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val extractor = MediaExtractor()
            var muxer: MediaMuxer? = null
            try {
                extractor.setDataSource(inputVideoFile.absolutePath)
                var audioTrackIndex = -1
                var audioFormat: MediaFormat? = null

                for (i in 0 until extractor.trackCount) {
                    val format = extractor.getTrackFormat(i)
                    val mime = format.getString(MediaFormat.KEY_MIME).orEmpty()
                    if (mime.startsWith("audio/")) {
                        audioTrackIndex = i
                        audioFormat = format
                        break
                    }
                }

                if (audioTrackIndex < 0 || audioFormat == null) {
                    throw IllegalStateException("No audio track found in source video")
                }

                extractor.selectTrack(audioTrackIndex)
                val durationUs = if (audioFormat.containsKey(MediaFormat.KEY_DURATION)) {
                    audioFormat.getLong(MediaFormat.KEY_DURATION).coerceAtLeast(1L)
                } else {
                    1L
                }

                outputAudioFile.parentFile?.mkdirs()
                if (outputAudioFile.exists()) outputAudioFile.delete()

                muxer = MediaMuxer(
                    outputAudioFile.absolutePath,
                    MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4
                )
                val muxerTrackIndex = muxer.addTrack(audioFormat)
                muxer.start()

                val bufferSize = if (audioFormat.containsKey(MediaFormat.KEY_MAX_INPUT_SIZE)) {
                    audioFormat.getInteger(MediaFormat.KEY_MAX_INPUT_SIZE).coerceIn(64 * 1024, 512 * 1024)
                } else {
                    256 * 1024
                }

                val buffer = ByteBuffer.allocate(bufferSize)
                val bufferInfo = android.media.MediaCodec.BufferInfo()
                var lastPct = -1

                while (true) {
                    val sampleSize = extractor.readSampleData(buffer, 0)
                    if (sampleSize < 0) {
                        bufferInfo.size = 0
                        break
                    }
                    bufferInfo.offset = 0
                    bufferInfo.size = sampleSize
                    bufferInfo.presentationTimeUs = extractor.sampleTime
                    bufferInfo.flags = extractor.sampleFlags

                    muxer.writeSampleData(muxerTrackIndex, buffer, bufferInfo)
                    extractor.advance()

                    val pct = ((bufferInfo.presentationTimeUs * 100L) / durationUs)
                        .toInt()
                        .coerceIn(0, 99)
                    if (pct != lastPct && pct % 5 == 0) {
                        lastPct = pct
                        onProgress(pct)
                    }
                }
                onProgress(100)
                outputAudioFile
            } finally {
                runCatching { muxer?.stop() }
                runCatching { muxer?.release() }
                runCatching { extractor.release() }
            }
        }
    }
}
