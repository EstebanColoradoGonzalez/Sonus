package com.estebancoloradogonzalez.sonus.service.playback

import android.content.Context
import androidx.annotation.DrawableRes
import androidx.annotation.OptIn
import androidx.annotation.StringRes
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.CommandButton
import com.estebancoloradogonzalez.sonus.core.domain.model.RepeatMode

/** Shuffle and repeat, in this order, for the controls of the system (US-026 RN-02). */
@OptIn(UnstableApi::class)
internal fun Context.modeButtons(
    isShuffled: Boolean,
    repeatMode: RepeatMode,
): List<CommandButton> =
    listOf(
        CommandButton.Builder(if (isShuffled) CommandButton.ICON_SHUFFLE_ON else CommandButton.ICON_SHUFFLE_OFF)
            .setSessionCommand(MediaSessionCallback.TOGGLE_SHUFFLE)
            .setCustomIconResId(shuffleIconOf(isShuffled))
            .setDisplayName(getString(shuffleLabelOf(isShuffled)))
            .build(),
        CommandButton.Builder(media3IconOf(repeatMode))
            .setSessionCommand(MediaSessionCallback.CYCLE_REPEAT_MODE)
            .setCustomIconResId(repeatIconOf(repeatMode))
            .setDisplayName(getString(repeatLabelOf(repeatMode)))
            .build(),
    )

/** The mode is told apart by the shape, because the system chooses the colors. */
@DrawableRes
internal fun shuffleIconOf(isShuffled: Boolean): Int =
    if (isShuffled) {
        R.drawable.ic_shuffle_on
    } else {
        R.drawable.ic_shuffle_off
    }

@StringRes
internal fun shuffleLabelOf(isShuffled: Boolean): Int =
    if (isShuffled) {
        R.string.playback_shuffle_on
    } else {
        R.string.playback_shuffle_off
    }

@DrawableRes
internal fun repeatIconOf(mode: RepeatMode): Int =
    when (mode) {
        RepeatMode.OFF -> R.drawable.ic_repeat_off
        RepeatMode.ALL -> R.drawable.ic_repeat_all
        RepeatMode.ONE -> R.drawable.ic_repeat_one
    }

@StringRes
internal fun repeatLabelOf(mode: RepeatMode): Int =
    when (mode) {
        RepeatMode.OFF -> R.string.playback_repeat_off
        RepeatMode.ALL -> R.string.playback_repeat_all
        RepeatMode.ONE -> R.string.playback_repeat_one
    }

/** For the devices that draw their own icon, like some cars. */
@OptIn(UnstableApi::class)
private fun media3IconOf(mode: RepeatMode): Int =
    when (mode) {
        RepeatMode.OFF -> CommandButton.ICON_REPEAT_OFF
        RepeatMode.ALL -> CommandButton.ICON_REPEAT_ALL
        RepeatMode.ONE -> CommandButton.ICON_REPEAT_ONE
    }
