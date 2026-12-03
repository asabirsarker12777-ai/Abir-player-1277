package com.example.player

import android.content.Context
import android.os.Handler
import androidx.annotation.OptIn
import androidx.media3.common.MimeTypes
import androidx.media3.common.util.UnstableApi
import androidx.media3.decoder.ffmpeg.FfmpegAudioRenderer
import androidx.media3.decoder.ffmpeg.FfmpegLibrary
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.Renderer
import androidx.media3.exoplayer.audio.AudioRendererEventListener
import androidx.media3.exoplayer.audio.AudioSink
import androidx.media3.exoplayer.mediacodec.MediaCodecInfo
import androidx.media3.exoplayer.mediacodec.MediaCodecSelector
import androidx.media3.extractor.DefaultExtractorsFactory
import androidx.media3.extractor.ts.AdtsExtractor
import androidx.media3.extractor.ts.DefaultTsPayloadReaderFactory

@OptIn(UnstableApi::class)
class AbirRenderersFactory(
    context: Context,
    private val preferSoftwareAudio: Boolean = false
) : DefaultRenderersFactory(context) {

    init {
        setEnableDecoderFallback(true)
        // Keep video on hardware/fallback MediaCodec; audio explicitly integrates FfmpegAudioRenderer below.
        setExtensionRendererMode(EXTENSION_RENDERER_MODE_OFF)
        setMediaCodecSelector(object : MediaCodecSelector {
            override fun getDecoderInfos(
                mimeType: String,
                requiresSecureDecoder: Boolean,
                requiresTunnelingDecoder: Boolean
            ): List<MediaCodecInfo> {
                if (isFfmpegAvailableSafe() &&
                    shouldPreferFfmpegForMime(mimeType) &&
                    supportsFfmpegFormatSafe(mimeType)
                ) {
                    return emptyList()
                }
                return MediaCodecSelector.DEFAULT.getDecoderInfos(
                    mimeType,
                    requiresSecureDecoder,
                    requiresTunnelingDecoder
                )
            }
        })
    }

    override fun buildAudioRenderers(
        context: Context,
        extensionRendererMode: Int,
        mediaCodecSelector: MediaCodecSelector,
        enableDecoderFallback: Boolean,
        audioSink: AudioSink,
        eventHandler: Handler,
        eventListener: AudioRendererEventListener,
        out: ArrayList<Renderer>
    ) {
        super.buildAudioRenderers(
            context,
            extensionRendererMode,
            mediaCodecSelector,
            enableDecoderFallback,
            audioSink,
            eventHandler,
            eventListener,
            out
        )
        if (isFfmpegAvailableSafe()) {
            runCatching {
                val ffmpegRenderer = FfmpegAudioRenderer(eventHandler, eventListener, audioSink)
                if (preferSoftwareAudio) {
                    out.add(0, ffmpegRenderer)
                } else {
                    out.add(ffmpegRenderer)
                }
            }
        }
    }

    companion object {
        private val SOFTWARE_AUDIO_PRIORITY_MIMES = setOf(
            MimeTypes.AUDIO_AC3,
            MimeTypes.AUDIO_E_AC3,
            MimeTypes.AUDIO_E_AC3_JOC,
            MimeTypes.AUDIO_DTS,
            MimeTypes.AUDIO_DTS_HD,
            MimeTypes.AUDIO_DTS_X,
            MimeTypes.AUDIO_TRUEHD,
            "audio/mlp",
            MimeTypes.AUDIO_ALAC,
            MimeTypes.AUDIO_MPEG_L1,
            MimeTypes.AUDIO_MPEG_L2
        ).mapTo(hashSetOf()) { it.lowercase(java.util.Locale.ROOT) }

        fun shouldPreferFfmpegForMime(mimeType: String?): Boolean {
            if (mimeType.isNullOrBlank()) return false
            return SOFTWARE_AUDIO_PRIORITY_MIMES.contains(mimeType.lowercase(java.util.Locale.ROOT))
        }

        fun isFfmpegAvailableSafe(): Boolean = runCatching { FfmpegLibrary.isAvailable() }.getOrDefault(false)

        private fun supportsFfmpegFormatSafe(mimeType: String): Boolean =
            runCatching { FfmpegLibrary.supportsFormat(mimeType) }.getOrDefault(false)
    }
}

@OptIn(UnstableApi::class)
fun buildAbirExtractorsFactory(): DefaultExtractorsFactory {
    return DefaultExtractorsFactory()
        .setConstantBitrateSeekingEnabled(true)
        .setTsExtractorFlags(
            DefaultTsPayloadReaderFactory.FLAG_ALLOW_NON_IDR_KEYFRAMES or
                DefaultTsPayloadReaderFactory.FLAG_DETECT_ACCESS_UNITS or
                DefaultTsPayloadReaderFactory.FLAG_ENABLE_HDMV_DTS_AUDIO_STREAMS
        )
        .setAdtsExtractorFlags(AdtsExtractor.FLAG_ENABLE_CONSTANT_BITRATE_SEEKING)
}
