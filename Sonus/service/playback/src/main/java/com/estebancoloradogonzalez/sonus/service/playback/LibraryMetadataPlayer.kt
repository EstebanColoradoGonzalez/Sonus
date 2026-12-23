package com.estebancoloradogonzalez.sonus.service.playback

import androidx.annotation.OptIn
import androidx.media3.common.ForwardingPlayer
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi

/**
 * What the [androidx.media3.session.MediaSession] is built on, so the notification shows the same track as the full
 * player, with the data of the library instead of the tags of the file (US-025 RN-03). The engine may already hold
 * another track, being checked in silence. The artwork is the one of the file, if Media3 found any (US-025 RN-04).
 */
@OptIn(UnstableApi::class)
internal class LibraryMetadataPlayer(
    delegate: Player,
) : ForwardingPlayer(delegate) {
    private val metadataListeners = mutableMapOf<Player.Listener, Player.Listener>()
    private var track: SessionTrack? = null
    private var artwork: Artwork? = null
    private var metadata = MediaMetadata.EMPTY

    init {
        delegate.addListener(
            object : Player.Listener {
                override fun onMediaMetadataChanged(mediaMetadata: MediaMetadata) = refresh()
            },
        )
    }

    /** Shows [track] from now on, or nothing when it is `null`. */
    fun show(track: SessionTrack?) {
        if (track != this.track) {
            this.track = track
            refresh()
        }
    }

    override fun getMediaMetadata(): MediaMetadata = metadata

    /**
     * [ForwardingPlayer] hands listeners the metadata of the wrapped player, so each one is paired with another that
     * corrects it right after.
     */
    override fun addListener(listener: Player.Listener) {
        super.addListener(listener)
        val corrector =
            object : Player.Listener {
                override fun onMediaMetadataChanged(mediaMetadata: MediaMetadata) {
                    listener.onMediaMetadataChanged(metadata)
                }
            }
        metadataListeners[listener] = corrector
        super.addListener(corrector)
    }

    override fun removeListener(listener: Player.Listener) {
        super.removeListener(listener)
        metadataListeners.remove(listener)?.let { super.removeListener(it) }
    }

    private fun refresh() {
        val shown = track
        artwork = shown?.uri?.let(::artworkOf)
        val updated =
            if (shown == null) {
                MediaMetadata.EMPTY
            } else {
                MediaMetadata.Builder()
                    .setTitle(shown.title)
                    .setArtist(shown.artistName)
                    .setArtworkData(artwork?.data, artwork?.type)
                    .build()
            }
        if (updated != metadata) {
            metadata = updated
            metadataListeners.keys.toList().forEach { it.onMediaMetadataChanged(updated) }
        }
    }

    /** The one the engine has read from the file at [uri], or had read before moving to another track. */
    private fun artworkOf(uri: String): Artwork? {
        val isLoaded = wrappedPlayer.currentMediaItem?.localConfiguration?.uri?.toString() == uri
        val loaded = wrappedPlayer.mediaMetadata.takeIf { isLoaded }
        return loaded?.artworkData?.let { Artwork(uri, it, loaded.artworkDataType) }
            ?: artwork?.takeIf { it.uri == uri }
    }

    private class Artwork(
        val uri: String,
        val data: ByteArray,
        val type: Int?,
    )
}
