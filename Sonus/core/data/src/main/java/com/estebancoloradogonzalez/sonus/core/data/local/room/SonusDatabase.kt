package com.estebancoloradogonzalez.sonus.core.data.local.room

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.estebancoloradogonzalez.sonus.core.data.local.room.converter.RoomTypeConverters
import com.estebancoloradogonzalez.sonus.core.data.local.room.dao.ActivePlaybackDao
import com.estebancoloradogonzalez.sonus.core.data.local.room.dao.AlbumDao
import com.estebancoloradogonzalez.sonus.core.data.local.room.dao.ArtistDao
import com.estebancoloradogonzalez.sonus.core.data.local.room.dao.CatalogBrowseDao
import com.estebancoloradogonzalez.sonus.core.data.local.room.dao.GenreDao
import com.estebancoloradogonzalez.sonus.core.data.local.room.dao.PlaybackProgressDao
import com.estebancoloradogonzalez.sonus.core.data.local.room.dao.PlaybackStateDao
import com.estebancoloradogonzalez.sonus.core.data.local.room.dao.PlaylistDao
import com.estebancoloradogonzalez.sonus.core.data.local.room.dao.QueueDao
import com.estebancoloradogonzalez.sonus.core.data.local.room.dao.QueueSourceDao
import com.estebancoloradogonzalez.sonus.core.data.local.room.dao.SettingsDao
import com.estebancoloradogonzalez.sonus.core.data.local.room.dao.SourceFolderDao
import com.estebancoloradogonzalez.sonus.core.data.local.room.dao.TrackDao
import com.estebancoloradogonzalez.sonus.core.data.local.room.entity.Album
import com.estebancoloradogonzalez.sonus.core.data.local.room.entity.AppSettings
import com.estebancoloradogonzalez.sonus.core.data.local.room.entity.Artist
import com.estebancoloradogonzalez.sonus.core.data.local.room.entity.Genre
import com.estebancoloradogonzalez.sonus.core.data.local.room.entity.PlaybackProgress
import com.estebancoloradogonzalez.sonus.core.data.local.room.entity.PlaybackState
import com.estebancoloradogonzalez.sonus.core.data.local.room.entity.Playlist
import com.estebancoloradogonzalez.sonus.core.data.local.room.entity.PlaylistTrackCrossRef
import com.estebancoloradogonzalez.sonus.core.data.local.room.entity.QueueItem
import com.estebancoloradogonzalez.sonus.core.data.local.room.entity.SourceFolder
import com.estebancoloradogonzalez.sonus.core.data.local.room.entity.Track

/**
 * Single Room database of the app (ADR-001, contenedor C-03). Version 2 adds the catalog schema
 * (`Track` + the `Artist`/`Album`/`Genre` dimensions) for the foundational scan (US-003); version 3
 * adds the `AppSettings` singleton for the onboarding switch (US-004). The dimension sentinels and
 * the `AppSettings` singleton (`id = 1`, §6.1) are seeded by the migrations (existing installs) and
 * by the creation callback (fresh installs), wired in `DatabaseModule`.
 *
 * `catalogBrowseDao` (US-010) adds read-only taxonomic navigation queries over the existing tables:
 * no new `@Entity` and no schema change, so the version stays at 3. Version 4 (US-013) adds the
 * playback session schema — `QueueItem` (double order `[F-3]`), the `PlaybackState` singleton and the
 * `PlaybackProgress` markers — for building the queue and starting playback ([RF-07]/[RF-08]); the
 * `PlaybackState` singleton (`id = 1`, §6.1) is seeded by [MIGRATION_3_4] (existing installs) and by
 * the creation callback (fresh installs), wired in `DatabaseModule`. Version 5
 * (US-032) adds the playlists of the Listener, which start empty ([RF-05]), and version 6 (US-034) their tracks.
 */
@Database(
    entities = [
        SourceFolder::class,
        Artist::class,
        Genre::class,
        Album::class,
        Track::class,
        AppSettings::class,
        QueueItem::class,
        PlaybackState::class,
        PlaybackProgress::class,
        Playlist::class,
        PlaylistTrackCrossRef::class,
    ],
    version = 6,
    exportSchema = true,
)
@TypeConverters(RoomTypeConverters::class)
@Suppress("TooManyFunctions") // One DAO accessor per aggregate; a single @Database cannot be split.
abstract class SonusDatabase : RoomDatabase() {
    abstract fun sourceFolderDao(): SourceFolderDao

    abstract fun artistDao(): ArtistDao

    abstract fun genreDao(): GenreDao

    abstract fun albumDao(): AlbumDao

    abstract fun trackDao(): TrackDao

    abstract fun catalogBrowseDao(): CatalogBrowseDao

    abstract fun settingsDao(): SettingsDao

    abstract fun queueDao(): QueueDao

    abstract fun queueSourceDao(): QueueSourceDao

    abstract fun playbackStateDao(): PlaybackStateDao

    abstract fun playbackProgressDao(): PlaybackProgressDao

    abstract fun activePlaybackDao(): ActivePlaybackDao

    abstract fun playlistDao(): PlaylistDao
}
