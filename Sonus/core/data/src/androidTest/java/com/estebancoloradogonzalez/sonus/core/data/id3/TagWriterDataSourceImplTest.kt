package com.estebancoloradogonzalez.sonus.core.data.id3

import android.content.Context
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.estebancoloradogonzalez.sonus.core.domain.model.TagField
import com.google.common.truth.Truth.assertThat
import org.jaudiotagger.audio.AudioFileIO
import org.jaudiotagger.tag.FieldKey
import org.jaudiotagger.tag.Tag
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.io.IOException

/** What [TagWriterDataSourceImpl] writes in each format, read again with the platform (US-031 RN-02, RN-07, RN-14). */
@RunWith(AndroidJUnit4::class)
class TagWriterDataSourceImplTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val folder = File(context.cacheDir, "tag_writer_test")
    private val writer = TagWriterDataSourceImpl()
    private val reader = Id3DataSourceImpl(context)
    private val allTags =
        mapOf(
            TagField.TITLE to "Canción ñandú",
            TagField.ARTIST to "Sigur Rós 東京",
            TagField.ALBUM to "Álbum",
            TagField.GENRE to "Cumbia rebajada",
            TagField.TRACK_NUMBER to "7",
            TagField.YEAR to "1994",
        )

    @Before
    fun setUp() {
        folder.mkdirs()
    }

    @After
    fun tearDown() {
        folder.deleteRecursively()
    }

    private fun sample(name: String): File =
        File(folder, name).also { file ->
            InstrumentationRegistry.getInstrumentation().context.assets.open(name).use { input ->
                file.outputStream().use(input::copyTo)
            }
        }

    private fun samples() = AudioFormat.entries.associateWith { sample("tone.${it.name.lowercase()}") }

    private fun read(file: File) = reader.readMetadata(Uri.fromFile(file).toString(), mimeType = "")

    /** Leaves in [file] what the writer of the app never writes. */
    private fun editWithLibrary(
        file: File,
        format: AudioFormat,
        edit: Tag.() -> Unit,
    ) {
        val audio = AudioFileIO.readAs(file, format.name.lowercase())
        audio.tagOrCreateAndSetDefault.edit()
        audio.commit()
    }

    private fun tagsOf(file: File) =
        read(file).run { listOf(title, artistName, albumName, genreName, trackNumber, releaseYear) }

    @Test
    fun detectsTheFormatOfRealFiles() {
        // Arrange
        val files = samples()

        // Act
        val formats = files.values.map { it.inputStream().use(::detectAudioFormat) }
        val opus = sample("tone_opus.ogg").inputStream().use(::detectAudioFormat)

        // Assert
        assertThat(formats).containsExactlyElementsIn(files.keys).inOrder()
        assertThat(opus).isNull()
    }

    @Test
    fun writesEveryTagInEveryFormat() {
        // Arrange
        val files = samples()
        val durations = files.mapValues { read(it.value).durationMs }

        // Act
        files.forEach { (format, file) -> writer.write(file, format, allTags) }

        // Assert
        val expected = listOf("Canción ñandú", "Sigur Rós 東京", "Álbum", "Cumbia rebajada", 7, 1994)
        files.forEach { (format, file) ->
            assertThat(tagsOf(file)).isEqualTo(expected)
            assertThat(read(file).durationMs - durations.getValue(format)).isIn(-100L..100L)
        }
    }

    @Test
    fun removesTagsAndKeepsTheOthersInEveryFormat() {
        // Arrange
        val files = samples()
        files.forEach { (format, file) -> writer.write(file, format, allTags) }
        val removed = mapOf(TagField.ARTIST to null, TagField.TRACK_NUMBER to null, TagField.YEAR to null)

        // Act
        files.forEach { (format, file) -> writer.write(file, format, removed) }

        // Assert
        val expected = listOf("Canción ñandú", null, "Álbum", "Cumbia rebajada", null, null)
        files.values.forEach { assertThat(tagsOf(it)).isEqualTo(expected) }
    }

    @Test
    fun keepsTheTotalAndTheTagsThatAreNotEdited() {
        // Arrange
        val files = samples()
        files.forEach { (format, file) ->
            editWithLibrary(file, format) {
                setField(FieldKey.TRACK, if (format == AudioFormat.OGG || format == AudioFormat.FLAC) "2/12" else "2")
                if (format == AudioFormat.MP3 || format == AudioFormat.M4A) setField(FieldKey.TRACK_TOTAL, "12")
                setField(FieldKey.ALBUM_ARTIST, "Album artist")
            }
        }

        // Act
        files.forEach { (format, file) -> writer.write(file, format, mapOf(TagField.TRACK_NUMBER to "7")) }

        // Assert
        files.forEach { (format, file) ->
            val tag = AudioFileIO.readAs(file, format.name.lowercase()).tag
            val total = tag.getFirst(FieldKey.TRACK).substringAfter('/', tag.getFirst(FieldKey.TRACK_TOTAL))
            assertThat(read(file).trackNumber).isEqualTo(7)
            assertThat(total).isEqualTo("12")
            assertThat(tag.getFirst(FieldKey.ALBUM_ARTIST)).isEqualTo("Album artist")
        }
    }

    @Test
    fun replacesEveryValueOfATagThatHadSeveral() {
        // Arrange
        val files = samples().filterKeys { it == AudioFormat.FLAC || it == AudioFormat.OGG }
        files.forEach { (format, file) ->
            editWithLibrary(file, format) {
                addField(FieldKey.ARTIST, "One")
                addField(FieldKey.ARTIST, "Two")
            }
        }

        // Act
        files.forEach { (format, file) -> writer.write(file, format, mapOf(TagField.ARTIST to "Only")) }

        // Assert
        files.forEach { (format, file) ->
            assertThat(AudioFileIO.readAs(file, format.name.lowercase()).tag.getAll(FieldKey.ARTIST))
                .containsExactly("Only")
        }
    }

    @Test
    fun changesBothTagsOfAnMp3ThatHasTheOldOne() {
        // Arrange
        val file = sample("tone.mp3")
        val oldTag = "TAG" + "Old title".padEnd(30, '\u0000') + "Old artist".padEnd(30, '\u0000')
        file.appendBytes(oldTag.padEnd(125 + 2, '\u0000').toByteArray(Charsets.ISO_8859_1) + 0xFF.toByte())

        // Act
        writer.write(file, AudioFormat.MP3, mapOf(TagField.TITLE to "New title", TagField.ARTIST to null))

        // Assert
        val written = file.readBytes().takeLast(128).toByteArray().toString(Charsets.ISO_8859_1)
        assertThat(written).startsWith("TAGNew title")
        assertThat(written).doesNotContain("Old")
        assertThat(tagsOf(file).take(2)).containsExactly("New title", null).inOrder()
    }

    @Test
    fun failsWithAFileThatIsNotAudio() {
        // Arrange
        val file = File(folder, "broken.flac").apply { writeText("not audio") }

        // Act
        val error = runCatching { writer.write(file, AudioFormat.FLAC, allTags) }.exceptionOrNull()

        // Assert
        assertThat(error).isInstanceOf(IOException::class.java)
    }
}
