package com.example.ui.components

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LocalCafe
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.CachePolicy
import coil.request.ImageRequest
import com.example.data.local.PresetFeedStore
import com.example.util.RemoteIconCache

object IconProvider {
    fun getIcon(key: String): ImageVector {
        return when (key.lowercase()) {
            "play" -> Icons.Default.PlayArrow
            "music" -> Icons.Default.Headphones
            "ai" -> Icons.Default.AutoAwesome
            "cloud" -> Icons.Default.Cloud
            "code" -> Icons.Default.Code
            "game" -> Icons.Default.SportsEsports
            "fitness" -> Icons.Default.FitnessCenter
            "book" -> Icons.Default.Book
            "shield" -> Icons.Default.Security
            "globe" -> Icons.Default.Language
            "coffee" -> Icons.Default.LocalCafe
            else -> Icons.Default.CreditCard
        }
    }
}

private class TintedPainter(
    private val delegate: Painter,
    private val tint: Color
) : Painter() {
    override val intrinsicSize: Size
        get() = delegate.intrinsicSize

    override fun DrawScope.onDraw() {
        with(delegate) {
            draw(
                size = size,
                alpha = 1f,
                colorFilter = ColorFilter.tint(tint)
            )
        }
    }
}

/**
 * Renders a cached remote HTTPS icon when [iconUrl] is valid, gracefully falling back
 * to the built-in vector icon from [IconProvider] while loading or when offline/failed.
 */
@Composable
fun SubscriptionIcon(
    iconKey: String,
    iconUrl: String?,
    contentDescription: String?,
    tint: Color,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 6.dp
) {
    val safeUrl = remember(iconUrl) { PresetFeedStore.sanitizeIconUrl(iconUrl) }
    val fallbackIcon = remember(iconKey) { IconProvider.getIcon(iconKey) }

    if (safeUrl == null) {
        Icon(
            imageVector = fallbackIcon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = modifier
        )
        return
    }

    val context = LocalContext.current
    val imageLoader = remember(context) { RemoteIconCache.getImageLoader(context) }
    val request = remember(context, safeUrl) {
        ImageRequest.Builder(context)
            .data(safeUrl)
            .memoryCachePolicy(CachePolicy.ENABLED)
            .diskCachePolicy(CachePolicy.ENABLED)
            .networkCachePolicy(CachePolicy.ENABLED)
            .crossfade(true)
            .build()
    }
    val baseFallbackPainter = rememberVectorPainter(fallbackIcon)
    val tintedFallbackPainter = remember(baseFallbackPainter, tint) {
        TintedPainter(baseFallbackPainter, tint)
    }

    AsyncImage(
        model = request,
        imageLoader = imageLoader,
        contentDescription = contentDescription,
        placeholder = tintedFallbackPainter,
        error = tintedFallbackPainter,
        fallback = tintedFallbackPainter,
        contentScale = ContentScale.Crop,
        modifier = modifier.clip(RoundedCornerShape(cornerRadius))
    )
}
