package com.estebancoloradogonzalez.sonus.core.data.local.saf

import android.content.ContentResolver
import android.content.Context
import android.database.Cursor
import android.net.Uri
import android.os.Bundle
import android.provider.DocumentsContract
import com.google.common.truth.Truth.assertThat
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.unmockkAll
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

/** When a folder is taken as read whole, the only case in which its missing tracks may go (US-044 RN-07, QA-09). */
class SafDataSourceImplTest {
    private val resolver = mockk<ContentResolver>()
    private val context = mockk<Context> { every { contentResolver } returns resolver }
    private val source = SafDataSourceImpl(context)
    private val uris =
        listOf(TREE, MUSIC, ROCK, SONG, ROCK_SONG, childrenOf(MUSIC), childrenOf(ROCK))
            .associateWith { text -> mockk<Uri> { every { this@mockk.toString() } returns text } }

    @BeforeEach
    fun setUp() {
        mockkStatic(Uri::class, DocumentsContract::class)
        every { Uri.parse(any()) } answers { uris.getValue(firstArg()) }
        every { DocumentsContract.getTreeDocumentId(any()) } returns MUSIC
        every { DocumentsContract.buildChildDocumentsUriUsingTree(any(), any()) } answers
            { uris.getValue(childrenOf(secondArg())) }
        every { DocumentsContract.buildDocumentUriUsingTree(any(), any()) } answers { uris.getValue(secondArg()) }
        // The folder has a song and the subfolder "Rock", with another one. Each test breaks something.
        answer(childrenOf(MUSIC), cursorOf(SONG to AUDIO, ROCK to DocumentsContract.Document.MIME_TYPE_DIR))
        answer(childrenOf(ROCK), cursorOf(ROCK_SONG to AUDIO))
        answer(MUSIC, cursorOf(MUSIC to DocumentsContract.Document.MIME_TYPE_DIR))
    }

    @AfterEach
    fun tearDown() = unmockkAll()

    private fun childrenOf(documentId: String) = "$documentId/children"

    private fun answer(
        uri: String,
        cursor: Cursor?,
    ) {
        val asked = uris.getValue(uri)
        every { resolver.query(asked, any(), null, null, null) } returns cursor
    }

    private fun fail(
        uri: String,
        error: RuntimeException,
    ) {
        val asked = uris.getValue(uri)
        every { resolver.query(asked, any(), null, null, null) } throws error
    }

    /** The documents with those identifiers and types. It starts over once read. */
    private fun cursorOf(
        vararg documents: Pair<String, String>,
        extras: Bundle? = null,
    ): Cursor {
        var row = -1
        return mockk(relaxed = true) {
            every { moveToNext() } answers {
                row = if (row + 1 < documents.size) row + 1 else -1
                row >= 0
            }
            every { moveToFirst() } answers { documents.isNotEmpty() }
            every { getString(0) } answers { documents[row].first }
            every { getString(1) } answers { documents[row].second }
            every { this@mockk.extras } returns extras
        }
    }

    @Test
    fun `is complete with the files of the subfolders when everything answers`() =
        runTest {
            // Arrange - what setUp prepares

            // Act
            val listing = source.listAudioFiles(TREE)

            // Assert
            assertThat(listing.isComplete).isTrue()
            assertThat(listing.files.map { it.uri }).containsExactly(SONG, ROCK_SONG)
        }

    @Test
    fun `is complete without files when the folder is really empty`() =
        runTest {
            // Arrange (QA-17)
            answer(childrenOf(MUSIC), cursorOf())

            // Act
            val listing = source.listAudioFiles(TREE)

            // Assert
            assertThat(listing).isEqualTo(FolderListing(emptyList(), isComplete = true))
        }

    @Test
    fun `is not complete when its permission was withdrawn`() =
        runTest {
            // Arrange (QA-09 a)
            fail(childrenOf(MUSIC), SecurityException())

            // Act
            val listing = source.listAudioFiles(TREE)

            // Assert
            assertThat(listing).isEqualTo(FolderListing(emptyList(), isComplete = false))
        }

    @Test
    fun `keeps what it found but is not complete when a subfolder fails or does not answer`() =
        runTest {
            // Arrange (QA-09 b)
            fail(childrenOf(ROCK), IllegalStateException())
            val whenItFails = source.listAudioFiles(TREE)
            answer(childrenOf(ROCK), null)

            // Act
            val whenItDoesNotAnswer = source.listAudioFiles(TREE)

            // Assert
            listOf(whenItFails, whenItDoesNotAnswer).forEach { listing ->
                assertThat(listing.isComplete).isFalse()
                assertThat(listing.files.map { it.uri }).containsExactly(SONG)
            }
        }

    @Test
    fun `is not complete when the storage seems empty but the folder no longer answers`() =
        runTest {
            // Arrange (QA-09 d, QA-08)
            answer(childrenOf(MUSIC), cursorOf())
            answer(MUSIC, null)

            // Act
            val listing = source.listAudioFiles(TREE)

            // Assert
            assertThat(listing.isComplete).isFalse()
        }

    @Test
    fun `is not complete when the folder was deleted`() =
        runTest {
            // Arrange (QA-16)
            answer(childrenOf(MUSIC), cursorOf())
            fail(MUSIC, IllegalArgumentException())

            // Act
            val listing = source.listAudioFiles(TREE)

            // Assert
            assertThat(listing.isComplete).isFalse()
        }

    @Test
    fun `is not complete when the provider is still loading or tells an error`() =
        runTest {
            // Arrange
            val loading = mockk<Bundle>(relaxed = true)
            every { loading.getBoolean(DocumentsContract.EXTRA_LOADING) } returns true
            answer(childrenOf(ROCK), cursorOf(ROCK_SONG to AUDIO, extras = loading))
            val whileLoading = source.listAudioFiles(TREE)
            val failed = mockk<Bundle>(relaxed = true)
            every { failed.containsKey(DocumentsContract.EXTRA_ERROR) } returns true
            answer(childrenOf(ROCK), cursorOf(ROCK_SONG to AUDIO, extras = failed))

            // Act
            val afterAnError = source.listAudioFiles(TREE)

            // Assert
            assertThat(whileLoading.isComplete).isFalse()
            assertThat(afterAnError.isComplete).isFalse()
        }

    private companion object {
        const val TREE = "content://tree/music"
        const val MUSIC = "primary:Music"
        const val ROCK = "primary:Music/Rock"
        const val SONG = "primary:Music/a.mp3"
        const val ROCK_SONG = "primary:Music/Rock/b.mp3"
        const val AUDIO = "audio/mpeg"
    }
}
