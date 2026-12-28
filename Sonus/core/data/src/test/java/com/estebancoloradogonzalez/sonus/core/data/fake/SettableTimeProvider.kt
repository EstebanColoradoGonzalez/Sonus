package com.estebancoloradogonzalez.sonus.core.data.fake

import com.estebancoloradogonzalez.sonus.core.domain.port.TimeProvider

/** [TimeProvider] whose time only moves when the test says so. */
class SettableTimeProvider(
    var nowMs: Long,
) : TimeProvider {
    override fun nowMs(): Long = nowMs
}
