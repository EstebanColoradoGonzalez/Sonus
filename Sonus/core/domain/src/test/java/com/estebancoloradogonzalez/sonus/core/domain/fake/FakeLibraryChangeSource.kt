package com.estebancoloradogonzalez.sonus.core.domain.fake

import com.estebancoloradogonzalez.sonus.core.domain.port.LibraryChangeSource
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow

/** [LibraryChangeSource] that tells what the test wants. */
class FakeLibraryChangeSource : LibraryChangeSource {
    private val notices = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    override val changes: Flow<Unit> = notices

    /** Whether somebody is listening. */
    val isObserved: Boolean get() = notices.subscriptionCount.value > 0

    fun tell() {
        notices.tryEmit(Unit)
    }
}
