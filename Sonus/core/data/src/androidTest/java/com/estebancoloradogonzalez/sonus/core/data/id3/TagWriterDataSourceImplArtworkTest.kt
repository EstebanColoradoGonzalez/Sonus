package com.estebancoloradogonzalez.sonus.core.data.id3

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.estebancoloradogonzalez.sonus.core.domain.model.ArtworkChange
import com.estebancoloradogonzalez.sonus.core.domain.model.PreparedArtwork
import com.estebancoloradogonzalez.sonus.core.domain.model.TagField
import com.google.common.truth.Truth.assertThat
import org.jaudiotagger.audio.AudioFileIO
import org.jaudiotagger.tag.FieldKey
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.ByteArrayOutputStream
import java.io.File
import kotlin.random.Random

/** The images that [TagWriterDataSourceImpl] writes in each format, read again with the platform (US-043). */
@RunWith(AndroidJUnit4::class)
class TagWriterDataSourceImplArtworkTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val folder = File(context.cacheDir, "tag_writer_artwork_test")
    private val writer = TagWriterDataSourceImpl()
    private val reader = Id3DataSourceImpl(context)
    private val small = image(side = 100, quality = 80)

    /** About as large as they are allowed to be. */
    private val large = image(side = 1_500, quality = 53)
    private val tags = mapOf(TagField.TITLE to "Title", TagField.ARTIST to "Artist", TagField.TRACK_NUMBER to "3")

    @Before
    fun setUp() {
        folder.mkdirs()
    }

    @After
    fun tearDown() {
        folder.deleteRecursively()
    }

    /** Noise, which is what takes the most room. */
    private fun image(
        side: Int,
        quality: Int,
    ): PreparedArtwork {
        val random = Random(seed = 1)
        val pixels = IntArray(side * side) { random.nextInt() or OPAQUE }
        val bitmap = Bitmap.createBitmap(pixels, side, side, Bitmap.Config.ARGB_8888)
        val bytes = ByteArrayOutputStream().also { bitmap.compress(Bitmap.CompressFormat.JPEG, quality, it) }
        return PreparedArtwork(bytes.toByteArray(), side, side)
    }

    private fun samples() =
        AudioFormat.entries.associateWith { format ->
            val name = "tone.${format.name.lowercase()}"
            File(folder, name).also { file ->
                InstrumentationRegistry.getInstrumentation().context.assets.open(name).use { input ->
                    file.outputStream().use(input::copyTo)
                }
                writer.write(file, format, tags)
            }
        }

    private fun pictureOf(file: File): ByteArray? {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(context, Uri.fromFile(file))
            retriever.embeddedPicture
        } finally {
            retriever.release()
        }
    }

    private fun metadataOf(file: File) =
        reader.readMetadata(Uri.fromFile(file).toString(), mimeType = "").copy(hasEmbeddedArtwork = false)

    /** A front and a back cover, which the writer of the app never leaves. */
    private fun addTwoImages(
        file: File,
        format: AudioFormat,
    ) {
        writer.write(file, format, emptyMap(), ArtworkChange.Replace(small))
        val audio = AudioFileIO.readAs(file, format.name.lowercase())
        audio.tag.addField(audio.tag.getFields(FieldKey.COVER_ART).first())
        audio.commit()
    }

    private fun imageCount(
        file: File,
        format: AudioFormat,
    ) = AudioFileIO.readAs(file, format.name.lowercase()).tag.artworkList.size

    @Test
    fun platformReadsTheLargestImageInEveryFormat() {
        // Arrange
        val files = samples()
        val before = files.mapValues { metadataOf(it.value) }

        // Act
        files.forEach { (format, file) -> writer.write(file, format, emptyMap(), ArtworkChange.Replace(large)) }

        // Assert
        assertThat(large.bytes.size).isAtLeast(900_000)
        files.forEach { (format, file) ->
            assertThat(pictureOf(file)).isEqualTo(large.bytes)
            assertThat(metadataOf(file).title).isEqualTo(before.getValue(format).title)
            assertThat(metadataOf(file).trackNumber).isEqualTo(3)
        }
    }

    @Test
    fun leavesOnlyTheNewImageWhenThereWereSeveral() {
        // Arrange
        val files = samples()
        files.forEach { (format, file) -> addTwoImages(file, format) }
        val before = files.map { (format, file) -> imageCount(file, format) }

        // Act
        files.forEach { (format, file) -> writer.write(file, format, emptyMap(), ArtworkChange.Replace(large)) }

        // Assert
        assertThat(before).containsExactly(2, 2, 2, 2)
        files.forEach { (format, file) ->
            assertThat(imageCount(file, format)).isEqualTo(1)
            assertThat(pictureOf(file)).isEqualTo(large.bytes)
        }
    }

    @Test
    fun removesEveryImageAndKeepsTheTags() {
        // Arrange
        val files = samples()
        val before = files.values.map(::metadataOf)
        files.forEach { (format, file) -> addTwoImages(file, format) }

        // Act
        files.forEach { (format, file) -> writer.write(file, format, emptyMap(), ArtworkChange.Remove) }

        // Assert
        files.forEach { (format, file) ->
            assertThat(imageCount(file, format)).isEqualTo(0)
            assertThat(pictureOf(file)).isNull()
        }
        val after = files.values.map(::metadataOf)
        assertThat(after.map { it.copy(durationMs = 0) }).isEqualTo(before.map { it.copy(durationMs = 0) })
    }

    @Test
    fun changesTheImageOfAnMp3ThatHasTheOldTag() {
        // Arrange
        val file = samples().getValue(AudioFormat.MP3)
        file.appendBytes("TAGTitle".padEnd(127, '\u0000').toByteArray(Charsets.ISO_8859_1) + 0xFF.toByte())

        // Act
        writer.write(file, AudioFormat.MP3, emptyMap(), ArtworkChange.Replace(small))

        // Assert
        assertThat(pictureOf(file)).isEqualTo(small.bytes)
    }

    private companion object {
        const val OPAQUE = 0xFF shl 24
    }
}
