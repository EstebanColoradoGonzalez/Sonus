package com.estebancoloradogonzalez.sonus.core.data.local.room

import androidx.room.testing.MigrationTestHelper
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.estebancoloradogonzalez.sonus.core.data.local.room.migration.CATALOG_SENTINEL_SEED
import com.estebancoloradogonzalez.sonus.core.data.local.room.migration.MIGRATION_1_2
import com.estebancoloradogonzalez.sonus.core.data.local.room.migration.MIGRATION_2_3
import com.estebancoloradogonzalez.sonus.core.data.local.room.migration.MIGRATION_3_4
import com.estebancoloradogonzalez.sonus.core.data.local.room.migration.MIGRATION_4_5
import com.estebancoloradogonzalez.sonus.core.data.local.room.migration.MIGRATION_5_6
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Validates the versioned migrations against the exported schemas: [MIGRATION_1_2] creates the
 * catalog tables and seeds the dimension sentinels (§6.1); [MIGRATION_2_3] adds the `app_settings`
 * singleton and seeds it with its Big Bang defaults (§6.1); [MIGRATION_3_4] adds the playback session
 * schema and seeds the `playback_state` singleton (§6.1, US-013); [MIGRATION_4_5] adds the empty
 * `playlist` table and keeps everything else (US-032); [MIGRATION_5_6] adds the empty `playlist_track` one, also
 * keeping the playlists (US-034).
 */
@RunWith(AndroidJUnit4::class)
class MigrationTest {
    @get:Rule
    val helper =
        MigrationTestHelper(
            InstrumentationRegistry.getInstrumentation(),
            SonusDatabase::class.java,
        )

    @Test
    fun migrate1To2CreatesCatalogSchemaAndSeedsSentinels() {
        helper.createDatabase(TEST_DB, 1).close()

        val db = helper.runMigrationsAndValidate(TEST_DB, 2, true, MIGRATION_1_2)

        db.query("SELECT name FROM artist WHERE id = 1").use { cursor ->
            assertThat(cursor.moveToFirst()).isTrue()
            assertThat(cursor.getString(0)).isEmpty()
        }
        db.query("SELECT artistId FROM album WHERE id = 1").use { cursor ->
            assertThat(cursor.moveToFirst()).isTrue()
            assertThat(cursor.getLong(0)).isEqualTo(1L)
        }
        db.close()
    }

    @Test
    fun migrate2To3AddsAppSettingsAndSeedsSingleton() {
        helper.createDatabase(TEST_DB, 2).close()

        val db = helper.runMigrationsAndValidate(TEST_DB, 3, true, MIGRATION_2_3)

        db.query(
            "SELECT onboardingCompleted, themePreference FROM app_settings WHERE id = 1",
        ).use { cursor ->
            assertThat(cursor.moveToFirst()).isTrue()
            assertThat(cursor.getInt(0)).isEqualTo(0)
            assertThat(cursor.getString(1)).isEqualTo("SYSTEM")
        }
        db.close()
    }

    @Test
    fun migrate3To4AddsPlaybackSchemaAndSeedsSingleton() {
        helper.createDatabase(TEST_DB, 3).close()

        val db = helper.runMigrationsAndValidate(TEST_DB, 4, true, MIGRATION_3_4)

        db.query(
            "SELECT currentQueueItemId, positionMs, repeatMode, shuffleEnabled, resumeStatus " +
                "FROM playback_state WHERE id = 1",
        ).use { cursor ->
            assertThat(cursor.moveToFirst()).isTrue()
            assertThat(cursor.isNull(0)).isTrue()
            assertThat(cursor.getLong(1)).isEqualTo(0L)
            assertThat(cursor.getString(2)).isEqualTo("OFF")
            assertThat(cursor.getInt(3)).isEqualTo(0)
            assertThat(cursor.getString(4)).isEqualTo("STOPPED")
        }
        db.close()
    }

    @Test
    fun migrate4To5AddsNoPlaylistsAndKeepsWhatTheListenerHad() {
        // Arrange (QA-11): a folder, a podcast with its listening point and a paused session
        helper.createDatabase(TEST_DB, 4).use { db -> VERSION_4_DATA.forEach(db::execSQL) }

        // Act
        val db = helper.runMigrationsAndValidate(TEST_DB, 5, true, MIGRATION_4_5)

        // Assert
        val kept =
            "SELECT f.displayPath, t.contentType, p.positionMs, s.positionMs, s.resumeStatus, " +
                "(SELECT COUNT(*) FROM playlist) FROM playback_state s " +
                "JOIN queue_item q ON q.id = s.currentQueueItemId JOIN track t ON t.id = q.trackId " +
                "JOIN source_folder f ON f.id = t.sourceFolderId JOIN playback_progress p ON p.trackId = t.id"
        db.query(kept).use { cursor ->
            assertThat(cursor.moveToFirst()).isTrue()
            assertThat((0..5).map(cursor::getString))
                .containsExactly("Music", "PODCAST", "60000", "61000", "PAUSED", "0")
                .inOrder()
        }
        db.close()
    }

    @Test
    fun keepsThePlaylistsEmptyAndWhatTheListenerHadWhenMigratingFrom5To6() {
        // Arrange (US-034 QA-20)
        helper.createDatabase(TEST_DB, 5).use { db ->
            VERSION_4_DATA.forEach(db::execSQL)
            db.execSQL("INSERT INTO playlist VALUES (1, 'Para correr', 1, 2), (2, 'Ánimo', 3, 4)")
        }

        // Act
        val db = helper.runMigrationsAndValidate(TEST_DB, 6, true, MIGRATION_5_6)

        // Assert
        val kept =
            "SELECT (SELECT GROUP_CONCAT(name) FROM (SELECT name FROM playlist ORDER BY id)), f.displayPath, " +
                "p.positionMs, s.positionMs, s.resumeStatus, (SELECT COUNT(*) FROM playlist_track) " +
                "FROM playback_state s JOIN queue_item q ON q.id = s.currentQueueItemId " +
                "JOIN track t ON t.id = q.trackId JOIN source_folder f ON f.id = t.sourceFolderId " +
                "JOIN playback_progress p ON p.trackId = t.id"
        db.query(kept).use { cursor ->
            assertThat(cursor.moveToFirst()).isTrue()
            assertThat((0..5).map(cursor::getString))
                .containsExactly("Para correr,Ánimo", "Music", "60000", "61000", "PAUSED", "0")
                .inOrder()
        }
        db.close()
    }

    private companion object {
        const val TEST_DB = "migration-test"

        val VERSION_4_DATA =
            CATALOG_SENTINEL_SEED +
                listOf(
                    "INSERT INTO source_folder VALUES (1, 'content://tree/music', 'Music', 1)",
                    "INSERT INTO track (id, uri, title, artistId, albumId, genreId, sourceFolderId, contentType, " +
                        "durationMs, hasEmbeddedArtwork, availability, fileLastModifiedMs, dateAddedMs) " +
                        "VALUES (5, 'content://doc/a', 'A', 1, 1, 1, 1, 'PODCAST', 90000, 0, 'AVAILABLE', 1, 1)",
                    "INSERT INTO queue_item (id, trackId, originalPosition, playbackPosition) VALUES (3, 5, 0, 0)",
                    "INSERT INTO playback_progress (trackId, positionMs) VALUES (5, 60000)",
                    "INSERT INTO playback_state (id, currentQueueItemId, positionMs, repeatMode, shuffleEnabled, " +
                        "resumeStatus) VALUES (1, 3, 61000, 'OFF', 0, 'PAUSED')",
                )
    }
}
