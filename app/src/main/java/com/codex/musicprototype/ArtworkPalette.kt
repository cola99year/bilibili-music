package com.codex.musicprototype

import android.content.Context
import android.graphics.Bitmap
import android.graphics.drawable.BitmapDrawable
import androidx.compose.ui.graphics.Color
import androidx.core.graphics.ColorUtils
import androidx.core.graphics.drawable.toBitmap
import androidx.palette.graphics.Palette
import coil.ImageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

data class PlayerArtworkPalette(
    val backgroundTop: Color,
    val backgroundMid: Color,
    val backgroundBottom: Color,
    val accent: Color,
    val glow: Color,
    val primaryContent: Color,
    val secondaryContent: Color
) {
    companion object {
        fun fallback(darkTheme: Boolean): PlayerArtworkPalette = if (darkTheme) {
            PlayerArtworkPalette(
                backgroundTop = Color(0xFF214C42),
                backgroundMid = Color(0xFF11181A),
                backgroundBottom = Color(0xFF090B0E),
                accent = Color(0xFF78DFC0),
                glow = Color(0xFF2C7D68),
                primaryContent = Color.White,
                secondaryContent = Color.White.copy(alpha = 0.72f)
            )
        } else {
            PlayerArtworkPalette(
                backgroundTop = Color(0xFFF2C9DD),
                backgroundMid = Color(0xFFE8B8D0),
                backgroundBottom = Color(0xFFD698BA),
                accent = Color(0xFFB5487E),
                glow = Color(0xFFE59ABD),
                primaryContent = Color(0xFF181A1F),
                secondaryContent = Color(0xCC181A1F)
            )
        }
    }
}

