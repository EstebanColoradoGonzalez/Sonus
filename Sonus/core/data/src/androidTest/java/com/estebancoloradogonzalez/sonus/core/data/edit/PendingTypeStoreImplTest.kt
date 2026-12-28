package com.estebancoloradogonzalez.sonus.core.data.edit

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PendingTypeStoreImplTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()

    @Before
    @After
    fun clear() {
        val store = PendingTypeStoreImpl(context)
        store.trackIds().forEach(store::remove)
    }

    @Test
    fun remembersThePendingTracksAfterTheAppIsClosed() {
        // Arrange (US-046 RN-05)
        PendingTypeStoreImpl(context).run {
            listOf(1L, 1L, 2L, 3L).forEach(::add)
            remove(2L)
        }

        // Act
        val remembered = PendingTypeStoreImpl(context).trackIds()

        // Assert
        assertThat(remembered).containsExactly(1L, 3L)
    }
}
