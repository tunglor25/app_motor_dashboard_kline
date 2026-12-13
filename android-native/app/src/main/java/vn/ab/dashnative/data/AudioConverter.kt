package vn.ab.dashnative.data

import android.content.Context
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.roundToInt

private const val TARGET_SAMPLE_RATE = 16000
private const val MAX_DURATION_SEC = 20
private const val CODEC_TIMEOUT_US = 10_000L

/**
 * Decodes whatever audio file the user picks (mp3/aac/wav/...) down to a WAV
 * blob matching what the firmware expects: 16kHz mono 16-bit PCM (see
 * I2S_SAMPLE_RATE=16000 / SetChannels(1) in AirBlade_Dashboard.ino). Built on
 * framework MediaExtractor/MediaCodec rather than a third-party library, since
 * that's the only decoder available on-device without adding a new dependency.
 */
object AudioConverter {

    suspend fun convertToBootWav(context: Context, uri: Uri): ByteArray = withContext(Dispatchers.Default) {
        val decoded = decodeToPcm16(context, uri)
        val mono = if (decoded.channelCount > 1) downmixToMono(decoded.samples, decoded.channelCount) else decoded.samples
        val resampled = if (decoded.sampleRate != TARGET_SAMPLE_RATE) {
            resampleLinear(mono, decoded.sampleRate, TARGET_SAMPLE_RATE)
        } else {
            mono
        }
        val trimmed = trimToMaxDuration(resampled, TARGET_SAMPLE_RATE, MAX_DURATION_SEC)
        buildWavFile(trimmed, TARGET_SAMPLE_RATE)
    }

    private class DecodedPcm(val samples: ShortArray, val sampleRate: Int, val channelCount: Int)

