package com.estebancoloradogonzalez.sonus.core.domain.port

/** Port that keeps the app working in the background until the automatic update in progress ends (US-044 RN-01). */
fun interface LibraryUpdateKeeper {
    fun keepWorking()
}
