package dev.vane.launcher.ui.components

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.core.graphics.createBitmap
import dev.vane.launcher.ui.theme.VaneColors
import kotlin.math.roundToInt

private const val AMBIENT_TRANSITION_MS = 380

// Tiny pre-baked radial alpha mask (64x36 = 9 KB) tinted in drawBehind with zero per-frame Shader allocs
private val AmbientGlowMask: ImageBitmap by lazy {
    val width = 64
    val height = 36
    val bitmap = createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = RadialGradient(
            width * 0.18f,
            height * 0.16f,
            width * 0.85f,
            intArrayOf(
                0xFFFFFFFF.toInt(),
                0x52FFFFFF,
                0x00FFFFFF,
            ),
            floatArrayOf(0.0f, 0.48f, 1.0f),
            Shader.TileMode.CLAMP,
        )
    }
    canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), paint)
    bitmap.asImageBitmap()
}

@Composable
fun WallpaperBackdrop(
    wallpaper: ImageBitmap?,
    wallpaperDim: Float,
    ambientColorState: State<Color>,
    modifier: Modifier = Modifier,
) {
    if (wallpaper != null) {
        val vignetteBrush = remember(wallpaperDim) {
            val base = wallpaperDim.coerceIn(0f, 0.9f)
            val topEdge = (base + 0.18f).coerceAtMost(0.92f)
            val bottomEdge = (base + 0.16f).coerceAtMost(0.92f)
            Brush.verticalGradient(
                0.0f to Color.Black.copy(alpha = topEdge),
                0.35f to Color.Black.copy(alpha = base),
                0.72f to Color.Black.copy(alpha = base),
                1.0f to Color.Black.copy(alpha = bottomEdge),
            )
        }
        Box(modifier = modifier.fillMaxSize()) {
            Image(
                bitmap = wallpaper,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(vignetteBrush),
            )
        }
    } else {
        val animatedAmbientState = animateColorAsState(
            targetValue = ambientColorState.value,
            animationSpec = tween(durationMillis = AMBIENT_TRANSITION_MS),
            label = "ambientGlow",
        )
        val dimFraction = (wallpaperDim * 0.35f).coerceIn(0f, 0.4f)
        val deepColor = remember(dimFraction) {
            lerp(VaneColors.Background, Color.Black, dimFraction)
        }

        Box(
            modifier = modifier
                .fillMaxSize()
                .drawBehind {
                    drawRect(color = deepColor)
                    val glowTint = lerp(animatedAmbientState.value, Color.Black, dimFraction)
                    drawImage(
                        image = AmbientGlowMask,
                        dstOffset = IntOffset.Zero,
                        dstSize = IntSize(size.width.roundToInt(), size.height.roundToInt()),
                        colorFilter = ColorFilter.tint(glowTint, BlendMode.SrcIn),
                        filterQuality = FilterQuality.Low,
                    )
                },
        )
    }
}
