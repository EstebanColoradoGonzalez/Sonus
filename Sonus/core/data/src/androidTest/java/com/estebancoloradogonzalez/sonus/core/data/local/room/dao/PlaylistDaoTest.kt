package com.estebancoloradogonzalez.sonus.core.data.local.room.dao

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.estebancoloradogonzalez.sonus.core.data.local.room.PlaylistBuilder
import com.estebancoloradogonzalez.sonus.core.data.local.room.SonusDatabase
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
                .containsExactly(first.copy(id = ids[0]), second.copy(id = ids[1]))
                .inOrder()
        }
}
