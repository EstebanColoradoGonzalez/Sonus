package com.estebancoloradogonzalez.sonus.service.playback

import androidx.media3.common.Player
import com.estebancoloradogonzalez.sonus.core.domain.model.RepeatMode

/** The Media3 constant for this mode. */
@Player.RepeatMode
internal fun RepeatMode.toMedia3RepeatMode(): Int =
    when (this) {
        RepeatMode.OFF -> Player.REPEAT_MODE_OFF
        RepeatMode.ONE -> Player.REPEAT_MODE_ONE
        RepeatMode.ALL -> Player.REPEAT_MODE_ALL
    }

/** The mode behind a Media3 constant, which is an open `Int`: an unknown one does not repeat. */
internal fun Int.toRepeatMode(): RepeatMode =
    RepeatMode.entries.firstOrNull { it.toMedia3RepeatMode() == this } ?: RepeatMode.OFF
