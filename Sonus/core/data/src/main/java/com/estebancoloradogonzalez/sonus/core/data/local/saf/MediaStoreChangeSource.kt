package com.estebancoloradogonzalez.sonus.core.data.local.saf

import android.content.ContentResolver
import android.content.Context
import android.database.ContentObserver
import android.provider.MediaStore
import com.estebancoloradogonzalez.sonus.core.domain.port.LibraryChangeSource
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate
import javax.inject.Inject

/**
 * [LibraryChangeSource] over the notices of `MediaStore`, which needs no permission to be observed. Nothing is ever
 * read from it: the library only comes from the source folders (ADR-003).
 */
class MediaStoreChangeSource
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
    ) : LibraryChangeSource {
        override val changes: Flow<Unit> =
            callbackFlow {
                // Without a handler it is called in the thread that delivers it, which only passes it on.
                val observer =
                    object : ContentObserver(null) {
                        override fun onChange(selfChange: Boolean) {
                            trySend(Unit)
                        }
                    }
                val isObserving = context.contentResolver.observeAudio(observer)
                awaitClose {
                    if (isObserving) {
                        context.contentResolver.unregisterContentObserver(observer)
                    }
                }
            }.conflate()

        /** Without the notices, the library is still updated each time the app is shown (RN-15). */
        @Suppress("SwallowedException") // Not being able to observe is a value here.
        private fun ContentResolver.observeAudio(observer: ContentObserver): Boolean =
            try {
                registerContentObserver(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, true, observer)
                true
            } catch (error: SecurityException) {
                false
            }
    }
