package com.estebancoloradogonzalez.sonus.service.playback

import com.estebancoloradogonzalez.sonus.core.domain.model.SkipNotice
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Tells the screens which tracks were passed over because they cannot be played (US-029 RN-06). An event and not a
 * state: it is lost when no screen is visible, so it never appears later (RN-08).
 */
@Singleton
class SkipNoticeBus
    @Inject
    constructor() {
        private val _notices = MutableSharedFlow<SkipNotice>(extraBufferCapacity = 1)
        val notices: Flow<SkipNotice> = _notices.asSharedFlow()

        fun report(notice: SkipNotice) {
            _notices.tryEmit(notice)
        }
    }