object ArtworkPaletteProvider {
    private const val CACHE_CAPACITY = 64
    private val paletteCache = object : LinkedHashMap<String, PlayerArtworkPalette>(CACHE_CAPACITY, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, PlayerArtworkPalette>?): Boolean {
            return size > CACHE_CAPACITY
        }
    }

    suspend fun warmPlayerPalette(
        context: Context,
        imageLoader: ImageLoader,
        coverUrl: String?,
        darkTheme: Boolean
    ) {
        playerPalette(
            context = context,
            imageLoader = imageLoader,
            coverUrl = coverUrl,
            darkTheme = darkTheme
        )
    }

    fun cachedPlayerPalette(
        coverUrl: String?,
        darkTheme: Boolean
    ): PlayerArtworkPalette? {
        if (coverUrl.isNullOrBlank()) return null
        return synchronized(paletteCache) {
            paletteCache[cacheKey(coverUrl, darkTheme)]
        }
    }

    suspend fun playerPalette(
        context: Context,
        imageLoader: ImageLoader,
        coverUrl: String?,
        darkTheme: Boolean
    ): PlayerArtworkPalette {
        val fallback = PlayerArtworkPalette.fallback(darkTheme)
        if (coverUrl.isNullOrBlank()) return fallback
        val cacheKey = cacheKey(coverUrl, darkTheme)
        val cached = synchronized(paletteCache) { paletteCache[cacheKey] }
        if (cached != null) return cached
        val generated = withContext(Dispatchers.IO) {
            val bitmap = loadBitmap(context, imageLoader, coverUrl) ?: return@withContext fallback
            buildPlayerPalette(bitmap, darkTheme)
        }
        synchronized(paletteCache) {
            paletteCache[cacheKey] = generated
        }
        return generated
    }

    private fun cacheKey(
        coverUrl: String,
        darkTheme: Boolean
    ): String = "${darkTheme}_$coverUrl"

    private suspend fun loadBitmap(
        context: Context,
        imageLoader: ImageLoader,
        coverUrl: String
    ): Bitmap? {
        val result = imageLoader.execute(
            ImageRequest.Builder(context)
                .data(coverUrl)
                .allowHardware(false)
                .build()
        ) as? SuccessResult ?: return null
        val drawable = result.drawable
        return (drawable as? BitmapDrawable)?.bitmap
            ?: drawable.toBitmap(config = Bitmap.Config.ARGB_8888)
    }

    private fun buildPlayerPalette(
        bitmap: Bitmap,
        darkTheme: Boolean
    ): PlayerArtworkPalette {
        val palette = Palette.from(bitmap)
            .maximumColorCount(24)
            .resizeBitmapArea(14_400)
            .generate()
        val averageColor = sampledAverageColor(bitmap)
        val backgroundSwatch = selectBackgroundSwatch(palette, darkTheme)
        val accentSwatch = selectAccentSwatch(palette, backgroundSwatch)
        val baseRgb = tuneBackgroundColor(backgroundSwatch?.rgb ?: averageColor, darkTheme)
        val accentRgb = tuneAccentColor(accentSwatch?.rgb ?: backgroundSwatch?.rgb ?: averageColor, darkTheme)
        val topRgb = tuneTopColor(
            ColorUtils.blendARGB(baseRgb, accentRgb, if (darkTheme) 0.34f else 0.28f),
            darkTheme
        )
        val midRgb = ColorUtils.blendARGB(baseRgb, accentRgb, if (darkTheme) 0.10f else 0.08f)
        val bottomRgb = tuneBottomColor(
            ColorUtils.blendARGB(baseRgb, android.graphics.Color.BLACK, if (darkTheme) 0.54f else 0.18f),
            darkTheme
        )
        val accentDisplayRgb = tuneDisplayAccent(accentRgb, darkTheme)
        val glowRgb = ColorUtils.blendARGB(topRgb, accentDisplayRgb, if (darkTheme) 0.58f else 0.44f)
        val useDarkContent = ColorUtils.calculateLuminance(midRgb) > if (darkTheme) 0.34 else 0.58
        val primaryContent = if (useDarkContent) Color(0xFF171A20) else Color.White
        val secondaryContent = if (useDarkContent) {
            Color(0xCC171A20)
        } else {
            Color.White.copy(alpha = 0.72f)
        }
        return PlayerArtworkPalette(
            backgroundTop = Color(topRgb),
            backgroundMid = Color(midRgb),
            backgroundBottom = Color(bottomRgb),
            accent = Color(accentDisplayRgb),
            glow = Color(glowRgb),
            primaryContent = primaryContent,
            secondaryContent = secondaryContent
        )
    }

    private fun selectBackgroundSwatch(
        palette: Palette,
        darkTheme: Boolean
    ): Palette.Swatch? {
        val swatches = buildList {
            palette.darkVibrantSwatch?.let(::add)
            palette.darkMutedSwatch?.let(::add)
            palette.vibrantSwatch?.let(::add)
            palette.mutedSwatch?.let(::add)
            palette.dominantSwatch?.let(::add)
            addAll(palette.swatches)
        }.distinctBy { it.rgb }
        val maxPopulation = max(swatches.maxOfOrNull { it.population } ?: 1, 1)
        val targetLuminance = if (darkTheme) 0.26f else 0.74f
        return swatches.maxByOrNull { swatch ->
            val hsl = swatch.hsl
            val saturationScore = hsl[1].coerceIn(0f, 1f)
            val luminanceScore = 1f - (abs(hsl[2] - targetLuminance) / 0.55f).coerceIn(0f, 1f)
            val populationScore = swatch.population.toFloat() / maxPopulation
            val neutralPenalty = if (hsl[1] < 0.07f) 0.18f else 0f
            (populationScore * 0.44f) + (saturationScore * 0.33f) + (luminanceScore * 0.23f) - neutralPenalty
        }
    }

    private fun selectAccentSwatch(
        palette: Palette,
        backgroundSwatch: Palette.Swatch?
    ): Palette.Swatch? {
        val swatches = buildList {
            palette.vibrantSwatch?.let(::add)
            palette.darkVibrantSwatch?.let(::add)
            palette.lightVibrantSwatch?.let(::add)
            palette.mutedSwatch?.let(::add)
            addAll(palette.swatches)
        }.distinctBy { it.rgb }
        val maxPopulation = max(swatches.maxOfOrNull { it.population } ?: 1, 1)
        val backgroundHue = backgroundSwatch?.hsl?.getOrNull(0)
        return swatches.maxByOrNull { swatch ->
            val hsl = swatch.hsl
            val saturationScore = hsl[1].coerceIn(0f, 1f)
            val populationScore = swatch.population.toFloat() / maxPopulation
            val hueDistanceScore = if (backgroundHue == null) {
                0.5f
            } else {
                val distance = hueDistance(backgroundHue, hsl[0])
                (distance / 180f).coerceIn(0f, 1f)
            }
            (saturationScore * 0.55f) + (populationScore * 0.25f) + (hueDistanceScore * 0.20f)
        }
    }

    private fun sampledAverageColor(bitmap: Bitmap): Int {
        val width = bitmap.width
        val height = bitmap.height
        if (width <= 0 || height <= 0) return android.graphics.Color.DKGRAY
        val stepX = max(1, width / 24)
        val stepY = max(1, height / 24)
        var red = 0L
        var green = 0L
        var blue = 0L
        var count = 0L
        var y = 0
        while (y < height) {
            var x = 0
            while (x < width) {
                val color = bitmap.getPixel(x, y)
                red += android.graphics.Color.red(color)
                green += android.graphics.Color.green(color)
                blue += android.graphics.Color.blue(color)
                count += 1
                x += stepX
            }
            y += stepY
        }
        return android.graphics.Color.rgb(
            (red / count).toInt().coerceIn(0, 255),
            (green / count).toInt().coerceIn(0, 255),
            (blue / count).toInt().coerceIn(0, 255)
        )
    }

    private fun tuneBackgroundColor(rgb: Int, darkTheme: Boolean): Int {
        val hsl = FloatArray(3)
        ColorUtils.colorToHSL(rgb, hsl)
        hsl[1] = if (darkTheme) {
            hsl[1].coerceIn(0.18f, 0.72f)
        } else {
            hsl[1].coerceIn(0.16f, 0.58f)
        }
        hsl[2] = if (darkTheme) {
            hsl[2].coerceIn(0.18f, 0.34f)
        } else {
            hsl[2].coerceIn(0.60f, 0.80f)
        }
        return ColorUtils.HSLToColor(hsl)
    }

    private fun tuneTopColor(rgb: Int, darkTheme: Boolean): Int {
        val hsl = FloatArray(3)
        ColorUtils.colorToHSL(rgb, hsl)
        hsl[1] = if (darkTheme) {
            hsl[1].coerceIn(0.20f, 0.76f)
        } else {
            hsl[1].coerceIn(0.18f, 0.62f)
        }
        hsl[2] = if (darkTheme) {
            hsl[2].coerceIn(0.26f, 0.42f)
        } else {
            hsl[2].coerceIn(0.72f, 0.88f)
        }
        return ColorUtils.HSLToColor(hsl)
    }

    private fun tuneBottomColor(rgb: Int, darkTheme: Boolean): Int {
        val hsl = FloatArray(3)
        ColorUtils.colorToHSL(rgb, hsl)
        hsl[1] = if (darkTheme) {
            hsl[1].coerceIn(0.10f, 0.52f)
        } else {
            hsl[1].coerceIn(0.12f, 0.42f)
        }
        hsl[2] = if (darkTheme) {
            hsl[2].coerceIn(0.05f, 0.16f)
        } else {
            hsl[2].coerceIn(0.52f, 0.66f)
        }
        return ColorUtils.HSLToColor(hsl)
    }

    private fun tuneAccentColor(rgb: Int, darkTheme: Boolean): Int {
        val hsl = FloatArray(3)
        ColorUtils.colorToHSL(rgb, hsl)
        hsl[1] = hsl[1].coerceIn(0.28f, 0.92f)
        hsl[2] = if (darkTheme) {
            hsl[2].coerceIn(0.30f, 0.58f)
        } else {
            hsl[2].coerceIn(0.42f, 0.64f)
        }
        return ColorUtils.HSLToColor(hsl)
    }

    private fun tuneDisplayAccent(rgb: Int, darkTheme: Boolean): Int {
        val hsl = FloatArray(3)
        ColorUtils.colorToHSL(rgb, hsl)
        hsl[1] = hsl[1].coerceIn(0.30f, 0.94f)
        hsl[2] = if (darkTheme) {
            hsl[2].coerceIn(0.54f, 0.72f)
        } else {
            hsl[2].coerceIn(0.38f, 0.56f)
        }
        return ColorUtils.HSLToColor(hsl)
    }

    private fun hueDistance(first: Float, second: Float): Float {
        val distance = abs(first - second)
        return min(distance, 360f - distance)
    }
}
