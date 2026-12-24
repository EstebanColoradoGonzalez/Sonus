package com.estebancoloradogonzalez.sonus.core.data.local.room.dao

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.estebancoloradogonzalez.sonus.core.data.local.room.PlaylistBuilder
import com.estebancoloradogonzalez.sonus.core.data.local.room.SonusDatabase
import com.estebancoloradogonzalez.sonus.core.data.local.room.entity.Playlist
import com.estebancoloradogonzalez.sonus.core.domain.model.PlaylistView
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/** Instrumented DAO test against an in-memory Room database (coding-standards §5, US-032). */
@RunWith(AndroidJUnit4::class)
class PlaylistDaoTest {
    private lateinit var database: SonusDatabase
    private lateinit var dao: PlaylistDao

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, SonusDatabase::class.java).build()
        dao = database.playlistDao()
    }

    @After
    fun tearDown() {
        database.close()
    }

    /** Every playlist with its dates, which no list shows. */
    private fun stored(): List<Playlist> =
        database.query("SELECT id, name, createdAtMs, updatedAtMs FROM playlist ORDER BY id", null).use { cursor ->
            generateSequence { if (cursor.moveToNext()) cursor else null }
                .map { Playlist(it.getLong(0), it.getString(1), it.getLong(2), it.getLong(3)) }
                .toList()
        }

    @Test
    fun observesEveryPlaylistInOrderOfCreationWhenTheirNamesAreRepeated() =
        runTest {
            // Arrange (RN-03) - the clock goes back between them
            val first = PlaylistBuilder().withCreatedAtMs(2).build()
            val second = PlaylistBuilder().withCreatedAtMs(1).build()

            // Act
            val ids = listOf(dao.insert(first), dao.insert(second))

            // Assert
            assertThat(dao.observeAll().first())
                .containsExactlyElementsIn(ids.map { PlaylistView(it, first.name, trackCount = 0) })
                .inOrder()
        }

    @Test
    fun changesOnlyTheNameAndTheDateOfThatPlaylistWhenItIsRenamed() =
        runTest {
            // Arrange (US-033 RN-05)
            val playlist = PlaylistBuilder().withCreatedAtMs(1).build()
            val ids = List(2) { dao.insert(playlist) }

            // Act
            val changed = dao.rename(id = ids[0], name = "Gimnasio", updatedAtMs = 9)

            // Assert
            assertThat(changed).isEqualTo(1)
            assertThat(stored())
                .containsExactly(
                    playlist.copy(id = ids[0], name = "Gimnasio", updatedAtMs = 9),
                    playlist.copy(id = ids[1]),
                ).inOrder()
        }

    @Test
    fun changesNothingWhenThePlaylistToRenameDoesNotExist() =
        runTest {
            // Arrange
            val playlist = PlaylistBuilder().build()
            val id = dao.insert(playlist)

            // Act
            val changed = dao.rename(id = id + 1, name = "Gimnasio", updatedAtMs = 9)

            // Assert
            assertThat(changed).isEqualTo(0)
            assertThat(stored()).containsExactly(playlist.copy(id = id))
        }
}
