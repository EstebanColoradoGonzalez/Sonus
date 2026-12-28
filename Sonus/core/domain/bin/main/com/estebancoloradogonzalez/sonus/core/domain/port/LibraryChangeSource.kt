package com.estebancoloradogonzalez.sonus.core.domain.port

import kotlinx.coroutines.flow.Flow

/**
 * Tells that something may have changed in the audio files of the device (US-044). It does not say what, nor whether it
 * is in a source folder, and it may miss some changes (RN-15): only reading the folders tells what is in them.
 */
interface LibraryChangeSource {
    /** Listens while it is collected. */
    val changes: Flow<Unit>
}
