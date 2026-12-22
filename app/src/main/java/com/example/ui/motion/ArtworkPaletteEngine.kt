package com.example.ui.motion

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.LruCache
import androidx.compose.animation.animateColorAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import com.example.data.mediastore.ABIR_AUDIO_ART_SCHEME
import com.example.data.mediastore.loadAudioArtworkBitmap
import com.example.ui.theme.AbirGlassPalette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Dynamic Artwork Background Engine (Theme-aware Motion Renderer)
 *
 * Lightweight, zero-dependency dominant color sampler with an in-memory LRU cache.
 * - Extracts dominant & complementary accent hues from a tiny downsampled bitmap (max 32px).
 * - Never allocates large temporary bitmaps or blocks the UI thread.
 * - Respects Dark Mode & White Mode contrast and preserves the user's selected Liquid Glow accent.
 */
@Immutable
data class ArtworkColorSeed(
    val dominant: Color,
    val secondary: Color,
    val isExtracted: Boolean
)

@Immutable
data class DynamicPlayerBackground(
    val gradientColors: List<Color>,
    val glowColor: Color,
    val scrimBrush: Brush,
    val derivedAccentHint: Color
)

private const val MAX_ARTWORK_CACHE_ENTRIES = 64
private val artworkPaletteCache = object : LruCache<String, ArtworkColorSeed>(MAX_ARTWORK_CACHE_ENTRIES) {}

/**
 * Extracts dominant + complementary color seeds from a sampled bitmap.
 * Pure pixel bucket logic — fast, deterministic, and safe on low-end devices.
 */
fun sampleDominantColorsFromPixels(pixels: IntArray): ArtworkColorSeed? {
    if (pixels.isEmpty()) return null
    val bucketCounts = HashMap<Int, Int>(32)
    val bucketSumR = HashMap<Int, Long>(32)
    val bucketSumG = HashMap<Int, Long>(32)
    val bucketSumB = HashMap<Int, Long>(32)

    for (argb in pixels) {
        val alpha = (argb ushr 24) and 0xFF
        if (alpha < 140) continue
        val r = (argb ushr 16) and 0xFF
        val g = (argb ushr 8) and 0xFF
        val b = argb and 0xFF

        val maxC = maxOf(r, maxOf(g, b))
        val minC = minOf(r, minOf(g, b))
        val sat = if (maxC == 0) 0f else (maxC - minC).toFloat() / maxC.toFloat()
        val lum = (0.299f * r + 0.587f * g + 0.114f * b) / 255f

        // Skip near-pure black/white noise so backgrounds carry pleasing artwork tone
        val weight = when {
            lum < 0.08f || lum > 0.94f -> 0
            sat > 0.35f -> 3
            sat > 0.16f -> 2
            else -> 1
        }
        if (weight == 0) continue

        // Quantize to 4-bit per channel (16x16x16 buckets) for clean clustering
        val key = ((r ushr 4) shl 8) or ((g ushr 4) shl 4) or (b ushr 4)
        bucketCounts[key] = (bucketCounts[key] ?: 0) + weight
        bucketSumR[key] = (bucketSumR[key] ?: 0L) + r.toLong() * weight
        bucketSumG[key] = (bucketSumG[key] ?: 0L) + g.toLong() * weight
        bucketSumB[key] = (bucketSumB[key] ?: 0L) + b.toLong() * weight
    }

    if (bucketCounts.isEmpty()) return null
    val ranked = bucketCounts.entries.sortedByDescending { it.value }
    fun colorForBucket(key: Int): Color {
        val count = bucketCounts[key]?.coerceAtLeast(1) ?: 1
        val r = (bucketSumR[key]!! / count).toInt().coerceIn(0, 255)
        val g = (bucketSumG[key]!! / count).toInt().coerceIn(0, 255)
        val b = (bucketSumB[key]!! / count).toInt().coerceIn(0, 255)
        return Color(r, g, b)
    }

    val dominant = colorForBucket(ranked[0].key)
    val secondaryKey = ranked.drop(1).firstOrNull { entry ->
        val candidate = colorForBucket(entry.key)
        val dr = candidate.red - dominant.red
        val dg = candidate.green - dominant.green
        val db = candidate.blue - dominant.blue
        (dr * dr + dg * dg + db * db) > 0.05f
    }?.key

    val secondary = if (secondaryKey != null) {
        colorForBucket(secondaryKey)
    } else {
        lerp(dominant, if (dominant.luminance() > 0.5f) Color(0xFF1F2433) else Color(0xFFCBD5F5), 0.35f)
    }
    return ArtworkColorSeed(dominant = dominant, secondary = secondary, isExtracted = true)
}

/**
 * Generates a readable, theme-aware background palette from an artwork seed while
 * preserving the user's configured accent color.
 */
