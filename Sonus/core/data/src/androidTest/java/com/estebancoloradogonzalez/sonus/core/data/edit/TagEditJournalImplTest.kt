package com.estebancoloradogonzalez.sonus.core.data.edit

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.estebancoloradogonzalez.sonus.core.data.id3.Id3DataSourceImpl
import com.estebancoloradogonzalez.sonus.core.data.id3.TagWriterDataSourceImpl
import com.estebancoloradogonzalez.sonus.core.data.local.saf.AudioFileDataSourceImpl
import com.estebancoloradogonzalez.sonus.core.domain.model.ArtworkChange
import com.estebancoloradogonzalez.sonus.core.domain.model.ContentType
import com.estebancoloradogonzalez.sonus.core.domain.model.PreparedArtwork
import com.estebancoloradogonzalez.sonus.core.domain.model.TagField
import com.google.common.truth.Truth.assertThat
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException

/** [TagEditJournalImpl] over real files: a file is always whole, or can be made whole again (US-031 RN-06). */
@RunWith(AndroidJUnit4::class)
class TagEditJournalImplTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val id3 = Id3DataSourceImpl(context)
    private val file = File(context.cacheDir, "journal_test.mp3")
    private val original =
        InstrumentationRegistry.getInstrumentation().context.assets.open("tone.mp3").use { it.readBytes() }
    private val edit = PendingTagEdit(5L, Uri.fromFile(file).toString(), ContentType.PODCAST)
    private val changes = mapOf(TagField.TITLE to "New")

    @Before
    fun setUp() {
        file.writeBytes(original)
    }

    @After
    fun tearDown() {
        file.delete()
        journal().close(edit)
    }

    /** A new one each time, as after the system closes the app. */
    private fun journal() =
        TagEditJournalImpl(context, AudioFileDataSourceImpl(context), TagWriterDataSourceImpl(), id3)

    @Test
    fun remembersAPreparedEditWithoutTouchingTheFile() {
        // Arrange
        val journal = journal()

        // Act
        journal.prepare(edit, changes)

        // Assert
        assertThat(journal().pending()).containsExactly(edit)
        assertThat(file.readBytes()).isEqualTo(original)
    }

    @Test
    fun finishesAnEditThatLeftTheFileHalfway() {
        // Arrange
        journal().prepare(edit, changes)
        file.writeBytes(original.copyOf(100))

        // Act
        journal().apply(edit)

        // Assert
        assertThat(id3.readMetadata(edit.uri, mimeType = "").title).isEqualTo("New")
    }

    @Test
    fun putsTheOriginalBackAndRemembersItUntilItIsClosed() {
        // Arrange
        val journal = journal()
        journal.prepare(edit, changes)
        journal.apply(edit)

        // Act
        journal.undo(edit)

        // Assert
        assertThat(file.readBytes()).isEqualTo(original)
        assertThat(journal().pending()).containsExactly(edit.copy(isUndone = true))
        journal.close(edit)
        assertThat(journal().pending()).isEmpty()
    }

    @Test
    fun forgetsAnEditThatCouldNotBePrepared() {
        // Arrange
        file.writeText("not audio")
        val journal = journal()

        // Act
        val error = runCatching { journal.prepare(edit, changes) }.exceptionOrNull()

        // Assert
        assertThat(error).isInstanceOf(IOException::class.java)
        assertThat(journal().pending()).isEmpty()
        assertThat(file.readText()).isEqualTo("not audio")
    }

    @Test
    fun finishesAChangeOfArtworkThatLeftTheFileHalfway() {
        // Arrange (US-043 RN-15)
        val image =
            ByteArrayOutputStream().let {
                Bitmap.createBitmap(30, 20, Bitmap.Config.ARGB_8888).compress(Bitmap.CompressFormat.JPEG, 90, it)
                PreparedArtwork(it.toByteArray(), width = 30, height = 20)
            }
        journal().prepare(edit, emptyMap(), ArtworkChange.Replace(image))
        file.writeBytes(original.copyOf(100))

        // Act
        journal().apply(edit)

        // Assert
        assertThat(id3.readMetadata(edit.uri, mimeType = "").hasEmbeddedArtwork).isTrue()
    }

    @Test
    fun finishesATypeThatLeftTheFileHalfway() {
        // Arrange (US-046 Scenario 10)
        journal().prepare(edit, emptyMap(), writtenType = ContentType.PODCAST)
        file.writeBytes(original.copyOf(100))

        // Act
        journal().apply(edit)

        // Assert
        assertThat(id3.readMetadata(edit.uri, mimeType = "").contentType).isEqualTo(ContentType.PODCAST)
    }
}
