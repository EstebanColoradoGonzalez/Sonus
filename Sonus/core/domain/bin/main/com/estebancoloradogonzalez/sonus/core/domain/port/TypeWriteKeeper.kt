package com.estebancoloradogonzalez.sonus.core.domain.port

/** Port that keeps the app working in the background until the types in progress are in their files (US-046 RN-09). */
fun interface TypeWriteKeeper {
    fun keepWorking()
}
