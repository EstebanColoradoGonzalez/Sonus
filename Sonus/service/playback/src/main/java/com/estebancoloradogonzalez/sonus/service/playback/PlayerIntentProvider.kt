package com.estebancoloradogonzalez.sonus.service.playback

import android.content.Intent

/**
 * Gives the intent that opens the full player when the notification is touched (US-025 RN-05). Implemented where the
 * hosting activity is, which this module must not depend on (coding-standards §4.1).
 */
fun interface PlayerIntentProvider {
    fun openPlayer(): Intent
}
