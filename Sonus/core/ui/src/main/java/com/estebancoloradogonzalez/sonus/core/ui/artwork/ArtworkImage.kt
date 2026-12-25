package com.estebancoloradogonzalez.sonus.core.ui.artwork

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp

/** The largest thumbnail. All of them load this size, so the rows and the mini-player share the image. */
private val THUMBNAIL_SIZE = 48.dp
private const val MAX_COVER_PX = 1_440

/**
 * Artwork of a track or an album (US-040), or the initial of its [name] when [artwork] is `null` or cannot be read.
 * While it loads, the box is empty (RN-07). It takes no touches and is not announced: the name is always next to it.
 * The size comes from [modifier].
 */
@Composable
fun ArtworkImage(
    artwork: ArtworkKey?,
    name: String?,
    frame: ArtworkFrame,
    modifier: Modifier = Modifier,
) {
    val content = artworkContent(artwork?.let { ArtworkRequest(it, frame.targetPx(), frame == ArtworkFrame.COVER) })
    val isCover = frame == ArtworkFrame.COVER
    Surface(
        modifier = modifier.clearAndSetSemantics {},
        shape = RoundedCornerShape(if (isCover) 12.dp else 4.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
    ) {
        Box(contentAlignment = Alignment.Center) {
            when (content) {
                ArtworkContent.Loading -> Unit
                ArtworkContent.Absent ->
                    Text(
                        text = name.toArtworkInitial(),
                        style =
                            if (isCover) {
                                MaterialTheme.typography.displayMedium
                            } else {
                                MaterialTheme.typography.titleMedium
                            },
                    )
                is ArtworkContent.Loaded ->
                    Image(
                        bitmap = content.image,
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = if (isCover) ContentScale.Fit else ContentScale.Crop,
                    )
            }
        }
    }
}

private sealed interface ArtworkContent {
    data object Loading : ArtworkContent

    data object Absent : ArtworkContent

    data class Loaded(val image: ImageBitmap) : ArtworkContent
}

/** It starts over with each [request], so an image is never seen with the name of another one (US-040 Scenario 5). */
@Composable
private fun artworkContent(request: ArtworkRequest?): ArtworkContent {
    val loader = LocalArtworkLoader.current
    var content by remember(loader, request) {
        mutableStateOf(
            if (loader == null || request == null) {
                ArtworkContent.Absent
            } else {
                loader.cached(request)?.let(ArtworkContent::Loaded) ?: ArtworkContent.Loading
            },
        )
    }
    LaunchedEffect(loader, request) {
        if (loader != null && request != null && content == ArtworkContent.Loading) {
            content = loader.load(request)?.let(ArtworkContent::Loaded) ?: ArtworkContent.Absent
        }
    }
    return content
}

/** The one of the cover does not depend on the orientation, so turning the phone does not load it again. */
@Composable
private fun ArtworkFrame.targetPx(): Int =
    with(LocalDensity.current) {
        when (this@targetPx) {
            ArtworkFrame.THUMBNAIL -> THUMBNAIL_SIZE.roundToPx()
            ArtworkFrame.COVER ->
                LocalConfiguration.current.smallestScreenWidthDp.dp.roundToPx().coerceAtMost(MAX_COVER_PX)
        }
    }
