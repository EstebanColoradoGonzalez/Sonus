package com.estebancoloradogonzalez.sonus.core.ui.artwork

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import com.estebancoloradogonzalez.sonus.core.ui.R

/** The largest thumbnail. All of them load this size, so the rows and the mini-player share the image. */
private val THUMBNAIL_SIZE = 48.dp
private const val MAX_COVER_PX = 1_440

/** Part of the box that the logo takes. */
private const val LOGO_SHARE = 0.7f

/**
 * Artwork of a track or an album (US-040), or the image of Sonus when [artwork] is `null` or cannot be read (US-043
 * RN-15). While it loads, the box is empty (RN-07). It takes no touches and is not announced: the name is always next
 * to it. The size comes from [modifier].
 */
@Composable
fun ArtworkImage(
    artwork: ArtworkKey?,
    frame: ArtworkFrame,
    modifier: Modifier = Modifier,
) {
    val content = artworkContent(artwork?.let { ArtworkRequest(it, frame.targetPx(), frame == ArtworkFrame.COVER) })
    ArtworkBox(content, frame, modifier)
}

/** An image that is not in any audio file yet, still [encoded]. It is seen whole (US-043 Scenario 2). */
@Composable
fun ArtworkImage(
    encoded: ByteArray,
    modifier: Modifier = Modifier,
) {
    val targetPx = ArtworkFrame.COVER.targetPx()
    val loader = LocalArtworkLoader.current
    val content by produceState<ArtworkContent>(ArtworkContent.Loading, loader, encoded, targetPx) {
        value = loader?.open(encoded, targetPx)?.let(ArtworkContent::Loaded) ?: ArtworkContent.Absent
    }
    ArtworkBox(content, ArtworkFrame.COVER, modifier)
}

@Composable
private fun ArtworkBox(
    content: ArtworkContent,
    frame: ArtworkFrame,
    modifier: Modifier,
) {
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
                    Image(
                        painter = painterResource(R.drawable.ic_artwork_default),
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize(LOGO_SHARE),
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
