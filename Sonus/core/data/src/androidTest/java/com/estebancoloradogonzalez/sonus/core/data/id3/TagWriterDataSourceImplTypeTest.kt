package com.estebancoloradogonzalez.sonus.core.data.id3

import android.content.Context
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.estebancoloradogonzalez.sonus.core.domain.model.ContentType
import com.estebancoloradogonzalez.sonus.core.domain.model.TagField
import com.google.common.truth.Truth.assertThat
import org.jaudiotagger.audio.AudioFileIO
import org.jaudiotagger.audio.mp3.MP3File
import org.jaudiotagger.tag.FieldKey
import org.jaudiotagger.tag.id3.AbstractID3v2Tag
import org.jaudiotagger.tag.id3.ID3v11Tag
import org.jaudiotagger.tag.id3.ID3v22Tag
import org.jaudiotagger.tag.id3.ID3v23Tag
import org.jaudiotagger.tag.id3.ID3v24Tag
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/** The type that [TagWriterDataSourceImpl] keeps in each format, read again with [Id3DataSourceImpl] (US-046). */
@RunWith(AndroidJUnit4::class)
class TagWriterDataSourceImplTypeTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val folder = File(context.cacheDir, "tag_writer_type_test")
    private val writer = TagWriterDataSourceImpl()
    private val reader = Id3DataSourceImpl(context)

    @Before
    fun setUp() {
        folder.mkdirs()
    }

    @After
    fun tearDown() {
        folder.deleteRecursively()
    }

    private fun sample(
        format: AudioFormat,
        name: String = "tone",
    ): File =
        File(folder, "$name.${format.name.lowercase()}").also { file ->
            val asset = "tone.${format.name.lowercase()}"
            InstrumentationRegistry.getInstrumentation().context.assets.open(asset).use { input ->
                file.outputStream().use(input::copyTo)
            }
        }

    private fun read(file: File) = reader.readMetadata(Uri.fromFile(file).toString(), mimeType = "")

    private fun File.keep(
        format: AudioFormat,
        type: ContentType,
    ) = writer.write(this, format, emptyMap(), contentType = type)

    @Test
    fun keepsReplacesAndRemovesTheTypeInEveryFormat() {
        // Arrange
        val files = AudioFormat.entries.associateWith { sample(it) }
        val steps = listOf(ContentType.PODCAST, ContentType.MUSIC, ContentType.UNKNOWN)

        // Act
        val read =
            files.map { (format, file) ->
                steps.map { type ->
                    file.keep(format, type)
                    read(file).contentType
                }
            }

        // Assert
        assertThat(read.toSet()).containsExactly(steps)
    }

    @Test
    fun changesNothingElseInEveryFormat() {
        // Arrange (RN-01)
        val tags = mapOf(TagField.TITLE to "Alba ñ", TagField.GENRE to "Rock", TagField.TRACK_NUMBER to "2")
        val files = AudioFormat.entries.associateWith { sample(it) }
        files.forEach { (format, file) -> writer.write(file, format, tags) }
        val before = files.values.map(::read)

        // Act
        files.forEach { (format, file) -> file.keep(format, ContentType.PODCAST) }

        // Assert
        val after = files.values.map { read(it).copy(contentType = ContentType.UNKNOWN) }
        assertThat(after).isEqualTo(before)
    }

    @Test
    fun keepsTheTypeInEveryVersionOfTheTagOfAnMp3() {
        // Arrange
        val versions = listOf<AbstractID3v2Tag>(ID3v22Tag(), ID3v23Tag(), ID3v24Tag())
        val files = versions.mapIndexed { index, tag -> sample(AudioFormat.MP3, "$index").also { it.use(tag) } }

        // Act
        files.forEach { it.keep(AudioFormat.MP3, ContentType.PODCAST) }

        // Assert
        assertThat(files.map { read(it).contentType }.toSet()).containsExactly(ContentType.PODCAST)
        assertThat(files.map { read(it).title }.toSet()).containsExactly("Alba")
    }

    private fun File.use(tag: AbstractID3v2Tag) {
        val audio = AudioFileIO.readAs(this, "mp3") as MP3File
        tag.setField(FieldKey.TITLE, "Alba")
        audio.setID3v2Tag(tag)
        audio.commit()
    }

    @Test
    fun keepsTheTypeOfAnMp3ThatOnlyHasTheFirstVersionOfId3() {
        // Arrange (QA-01)
        val file = sample(AudioFormat.MP3)
        val audio = AudioFileIO.readAs(file, "mp3") as MP3File
        audio.setID3v1Tag(ID3v11Tag().apply { setField(FieldKey.TITLE, "Alba") })
        audio.commit()

        // Act
        file.keep(AudioFormat.MP3, ContentType.MUSIC)

        // Assert
        val written = AudioFileIO.readAs(file, "mp3") as MP3File
        assertThat(read(file).contentType).isEqualTo(ContentType.MUSIC)
        assertThat(written.iD3v2Tag.getFirst(FieldKey.TITLE)).isEqualTo("Alba")
        assertThat(written.iD3v1Tag.getFirst(FieldKey.TITLE)).isEqualTo("Alba")
    }
}
