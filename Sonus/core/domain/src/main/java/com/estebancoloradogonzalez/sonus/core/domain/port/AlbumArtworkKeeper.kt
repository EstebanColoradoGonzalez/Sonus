package com.estebancoloradogonzalez.sonus.core.domain.port

/** Port that keeps the app working in the background while the artwork of an album is changed (US-043 RN-16). */
fun interface AlbumArtworkKeeper {
    /** From now until the change in progress ends. */
    fun keepWorking()
}