fun buildThemeAwareArtworkColors(
    seed: ArtworkColorSeed?,
    palette: AbirGlassPalette
): Triple<Color, Color, Color> {
    if (seed == null || !seed.isExtracted) {
        return Triple(
            palette.accent.copy(alpha = if (palette.isDark) 0.16f else 0.09f),
            palette.secondaryBackground,
            palette.background
        )
    }
    return if (palette.isDark) {
        val top = lerp(palette.background, seed.dominant, 0.30f).copy(alpha = 1f)
        val mid = lerp(palette.secondaryBackground, seed.secondary, 0.18f).copy(alpha = 1f)
        val bottom = palette.background
        Triple(top, mid, bottom)
    } else {
        val top = lerp(palette.background, seed.dominant, 0.17f).copy(alpha = 1f)
        val mid = lerp(palette.secondaryBackground, seed.secondary, 0.10f).copy(alpha = 1f)
        val bottom = palette.background
        Triple(top, mid, bottom)
    }
}

private suspend fun extractArtworkSeedCached(
    context: Context,
    artworkUri: String?
): ArtworkColorSeed? {
    if (artworkUri.isNullOrBlank()) return null
    artworkPaletteCache.get(artworkUri)?.let { return it }

    return withContext(Dispatchers.IO) {
        val bitmap: Bitmap? = runCatching {
            val uri = Uri.parse(artworkUri)
            if (uri.scheme == ABIR_AUDIO_ART_SCHEME) {
                loadAudioArtworkBitmap(context, uri, maxSize = 48)
            } else {
                val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, boundsOpts)
                }
                val maxDim = maxOf(boundsOpts.outWidth, boundsOpts.outHeight).coerceAtLeast(1)
                var sample = 1
                while (maxDim / (sample * 2) >= 32) {
                    sample *= 2
                }
                val decodeOpts = BitmapFactory.Options().apply {
                    inSampleSize = sample
                    inPreferredConfig = Bitmap.Config.ARGB_8888
                }
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, decodeOpts)
                }
            }
        }.getOrNull()

        if (bitmap == null) return@withContext null
        try {
            val scaled = if (bitmap.width > 32 || bitmap.height > 32) {
                Bitmap.createScaledBitmap(bitmap, 24, 24, true)
            } else bitmap
            val pixels = IntArray(scaled.width * scaled.height)
            scaled.getPixels(pixels, 0, scaled.width, 0, 0, scaled.width, scaled.height)
            val result = sampleDominantColorsFromPixels(pixels)
            if (scaled !== bitmap) scaled.recycle()
            if (result != null) {
                artworkPaletteCache.put(artworkUri, result)
            }
            result
        } finally {
            bitmap.recycle()
        }
    }
}

/**
 * Remembers and smoothly animates the dynamic artwork-derived background palette
 * synchronized with AUMS palette morph timing.
 */
@Composable
fun rememberDynamicArtworkBackground(
    artworkUri: String?,
    palette: AbirGlassPalette,
    reduceMotion: Boolean
): DynamicPlayerBackground {
    val context = LocalContext.current
    var seed by remember(artworkUri) {
        mutableStateOf(artworkUri?.let { artworkPaletteCache.get(it) })
    }

    LaunchedEffect(artworkUri) {
        if (artworkUri.isNullOrBlank()) {
            seed = null
        } else if (seed == null) {
            seed = extractArtworkSeedCached(context, artworkUri)
        }
    }

    val (targetTop, targetMid, targetBottom) = remember(seed, palette) {
        buildThemeAwareArtworkColors(seed, palette)
    }
    val targetGlow = remember(seed, palette) {
        val base = seed?.dominant ?: palette.accent
        base.copy(alpha = if (palette.isDark) 0.24f else 0.14f)
    }

    val colorSpec = AumsMotionSpecs.paletteColorSpec(reduceMotion)
    val top by animateColorAsState(targetTop, colorSpec, label = "aumsBgTop")
    val mid by animateColorAsState(targetMid, colorSpec, label = "aumsBgMid")
    val bottom by animateColorAsState(targetBottom, colorSpec, label = "aumsBgBottom")
    val glow by animateColorAsState(targetGlow, colorSpec, label = "aumsBgGlow")

    val gradientColors = remember(top, mid, bottom) { listOf(top, mid, bottom) }
    val brush = remember(gradientColors) { Brush.verticalGradient(gradientColors) }
    val derivedAccentHint = remember(seed, palette.accent) {
        seed?.dominant ?: palette.accent
    }

    return remember(gradientColors, glow, brush, derivedAccentHint) {
        DynamicPlayerBackground(
            gradientColors = gradientColors,
            glowColor = glow,
            scrimBrush = brush,
            derivedAccentHint = derivedAccentHint
        )
    }
}
