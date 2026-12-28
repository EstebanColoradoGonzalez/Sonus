package com.estebancoloradogonzalez.sonus.core.data.id3

import com.estebancoloradogonzalez.sonus.core.domain.model.ArtworkChange
import com.estebancoloradogonzalez.sonus.core.domain.model.ContentType
import com.estebancoloradogonzalez.sonus.core.domain.model.PreparedArtwork
import com.estebancoloradogonzalez.sonus.core.domain.model.TagField
import org.jaudiotagger.audio.AudioFile
import org.jaudiotagger.audio.AudioFileIO
import org.jaudiotagger.audio.exceptions.CannotReadException
import org.jaudiotagger.audio.exceptions.CannotWriteException
import org.jaudiotagger.audio.exceptions.InvalidAudioFrameException
import org.jaudiotagger.audio.mp3.MP3File
import org.jaudiotagger.tag.FieldKey
import org.jaudiotagger.tag.Tag
import org.jaudiotagger.tag.TagException
import org.jaudiotagger.tag.TagOptionSingleton
import org.jaudiotagger.tag.flac.FlacTag
import org.jaudiotagger.tag.id3.ID3v11Tag
import org.jaudiotagger.tag.id3.ID3v1Tag
import org.jaudiotagger.tag.id3.ID3v23Tag
import org.jaudiotagger.tag.id3.valuepair.TextEncoding
import org.jaudiotagger.tag.images.AndroidArtwork
import org.jaudiotagger.tag.images.Artwork
import org.jaudiotagger.tag.reference.PictureTypes
import org.jaudiotagger.tag.vorbiscomment.VorbisCommentTag
import java.io.File
import java.io.IOException
import java.util.logging.Level
import java.util.logging.Logger
import javax.inject.Inject

/** [TagWriterDataSource] over JAudioTagger. The library is only known here and in [changeSonusType]. */
class TagWriterDataSourceImpl
    @Inject
    constructor() : TagWriterDataSource {
        init {
            libraryLogger.level = Level.OFF
            TagOptionSingleton.getInstance().apply {
                isAndroid = true
                // The only ones that say the alphabet: Android and other players guess it with the default one.
                id3v23DefaultTextEncoding = TextEncoding.UTF_16
                id3v24DefaultTextEncoding = TextEncoding.UTF_8
                isWriteMp3GenresAsText = true
                isWriteMp4GenresAsText = true
            }
        }

        // The library throws its own exceptions, and unchecked ones with the files it does not understand.
        @Suppress("TooGenericExceptionCaught")
        override fun write(
            file: File,
            format: AudioFormat,
            changes: Map<TagField, String?>,
            artwork: ArtworkChange?,
            contentType: ContentType?,
        ) {
            try {
                val audio = AudioFileIO.readAs(file, format.name.lowercase())
                audio.tagsToWrite().forEach { tag -> changes.forEach { (field, value) -> tag.change(field, value) } }
                // The first version of ID3 has no place for an image nor for a tag of our own.
                val mainTags = audio.tagsToWrite().filter { it !is ID3v1Tag }
                artwork?.let { change -> mainTags.forEach { it.change(change) } }
                contentType?.let { type -> mainTags.forEach { it.changeSonusType(type) } }
                audio.commit()
            } catch (error: CannotReadException) {
                throw IOException(error)
            } catch (error: InvalidAudioFrameException) {
                throw IOException(error)
            } catch (error: TagException) {
                throw IOException(error)
            } catch (error: CannotWriteException) {
                throw IOException(error)
            } catch (error: RuntimeException) {
                throw IOException(error)
            }
        }

        /** An MP3 may have two tags at once: both must say the same, or a removed value would come back. */
        private fun AudioFile.tagsToWrite(): List<Tag> {
            if (this !is MP3File) {
                return listOf(tagOrCreateAndSetDefault)
            }
            val old = if (hasID3v1Tag()) iD3v1Tag else null
            if (!hasID3v2Tag()) {
                iD3v2Tag = if (old == null) ID3v23Tag() else ID3v23Tag(old)
            }
            return listOfNotNull(iD3v2Tag, old)
        }

        private fun Tag.change(
            field: TagField,
            value: String?,
        ) {
            val key = field.key()
            when {
                field == TagField.TRACK_NUMBER -> changeTrackNumber(value)
                value == null -> remove(field)
                else -> {
                    // Setting it only replaces the first value.
                    remove(field)
                    setField(key, value)
                }
            }
        }

        private fun Tag.remove(field: TagField) {
            deleteField(field.key())
            if (field == TagField.YEAR) {
                vorbisComment()?.deleteField(VORBIS_YEAR)
            }
        }

        /** The number keeps the total it had, and without a number there is no total either (US-031 RN-02). */
        private fun Tag.changeTrackNumber(value: String?) {
            // The first version of ID3 has no place for it.
            val hasNumber = this !is ID3v1Tag || this is ID3v11Tag
            val comment = vorbisComment()
            when {
                !hasNumber -> Unit
                value == null -> {
                    deleteField(FieldKey.TRACK)
                    if (this !is ID3v11Tag) {
                        deleteField(FieldKey.TRACK_TOTAL)
                    }
                    comment?.deleteField(VORBIS_TOTAL)
                }
                comment != null -> {
                    val total = getFirst(FieldKey.TRACK).substringAfter('/', missingDelimiterValue = "")
                    deleteField(FieldKey.TRACK)
                    setField(FieldKey.TRACK, if (total.isEmpty()) value else "$value/$total")
                }
                else -> setField(FieldKey.TRACK, value)
            }
        }

        private fun Tag.change(artwork: ArtworkChange) {
            deleteArtworkField()
            // Some applications keep it here in a FLAC too, instead of in its own block.
            vorbisComment()?.deleteArtworkField()
            when (artwork) {
                is ArtworkChange.Replace -> setField(artwork.image.toLibraryArtwork())
                ArtworkChange.Remove -> Unit
            }
        }

        private fun PreparedArtwork.toLibraryArtwork(): Artwork {
            val image = this
            // On Android the library cannot measure an image, and fails when it tries. This one is already measured.
            val artwork =
                object : AndroidArtwork() {
                    override fun setImageFromData(): Boolean = true
                }
            return artwork.apply {
                binaryData = image.bytes
                mimeType = MIME_JPEG
                description = ""
                pictureType = PictureTypes.DEFAULT_ID
                width = image.width
                height = image.height
            }
        }

        private fun Tag.vorbisComment(): VorbisCommentTag? =
            when (this) {
                is FlacTag -> vorbisCommentTag
                is VorbisCommentTag -> this
                else -> null
            }

        private fun TagField.key(): FieldKey =
            when (this) {
                TagField.TITLE -> FieldKey.TITLE
                TagField.ARTIST -> FieldKey.ARTIST
                TagField.ALBUM -> FieldKey.ALBUM
                TagField.GENRE -> FieldKey.GENRE
                TagField.TRACK_NUMBER -> FieldKey.TRACK
                TagField.YEAR -> FieldKey.YEAR
            }

        private companion object {
            /** Tells the names of the files. Kept here, because otherwise its level is forgotten with it. */
            val libraryLogger: Logger = Logger.getLogger("org.jaudiotagger")

            /** Names that some applications use instead of the usual ones. */
            const val VORBIS_YEAR = "YEAR"
            const val VORBIS_TOTAL = "TOTALTRACKS"

            const val MIME_JPEG = "image/jpeg"
        }
    }