    private fun decodeToPcm16(context: Context, uri: Uri): DecodedPcm {
        val extractor = MediaExtractor()
        context.contentResolver.openFileDescriptor(uri, "r")?.use { pfd ->
            extractor.setDataSource(pfd.fileDescriptor)
        } ?: throw IllegalArgumentException("Khong mo duoc file da chon")

        var trackIndex = -1
        var format: MediaFormat? = null
        for (i in 0 until extractor.trackCount) {
            val f = extractor.getTrackFormat(i)
            val mime = f.getString(MediaFormat.KEY_MIME) ?: continue
            if (mime.startsWith("audio/")) {
                trackIndex = i
                format = f
                break
            }
        }
        if (trackIndex < 0 || format == null) {
            extractor.release()
            throw IllegalArgumentException("File khong co track audio")
        }
        extractor.selectTrack(trackIndex)

        val mime = format.getString(MediaFormat.KEY_MIME)!!
        var sampleRate = format.getInteger(MediaFormat.KEY_SAMPLE_RATE)
        var channelCount = format.getInteger(MediaFormat.KEY_CHANNEL_COUNT)

        val codec = MediaCodec.createDecoderByType(mime)
        codec.configure(format, null, null, 0)
        codec.start()

        val output = ByteArrayOutputStream()
        val bufferInfo = MediaCodec.BufferInfo()
        var sawInputEOS = false
        var sawOutputEOS = false

        try {
            while (!sawOutputEOS) {
                if (!sawInputEOS) {
                    val inputIndex = codec.dequeueInputBuffer(CODEC_TIMEOUT_US)
                    if (inputIndex >= 0) {
                        val inputBuffer = codec.getInputBuffer(inputIndex)!!
                        val sampleSize = extractor.readSampleData(inputBuffer, 0)
                        if (sampleSize < 0) {
                            codec.queueInputBuffer(inputIndex, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                            sawInputEOS = true
                        } else {
                            codec.queueInputBuffer(inputIndex, 0, sampleSize, extractor.sampleTime, 0)
                            extractor.advance()
                        }
                    }
                }

                val outputIndex = codec.dequeueOutputBuffer(bufferInfo, CODEC_TIMEOUT_US)
                if (outputIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                    // Bo giai ma co the bao khac voi format ban dau cua extractor --
                    // dung gia tri that su nay de resample dung.
                    val newFormat = codec.outputFormat
                    sampleRate = newFormat.getInteger(MediaFormat.KEY_SAMPLE_RATE)
                    channelCount = newFormat.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
                } else if (outputIndex >= 0) {
                    if (bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) {
                        sawOutputEOS = true
                    }
                    if (bufferInfo.size > 0) {
                        val outputBuffer = codec.getOutputBuffer(outputIndex)!!
                        outputBuffer.position(bufferInfo.offset)
                        outputBuffer.limit(bufferInfo.offset + bufferInfo.size)
                        val chunk = ByteArray(bufferInfo.size)
                        outputBuffer.get(chunk)
                        output.write(chunk)
                    }
                    codec.releaseOutputBuffer(outputIndex, false)
                }
            }
        } finally {
            codec.stop()
            codec.release()
            extractor.release()
        }

        val bytes = output.toByteArray()
        val shorts = ShortArray(bytes.size / 2)
        ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer().get(shorts)
        return DecodedPcm(shorts, sampleRate, channelCount)
    }

    private fun downmixToMono(samples: ShortArray, channelCount: Int): ShortArray {
        val frameCount = samples.size / channelCount
        val mono = ShortArray(frameCount)
        for (i in 0 until frameCount) {
            var sum = 0
            for (c in 0 until channelCount) sum += samples[i * channelCount + c]
            mono[i] = (sum / channelCount).toShort()
        }
        return mono
    }

    // Resample don gian bang noi suy tuyen tinh -- du chat luong cho 1 doan
    // jingle ngan phat qua loa dan rung nho, khong can thu vien resample rieng.
    private fun resampleLinear(samples: ShortArray, fromRate: Int, toRate: Int): ShortArray {
        if (samples.isEmpty() || fromRate == toRate) return samples
        val outLength = ((samples.size.toLong() * toRate) / fromRate).toInt()
        val out = ShortArray(outLength)
        val ratio = fromRate.toDouble() / toRate
        for (i in 0 until outLength) {
            val srcPos = i * ratio
            val srcIndex = srcPos.toInt()
            val frac = srcPos - srcIndex
            val s0 = samples[srcIndex.coerceIn(0, samples.size - 1)]
            val s1 = samples[(srcIndex + 1).coerceIn(0, samples.size - 1)]
            out[i] = (s0 + (s1 - s0) * frac).roundToInt().toShort()
        }
        return out
    }

    private fun trimToMaxDuration(samples: ShortArray, sampleRate: Int, maxSec: Int): ShortArray {
        val maxSamples = sampleRate * maxSec
        return if (samples.size > maxSamples) samples.copyOf(maxSamples) else samples
    }

    private fun buildWavFile(samples: ShortArray, sampleRate: Int): ByteArray {
        val dataSize = samples.size * 2
        val out = ByteArray(44 + dataSize)
        val header = ByteBuffer.wrap(out, 0, 44).order(ByteOrder.LITTLE_ENDIAN)
        header.put("RIFF".toByteArray(Charsets.US_ASCII))
        header.putInt(36 + dataSize)
        header.put("WAVE".toByteArray(Charsets.US_ASCII))
        header.put("fmt ".toByteArray(Charsets.US_ASCII))
        header.putInt(16) // kich thuoc chunk fmt (PCM)
        header.putShort(1.toShort()) // audio format = PCM
        header.putShort(1.toShort()) // so kenh = mono
        header.putInt(sampleRate)
        header.putInt(sampleRate * 2) // byte rate = sampleRate * channels(1) * bytesPerSample(2)
        header.putShort(2.toShort()) // block align = channels(1) * bytesPerSample(2)
        header.putShort(16.toShort()) // bits per sample
        header.put("data".toByteArray(Charsets.US_ASCII))
        header.putInt(dataSize)

        val pcmBuffer = ByteBuffer.wrap(out, 44, dataSize).order(ByteOrder.LITTLE_ENDIAN)
        for (s in samples) pcmBuffer.putShort(s)
        return out
    }
}
