package com.estebancoloradogonzalez.sonus.core.data.local.room

import android.content.Context
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.estebancoloradogonzalez.sonus.core.data.local.room.dao.SettingsDao
import com.estebancoloradogonzalez.sonus.core.data.local.room.migration.APP_SETTINGS_SINGLETON_SEED
import com.estebancoloradogonzalez.sonus.core.data.repository.SettingsRepositoryImpl
import com.estebancoloradogonzalez.sonus.core.domain.error.DomainError
import com.estebancoloradogonzalez.sonus.core.domain.model.ThemePreference
import com.estebancoloradogonzalez.sonus.core.domain.result.OperationResult
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Instrumented DAO test against an in-memory Room database (coding-standards §5). The singleton is
 * seeded with the shared [APP_SETTINGS_SINGLETON_SEED] (mirroring fresh installs). Covers the
 * `false` default (Escenario 5), the mark (Escenario 1) and its idempotency (Escenario 2), and the theme (US-039).
 */
@RunWith(AndroidJUnit4::class)
class SettingsDaoTest {
    private lateinit var database: SonusDatabase
    private lateinit var dao: SettingsDao

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database =
            Room.inMemoryDatabaseBuilder(context, SonusDatabase::class.java)
                .addCallback(
                    object : RoomDatabase.Callback() {
                        override fun onCreate(db: SupportSQLiteDatabase) {
                            APP_SETTINGS_SINGLETON_SEED.forEach(db::execSQL)
                        }
                    },
                ).build()
        dao = database.settingsDao()
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun defaultsToNotCompleted() =
        runTest {
            assertThat(dao.isOnboardingCompleted()).isFalse()
        }

    @Test
    fun marksOnboardingCompleted() =
        runTest {
            dao.markOnboardingCompleted()

            assertThat(dao.isOnboardingCompleted()).isTrue()
        }

    @Test
    fun markingIsIdempotent() =
        runTest {
            dao.markOnboardingCompleted()
            dao.markOnboardingCompleted()

            assertThat(dao.isOnboardingCompleted()).isTrue()
        }

    @Test
    fun followsTheSystemUntilAThemeIsChosen() =
        runTest {
            // Arrange: the seeded row

            // Act
            val theme = dao.themePreference()

            // Assert
            assertThat(theme).isEqualTo(ThemePreference.SYSTEM)
        }

    @Test
    fun savesOnlyTheTheme() =
        runTest {
            // Arrange
            dao.markOnboardingCompleted()

            // Act
            val changedRows = dao.setThemePreference(ThemePreference.DARK)

            // Assert
            assertThat(changedRows).isEqualTo(1)
            assertThat(storedRows()).containsExactly(listOf("1", "1", "DARK"))
        }

    @Test
    fun repairsAnUnreadableThemeAndTellsItToWhoeverWasObserving() =
        runBlocking<Unit> {
            // Arrange (RN-07): real time, because Room tells the changes from its own threads
            database.openHelper.writableDatabase.execSQL("UPDATE app_settings SET themePreference = 'UNKNOWN'")
            val repository = SettingsRepositoryImpl(dao)
            val seen = mutableListOf<OperationResult<ThemePreference>>()

            // Act
            withTimeout(TIMEOUT_MS) {
                repository.observeTheme().take(2).collect { read ->
                    seen += read
                    if (seen.size == 1) repository.setTheme(ThemePreference.DARK)
                }
            }

            // Assert
            assertThat(seen)
                .containsExactly(
                    OperationResult.Failure(DomainError.SettingsPersistenceFailed),
                    OperationResult.Success(ThemePreference.DARK),
                ).inOrder()
        }

    /** Every row with all its columns, so a new one that kept behaviour would be noticed (RN-10). */
    private fun storedRows(): List<List<String>> =
        database.openHelper.readableDatabase.query("SELECT * FROM app_settings").use { cursor ->
            buildList {
                while (cursor.moveToNext()) {
                    add(List(cursor.columnCount) { cursor.getString(it) })
                }
            }
        }

    companion object {
        private const val TIMEOUT_MS = 5_000L
    }
}
