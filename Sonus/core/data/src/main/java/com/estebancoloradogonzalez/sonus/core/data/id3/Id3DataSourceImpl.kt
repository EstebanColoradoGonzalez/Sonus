package com.estebancoloradogonzalez.sonus.core.data.id3

import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import com.estebancoloradogonzalez.sonus.core.domain.model.ContentType
import com.estebancoloradogonzalez.sonus.core.domain.model.TrackAvailability
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.IOException
import javax.inject.Inject

/**
 * Reads embedded metadata with the platform [MediaMetadataRetriever] (ADR-010: no third-party
 * library to audit, fully local, air-gapped). Absent tags stay `null` (Invariant 4); an undecodable
 * file yields [TrackAvailability.UNSUPPORTED] instead of aborting the scan (AC4). `contentType` is only
 * the one that Sonus wrote in the file (US-046): the platform does not tell it, and it is never inferred.
 */
class Id3DataSourceImpl
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
    ) : Id3DataSource {
        // MediaMetadataRetriever throws IllegalArgumentException/RuntimeException for undecodable
        // media at the infrastructure border; it is translated to a value (UNSUPPORTED), never
        // swallowed, so the scan continues (AC4).
        @Suppress("TooGenericExceptionCaught", "SwallowedException")
        override fun readMetadata(
            uri: String,
            mimeType: String,
        ): RawTrackMetadata {
            val retriever = MediaMetadataRetriever()
            return try {
                retriever.setDataSource(context, Uri.parse(uri))
                val durationMs =
                    retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull()
                if (durationMs == null) {
                    unsupported()
                } else {
                    val metadata =
                        RawTrackMetadata(
                            title = retriever.tag(MediaMetadataRetriever.METADATA_KEY_TITLE),
                            artistName = retriever.tag(MediaMetadataRetriever.METADATA_KEY_ARTIST),
                            albumName = retriever.tag(MediaMetadataRetriever.METADATA_KEY_ALBUM),
                            genreName = retriever.tag(MediaMetadataRetriever.METADATA_KEY_GENRE),
                            contentType = sonusType(uri),
                            trackNumber =
                                retriever
                                    .tag(MediaMetadataRetriever.METADATA_KEY_CD_TRACK_NUMBER)
                                    ?.substringBefore('/')
                                    ?.trim()
                                    ?.toIntOrNull(),
                            releaseYear = retriever.releaseYear(),
                            durationMs = durationMs,
                            hasEmbeddedArtwork = retriever.embeddedPicture != null,
                            availability = TrackAvailability.AVAILABLE,
                        )
                    if (retriever.isMp3()) metadata.correctedWith(uri) else metadata
                }
            } catch (error: RuntimeException) {
                unsupported()
            } finally {
                retriever.release()
            }
        }

        /** Where the platform leaves the year depends on the format (US-031). */
        private fun MediaMetadataRetriever.releaseYear(): Int? {
            val year = yearOf(tag(MediaMetadataRetriever.METADATA_KEY_YEAR))
            return when (extractMetadata(MediaMetadataRetriever.METADATA_KEY_MIMETYPE)) {
                // The date is the usual tag here. In other formats it is when the file was created.
                MIME_FLAC, MIME_OGG -> yearOf(tag(MediaMetadataRetriever.METADATA_KEY_DATE)) ?: year
                else -> year
            }
        }

        private fun MediaMetadataRetriever.isMp3(): Boolean =
            extractMetadata(MediaMetadataRetriever.METADATA_KEY_MIMETYPE) == MIME_MP3

        /** What the platform may have read wrong in an MP3 (see [readId3Texts]) is taken from its tag. */
        private fun RawTrackMetadata.correctedWith(uri: String): RawTrackMetadata {
            val areTextsSafe = listOfNotNull(title, artistName, albumName, genreName).all { it.isAscii() }
            if (areTextsSafe && releaseYear != null) {
                return this
            }
            val texts = id3Texts(uri)
            return copy(
                title = title.correctedWith(texts[ID3_TITLE]),
                artistName = artistName.correctedWith(texts[ID3_ARTIST]),
                albumName = albumName.correctedWith(texts[ID3_ALBUM]),
                genreName = genreName.correctedWith(texts[ID3_GENRE]),
                releaseYear = releaseYear ?: yearOf(texts[ID3_DATE]),
            )
        }

        /** An ASCII text cannot be wrong, and the platform gives the name of a genre that is only a number. */
        private fun String?.correctedWith(text: String?): String? =
            if (this == null || isAscii()) this else text ?: this

        @Suppress("SwallowedException")
        private fun id3Texts(uri: String): Map<String, String> =
            try {
                context.contentResolver.openInputStream(Uri.parse(uri))?.buffered()?.use(::readId3Texts).orEmpty()
            } catch (error: IOException) {
                // What the platform read is still good.
                emptyMap()
            }

        @Suppress("SwallowedException")
        private fun sonusType(uri: String): ContentType =
            try {
                context.contentResolver.openInputStream(Uri.parse(uri))?.use(::readSonusType) ?: ContentType.UNKNOWN
            } catch (error: IOException) {
                // The rest of what was read is still good.
                ContentType.UNKNOWN
            }

        private fun MediaMetadataRetriever.tag(key: Int): String? = extractMetadata(key)?.takeIf { it.isNotBlank() }

        private fun unsupported(): RawTrackMetadata =
            RawTrackMetadata(
                title = null,
                artistName = null,
                albumName = null,
                genreName = null,
                contentType = ContentType.UNKNOWN,
                trackNumber = null,
                releaseYear = null,
                durationMs = 0L,
                hasEmbeddedArtwork = false,
                availability = TrackAvailability.UNSUPPORTED,
            )

        private companion object {
            const val MIME_FLAC = "audio/flac"
            const val MIME_OGG = "audio/ogg"
            const val MIME_MP3 = "audio/mpeg"
        }
    }
